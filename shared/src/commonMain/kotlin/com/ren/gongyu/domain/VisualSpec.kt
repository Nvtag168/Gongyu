package com.ren.gongyu.domain

/**
 * 1.9.0 视觉规格的单一来源：色值、圆角、阴影、堆叠层数与渐变端点。
 * ArenTokens 直接引用这里，页面不再出现新的字面值。
 */
object VisualSpec {
    const val PAGE_BG = 0xFFF5F6F8
    const val CARD_BG = 0xFFFFFFFF
    const val TEXT_SECONDARY = 0xFF6B7280
    const val PRIMARY = 0xFF3B82F6
    const val GRADIENT_START = 0xFF60A5FA
    const val GRADIENT_END = 0xFF3B82F6

    const val CARD_RADIUS_DP = 20f
    const val TODO_CARD_RADIUS_DP = 18f
    const val BLOCK_RADIUS_DP = 18f
    const val SHADOW_ALPHA = 0.12f
    const val SHADOW_ELEVATION_DP = 10f
    const val OVERVIEW_SHADOW_ELEVATION_DP = 12f
    const val BLOCK_SHADOW_ELEVATION_DP = 8f
    const val BLOCK_SHADOW_ALPHA = 0.10f
    const val DATE_SHADOW_ELEVATION_DP = 4f
    const val DATE_SHADOW_ALPHA = 0.08f
    const val NAV_SHADOW_ELEVATION_DP = 2f
    const val NAV_SHADOW_ALPHA = 0.06f
    const val TODO_LIST_GAP_DP = 12f
    const val BORDER_WIDTH_DP = 0f

    /** 待办：纵向露边 10dp，水平每层右移 6dp 形成阶梯边。 */
    const val STACK_PEEK_DP = 10f
    const val STACK_X_OFFSET_DP = 6f
    const val STACK_MAX_VISIBLE = 3

    fun visibleCardCount(cardCount: Int): Int =
        cardCount.coerceIn(0, STACK_MAX_VISIBLE)

    fun zIndexFor(index: Int, cardCount: Int): Float = (cardCount - index).toFloat()

    fun stackXOffsetDp(index: Int): Float = index * STACK_X_OFFSET_DP

    /** 首张 12dp 11%，第二张 9dp 9%，第三张 6dp 7%。 */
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

    /** 每层只露 8dp 顶部边缘，累计 16dp。 */
    fun stackOffsetDp(index: Int, cardCount: Int): Float {
        val visible = visibleCardCount(cardCount)
        return (visible - 1 - index).coerceAtLeast(0) * STACK_PEEK_DP
    }
}
