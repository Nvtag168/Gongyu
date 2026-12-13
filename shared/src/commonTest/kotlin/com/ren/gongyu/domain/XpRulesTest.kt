package com.ren.gongyu.domain

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class XpRulesTest {

    private val completed = LocalDateTime(2026, 12, 7, 12, 0)

    @Test
    fun normalOnTime() {
        assertEquals(15, XpRules.calculate(1, null, null, completed, false, true))
    }

    @Test
    fun highPriorityOnTime() {
        assertEquals(20, XpRules.calculate(2, "2026-12-07", 720, completed, false, true))
    }

    @Test
    fun lateLosesTimelyBonus() {
        assertEquals(10, XpRules.calculate(1, "2026-12-07", 600, completed, false, true))
        assertEquals(15, XpRules.calculate(2, "2026-12-07", 600, completed, false, true))
    }

    @Test
    fun restDayDouble() {
        assertEquals(30, XpRules.calculate(1, "2026-12-07", 720, completed, true, true))
        assertEquals(15, XpRules.calculate(1, "2026-12-07", 720, completed, true, false))
    }

    @Test
    fun levelBoundaries() {
        assertEquals(1, XpRules.level(0))
        assertEquals(1, XpRules.level(49))
        assertEquals(2, XpRules.level(50))
        assertEquals(2, XpRules.level(199))
        assertEquals(3, XpRules.level(200))
    }

    @Test
    fun restDayDetection() {
        assertTrue(XpRules.isRestDay(kotlinx.datetime.LocalDate(2026, 12, 12), setOf(6, 7)))
        assertFalse(XpRules.isRestDay(kotlinx.datetime.LocalDate(2026, 12, 11), setOf(6, 7)))
    }
}
