package com.ren.gongyu.ui

import kotlinx.datetime.LocalDate

/**
 * 微信读书官方 Agent 接口（只读），攻玉读书页用：
 * 阅读统计 /readdata/detail、书架 /shelf/sync、单本进度 /book/getprogress。
 * Key 由用户在齿轮里填，只存本机 SharedPreferences，绝不进仓库。
 * 文档：github.com/Tencent/WeChatReading
 */
data class ReadingBook(
    val bookId: String,
    val title: String,
    val author: String,
    /** 阅读进度 0..100；接口没给时为 null，界面显示 —，不编造。 */
    val progressPercent: Int?,
    /** 本周在这本书上读的秒数；没有记录为 0。 */
    val weekReadSeconds: Int
)

data class ReadingData(
    val weekReadSeconds: Int,
    val monthReadSeconds: Int,
    val totalReadSeconds: Int,
    /** 本周每天阅读分钟，周一到周日。 */
    val weekDayMinutes: List<Int>,
    val todayMinutes: Int,
    /** 连续阅读天数（按本月+上月每日记录往前数）。 */
    val streakDays: Int,
    val books: List<ReadingBook>,
    val fetchedAtMillis: Long
)

sealed interface ReadingState {
    data object NoKey : ReadingState
    data object Loading : ReadingState
    data class Ready(val data: ReadingData) : ReadingState
    data class Failed(val message: String) : ReadingState
}

/** 平台实现：Android 走 HttpURLConnection + SharedPreferences。 */
expect object WeReadGateway {
    fun getKey(): String
    fun setKey(key: String)
    suspend fun fetch(today: LocalDate): ReadingData
}

/** 秒 → 「6 小时 02 分」/「48 分钟」/「0 分钟」。 */
fun formatReadDuration(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 -> "$h 小时 ${m.toString().padStart(2, '0')} 分"
        else -> "$m 分钟"
    }
}
