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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.data.SettingsData
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.import.CsvParser
import com.ren.gongyu.import.ParsedCsv
import com.ren.gongyu.import.TodoCsvParser
import com.ren.gongyu.import.TodoImportResult
import com.ren.gongyu.import.TodoImportRow
import com.ren.gongyu.import.effectiveDueMinute
import com.ren.gongyu.platform.decodeTextBytes
import com.ren.gongyu.ui.components.PrimaryButton
import com.ren.gongyu.ui.components.SecondaryButton
import com.ren.gongyu.ui.components.Panel
import com.ren.gongyu.ui.components.SectionTitle
import com.ren.gongyu.ui.components.SimpleTopBar
import com.ren.gongyu.ui.rememberCsvFilePicker
import kotlinx.coroutines.launch

/** 待办 CSV：选文件 → 预览勾选 → 单事务入库。 */
@Composable
fun ImportScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val settings by container.settingsRepository.settings.collectAsState(initial = SettingsData())
    var fileName by remember { mutableStateOf<String?>(null) }
    var csv by remember { mutableStateOf<ParsedCsv?>(null) }
    var headerError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<TodoImportResult?>(null) }
    val scope = rememberCoroutineScope()

    val rows: List<TodoImportRow> = remember(csv, settings.defaultEstimateMinutes) {
        csv?.let { TodoCsvParser.buildRows(it, settings.defaultEstimateMinutes) } ?: emptyList()
    }
    var selected by remember(csv, settings.defaultEstimateMinutes) {
        mutableStateOf(rows.filter { it.importable }.map { it.index }.toSet())
    }

    val picker = rememberCsvFilePicker { picked, readError ->
        if (readError != null) {
            error = readError
            return@rememberCsvFilePicker
        }
        if (picked == null) return@rememberCsvFilePicker
        try {
            val text = decodeTextBytes(picked.bytes)
            val parsed = CsvParser.parse(text)
            fileName = picked.displayName
            csv = parsed
            headerError = TodoCsvParser.headerError(parsed)
            error = null
        } catch (e: Exception) {
            error = "读取文件失败：${e.message ?: "未知错误"}"
        }
    }

    Column(Modifier.fillMaxSize()) {
        SimpleTopBar(title = "导入待办 CSV", onBack = onBack)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SecondaryButton(if (csv == null) "选择 CSV 文件" else "重新选择") { picker() }
                Spacer(Modifier.width(12.dp))
                Text(
                    fileName ?: "表头需含「标题」「截止日期」",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            headerError?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (csv != null) {
                val currentCsv = csv
                Spacer(Modifier.height(12.dp))
                val importable = rows.count { it.importable }
                val errorCount = rows.count { it.error != null }
                Panel(
                    title = "预览 · 共 ${rows.size} 行，可导入 $importable 行，错误 $errorCount 行",
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        rows.forEach { row ->
                            TodoPreviewRow(
                                row = row,
                                lineNumber = row.index + if (currentCsv?.hasHeader == true) 2 else 1,
                                checked = row.index in selected,
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + row.index else selected - row.index
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            } else {
                Spacer(Modifier.height(12.dp))
                Panel(title = "说明") {
                    Text(
                        "1. 选择待办 CSV\n2. 逐行核对并勾选\n3. 确认后一次性写入\n4. 重复文件再导入不会产生重复待办",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "截止时间留空按 23:59；优先级、状态留空分别按「普通」「OPEN」处理。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            error?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
            Spacer(Modifier.height(120.dp))
        }

        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                if (csv == null) "尚未选择文件"
                else "已选 ${selected.size} 行 · 已存在的待办会更新字段",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("取消", Modifier.weight(1f)) { onBack() }
                PrimaryButton(
                    text = if (busy) "导入中…" else "确认导入",
                    modifier = Modifier.weight(1f),
                    enabled = !busy && csv != null && headerError == null && selected.isNotEmpty()
                ) {
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            val payload = rows.map { it.copy(selected = it.index in selected) }
                            result = container.todoImportService.import(
                                payload,
                                settings.defaultEstimateMinutes
                            )
                        } catch (e: Exception) {
                            error = "导入失败，未写入任何数据：${e.message ?: "未知错误"}"
                        } finally {
                            busy = false
                        }
                    }
                }
            }
        }
    }

    result?.let { r ->
        AlertDialog(
            onDismissRequest = { },
            title = { Text("导入完成") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("新增待办 ${r.inserted} 条")
                    Text("更新已有 ${r.updated} 条")
                    Text("处理行数 ${r.importedRows} 行")
                }
            },
            confirmButton = {
                TextButton(onClick = { onDone() }) { Text("完成") }
            }
        )
    }
}

@Composable
private fun TodoPreviewRow(
    row: TodoImportRow,
    lineNumber: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .clickable(enabled = row.importable) { onCheckedChange(!checked) },
            verticalAlignment = Alignment.Top
        ) {
            Checkbox(
                checked = checked && row.importable,
                enabled = row.importable,
                onCheckedChange = onCheckedChange
            )
            Column(Modifier.weight(1f)) {
                Text(row.title.ifBlank { "（未命名）" }, style = MaterialTheme.typography.bodyLarge)
                val due = row.dueDate ?: "无日期"
                val time = row.dueMinute?.let { DateWeeks.formatMinute(it) }
                    ?: DateWeeks.formatMinute(row.effectiveDueMinute())
                Text(
                    "$due $time · ${TodoCsvParser.priorityLabel(row.priority)}" +
                        " · 预计 ${row.estimatedMinutes ?: "-"} 分",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                row.note?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                row.error?.let {
                    Text(
                        "第 $lineNumber 行：$it",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
    }
}
