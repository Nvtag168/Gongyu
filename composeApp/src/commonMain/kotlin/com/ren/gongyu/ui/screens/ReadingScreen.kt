package com.ren.gongyu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.data.SettingsData
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.ui.ArenTokens
import com.ren.gongyu.ui.ReadingData
import com.ren.gongyu.ui.ReadingState
import com.ren.gongyu.ui.components.AppCard
import com.ren.gongyu.ui.components.GroupHead
import com.ren.gongyu.ui.components.Hairline
import com.ren.gongyu.ui.components.PageHeader
import com.ren.gongyu.ui.components.ThinProgress
import com.ren.gongyu.ui.formatReadDuration
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.todayIn

/**
 * 读书页：微信读书本周时长、连续天数、每日打卡格、正在读、累计账目。
 * 没填 Key / 拉不到时显示空状态和报错，不编造数据。
 */
@Composable
fun ReadingScreen(
    container: AppContainer,
    state: ReadingState,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val settings by container.settingsRepository.settings.collectAsState(initial = SettingsData())
    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
    val dailyGoal = settings.readDailyGoalMinutes.coerceAtLeast(1)
    val weeklyGoalMinutes = dailyGoal * 7

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ArenTokens.PageMargin)
    ) {
        Spacer(Modifier.height(20.dp))
        PageHeader(title = "读书", subtitle = "微信读书 · 本周读了多少")
        Spacer(Modifier.height(12.dp))

        when (state) {
            ReadingState.NoKey -> {
                AppCard {
                    Text("还没连微信读书", fontSize = 17.sp, fontWeight = FontWeight.Black)
                    Text(
                        "去「我的」右上角齿轮里填微信读书 Key，Key 在微信读书 App「我 → 设置 → 微信读书 Skill」里复制。只存本机，只读不写。",
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(ArenTokens.Accent)
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = 20.dp, vertical = 11.dp)
                    ) {
                        Text("去填 Key", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            ReadingState.Loading -> {
                AppCard {
                    Text(
                        "正在拉微信读书数据…",
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is ReadingState.Failed -> {
                AppCard {
                    Text("拉不到微信读书数据", fontSize = 17.sp, fontWeight = FontWeight.Black)
                    Text(
                        state.message,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ArenTokens.Accent)
                                .clickable(onClick = onRefresh)
                                .padding(horizontal = 20.dp, vertical = 11.dp)
                        ) {
                            Text("重试", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ArenTokens.SurfaceMutedLight)
                                .clickable(onClick = onOpenSettings)
                                .padding(horizontal = 20.dp, vertical = 11.dp)
                        ) {
                            Text(
                                "检查 Key",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            is ReadingState.Ready -> {
                ReadingContent(
                    data = state.data,
                    dailyGoal = dailyGoal,
                    weeklyGoalMinutes = weeklyGoalMinutes,
                    todayIndex = today.dayOfWeek.isoDayNumber - 1,
                    onRefresh = onRefresh
                )
            }
        }
        Spacer(Modifier.height(110.dp))
    }
}

@Composable
private fun ReadingContent(
    data: ReadingData,
    dailyGoal: Int,
    weeklyGoalMinutes: Int,
    todayIndex: Int,
    onRefresh: () -> Unit
) {
    val weekMinutes = data.weekReadSeconds / 60
    val remainMinutes = (weeklyGoalMinutes - weekMinutes).coerceAtLeast(0)

    // 本周阅读大卡
    AppCard {
        Text("本周阅读", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            Modifier.padding(top = 6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            val h = weekMinutes / 60
            val m = weekMinutes % 60
            if (h > 0) {
                Text("$h", fontSize = 38.sp, fontWeight = FontWeight.Black, lineHeight = 40.sp)
                Text(
                    " 小时 ",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    m.toString().padStart(2, '0'),
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 40.sp
                )
                Text(
                    " 分",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            } else {
                Text("$m", fontSize = 38.sp, fontWeight = FontWeight.Black, lineHeight = 40.sp)
                Text(
                    " 分钟",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "目标 ${weeklyGoalMinutes / 60} 小时",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    if (remainMinutes > 0) "还差 ${formatReadDuration(remainMinutes * 60)}"
                    else "本周目标已达成",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        ThinProgress(
            fraction = if (weeklyGoalMinutes > 0) {
                weekMinutes.toFloat() / weeklyGoalMinutes
            } else 0f
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth()) {
            StatCell("${data.todayMinutes}", "分钟", "今日", Modifier.weight(1f))
            StatCell("${data.streakDays}", "天", "连续打卡", Modifier.weight(1f))
            StatCell(formatReadDuration(data.monthReadSeconds), "", "本月累计", Modifier.weight(1.2f))
        }
    }

    Spacer(Modifier.height(ArenTokens.PanelGap))

    // 本周打卡格
    AppCard {
        GroupHead("本周打卡", "每日目标 $dailyGoal 分钟")
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            data.weekDayMinutes.forEachIndexed { index, minutes ->
                val isToday = index == todayIndex
                val met = minutes >= dailyGoal
                val future = index > todayIndex
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        DateWeeks.weekdayNames[index].removePrefix("周"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                when {
                                    isToday -> ArenTokens.Accent
                                    met -> Color(0xFFC9DDF2)
                                    minutes > 0 -> ArenTokens.AccentSoft
                                    else -> ArenTokens.SurfaceMutedLight
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            when {
                                isToday -> "今"
                                met -> "✓"
                                future -> "·"
                                minutes > 0 -> "✓"
                                else -> "—"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = when {
                                isToday -> Color.White
                                minutes > 0 -> ArenTokens.AccentDeep
                                else -> ArenTokens.TextFaint
                            }
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        if (future) "" else "${minutes}分",
                        fontSize = 10.5.sp,
                        color = ArenTokens.TextFaint
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(ArenTokens.PanelGap))

    // 正在读
    AppCard {
        GroupHead("正在读", "${data.books.size} 本")
        if (data.books.isEmpty()) {
            Text(
                "书架里没有正在读的书。",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 10.dp)
            )
        } else {
            data.books.forEachIndexed { index, book ->
                if (index > 0) Hairline()
                Column(Modifier.padding(vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            book.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            book.progressPercent?.let { "$it%" } ?: "—",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = ArenTokens.Accent
                        )
                    }
                    Text(
                        buildString {
                            if (book.author.isNotBlank()) append(book.author)
                            if (book.weekReadSeconds > 0) {
                                if (isNotEmpty()) append(" · ")
                                append("本周读了 ${formatReadDuration(book.weekReadSeconds)}")
                            }
                            if (isEmpty()) append("本周还没读这本")
                        },
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 3.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    ThinProgress(
                        fraction = (book.progressPercent ?: 0) / 100f,
                        height = 4.dp
                    )
                }
            }
        }
        Hairline()
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onRefresh)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("微信读书", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text(
                "已连接 · 点按刷新",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(" ›", fontSize = 16.sp, color = ArenTokens.TextFaint)
        }
        if (data.totalReadSeconds > 0) {
            Text(
                "累计阅读 ${formatReadDuration(data.totalReadSeconds)}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatCell(value: String, unit: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Black, lineHeight = 24.sp)
            if (unit.isNotBlank()) {
                Text(
                    " $unit",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
        Text(
            label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
