package com.ren.gongyu.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GearIconButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    IconButton(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = "设置" }
    ) {
        Canvas(Modifier.size(20.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            val stroke = 1.8.dp.toPx()
            drawCircle(tint, radius = radius * 0.48f, center = center, style = Stroke(stroke))
            drawCircle(tint, radius = radius * 0.16f, center = center, style = Stroke(stroke))
            repeat(8) { index ->
                val angle = (index * 45.0) * PI / 180.0
                val start = Offset(
                    center.x + cos(angle).toFloat() * radius * 0.58f,
                    center.y + sin(angle).toFloat() * radius * 0.58f
                )
                val end = Offset(
                    center.x + cos(angle).toFloat() * radius * 0.92f,
                    center.y + sin(angle).toFloat() * radius * 0.92f
                )
                drawLine(tint, start, end, strokeWidth = stroke, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
fun ChevronIconButton(
    pointLeft: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.semantics {
            contentDescription = if (pointLeft) "上一周" else "下一周"
        }
    ) {
        Canvas(Modifier.size(18.dp).alpha(if (enabled) 1f else 0.3f)) {
            val stroke = 2.dp.toPx()
            val leftX = if (pointLeft) size.width * 0.62f else size.width * 0.38f
            val rightX = if (pointLeft) size.width * 0.38f else size.width * 0.62f
            drawLine(
                tint,
                Offset(leftX, size.height * 0.18f),
                Offset(rightX, size.height * 0.5f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                tint,
                Offset(rightX, size.height * 0.5f),
                Offset(leftX, size.height * 0.82f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun PlusIconButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        modifier = modifier.semantics { contentDescription = "添加计划块" }
    ) {
        Text(
            "+",
            fontSize = 26.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
