package com.ren.gongyu

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * 导航用的线图标，照 v11.27 攻玉的五枚：24 网格、1.8 线宽、圆头圆角。
 * 复习（刷新弧）、单词（卡片 Aa）、课表（时钟）、错玉（圈中叉）、我的（人）。
 */
private fun stroke(color: Color) = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)

/** 复习：一段刷新弧带箭头 */
@Composable
fun IconReview(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val s = size.width / 24f
        drawPath(Path().apply {
            moveTo(20f * s, 12f * s)
            arcTo(androidx.compose.ui.geometry.Rect(4f * s, 4f * s, 20f * s, 20f * s), -90f, 310f, false)
        }, color, style = stroke(color))
        drawPath(Path().apply {
            moveTo(20.5f * s, 3.5f * s); lineTo(20.5f * s, 7.5f * s); lineTo(16.5f * s, 7.5f * s)
        }, color, style = stroke(color))
    }
}

/** 单词：卡片里一个 A */
@Composable
fun IconWord(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val s = size.width / 24f
        drawPath(Path().apply {
            moveTo(4f * s, 5f * s)
            lineTo(20f * s, 5f * s)
            quadraticBezierTo(21f * s, 5f * s, 21f * s, 6f * s)
            lineTo(21f * s, 18f * s)
            quadraticBezierTo(21f * s, 19f * s, 20f * s, 19f * s)
            lineTo(4f * s, 19f * s)
            quadraticBezierTo(3f * s, 19f * s, 3f * s, 18f * s)
            lineTo(3f * s, 6f * s)
            quadraticBezierTo(3f * s, 5f * s, 4f * s, 5f * s)
            close()
        }, color, style = stroke(color))
        drawPath(Path().apply {
            moveTo(9.5f * s, 15.5f * s); lineTo(12f * s, 9f * s); lineTo(14.5f * s, 15.5f * s)
            moveTo(10.4f * s, 13.5f * s); lineTo(13.6f * s, 13.5f * s)
        }, color, style = stroke(color))
    }
}

/** 课表：时钟 */
@Composable
fun IconClock(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val s = size.width / 24f
        drawCircle(color, radius = 8.5f * s, center = Offset(12f * s, 12f * s), style = stroke(color))
        drawPath(Path().apply {
            moveTo(12f * s, 7.5f * s); lineTo(12f * s, 12f * s); lineTo(15f * s, 14f * s)
        }, color, style = stroke(color))
    }
}

/** 错玉：圈中一道磨痕（叉） */
@Composable
fun IconWrong(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val s = size.width / 24f
        drawCircle(color, radius = 8.5f * s, center = Offset(12f * s, 12f * s), style = stroke(color))
        drawPath(Path().apply {
            moveTo(9.5f * s, 9.5f * s); lineTo(14.5f * s, 14.5f * s)
            moveTo(14.5f * s, 9.5f * s); lineTo(9.5f * s, 14.5f * s)
        }, color, style = stroke(color))
    }
}

/** 我的：人 */
@Composable
fun IconPerson(color: Color) {
    Canvas(Modifier.size(22.dp)) {
        val s = size.width / 24f
        drawCircle(color, radius = 3.6f * s, center = Offset(12f * s, 8f * s), style = stroke(color))
        drawPath(Path().apply {
            moveTo(5f * s, 20f * s)
            cubicTo(6.2f * s, 16.6f * s, 8.8f * s, 15f * s, 12f * s, 15f * s)
            cubicTo(15.2f * s, 15f * s, 17.8f * s, 16.6f * s, 19f * s, 20f * s)
        }, color, style = stroke(color))
    }
}
