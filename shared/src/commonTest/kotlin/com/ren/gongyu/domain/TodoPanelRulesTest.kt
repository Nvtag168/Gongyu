package com.ren.gongyu.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TodoPanelRulesTest {

    @Test
    fun threeLayerValuesAreStable() {
        assertEquals(24f, TodoPanelRules.PANEL_RADIUS_DP)
        assertEquals(14f, TodoPanelRules.PANEL_RADIUS_ITEM_DP)
        assertEquals(24f, TodoPanelRules.TODO_CARD_RADIUS_DP)
        assertEquals(20f, TodoPanelRules.PANEL_GAP_DP)
        assertEquals(10f, TodoPanelRules.TODO_CARD_GAP_DP)
        assertEquals(10f, TodoPanelRules.CARD_OVERLAP_DP)
    }

    @Test
    fun stackSpacingAndZIndex() {
        assertEquals(0f, TodoPanelRules.stackSpacingDp(1), "单卡无压边")
        assertEquals(-10f, TodoPanelRules.stackSpacingDp(2))
        assertEquals(-10f, TodoPanelRules.stackSpacingDp(6))
        assertEquals(3f, TodoPanelRules.zIndexFor(0, 3), "上方卡在最上层")
        assertEquals(2f, TodoPanelRules.zIndexFor(1, 3))
        assertEquals(1f, TodoPanelRules.zIndexFor(2, 3))
    }

    @Test
    fun floatingCardValuesAreOpaqueEnough() {
        assertEquals(1.0f, TodoPanelRules.CARD_WHITE_ALPHA, "卡面纯白不透明")
        assertEquals(0.80f, TodoPanelRules.CARD_TOP_HIGHLIGHT_ALPHA)
        assertEquals(0.12f, TodoPanelRules.CARD_SHADOW_ALPHA)
        assertEquals(10f, TodoPanelRules.CARD_SHADOW_ELEVATION_DP)
        assertEquals(10f, TodoPanelRules.TRAY_PADDING_DP)
    }

    @Test
    fun cardAgainstTrayMeetsContrastTarget() {
        val cardVsTray = TodoPanelRules.contrastRatio(
            TodoPanelRules.CARD_COLOR,
            TodoPanelRules.TRAY_COLOR
        )
        assertTrue(
            cardVsTray >= TodoPanelRules.MIN_CARD_TRAY_CONTRAST,
            "卡片与托盘对比度 $cardVsTray 需 ≥ 1.25"
        )
        val trayVsCanvas = TodoPanelRules.contrastRatio(
            TodoPanelRules.TRAY_COLOR,
            TodoPanelRules.CANVAS_COLOR
        )
        assertTrue(trayVsCanvas > 1.0, "托盘需比画布更深")
        val borderVsCard = TodoPanelRules.contrastRatio(
            TodoPanelRules.TRAY_BORDER_COLOR,
            TodoPanelRules.CARD_COLOR
        )
        assertTrue(borderVsCard > 1.3, "描边与卡面需可分")
        val borderVsTray = TodoPanelRules.contrastRatio(
            TodoPanelRules.TRAY_BORDER_COLOR,
            TodoPanelRules.TRAY_COLOR
        )
        assertTrue(borderVsTray > 1.05, "描边与托盘需有差")
        println(
            "卡片/托盘对比度=$cardVsTray，托盘/画布=$trayVsCanvas，" +
                "描边/卡面=$borderVsCard，描边/托盘=$borderVsTray"
        )
    }

    @Test
    fun backEdgeOnlyWhenAtLeastTwoCards() {
        assertFalse(TodoPanelRules.showBackEdge(0))
        assertFalse(TodoPanelRules.showBackEdge(1))
        assertTrue(TodoPanelRules.showBackEdge(2))
        assertTrue(TodoPanelRules.showBackEdge(5))
    }

    @Test
    fun glassValuesAndApiFallback() {
        assertEquals(0.60f, TodoPanelRules.GLASS_WHITE_ALPHA)
        assertEquals(0.35f, TodoPanelRules.GLASS_BACK_ALPHA)
        assertFalse(TodoPanelRules.supportsGlassBlur(30))
        assertTrue(TodoPanelRules.supportsGlassBlur(31))
        assertTrue(TodoPanelRules.supportsGlassBlur(35))
    }
}
