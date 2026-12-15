package com.ren.gongyu.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
actual fun rememberCsvFilePicker(onPicked: (PickedCsvFile?, String?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val callback by rememberUpdatedState(onPicked)

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            callback(null, null)
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val name = queryDisplayName(context, uri)
                    val stream = context.contentResolver.openInputStream(uri)
                        ?: return@withContext null to "无法打开文件：系统没有返回可读取的数据"
                    val bytes = stream.use { it.readBytes() }
                    if (bytes.isEmpty()) {
                        null to "文件是空的，请重新选择"
                    } else {
                        PickedCsvFile(name, bytes) to null
                    }
                } catch (e: SecurityException) {
                    null to "没有读取该文件的权限，请重新选择文件"
                } catch (e: java.io.FileNotFoundException) {
                    null to "找不到文件，可能已被移动或删除"
                } catch (e: Exception) {
                    null to "无法读取文件：${e.message ?: "未知错误"}"
                }
            }
            callback(result.first, result.second)
        }
    }

    return {
        launcher.launch(
            arrayOf(
                "text/csv",
                "text/comma-separated-values",
                "application/json",
                "text/json",
                "text/plain",
                "application/vnd.ms-excel",
                "application/octet-stream",
                "*/*"
            )
        )
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    val value = cursor.getString(index)
                    if (!value.isNullOrBlank()) return value
                }
            }
        }
    return uri.lastPathSegment ?: "待办清单.csv"
}

@Composable
actual fun rememberCopyText(): (String) -> Unit {
    val context = LocalContext.current
    return { text ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("攻玉数据", text))
    }
}
