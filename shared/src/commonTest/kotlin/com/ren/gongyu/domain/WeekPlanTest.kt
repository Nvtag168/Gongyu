package com.ren.gongyu.domain

import com.ren.gongyu.data.db.OneOffEntity
import com.ren.gongyu.data.db.PlanBlockEntity
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeekPlanTest {

    private val start = LocalDate(2026, 9, 7)

    @Test
    fun planBlockFilteredByWeekMask() {
        val block = PlanBlockEntity(
            id = "b1",
            semesterId = "s1",
            title = "家教",
            weekday = 3,
            startMinute = 19 * 60,
            endMinute = 21 * 60,
            weekMask = WeekMask.range(14, 19),
            category = "TUTOR",
            note = null,
            createdAt = 0
        )
        val week14 = WeekPlan.expand(listOf(block), emptyList(), start, 14)
        assertEquals(1, week14.size)
        assertEquals(LocalDate(2026, 12, 9), week14.first().date)
        assertEquals(1, WeekPlan.expand(listOf(block), emptyList(), start, 19).size)
        assertTrue(WeekPlan.expand(listOf(block), emptyList(), start, 13).isEmpty())
        assertTrue(WeekPlan.expand(listOf(block), emptyList(), start, 20).isEmpty())
    }

    @Test
    fun sundayIsExpandedAsDaySeven() {
        val block = PlanBlockEntity(
            id = "b7",
            semesterId = "s1",
            title = "周日安排",
            weekday = 7,
            startMinute = 19 * 60,
            endMinute = 20 * 60,
            weekMask = WeekMask.range(14, 19),
            category = "STUDY",
            note = null,
            createdAt = 0
        )
        val week14 = WeekPlan.expand(listOf(block), emptyList(), start, 14)
        assertEquals(1, week14.size)
        assertEquals(7, week14.first().weekday)
        assertEquals(LocalDate(2026, 12, 13), week14.first().date)
    }

    @Test
    fun oneOffPlacedInItsWeek() {
        val oneOff = OneOffEntity(
            id = "o1",
            semesterId = "s1",
            title = "临时安排",
            date = "2026-12-25",
            startMinute = 9 * 60 + 50,
            endMinute = 12 * 60 + 15,
            category = "OTHER",
            note = null,
            createdAt = 0
        )
        val week16 = WeekPlan.expand(emptyList(), listOf(oneOff), start, 16)
        assertEquals(1, week16.size)
        assertEquals(5, week16.first().weekday)
        assertTrue(WeekPlan.expand(emptyList(), listOf(oneOff), start, 15).isEmpty())
    }
}
