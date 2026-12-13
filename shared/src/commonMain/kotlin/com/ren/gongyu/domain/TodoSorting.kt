package com.ren.gongyu.domain

import com.ren.gongyu.data.db.TodoEntity

/**
 * 今日待办排序：有计划时段在前（按开始分钟），无时段在后；
 * 再按截止日期、截止时间、标题。
 */
object TodoSorting {
    fun dailyComparator(): Comparator<TodoEntity> =
        compareBy<TodoEntity> { it.plannedStartMinute ?: Int.MAX_VALUE }
            .thenBy { it.dueDate ?: "9999-12-31" }
            .thenBy { it.dueMinute ?: 1439 }
            .thenBy { it.title }
}
