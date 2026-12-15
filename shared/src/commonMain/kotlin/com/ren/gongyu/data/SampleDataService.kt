package com.ren.gongyu.data

import com.ren.gongyu.data.db.ArenDatabase
import com.ren.gongyu.data.db.OneOffEntity
import com.ren.gongyu.data.db.PlanBlockEntity
import com.ren.gongyu.data.db.SemesterEntity
import com.ren.gongyu.data.db.TodoEntity
import com.ren.gongyu.data.db.writeTransaction
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.domain.WeekMask
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * 示例数据：一套 id 以 `seed-` 开头的待办 / 计划块 / 单次日程 + 一个示例学期。
 *
 * 识别方式只有一条：**id 前缀 `seed-`**（不额外加列，不动表结构）。
 * 「清除示例数据」只按这个前缀删，真实记录的 id 是 UUID，不会被误删。
 *
 * 学期处理：载入时新建（或重置）「示例学期」并设为当前学期，这样周视图能立刻看到示例；
 * 清除时如果示例学期里没有用户自己加的计划块 / 单次日程，就连同学期一起删，
 * 并把你原来最近的学期切回当前学期。
 */
class SampleDataService(private val db: ArenDatabase) {

    data class LoadResult(
        val todos: Int,
        val planBlocks: Int,
        val oneOffs: Int,
        val semesterName: String,
        val semesterCreated: Boolean
    )

    data class ClearResult(
        val todos: Int,
        val planBlocks: Int,
        val oneOffs: Int,
        val semesters: Int
    ) {
        val total: Int get() = todos + planBlocks + oneOffs + semesters
    }

    suspend fun load(today: LocalDate): LoadResult = db.writeTransaction {
        val now = Clock.System.now().toEpochMilliseconds()
        val semester = SemesterEntity(
            id = SEED_SEMESTER_ID,
            name = "示例学期",
            startMonday = DateWeeks.isoDate(DateWeeks.mondayOf(today)),
            totalWeeks = SEED_TOTAL_WEEKS,
            isActive = 1,
            createdAt = now
        )
        val existed = db.semesterDao().getById(SEED_SEMESTER_ID) != null
        db.semesterDao().clearActive()
        db.semesterDao().insert(semester)

        // 第 1 周就是本周，示例计划块落在最近 6 周里，打开周视图即可见。
        val mask = WeekMask.range(1, SEED_VISIBLE_WEEKS)

        val blocks = listOf(
            sampleBlock(semester.id, 1, "示例 · 早八课", 1, 8 * 60, 9 * 60 + 40, "STUDY", now, mask),
            sampleBlock(
                semester.id, 2, "示例 · 图书馆自习", 3, 19 * 60, 21 * 60, "STUDY", now, mask,
                note = "点开这块可以编辑或删除"
            ),
            sampleBlock(
                semester.id, 3, "示例 · 家教", 6, 10 * 60, 12 * 60, "TUTOR", now, mask,
                note = "示例计划块，删除不影响已完成的待办"
            )
        )
        val oneOffs = listOf(
            OneOffEntity(
                id = "${SEED_PREFIX}oneoff-1",
                semesterId = semester.id,
                title = "示例 · 单次日程：小组讨论",
                date = DateWeeks.isoDate(today),
                startMinute = 12 * 60 + 30,
                endMinute = 13 * 60 + 30,
                category = "OTHER",
                note = "单次日程只出现在它所在的那一周",
                createdAt = now
            )
        )
        val todos = listOf(
            sampleTodo(
                1, "示例 · 交实验报告", today, 22 * 60,
                plannedStart = 19 * 60, plannedEnd = 20 * 60,
                priority = 2, estimate = 60, note = "载入示例时生成，可在设置里清除", now = now
            ),
            sampleTodo(
                2, "示例 · 复习第三章", today.plus(1, DateTimeUnit.DAY), 21 * 60,
                priority = 1, estimate = 45, now = now
            ),
            sampleTodo(
                3, "示例 · 归还图书馆的书", today.plus(3, DateTimeUnit.DAY), 18 * 60,
                priority = 0, estimate = 15, now = now
            ),
            sampleTodo(
                4, "示例 · 约同学讨论选题", today.plus(8, DateTimeUnit.DAY), 20 * 60,
                priority = 1, estimate = 30, now = now
            ),
            sampleTodo(
                5, "示例 · 整理这周的笔记", null, null,
                priority = 0, estimate = 20, note = "没有截止日期，放在「以后」组", now = now
            )
        )

        // 固定 id + REPLACE：重复点「载入示例数据」不会产生第二份。
        db.planBlockDao().insertAll(blocks)
        db.oneOffDao().insertAll(oneOffs)
        db.todoDao().insertAll(todos)

        LoadResult(
            todos = todos.size,
            planBlocks = blocks.size,
            oneOffs = oneOffs.size,
            semesterName = semester.name,
            semesterCreated = !existed
        )
    }

    suspend fun clear(): ClearResult = db.writeTransaction {
        val todos = db.todoDao().deleteSeed()
        val blocks = db.planBlockDao().deleteSeed()
        val oneOffs = db.oneOffDao().deleteSeed()

        var semesters = 0
        val seedSemester = db.semesterDao().getById(SEED_SEMESTER_ID)
        if (seedSemester != null) {
            // 示例学期里如果有用户自己加的计划块 / 单次日程，保留学期，只删示例部分。
            val hasUserData =
                db.planBlockDao().getBySemester(seedSemester.id).any { !isSeedId(it.id) } ||
                    db.oneOffDao().getBySemester(seedSemester.id).any { !isSeedId(it.id) }
            if (!hasUserData) {
                db.semesterDao().deleteById(seedSemester.id)
                semesters = 1
            }
        }

        // 当前学期被清掉时，切回最近建过的非示例学期（有的话）。
        if (db.semesterDao().getActive() == null) {
            db.semesterDao().getAll()
                .filter { !isSeedId(it.id) }
                .maxByOrNull { it.createdAt }
                ?.let { db.semesterDao().update(it.copy(isActive = 1)) }
        }

        ClearResult(todos = todos, planBlocks = blocks, oneOffs = oneOffs, semesters = semesters)
    }

    private fun sampleBlock(
        semesterId: String,
        index: Int,
        title: String,
        weekday: Int,
        startMinute: Int,
        endMinute: Int,
        category: String?,
        now: Long,
        mask: Long,
        note: String? = null
    ) = PlanBlockEntity(
        id = "${SEED_PREFIX}block-$index",
        semesterId = semesterId,
        title = title,
        weekday = weekday,
        startMinute = startMinute,
        endMinute = endMinute,
        weekMask = mask,
        category = category,
        note = note,
        createdAt = now
    )

    private fun sampleTodo(
        index: Int,
        title: String,
        dueDate: LocalDate?,
        dueMinute: Int?,
        priority: Int,
        estimate: Int,
        now: Long,
        plannedStart: Int? = null,
        plannedEnd: Int? = null,
        note: String? = null
    ) = TodoEntity(
        id = "${SEED_PREFIX}todo-$index",
        title = title,
        note = note,
        dueDate = dueDate?.let { DateWeeks.isoDate(it) },
        dueMinute = dueMinute,
        plannedStartMinute = plannedStart,
        plannedEndMinute = plannedEnd,
        priority = priority,
        estimatedMinutes = estimate,
        status = "OPEN",
        xpAwarded = 0,
        completedAt = null,
        createdAt = now
    )

    companion object {
        const val SEED_PREFIX = "seed-"
        const val SEED_SEMESTER_ID = "${SEED_PREFIX}semester"
        private const val SEED_TOTAL_WEEKS = 20
        private const val SEED_VISIBLE_WEEKS = 6

        fun isSeedId(id: String): Boolean = id.startsWith(SEED_PREFIX)
    }
}
