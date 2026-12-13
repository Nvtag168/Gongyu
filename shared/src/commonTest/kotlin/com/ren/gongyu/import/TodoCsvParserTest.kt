package com.ren.gongyu.import

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TodoCsvParserTest {

    @Test
    fun parsesTodoRowsWithDefaults() {
        val text = """
            "标题","截止日期","预计分钟","优先级","备注"
            "斜视矫正训练","2026-12-07","60","普通","16:00-17:00"
            "统计学复习（跟新课）","2026-12-07","90","高","19:30-21:00"
            "读书","2026-12-08","","",""
        """.trimIndent()
        val csv = CsvParser.parse(text)
        val rows = TodoCsvParser.buildRows(csv, defaultEstimateMinutes = 30)
        assertEquals(3, rows.size)
        rows.forEach { assertNull(it.error) }
        assertEquals(60, rows[0].estimatedMinutes)
        assertEquals(2, rows[1].priority)
        assertEquals(1, rows[2].priority)
        assertEquals("OPEN", rows[2].status)
        assertEquals(1439, rows[2].effectiveDueMinute())
        assertEquals(null, rows[2].dueMinute)
    }

    @Test
    fun invalidPriorityReported() {
        val text = """
            标题,截止日期,优先级,状态
            测试,2026-12-09,紧急,OPEN
        """.trimIndent()
        val csv = CsvParser.parse(text)
        val rows = TodoCsvParser.buildRows(csv, 30)
        assertNotNull(rows.first().error)
    }

    @Test
    fun invalidDateReported() {
        val text = "标题,截止日期\n测试,2026-13-40\n"
        val csv = CsvParser.parse(text)
        val rows = TodoCsvParser.buildRows(csv, 30)
        assertNotNull(rows.first().error)
    }

    @Test
    fun missingHeaderColumnsReported() {
        val text = "名称,日期\n测试,2026-12-09\n"
        val csv = CsvParser.parse(text)
        // “日期”能识别为截止日期，但缺少“标题”列
        assertEquals("表头缺少「标题」列", TodoCsvParser.headerError(csv))
    }
}
