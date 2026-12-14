package com.ren.gongyu.data

import kotlinx.serialization.Serializable

/**
 * 设置全集（开发指令 6.8）。整体 JSON 存在 DataStore 的一个 key。
 * 本轮用到 onboardingCompleted / restDays / defaultReminderMinutes / showLocationTeacher，
 * 其余字段先按文档默认值占位，随迭代接入。
 */
@Serializable
data class SettingsData(
    val onboardingCompleted: Boolean = false,
    val themeMode: String = "SYSTEM",
    val accentKey: Int = 0,
    val defaultReminderMinutes: Int = 10,
    val appReminderEnabled: Boolean = true,
    val calendarReminderEnabled: Boolean = false,
    val restDays: List<Int> = listOf(6, 7),
    val restDayXpBonus: Boolean = true,
    val defaultEstimateMinutes: Int = 30,
    val autoCreateTodoForSessions: Boolean = false,
    val weekViewShowWeekend: Boolean = true,
    val syncIncludePast: Boolean = true,
    val syncMaxEvents: Int = 1000,
    val lastBackupAt: Long? = null,
    val lastImportAt: Long? = null,
    /** 1.1.x：旧待办计划时段的一次性回填标记。 */
    val plannedTimeBackfillDone: Boolean = false,
    /** 读书页每日目标分钟（打卡格判定）。 */
    val readDailyGoalMinutes: Int = 30
)
