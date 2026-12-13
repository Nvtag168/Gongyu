package com.ren.gongyu.domain

/**
 * 周视图响应式布局：
 * 手机（宽度 < 600dp）用「日期条 + 单日时间轴」，平板保持七列并排。
 */
object WeekLayoutRules {
    const val TABLET_MIN_WIDTH_DP = 600f
    const val MAX_BLOCK_WIDTH_DP = 200f
    const val MIN_BLOCK_WIDTH_DP = 64f
    const val OVERLAP_GAP_DP = 2f
    const val DAY_SWIPE_THRESHOLD_DP = 40f

    fun isCompact(widthDp: Float): Boolean = widthDp < TABLET_MIN_WIDTH_DP

    /**
     * 时间轴块宽：按并排槽位均分，最大 200dp；
     * 单块时尽量保证 64dp（约 4 个汉字），并排时以不超出可用宽度优先。
     */
    fun blockWidth(availableDp: Float, slotCount: Int): Float {
        val slots = slotCount.coerceAtLeast(1)
        val gaps = OVERLAP_GAP_DP * (slots - 1)
        val raw = ((availableDp - gaps) / slots).coerceAtLeast(0f)
        val capped = minOf(raw, MAX_BLOCK_WIDTH_DP)
        return if (slots == 1) capped.coerceAtLeast(minOf(MIN_BLOCK_WIDTH_DP, availableDp)) else capped
    }

    /** 水平滑动切相邻日期：左滑下一天，右滑上一天，夹在 1..7。 */
    fun shiftDay(day: Int, dxDp: Float, thresholdDp: Float = DAY_SWIPE_THRESHOLD_DP): Int =
        when {
            dxDp <= -thresholdDp -> (day + 1).coerceAtMost(7)
            dxDp >= thresholdDp -> (day - 1).coerceAtLeast(1)
            else -> day
        }

    /** 切周后默认选中与今天相同的星期。 */
    fun defaultDay(todayIsoDay: Int): Int = todayIsoDay.coerceIn(1, 7)
}
