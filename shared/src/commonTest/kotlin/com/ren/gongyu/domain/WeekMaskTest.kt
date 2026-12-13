package com.ren.gongyu.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WeekMaskTest {

    @Test
    fun range1to16() {
        val mask = WeekMask.range(1, 16)
        assertEquals(0xFFFFL, mask)
        assertEquals(16, WeekMask.count(mask))
    }

    @Test
    fun odd1to16() {
        assertEquals(0x5555L, WeekMask.odd(1, 16))
        assertEquals(8, WeekMask.count(WeekMask.odd(1, 16)))
    }

    @Test
    fun even2to16() {
        assertEquals(0xAAAAL, WeekMask.even(2, 16))
        assertEquals(8, WeekMask.count(WeekMask.even(2, 16)))
    }

    @Test
    fun skipWeekCount() {
        val mask = WeekMask.range(1, 16) and WeekMask.bit(4).inv() and WeekMask.bit(5).inv()
        assertEquals(14, WeekMask.count(mask))
        assertFalse(WeekMask.contains(mask, 4))
        assertFalse(WeekMask.contains(mask, 5))
    }

    @Test
    fun totalWeeks20ExpansionTruncatedButStorageUntouched() {
        val mask = WeekMask.range(1, 30)
        val weeks = WeekMask.weeks(mask, maxWeek = 20)
        assertEquals(1..20, weeks.first()..weeks.last())
        assertEquals(20, weeks.size)
        // 存储值仍保留第 21–30 周
        assertTrue(WeekMask.contains(mask, 25))
        assertEquals(30, WeekMask.count(mask))
    }
}
