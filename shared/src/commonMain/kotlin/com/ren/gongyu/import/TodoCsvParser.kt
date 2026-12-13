package com.ren.gongyu.import

import com.ren.gongyu.domain.DateWeeks
import kotlinx.datetime.LocalDate

/** 待办 CSV 的列识别与逐行校验（开发指令 8.7）。 */
object TodoCsvParser {

    private val titleNames = listOf("标题", "任务", "待办", "事项")
    private val dueDateNames = listOf("截止日期", "日期")
    private val dueTimeNames = listOf("截止时间", "时间")
    private val estimateNames = listOf("预计分钟", "预计用时", "预计")
    private val priorityNames = listOf("优先级")
    private val statusNames = listOf("状态")
    private val noteNames = listOf("备注", "说明")
    private val idNames = listOf("id", "ID")

    fun buildRows(csv: ParsedCsv, defaultEstimateMinutes: Int): List<TodoImportRow> {
        val titleCol = find(csv, titleNames)
        val dueDateCol = find(csv, dueDateNames)
        val dueTimeCol = find(csv, dueTimeNames)
        val estimateCol = find(csv, estimateNames)
        val priorityCol = find(csv, priorityNames)
        val statusCol = find(csv, statusNames)
        val noteCol = find(csv, noteNames)
        val idCol = find(csv, idNames)

        return csv.rows.mapIndexed { index, row ->
            fun cell(column: Int?): String =
                if (column == null) "" else row.getOrNull(column)?.trim().orEmpty()

            val title = cell(titleCol)
            val dueDateRaw = cell(dueDateCol)
            val dueTimeRaw = cell(dueTimeCol)
            val estimateRaw = cell(estimateCol)
            val priorityRaw = cell(priorityCol)
            val statusRaw = cell(statusCol)
            val note = cell(noteCol).ifBlank { null }
            val id = cell(idCol).ifBlank { null }

            val errors = mutableListOf<String>()
            if (title.isBlank()) errors.add("标题为空")
            if (dueDateRaw.isBlank()) {
                errors.add("截止日期为空")
            } else if (DateWeeks.parseIsoDate(dueDateRaw) == null) {
                errors.add("截止日期应为 YYYY-MM-DD")
            }

            val dueMinute = when {
                dueTimeRaw.isBlank() -> null
                else -> DateWeeks.parseMinute(dueTimeRaw).also {
                    if (it == null) errors.add("截止时间应为 HH:mm")
                }
            }
            val planned = PlannedTimeParser.parse(note)

            val estimate = when {
                estimateRaw.isBlank() -> null
                else -> estimateRaw.toIntOrNull().also { value ->
                    if (value == null || value <= 0) errors.add("预计分钟应为正整数")
                }
            }

            val priority = when {
                priorityRaw.isBlank() -> 1
                priorityRaw == "低" -> 0
                priorityRaw == "普通" -> 1
                priorityRaw == "高" -> 2
                else -> {
                    errors.add("优先级只能是 低 / 普通 / 高")
                    1
                }
            }

            val status = when {
                statusRaw.isBlank() -> "OPEN"
                statusRaw.equals("OPEN", ignoreCase = true) -> "OPEN"
                statusRaw.equals("DONE", ignoreCase = true) -> "DONE"
                else -> {
                    errors.add("状态只能是 OPEN / DONE")
                    "OPEN"
                }
            }

            TodoImportRow(
                index = index,
                title = title,
                dueDate = dueDateRaw.ifBlank { null },
                dueMinute = dueMinute,
                plannedStartMinute = planned?.startMinute,
                plannedEndMinute = planned?.endMinute,
                estimatedMinutes = estimate,
                priority = priority,
                status = status,
                note = note,
                id = id,
                error = errors.takeIf { it.isNotEmpty() }?.joinToString("；")
            )
        }
    }

    /** 表头存在但缺少必填列时给出整体提示。 */
    fun headerError(csv: ParsedCsv): String? {
        if (!csv.hasHeader) return null
        val hasTitle = find(csv, titleNames) != null
        val hasDue = find(csv, dueDateNames) != null
        return when {
            !hasTitle && !hasDue -> "表头需要包含「标题」与「截止日期」列"
            !hasTitle -> "表头缺少「标题」列"
            !hasDue -> "表头缺少「截止日期」列"
            else -> null
        }
    }

    private fun find(csv: ParsedCsv, names: List<String>): Int? {
        if (!csv.hasHeader) {
            return when (names) {
                titleNames -> 0
                dueDateNames -> 1
                dueTimeNames -> 2
                estimateNames -> 3
                priorityNames -> 4
                statusNames -> 5
                noteNames -> 6
                idNames -> 7
                else -> null
            }
        }
        return csv.headers.indexOfFirst { header ->
            names.any { name -> header.trim().equals(name, ignoreCase = true) }
        }.takeIf { it >= 0 }
    }

    fun priorityLabel(priority: Int): String = when (priority) {
        0 -> "低"
        2 -> "高"
        else -> "普通"
    }
}

/** 供测试与导入摘要使用。 */
fun TodoImportRow.effectiveDueMinute(): Int = dueMinute ?: 1439

fun TodoImportRow.dueDateOrNull(): LocalDate? = dueDate?.let { DateWeeks.parseIsoDate(it) }
