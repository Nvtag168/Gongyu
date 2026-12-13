package com.ren.gongyu.platform

/** 生成 UUID 字符串主键。 */
expect fun randomId(): String

/**
 * CSV 文本解码：优先 UTF-8（去 BOM；严格解码失败则回退 GB18030，覆盖 Windows 导出）。
 */
expect fun decodeTextBytes(bytes: ByteArray): String

/** API 31+ 才支持真正的 RenderEffect 模糊；低版本退化为半透明卡片。 */
expect fun isBlurEffectSupported(): Boolean
