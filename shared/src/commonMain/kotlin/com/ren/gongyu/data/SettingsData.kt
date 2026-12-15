package com.ren.gongyu.data

import kotlinx.serialization.Serializable

/**
 * 设置全集（开发指令 6.8）。整体 JSON 存在 DataStore 的一个 key。
 * 已接入：onboardingCompleted / restDays / restDayXpBonus / defaultEstimateMinutes /
 * weekViewShowWeekend / weekViewStartHour / planBlockDefaultMinutes / readRefreshOnOpen /
 * readDailyGoalMinutes / plannedTimeBackfillDone。
 * 其余字段仍未接入（见交付报告里的「建议删 / 建议保留待做」清单）。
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
    /** 周视图时间轴起始小时（0–23），默认 6 点保持旧行为。 */
    val weekViewStartHour: Int = 6,
    /** 新建计划块的默认时长（分钟），默认 120 保持 19:00–21:00 旧行为。 */
    val planBlockDefaultMinutes: Int = 120,
    /** 切到读书页时是否立刻重新拉取；默认 false = 只在启动/跨天刷新。 */
    val readRefreshOnOpen: Boolean = false,
    val syncIncludePast: Boolean = true,
    val syncMaxEvents: Int = 1000,
    val lastBackupAt: Long? = null,
    val lastImportAt: Long? = null,
    /** 1.1.x：旧待办计划时段的一次性回填标记。 */
    val plannedTimeBackfillDone: Boolean = false,
    /** 读书页每日目标分钟（打卡格判定）。 */
    val readDailyGoalMinutes: Int = 30
)
