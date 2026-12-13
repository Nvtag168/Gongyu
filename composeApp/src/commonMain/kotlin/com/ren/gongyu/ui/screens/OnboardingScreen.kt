package com.ren.gongyu.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.ui.components.PrimaryButton
import com.ren.gongyu.ui.components.SecondaryButton
import com.ren.gongyu.ui.components.WeekdayChips
import kotlinx.coroutines.launch

/** 首次启动：建学期（起始日默认 2026-09-07，总周数默认 20）。 */
@Composable
fun OnboardingScreen(
    container: AppContainer,
    onFinished: () -> Unit,
    onImport: () -> Unit
) {
    var name by remember { mutableStateOf("本学期") }
    var startText by remember { mutableStateOf("2026-09-07") }
    var totalWeeks by remember { mutableIntStateOf(20) }
    var restDays by remember { mutableStateOf(setOf(6, 7)) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val parsedDate = DateWeeks.parseIsoDate(startText)
    val aligned = parsedDate?.let { DateWeeks.alignToMonday(it) }

    fun finish(goImport: Boolean) {
        if (saving) return
        if (parsedDate == null) {
            error = "日期格式应为 YYYY-MM-DD"
            return
        }
        saving = true
        error = null
        scope.launch {
            try {
                container.scheduleRepository.createFirstSemester(
                    name = name,
                    startMonday = DateWeeks.alignToMonday(parsedDate),
                    totalWeeks = totalWeeks
                )
                container.settingsRepository.update {
                    it.copy(onboardingCompleted = true, restDays = restDays.sorted())
                }
                if (goImport) onImport() else onFinished()
            } catch (e: Exception) {
                error = "保存失败：${e.message ?: "未知错误"}"
            } finally {
                saving = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(32.dp))
        Text(
            "攻玉",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text("建一个学期", style = MaterialTheme.typography.headlineMedium)
        Text(
            "计划块按周重复，先确定学期的起始日与总周数",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("学期名称（可空）") },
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
        if (parsedDate != null && aligned != null && parsedDate != aligned) {
            Text(
                "已对齐到 ${aligned.monthNumber} 月 ${aligned.dayOfMonth} 日周一",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("总周数", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = { if (totalWeeks > 1) totalWeeks-- }) { Text("−") }
            Text("$totalWeeks 周", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { if (totalWeeks < 60) totalWeeks++ }) { Text("＋") }
        }

        Spacer(Modifier.height(20.dp))
        Text("休息日（经验 ×2，不参与连续天数）", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        WeekdayChips(
            selected = restDays,
            modifier = Modifier.fillMaxWidth()
        ) { day ->
            restDays = if (day in restDays) restDays - day else restDays + day
        }

        error?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp)
            )
        }

        Spacer(Modifier.height(32.dp))
        PrimaryButton(
            text = if (saving) "保存中…" else "开始使用",
            enabled = !saving
        ) { finish(goImport = false) }
        Spacer(Modifier.height(10.dp))
        SecondaryButton("导入待办 CSV", Modifier.fillMaxWidth()) {
            finish(goImport = true)
        }
        Spacer(Modifier.height(32.dp))
    }
}
