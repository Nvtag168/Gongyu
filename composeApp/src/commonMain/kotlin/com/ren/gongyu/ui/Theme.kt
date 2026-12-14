package com.ren.gongyu.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ren.gongyu.domain.VisualSpec

/**
 * v2.1.0.0 设计令牌（干净浅底一体卡片版）：
 * 底 #F4F6F8 浅蓝灰、白卡圆角 20 无边框极轻阴影、卡间距 10、左右边距 16、
 * 主题蓝 #1F5FA8 只点关键处。不用米黄底。
 */
object ArenTokens {
    val BgLight = Color(VisualSpec.PAGE_BG)
    val SurfaceLight = Color(VisualSpec.CARD_BG)
    val SurfaceMutedLight = Color(0xFFEDF1F5)
    val PanelBorderLight = Color.Transparent
    val ItemBgLight = Color(0xFFF4F6F8)
    val ItemBorderLight = Color.Transparent
    val TextPrimaryLight = Color(VisualSpec.TEXT_PRIMARY)
    val TextSecondaryLight = Color(VisualSpec.TEXT_SECONDARY)
    val TextFaint = Color(VisualSpec.TEXT_FAINT)
    val DividerLight = Color(VisualSpec.LINE)
    val BlockBorderLight = Color(0xFFC9D2DC)
    val NowLine = Color(VisualSpec.NOW_RED)
    val ExpTrack = Color(VisualSpec.EXP_TRACK)
    val AccentSoft = Color(VisualSpec.PRIMARY_SOFT)
    val AccentDeep = Color(VisualSpec.PRIMARY_DEEP)

    // 深色令牌保留兼容旧引用；新版固定浅色（原型为浅色版）。
    val BgDark = BgLight
    val SurfaceDark = SurfaceLight
    val TextPrimaryDark = TextPrimaryLight
    val TextSecondaryDark = TextSecondaryLight
    val DividerDark = DividerLight

    val Accent = Color(VisualSpec.PRIMARY)
    val Error = Color(0xFFC0392B)
    val GradientStart = Color(VisualSpec.GRADIENT_START)
    val GradientEnd = Color(VisualSpec.GRADIENT_END)

    val CardRadius = VisualSpec.CARD_RADIUS_DP.dp
    val PanelRadius = VisualSpec.CARD_RADIUS_DP.dp
    val ItemRadius = 14.dp
    val TodoCardRadius = VisualSpec.TODO_CARD_RADIUS_DP.dp
    val BlockRadius = VisualSpec.BLOCK_RADIUS_DP.dp
    val PillRadius = 999.dp
    val RadiusSmall = 4.dp

    val Hairline = VisualSpec.BORDER_WIDTH_DP.dp
    val BadgeHeight = 18.dp
    val TodoListGap = VisualSpec.TODO_LIST_GAP_DP.dp
    val TodoStackPeek = VisualSpec.STACK_PEEK_DP.dp
    val TodoStackMaxVisible = VisualSpec.STACK_MAX_VISIBLE

    /** 一体卡片：卡间距 10、左右边距 16、卡内边距 18。 */
    val PanelGap = VisualSpec.CARD_GAP_DP.dp
    val PageMargin = VisualSpec.PAGE_MARGIN_DP.dp
    val PanelPadding = VisualSpec.CARD_PADDING_DP.dp
    val ItemGap = 12.dp
    val TodoCardGap = VisualSpec.CARD_GAP_DP.dp

    val DoneAlpha = 0.55f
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
    val ShadowColor = Color(0xFF1B1F26)

    val FontBadge = 10.sp
    val FontBlockTime = 11.5.sp
    val FontBlockTitle = 16.sp
    val FontAux = 13.sp
    val FontSection = 17.sp
    val FontPageTitle = 28.sp
    val FontDate = 18.sp

    /** 计划块类别色条 + 浅色底（原型：蓝 / 绿 / 赭）。 */
    fun planBar(categoryKey: String?): Color = when (categoryKey) {
        "STUDY" -> Accent
        "TUTOR" -> Color(0xFF3E7C5B)
        "OCCUPY" -> Color(0xFFB07C2E)
        "REST" -> Color(0xFF7A6FA8)
        "OTHER" -> Color(0xFFB85C48)
        else -> Accent
    }

    fun planFill(categoryKey: String?): Color = when (categoryKey) {
        "TUTOR" -> Color(0xFFE9F3ED)
        "OCCUPY" -> Color(0xFFFAF1E0)
        "REST" -> Color(0xFFEFEDF7)
        "OTHER" -> Color(0xFFF9ECE8)
        else -> AccentSoft
    }

    fun planTitleColor(categoryKey: String?): Color = when (categoryKey) {
        "TUTOR" -> Color(0xFF2C5A41)
        "OCCUPY" -> Color(0xFF7C5518)
        "REST" -> Color(0xFF4C4270)
        "OTHER" -> Color(0xFF7C3A2A)
        else -> AccentDeep
    }

    fun planBorder(categoryKey: String?): Color = Color.Transparent
}

private val ArenTypography = Typography(
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Black, lineHeight = 34.sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 16.sp)
)

/** 格言等衬线小字。 */
val SerifFamily = FontFamily.Serif

@Composable
fun ArenTheme(content: @Composable () -> Unit) {
    val colorScheme = lightColorScheme(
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
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ArenTypography,
        content = content
    )
}
