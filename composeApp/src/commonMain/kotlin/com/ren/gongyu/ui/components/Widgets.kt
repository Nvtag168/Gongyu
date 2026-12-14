package com.ren.gongyu.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ren.gongyu.ui.ArenTokens

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(50)
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(50)
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(bottom = 8.dp)
    )
}

@Composable
fun SimpleTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(50)
            ) {
                Text("返回", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
fun EmptyHint(text: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 页标题 28 粗黑 + 13 灰副标题（原型四屏页眉）。 */
@Composable
fun PageHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            if (subtitle != null) {
                Text(
                    subtitle,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
        }
        trailing?.invoke()
    }
}

/** 一体白卡：圆角 20、无边框、极轻阴影、内边距 18。 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = ArenTokens.PanelPadding,
        vertical = 16.dp
    ),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(ArenTokens.CardRadius)
    Column(
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = ArenTokens.ShadowElevation,
                shape = shape,
                ambientColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.ShadowAlpha),
                spotColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.ShadowAlpha)
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(contentPadding),
        content = content
    )
}

/** 分组标题 17 粗 + 右侧小灰注。 */
@Composable
fun GroupHead(title: String, note: String? = null) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.weight(1f))
        if (note != null) {
            Text(note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** 细进度条：底浅灰、填充主题蓝纯色。 */
@Composable
fun ThinProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    trackColor: Color = Color(0xFFE8EDF2)
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(ArenTokens.Accent)
        )
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(ArenTokens.DividerLight))
}

/** 待办勾选圈 24dp：未完成灰圈，完成蓝底白勾。 */
@Composable
fun CheckCircle(checked: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (checked) ArenTokens.Accent else Color.Transparent)
            .border(
                width = if (checked) 0.dp else 1.8.dp,
                color = if (checked) Color.Transparent else ArenTokens.BlockBorderLight,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = if (checked) "取消完成" else "完成" },
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Canvas(Modifier.size(14.dp)) {
                val stroke = 2.2.dp.toPx()
                drawLine(
                    Color.White,
                    Offset(size.width * 0.12f, size.height * 0.52f),
                    Offset(size.width * 0.42f, size.height * 0.82f),
                    strokeWidth = stroke, cap = StrokeCap.Round
                )
                drawLine(
                    Color.White,
                    Offset(size.width * 0.42f, size.height * 0.82f),
                    Offset(size.width * 0.9f, size.height * 0.2f),
                    strokeWidth = stroke, cap = StrokeCap.Round
                )
            }
        }
    }
}

/** 蓝色圆形 + 按钮（新建）。 */
@Composable
fun PlusFab(
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    onClick: () -> Unit
) {
    Box(
        modifier
            .size(size)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = ArenTokens.Accent.copy(alpha = 0.34f),
                spotColor = ArenTokens.Accent.copy(alpha = 0.34f)
            )
            .clip(CircleShape)
            .background(ArenTokens.Accent)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Text("+", fontSize = 28.sp, color = Color.White)
    }
}

/** 白色圆形齿轮钮（我的页）。 */
@Composable
fun GearCircleButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(42.dp)
            .shadow(
                elevation = ArenTokens.ShadowElevation,
                shape = CircleShape,
                ambientColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.ShadowAlpha),
                spotColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.ShadowAlpha)
            )
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "设置" },
        contentAlignment = Alignment.Center
    ) {
        val tint = MaterialTheme.colorScheme.onSurface
        Canvas(Modifier.size(22.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            val stroke = 1.7.dp.toPx()
            drawCircle(tint, radius = radius * 0.32f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            repeat(8) { index ->
                val angle = index * kotlin.math.PI / 4
                val start = Offset(
                    center.x + kotlin.math.cos(angle).toFloat() * radius * 0.58f,
                    center.y + kotlin.math.sin(angle).toFloat() * radius * 0.58f
                )
                val end = Offset(
                    center.x + kotlin.math.cos(angle).toFloat() * radius * 0.92f,
                    center.y + kotlin.math.sin(angle).toFloat() * radius * 0.92f
                )
                drawLine(tint, start, end, strokeWidth = stroke, cap = StrokeCap.Round)
            }
        }
    }
}

/**
 * 七天等宽选择器。刻意不用横向滚动，保证周日始终可见。
 * 1=周一 … 7=周日。
 */
@Composable
fun WeekdayChips(
    selected: Set<Int>,
    modifier: Modifier = Modifier,
    onToggle: (Int) -> Unit
) {
    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (day in 1..7) {
            val isSelected = day in selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                    .clickable { onToggle(day) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    labels[day - 1],
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** 白卡面板（导入/设置等次级页沿用一体卡片样式）。 */
@Composable
fun Panel(
    title: String? = null,
    modifier: Modifier = Modifier,
    contentPadding: Dp = ArenTokens.PanelPadding,
    shadowElevation: Dp = ArenTokens.PanelShadowElevation,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(ArenTokens.PanelRadius)
    Column(
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.PanelShadowAlpha),
                spotColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.PanelShadowAlpha)
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(contentPadding)
    ) {
        if (title != null) {
            Text(
                title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(12.dp))
        }
        content()
    }
}

/** 面板内条目：浅底、14dp 圆角、无描边。 */
@Composable
fun PanelItem(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ArenTokens.ItemRadius))
            .background(ArenTokens.ItemBgLight)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
