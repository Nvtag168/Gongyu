package com.ren.gongyu.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.domain.OverviewStats
import com.ren.gongyu.domain.XpRules
import com.ren.gongyu.ui.ArenTokens
import com.ren.gongyu.ui.Changelog
import com.ren.gongyu.ui.ReadingState
import com.ren.gongyu.ui.SerifFamily
import com.ren.gongyu.ui.components.AppCard
import com.ren.gongyu.ui.components.GearCircleButton
import com.ren.gongyu.ui.components.Hairline
import com.ren.gongyu.ui.components.PageHeader
import com.ren.gongyu.ui.components.ThinProgress
import com.ren.gongyu.ui.formatReadDuration
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

/**
 * 我的页：格言小字 + Lv 大字 + 经验数字 + 8dp 细蓝进度条，账目卡，设置/日志入口。
 * 齿轮打开设置抽屉（学期/休息日/数据/Key/更新日志）。
 */
@Composable
fun MeScreen(
    container: AppContainer,
    readingState: ReadingState,
    onOpenSettings: (focusChangelog: Boolean) -> Unit
) {
    val todos by container.todoRepository.todos.collectAsState(initial = emptyList())
    val totalXp by container.todoRepository.totalXp.collectAsState(initial = 0)
    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }

    val level = XpRules.level(totalXp)
    val levelStart = XpRules.levelStart(level)
    val nextAt = XpRules.nextLevelAt(level)
    val progress = if (nextAt > levelStart) {
        ((totalXp - levelStart).toFloat() / (nextAt - levelStart)).coerceIn(0f, 1f)
    } else 0f

    val streak = OverviewStats.streakDays(todos, today)
    val monday = today.minus(today.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
    val sunday = monday.plus(6, DateTimeUnit.DAY)
    val weekDone = (0..6).sumOf { offset ->
        OverviewStats.completedOn(todos, monday.plus(offset, DateTimeUnit.DAY))
    }
    val weekDue = todos.count { todo ->
        val due = todo.dueDate?.let { DateWeeks.parseIsoDate(it) }
        due != null && due in monday..sunday
    }
    val totalDone = todos.count { it.status == "DONE" }
    val weekReading = (readingState as? ReadingState.Ready)?.data?.weekReadSeconds

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ArenTokens.PageMargin)
    ) {
        Spacer(Modifier.height(20.dp))
        PageHeader(title = "我的") {
            GearCircleButton(onClick = { onOpenSettings(false) })
        }
        Spacer(Modifier.height(12.dp))

        // 经验卡
        AppCard(contentPadding = PaddingValues(18.dp)) {
            Text(
                "他山之石，可以攻玉",
                fontFamily = SerifFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    "Lv.$level",
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 42.sp
                )
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "$totalXp",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 22.sp
                    )
                    Text(
                        " / $nextAt",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            ThinProgress(
                fraction = progress,
                height = 8.dp,
                trackColor = ArenTokens.ExpTrack
            )
            Text(
                "再攒 ${nextAt - totalXp} 经验升到 Lv.${level + 1}",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        Spacer(Modifier.height(ArenTokens.PanelGap))

        // 账目卡
        AppCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
            LedgerRow("连续计划", "$streak", "天")
            Hairline()
            LedgerRow("本周完成", "$weekDone", "/ ${maxOf(weekDue, weekDone)} 件")
            Hairline()
            LedgerRow("累计完成待办", "$totalDone", "件")
            Hairline()
            LedgerRow(
                "本周读书",
                if (weekReading != null) formatReadDuration(weekReading) else "—",
                ""
            )
        }

        Spacer(Modifier.height(ArenTokens.PanelGap))

        // 入口卡
        AppCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 2.dp)) {
            LinkRow("设置", null) { onOpenSettings(false) }
            Hairline()
            LinkRow("更新日志", Changelog.CURRENT_VERSION) { onOpenSettings(true) }
        }

        Spacer(Modifier.height(110.dp))
    }
}

@Composable
private fun LedgerRow(label: String, value: String, unit: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 15.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(label, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f))
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Black, lineHeight = 22.sp)
        if (unit.isNotBlank()) {
            Text(
                " $unit",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LinkRow(label: String, trailing: String?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        if (trailing != null) {
            Text(
                trailing,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(" ›", fontSize = 16.sp, color = ArenTokens.TextFaint)
    }
}
