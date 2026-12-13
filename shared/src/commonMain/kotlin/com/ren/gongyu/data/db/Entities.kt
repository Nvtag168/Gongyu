package com.ren.gongyu.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 主键统一 UUID；日期 ISO 字符串；时刻用当日分钟数；时间戳 epoch millis。
 * 计划块 / 单次日程 / 待办 / XP 流水 / 学期。
 */

@Entity(tableName = "semesters")
data class SemesterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val startMonday: String,
    val totalWeeks: Int,
    val isActive: Int,
    val createdAt: Long
)

/** 周计划块：真实起止时间 + 重复周次。 */
@Entity(
    tableName = "plan_blocks",
    foreignKeys = [
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["semesterId"])]
)
data class PlanBlockEntity(
    @PrimaryKey val id: String,
    val semesterId: String,
    val title: String,
    val weekday: Int,
    val startMinute: Int,
    val endMinute: Int,
    /** 位图：bit0 = 第 1 周；存储不按 totalWeeks 截断。 */
    val weekMask: Long,
    /** 学习 / 家教 / 占用 / 休息 / 其他；可空。 */
    val category: String?,
    val note: String?,
    val createdAt: Long
)

/** 单次日程：具体日期的一次安排。 */
@Entity(
    tableName = "one_offs",
    foreignKeys = [
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semesterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["semesterId"])]
)
data class OneOffEntity(
    @PrimaryKey val id: String,
    val semesterId: String,
    val title: String,
    val date: String,
    val startMinute: Int,
    val endMinute: Int,
    val category: String?,
    val note: String?,
    val createdAt: Long
)

@Entity(
    tableName = "todos",
    indices = [
        Index(value = ["status"]),
        Index(value = ["dueDate"])
    ]
)
data class TodoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val note: String?,
    val dueDate: String?,
    val dueMinute: Int?,
    /** 计划时段，自当日 00:00 起的分钟；可空。 */
    val plannedStartMinute: Int?,
    val plannedEndMinute: Int?,
    val priority: Int,
    val estimatedMinutes: Int,
    val status: String,
    /** 0/1，终身只结算一次的标记。 */
    val xpAwarded: Int,
    val completedAt: Long?,
    val createdAt: Long
)

@Entity(
    tableName = "xp_logs",
    indices = [Index(value = ["todoId"]), Index(value = ["createdAt"])]
)
data class XpLogEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val delta: Int,
    val reason: String,
    val todoId: String?,
    val totalAfter: Int
)
