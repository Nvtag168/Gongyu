package com.ren.gongyu.platform

import android.os.Build
import com.ren.gongyu.domain.TodoPanelRules
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.util.UUID

actual fun randomId(): String = UUID.randomUUID().toString()

actual fun isBlurEffectSupported(): Boolean =
    TodoPanelRules.supportsGlassBlur(Build.VERSION.SDK_INT)

actual fun decodeTextBytes(bytes: ByteArray): String {
    val text = try {
        val decoder = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        decoder.decode(ByteBuffer.wrap(bytes)).toString()
    } catch (_: Exception) {
        try {
            String(bytes, charset("GB18030"))
        } catch (_: Exception) {
            String(bytes, StandardCharsets.UTF_8)
        }
    }
    return text.removePrefix("\uFEFF")
}
