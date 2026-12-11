package com.ren.gongyu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

/**
 * 器物 v11.27 的公用件（攻玉版）。
 * 规矩：卡片是同一块玉提亮一档，不是纯白；墨卡一页只放一张；
 * 主色只出现在圆点、按钮、药丸、进度、玉环这几种小东西上。
 */

/** 玉卡：区块。v11.27 的光影是「外微影 + 顶部内侧一道亮线」，不是纯色块。 */
@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    pad: Dp = 18.dp,
    emphasis: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(T.rCard)
    Column(
        modifier.fillMaxWidth()
            // 攻玉的「今日复习」主卡在原稿里是双外环（2px 边 + 两道同心的淡蓝描边），
            // 用 drawBehind 画在卡片外沿，不进布局、不挤内容
            .drawBehind {
                if (!emphasis) return@drawBehind
                val w = 4.dp.toPx()
                val r = T.rCard.toPx()
                drawRoundRect(
                    color = Color(0xFFDDE5EA),
                    topLeft = Offset(-w, -w),
                    size = Size(size.width + w * 2, size.height + w * 2),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(r + w),
                    style = Stroke(w)
                )
                val w2 = w + 1.2.dp.toPx()
                drawRoundRect(
                    color = Color(0xFFC7D5E1),
                    topLeft = Offset(-w2, -w2),
                    size = Size(size.width + w2 * 2, size.height + w2 * 2),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(r + w2),
                    style = Stroke(1.2.dp.toPx())
                )
            }
            .shadow(
                7.dp, shape, clip = false,
                ambientColor = Color(0xFF3A2C1A).copy(alpha = .16f),
                spotColor = Color(0xFF3A2C1A).copy(alpha = .26f)
            )
            .clip(shape)
            .background(T.card)
            .border(if (emphasis) 2.dp else 1.dp, T.cline, shape)
            .drawWithContent {
                drawContent()
                val h = 1.dp.toPx()
                drawLine(
                    Color.White.copy(alpha = .72f),
                    Offset(0f, h / 2f), Offset(size.width, h / 2f), strokeWidth = h
                )
            }
            .padding(pad),
        content = content
    )
}

/** 墨卡：把一页里最重的那句结论放在这里。左上留一处 12% 的主色柔光，黑不至于死。 */
@Composable
fun InkCard(
    modifier: Modifier = Modifier,
    pad: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(T.rCard)
    Column(
        modifier.fillMaxWidth()
            .shadow(
                16.dp, shape, clip = false,
                ambientColor = Color(0xFF181210).copy(alpha = .5f),
                spotColor = Color(0xFF181210).copy(alpha = .7f)
            )
            .clip(shape)
            .background(T.inkc)
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(T.acc.copy(alpha = .12f), Color.Transparent),
                        center = Offset(size.width * .08f, 0f),
                        radius = size.width * 1.15f
                    )
                )
            }
            .border(1.dp, Color(0x12FFFFFF), shape)
            .padding(pad),
        content = content
    )
}

/** 区块标题：主色圆点 + 一个字 + 一句注 */
@Composable
fun BlockTitle(title: String, note: String = "", ink: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            // 原型里攻玉的区块记号是 11px 的空心玉环，不是实心点
            Modifier.size(11.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(2.5.dp, if (ink) T.acc else T.ac, RoundedCornerShape(6.dp))
        )
        Spacer(Modifier.width(9.dp))
        Text(
            title, fontSize = Ty.h3, fontWeight = FontWeight.Bold,
            fontFamily = T.serif, color = if (ink) T.inkBig else T.ink
        )
        if (note.isNotEmpty()) {
            Spacer(Modifier.width(9.dp))
            Text(
                note, fontSize = Ty.tiny, fontWeight = FontWeight.SemiBold,
                color = if (ink) T.acc else T.ac
            )
        }
    }
}

/** 一行：左名右数，最后一条没有下划线 */
@Composable
fun RowLine(
    left: String,
    right: String = "",
    last: Boolean = false,
    leftColor: Color = T.ink2,
    rightColor: Color = T.ink,
    ink: Boolean = false,
    sub: String = ""
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(Modifier.weight(1f)) {
                Text(left, fontSize = Ty.body, color = if (ink) T.inkBig else leftColor, lineHeight = 20.sp)
                if (sub.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(sub, fontSize = Ty.note, color = if (ink) T.inkMute else T.faint)
                }
            }
            if (right.isNotEmpty()) {
                Spacer(Modifier.width(12.dp))
                Text(
                    right, fontSize = Ty.body, fontWeight = FontWeight.SemiBold,
                    color = if (ink) T.inkBig else rightColor
                )
            }
        }
        if (!last) {
            Box(
                Modifier.fillMaxWidth().height(1.dp)
                    .background(if (ink) T.inkRow else T.rowLine)
            )
        }
    }
}

/** 题目行：左侧固定宽的等宽次数 + 题干 + 右侧动作 */
@Composable
fun QuestionLine(
    badge: String,
    title: String,
    sub: String,
    action: String = "",
    done: Boolean = false,
    last: Boolean = false,
    ink: Boolean = false,
    onAction: (() -> Unit)? = null
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 11.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                Modifier.width(38.dp).padding(top = 1.dp),
                contentAlignment = Alignment.TopStart
            ) {
                Text(
                    badge, fontSize = Ty.body, fontWeight = FontWeight.Bold,
                    color = when {
                        done -> if (ink) T.inkMute else T.faint
                        ink -> T.acc
                        else -> T.ac
                    }
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                if (done) {
                    Text(
                        title, fontSize = 14.sp, fontFamily = T.serif,
                        color = if (ink) T.inkMute else T.faint,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                    )
                } else {
                    Text(title, fontSize = 14.sp, fontFamily = T.serif,
                        color = if (ink) T.inkBig else T.ink, lineHeight = 22.sp)
                }
                if (sub.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    Text(sub, fontSize = Ty.note, color = if (ink) T.inkMute else T.faint, lineHeight = 17.sp)
                }
            }
            if (action.isNotEmpty() && !done && onAction != null) {
                Spacer(Modifier.width(8.dp))
                Box(Modifier.pressClickable { onAction() }) {
                    Text(action, fontSize = Ty.note, fontWeight = FontWeight.Bold,
                        color = if (ink) T.acc else T.ac)
                }
            }
        }
        if (!last) Box(
            Modifier.fillMaxWidth().height(1.dp)
                .background(if (ink) T.inkRow else T.rowLine)
        )
    }
}

/** 主按钮：整页至多一个 */
@Composable
fun PButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(48.dp)
            .clip(RoundedCornerShape(T.rBtn))
            .background(if (enabled) T.ac else T.cline)
            .pressClickable { if (enabled) onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text, fontSize = Ty.btn, fontWeight = FontWeight.Bold,
            color = if (enabled) Color.White else T.faint
        )
    }
}

/** 次按钮 */
@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(48.dp)
            .clip(RoundedCornerShape(T.rBtn))
            .background(T.tint)
            .pressClickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = Ty.btn, fontWeight = FontWeight.Bold, color = T.ac)
    }
}

/** 墨卡里的按钮：主色实心，靠内亮边从墨里抬起来 */
@Composable
fun InkButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(48.dp)
            .clip(RoundedCornerShape(T.rBtn))
            .background(T.ac)
            .border(1.dp, Color(0x29FFFFFF), RoundedCornerShape(T.rBtn))
            .pressClickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = Ty.btn, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun InkGhostButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().height(48.dp)
            .clip(RoundedCornerShape(T.rBtn))
            .background(Color(0x421F5FA8))
            .border(1.dp, Color(0x9E1F5FA8), RoundedCornerShape(T.rBtn))
            .pressClickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = Ty.btn, fontWeight = FontWeight.Bold, color = T.inkBig)
    }
}

/** 小药丸 */
@Composable
fun Tag(text: String, accent: Boolean = false, ink: Boolean = false, square: Boolean = false) {
    val shape = if (square) RoundedCornerShape(3.dp) else RoundedCornerShape(T.rChip)
    Box(
        Modifier
            .then(if (square) Modifier.border(1.dp, T.cline, shape) else Modifier)
            .clip(shape)
            .background(
                when {
                    accent && ink -> T.acc
                    accent -> T.ac
                    ink -> Color(0x1AFFFFFF)
                    else -> Color(0xFFE4EBF1)
                }
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text, fontSize = Ty.note, fontWeight = FontWeight.SemiBold,
            color = when {
                accent && ink -> Color.White
                accent -> Color.White
                ink -> Color(0xFFD7E4F0)
                else -> T.ink2
            }
        )
    }
}

/** 名字印：主色底白字（攻玉的印章位） */
@Composable
fun NameSeal(text: String, color: Color = T.ac) {
    Box(
        Modifier.size(56.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text, fontSize = 21.sp, fontWeight = FontWeight.Bold,
            fontFamily = T.serif, color = Color.White,
            textAlign = TextAlign.Center, lineHeight = 26.sp
        )
    }
}

/** 进度条 */
@Composable
fun Prog(pct: Float, ink: Boolean = false, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (ink) Color(0x21FFFFFF) else Color(0x1417344D))
    ) {
        Box(
            Modifier.fillMaxHeight().fillMaxWidth(pct.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(4.dp))
                .background(if (ink) T.acc else T.ac)
        )
    }
}

/** 开关 */
@Composable
fun Switch(on: Boolean, onToggle: () -> Unit) {
    Box(
        Modifier.width(46.dp).height(28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (on) T.ac else Color(0xFFCFD9E2))
            .clickable(
                interactionSource = MutableInteractionSource(),
                indication = null
            ) { onToggle() },
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            Modifier.padding(horizontal = 3.dp).size(22.dp)
                .clip(RoundedCornerShape(11.dp)).background(Color.White)
        )
    }
}

/** 页面标题：衬线大字 + 一句注 */
@Composable
fun PageTitle(title: String, sub: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Text(
            title, fontSize = Ty.ptitle, fontWeight = FontWeight.Bold,
            fontFamily = T.serif, color = T.ink
        )
        Spacer(Modifier.height(5.dp))
        Text(sub, fontSize = Ty.bodyS, color = T.mut, lineHeight = 21.sp)
    }
}

/** 齿轮按钮 */
@Composable
fun GearButton(onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(T.card)
            .border(1.dp, T.cline, RoundedCornerShape(12.dp))
            .pressClickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        GearIcon(T.ink2)
    }
}

/** 输入框：玉卡底，一行 */
@Composable
fun PaperField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minHeight: Dp = 0.dp
) {
    androidx.compose.foundation.text.BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth()
            .then(if (minHeight > 0.dp) Modifier.heightIn(min = minHeight) else Modifier)
            .clip(RoundedCornerShape(12.dp))
            .background(T.cardSolid)
            .border(1.dp, T.cline, RoundedCornerShape(12.dp))
            .padding(horizontal = 13.dp, vertical = 11.dp),
        singleLine = singleLine,
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = T.ink),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(T.ac),
        decorationBox = { inner ->
            if (value.isEmpty() && placeholder.isNotEmpty()) {
                Text(placeholder, fontSize = 14.sp, color = T.faint)
            }
            inner()
        }
    )
}

/** 墨卡里的大数字 */
@Composable
fun HNum(text: String, unit: String = "", ink: Boolean = true) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text, fontSize = Ty.hnum, fontWeight = FontWeight.Bold,
            fontFamily = T.serif, color = if (ink) T.inkBig else T.ac, lineHeight = 52.sp
        )
        if (unit.isNotEmpty()) {
            Spacer(Modifier.width(2.dp))
            Text(unit, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = if (ink) T.inkSub else T.ink)
        }
    }
}

/**
 * 玉环：攻玉的招牌。钴蓝渐变弧 + 一圈浅玉底 + 内圈虚线（玉璧的孔）。
 * progress 0..1，中心放数字和一行小字。
 */
@Composable
fun JadeRing(
    progress: Float,
    size: Dp = 168.dp,
    centerBig: String,
    centerSmall: String,
    innerDashed: Boolean = false,
    ink: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val strokeW = (size.toPx() * 0.085f)
            val inset = strokeW / 2f + 2f
            val arcSize = Size(size.toPx() - inset * 2, size.toPx() - inset * 2)
            val topLeft = Offset(inset, inset)
            // 浅玉底环
            drawArc(
                color = if (ink) Color(0x1FFFFFFF) else Color(0x211F5FA8),
                startAngle = 0f, sweepAngle = 360f, useCenter = false,
                topLeft = topLeft, size = arcSize,
                style = Stroke(width = strokeW)
            )
            // 进度弧：从正上方顺时针
            val p = progress.coerceIn(0f, 1f)
            if (p > 0f) {
                drawArc(
                    color = if (ink) T.acc else T.ac,
                    startAngle = -90f, sweepAngle = 360f * p, useCenter = false,
                    topLeft = topLeft, size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
            // 内圈：玉璧的孔，可选虚线
            val innerInset = inset + strokeW + 6f
            val innerSize = Size(size.toPx() - innerInset * 2, size.toPx() - innerInset * 2)
            if (innerDashed) {
                val r = innerSize.minDimension / 2f
                val cx = size.toPx() / 2f
                val cy = size.toPx() / 2f
                var a = 0f
                while (a < 360f) {
                    val rad = Math.toRadians(a.toDouble()).toFloat()
                    val x = cx + kotlin.math.cos(rad) * r
                    val y = cy + kotlin.math.sin(rad) * r
                    drawCircle(
                        color = if (ink) Color(0x80A6BFDB) else Color(0x591F5FA8), radius = 1.1f,
                        center = Offset(x, y)
                    )
                    a += 12f
                }
            } else {
                drawArc(
                    color = if (ink) Color(0x33FFFFFF) else Color(0x331F5FA8),
                    startAngle = 0f, sweepAngle = 360f, useCenter = false,
                    topLeft = Offset(innerInset, innerInset), size = innerSize,
                    style = Stroke(width = 1f)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                centerBig, fontSize = (size.value * 0.24f).sp, fontWeight = FontWeight.Bold,
                fontFamily = T.serif, color = if (ink) T.inkBig else T.ink, lineHeight = (size.value * 0.26f).sp
            )
            if (centerSmall.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(centerSmall, fontSize = (size.value * 0.065f).sp,
                    color = if (ink) T.inkSub else T.mut)
            }
        }
    }
}

/** 极简换行容器：不拉 FlowRow 依赖，自己算摆得下几个 */
@Composable
fun FlowRowSimple(content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(
        content = content,
        modifier = Modifier.fillMaxWidth()
    ) { measurables, constraints ->
        val maxW = constraints.maxWidth
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
        val rows = mutableListOf<MutableList<androidx.compose.ui.layout.Placeable>>()
        var cur = mutableListOf<androidx.compose.ui.layout.Placeable>()
        var curW = 0
        placeables.forEach { p ->
            if (curW + p.width > maxW && cur.isNotEmpty()) {
                rows.add(cur); cur = mutableListOf(); curW = 0
            }
            cur.add(p); curW += p.width
        }
        if (cur.isNotEmpty()) rows.add(cur)
        val h = rows.sumOf { row -> row.maxOfOrNull { it.height } ?: 0 }
        layout(maxW, h) {
            var y = 0
            rows.forEach { row ->
                var x = 0
                row.forEach { p -> p.placeRelative(x, y); x += p.width }
                y += row.maxOfOrNull { it.height } ?: 0
            }
        }
    }
}

/** 短日期 MM.dd */
fun shortDate(ms: Long): String =
    java.text.SimpleDateFormat("MM.dd", java.util.Locale.CHINA).format(java.util.Date(ms))

/** 齿轮图标：8 齿闭合轮廓 + 中心圆 */
@Composable
fun GearIcon(color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val cx = size.width / 2
        val cy = size.height / 2
        val outer = size.minDimension * 0.42f
        val inner = size.minDimension * 0.32f
        val teeth = 8
        val path = androidx.compose.ui.graphics.Path()
        for (i in 0 until teeth * 2) {
            val a = i * Math.PI.toFloat() / teeth - Math.PI.toFloat() / 2
            val r = if (i % 2 == 0) outer else inner
            val x = cx + kotlin.math.cos(a) * r
            val y = cy + kotlin.math.sin(a) * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color, style = Stroke(1.7f))
        drawCircle(color, radius = size.minDimension * 0.12f,
            center = Offset(cx, cy), style = Stroke(1.7f))
    }
}
