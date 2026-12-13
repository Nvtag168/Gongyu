package com.ren.gongyu.domain

import com.ren.gongyu.data.db.TodoEntity
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals

class OverviewStatsTest {

    private val tz = TimeZone.currentSystemDefault()

    private fun todo(
        id: String,
        dueDate: String? = null,
        status: String = "OPEN",
        completedOn: LocalDate? = null
    ) = TodoEntity(
        id = id,
        title = "待办 $id",
        note = null,
        dueDate = dueDate,
        dueMinute = null,
        plannedStartMinute = null,
        plannedEndMinute = null,
        priority = 1,
        estimatedMinutes = 30,
        status = status,
        xpAwarded = 0,
        completedAt = completedOn?.let {
            LocalDateTime(it, LocalTime(12, 0)).toInstant(tz).toEpochMilliseconds()
        },
        createdAt = 0L
    )

    private val today = LocalDate(2026, 12, 9)

    @Test
    fun completedAndTotalToday() {
        val todos = listOf(
            todo("a", dueDate = today.toString(), status = "DONE", completedOn = today),
            todo("b", dueDate = today.toString(), status = "DONE", completedOn = today),
            todo("c", dueDate = today.toString()),
            todo("d", dueDate = "2026-12-08", status = "DONE", completedOn = today),
            todo("e", dueDate = "2026-12-10")
        )
        assertEquals(3, OverviewStats.completedToday(todos, today))
        assertEquals(3, OverviewStats.dueOn(todos, today))
        assertEquals(3, OverviewStats.totalToday(todos, today))
    }

    @Test
    fun streakCountsConsecutiveDaysEndingToday() {
        val todos = listOf(
            todo("a", status = "DONE", completedOn = today),
            todo("b", status = "DONE", completedOn = LocalDate(2026, 12, 8)),
            todo("c", status = "DONE", completedOn = LocalDate(2026, 12, 7)),
            todo("d", status = "DONE", completedOn = LocalDate(2026, 12, 5))
        )
        assertEquals(3, OverviewStats.streakDays(todos, today))
        assertEquals(0, OverviewStats.streakDays(emptyList(), today))
        assertEquals(0, OverviewStats.streakDays(todos, LocalDate(2026, 12, 10)))
    }

    @Test
    fun weekCountsReturnsSevenBars() {
        val monday = LocalDate(2026, 12, 7)
        val todos = listOf(
            todo("a", status = "DONE", completedOn = LocalDate(2026, 12, 7)),
            todo("b", status = "DONE", completedOn = LocalDate(2026, 12, 9)),
            todo("c", status = "DONE", completedOn = LocalDate(2026, 12, 9)),
            todo("d", status = "DONE", completedOn = LocalDate(2026, 12, 13)),
            todo("e", status = "OPEN", completedOn = LocalDate(2026, 12, 9))
        )
        assertEquals(listOf(1, 0, 2, 0, 0, 0, 1), OverviewStats.weekCounts(todos, monday))
    }
}
