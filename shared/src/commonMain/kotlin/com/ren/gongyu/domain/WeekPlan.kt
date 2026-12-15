package com.ren.gongyu.domain

import com.ren.gongyu.data.db.OneOffEntity
import com.ren.gongyu.data.db.PlanBlockEntity
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus

/** 周视图 / 今日页展示用的计划项。sourceId 指回 plan_blocks / one_offs 的主键，便于回写。 */
data class WeekPlanItem(
    val title: String,
    val weekday: Int,
    val date: LocalDate,
    val startMinute: Int,
    val endMinute: Int,
    val category: String?,
    val note: String?,
    val fromOneOff: Boolean,
    val sourceId: String = ""
)

object WeekPlan {

    /** 展开某周：重复计划块按 weekMask 过滤，单次日程按日期落周。 */
    fun expand(
        blocks: List<PlanBlockEntity>,
        oneOffs: List<OneOffEntity>,
        startMonday: LocalDate,
        week: Int
    ): List<WeekPlanItem> {
        if (week < 1) return emptyList()
        val monday = DateWeeks.mondayOfWeek(startMonday, week)
        val sunday = monday.plusDays(6)

        val fromBlocks = blocks.mapNotNull { block ->
            if (!WeekMask.contains(block.weekMask, week)) return@mapNotNull null
            WeekPlanItem(
                title = block.title,
                weekday = block.weekday,
                date = DateWeeks.dateOf(startMonday, week, block.weekday),
                startMinute = block.startMinute,
                endMinute = block.endMinute,
                category = block.category,
                note = block.note,
                fromOneOff = false,
                sourceId = block.id
            )
        }
        val fromOneOffs = oneOffs.mapNotNull { oneOff ->
            val date = try {
                LocalDate.parse(oneOff.date)
            } catch (_: Exception) {
                return@mapNotNull null
            }
            if (date < monday || date > sunday) return@mapNotNull null
            WeekPlanItem(
                title = oneOff.title,
                weekday = date.dayOfWeek.isoDayNumber,
                date = date,
                startMinute = oneOff.startMinute,
                endMinute = oneOff.endMinute,
                category = oneOff.category,
                note = oneOff.note,
                fromOneOff = true,
                sourceId = oneOff.id
            )
        }
        return (fromBlocks + fromOneOffs).sortedWith(
            compareBy({ it.weekday }, { it.startMinute }, { it.endMinute }, { it.title })
        )
    }

    private fun LocalDate.plusDays(days: Int): LocalDate =
        plus(days, DateTimeUnit.DAY)
}
