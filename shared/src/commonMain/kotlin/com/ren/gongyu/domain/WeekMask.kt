package com.ren.gongyu.domain

/**
 * 周次位图工具。
 * bit0 = 第 1 周，bit1 = 第 2 周，以此类推（开发指令 5.3）。
 */
object WeekMask {
    const val MAX_WEEKS = 60

    fun bit(week: Int): Long = 1L shl (week - 1)

    fun contains(mask: Long, week: Int): Boolean =
        week in 1..MAX_WEEKS && (mask and bit(week)) != 0L

    fun range(from: Int, to: Int): Long {
        if (from > to) return 0L
        val start = from.coerceAtLeast(1)
        val end = to.coerceAtMost(MAX_WEEKS)
        var mask = 0L
        for (w in start..end) mask = mask or bit(w)
        return mask
    }

    /** 区间内的单周（奇数周）。 */
    fun odd(from: Int, to: Int): Long = filterParity(range(from, to), odd = true)

    /** 区间内的双周（偶数周）。 */
    fun even(from: Int, to: Int): Long = filterParity(range(from, to), odd = false)

    private fun filterParity(mask: Long, odd: Boolean): Long {
        var result = 0L
        for (w in 1..MAX_WEEKS) {
            if ((mask and bit(w)) != 0L) {
                val isOdd = w % 2 == 1
                if (isOdd == odd) result = result or bit(w)
            }
        }
        return result
    }

    fun union(vararg masks: Long): Long {
        var result = 0L
        masks.forEach { result = result or it }
        return result
    }

    fun count(mask: Long): Int {
        var n = 0
        var m = mask
        while (m != 0L) {
            if (m and 1L == 1L) n++
            m = m ushr 1
        }
        return n
    }

    /** 按 1..maxWeek 过滤后的周次列表（存储值本身不截断）。 */
    fun weeks(mask: Long, maxWeek: Int = MAX_WEEKS): List<Int> =
        (1..maxWeek.coerceIn(0, MAX_WEEKS)).filter { contains(mask, it) }

    fun fromWeeks(weeks: Iterable<Int>): Long {
        var mask = 0L
        weeks.forEach { if (it in 1..MAX_WEEKS) mask = mask or bit(it) }
        return mask
    }
}
