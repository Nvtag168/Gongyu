package com.ren.gongyu.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.isoDayNumber
import kotlin.math.floor
import kotlin.math.sqrt

/**
 * XP 规则（开发指令 7.1 / 7.2）：
 * 基础 10；高优先级 +5；按时 +5；休息日 ×2（开关可关）。只增不减。
 */
object XpRules {

    fun calculate(
        priority: Int,
        dueDate: String?,
        dueMinute: Int?,
        completedAt: LocalDateTime,
        isRestDay: Boolean,
        restDayBonus: Boolean
    ): Int {
        val base = 10 +
            (if (priority == 2) 5 else 0) +
            (if (isOnTime(dueDate, dueMinute, completedAt)) 5 else 0)
        val multiplier = if (isRestDay && restDayBonus) 2 else 1
        return base * multiplier
    }

    fun isOnTime(dueDate: String?, dueMinute: Int?, completedAt: LocalDateTime): Boolean {
        if (dueDate.isNullOrBlank()) return true
        val due = try {
            LocalDate.parse(dueDate)
        } catch (_: Exception) {
            return true
        }
        val dueMinutes = dueMinute ?: 1439
        val day = completedAt.date
        val minutes = completedAt.hour * 60 + completedAt.minute
        return when {
            day < due -> true
            day > due -> false
            else -> minutes <= dueMinutes
        }
    }

    /** 等级 L = floor(sqrt(总经验 / 50)) + 1。 */
    fun level(totalXp: Int): Int = floor(sqrt(totalXp.coerceAtLeast(0) / 50.0)).toInt() + 1

    fun levelStart(level: Int): Int {
        val l = level.coerceAtLeast(1)
        return 50 * (l - 1) * (l - 1)
    }

    fun nextLevelAt(level: Int): Int {
        val l = level.coerceAtLeast(1)
        return 50 * l * l
    }

    fun isRestDay(date: LocalDate, restDays: Set<Int>): Boolean =
        date.dayOfWeek.isoDayNumber in restDays
}
