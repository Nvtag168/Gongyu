package com.ren.gongyu

/**
 * 示例数据统一管。规矩跟白驹/砚台那套一样：
 * 示例条目 id 都以 seed- 开头，「清除示例数据」只删这些。
 */
object Demo {
    const val PREFIX = "seed-"
    fun isSeed(id: String): Boolean = id.startsWith(PREFIX)
}
