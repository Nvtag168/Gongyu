package com.ren.gongyu.domain

import com.ren.gongyu.data.db.TodoEntity
import kotlin.test.Test
import kotlin.test.assertEquals

class TodoSortingTest {

    private fun todo(
        id: String,
        plannedStart: Int?,
        dueMinute: Int? = 1439,
        title: String = id
    ) = TodoEntity(
        id = id,
        title = title,
        note = null,
        dueDate = "2026-12-08",
        dueMinute = dueMinute,
        plannedStartMinute = plannedStart,
        plannedEndMinute = plannedStart?.plus(60),
        priority = 1,
        estimatedMinutes = 30,
        status = "OPEN",
        xpAwarded = 0,
        completedAt = null,
        createdAt = 0L
    )

    @Test
    fun plannedFirstThenDueTimeThenTitle() {
        val rows = listOf(
            todo("no-plan-late", null, dueMinute = 21 * 60),
            todo("plan-19", 19 * 60, dueMinute = 23 * 60),
            todo("plan-9", 9 * 60, dueMinute = 23 * 60),
            todo("plan-9-b", 9 * 60, dueMinute = 10 * 60, title = "B"),
            todo("no-plan-early", null, dueMinute = 8 * 60)
        )
        val sorted = rows.sortedWith(TodoSorting.dailyComparator()).map { it.id }
        assertEquals(
            listOf("plan-9-b", "plan-9", "plan-19", "no-plan-early", "no-plan-late"),
            sorted
        )
    }
}
