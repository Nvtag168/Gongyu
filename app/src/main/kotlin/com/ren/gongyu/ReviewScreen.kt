package com.ren.gongyu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

/** 复习页（v11.27 第 11 屏）：玉环是今日复习进度，下面是复习带路列表。 */
@Composable
fun ReviewScreen(store: StudyStore, version: Int, onChanged: () -> Unit) {
    var round by remember { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    var course by remember { mutableStateOf("") }
    var point by remember { mutableStateOf("") }

    val due = remember(version) { store.dueToday() }
    val dueN = due.size
    val masteredN = remember(version) { store.masteredCount() }
    val totalN = remember(version) { store.allCount() }
    val goal = (dueN + masteredN).coerceAtLeast(12)
    val progress = if (goal == 0) 0f else (masteredN.toFloat() / goal).coerceIn(0f, 1f)
    val mins = (dueN * 3).coerceAtLeast(1)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        PageTitle("复习", "今天先清掉最该复现的。", Modifier.fallingIn(0))

        Spacer(Modifier.height(14.dp))
        // 玉环卡：攻玉的器物，不用墨卡
        PaperCard(Modifier.fallingIn(1), emphasis = true) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Tag("今日复习", accent = true)
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                JadeRing(
                    progress = progress, size = 168.dp,
                    centerBig = "$dueN", centerSmall = "道"
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "他山之石 · 可以攻玉", fontSize = 19.sp, fontWeight = FontWeight.Bold,
                fontFamily = T.serif, color = T.ink,
                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                letterSpacing = 3.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "约 $mins 分钟 · 按遗忘曲线排\n玉环是今日复习进度，做完就满圈",
                fontSize = 12.5.sp, color = T.mut, lineHeight = 21.sp,
                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }

        Spacer(Modifier.height(14.dp))
        PaperCard(Modifier.fallingIn(2)) {
            BlockTitle("复习带路", "按遗忘曲线排")
            Spacer(Modifier.height(4.dp))
            if (due.isEmpty()) {
                Text("今天没有到期的，去下面加一张错题卡。", fontSize = Ty.body, color = T.mut)
            } else {
                due.take(6).forEachIndexed { i, c ->
                    val stage = when (c.round) { 0 -> "3天"; 1 -> "7天"; 2 -> "15天"; else -> "新" }
                    QuestionLine(
                        badge = stage,
                        title = c.point,
                        sub = "${c.course} · 错过 ${c.misses} 次",
                        action = "会了",
                        last = i == min(due.take(6).size, 6) - 1,
                        onAction = { store.master(c.id); onChanged() }
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        if (adding) {
            PaperCard(Modifier.fallingIn(3)) {
                BlockTitle("加一张错题卡")
                Spacer(Modifier.height(10.dp))
                PaperField(course, { course = it }, "科目，比如 高数")
                Spacer(Modifier.height(8.dp))
                PaperField(point, { point = it }, "错在哪个知识点")
                Spacer(Modifier.height(12.dp))
                Row {
                    Box(Modifier.weight(1f)) { GhostButton("收起") { adding = false } }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        PButton("存下", enabled = point.isNotBlank()) {
                            store.addCard(course.ifBlank { "未分科" }, point)
                            course = ""; point = ""; adding = false; onChanged()
                        }
                    }
                }
            }
        } else {
            PButton("＋ 加一张错题卡", modifier = Modifier.fallingIn(3)) { adding = true }
        }

        Spacer(Modifier.height(110.dp))
    }
}
