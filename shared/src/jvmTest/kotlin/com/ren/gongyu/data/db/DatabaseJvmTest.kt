package com.ren.gongyu.data.db

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.ren.gongyu.data.PlannedTimeBackfillRunner
import com.ren.gongyu.data.PlannedTimeBackfillService
import com.ren.gongyu.data.ScheduleRepository
import com.ren.gongyu.data.TodoRepository
import com.ren.gongyu.import.CsvParser
import com.ren.gongyu.import.TodoCsvParser
import com.ren.gongyu.import.TodoImportService
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import com.ren.gongyu.platform.randomId

/**
 * 在宿主机 JVM 上真实打开 Room 数据库，覆盖“建学期”与“完成待办”两条事务路径。
 * 使用与 Android 相同的 BundledSQLiteDriver，防止初始化问题只能靠真机发现。
 */
class DatabaseJvmTest {

    @Test
    fun opensWritesAndReadsSemester() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder<ArenDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        try {
            val repo = ScheduleRepository(db)
            repo.createFirstSemester(
                name = "JVM 测试学期",
                startMonday = LocalDate(2026, 9, 7),
                totalWeeks = 20
            )

            val active = db.semesterDao().getActive()
            assertNotNull(active)
            assertEquals("JVM 测试学期", active.name)
            assertEquals("2026-09-07", active.startMonday)
            assertEquals(20, active.totalWeeks)
        } finally {
            db.close()
        }
    }

    @Test
    fun transactionAndXpAreIdempotent() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder<ArenDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        try {
            val todoDao = db.todoDao()
            val todo = TodoEntity(
                id = randomId(),
                title = "事务测试",
                note = null,
                dueDate = "2026-12-08",
                dueMinute = null,
                plannedStartMinute = null,
                plannedEndMinute = null,
                priority = 1,
                estimatedMinutes = 30,
                status = "OPEN",
                xpAwarded = 0,
                completedAt = null,
                createdAt = 0L
            )
            todoDao.insert(todo)

            val repo = TodoRepository(db)
            repo.toggleDone(todo.id, restDays = emptySet(), restDayBonus = true)
            val afterFirst = db.xpLogDao().total()
            assertTrue(afterFirst > 0)
            assertEquals("DONE", todoDao.getById(todo.id)?.status)

            repo.toggleDone(todo.id, restDays = emptySet(), restDayBonus = true)
            assertEquals("OPEN", todoDao.getById(todo.id)?.status)

            repo.toggleDone(todo.id, restDays = emptySet(), restDayBonus = true)
            assertEquals(afterFirst, db.xpLogDao().total(), "再次完成不得重复结算经验")
        } finally {
            db.close()
        }
    }

    @Test
    fun transactionRollsBackOnFailure() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder<ArenDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        try {
            val semester = SemesterEntity(
                id = randomId(),
                name = "应回滚",
                startMonday = "2026-09-07",
                totalWeeks = 20,
                isActive = 1,
                createdAt = 0L
            )
            assertFailsWith<IllegalStateException> {
                db.writeTransaction {
                    db.semesterDao().insert(semester)
                    error("rollback")
                }
            }
            assertNull(db.semesterDao().getActive(), "事务内 DAO 写入必须一起回滚")
        } finally {
            db.close()
        }
    }

    @Test
    fun imports117RowsIdempotently() = runBlocking {
        val sample = listOf(
            File("../samples/阿仁的待办清单.csv"),
            File("samples/阿仁的待办清单.csv"),
            File("../../samples/阿仁的待办清单.csv")
        ).firstOrNull { it.exists() }
        val csv = CsvParser.parse((sample?.readText(Charsets.UTF_8) ?: com.ren.gongyu.import.sampleTodos()).removePrefix("\uFEFF"))
        val rows = TodoCsvParser.buildRows(csv, defaultEstimateMinutes = 30)
        assertEquals(117, rows.size)
        assertEquals(null, rows.firstOrNull { it.error != null }?.error)
        val plannedRows = rows.filter { it.plannedStartMinute != null }
        println("待办 CSV 计划时段识别：${plannedRows.size} / ${rows.size}")
        assertEquals(63, plannedRows.size)
        assertTrue(plannedRows.all { it.plannedEndMinute != null })

        val db = Room.inMemoryDatabaseBuilder<ArenDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        try {
            val importer = TodoImportService(db)
            val first = importer.import(rows, defaultEstimateMinutes = 30)
            assertEquals(117, first.inserted)
            assertEquals(117, db.todoDao().getAll().size)
            assertEquals(63, db.todoDao().getAll().count { it.plannedStartMinute != null })

            val second = importer.import(rows, defaultEstimateMinutes = 30)
            assertEquals(117, second.updated)
            assertEquals(117, db.todoDao().getAll().size, "重复导入不得产生重复待办")
        } finally {
            db.close()
        }
    }

    @Test
    fun migratesVersion1DatabaseWithoutLosingData() = runBlocking {
        val file = File.createTempFile("aren-v1-", ".db").also { it.delete() }
        try {
            BundledSQLiteDriver().open(file.absolutePath).use { connection ->
                fun exec(sql: String) {
                    connection.prepare(sql).use { it.step() }
                }
                exec(
                    "CREATE TABLE IF NOT EXISTS `semesters` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                        "`startMonday` TEXT NOT NULL, `totalWeeks` INTEGER NOT NULL, `isActive` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                exec(
                    "CREATE TABLE IF NOT EXISTS `plan_blocks` (`id` TEXT NOT NULL, `semesterId` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, `weekday` INTEGER NOT NULL, `startMinute` INTEGER NOT NULL, " +
                        "`endMinute` INTEGER NOT NULL, `weekMask` INTEGER NOT NULL, `category` TEXT, `note` TEXT, " +
                        "`createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`semesterId`) " +
                        "REFERENCES `semesters`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                exec("CREATE INDEX IF NOT EXISTS `index_plan_blocks_semesterId` ON `plan_blocks` (`semesterId`)")
                exec(
                    "CREATE TABLE IF NOT EXISTS `one_offs` (`id` TEXT NOT NULL, `semesterId` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, `date` TEXT NOT NULL, `startMinute` INTEGER NOT NULL, " +
                        "`endMinute` INTEGER NOT NULL, `category` TEXT, `note` TEXT, `createdAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`), FOREIGN KEY(`semesterId`) REFERENCES `semesters`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                exec("CREATE INDEX IF NOT EXISTS `index_one_offs_semesterId` ON `one_offs` (`semesterId`)")
                exec(
                    "CREATE TABLE IF NOT EXISTS `todos` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `note` TEXT, " +
                        "`dueDate` TEXT, `dueMinute` INTEGER, `priority` INTEGER NOT NULL, " +
                        "`estimatedMinutes` INTEGER NOT NULL, `status` TEXT NOT NULL, `xpAwarded` INTEGER NOT NULL, " +
                        "`completedAt` INTEGER, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                exec("CREATE INDEX IF NOT EXISTS `index_todos_status` ON `todos` (`status`)")
                exec("CREATE INDEX IF NOT EXISTS `index_todos_dueDate` ON `todos` (`dueDate`)")
                exec(
                    "CREATE TABLE IF NOT EXISTS `xp_logs` (`id` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "`delta` INTEGER NOT NULL, `reason` TEXT NOT NULL, `todoId` TEXT, `totalAfter` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                exec("CREATE INDEX IF NOT EXISTS `index_xp_logs_todoId` ON `xp_logs` (`todoId`)")
                exec("CREATE INDEX IF NOT EXISTS `index_xp_logs_createdAt` ON `xp_logs` (`createdAt`)")
                exec(
                    "INSERT INTO `semesters` (`id`,`name`,`startMonday`,`totalWeeks`,`isActive`,`createdAt`) " +
                        "VALUES ('s1','旧学期','2026-09-07',20,1,0)"
                )
                exec(
                    "INSERT INTO `todos` (`id`,`title`,`note`,`dueDate`,`dueMinute`,`priority`," +
                        "`estimatedMinutes`,`status`,`xpAwarded`,`completedAt`,`createdAt`) " +
                        "VALUES ('t1','旧待办','16:00-17:00','2026-12-08',1439,2,60,'OPEN',0,NULL,0)"
                )
                exec("PRAGMA user_version = 1")
            }

            val db = Room.databaseBuilder<ArenDatabase>(name = file.absolutePath)
                .setDriver(BundledSQLiteDriver())
                .addMigrations(MIGRATION_1_2)
                .build()
            try {
                val semester = db.semesterDao().getActive()
                assertNotNull(semester)
                assertEquals("旧学期", semester.name)
                assertEquals("2026-09-07", semester.startMonday)

                val old = db.todoDao().getById("t1")
                assertNotNull(old)
                assertEquals("旧待办", old.title)
                assertEquals(2, old.priority)
                assertEquals(60, old.estimatedMinutes)
                assertEquals("OPEN", old.status)
                assertNull(old.plannedStartMinute, "迁移后旧数据计划时段应为空")
                assertNull(old.plannedEndMinute)

                db.todoDao().insert(
                    old.copy(id = "t2", plannedStartMinute = 16 * 60, plannedEndMinute = 17 * 60)
                )
                assertEquals(17 * 60, db.todoDao().getById("t2")?.plannedEndMinute)
            } finally {
                db.close()
            }
        } finally {
            file.delete()
            File(file.path + "-wal").delete()
            File(file.path + "-shm").delete()
        }
    }

    /** 模拟 1.1.0 之前导入的旧数据：note 里有时间，planned 为空。 */
    @Test
    fun backfillsLegacyPlannedTimeOnceOnly() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder<ArenDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        try {
            val dao = db.todoDao()
            dao.insert(legacyTodo(id = "legacy", note = "16:00-17:00"))
            dao.insert(
                legacyTodo(
                    id = "already",
                    note = "19:30-21:00",
                    plannedStart = 19 * 60 + 30,
                    plannedEnd = 21 * 60
                )
            )
            dao.insert(legacyTodo(id = "blank", note = ""))
            dao.insert(legacyTodo(id = "unparsable", note = "晚上再说"))

            var done = false
            val runner = PlannedTimeBackfillRunner(
                service = PlannedTimeBackfillService(db),
                isDone = { done },
                markDone = { done = true }
            )

            assertEquals(1, runner.runIfNeeded(), "只回填 note 可解析的旧待办")

            val legacy = dao.getById("legacy")
            assertNotNull(legacy)
            assertEquals(16 * 60, legacy.plannedStartMinute)
            assertEquals(17 * 60, legacy.plannedEndMinute)
            assertEquals("16:00-17:00", legacy.note, "备注原文必须保留")
            assertEquals(19 * 60 + 30, dao.getById("already")?.plannedStartMinute, "已有计划时段不得覆盖")
            assertNull(dao.getById("blank")?.plannedStartMinute)
            assertNull(dao.getById("unparsable")?.plannedStartMinute)
            assertTrue(done, "成功后应写入一次性标记")

            // 第二次启动：即使又出现旧数据，也不能再跑一次。
            dao.insert(legacyTodo(id = "later", note = "19:30-21:00"))
            assertEquals(0, runner.runIfNeeded())
            assertNull(dao.getById("later")?.plannedStartMinute, "第二次启动不得重复执行回填")
        } finally {
            db.close()
        }
    }

    private fun legacyTodo(
        id: String,
        note: String?,
        plannedStart: Int? = null,
        plannedEnd: Int? = null
    ) = TodoEntity(
        id = id,
        title = "旧待办 $id",
        note = note,
        dueDate = "2026-12-08",
        dueMinute = 1439,
        plannedStartMinute = plannedStart,
        plannedEndMinute = plannedEnd,
        priority = 2,
        estimatedMinutes = 60,
        status = "OPEN",
        xpAwarded = 0,
        completedAt = null,
        createdAt = 0L
    )
}
