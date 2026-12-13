package com.ren.gongyu.import

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlannedTimeParserTest {

    private fun range(text: String?) = PlannedTimeParser.parse(text)

    @Test
    fun parsesCommonRangeFormats() {
        assertEquals(PlannedTimeRange(16 * 60, 17 * 60), range("16:00-17:00"))
        assertEquals(PlannedTimeRange(19 * 60 + 30, 21 * 60), range("19:30-21:00"))
        assertEquals(PlannedTimeRange(9 * 60, 10 * 60 + 30), range("9:00~10:30"))
        assertEquals(PlannedTimeRange(19 * 60 + 30, 21 * 60), range("19:30—21:00"))
        assertEquals(PlannedTimeRange(19 * 60 + 30, 21 * 60), range("19:30–21:00"))
    }

    @Test
    fun parsesFullWidthAndCrossNoon() {
        assertEquals(PlannedTimeRange(16 * 60, 17 * 60), range("16：00－17：00"))
        assertEquals(PlannedTimeRange(9 * 60, 13 * 60 + 30), range("9：00～13：30"))
        assertEquals(PlannedTimeRange(16 * 60, 17 * 60), range("空堂 16:00-17:00 做完"))
    }

    @Test
    fun ignoresUnrecognizedOrInvalidText() {
        assertNull(range(null))
        assertNull(range(""))
        assertNull(range("午饭后"))
        assertNull(range("睡前"))
        assertNull(range("空堂"))
        assertNull(range("待定"))
        assertNull(range("25:00-26:00"))
        assertNull(range("17:00-16:00"))
        assertNull(range("16:70-17:80"))
    }
}
