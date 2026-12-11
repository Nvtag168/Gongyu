package com.ren.gongyu

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 课表页（v11.27 第 13 屏）：期末倒计时 + 学习搭子 + 课件摘要。 */
@Composable
fun CourseScreen(store: StudyStore, version: Int, onChanged: () -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var weeks by remember { mutableStateOf("") }
    var savedCard by remember { mutableStateOf(false) }

    val courses = remember(version) { store.courses() }
    val nearest = courses.firstOrNull()
    val daysLeft = (nearest?.weeksLeft ?: 0) * 7

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        PageTitle("课表", "这周该动 2 门，别等到最后一周。", Modifier.fallingIn(0))

        Spacer(Modifier.height(14.dp))
        InkCard(Modifier.fallingIn(1)) {
            HNum("$daysLeft", "天")
            Spacer(Modifier.height(6.dp))
            Text(
                "期末 · ${courses.size} 门课 · 最近一门「${nearest?.name ?: "还没加"}」还有 ${nearest?.weeksLeft ?: 0} 周",
                fontSize = Ty.body, color = T.inkSub, lineHeight = 22.sp
            )
        }

        Spacer(Modifier.height(14.dp))
        PaperCard(Modifier.fallingIn(2)) {
            BlockTitle("学习搭子", "不到 4 周就该开始了")
            Spacer(Modifier.height(6.dp))
            if (courses.isEmpty()) {
                Text("还没有课，在下面加一门。", fontSize = Ty.body, color = T.mut)
            } else {
                courses.forEachIndexed { i, c ->
                    val urgent = c.weeksLeft < 4
                    RowLine(
                        left = "${c.name} · 还有 ${c.weeksLeft} 周",
                        right = if (urgent) "该开始了" else "还早",
                        rightColor = if (urgent) T.ac else T.mut,
                        last = i == courses.size - 1
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("课名、还有几周，填进来它就替你盯着。", fontSize = 12.sp, color = T.mut, lineHeight = 20.sp)
        }

        Spacer(Modifier.height(14.dp))
        PaperCard(Modifier.fallingIn(3)) {
            BlockTitle("课件摘要", "长文压成三行")
            Spacer(Modifier.height(10.dp))
            Text(
                "原文：第三章 社会分层与社会流动……社会分层指社会成员在社会结构中处于不同位置……韦伯提出阶级、地位、政党三维度……",
                fontSize = 12.5.sp, color = T.faint, lineHeight = 21.sp
            )
            Spacer(Modifier.height(8.dp))
            Text("1. 社会分层是结构位置的不平等，不是个人能力差异。", fontSize = 13.sp, color = T.ink2, lineHeight = 22.sp)
            Text("2. 韦伯用阶级、地位、政党三维解释，比单一经济维度细。", fontSize = 13.sp, color = T.ink2, lineHeight = 22.sp)
            Text("3. 流动分代际与代内，教育是主通道，但通道在变窄。", fontSize = 13.sp, color = T.ink2, lineHeight = 22.sp)
            Spacer(Modifier.height(12.dp))
            PButton(if (savedCard) "已存为复习卡" else "存为复习卡") {
                store.addCard("课件", "社会分层的三个要点")
                savedCard = true
                onChanged()
            }
        }

        Spacer(Modifier.height(14.dp))
        if (adding) {
            PaperCard(Modifier.fallingIn(0)) {
                BlockTitle("加一门课")
                Spacer(Modifier.height(10.dp))
                PaperField(name, { name = it }, "课名")
                Spacer(Modifier.height(8.dp))
                PaperField(weeks, { weeks = it }, "还有几周（数字）")
                Spacer(Modifier.height(12.dp))
                Row {
                    Box(Modifier.weight(1f)) { GhostButton("收起") { adding = false } }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        PButton("存下", enabled = name.isNotBlank() && weeks.toIntOrNull() != null) {
                            store.addCourse(name, weeks.toInt())
                            name = ""; weeks = ""; adding = false; onChanged()
                        }
                    }
                }
            }
        } else {
            PButton("＋ 加一门课", modifier = Modifier.fallingIn(4)) { adding = true }
        }

        Spacer(Modifier.height(110.dp))
    }
}
