package com.ren.gongyu.domain

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * 日期与学期周次换算（开发指令 5.4）。
 * 全部为本地墙上日期，不涉及时区。
 */
object DateWeeks {
    val weekdayNames = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

    fun mondayOf(date: LocalDate): LocalDate =
        date.minus(date.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)

    /** 某天的周次；不在 1..totalWeeks 返回 null。 */
    fun weekOf(date: LocalDate, startMonday: LocalDate, totalWeeks: Int): Int? {
        val diff = startMonday.daysUntil(mondayOf(date))
        val week = diff / 7 + 1
        return if (week in 1..totalWeeks) week else null
    }

    fun mondayOfWeek(startMonday: LocalDate, week: Int): LocalDate =
        startMonday.plus((week - 1) * 7, DateTimeUnit.DAY)

    fun dateOf(startMonday: LocalDate, week: Int, weekday: Int): LocalDate =
        mondayOfWeek(startMonday, week).plus(weekday - 1, DateTimeUnit.DAY)

    fun weekRange(startMonday: LocalDate, week: Int): Pair<LocalDate, LocalDate> {
        val monday = mondayOfWeek(startMonday, week)
        return monday to monday.plus(6, DateTimeUnit.DAY)
    }

    /** 例如 9/7。 */
    fun shortDate(date: LocalDate): String = "${date.monthNumber}/${date.dayOfMonth}"

    fun isoDate(date: LocalDate): String = date.toString()

    fun parseIsoDate(text: String): LocalDate? = try {
        LocalDate.parse(text.trim())
    } catch (_: Exception) {
        null
    }

    /** 用户选择的任意日期对齐到所在周周一。 */
    fun alignToMonday(date: LocalDate): LocalDate = mondayOf(date)

    /** 分钟数（0..1439）格式化为 HH:mm。 */
    fun formatMinute(minute: Int): String {
        val m = minute.coerceIn(0, 1439)
        return "${(m / 60).toString().padStart(2, '0')}:${(m % 60).toString().padStart(2, '0')}"
    }

    fun parseMinute(text: String): Int? {
        val parts = text.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }
}
