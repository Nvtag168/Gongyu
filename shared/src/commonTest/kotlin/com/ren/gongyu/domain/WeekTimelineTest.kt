package com.ren.gongyu.domain

import com.ren.gongyu.data.db.TodoEntity
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeekTimelineTest {

    private fun todo(
        id: String,
        dueDate: String? = "2026-12-09",
        plannedStart: Int? = null,
        plannedEnd: Int? = null,
        status: String = "OPEN"
    ) = TodoEntity(
        id = id,
        title = "待办 $id",
        note = null,
        dueDate = dueDate,
        dueMinute = null,
        plannedStartMinute = plannedStart,
        plannedEndMinute = plannedEnd,
        priority = 1,
        estimatedMinutes = 30,
        status = status,
        xpAwarded = 0,
        completedAt = null,
        createdAt = 0L
    )

    private fun plan(
        title: String,
        start: Int,
        end: Int
    ) = WeekPlanItem(
        title = title,
        weekday = 3,
        date = LocalDate(2026, 12, 9),
        startMinute = start,
        endMinute = end,
        category = "STUDY",
        note = null,
        fromOneOff = false
    )

    @Test
    fun blockPositionAndMinimumHeight() {
        assertEquals(560f, WeekTimeline.topDp(16 * 60), "16:00 距 6:00 共 10 小时")
        assertEquals(0f, WeekTimeline.topDp(5 * 60), "早于 6:00 夹到顶部")
        assertEquals(56f, WeekTimeline.heightDp(16 * 60, 17 * 60))
        assertEquals(28f, WeekTimeline.heightDp(16 * 60, 16 * 60 + 10), "不足 28dp 按 28dp")
        assertEquals(28f, WeekTimeline.heightDp(16 * 60, 16 * 60))
    }

    @Test
    fun todoBlocksOnlyUseTimedTodosOfThatDate() {
        val todos = listOf(
            todo("a", plannedStart = 16 * 60, plannedEnd = 17 * 60),
            todo("b", plannedStart = 19 * 60 + 30, plannedEnd = 21 * 60, status = "DONE"),
            todo("no-time", plannedStart = null, plannedEnd = null),
            todo("other-day", dueDate = "2026-12-10", plannedStart = 16 * 60, plannedEnd = 17 * 60)
        )
        val blocks = WeekTimeline.todoBlocksForDate(todos, LocalDate(2026, 12, 9))
        assertEquals(2, blocks.size)
        assertEquals("a", blocks[0].todoId)
        assertEquals(WeekBlockKind.TODO, blocks[0].kind)
        assertEquals(false, blocks[0].done)
        assertTrue(blocks[1].done)
        assertEquals(19 * 60 + 30, blocks[1].startMinute)
        assertNull(WeekTimeline.todoBlock(todo("x")))
    }

    @Test
    fun untimedCountGroupsByDate() {
        val date = LocalDate(2026, 12, 9)
        val todos = listOf(
            todo("a", plannedStart = 16 * 60, plannedEnd = 17 * 60),
            todo("b"),
            todo("c", status = "DONE"),
            todo("d", dueDate = "2026-12-10")
        )
        assertEquals(2, WeekTimeline.untimedTodoCountForDate(todos, date))
        assertEquals(0, WeekTimeline.untimedTodoCountForDate(todos, LocalDate(2026, 12, 8)))
    }

    @Test
    fun overlappingPlanAndTodoShareTwoColumns() {
        val groups = WeekTimeline.arrange(
            listOf(
                WeekTimeline.planBlock(plan("上课", 16 * 60, 17 * 60)),
                WeekTimeline.todoBlock(todo("a", plannedStart = 16 * 60 + 30, plannedEnd = 17 * 60 + 30))!!,
                WeekTimeline.planBlock(plan("复习", 16 * 60 + 45, 18 * 60))
            )
        )
        assertEquals(1, groups.size)
        assertEquals(1, groups[0].hiddenCount)
        assertEquals(2, groups[0].placements.size)
        assertEquals(0, groups[0].placements[0].slot)
        assertEquals(1, groups[0].placements[1].slot)
        assertEquals("上课", groups[0].placements[0].block.title)
    }

    @Test
    fun sameStartPlanComesBeforeTodo() {
        val groups = WeekTimeline.arrange(
            listOf(
                WeekTimeline.todoBlock(todo("a", plannedStart = 16 * 60, plannedEnd = 17 * 60))!!,
                WeekTimeline.planBlock(plan("上课", 16 * 60, 17 * 60))
            )
        )
        assertEquals(1, groups.size)
        assertEquals(WeekBlockKind.PLAN, groups[0].placements[0].block.kind)
        assertEquals(WeekBlockKind.TODO, groups[0].placements[1].block.kind)
    }

    @Test
    fun nonOverlappingBlocksStayFullWidth() {
        val groups = WeekTimeline.arrange(
            listOf(
                WeekTimeline.planBlock(plan("上课", 8 * 60, 9 * 60)),
                WeekTimeline.todoBlock(todo("a", plannedStart = 10 * 60, plannedEnd = 11 * 60))!!
            )
        )
        assertEquals(2, groups.size)
        assertEquals(0, groups[0].placements[0].slot)
        assertEquals(0, groups[1].placements[0].slot)
        assertEquals(0, groups[0].hiddenCount)
    }

    @Test
    fun todoBlockKeepsClickMapping() {
        val block = WeekTimeline.todoBlock(todo("click-me", plannedStart = 9 * 60, plannedEnd = 10 * 60))
        assertNotNull(block)
        assertEquals("click-me", block.todoId, "点击块要能映射回今日条目")
        assertEquals(WeekBlockKind.TODO, block.kind)
    }

    @Test
    fun timelineKeepsBottomPadding() {
        assertEquals(16f, WeekTimeline.TIMELINE_BOTTOM_PADDING_DP, "面板底部留白 16dp")
        assertEquals(12f, WeekTimeline.BLOCK_RADIUS_DP, "块圆角 12dp")
        assertEquals(0.40f, WeekTimeline.BLOCK_HIGHLIGHT_ALPHA, "顶部内高光 40%")
    }
}
