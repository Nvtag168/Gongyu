package com.ren.gongyu.import

/**
 * CSV 底层解析。支持双引号、字段内逗号/换行、CRLF、BOM、`,`/`;`/Tab 自动识别。
 */
object CsvParser {

    fun parse(text: String, forcedDelimiter: Char? = null): ParsedCsv {
        val cleaned = text.removePrefix("\uFEFF")
        val delimiter = forcedDelimiter ?: detectDelimiter(cleaned)
        val records = parseRecords(cleaned, delimiter)
        if (records.isEmpty()) {
            return ParsedCsv(emptyList(), false, emptyList(), delimiter)
        }
        val first = records.first()
        val hasHeader = first.any { looksLikeHeader(it) }
        val headers = if (hasHeader) first.map { it.trim() }
        else first.indices.map { "第 ${it + 1} 列" }
        val rows = if (hasHeader) records.drop(1) else records
        return ParsedCsv(headers, hasHeader, rows, delimiter)
    }

    private fun looksLikeHeader(cell: String): Boolean {
        val c = cell.trim()
        if (c.isEmpty()) return false
        return listOf(
            "标题", "任务", "待办", "事项", "截止日期", "日期",
            "截止时间", "预计分钟", "预计用时", "优先级", "状态", "备注", "说明"
        ).any { c.equals(it, ignoreCase = true) || c.contains(it) }
    }

    private fun detectDelimiter(text: String): Char {
        var inQuotes = false
        val counts = mapOf(',' to 0, ';' to 0, '\t' to 0)
        var current = counts
        for (ch in text) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                !inQuotes && ch == '\n' -> break
                !inQuotes && ch in current -> current = current + (ch to (current[ch] ?: 0) + 1)
            }
        }
        val best = current.maxByOrNull { it.value }
        return if (best != null && best.value > 0) best.key else ','
    }

    private fun parseRecords(text: String, delimiter: Char): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0

        fun endField() {
            row.add(field.toString())
            field.clear()
        }

        fun endRow() {
            endField()
            if (row.any { it.isNotBlank() }) records.add(row)
            row = mutableListOf()
        }

        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i += 2
                    } else {
                        inQuotes = false
                        i++
                    }
                } else {
                    field.append(c)
                    i++
                }
            } else {
                when (c) {
                    '"' -> {
                        if (field.isEmpty()) inQuotes = true else field.append(c)
                        i++
                    }
                    delimiter -> {
                        endField()
                        i++
                    }
                    '\r' -> {
                        if (i + 1 < text.length && text[i + 1] == '\n') i++
                        endRow()
                        i++
                    }
                    '\n' -> {
                        endRow()
                        i++
                    }
                    else -> {
                        field.append(c)
                        i++
                    }
                }
            }
        }
        if (field.isNotEmpty() || row.isNotEmpty()) endRow()
        return records
    }
}
