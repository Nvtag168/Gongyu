package com.ren.gongyu.import

/** 从备注中识别出的计划时段。 */
data class PlannedTimeRange(val startMinute: Int, val endMinute: Int)

/**
 * 识别备注里的时间范围，例如：
 * 16:00-17:00 / 19:30-21:00 / 9:00~10:30 / 19:30—21:00。
 * 支持半角/全角冒号，连字符、波浪号与破折号。识别失败返回 null。
 */
object PlannedTimeParser {

    private val rangeRegex = Regex(
        """(?<!\d)(\d{1,2})\s*[:：]\s*(\d{1,2})\s*[-－—–~～〜]\s*(\d{1,2})\s*[:：]\s*(\d{1,2})(?!\d)"""
    )

    fun parse(text: String?): PlannedTimeRange? {
        if (text.isNullOrBlank()) return null
        val match = rangeRegex.find(text) ?: return null
        val values = match.groupValues.drop(1).map { it.toIntOrNull() ?: return null }
        val startHour = values[0]
        val startMinute = values[1]
        val endHour = values[2]
        val endMinute = values[3]
        if (startHour !in 0..23 || endHour !in 0..23) return null
        if (startMinute !in 0..59 || endMinute !in 0..59) return null
        val start = startHour * 60 + startMinute
        val end = endHour * 60 + endMinute
        if (start >= end) return null
        return PlannedTimeRange(start, end)
    }
}
