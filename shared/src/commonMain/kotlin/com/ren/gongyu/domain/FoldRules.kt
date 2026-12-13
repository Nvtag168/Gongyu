package com.ren.gongyu.domain

import com.ren.gongyu.data.db.TodoEntity

/** 今日页折叠规则：默认只露出前 3 条未完成待办。 */
data class FoldResult(
    val visibleCount: Int,
    val hiddenCount: Int
) {
    val showToggle: Boolean get() = hiddenCount > 0
}

object FoldRules {
    const val LIMIT = 3

    fun of(total: Int, limit: Int = LIMIT): FoldResult {
        val safeLimit = limit.coerceAtLeast(0)
        val visible = total.coerceAtMost(safeLimit).coerceAtLeast(0)
        return FoldResult(visibleCount = visible, hiddenCount = (total - visible).coerceAtLeast(0))
    }

    /** 已完成待办不占位，也不计入「其余 N 项」。 */
    fun forOpenTodos(todos: List<TodoEntity>, limit: Int = LIMIT): FoldResult =
        of(todos.count { it.status == "OPEN" }, limit)

    /** 堆叠卡片：收起时只显示前 limit 张，展开时显示全部。 */
    fun visibleWhen(total: Int, expanded: Boolean, limit: Int = LIMIT): Int =
        if (expanded) total.coerceAtLeast(0) else of(total, limit).visibleCount
}
