package com.ren.gongyu.domain

import com.ren.gongyu.data.db.TodoEntity
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/** 今日概览与周迷你柱状图取数。 */
object OverviewStats {

    private fun completedDate(todo: TodoEntity): LocalDate? {
        val millis = todo.completedAt ?: return null
        return Instant.fromEpochMilliseconds(millis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
    }

    fun completedOn(todos: List<TodoEntity>, date: LocalDate): Int =
        todos.count { it.status == "DONE" && completedDate(it) == date }

    fun dueOn(todos: List<TodoEntity>, date: LocalDate): Int =
        todos.count { it.dueDate == date.toString() }

    /** 今天完成数：按 completedAt 落在今天统计。 */
    fun completedToday(todos: List<TodoEntity>, today: LocalDate): Int = completedOn(todos, today)

    /** 今天进度分母：今天到期数与今天完成数取大，避免完成历史待办时 X > Y。 */
    fun totalToday(todos: List<TodoEntity>, today: LocalDate): Int =
        maxOf(dueOn(todos, today), completedToday(todos, today))

    /** 连续完成天数：从今天往前数，遇到没有完成记录的日期即停止。 */
    fun streakDays(todos: List<TodoEntity>, today: LocalDate): Int {
        val days = todos.filter { it.status == "DONE" }
            .mapNotNull { completedDate(it) }
            .toSet()
        var day = today
        var streak = 0
        while (day in days) {
            streak++
            day = day.minus(1, DateTimeUnit.DAY)
        }
        return streak
    }

    /** 本周 7 天（周一起）每天完成数，用于迷你柱状图。 */
    fun weekCounts(todos: List<TodoEntity>, monday: LocalDate): List<Int> =
        (0..6).map { completedOn(todos, monday.plus(it, DateTimeUnit.DAY)) }
}
