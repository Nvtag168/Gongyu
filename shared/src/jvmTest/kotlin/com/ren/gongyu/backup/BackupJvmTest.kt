package com.ren.gongyu.backup

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.ren.gongyu.data.db.ArenDatabase
import com.ren.gongyu.data.db.OneOffEntity
import com.ren.gongyu.data.db.PlanBlockEntity
import com.ren.gongyu.data.db.SemesterEntity
import com.ren.gongyu.data.db.TodoEntity
import com.ren.gongyu.data.db.XpLogEntity
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * 备份导出 → 恢复的回归测试：字段齐全、同 id 覆盖、旧版导出仍能读。
 */
class BackupJvmTest {

    private fun newDb(): ArenDatabase = Room.inMemoryDatabaseBuilder<ArenDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()

    @Test
    fun olderSnapshotPreservesNewSchedules() = runBlocking {
        val db = newDb()
        try {
            db.semesterDao().insert(SemesterEntity("s", "秋", "2026-09-07", 20, 1, 1L))
            val repo = BackupRepository(db)
            val old = repo.snapshot()
            db.planBlockDao().insert(PlanBlockEntity("b", "s", "课", 1, 480, 600, 1L, "学习", "", 1L))
            db.oneOffDao().insert(OneOffEntity("o", "s", "会", "2026-12-20", 600, 720, "其他", null, 2L))
            repeat(2) { repo.restore(old) }
            assertEquals(1, repo.snapshot().planBlocks.size)
            assertEquals(1, repo.snapshot().oneOffs.size)
        } finally { db.close() }
    }

    @Test
    fun exportRestoreKeepsCompletedAndPlannedFields() = runBlocking {
        val source = newDb()
        val target = newDb()
        try {
            source.semesterDao().insert(
                SemesterEntity("sem-1", "大二上", "2026-09-07", 20, 1, 1000L)
            )
            source.planBlockDao().insert(
                PlanBlockEntity("blk-1", "sem-1", "高数", 1, 480, 600, 0b1011L, "学习", "带书", 1001L)
            )
            source.oneOffDao().insert(
                OneOffEntity("one-1", "sem-1", "家长会", "2026-12-20", 600, 720, "其他", null, 1002L)
            )
            source.todoDao().insert(
                TodoEntity(
                    id = "todo-1",
                    title = "写作业",
                    note = "第三章",
                    dueDate = "2026-12-15",
                    dueMinute = 600,
                    plannedStartMinute = 480,
                    plannedEndMinute = 600,
                    priority = 2,
                    estimatedMinutes = 45,
                    status = "DONE",
                    xpAwarded = 1,
                    completedAt = 1_700_000_000_000L,
                    createdAt = 1003L
                )
            )
            source.xpLogDao().insert(
                XpLogEntity("xp-1", 1_700_000_000_000L, 12, "TODO_COMPLETE", "todo-1", 12)
            )

            val json = BackupCodec.encode(BackupRepository(source).snapshot())
            val parsed = BackupCodec.decode(json)
            assertTrue(parsed is BackupParseResult.Success, "导出的 JSON 必须能被自己读回来")
            val success = parsed as BackupParseResult.Success
            val file = success.file
            assertEquals(BACKUP_SCHEMA_VERSION, file.schemaVersion)
            assertEquals(1, success.preview.todoCount)
            assertEquals("大二上", success.preview.semesterName)
            assertTrue(success.preview.settingsIncluded.not(), "库快照不含设置项，设置由服务层补")

            BackupRepository(target).restore(file)

            val todo = target.todoDao().getById("todo-1")
            assertNotNull(todo)
            assertEquals(1, todo.xpAwarded, "经验结算标记必须带回")
            assertEquals(1_700_000_000_000L, todo.completedAt, "完成时间必须带回")
            assertEquals(480, todo.plannedStartMinute, "计划时段必须带回")
            assertEquals(600, todo.plannedEndMinute)
            assertEquals("DONE", todo.status)
            assertEquals(12, target.xpLogDao().total(), "总经验要跟着恢复")

            val older = file.copy(todos = file.todos.map { it.copy(xpAwarded = 0, status = "OPEN") }, xpLogs = emptyList())
            BackupRepository(target).restore(older)
            assertEquals(1, target.todoDao().getById("todo-1")?.xpAwarded)
            BackupRepository(target).restore(file.copy(xpLogs = file.xpLogs.map { it.copy(id = "different") }))
            assertEquals(12, target.xpLogDao().total())

            val semester = target.semesterDao().getActive()
            assertNotNull(semester)
            assertEquals("大二上", semester.name)
            assertEquals("2026-09-07", semester.startMonday)
            assertEquals(20, semester.totalWeeks)

            assertEquals("高数", target.planBlockDao().getBySemester("sem-1").single().title)
            assertEquals("家长会", target.oneOffDao().getBySemester("sem-1").single().title)
        } finally {
            source.close()
            target.close()
        }
    }

    @Test
    fun restoreTwiceOverwritesSameIdWithoutDuplicates() = runBlocking {
        val db = newDb()
        try {
            val repo = BackupRepository(db)
            val first = repo.restore(
                BackupFile(
                    schemaVersion = BACKUP_SCHEMA_VERSION,
                    semester = SemesterBackup(
                        id = "sem-1",
                        name = "学期",
                        startMonday = "2026-09-07",
                        totalWeeks = 20
                    ),
                    todos = listOf(
                        TodoBackup(id = "todo-1", title = "第一次", status = "DONE", xpAwarded = 1)
                    )
                )
            )
            assertEquals(1, first.semester.inserted)
            assertEquals(1, first.todos.inserted)

            val second = repo.restore(
                BackupFile(
                    schemaVersion = BACKUP_SCHEMA_VERSION,
                    semester = SemesterBackup(
                        id = "sem-1",
                        name = "学期改",
                        startMonday = "2026-09-07",
                        totalWeeks = 18
                    ),
                    todos = listOf(TodoBackup(id = "todo-1", title = "第二次"))
                )
            )
            assertEquals(0, second.todos.inserted)
            assertEquals(1, second.todos.overwritten)
            assertEquals(1, second.semester.overwritten)
            assertEquals(1, db.todoDao().getAll().size, "同 id 只能有一条")
            assertEquals("第二次", db.todoDao().getById("todo-1")?.title)
            assertEquals("学期改", db.semesterDao().getActive()?.name)
            assertEquals(18, db.semesterDao().getActive()?.totalWeeks)
        } finally {
            db.close()
        }
    }

    @Test
    fun legacyExportWithoutVersionStillRestores() = runBlocking {
        val legacy = """
            {"app":"攻玉","version":"v2.1.0.2",
             "semester":{"name":"旧学期","startMonday":"2026-09-07","totalWeeks":20},
             "todos":[{"title":"旧待办","dueDate":"2026-12-08","priority":2,
                       "estimatedMinutes":60,"status":"OPEN"}],
             "planBlocks":[{"title":"早课","weekday":1,"startMinute":480,
                            "endMinute":600,"weekMask":3}]}
        """.trimIndent()

        val parsed = BackupCodec.decode(legacy)
        assertTrue(parsed is BackupParseResult.Success)
        val success = parsed as BackupParseResult.Success
        assertEquals(0, success.preview.schemaVersion, "旧导出没有版本号，按 0 处理")
        assertTrue(success.preview.warnings.isNotEmpty())

        val db = newDb()
        try {
            val result = BackupRepository(db).restore(success.file)
            assertEquals(1, result.semester.inserted)
            assertEquals(1, result.todos.inserted)
            assertEquals(1, result.planBlocks.inserted)
            val todo = db.todoDao().getAll().single()
            assertTrue(todo.id.isNotBlank(), "旧导出没有 id，恢复时要生成")
            assertEquals("旧待办", todo.title)
        } finally {
            db.close()
        }
    }

    @Test
    fun invalidSemesterDateFailsWholeRestore() = runBlocking {
        val db = newDb()
        try {
            val backup = BackupFile(
                schemaVersion = BACKUP_SCHEMA_VERSION,
                semester = SemesterBackup(
                    id = "sem-1",
                    name = "坏学期",
                    startMonday = "不是日期",
                    totalWeeks = 20
                ),
                todos = listOf(TodoBackup(id = "todo-1", title = "不该写进去"))
            )
            var failed = false
            try {
                BackupRepository(db).restore(backup)
            } catch (_: IllegalArgumentException) {
                failed = true
            }
            assertTrue(failed, "学期日期不合法必须整体失败")
            assertTrue(db.todoDao().getAll().isEmpty(), "失败后不得留下半条数据")
            assertEquals(null, db.semesterDao().getActive())
        } finally {
            db.close()
        }
    }
}
