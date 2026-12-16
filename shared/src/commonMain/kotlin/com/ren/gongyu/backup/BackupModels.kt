package com.ren.gongyu.backup

import com.ren.gongyu.data.SettingsData
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * 备份格式版本。
 * 0 = v2.2 之前的导出（只有学期名 / 待办基础字段，没有 id、计划时段、经验标记）；
 * 1 = 本轮补全后的格式（带 id、xpAwarded、completedAt、计划时段、单次日程、设置项）。
 * 以后加字段就 +1，并在 [BackupCodec] 里按版本补默认值。
 */
const val BACKUP_SCHEMA_VERSION = 1

/** 导出 / 恢复的整份数据。字段全部有默认值，旧版导出也能读进来。 */
@Serializable
data class BackupFile(
    val schemaVersion: Int = 0,
    val appVersion: String = "",
    val exportedAt: Long = 0L,
    val semester: SemesterBackup? = null,
    val todos: List<TodoBackup> = emptyList(),
    val planBlocks: List<PlanBlockBackup> = emptyList(),
    val oneOffs: List<OneOffBackup> = emptyList(),
    val xpLogs: List<XpLogBackup> = emptyList(),
    val settings: SettingsData? = null
)

@Serializable
data class SemesterBackup(
    val id: String = "",
    val name: String = "",
    val startMonday: String = "",
    val totalWeeks: Int = 20,
    val isActive: Int = 1,
    val createdAt: Long = 0L
)

@Serializable
data class TodoBackup(
    val id: String = "",
    val title: String = "",
    val note: String? = null,
    val dueDate: String? = null,
    val dueMinute: Int? = null,
    val plannedStartMinute: Int? = null,
    val plannedEndMinute: Int? = null,
    val priority: Int = 1,
    val estimatedMinutes: Int = 30,
    val status: String = "OPEN",
    val xpAwarded: Int = 0,
    val completedAt: Long? = null,
    val createdAt: Long = 0L
)

@Serializable
data class PlanBlockBackup(
    val id: String = "",
    val semesterId: String = "",
    val title: String = "",
    val weekday: Int = 1,
    val startMinute: Int = 0,
    val endMinute: Int = 0,
    val weekMask: Long = 0L,
    val category: String? = null,
    val note: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class OneOffBackup(
    val id: String = "",
    val semesterId: String = "",
    val title: String = "",
    val date: String = "",
    val startMinute: Int = 0,
    val endMinute: Int = 0,
    val category: String? = null,
    val note: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class XpLogBackup(
    val id: String = "",
    val createdAt: Long = 0L,
    val delta: Int = 0,
    val reason: String = "",
    val todoId: String? = null,
    val totalAfter: Int = 0
)

/** 恢复前给用户看的数量预览。 */
data class BackupPreview(
    val schemaVersion: Int,
    val appVersion: String,
    val exportedAt: Long,
    val semesterName: String?,
    val semesterWeeks: Int?,
    val todoCount: Int,
    val doneTodoCount: Int,
    val planBlockCount: Int,
    val oneOffCount: Int,
    val xpLogCount: Int,
    val xpTotal: Int,
    val settingsIncluded: Boolean,
    val warnings: List<String>
)

sealed interface BackupParseResult {
    data class Success(val file: BackupFile, val preview: BackupPreview) : BackupParseResult
    data class Failure(val message: String) : BackupParseResult
}

/** 单类数据的新增 / 覆盖条数。 */
data class BackupApplyCount(val inserted: Int = 0, val overwritten: Int = 0) {
    val total: Int get() = inserted + overwritten
}

data class BackupRestoreResult(
    val semester: BackupApplyCount = BackupApplyCount(),
    val todos: BackupApplyCount = BackupApplyCount(),
    val planBlocks: BackupApplyCount = BackupApplyCount(),
    val oneOffs: BackupApplyCount = BackupApplyCount(),
    val xpLogs: BackupApplyCount = BackupApplyCount(),
    val settingsApplied: Boolean = false,
    val settingsFailed: Boolean = false,
    /** 因为缺少学期归属 / 标题为空而没写进去的条数。 */
    val skipped: Int = 0
)

/** JSON 编解码与预览，纯逻辑，不碰数据库。 */
object BackupCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
        explicitNulls = false
    }

    fun encode(file: BackupFile): String = json.encodeToString(BackupFile.serializer(), file)

    fun decode(text: String): BackupParseResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return BackupParseResult.Failure("内容为空：先选一份导出的 JSON 文件，或把文本粘进来。")
        }
        val file = try {
            json.decodeFromString(BackupFile.serializer(), trimmed)
        } catch (e: Exception) {
            return BackupParseResult.Failure("不是攻玉的导出 JSON：${e.message ?: "格式不对"}")
        }
        if (file.semester == null && file.todos.isEmpty() &&
            file.planBlocks.isEmpty() && file.oneOffs.isEmpty()
        ) {
            return BackupParseResult.Failure("JSON 能读懂，但里面没有学期、待办或计划块。")
        }
        return BackupParseResult.Success(file, preview(file))
    }

    fun preview(file: BackupFile): BackupPreview {
        val warnings = buildList {
            if (file.schemaVersion > BACKUP_SCHEMA_VERSION) {
                add("这份备份来自更新版本（格式 ${file.schemaVersion}），新字段会被忽略。")
            }
            if (file.schemaVersion < BACKUP_SCHEMA_VERSION) {
                add("旧版导出（没有格式版本号）：缺的字段按默认值补齐，id 会重新生成。")
            }
            if (file.semester == null) {
                add("备份里没有学期：计划块和单次日程会挂到当前学期；当前没有学期就跳过。")
            }
            if (file.xpLogs.isEmpty() && file.todos.any { it.xpAwarded != 0 }) {
                add("备份没有经验流水：恢复后总经验为 0，已完成待办也不会再补发经验。")
            }
        }
        return BackupPreview(
            schemaVersion = file.schemaVersion,
            appVersion = file.appVersion,
            exportedAt = file.exportedAt,
            semesterName = file.semester?.name?.takeIf { it.isNotBlank() },
            semesterWeeks = file.semester?.totalWeeks,
            todoCount = file.todos.size,
            doneTodoCount = file.todos.count { it.status == "DONE" },
            planBlockCount = file.planBlocks.size,
            oneOffCount = file.oneOffs.size,
            xpLogCount = file.xpLogs.size,
            xpTotal = file.xpLogs.sumOf { it.delta },
            settingsIncluded = file.settings != null,
            warnings = warnings
        )
    }
}
