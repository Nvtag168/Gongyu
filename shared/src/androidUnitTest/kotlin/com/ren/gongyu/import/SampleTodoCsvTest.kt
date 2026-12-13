package com.ren.gongyu.import

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 用真实 117 行待办 CSV 验证解析。 */
class SampleTodoCsvTest {

    private fun findSample(): File {
        val candidates = listOf(
            File("../samples/阿仁的待办清单.csv"),
            File("samples/阿仁的待办清单.csv"),
            File("../samples/阿仁的待办清单.csv")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("找不到 samples/阿仁的待办清单.csv")
    }

    @Test
    fun parseRealSample() {
        val text = findSample().readText(Charsets.UTF_8).removePrefix("\uFEFF")
        val csv = CsvParser.parse(text)
        assertTrue(csv.hasHeader)
        assertEquals(117, csv.rows.size, "真实待办 CSV 应有 117 行数据")
        val rows = TodoCsvParser.buildRows(csv, defaultEstimateMinutes = 30)
        assertEquals(117, rows.size)
        assertNull(rows.firstOrNull { it.error != null }?.error, "真实数据不应有解析错误")
        assertTrue(rows.all { it.dueDate != null })
        assertTrue(rows.any { it.priority == 2 })
        assertTrue(rows.any { it.priority == 0 })
    }
}
