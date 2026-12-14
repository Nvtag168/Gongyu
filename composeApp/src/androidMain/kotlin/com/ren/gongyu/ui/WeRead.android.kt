package com.ren.gongyu.ui

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** MainActivity 启动时注入 applicationContext，供 SharedPreferences 存 Key。 */
object WeReadContext {
    lateinit var appContext: Context
}

actual object WeReadGateway {
    private const val PREF = "weread"
    private const val KEY = "api_key"

    actual fun getKey(): String =
        WeReadContext.appContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, "") ?: ""

    actual fun setKey(key: String) {
        WeReadContext.appContext.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY, key.trim()).apply()
    }

    private fun call(key: String, api: String, params: Map<String, Any> = emptyMap()): JSONObject {
        val body = JSONObject()
        body.put("api_name", api)
        body.put("skill_version", "1.0.6")
        params.forEach { (k, v) -> body.put(k, v) }
        val conn = URL("https://i.weread.qq.com/api/agent/gateway")
            .openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.setRequestProperty("Authorization", "Bearer $key")
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val text = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.readText() ?: ""
        val json = try {
            JSONObject(text.ifBlank { "{}" })
        } catch (_: Exception) {
            throw IllegalStateException("微信读书返回了看不懂的数据（HTTP ${conn.responseCode}）")
        }
        val err = json.optInt("errcode", 0)
        if (err != 0) {
            val msg = json.optString("errmsg").ifBlank { "接口报错 $err" }
            throw IllegalStateException(
                if (err == -2001 || err == -2010 || err == -2012) {
                    "Key 无效或已过期（$msg）。去微信读书 App「我 → 设置 → 微信读书 Skill」重新复制。"
                } else msg
            )
        }
        return json
    }

    /** readTimes 是 {时间戳: 秒} 的每日序列；时间戳可能是秒也可能是毫秒。 */
    private fun dailySeconds(json: JSONObject): Map<LocalDate, Int> {
        val out = mutableMapOf<LocalDate, Int>()
        val obj = json.optJSONObject("readTimes") ?: return out
        val tz = TimeZone.currentSystemDefault()
        obj.keys().forEach { k ->
            val raw = k.toLongOrNull() ?: return@forEach
            val millis = if (raw > 10_000_000_000L) raw else raw * 1000
            val date = Instant.fromEpochMilliseconds(millis).toLocalDateTime(tz).date
            out[date] = (out[date] ?: 0) + obj.optInt(k)
        }
        return out
    }

    actual suspend fun fetch(today: LocalDate): ReadingData = withContext(Dispatchers.IO) {
        val key = getKey()
        if (key.isBlank()) throw IllegalStateException("还没填微信读书 Key")

        val weekly = call(key, "/readdata/detail", mapOf("mode" to "weekly"))
        val monthly = call(key, "/readdata/detail", mapOf("mode" to "monthly"))
        val overall = runCatching {
            call(key, "/readdata/detail", mapOf("mode" to "overall"))
        }.getOrNull()
        // 上个月的每日记录，用来算跨月连续天数；拉不到不影响其他数据。
        val prevMonthBase = LocalDate(today.year, today.monthNumber, 1)
            .minus(1, DateTimeUnit.MONTH)
        val prevMonthly = runCatching {
            call(
                key, "/readdata/detail",
                mapOf(
                    "mode" to "monthly",
                    "baseTime" to epochSecondsOf(prevMonthBase)
                )
            )
        }.getOrNull()

        val daily = mutableMapOf<LocalDate, Int>()
        prevMonthly?.let { daily.putAll(dailySeconds(it)) }
        daily.putAll(dailySeconds(monthly))
        // 本周序列最后覆盖，保证本周格子以周接口为准。
        daily.putAll(dailySeconds(weekly))

        val monday = today.minus(today.dayOfWeek.ordinal, DateTimeUnit.DAY)
        val weekDayMinutes = (0..6).map { offset ->
            (daily[monday.plus(offset, DateTimeUnit.DAY)] ?: 0) / 60
        }

        var streak = 0
        var cursor = if ((daily[today] ?: 0) > 0) today else today.minus(1, DateTimeUnit.DAY)
        while ((daily[cursor] ?: 0) > 0) {
            streak++
            cursor = cursor.minus(1, DateTimeUnit.DAY)
        }

        // 本周每本书读了多久：readLongest 里带书目与 readTime（秒）。
        val weekBookSeconds = mutableMapOf<String, Int>()
        weekly.optJSONArray("readLongest")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val book = item.optJSONObject("book") ?: item
                val id = book.optString("bookId").ifBlank { item.optString("bookId") }
                val secs = item.optInt("readTime")
                if (id.isNotBlank() && secs > 0) weekBookSeconds[id] = secs
            }
        }

        // 正在读：书架里没读完的，按最近更新排，取前 3 本查进度。
        val books = mutableListOf<ReadingBook>()
        val shelf = runCatching { call(key, "/shelf/sync") }.getOrNull()
        val shelfBooks = mutableListOf<JSONObject>()
        shelf?.optJSONArray("books")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { shelfBooks.add(it) }
            }
        }
        val inProgress = shelfBooks
            .filter { it.optInt("finishReading") != 1 }
            .sortedByDescending { it.optLong("updateTime") }
            .take(3)
        for (item in inProgress) {
            val bookId = item.optString("bookId")
            if (bookId.isBlank()) continue
            val progress = runCatching {
                val json = call(key, "/book/getprogress", mapOf("bookId" to bookId))
                val book = json.optJSONObject("book") ?: json
                // 字段名按几种常见写法都认；进度可能是 0..100，也可能是 0..1。
                val raw = listOf("progress", "readingProgress", "readProgress")
                    .firstNotNullOfOrNull { f ->
                        if (book.has(f)) book.optDouble(f) else null
                    }
                when {
                    raw == null -> null
                    raw <= 1.0 -> (raw * 100).toInt()
                    else -> raw.toInt()
                }?.coerceIn(0, 100)
            }.getOrNull()
            books.add(
                ReadingBook(
                    bookId = bookId,
                    title = item.optString("title", "无题"),
                    author = item.optString("author"),
                    progressPercent = progress,
                    weekReadSeconds = weekBookSeconds[bookId] ?: 0
                )
            )
        }

        ReadingData(
            weekReadSeconds = weekly.optInt("totalReadTime"),
            monthReadSeconds = monthly.optInt("totalReadTime"),
            totalReadSeconds = overall?.optInt("totalReadTime") ?: 0,
            weekDayMinutes = weekDayMinutes,
            todayMinutes = (daily[today] ?: 0) / 60,
            streakDays = streak,
            books = books,
            fetchedAtMillis = System.currentTimeMillis()
        )
    }

    private fun epochSecondsOf(date: LocalDate): Long {
        // 用 UTC 正午避开时区边界，服务端会归一化到周期起点。
        val days = date.toEpochDays()
        return days * 86400L + 43200L
    }
}
