package com.ren.gongyu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ren.gongyu.backup.BackupApplyCount
import com.ren.gongyu.backup.BackupParseResult
import com.ren.gongyu.backup.BackupRestoreResult
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.platform.decodeTextBytes
import com.ren.gongyu.ui.components.Panel
import com.ren.gongyu.ui.components.PrimaryButton
import com.ren.gongyu.ui.components.SecondaryButton
import com.ren.gongyu.ui.components.SimpleTopBar
import com.ren.gongyu.ui.rememberCsvFilePicker
import kotlinx.coroutines.launch

/**
 * 恢复数据：选 JSON 文件或粘贴文本 → 数量预览 → 确认后先写数据库，再写设置。
 * 已结算的经验不会因恢复旧待办而重复发放。
 */
@Composable
fun RestoreScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    var text by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<BackupRestoreResult?>(null) }
    val scope = rememberCoroutineScope()

    val parsed = remember(text) {
        if (text.isBlank()) null else container.backupService.parse(text)
    }
    val success = parsed as? BackupParseResult.Success
    val failure = parsed as? BackupParseResult.Failure
    val preview = success?.preview

    val picker = rememberCsvFilePicker { picked, readError ->
        if (readError != null) {
            error = readError
            return@rememberCsvFilePicker
        }
        if (picked == null) return@rememberCsvFilePicker
        try {
            text = decodeTextBytes(picked.bytes)
            fileName = picked.displayName
            error = null
        } catch (e: Exception) {
            error = "读取文件失败：${e.message ?: "未知错误"}"
        }
    }

    Column(Modifier.fillMaxSize()) {
        SimpleTopBar(title = "恢复数据", onBack = onBack)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SecondaryButton(if (text.isBlank()) "选择 JSON 文件" else "重新选择") { picker() }
                Spacer(Modifier.width(12.dp))
                Text(
                    fileName ?: "也可以把导出的 JSON 直接粘到下面",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    error = null
                },
                label = { Text("备份 JSON") },
                placeholder = { Text("把设置里导出的内容粘到这里") },
                minLines = 5,
                maxLines = 9,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            failure?.let {
                Text(
                    it.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (preview != null) {
                Spacer(Modifier.height(14.dp))
                Panel(title = "预览 · 格式版本 ${preview.schemaVersion}") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PreviewLine(
                            "学期",
                            preview.semesterName?.let { name -> "$name（${preview.semesterWeeks} 周）" }
                                ?: "备份里没有"
                        )
                        PreviewLine("待办", "${preview.todoCount} 条（已完成 ${preview.doneTodoCount}）")
                        PreviewLine("计划块", "${preview.planBlockCount} 条")
                        PreviewLine("单次日程", "${preview.oneOffCount} 条")
                        PreviewLine("经验流水", "${preview.xpLogCount} 条，合计 ${preview.xpTotal} 点")
                        PreviewLine(
                            "设置项",
                            if (preview.settingsIncluded) "包含，会覆盖当前设置" else "不包含"
                        )
                    }
                    if (preview.warnings.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        preview.warnings.forEach { warning ->
                            Text(
                                "· $warning",
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Panel(title = "写入规则") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RuleLine("按 id 覆盖：同一条记录（同一个 id）整条替换成备份里的内容；备份里没有的 id 直接新增。")
                    RuleLine("备份里没有的旧记录不删，继续留在库里。")
                    RuleLine("备份里的学期会成为当前学期；原来的学期记录保留但不再启用。")
                    RuleLine("日程、待办和经验一起写入，设置在数据库提交后单独恢复。")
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
            val current = preview
            Text(
                when {
                    current == null -> "尚未识别到备份"
                    else -> "将写入：学期 ${if (current.semesterName == null) 0 else 1} 个 · 待办 " +
                        "${current.todoCount} 条 · 计划块 ${current.planBlockCount} 条 · 单次日程 " +
                        "${current.oneOffCount} 条"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("取消", Modifier.weight(1f)) { onBack() }
                PrimaryButton(
                    text = if (busy) "恢复中…" else "恢复数据",
                    modifier = Modifier.weight(1f),
                    enabled = !busy && success != null
                ) {
                    confirm = true
                }
            }
        }
    }

    val ready = success
    if (confirm && ready != null) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("确认恢复", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "学期 ${if (preview?.semesterName == null) 0 else 1} 个 · 待办 " +
                            "${preview?.todoCount ?: 0} 条 · 计划块 ${preview?.planBlockCount ?: 0} 条 · " +
                            "单次日程 ${preview?.oneOffCount ?: 0} 条",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        "同 ID 覆盖，保留已结算经验和其他本机记录。设置单独恢复。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    confirm = false
                    busy = true
                    error = null
                    scope.launch {
                        try {
                            result = container.backupService.restore(ready.file)
                        } catch (e: Exception) {
                            error = "数据库恢复失败：${e.message ?: "未知错误"}"
                        } finally {
                            busy = false
                        }
                    }
                }) { Text("确认写入") }
            },
            dismissButton = {
                TextButton(onClick = { confirm = false }) { Text("取消") }
            }
        )
    }

    result?.let { r ->
        AlertDialog(
            onDismissRequest = { },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (r.settingsFailed) "数据库已恢复，设置写入失败" else "恢复完成", fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    countLine("学期", r.semester)?.let { Text(it) }
                    countLine("待办", r.todos)?.let { Text(it) }
                    countLine("计划块", r.planBlocks)?.let { Text(it) }
                    countLine("单次日程", r.oneOffs)?.let { Text(it) }
                    countLine("经验流水", r.xpLogs)?.let { Text(it) }
                    Text(if (r.settingsFailed) "请检查存储空间后重新恢复设置" else if (r.settingsApplied) "设置项：已覆盖" else "设置项：备份里没有，保持原样")
                    if (r.skipped > 0) Text("跳过 ${r.skipped} 条（无效记录、缺少学期或重复奖励）")
                }
            },
            confirmButton = {
                TextButton(enabled = !busy, onClick = { onDone() }) { Text("完成") }
            },
            dismissButton = {
                if (r.settingsFailed && success != null) {
                    TextButton(enabled = !busy, onClick = {
                        busy = true
                        scope.launch {
                            try {
                                result = container.backupService.restoreSettings(success.file, r)
                            } finally {
                                busy = false
                            }
                        }
                    }) { Text(if (busy) "重试中…" else "仅重试设置") }
                }
            }
        )
    }
}

@Composable
private fun PreviewLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            label,
            fontSize = 13.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(72.dp)
        )
        Text(value, fontSize = 13.5.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun RuleLine(text: String) {
    Text(
        "· $text",
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private fun countLine(label: String, count: BackupApplyCount): String? =
    if (count.total == 0) null else "$label：新增 ${count.inserted}，覆盖 ${count.overwritten}"
