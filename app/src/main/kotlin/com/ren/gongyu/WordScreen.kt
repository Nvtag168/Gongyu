package com.ren.gongyu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 单词页（v11.27 第 12 屏）：吸血鬼排队模式 + 难句拆骨。 */
@Composable
fun WordScreen(store: StudyStore, version: Int, onChanged: () -> Unit) {
    var idx by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }

    val words = remember(version) { store.words() }
    val total = remember(version) { store.wordTotal() }
    val known = remember(version) { store.wordKnown() }
    val cur = words.getOrNull(idx % (words.size.coerceAtLeast(1)))
    val roundN = (idx % 40) + 12
    val pct = if (total == 0) 0f else known.toFloat() / total

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        PageTitle("单词", "排队模式 · 已吸 $known 词。", Modifier.fallingIn(0))

        Spacer(Modifier.height(14.dp))
        InkCard(Modifier.fallingIn(1)) {
            Tag("今日单词 · 第 ${(idx % 3) + 1} 次见", accent = true, ink = true)
            Spacer(Modifier.height(10.dp))
            Text(
                cur?.text ?: "词库空了", fontSize = 44.sp, fontWeight = FontWeight.ExtraBold,
                fontFamily = T.serif, color = T.inkBig, lineHeight = 52.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(cur?.meaning ?: "下面加一个词", fontSize = 14.sp, color = T.inkSub)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("这一轮", fontSize = Ty.body, color = T.inkMute)
                Text("$known / $total", fontSize = Ty.body, fontWeight = FontWeight.Bold, color = T.inkBig)
            }
            Spacer(Modifier.height(6.dp))
            Prog(pct, ink = true)
        }

        Spacer(Modifier.height(14.dp))
        PaperCard(Modifier.fallingIn(2)) {
            BlockTitle("单词吸血鬼", "排队模式")
            Spacer(Modifier.height(10.dp))
            if (cur != null) {
                Text(
                    "「Fame in the internet age is ${cur.text} — here today, gone by dinner.」",
                    fontSize = 15.sp, fontFamily = T.serif, color = T.ink, lineHeight = 28.sp
                )
                Spacer(Modifier.height(8.dp))
                Text("${cur.meaning}。点开看用法，认识了就放它走。", fontSize = 13.sp, color = T.mut, lineHeight = 22.sp)
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(280)) + slideInVertically(tween(360)) { it / 5 }
                ) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "词根拆开记，比死背快。这个词你已经见过 ${cur.seen} 次。",
                            fontSize = 13.sp, color = T.ink2, lineHeight = 22.sp
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (!revealed) {
                    GhostButton("看用法") { revealed = true }
                } else {
                    Row {
                        Box(Modifier.weight(1f)) {
                            GhostButton("再想想") { revealed = false; idx++; store.grindAgainWord(cur.id); onChanged() }
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f)) {
                            PButton("认识") { revealed = false; idx++; store.markWord(cur.id, true); onChanged() }
                        }
                    }
                }
            } else {
                Text("词库空了，在下面加一个。", fontSize = Ty.body, color = T.mut)
            }
        }

        Spacer(Modifier.height(14.dp))
        PaperCard(Modifier.fallingIn(3)) {
            BlockTitle("难句拆骨", "把长句拆成主谓宾")
            Spacer(Modifier.height(10.dp))
            Text(
                "The committee has decided that the proposal, which was submitted last spring, should be reconsidered before the budget is finalized.",
                fontSize = 14.sp, fontFamily = T.serif, color = T.ink, lineHeight = 26.sp
            )
            Spacer(Modifier.height(8.dp))
            RowLine("主语 · The committee", "委员会")
            RowLine("谓语 · has decided", "已经决定")
            RowLine("宾语从句 · the proposal … be reconsidered", "提案应被重新审议")
            RowLine("插入定语 · which was submitted last spring", "去年春天提交的", last = true)
            Spacer(Modifier.height(10.dp))
            Text("整句：委员会已决定，这份去年春天提交的提案，应在预算敲定前重新审议。",
                fontSize = 13.sp, color = T.ink2, lineHeight = 22.sp)
        }

        Spacer(Modifier.height(14.dp))
        if (adding) {
            PaperCard(Modifier.fallingIn(0)) {
                BlockTitle("加一个词")
                Spacer(Modifier.height(10.dp))
                BasicTextField(
                    value = text, onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(fontSize = 15.sp, color = T.ink),
                    cursorBrush = SolidColor(T.ac), decorationBox = { inner ->
                        if (text.isEmpty()) Text("单词", fontSize = 14.sp, color = T.faint); inner()
                    }
                )
                Spacer(Modifier.height(8.dp))
                BasicTextField(
                    value = meaning, onValueChange = { meaning = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(fontSize = 15.sp, color = T.ink),
                    cursorBrush = SolidColor(T.ac), decorationBox = { inner ->
                        if (meaning.isEmpty()) Text("释义", fontSize = 14.sp, color = T.faint); inner()
                    }
                )
                Spacer(Modifier.height(12.dp))
                Row {
                    Box(Modifier.weight(1f)) { GhostButton("收起") { adding = false } }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        PButton("存下", enabled = text.isNotBlank()) {
                            store.addWord(text, meaning)
                            text = ""; meaning = ""; adding = false; onChanged()
                        }
                    }
                }
            }
        } else {
            PButton("＋ 加一个词", modifier = Modifier.fallingIn(4)) { adding = true }
        }

        Spacer(Modifier.height(110.dp))
    }
}
