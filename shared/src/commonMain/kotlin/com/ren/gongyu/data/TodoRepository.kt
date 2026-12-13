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
import kotlinx.datetime.toLocalDateTime

class TodoRepository(private val db: ArenDatabase) {

    val todos: Flow<List<TodoEntity>> = db.todoDao().observeAll()
    val totalXp: Flow<Int> = db.xpLogDao().observeTotal()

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
