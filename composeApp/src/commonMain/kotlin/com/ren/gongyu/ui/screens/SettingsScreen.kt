package com.ren.gongyu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.data.SettingsData
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.ui.ArenTokens
import com.ren.gongyu.ui.Changelog
import com.ren.gongyu.ui.WeReadGateway
import com.ren.gongyu.ui.components.AppCard
import com.ren.gongyu.ui.components.Hairline
import com.ren.gongyu.ui.components.PageHeader
import com.ren.gongyu.ui.components.PrimaryButton
import com.ren.gongyu.ui.components.WeekdayChips
import com.ren.gongyu.ui.rememberCopyText
import com.ren.gongyu.ui.rememberToday
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * 设置抽屉（我的页齿轮）：功能 / 学期 / 数据 / 更新日志。
 * 更新日志最新版展开，旧版整块折叠成一行，点开全展开，无嵌套折叠；底部留净空。
 */
@Composable
fun SettingsScreen(
    container: AppContainer,
    focusChangelog: Boolean = false,
    onBack: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenRestore: () -> Unit = {},
    onReadingKeyChanged: () -> Unit = {}
) {
    val semester by container.scheduleRepository.activeSemester.collectAsState(initial = null)
    val settings by container.settingsRepository.settings.collectAsState(initial = SettingsData())
    val scope = rememberCoroutineScope()
    val copyText = rememberCopyText()
    val scrollState = rememberScrollState()

    val sem = semester
    var name by remember(sem?.id) { mutableStateOf(sem?.name ?: "") }
    var startText by remember(sem?.id) { mutableStateOf(sem?.startMonday ?: "2026-09-07") }
    var weeksText by remember(sem?.id) { mutableStateOf((sem?.totalWeeks ?: 20).toString()) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    var keyText by remember { mutableStateOf(WeReadGateway.getKey()) }
    var keyMessage by remember { mutableStateOf<String?>(null) }
    var confirmClearSeed by remember { mutableStateOf(false) }
    var oldLogExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(focusChangelog) {
        if (focusChangelog) {
            // 滚到底部露出更新日志区。
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val parsed = DateWeeks.parseIsoDate(startText)
    val aligned = parsed?.let { DateWeeks.alignToMonday(it) }
    val today = rememberToday()
    val currentWeek = remember(today, sem?.startMonday, sem?.totalWeeks) {
        val s = sem ?: return@remember null
        DateWeeks.weekOf(today, LocalDate.parse(s.startMonday), s.totalWeeks)
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = ArenTokens.PageMargin)
            .navigationBarsPadding()
    ) {
        Spacer(Modifier.height(20.dp))
        PageHeader(title = "设置") {
            Box(
                Modifier
                    .height(42.dp)
                    .padding(0.dp)
                    .shadow(
                        elevation = ArenTokens.ShadowElevation,
                        shape = CircleShape,
                        ambientColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.ShadowAlpha),
                        spotColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.ShadowAlpha)
                    )
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("×", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        DrawerSectionTitle("功能")
        AppCard {
            Text("微信读书 Key", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                "读书页用，只存本机，不进仓库。Key 在微信读书 App「我 → 设置 → 微信读书 Skill」里复制。",
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )
            OutlinedTextField(
                value = keyText,
                onValueChange = { keyText = it },
                label = { Text("wrk- 开头的 Key") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            PrimaryButton(text = "保存 Key") {
                WeReadGateway.setKey(keyText)
                keyMessage = if (keyText.isBlank()) "已清除 Key" else "已保存，去读书页看看"
                onReadingKeyChanged()
            }
            keyMessage?.let {
                Text(
                    it,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Hairline()
            Spacer(Modifier.height(14.dp))
            Text("读书每日目标", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(15, 30, 45, 60).forEach { minutes ->
                    val selected = settings.readDailyGoalMinutes == minutes
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) ArenTokens.Accent
                                else ArenTokens.SurfaceMutedLight
                            )
                            .clickable {
                                scope.launch {
                                    container.settingsRepository.update {
                                        it.copy(readDailyGoalMinutes = minutes)
                                    }
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            "$minutes 分钟",
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) {
                                androidx.compose.ui.graphics.Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Hairline()
            Spacer(Modifier.height(14.dp))
            Text("休息日（完成待办经验 ×2）", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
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
            Spacer(Modifier.height(16.dp))
            Hairline()
            Spacer(Modifier.height(14.dp))
            SettingOptionRow(
                title = "读书数据刷新",
                options = listOf("跨天刷新", "每次打开"),
                selectedIndex = if (settings.readRefreshOnOpen) 1 else 0,
                note = "默认只在启动和跨天时拉取；选「每次打开」，切到读书页就重新拉一次。"
            ) { index ->
                scope.launch {
                    container.settingsRepository.update { it.copy(readRefreshOnOpen = index == 1) }
                }
            }
        }

        DrawerSectionTitle("周视图")
        AppCard {
            SettingOptionRow(
                title = "周末显示",
                options = listOf("显示", "隐藏"),
                selectedIndex = if (settings.weekViewShowWeekend) 0 else 1,
                note = "隐藏后日期条只到周五，左右滑也停在周五；计划块本身不会被改动。"
            ) { index ->
                scope.launch {
                    container.settingsRepository.update { it.copy(weekViewShowWeekend = index == 0) }
                }
            }
            Spacer(Modifier.height(16.dp))
            Hairline()
            Spacer(Modifier.height(14.dp))
            val startHourOptions = listOf(5, 6, 7, 8)
            SettingOptionRow(
                title = "时间轴起始",
                options = startHourOptions.map { "$it 点" },
                selectedIndex = startHourOptions.indexOf(settings.weekViewStartHour)
                    .takeIf { it >= 0 } ?: 1,
                note = "时间轴从几点开始画，默认 6 点；早于这点的安排会贴在顶部。"
            ) { index ->
                val hour = startHourOptions[index]
                scope.launch {
                    container.settingsRepository.update { it.copy(weekViewStartHour = hour) }
                }
            }
        }

        DrawerSectionTitle("待办与计划")
        AppCard {
            val planMinutesOptions = listOf(30, 60, 90, 120)
            SettingOptionRow(
                title = "新计划块默认时长",
                options = planMinutesOptions.map { "$it 分钟" },
                selectedIndex = planMinutesOptions.indexOf(settings.planBlockDefaultMinutes)
                    .takeIf { it >= 0 } ?: 3,
                note = "新建计划块时默认 19:00 开始，结束时间按这里补。"
            ) { index ->
                val minutes = planMinutesOptions[index]
                scope.launch {
                    container.settingsRepository.update { it.copy(planBlockDefaultMinutes = minutes) }
                }
            }
            Spacer(Modifier.height(16.dp))
            Hairline()
            Spacer(Modifier.height(14.dp))
            val estimateOptions = listOf(15, 30, 45, 60)
            SettingOptionRow(
                title = "导入期待办默认预计",
                options = estimateOptions.map { "$it 分钟" },
                selectedIndex = estimateOptions.indexOf(settings.defaultEstimateMinutes)
                    .takeIf { it >= 0 } ?: 1,
                note = "CSV 里没写预计分钟时，用这个值补。"
            ) { index ->
                val minutes = estimateOptions[index]
                scope.launch {
                    container.settingsRepository.update { it.copy(defaultEstimateMinutes = minutes) }
                }
            }
        }

        DrawerSectionTitle("学期")
        AppCard {
            if (sem == null) {
                Text(
                    "还没有学期数据，请重新完成引导。",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                SettingsField(name, { name = it }, "学期名称")
                Spacer(Modifier.height(12.dp))
                SettingsField(startText, { startText = it }, "开始日期 YYYY-MM-DD")
                if (parsed != null && aligned != null && parsed != aligned) {
                    Text(
                        "保存后自动对齐到 ${aligned.monthNumber} 月 ${aligned.dayOfMonth} 日周一",
                        fontSize = 13.sp,
                        color = ArenTokens.Accent,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                SettingsField(
                    weeksText,
                    { weeksText = it.filter { ch -> ch.isDigit() }.take(2) },
                    "总周数（1–60）"
                )
                Text(
                    if (currentWeek != null) "今天在第 $currentWeek 周" else "今天不在学期范围内",
                    fontSize = 13.sp,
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
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                error?.let {
                    Text(
                        it,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        DrawerSectionTitle("数据")
        AppCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 2.dp)) {
            SettingLinkRow("导入待办 CSV", null, onOpenImport)
            Hairline()
            SettingLinkRow("导出数据（复制到剪贴板）", null) {
                scope.launch {
                    val json = container.backupService.export(Changelog.CURRENT_VERSION)
                    copyText(json)
                    message = "已复制到剪贴板"
                }
            }
            Hairline()
            SettingLinkRow("恢复数据（从备份 JSON）", null, onOpenRestore)
            Hairline()
            SettingLinkRow("载入示例数据", null) {
                scope.launch {
                    try {
                        val result = container.sampleDataService.load(today)
                        message = "已载入示例：${result.todos} 条待办、${result.planBlocks} 个计划块、" +
                            "${result.oneOffs} 条单次日程。周视图已切到「${result.semesterName}」，" +
                            "清除示例后会切回你原来的学期。"
                    } catch (e: Exception) {
                        message = "载入示例失败：${e.message ?: "未知错误"}"
                    }
                }
            }
            Hairline()
            SettingLinkRow("清除示例数据", null) { confirmClearSeed = true }
        }
        message?.let {
            Text(
                it,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp)
            )
        }

        DrawerSectionTitle("更新日志")
        AppCard {
            val latest = Changelog.RELEASES.first()
            Text(
                "${latest.version} · ${latest.date}",
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
            latest.notes.forEach { note ->
                Text(
                    "· $note",
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            val older = Changelog.RELEASES.drop(1)
            if (older.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Hairline()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { oldLogExpanded = !oldLogExpanded }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (oldLogExpanded) "收起旧版本" else "旧版本（${older.size} 个）",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (oldLogExpanded) "▴" else "▾",
                        fontSize = 13.sp,
                        color = ArenTokens.TextFaint
                    )
                }
                if (oldLogExpanded) {
                    older.forEach { release ->
                        Text(
                            "${release.version} · ${release.date}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                        release.notes.forEach { note ->
                            Text(
                                "· $note",
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "攻玉 ${Changelog.CURRENT_VERSION} · 数据保存在本机，微信读书只读拉取",
            fontSize = 12.sp,
            color = ArenTokens.TextFaint,
            modifier = Modifier.padding(start = 4.dp)
        )
        // 抽屉底部净空，避免最后一行贴边。
        Spacer(Modifier.height(110.dp))
    }

    if (confirmClearSeed) {
        AlertDialog(
            onDismissRequest = { confirmClearSeed = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("清除示例数据", fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "只删 id 以 seed- 开头的示例待办、计划块和单次日程；示例学期里没有你" +
                        "自己的安排时，学期也一起删掉。你自己的记录一条不动。",
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearSeed = false
                    scope.launch {
                        val result = container.sampleDataService.clear()
                        message = if (result.total > 0) {
                            "已清除示例：${result.todos} 条待办、${result.planBlocks} 个计划块、" +
                                "${result.oneOffs} 条单次日程" +
                                if (result.semesters > 0) "，示例学期已删除" else ""
                        } else {
                            "没有示例数据"
                        }
                    }
                }) { Text("清除") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearSeed = false }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun SettingOptionRow(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    note: String? = null,
    onSelect: (Int) -> Unit
) {
    Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    if (note != null) {
        Text(
            note,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) ArenTokens.Accent else ArenTokens.SurfaceMutedLight)
                    .clickable { onSelect(index) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) {
                        androidx.compose.ui.graphics.Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun DrawerSectionTitle(text: String) {
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Black,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 22.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingLinkRow(label: String, trailing: String?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 15.sp)
        Spacer(Modifier.weight(1f))
        if (trailing != null) {
            Text(trailing, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(" ›", fontSize = 16.sp, color = ArenTokens.TextFaint)
    }
}

@Composable
private fun SettingsField(value: String, onValueChange: (String) -> Unit, label: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = fieldColors(),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = ArenTokens.ItemBgLight,
    unfocusedContainerColor = ArenTokens.ItemBgLight,
    focusedBorderColor = ArenTokens.Accent,
    unfocusedBorderColor = ArenTokens.DividerLight
)
