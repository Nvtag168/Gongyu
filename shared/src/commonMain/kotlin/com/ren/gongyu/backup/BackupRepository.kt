package com.ren.gongyu.backup

import com.ren.gongyu.data.db.ArenDatabase
import com.ren.gongyu.data.db.OneOffEntity
import com.ren.gongyu.data.db.PlanBlockEntity
import com.ren.gongyu.data.db.SemesterEntity
import com.ren.gongyu.data.db.TodoEntity
import com.ren.gongyu.data.db.XpLogEntity
import com.ren.gongyu.data.db.writeTransaction
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.platform.randomId
import kotlinx.datetime.Clock

/**
 * 备份的库内读写。导出取「当前学期 + 它的计划块 / 单次日程 + 全部待办 + 经验流水」；
 * 恢复在一个事务里整体写入，任何一条失败整批回滚。
 *
 * 冲突规则只有一条：**按主键 id 覆盖**——同 id 的旧记录整条替换，没有 id 的直接新增，
 * 备份里没有的旧记录不删。
 */
class BackupRepository(private val db: ArenDatabase) {

    suspend fun snapshot(): BackupFile {
        val semester = db.semesterDao().getActive()
        val blocks = semester?.let { db.planBlockDao().getBySemester(it.id) } ?: emptyList()
        val oneOffs = semester?.let { db.oneOffDao().getBySemester(it.id) } ?: emptyList()
        return BackupFile(
            schemaVersion = BACKUP_SCHEMA_VERSION,
            exportedAt = Clock.System.now().toEpochMilliseconds(),
            semester = semester?.let {
                SemesterBackup(
                    id = it.id,
                    name = it.name,
                    startMonday = it.startMonday,
                    totalWeeks = it.totalWeeks,
                    isActive = it.isActive,
                    createdAt = it.createdAt
                )
            },
            todos = db.todoDao().getAll().map {
                TodoBackup(
                    id = it.id,
                    title = it.title,
                    note = it.note,
                    dueDate = it.dueDate,
                    dueMinute = it.dueMinute,
                    plannedStartMinute = it.plannedStartMinute,
                    plannedEndMinute = it.plannedEndMinute,
                    priority = it.priority,
                    estimatedMinutes = it.estimatedMinutes,
                    status = it.status,
                    xpAwarded = it.xpAwarded,
                    completedAt = it.completedAt,
                    createdAt = it.createdAt
                )
            },
            planBlocks = blocks.map {
                PlanBlockBackup(
                    id = it.id,
                    semesterId = it.semesterId,
                    title = it.title,
                    weekday = it.weekday,
                    startMinute = it.startMinute,
                    endMinute = it.endMinute,
                    weekMask = it.weekMask,
                    category = it.category,
                    note = it.note,
                    createdAt = it.createdAt
                )
            },
            oneOffs = oneOffs.map {
                OneOffBackup(
                    id = it.id,
                    semesterId = it.semesterId,
                    title = it.title,
                    date = it.date,
                    startMinute = it.startMinute,
                    endMinute = it.endMinute,
                    category = it.category,
                    note = it.note,
                    createdAt = it.createdAt
                )
            },
            xpLogs = db.xpLogDao().getAll().map {
                XpLogBackup(
                    id = it.id,
                    createdAt = it.createdAt,
                    delta = it.delta,
                    reason = it.reason,
                    todoId = it.todoId,
                    totalAfter = it.totalAfter
                )
            }
        )
    }

    suspend fun restore(backup: BackupFile): BackupRestoreResult = db.writeTransaction {
        val semesterDao = db.semesterDao()
        val todoDao = db.todoDao()
        val planBlockDao = db.planBlockDao()
        val oneOffDao = db.oneOffDao()
        val xpLogDao = db.xpLogDao()

        val now = Clock.System.now().toEpochMilliseconds()
        var skipped = 0

        val localTodos = todoDao.getAll()
        val localLogs = xpLogDao.getAll()
        val existingTodoIds = localTodos.map { it.id }.toSet()
        val existingXpIds = localLogs.map { it.id }.toSet()
        val awarded = localTodos.filter { it.xpAwarded != 0 }.map { it.id }.toMutableSet()
        val rewards = localLogs.filter { it.reason == "TODO_COMPLETE" }
            .associateBy({ it.todoId }, { it.id }).toMutableMap()
        awarded.addAll(rewards.keys.filterNotNull())
        val incomingLogs = backup.xpLogs.filter { log ->
            val todoId = log.todoId
            if (todoId.isNullOrBlank() || log.reason != "TODO_COMPLETE") return@filter true
            awarded.add(todoId)
            val previous = rewards[todoId]
            if (previous != null) return@filter previous == log.id && log.id.isNotBlank()
            rewards[todoId] = log.id
            true
        }
        val existingBlockIds = planBlockDao.getAll().map { it.id }.toSet()
        val existingOneOffIds = oneOffDao.getAll().map { it.id }.toSet()

        // 学期：备份里带学期就把它设为当前学期；不带就沿用库里现有的当前学期。
        var semesterCount = BackupApplyCount()
        val incomingSemester = backup.semester
        val semesterId: String?
        if (incomingSemester != null) {
            val start = DateWeeks.parseIsoDate(incomingSemester.startMonday)
                ?: throw IllegalArgumentException(
                    "备份里的学期开始日期无效：\"${incomingSemester.startMonday}\""
                )
            val id = incomingSemester.id.ifBlank { randomId() }
            val existed = semesterDao.getById(id) != null
            semesterDao.clearActive()
            val semester = SemesterEntity(
                id = id,
                name = incomingSemester.name.trim().ifBlank { "恢复的学期" },
                startMonday = DateWeeks.isoDate(DateWeeks.alignToMonday(start)),
                totalWeeks = incomingSemester.totalWeeks.coerceIn(1, 60),
                isActive = 1,
                createdAt = incomingSemester.createdAt.takeIf { it > 0 } ?: now
            )
            if (existed) semesterDao.update(semester) else semesterDao.insert(semester)
            semesterCount = if (existed) {
                BackupApplyCount(overwritten = 1)
            } else {
                BackupApplyCount(inserted = 1)
            }
            semesterId = id
        } else {
            semesterId = semesterDao.getActive()?.id
        }

        // 计划块 / 单次日程必须有学期归属（外键），没归属的只能跳过。
        val blockEntities = mutableListOf<PlanBlockEntity>()
        val oneOffEntities = mutableListOf<OneOffEntity>()
        if (semesterId == null) {
            skipped += backup.planBlocks.size + backup.oneOffs.size
        } else {
            backup.planBlocks.forEach { block ->
                blockEntities += PlanBlockEntity(
                    id = block.id.ifBlank { randomId() },
                    semesterId = semesterId,
                    title = block.title.trim().ifBlank { "未命名计划" },
                    weekday = block.weekday.coerceIn(1, 7),
                    startMinute = block.startMinute.coerceIn(0, 1439),
                    endMinute = block.endMinute.coerceIn(1, 1440),
                    weekMask = block.weekMask,
                    category = block.category,
                    note = block.note,
                    createdAt = block.createdAt.takeIf { it > 0 } ?: now
                )
            }
            backup.oneOffs.forEach { oneOff ->
                if (DateWeeks.parseIsoDate(oneOff.date) == null) {
                    skipped++
                    return@forEach
                }
                oneOffEntities += OneOffEntity(
                    id = oneOff.id.ifBlank { randomId() },
                    semesterId = semesterId,
                    title = oneOff.title.trim().ifBlank { "未命名日程" },
                    date = oneOff.date.trim(),
                    startMinute = oneOff.startMinute.coerceIn(0, 1439),
                    endMinute = oneOff.endMinute.coerceIn(1, 1440),
                    category = oneOff.category,
                    note = oneOff.note,
                    createdAt = oneOff.createdAt.takeIf { it > 0 } ?: now
                )
            }
        }

        val todoEntities = mutableListOf<TodoEntity>()
        backup.todos.forEach { todo ->
            if (todo.title.isBlank()) {
                skipped++
                return@forEach
            }
            val status = if (todo.status == "DONE") "DONE" else "OPEN"
            todoEntities += TodoEntity(
                id = todo.id.ifBlank { randomId() },
                title = todo.title.trim(),
                note = todo.note,
                dueDate = todo.dueDate,
                dueMinute = todo.dueMinute,
                plannedStartMinute = todo.plannedStartMinute,
                plannedEndMinute = todo.plannedEndMinute,
                priority = todo.priority.coerceIn(0, 2),
                estimatedMinutes = todo.estimatedMinutes.coerceAtLeast(1),
                status = status,
                xpAwarded = if (todo.xpAwarded != 0 || todo.id in awarded) 1 else 0,
                completedAt = todo.completedAt,
                createdAt = todo.createdAt.takeIf { it > 0 } ?: now
            )
        }

        val xpEntities = incomingLogs.map { log ->
            XpLogEntity(
                id = log.id.ifBlank { randomId() },
                createdAt = log.createdAt.takeIf { it > 0 } ?: now,
                delta = log.delta,
                reason = log.reason.ifBlank { "RESTORE" },
                todoId = log.todoId,
                totalAfter = log.totalAfter
            )
        }

        if (blockEntities.isNotEmpty()) planBlockDao.insertAll(blockEntities)
        if (oneOffEntities.isNotEmpty()) oneOffDao.insertAll(oneOffEntities)
        if (todoEntities.isNotEmpty()) todoDao.insertAll(todoEntities)
        if (xpEntities.isNotEmpty()) xpLogDao.insertAll(xpEntities)

        BackupRestoreResult(
            semester = semesterCount,
            todos = applyCount(todoEntities.map { it.id }, existingTodoIds),
            planBlocks = applyCount(blockEntities.map { it.id }, existingBlockIds),
            oneOffs = applyCount(oneOffEntities.map { it.id }, existingOneOffIds),
            xpLogs = applyCount(xpEntities.map { it.id }, existingXpIds),
            skipped = skipped + (backup.xpLogs.size - incomingLogs.size)
        )
    }

    /** 同 id 已存在算覆盖，其余算新增；同一份备份里重复出现的 id 只算一条。 */
    private fun applyCount(ids: List<String>, existing: Set<String>): BackupApplyCount {
        val distinct = ids.distinct()
        val overwritten = distinct.count { it in existing }
        return BackupApplyCount(inserted = distinct.size - overwritten, overwritten = overwritten)
    }
}
