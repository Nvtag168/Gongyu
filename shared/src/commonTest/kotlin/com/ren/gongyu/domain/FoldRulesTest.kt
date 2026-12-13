package com.ren.gongyu.domain

import com.ren.gongyu.data.db.TodoEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FoldRulesTest {

    private fun todo(id: String, status: String) = TodoEntity(
        id = id,
        title = "待办 $id",
        note = null,
        dueDate = null,
        dueMinute = null,
        plannedStartMinute = null,
        plannedEndMinute = null,
        priority = 1,
        estimatedMinutes = 30,
        status = status,
        xpAwarded = 0,
        completedAt = null,
        createdAt = 0L
    )

    @Test
    fun threeOrFewerHasNoToggle() {
        assertFalse(FoldRules.of(0).showToggle)
        assertFalse(FoldRules.of(3).showToggle)
        assertEquals(3, FoldRules.of(3).visibleCount)
        assertEquals(0, FoldRules.of(3).hiddenCount)
    }

    @Test
    fun moreThanThreeShowsCorrectHiddenCount() {
        assertEquals(2, FoldRules.of(5).hiddenCount)
        assertEquals(1, FoldRules.of(4).hiddenCount)
        assertTrue(FoldRules.of(4).showToggle)
    }

    @Test
    fun completedTodosDoNotCountTowardHidden() {
        val todos = (1..4).map { todo("open-$it", "OPEN") } +
            (1..5).map { todo("done-$it", "DONE") }
        val result = FoldRules.forOpenTodos(todos)
        assertEquals(3, result.visibleCount)
        assertEquals(1, result.hiddenCount)
        assertTrue(result.showToggle)
    }

    @Test
    fun stackShowsThreeWhenCollapsedAndAllWhenExpanded() {
        assertEquals(3, FoldRules.visibleWhen(5, expanded = false), "收起态只堆叠 3 张")
        assertEquals(5, FoldRules.visibleWhen(5, expanded = true), "展开态显示全部")
        assertEquals(2, FoldRules.visibleWhen(2, expanded = false), "不足 3 张时全部显示")
        assertEquals(0, FoldRules.visibleWhen(0, expanded = false))
    }
}
