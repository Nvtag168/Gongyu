package com.ren.gongyu.data

import com.ren.gongyu.data.db.ArenDatabase
import com.ren.gongyu.data.db.TodoEntity
import com.ren.gongyu.data.db.XpLogEntity
import com.ren.gongyu.data.db.writeTransaction
import com.ren.gongyu.domain.XpRules
import com.ren.gongyu.platform.randomId
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime

class TodoRepository(private val db: ArenDatabase) {

    val todos: Flow<List<TodoEntity>> = db.todoDao().observeAll()
    val totalXp: Flow<Int> = db.xpLogDao().observeTotal()

    /** 手动新建待办（待办页 + 按钮）。 */
    suspend fun addTodo(
        title: String,
        note: String?,
        dueDate: LocalDate?,
        dueMinute: Int?,
        priority: Int,
        estimatedMinutes: Int
    ) {
        db.todoDao().insert(
            TodoEntity(
                id = randomId(),
                title = title.trim(),
                note = note?.trim()?.ifBlank { null },
                dueDate = dueDate?.toString(),
                dueMinute = dueMinute,
                plannedStartMinute = null,
                plannedEndMinute = null,
                priority = priority.coerceIn(0, 2),
                estimatedMinutes = estimatedMinutes.coerceAtLeast(1),
                status = "OPEN",
                xpAwarded = 0,
                completedAt = null,
                createdAt = Clock.System.now().toEpochMilliseconds()
            )
        )
    }

    /** 改标题 / 备注 / 截止日期与时刻；完成状态只在卡片上勾选，这里不动。 */
    suspend fun updateTodo(
        id: String,
        title: String,
        note: String?,
        dueDate: LocalDate?,
        dueMinute: Int?
    ) {
        val todo = db.todoDao().getById(id) ?: return
        db.todoDao().update(
            todo.copy(
                title = title.trim(),
                note = note?.trim()?.ifBlank { null },
                dueDate = dueDate?.toString(),
                dueMinute = if (dueDate == null) null else dueMinute
            )
        )
    }

    /**
     * 删除待办。规则：
     * - 已结算的经验**不扣回**（XpLog 一律保留，总经验不变）；
     * - 流水里指向这条待办的 todoId 置空，避免留下悬空引用；
     * - 本周视图只看 todos 表，删了自然不再出现，不会牵连计划块。
     */
    suspend fun deleteTodo(id: String) = db.writeTransaction {
        db.xpLogDao().detachTodo(id)
        db.todoDao().deleteById(id)
    }

    /** 撤销删除：原样写回整条待办（经验流水关联不追溯）。 */
    suspend fun restoreTodo(todo: TodoEntity) {
        db.todoDao().insert(todo)
    }

    /**
     * 勾选完成 / 取消完成。经验只结算一次；取消完成与再次完成都不再改动 XpLog。
     */
    suspend fun toggleDone(
        todoId: String,
        restDays: Set<Int>,
        restDayBonus: Boolean
    ) = db.writeTransaction {
        val todo = db.todoDao().getById(todoId) ?: return@writeTransaction
        if (todo.status == "DONE") {
            db.todoDao().update(todo.copy(status = "OPEN", completedAt = null))
            return@writeTransaction
        }

        val now = Clock.System.now().toEpochMilliseconds()
        var awarded = todo.xpAwarded
        if (awarded == 0) {
            val completedLocal = Instant.fromEpochMilliseconds(now)
                .toLocalDateTime(TimeZone.currentSystemDefault())
            val restDay = XpRules.isRestDay(completedLocal.date, restDays)
            val xp = XpRules.calculate(
                priority = todo.priority,
                dueDate = todo.dueDate,
                dueMinute = todo.dueMinute,
                completedAt = completedLocal,
                isRestDay = restDay,
                restDayBonus = restDayBonus
            )
            val total = db.xpLogDao().total()
            db.xpLogDao().insert(
                XpLogEntity(
                    id = randomId(),
                    createdAt = now,
                    delta = xp,
                    reason = "TODO_COMPLETE",
                    todoId = todo.id,
                    totalAfter = total + xp
                )
            )
            awarded = 1
        }
        db.todoDao().update(
            todo.copy(status = "DONE", completedAt = now, xpAwarded = awarded)
        )
    }
}
