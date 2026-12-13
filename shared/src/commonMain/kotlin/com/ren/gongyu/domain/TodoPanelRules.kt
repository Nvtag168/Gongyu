package com.ren.gongyu.domain

import kotlin.math.pow

/**
 * 今日待办「通知中心式」堆叠与三级层次的纯逻辑。
 * 数值同时被 ArenTokens 引用，保证页面与测试使用同一来源。
 */
object TodoPanelRules {
    const val PANEL_RADIUS_DP = 24f
    const val PANEL_RADIUS_ITEM_DP = 14f
    const val TODO_CARD_RADIUS_DP = 24f
    const val PANEL_GAP_DP = 20f
    const val TODO_CARD_GAP_DP = 10f
    const val CARD_OVERLAP_DP = 10f
    const val STACK_BACK_OFFSET_DP = 6f
    const val STACK_BACK_INSET_DP = 10f

    /** 1.8.1：卡面纯白，放在凹陷托盘里，靠明度差撑起层次。 */
    const val CARD_WHITE_ALPHA = 1.0f
    const val CARD_TOP_HIGHLIGHT_ALPHA = 0.80f
    const val CARD_SHADOW_ALPHA = 0.12f
    const val CARD_SHADOW_ELEVATION_DP = 10f
    const val TRAY_PADDING_DP = 10f
    const val TRAY_BORDER_WIDTH_DP = 1f

    /** 托盘、画布、卡面的取值（ARGB），测试里直接算 WCAG 对比度。 */
    const val CARD_COLOR = 0xFFFFFFFF
    const val TRAY_COLOR = 0xFFE9E5DE
    const val CANVAS_COLOR = 0xFFF2F1EC
    const val TRAY_BORDER_COLOR = 0xFFDFDACF

    /** 卡片与托盘的对比度目标。 */
    const val MIN_CARD_TRAY_CONTRAST = 1.25

    const val GLASS_WHITE_ALPHA = 0.60f
    const val GLASS_BACK_ALPHA = 0.35f
    const val GLASS_BLUR_MIN_API = 31

    /** WCAG 相对亮度对比度，用于自检卡片与托盘是否真的分得开。 */
    fun contrastRatio(foreground: Long, background: Long): Double {
        val a = relativeLuminance(foreground)
        val b = relativeLuminance(background)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun relativeLuminance(color: Long): Double {
        fun channel(shift: Int): Double {
            val c = ((color shr shift) and 0xFF).toDouble() / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    /** 堆叠：首张在最上层；单卡不产生负间距。 */
    fun stackSpacingDp(cardCount: Int): Float = if (cardCount >= 2) -CARD_OVERLAP_DP else 0f

    fun zIndexFor(index: Int, cardCount: Int): Float = (cardCount - index).toFloat()

    /** API 31+ 才有真实 RenderEffect 模糊；以下走半透明 + 高光边降级。 */
    fun supportsGlassBlur(apiLevel: Int): Boolean = apiLevel >= GLASS_BLUR_MIN_API

    /** 同组至少 2 张时，才在卡片背后压一层错位薄边。 */
    fun showBackEdge(cardCount: Int): Boolean = cardCount >= 2
}
