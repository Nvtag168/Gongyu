package com.ren.gongyu.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DateWeeksTest {

    private val start = LocalDate.parse("2026-09-07")

    @Test
    fun startMondayIsMonday() {
        assertEquals(1, start.dayOfWeek.isoDayNumber)
        assertEquals(start, DateWeeks.mondayOf(start))
    }

    @Test
    fun weekOfDate() {
        assertEquals(14, DateWeeks.weekOf(LocalDate.parse("2026-12-08"), start, 19))
        assertEquals(1, DateWeeks.weekOf(LocalDate.parse("2026-09-13"), start, 19))
        assertNull(DateWeeks.weekOf(LocalDate.parse("2027-02-01"), start, 19))
    }

    @Test
    fun mondayAndSundayOfWeek() {
        val (monday, sunday) = DateWeeks.weekRange(start, 14)
        assertEquals(LocalDate.parse("2026-12-07"), monday)
        assertEquals(LocalDate.parse("2026-12-13"), sunday)
        assertEquals(LocalDate.parse("2026-12-09"), DateWeeks.dateOf(start, 14, 3))
    }

    @Test
    fun alignNonMonday() {
        assertEquals(start, DateWeeks.alignToMonday(LocalDate.parse("2026-09-10")))
    }
}
