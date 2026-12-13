package com.ren.gongyu.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class VisualSpecTest {

    @Test
    fun paletteAndRadiusFollowSpec() {
        assertEquals(0xFFF5F6F8, VisualSpec.PAGE_BG)
        assertEquals(0xFFFFFFFF, VisualSpec.CARD_BG)
        assertEquals(0xFF6B7280, VisualSpec.TEXT_SECONDARY)
        assertEquals(0xFF3B82F6, VisualSpec.PRIMARY)
        assertEquals(20f, VisualSpec.CARD_RADIUS_DP)
        assertEquals(18f, VisualSpec.TODO_CARD_RADIUS_DP)
        assertEquals(18f, VisualSpec.BLOCK_RADIUS_DP)
        assertEquals(0.12f, VisualSpec.SHADOW_ALPHA)
        assertEquals(10f, VisualSpec.SHADOW_ELEVATION_DP)
        assertEquals(12f, VisualSpec.OVERVIEW_SHADOW_ELEVATION_DP)
        assertEquals(8f, VisualSpec.BLOCK_SHADOW_ELEVATION_DP)
        assertEquals(0.10f, VisualSpec.BLOCK_SHADOW_ALPHA)
        assertEquals(4f, VisualSpec.DATE_SHADOW_ELEVATION_DP)
        assertEquals(0.08f, VisualSpec.DATE_SHADOW_ALPHA)
        assertEquals(2f, VisualSpec.NAV_SHADOW_ELEVATION_DP)
        assertEquals(0.06f, VisualSpec.NAV_SHADOW_ALPHA)
    }

    @Test
    fun bordersAreRemoved() {
        assertEquals(0f, VisualSpec.BORDER_WIDTH_DP, "1.9.0 起不再使用硬边框")
    }

    @Test
    fun todoStackIsShallowAndSoft() {
        assertEquals(10f, VisualSpec.STACK_PEEK_DP)
        assertEquals(6f, VisualSpec.STACK_X_OFFSET_DP)
        assertEquals(3, VisualSpec.STACK_MAX_VISIBLE)
        assertEquals(1, VisualSpec.visibleCardCount(1))
        assertEquals(2, VisualSpec.visibleCardCount(2), "条数不足时按实际数量")
        assertEquals(3, VisualSpec.visibleCardCount(5), "最多三层")
        assertEquals(20f, VisualSpec.stackOffsetDp(0, 3), "第三层累计露边 20dp")
        assertEquals(10f, VisualSpec.stackOffsetDp(1, 3))
        assertEquals(0f, VisualSpec.stackOffsetDp(2, 3))
        assertEquals(10f, VisualSpec.stackOffsetDp(0, 2))
        assertEquals(0f, VisualSpec.stackXOffsetDp(0))
        assertEquals(6f, VisualSpec.stackXOffsetDp(1))
        assertEquals(12f, VisualSpec.stackXOffsetDp(2))
        assertEquals(3f, VisualSpec.zIndexFor(0, 3), "首张最上层")
        assertEquals(12f, VisualSpec.stackShadowDp(0))
        assertEquals(9f, VisualSpec.stackShadowDp(1))
        assertEquals(6f, VisualSpec.stackShadowDp(2))
        assertEquals(0.11f, VisualSpec.stackShadowAlpha(0))
        assertEquals(0.09f, VisualSpec.stackShadowAlpha(1))
        assertEquals(0.07f, VisualSpec.stackShadowAlpha(2))
    }

    @Test
    fun progressGradientEndpoints() {
        assertEquals(0xFF60A5FA, VisualSpec.GRADIENT_START)
        assertEquals(0xFF3B82F6, VisualSpec.GRADIENT_END)
    }
}
