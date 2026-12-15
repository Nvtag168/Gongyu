package com.ren.gongyu.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WeekLayoutRulesTest {

    @Test
    fun compactBranchUses600DpBoundary() {
        assertTrue(WeekLayoutRules.isCompact(360f))
        assertTrue(WeekLayoutRules.isCompact(599.9f))
        assertFalse(WeekLayoutRules.isCompact(600f))
        assertFalse(WeekLayoutRules.isCompact(800f))
    }

    @Test
    fun blockWidthCapsAt200AndSplitsOverlaps() {
        assertEquals(200f, WeekLayoutRules.blockWidth(availableDp = 500f, slotCount = 1), "单块最大 200dp")
        assertEquals(75f, WeekLayoutRules.blockWidth(availableDp = 75f, slotCount = 1), "窄列保持原宽")
        assertEquals(149f, WeekLayoutRules.blockWidth(availableDp = 300f, slotCount = 2), "两块并排各 149dp")
        assertEquals(36.5f, WeekLayoutRules.blockWidth(availableDp = 75f, slotCount = 2))
        assertEquals(0f, WeekLayoutRules.blockWidth(availableDp = 0f, slotCount = 1))
    }

    @Test
    fun daySwipeMovesWithinWeek() {
        assertEquals(4, WeekLayoutRules.shiftDay(3, dxDp = -40f), "左滑下一天")
        assertEquals(2, WeekLayoutRules.shiftDay(3, dxDp = 40f), "右滑上一天")
        assertEquals(3, WeekLayoutRules.shiftDay(3, dxDp = -39f), "未过阈值不动")
        assertEquals(7, WeekLayoutRules.shiftDay(7, dxDp = -100f), "周日不能再往后")
        assertEquals(1, WeekLayoutRules.shiftDay(1, dxDp = 100f), "周一不能再往前")
    }

    @Test
    fun defaultDayFollowsTodayWeekday() {
        assertEquals(3, WeekLayoutRules.defaultDay(3))
        assertEquals(7, WeekLayoutRules.defaultDay(9))
        assertEquals(1, WeekLayoutRules.defaultDay(0))
    }

    @Test
    fun hiddenWeekendStopsAtFriday() {
        assertEquals(5, WeekLayoutRules.shiftDay(5, dxDp = -40f, lastDay = 5), "周五不能再往后")
        assertEquals(4, WeekLayoutRules.shiftDay(5, dxDp = 40f, lastDay = 5), "隐藏周末仍能往前")
        assertEquals(5, WeekLayoutRules.shiftDay(7, dxDp = -40f, lastDay = 5), "周末被夹回周五")
        assertEquals(5, WeekLayoutRules.defaultDay(6, showWeekend = false), "周六落到周五")
        assertEquals(5, WeekLayoutRules.defaultDay(7, showWeekend = false), "周日落到周五")
        assertEquals(3, WeekLayoutRules.defaultDay(3, showWeekend = false))
    }
}
