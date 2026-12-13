package com.ren.gongyu.import

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeekExpressionTest {

    @Test
    fun plainRange() {
        val r = WeekExpression.parse("14-19", 20)
        assertNull(r.error)
        assertEquals(6, com.ren.gongyu.domain.WeekMask.count(r.mask!!))
        assertTrue(com.ren.gongyu.domain.WeekMask.contains(r.mask!!, 14))
        assertTrue(com.ren.gongyu.domain.WeekMask.contains(r.mask!!, 19))
        assertTrue(!com.ren.gongyu.domain.WeekMask.contains(r.mask!!, 20))
    }

    @Test
    fun rangeWithWeekSuffix() {
        val r = WeekExpression.parse("1-16周", 19)
        assertNull(r.error)
        assertEquals(16, com.ren.gongyu.domain.WeekMask.count(r.mask!!))
    }

    @Test
    fun oddRange() {
        val r = WeekExpression.parse("1-16单", 19)
        assertNull(r.error)
        assertEquals(8, com.ren.gongyu.domain.WeekMask.count(r.mask!!))
        assertTrue(com.ren.gongyu.domain.WeekMask.contains(r.mask!!, 1))
        assertTrue(!com.ren.gongyu.domain.WeekMask.contains(r.mask!!, 2))
    }

    @Test
    fun evenRangeWithParens() {
        val r = WeekExpression.parse("2-16(双)", 19)
        assertNull(r.error)
        assertEquals(8, com.ren.gongyu.domain.WeekMask.count(r.mask!!))
        assertTrue(com.ren.gongyu.domain.WeekMask.contains(r.mask!!, 16))
    }

    @Test
    fun commaList() {
        val r = WeekExpression.parse("1,3,5-9", 19)
        assertNull(r.error)
        assertEquals(7, com.ren.gongyu.domain.WeekMask.count(r.mask!!))
    }

    @Test
    fun outOfRangeIgnoredWithWarning() {
        val r = WeekExpression.parse("14-25", 19)
        assertNull(r.error)
        assertEquals(6, com.ren.gongyu.domain.WeekMask.count(r.mask!!))
        assertTrue(r.warning!!.contains("6"))
    }

    @Test
    fun invalid() {
        assertTrue(WeekExpression.parse("abc", 19).error != null)
        assertTrue(WeekExpression.parse("10-5", 19).error != null)
    }
}
