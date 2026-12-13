package com.ren.gongyu.import

/** 解析出的 CSV 原始表格。 */
data class ParsedCsv(
    val headers: List<String>,
    val hasHeader: Boolean,
    val rows: List<List<String>>,
    val delimiter: Char
)

/** 待办 CSV 的一行预览结果。 */
data class TodoImportRow(
    val index: Int,
    val selected: Boolean = true,
    val title: String = "",
    val dueDate: String? = null,
    val dueMinute: Int? = null,
    val plannedStartMinute: Int? = null,
    val plannedEndMinute: Int? = null,
    val estimatedMinutes: Int? = null,
    val priority: Int = 1,
    val status: String = "OPEN",
    val note: String? = null,
    val id: String? = null,
    val error: String? = null
) {
    val importable: Boolean get() = error == null
}

data class TodoImportResult(
    val inserted: Int,
    val updated: Int,
    val skippedDuplicates: Int,
    val importedRows: Int
)

/** 周次表达式解析结果。 */
data class WeekParseResult(
    val mask: Long? = null,
    val warning: String? = null,
    val error: String? = null
)
