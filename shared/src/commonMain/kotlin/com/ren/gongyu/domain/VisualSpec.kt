package com.ren.gongyu.domain

/**
 * v2.1.0.0 视觉规格的单一来源（干净浅底一体卡片版）：
 * 浅蓝灰底 + 纯白卡小间隙，主题蓝只点关键处。不用米黄底。
 */
object VisualSpec {
    const val PAGE_BG = 0xFFF4F6F8
    const val CARD_BG = 0xFFFFFFFF
    const val TEXT_PRIMARY = 0xFF232730
    const val TEXT_SECONDARY = 0xFF6B655B
    const val TEXT_FAINT = 0xFFA6AEB8
    const val PRIMARY = 0xFF1F5FA8
    const val PRIMARY_DEEP = 0xFF174A86
    const val PRIMARY_SOFT = 0xFFEAF2FA
    const val LINE = 0xFFEEF1F4
    const val NOW_RED = 0xFFD93B2B
    const val EXP_TRACK = 0xFFE6EBF0
    const val GRADIENT_START = 0xFF1F5FA8
    const val GRADIENT_END = 0xFF1F5FA8

    const val CARD_RADIUS_DP = 20f
    const val TODO_CARD_RADIUS_DP = 20f
    const val BLOCK_RADIUS_DP = 12f
    const val CARD_GAP_DP = 10f
    const val PAGE_MARGIN_DP = 16f
    const val CARD_PADDING_DP = 18f
    const val SHADOW_ALPHA = 0.05f
    const val SHADOW_ELEVATION_DP = 3f
    const val OVERVIEW_SHADOW_ELEVATION_DP = 3f
    const val BLOCK_SHADOW_ELEVATION_DP = 0f
    const val BLOCK_SHADOW_ALPHA = 0f
    const val DATE_SHADOW_ELEVATION_DP = 0f
    const val DATE_SHADOW_ALPHA = 0f
    const val NAV_SHADOW_ELEVATION_DP = 8f
    const val NAV_SHADOW_ALPHA = 0.14f
    const val TODO_LIST_GAP_DP = 10f
    const val BORDER_WIDTH_DP = 0f

    /** 待办堆叠参数保留（旧今日页已砍，数值供兼容与测试）。 */
    const val STACK_PEEK_DP = 10f
    const val STACK_X_OFFSET_DP = 6f
    const val STACK_MAX_VISIBLE = 3

    fun visibleCardCount(cardCount: Int): Int =
        cardCount.coerceIn(0, STACK_MAX_VISIBLE)

    fun zIndexFor(index: Int, cardCount: Int): Float = (cardCount - index).toFloat()

    fun stackXOffsetDp(index: Int): Float = index * STACK_X_OFFSET_DP

    fun stackShadowDp(depth: Int): Float = when (depth) {
        0 -> 12f
        1 -> 9f
        else -> 6f
    }

    fun stackShadowAlpha(depth: Int): Float = when (depth) {
        0 -> 0.11f
        1 -> 0.09f
        else -> 0.07f
    }

    fun stackOffsetDp(index: Int, cardCount: Int): Float {
        val visible = visibleCardCount(cardCount)
        return (visible - 1 - index).coerceAtLeast(0) * STACK_PEEK_DP
    }
}
