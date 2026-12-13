package com.ren.gongyu.domain

import com.ren.gongyu.data.db.TodoEntity
import kotlinx.datetime.LocalDate

enum class WeekBlockKind { PLAN, TODO }

/** 周视图时间轴上的一个块：计划块或带计划时段的待办。 */
data class WeekTimedBlock(
    val key: String,
    val title: String,
    val startMinute: Int,
    val endMinute: Int,
    val kind: WeekBlockKind,
    val done: Boolean = false,
    val category: String? = null,
    val note: String? = null,
    val plan: WeekPlanItem? = null,
    val todoId: String? = null
)

data class WeekBlockPlacement(val block: WeekTimedBlock, val slot: Int)

data class WeekBlockGroup(val placements: List<WeekBlockPlacement>, val hiddenCount: Int)

/**
 * 周视图时间定位与重叠并排：
 * 计划块与「有 plannedStart/End」的待办共用同一套坐标，重叠时左右各占一列、中间 2dp。
 */
object WeekTimeline {
    const val START_HOUR = 6
    const val HOUR_HEIGHT_DP = 56f
    const val MIN_BLOCK_HEIGHT_DP = 28f
    const val OVERLAP_GAP_DP = 2f

    /** 1.7.0 块立体感：12dp 圆角 + 顶部白色 40% 内高光 + 2dp/6% 投影。 */
    const val BLOCK_RADIUS_DP = 12f
    const val BLOCK_HIGHLIGHT_ALPHA = 0.40f
    const val BLOCK_SHADOW_ALPHA = 0.06f

    /** 时间轴滚动内容底部留白，保证最后一块不被底部导航遮挡。 */
    const val TIMELINE_BOTTOM_PADDING_DP = 16f

    fun topDp(startMinute: Int, startHour: Int = START_HOUR): Float =
        HOUR_HEIGHT_DP * ((startMinute - startHour * 60).coerceAtLeast(0) / 60f)

    fun heightDp(startMinute: Int, endMinute: Int): Float =
        maxOf(
            HOUR_HEIGHT_DP * ((endMinute - startMinute).coerceAtLeast(0) / 60f),
            MIN_BLOCK_HEIGHT_DP
        )

    fun planBlock(item: WeekPlanItem): WeekTimedBlock = WeekTimedBlock(
        key = "plan:${item.weekday}:${item.startMinute}:${item.title}",
        title = item.title,
        startMinute = item.startMinute,
        endMinute = item.endMinute,
        kind = WeekBlockKind.PLAN,
        category = item.category,
        note = item.note,
        plan = item
    )

    fun todoBlock(todo: TodoEntity): WeekTimedBlock? {
        val start = todo.plannedStartMinute ?: return null
        val end = todo.plannedEndMinute ?: return null
        return WeekTimedBlock(
            key = "todo:${todo.id}",
            title = todo.title,
            startMinute = start,
            endMinute = end,
            kind = WeekBlockKind.TODO,
            done = todo.status == "DONE",
            todoId = todo.id
        )
    }

    fun todoBlocksForDate(todos: List<TodoEntity>, date: LocalDate): List<WeekTimedBlock> =
        todos.asSequence()
            .filter { it.dueDate == date.toString() }
            .mapNotNull { todoBlock(it) }
            .toList()

    /** 当天没有计划时段的待办数量（含已完成，与时间轴展示范围一致）。 */
    fun untimedTodoCountForDate(todos: List<TodoEntity>, date: LocalDate): Int =
        todos.count {
            it.dueDate == date.toString() &&
                (it.plannedStartMinute == null || it.plannedEndMinute == null)
        }

    /**
     * 重叠分组并排：每组最多画 2 块（slot 0/1），多出的块计入 hiddenCount。
     * 同一开始时间时计划块排在待办块前面。
     */
    fun arrange(blocks: List<WeekTimedBlock>): List<WeekBlockGroup> {        if (blocks.isEmpty()) return emptyList()
        val sorted = blocks.sortedWith(
            compareBy<WeekTimedBlock> { it.startMinute }
                .thenBy { if (it.kind == WeekBlockKind.PLAN) 0 else 1 }
                .thenBy { it.endMinute }
                .thenBy { it.title }
        )
        val groups = mutableListOf<MutableList<WeekTimedBlock>>()
        for (block in sorted) {
            val last = groups.lastOrNull()
            if (last != null && block.startMinute < last.maxOf { it.endMinute }) {
                last.add(block)
            } else {
                groups.add(mutableListOf(block))
            }
        }
        return groups.map { group ->
            WeekBlockGroup(
                placements = group.take(2).mapIndexed { slot, block ->
                    WeekBlockPlacement(block, slot)
                },
                hiddenCount = (group.size - 2).coerceAtLeast(0)
            )
        }
    }
}
