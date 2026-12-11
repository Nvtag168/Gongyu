package com.ren.gongyu

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 攻玉 · 设计令牌（照 器物 v11.27）
 *
 * 三色规矩：一枚主色（钴蓝）+ 一层墨 + 一张玉纸。除此之外不出现第四种颜色。
 * 卡片不是纯白，是同一块玉提亮一档，所以像两块同料玉器叠在一起。
 */
object T {
    // 玉纸：屏底与卡只差明度，不差材质
    val paper = Color(0xFFDBDAC7)
    val paperTop = Color(0xFFE7EDF1)
    val card = Color(0xFFE9EFF4)      // 玉卡，半透
    val cardSolid = Color(0xFFE9EFF4)
    val cline = Color(0xFFC7D5E1)
    val navbg = Color(0xFFEFF3F6)

    // 墨与字（纸偏冷，用蓝墨）
    val ink = Color(0xFF17344D)
    val ink2 = Color(0xFF33536E)
    val mut = Color(0xFF5D7A94)
    val faint = Color(0xFF8CA3B8)
    val line = Color(0xFFC7D5E1)
    val rowLine = Color(0x1717344D)   // rgba(23,52,77,.09)

    // 主色：钴蓝
    val ac = Color(0xFF1F5FA8)
    val tint = Color(0xFFD7E4F0)

    // 攻玉没有朱印：印章位一律用主色
    val seal = Color(0xFF1F5FA8)
    val sealText = Color(0xFFFFFFFF)

    // 墨卡：蓝墨（纸偏冷），字分三层
    val inkc = Color(0xFF232730)
    val inkBig = Color(0xFFEAF1F7)
    val inkSub = Color(0xFFA6BFDB)
    val inkMute = Color(0xFF8CA3B8)
    val acc = Color(0xFF74AEEA)       // 墨卡里的小东西用主色亮版
    val inkRow = Color(0x21FFFFFF)

    // 纸条（攻玉少用，保留以防）
    val stripBg = Color(0xFFF7FAFC)
    val stripLine = Color(0xFFD7E4F0)
    val tape = Color(0x57A6BFDB)

    val rCard = 20.dp
    val rIn = 16.dp
    val rBtn = 14.dp
    val rChip = 999.dp

    val serif = FontFamily.Serif
    val sans = FontFamily.Default
}

object Ty {
    val ptitle = 27.sp
    val h3 = 16.5.sp
    val hnum = 52.sp
    val body = 13.sp
    val bodyS = 12.5.sp
    val note = 11.sp
    val tiny = 10.5.sp
    val btn = 14.5.sp
}
