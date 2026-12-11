package com.ren.gongyu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 我的页（v11.27 第 15 屏）：专注环 + 六格数字；设置/示例/日志收进齿轮抽屉。 */
@Composable
fun MeScreen(store: StudyStore, version: Int, onChanged: () -> Unit) {
    var sheet by remember { mutableStateOf(false) }
    var focusOn by remember { mutableStateOf(true) }
    var scrambleOn by remember { mutableStateOf(true) }
    var confirmClear by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf("") }

    val dueN = remember(version) { store.dueCount() }
    val masteredN = remember(version) { store.masteredCount() }
    val allN = remember(version) { store.allCount() }
    val wordKnown = remember(version) { store.wordKnown() }
    val wordTotal = remember(version) { store.wordTotal() }
    val wrongN = remember(version) { store.mistakeCount() }
    val passedN = remember(version) { store.passedCount() }
    val courseN = remember(version) { store.courses().size }
    val demoN = remember(version) { store.demoCount() }
    val focusProgress = (masteredN.toFloat() / 30f).coerceIn(0f, 1f)
    val shown = countUp(dueN)

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().fallingIn(0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(Modifier.weight(1f)) {
                    Text("攻玉 · 我的", fontSize = Ty.ptitle, fontWeight = FontWeight.Bold,
                        fontFamily = T.serif, color = T.ink)
                    Spacer(Modifier.height(5.dp))
                    Text("$courseN 门课 · 节奏还在手里。", fontSize = Ty.bodyS, color = T.mut)
                }
                GearButton { sheet = true }
            }

            Spacer(Modifier.height(14.dp))
            InkCard(Modifier.fallingIn(1)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    JadeRing(progress = focusProgress, size = 96.dp,
                        centerBig = "$masteredN/30", centerSmall = "", ink = true)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("专注环 · 今天复习", fontSize = 17.sp, fontWeight = FontWeight.Bold,
                            color = T.inkBig)
                        Spacer(Modifier.height(6.dp))
                        Text("单词、演讲和难句都在往前走，慢一点没关系，别断。",
                            fontSize = Ty.body, color = T.inkSub, lineHeight = 21.sp)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            PaperCard(Modifier.fallingIn(2)) {
                BlockTitle("这一程", "数字都算数")
                Spacer(Modifier.height(10.dp))
                val grid = listOf(
                    "$dueN" to "今天复习 · 道",
                    "$wordKnown 词" to "已吸 · 共 $wordTotal",
                    "$passedN 道" to "磨穿 · 错玉",
                    "$wrongN 道" to "待磨 · 错玉",
                    "$masteredN" to "已掌握 · 张",
                    "$courseN 门" to "在跟 · 课程"
                )
                grid.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        row.forEach { (num, label) ->
                            Column(Modifier.weight(1f)) {
                                Text(num, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                    fontFamily = T.serif, color = T.ac)
                                Spacer(Modifier.height(3.dp))
                                Text(label, fontSize = Ty.note, color = T.faint)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("想调设置、看更新日志，点右上角的齿轮", fontSize = 12.sp, color = T.faint,
                modifier = Modifier.fillMaxWidth().fallingIn(3))

            Spacer(Modifier.height(110.dp))
        }

        // 齿轮抽屉
        AnimatedVisibility(
            visible = sheet,
            enter = fadeIn(tween(200)), exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize()
                    .background(Color(0x66000000))
                    .pressClickable { sheet = false })
                Column(
                    Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(T.cardSolid)
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("设置与日志", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            fontFamily = T.serif, color = T.ink)
                        Text("×", fontSize = 24.sp, color = T.mut,
                            modifier = Modifier.pressClickable { sheet = false })
                    }
                    Spacer(Modifier.height(16.dp))
                    BlockTitle("设置")
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("专注提醒", fontSize = 14.sp, color = T.ink)
                            Text("复习带路到点提醒", fontSize = Ty.note, color = T.faint)
                        }
                        Switch(focusOn) { focusOn = !focusOn }
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("碎时间模式", fontSize = 14.sp, color = T.ink)
                            Text("排队时自动出单词", fontSize = Ty.note, color = T.faint)
                        }
                        Switch(scrambleOn) { scrambleOn = !scrambleOn }
                    }
                    Spacer(Modifier.height(12.dp))

                    BlockTitle("示例数据", "现有 $demoN 条")
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Box(Modifier.weight(1f)) { GhostButton("重新载入示例") { store.reseedDemo(); onChanged(); toast = "示例已补回" } }
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f)) {
                            PButton(if (confirmClear) "再点一次确认" else "清除示例") {
                                if (confirmClear) { store.clearDemo(); onChanged(); confirmClear = false; toast = "示例已清空" }
                                else confirmClear = true
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))

                    BlockTitle("更新日志", CURRENT_VERSION)
                    Spacer(Modifier.height(10.dp))
                    RELEASES.forEach { r ->
                        Column(Modifier.padding(bottom = 12.dp)) {
                            Text("${r.version} · ${r.date}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = T.ac)
                            r.points.forEach { p ->
                                Text("· $p", fontSize = 12.sp, color = T.ink2, lineHeight = 19.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }

        if (toast.isNotEmpty()) {
            LaunchedEffect(toast) {
                kotlinx.coroutines.delay(1600)
                toast = ""
            }
            Box(Modifier.align(Alignment.Center)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xDD17344D))
                .padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(toast, fontSize = 14.sp, color = Color.White)
            }
        }
    }
}
