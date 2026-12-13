package com.ren.gongyu.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ren.gongyu.domain.TodoPanelRules
import com.ren.gongyu.domain.VisualSpec

/** 设计令牌（1.9.0 视觉：浅灰画布 + 纯白浮起卡片，无硬边框）。 */
object ArenTokens {
    val BgLight = Color(VisualSpec.PAGE_BG)
    val SurfaceLight = Color(VisualSpec.CARD_BG)
    val SurfaceMutedLight = Color(0xFFF3F4F6)
    val PanelBorderLight = Color(0xFFE5E7EB)
    val ItemBgLight = Color(0xFFF9FAFB)
    val ItemBorderLight = Color(0xFFE5E7EB)
    val TextPrimaryLight = Color(0xFF111827)
    val TextSecondaryLight = Color(VisualSpec.TEXT_SECONDARY)
    val DividerLight = Color(0xFFF0F1F3)
    val BlockBorderLight = Color(0xFFE5E7EB)
    val NowLine = Color(0xFFD1D5DB)

    val BgDark = Color(0xFF141517)
    val SurfaceDark = Color(0xFF1B1D21)
    val TextPrimaryDark = Color(0xFFE8E8E6)
    val TextSecondaryDark = Color(0xFF9AA0A6)
    val DividerDark = Color(0xFF2A2C30)

    val Accent = Color(VisualSpec.PRIMARY)
    val Error = Color(0xFFB45454)
    val GradientStart = Color(VisualSpec.GRADIENT_START)
    val GradientEnd = Color(VisualSpec.GRADIENT_END)

    val CardRadius = VisualSpec.CARD_RADIUS_DP.dp
    val PanelRadius = VisualSpec.CARD_RADIUS_DP.dp
    val ItemRadius = 14.dp
    val TodoCardRadius = VisualSpec.TODO_CARD_RADIUS_DP.dp
    val BlockRadius = VisualSpec.BLOCK_RADIUS_DP.dp
    val PillRadius = 999.dp
    val RadiusSmall = 4.dp

    /** 1.9.0 去描边：所有 border 宽度归零，层次只靠阴影与间距。 */
    val Hairline = VisualSpec.BORDER_WIDTH_DP.dp
    val BadgeHeight = 18.dp
    val TodoListGap = VisualSpec.TODO_LIST_GAP_DP.dp
    val TodoStackPeek = VisualSpec.STACK_PEEK_DP.dp
    val TodoStackMaxVisible = VisualSpec.STACK_MAX_VISIBLE

    /** 三层结构间距：画布 → 面板 20dp，面板内条目 12dp，待办卡 10dp。 */
    val PanelGap = TodoPanelRules.PANEL_GAP_DP.dp
    val PanelPadding = 16.dp
    val ItemGap = 12.dp
    val TodoCardGap = TodoPanelRules.TODO_CARD_GAP_DP.dp
    val StackBackOffset = TodoPanelRules.STACK_BACK_OFFSET_DP.dp
    val StackBackInset = TodoPanelRules.STACK_BACK_INSET_DP.dp
    val StackBackAlpha = TodoPanelRules.GLASS_BACK_ALPHA

    /** 1.9.0：纯白卡片 + 0/4/16 柔和阴影，无描边、无托盘。 */
    val TodoCardAlpha = 1.0f
    val TodoBorderColor = Color.Transparent
    val TodoTopHighlightAlpha = 0f
    val TodoShadowAlpha = VisualSpec.SHADOW_ALPHA
    val TodoShadowElevation = VisualSpec.SHADOW_ELEVATION_DP.dp
    val TrayBg = Color(0xFFF3F4F6)
    val TrayBorder = Color.Transparent
    val TrayPadding = 10.dp
    val TrayRadius = VisualSpec.CARD_RADIUS_DP.dp

    /** 1.6.1 磨砂玻璃材质（1.9.0 已改为纯白，不再使用）。 */
    val GlassWhiteAlpha = TodoPanelRules.GLASS_WHITE_ALPHA
    val GlassShadowElevation = 6.dp
    val GlassShadowAlpha = 0.08f
    val GlassTint = Color(0xFFF7F8FA)
    val GlassTintAlpha = 0f
    val GlassSheenAlpha = 0f
    val GlassTopBorderAlpha = 0f
    val GlassEdgeBorderAlpha = 0f

    /** 视觉参数集中在此：换风格只改这里。 */
    val PlanFillAlpha = 0f
    val PlanBorderAlpha = 0f
    val DoneAlpha = 0.55f
    val CardWhiteAlpha = 1f
    val ShadowElevation = VisualSpec.SHADOW_ELEVATION_DP.dp
    val ShadowAlpha = VisualSpec.SHADOW_ALPHA
    val PanelShadowElevation = VisualSpec.SHADOW_ELEVATION_DP.dp
    val PanelShadowAlpha = VisualSpec.SHADOW_ALPHA
    val OverviewShadowElevation = VisualSpec.OVERVIEW_SHADOW_ELEVATION_DP.dp
    val BlockShadowElevation = VisualSpec.BLOCK_SHADOW_ELEVATION_DP.dp
    val BlockShadowAlpha = VisualSpec.BLOCK_SHADOW_ALPHA
    val DateShadowElevation = VisualSpec.DATE_SHADOW_ELEVATION_DP.dp
    val DateShadowAlpha = VisualSpec.DATE_SHADOW_ALPHA
    val NavShadowElevation = VisualSpec.NAV_SHADOW_ELEVATION_DP.dp
    val NavShadowAlpha = VisualSpec.NAV_SHADOW_ALPHA

    val FontBadge = 10.sp
    val FontBlockTime = 12.sp
    val FontBlockTitle = 15.sp
    val FontAux = 13.sp
    val FontSection = 13.sp
    val FontPageTitle = 22.sp
    val FontDate = 15.sp
    val ShadowColor = Color.Black

    /** 8 色课程调色板：低饱和。 */
    val courseBars = listOf(
        Color(0xFF7C9CC4),
        Color(0xFF8FAE94),
        Color(0xFFC9B18C),
        Color(0xFFD8A47F),
        Color(0xFFC99AA6),
        Color(0xFF9E93BD),
        Color(0xFF7FA5A3),
        Color(0xFFB0947C)
    )

    fun courseBar(colorKey: Int): Color = courseBars[((colorKey % 8) + 8) % 8]
    fun courseFill(colorKey: Int): Color = courseBar(colorKey).copy(alpha = 0.05f)

    /** 计划块类别色：学习 / 家教 / 占用 / 休息 / 其他。 */
    fun planBar(categoryKey: String?): Color = when (categoryKey) {
        "STUDY" -> Color(0xFF6E8FC7)
        "TUTOR" -> Color(0xFF6F9E7E)
        "OCCUPY" -> Color(0xFFC09A62)
        "REST" -> Color(0xFF9C97B8)
        "OTHER" -> Color(0xFFBE7D68)
        else -> Color(0xFF8F8D87)
    }

    /** 1.5.0：计划块填充 8%、同类色 30% 描边，保证边界感。 */
    fun planFill(categoryKey: String?): Color = planBar(categoryKey).copy(alpha = PlanFillAlpha)
    fun planBorder(categoryKey: String?): Color = planBar(categoryKey).copy(alpha = PlanBorderAlpha)
}

private val ArenTypography = Typography(
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp)
)

@Composable
fun ArenTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            background = ArenTokens.BgDark,
            surface = ArenTokens.SurfaceDark,
            surfaceVariant = ArenTokens.SurfaceDark,
            primary = ArenTokens.Accent,
            onPrimary = Color.White,
            onBackground = ArenTokens.TextPrimaryDark,
            onSurface = ArenTokens.TextPrimaryDark,
            onSurfaceVariant = ArenTokens.TextSecondaryDark,
            outlineVariant = ArenTokens.DividerDark,
            error = ArenTokens.Error
        )
    } else {
        lightColorScheme(
            background = ArenTokens.BgLight,
            surface = ArenTokens.SurfaceLight,
            surfaceVariant = ArenTokens.SurfaceMutedLight,
            primary = ArenTokens.Accent,
            onPrimary = Color.White,
            onBackground = ArenTokens.TextPrimaryLight,
            onSurface = ArenTokens.TextPrimaryLight,
            onSurfaceVariant = ArenTokens.TextSecondaryLight,
            outlineVariant = ArenTokens.DividerLight,
            error = ArenTokens.Error
        )
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ArenTypography,
        content = content
    )
}
