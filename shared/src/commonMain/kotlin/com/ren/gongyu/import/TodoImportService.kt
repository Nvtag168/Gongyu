package com.ren.gongyu.import

import com.ren.gongyu.data.db.ArenDatabase
import com.ren.gongyu.data.db.TodoEntity
import com.ren.gongyu.data.db.writeTransaction
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.platform.randomId
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/**
 * 待办 CSV 合并导入：有 id 按 id 匹配，否则按「标题 + 截止日期」；
 * 已存在则更新字段（完成的待办不回退为 OPEN、不重复结算经验）。
 * DONE 行不补发经验。
 */
class TodoImportService(private val db: ArenDatabase) {

    suspend fun import(
        rows: List<TodoImportRow>,
        defaultEstimateMinutes: Int
    ): TodoImportResult = db.writeTransaction {
        val todoDao = db.todoDao()
        val existing = todoDao.getAll()
        val byId = existing.associateBy { it.id }.toMutableMap()
        val byKey = existing.associateBy { "k:${it.title}|${it.dueDate}" }.toMutableMap()

        var inserted = 0
        var updated = 0
        var importedRows = 0

        rows.filter { it.selected && it.importable }.forEach { row ->
            importedRows++
            val dueDate = row.dueDate ?: return@forEach
            val key = "k:${row.title}|$dueDate"
            val existingTodo = row.id?.let { byId[it] } ?: byKey[key]
            val dueMinute = row.dueMinute

            if (existingTodo != null) {
                val keepDone = existingTodo.status == "DONE"
                val status = if (keepDone) "DONE" else row.status
                val completedAt = when {
                    existingTodo.completedAt != null -> existingTodo.completedAt
                    status == "DONE" -> dueDateTimeMillis(dueDate, dueMinute)
                    else -> null
                }
                val merged = existingTodo.copy(
                    title = row.title.trim(),
                    note = row.note,
                    dueMinute = dueMinute,
                    plannedStartMinute = row.plannedStartMinute,
                    plannedEndMinute = row.plannedEndMinute,
                    priority = row.priority,
                    estimatedMinutes = row.estimatedMinutes ?: existingTodo.estimatedMinutes,
                    status = status,
                    completedAt = completedAt
                )
                todoDao.update(merged)
                if (merged.title != existingTodo.title || merged.dueDate != existingTodo.dueDate) {
                    byKey.remove("k:${existingTodo.title}|${existingTodo.dueDate}")
                    byKey["k:${merged.title}|${merged.dueDate}"] = merged
                }
                updated++
                return@forEach
            }

            val completedAt = if (row.status == "DONE") {
                dueDateTimeMillis(dueDate, dueMinute)
            } else {
                null
            }
            val entity = TodoEntity(
                id = row.id?.takeIf { it.isNotBlank() } ?: randomId(),
                title = row.title.trim(),
                note = row.note,
                dueDate = dueDate,
                dueMinute = dueMinute,
                plannedStartMinute = row.plannedStartMinute,
                plannedEndMinute = row.plannedEndMinute,
                priority = row.priority,
                estimatedMinutes = row.estimatedMinutes ?: defaultEstimateMinutes,
                status = row.status,
                xpAwarded = 0,
                completedAt = completedAt,
                createdAt = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
            )
            todoDao.insert(entity)
            byId[entity.id] = entity
            byKey[key] = entity
            inserted++
        }

        TodoImportResult(
            inserted = inserted,
            updated = updated,
            skippedDuplicates = 0,
            importedRows = importedRows
        )
    }

    private fun dueDateTimeMillis(dueDate: String, dueMinute: Int?): Long? {
        val date = DateWeeks.parseIsoDate(dueDate) ?: return null
        val minute = dueMinute ?: 1439
        return LocalDateTime(date, LocalTime(minute / 60, minute % 60))
            .toInstant(TimeZone.currentSystemDefault())
            .toEpochMilliseconds()
    }
}
