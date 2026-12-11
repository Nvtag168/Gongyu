package com.ren.gongyu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 错玉页（v11.27 第 14 屏，v11 新增）
 * 错题当璞玉：错的是还没磨到的地方，磨穿 = 连对两次不再错。
 * 一页只留一张墨卡——「按科目」那段题干落在墨上最清楚。
 */
@Composable
fun WrongScreen(store: StudyStore, version: Int, onChanged: () -> Unit) {
    var subject by remember { mutableStateOf("") }

    val allWrong = remember(version) { store.mistakeList() }
    val passed = remember(version) { store.passedList() }
    val subjects = remember(version) { store.subjectList() }
    val filtered = if (subject.isBlank()) allWrong else allWrong.filter { it.course == subject }
    val passedN = passed.size
    val wrongN = allWrong.size
    val total = (passedN + wrongN).coerceAtLeast(1)
    val progress = passedN.toFloat() / total
    val heavy = allWrong.firstOrNull()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        PageTitle("错玉", "错的不是题，是还没磨到的地方。", Modifier.fallingIn(0))

        Spacer(Modifier.height(14.dp))
        // 玉环卡：磨穿进度
        PaperCard(Modifier.fallingIn(1)) {
            Tag("错玉 · $wrongN 道待磨", accent = true)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                JadeRing(
                    progress = progress, size = 132.dp,
                    centerBig = "$passedN", centerSmall = "已磨穿",
                    innerDashed = true
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("玉不琢 · 不成器", fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        fontFamily = T.serif, color = T.ink, letterSpacing = 2.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "磨穿 = 连对 2 次\n还剩 $wrongN 道\n${allWrong.count { it.misses >= 3 }} 道错满 3 次",
                        fontSize = 12.5.sp, color = T.mut, lineHeight = 21.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        // 墨卡：按科目（唯一的墨）
        InkCard(Modifier.fallingIn(2)) {
            BlockTitle("按科目", "$wrongN 道", ink = true)
            Spacer(Modifier.height(6.dp))
            // 科目筛选行
            FlowRowSimple {
                Box(Modifier.padding(end = 6.dp, bottom = 6.dp)) {
                    Tag("全部", accent = subject.isBlank(), ink = true, square = true)
                }
                subjects.forEach { s ->
                    Box(Modifier.padding(end = 6.dp, bottom = 6.dp)
                        .pressClickable { subject = if (subject == s) "" else s }) {
                        Tag(s, accent = subject == s, ink = true, square = true)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            if (filtered.isEmpty()) {
                Text("这一科没有待磨的题了。", fontSize = Ty.body, color = T.inkSub)
            } else {
                filtered.take(5).forEachIndexed { i, c ->
                    QuestionLine(
                        badge = "×${c.misses.coerceAtLeast(1)}",
                        title = c.point,
                        sub = "${c.course} · 上次 ${shortDate(c.wrongAt)} · 错了 ${c.misses} 次",
                        action = "磨穿",
                        last = i == minOf(filtered.take(5).size, 5) - 1,
                        ink = true,
                        onAction = { store.grind(c.id); onChanged() }
                    )
                }
            }
        }

        if (heavy != null) {
            Spacer(Modifier.height(14.dp))
            PaperCard(Modifier.fallingIn(3)) {
                BlockTitle("磨得最久的一道", "错了 ${heavy.misses} 次")
                Spacer(Modifier.height(8.dp))
                Text(heavy.point, fontSize = 15.sp, fontFamily = T.serif, color = T.ink, lineHeight = 26.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    "${heavy.course} · 上次 ${shortDate(heavy.wrongAt)}",
                    fontSize = Ty.note, color = T.faint
                )
                Spacer(Modifier.height(12.dp))
                GhostButton("再磨一次") { store.grindAgain(heavy.id); onChanged() }
            }
        }

        if (passed.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            PaperCard(Modifier.fallingIn(4)) {
                BlockTitle("已磨穿", "$passedN 道")
                Spacer(Modifier.height(4.dp))
                passed.take(4).forEachIndexed { i, c ->
                    QuestionLine(
                        badge = "✓", title = c.point,
                        sub = "${shortDate(c.wrongAt)} 磨穿 · 连对 2 次",
                        done = true, last = i == minOf(passed.take(4).size, 4) - 1
                    )
                }
            }
        }

        Spacer(Modifier.height(110.dp))
    }
}
