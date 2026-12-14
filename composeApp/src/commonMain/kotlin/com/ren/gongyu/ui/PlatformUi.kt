package com.ren.gongyu.ui

import androidx.compose.runtime.Composable

/** 用户从系统文件选择器挑到的 CSV。 */
data class PickedCsvFile(
    val displayName: String,
    val bytes: ByteArray
)

/** 打开系统文件选择器（SAF）。回调在主线程；读取失败时第二个参数是可读原因。 */
@Composable
expect fun rememberCsvFilePicker(onPicked: (PickedCsvFile?, String?) -> Unit): () -> Unit

/** Android 系统返回键。 */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

/** 复制文本到剪贴板（导出数据用）。 */
@Composable
expect fun rememberCopyText(): (String) -> Unit
