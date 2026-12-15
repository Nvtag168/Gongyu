package com.ren.gongyu.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.ren.gongyu.data.db.ArenDatabase
import com.ren.gongyu.data.db.SemesterEntity
import com.ren.gongyu.data.db.TodoEntity
import com.ren.gongyu.domain.WeekMask
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 示例数据与删除规则的回归测试：
 * - 示例只用 seed- 前缀识别，清除不碰用户记录；
 * - 删待办不扣回已结算经验，只解除经验流水里的关联；
 * - 撤销能把整条待办写回去。
 */
class SampleDataJvmTest {

    private fun newDb(): ArenDatabase = Room.inMemoryDatabaseBuilder<ArenDatabase>()
        .setDriver(BundledSQLiteDriver())
        .build()

    private fun userTodo(id: String = "user-todo") = TodoEntity(
        id = id,
        title = "用户自己的待办",
        note = null,
        dueDate = "2026-12-14",
        dueMinute = 20 * 60,
        plannedStartMinute = null,
        plannedEndMinute = null,
        priority = 1,
        estimatedMinutes = 30,
        status = "OPEN",
        xpAwarded = 0,
        completedAt = null,
        createdAt = 1L
    )

    private fun userSemester(id: String = "user-sem") = SemesterEntity(
        id = id,
        name = "我的学期",
        startMonday = "2026-09-07",
        totalWeeks = 20,
        isActive = 1,
        createdAt = 1L
    )

    @Test
    fun loadCreatesRecognizableSamplesWithoutTouchingUserData() = runBlocking {
        val db = newDb()
        try {
            db.todoDao().insert(userTodo())
            db.semesterDao().insert(userSemester())

            val today = LocalDate(2026, 12, 14) // 周一
            val result = SampleDataService(db).load(today)

            assertEquals(5, result.todos)
            assertEquals(3, result.planBlocks)
            assertEquals(1, result.oneOffs)
            assertEquals("示例学期", result.semesterName)

            // 用户数据一条不少，只是当前学期暂时切到示例学期。
            assertNotNull(db.todoDao().getById("user-todo"))
            assertEquals("我的学期", db.semesterDao().getById("user-sem")?.name)
            assertEquals("示例学期", db.semesterDao().getActive()?.name)

            val seedTodos = db.todoDao().getAll().filter { SampleDataService.isSeedId(it.id) }
            assertEquals(5, seedTodos.size)
            assertEquals(today.toString(), seedTodos.first { it.id.endsWith("todo-1") }.dueDate)

            val seedBlocks = db.planBlockDao().getAll().filter { SampleDataService.isSeedId(it.id) }
            assertEquals(3, seedBlocks.size)
            assertTrue(seedBlocks.all { it.semesterId == SampleDataService.SEED_SEMESTER_ID })
            assertTrue(seedBlocks.all { WeekMask.contains(it.weekMask, 1) }, "示例计划块应落在本周")

            val seedOneOffs = db.oneOffDao().getAll().filter { SampleDataService.isSeedId(it.id) }
            assertEquals(1, seedOneOffs.size)
            assertEquals(today.toString(), seedOneOffs.single().date)

            // 重复载入不产生第二份示例。
            SampleDataService(db).load(today)
            assertEquals(5, db.todoDao().getAll().count { SampleDataService.isSeedId(it.id) })
            assertEquals(3, db.planBlockDao().getAll().count { SampleDataService.isSeedId(it.id) })
            assertEquals(1, db.oneOffDao().getAll().count { SampleDataService.isSeedId(it.id) })
        } finally {
            db.close()
        }
    }

    @Test
    fun clearRemovesOnlySamplesAndRestoresUserSemester() = runBlocking {
        val db = newDb()
        try {
            db.todoDao().insert(userTodo())
            db.semesterDao().insert(userSemester())
            val service = SampleDataService(db)
            service.load(LocalDate(2026, 12, 14))

            val result = service.clear()

            assertEquals(5, result.todos)
            assertEquals(3, result.planBlocks)
            assertEquals(1, result.oneOffs)
            assertEquals(1, result.semesters)
            assertEquals(0, db.todoDao().getAll().count { SampleDataService.isSeedId(it.id) })
            assertEquals(0, db.planBlockDao().getAll().count { SampleDataService.isSeedId(it.id) })
            assertEquals(0, db.oneOffDao().getAll().count { SampleDataService.isSeedId(it.id) })
            assertNull(db.semesterDao().getById(SampleDataService.SEED_SEMESTER_ID))

            // 用户记录不动，并且原来的学期被切回当前学期。
            assertNotNull(db.todoDao().getById("user-todo"))
            assertEquals("我的学期", db.semesterDao().getActive()?.name)
        } finally {
            db.close()
        }
    }

    @Test
    fun clearKeepsSampleSemesterWhenUserAddedOwnBlocks() = runBlocking {
        val db = newDb()
        try {
            val service = SampleDataService(db)
            service.load(LocalDate(2026, 12, 14))
            val repo = ScheduleRepository(db)
            repo.addPlanBlock(
                semesterId = SampleDataService.SEED_SEMESTER_ID,
                title = "我自己加的课",
                weekday = 2,
                startMinute = 8 * 60,
                endMinute = 9 * 60,
                weekMask = WeekMask.range(1, 1),
                category = null,
                note = null
            )

            val result = service.clear()

            assertEquals(0, result.semesters, "示例学期里还有用户自己的计划块，不能连学期一起删")
            assertNotNull(db.semesterDao().getById(SampleDataService.SEED_SEMESTER_ID))
            assertEquals(3, result.planBlocks)
            assertTrue(db.planBlockDao().getAll().any { it.title == "我自己加的课" })
        } finally {
            db.close()
        }
    }

    @Test
    fun deleteTodoKeepsXpAndDetachesLogThenUndoRestores() = runBlocking {
        val db = newDb()
        try {
            val todo = userTodo()
            db.todoDao().insert(todo)
            val repo = TodoRepository(db)
            repo.toggleDone(todo.id, restDays = emptySet(), restDayBonus = true)

            val xpBefore = db.xpLogDao().total()
            assertTrue(xpBefore > 0)

            repo.deleteTodo(todo.id)

            assertNull(db.todoDao().getById(todo.id))
            assertEquals(xpBefore, db.xpLogDao().total(), "删除待办不得扣回已到手的经验")
            assertNull(db.xpLogDao().getAll().single().todoId, "经验流水不应留下悬空 todoId")

            repo.restoreTodo(todo)
            assertEquals("OPEN", db.todoDao().getById(todo.id)?.status)
        } finally {
            db.close()
        }
    }

    @Test
    fun updateTodoChangesTitleNoteAndDueDate() = runBlocking {
        val db = newDb()
        try {
            val todo = userTodo()
            db.todoDao().insert(todo)
            val repo = TodoRepository(db)

            repo.updateTodo(
                id = todo.id,
                title = "  改过的标题  ",
                note = "  ",
                dueDate = LocalDate(2026, 12, 20),
                dueMinute = 21 * 60
            )

            val updated = db.todoDao().getById(todo.id)
            assertNotNull(updated)
            assertEquals("改过的标题", updated.title)
            assertNull(updated.note, "备注留空应按 null 存")
            assertEquals("2026-12-20", updated.dueDate)
            assertEquals(21 * 60, updated.dueMinute)
            assertEquals("OPEN", updated.status, "改期不得改变完成状态")
            assertEquals(todo.xpAwarded, updated.xpAwarded)
        } finally {
            db.close()
        }
    }
}
