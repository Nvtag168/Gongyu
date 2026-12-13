package com.ren.gongyu.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.data.SettingsData
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.ui.ArenTokens
import com.ren.gongyu.ui.components.Panel
import com.ren.gongyu.ui.components.PrimaryButton
import com.ren.gongyu.ui.components.SimpleTopBar
import com.ren.gongyu.ui.components.WeekdayChips
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

@Composable
fun SettingsScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenImport: () -> Unit
) {
    val semester by container.scheduleRepository.activeSemester.collectAsState(initial = null)
    val settings by container.settingsRepository.settings.collectAsState(initial = SettingsData())
    val scope = rememberCoroutineScope()

    val sem = semester
    var name by remember(sem?.id) { mutableStateOf(sem?.name ?: "") }
    var startText by remember(sem?.id) { mutableStateOf(sem?.startMonday ?: "2026-09-07") }
    var weeksText by remember(sem?.id) { mutableStateOf((sem?.totalWeeks ?: 20).toString()) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val parsed = DateWeeks.parseIsoDate(startText)
    val aligned = parsed?.let { DateWeeks.alignToMonday(it) }
    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
    val currentWeek = remember(today, sem?.startMonday, sem?.totalWeeks) {
        val s = sem ?: return@remember null
        DateWeeks.weekOf(today, LocalDate.parse(s.startMonday), s.totalWeeks)
    }

    Column(Modifier.fillMaxSize()) {
        SimpleTopBar(title = "设置", onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            Panel(title = "学期") {
                if (sem == null) {
                    Text(
                        "还没有学期数据，请重新完成引导。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("学期名称") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { startText = it },
                        label = { Text("开始日期 YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (parsed != null && aligned != null && parsed != aligned) {
                        Text(
                            "保存后自动对齐到 ${aligned.monthNumber} 月 ${aligned.dayOfMonth} 日周一",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = weeksText,
                        onValueChange = { weeksText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("总周数（1–60）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        if (currentWeek != null) "今天在第 $currentWeek 周" else "今天不在学期范围内",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        text = if (saving) "保存中…" else "保存学期",
                        enabled = !saving
                    ) {
                        val date = DateWeeks.parseIsoDate(startText)
                        val weeks = weeksText.toIntOrNull()
                        when {
                            date == null -> error = "日期格式应为 YYYY-MM-DD"
                            weeks == null || weeks !in 1..60 -> error = "总周数需在 1–60 之间"
                            else -> {
                                error = null
                                saving = true
                                scope.launch {
                                    try {
                                        container.scheduleRepository.updateSemester(
                                            id = sem.id,
                                            name = name,
                                            startMonday = DateWeeks.alignToMonday(date),
                                            totalWeeks = weeks
                                        )
                                        message = "已保存。周视图会按新的学期范围重新换算。"
                                    } catch (e: Exception) {
                                        error = "保存失败：${e.message ?: "未知错误"}"
                                    } finally {
                                        saving = false
                                    }
                                }
                            }
                        }
                    }
                    message?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    error?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(ArenTokens.PanelGap))
            Panel(title = "休息日（完成待办经验 ×2）") {
                WeekdayChips(
                    selected = settings.restDays.toSet(),
                    modifier = Modifier.fillMaxWidth()
                ) { day ->
                    val checked = day in settings.restDays
                    val next = if (checked) settings.restDays - day else settings.restDays + day
                    scope.launch {
                        container.settingsRepository.update { it.copy(restDays = next.sorted()) }
                    }
                }
            }

            Spacer(Modifier.height(ArenTokens.PanelGap))
            Panel(title = "数据") {
                OutlinedButton(
                    onClick = onOpenImport,
                    shape = RoundedCornerShape(ArenTokens.ItemRadius)
                ) {
                    Text("导入待办 CSV")
                }
            }

            Spacer(Modifier.height(ArenTokens.PanelGap))
            Panel(title = "关于") {
                Text("攻玉 v2.0.0.0", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "全部数据保存在本机；当前版本不声明网络权限。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}
