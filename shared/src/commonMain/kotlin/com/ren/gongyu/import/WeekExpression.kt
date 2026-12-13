package com.ren.gongyu.import

import com.ren.gongyu.domain.WeekMask

/**
 * 周次表达式解析（开发指令 8.2）：
 * `1-16`、`1-16周`、`1-16单`、`1-16(单)`、`1,3,5-9`、`2-16双`。
 * 超出 totalWeeks 的周不写入，返回 warning 计数。
 */
object WeekExpression {

    fun parse(expr: String, totalWeeks: Int): WeekParseResult {
        val cleaned = expr.trim()
            .replace("（", "(")
            .replace("）", ")")
            .replace("周次", "")
            .replace("第", "")
        if (cleaned.isBlank()) return WeekParseResult(error = "周次为空")
        // 去掉每个 token 末尾的“周”
        val tokens = cleaned.split(Regex("[,，、;；\\s]+"))
            .map { it.trim().removeSuffix("周") }
            .filter { it.isNotBlank() }
        if (tokens.isEmpty()) return WeekParseResult(error = "周次为空")

        var mask = 0L
        var outOfRange = 0
        for (token in tokens) {
            var t = token
            var parity: Int? = null
            when {
                t.endsWith("(单)") -> {
                    parity = 1
                    t = t.removeSuffix("(单)")
                }
                t.endsWith("(双)") -> {
                    parity = 0
                    t = t.removeSuffix("(双)")
                }
                t.endsWith("单") -> {
                    parity = 1
                    t = t.removeSuffix("单")
                }
                t.endsWith("双") -> {
                    parity = 0
                    t = t.removeSuffix("双")
                }
            }
            t = t.trim()
            val match = Regex("^(\\d+)(?:\\s*[-~—–至]\\s*(\\d+))?$").find(t)
                ?: return WeekParseResult(error = "周次「$token」无法识别")
            val from = match.groupValues[1].toIntOrNull()
                ?: return WeekParseResult(error = "周次「$token」无法识别")
            val to = match.groupValues[2].ifBlank { from.toString() }.toIntOrNull()
                ?: return WeekParseResult(error = "周次「$token」无法识别")
            if (from < 1) return WeekParseResult(error = "周次不能小于 1")
            if (from > to) return WeekParseResult(error = "周次范围「$token」起止颠倒")
            for (w in from..to) {
                if (w > totalWeeks) {
                    outOfRange++
                    continue
                }
                if (parity == null || w % 2 == parity) {
                    mask = mask or WeekMask.bit(w)
                }
            }
        }
        if (mask == 0L) {
            val extra = if (outOfRange > 0) "（全部超出总周数 $totalWeeks）" else ""
            return WeekParseResult(error = "周次没有落在 1..$totalWeeks 内$extra")
        }
        val warning = if (outOfRange > 0) {
            "$outOfRange 个超出总周数 $totalWeeks 的周已忽略"
        } else null
        return WeekParseResult(mask = mask, warning = warning)
    }
}
