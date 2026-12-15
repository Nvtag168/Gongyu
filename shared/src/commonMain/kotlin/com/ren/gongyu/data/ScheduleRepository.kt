package com.ren.gongyu.data

import com.ren.gongyu.data.db.ArenDatabase
import com.ren.gongyu.data.db.OneOffEntity
import com.ren.gongyu.data.db.PlanBlockEntity
import com.ren.gongyu.data.db.SemesterEntity
import com.ren.gongyu.data.db.writeTransaction
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.platform.randomId
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate

class ScheduleRepository(private val db: ArenDatabase) {

    val activeSemester: Flow<SemesterEntity?> = db.semesterDao().observeActive()

    fun observePlanBlocks(semesterId: String): Flow<List<PlanBlockEntity>> =
        db.planBlockDao().observeBySemester(semesterId)

    fun observeOneOffs(semesterId: String): Flow<List<OneOffEntity>> =
        db.oneOffDao().observeBySemester(semesterId)

    suspend fun createFirstSemester(
        name: String,
        startMonday: LocalDate,
        totalWeeks: Int
    ): SemesterEntity {
        val semester = SemesterEntity(
            id = randomId(),
            name = name.trim().ifBlank { "本学期" },
            startMonday = DateWeeks.isoDate(startMonday),
            totalWeeks = totalWeeks.coerceIn(1, 60),
            isActive = 1,
            createdAt = Clock.System.now().toEpochMilliseconds()
        )
        db.writeTransaction {
            db.semesterDao().clearActive()
            db.semesterDao().insert(semester)
        }
        return semester
    }

    suspend fun updateSemester(
        id: String,
        name: String,
        startMonday: LocalDate,
        totalWeeks: Int
    ) {
        val current = db.semesterDao().getById(id) ?: return
        db.semesterDao().update(
            current.copy(
                name = name.trim().ifBlank { "本学期" },
                startMonday = DateWeeks.isoDate(startMonday),
                totalWeeks = totalWeeks.coerceIn(1, 60)
            )
        )
    }

    suspend fun addPlanBlock(
        semesterId: String,
        title: String,
        weekday: Int,
        startMinute: Int,
        endMinute: Int,
        weekMask: Long,
        category: String?,
        note: String?
    ) {
        db.planBlockDao().insert(
            PlanBlockEntity(
                id = randomId(),
                semesterId = semesterId,
                title = title.trim(),
                weekday = weekday,
                startMinute = startMinute,
                endMinute = endMinute,
                weekMask = weekMask,
                category = category,
                note = note,
                createdAt = Clock.System.now().toEpochMilliseconds()
            )
        )
    }

    suspend fun deletePlanBlock(id: String) {
        db.planBlockDao().deleteById(id)
    }

    /** 编辑计划块：学期归属与创建时间保持不变，只改内容。 */
    suspend fun updatePlanBlock(
        id: String,
        title: String,
        weekday: Int,
        startMinute: Int,
        endMinute: Int,
        weekMask: Long,
        category: String?,
        note: String?
    ) {
        val current = db.planBlockDao().getById(id) ?: return
        db.planBlockDao().update(
            current.copy(
                title = title.trim(),
                weekday = weekday,
                startMinute = startMinute,
                endMinute = endMinute,
                weekMask = weekMask,
                category = category,
                note = note
            )
        )
    }
}
