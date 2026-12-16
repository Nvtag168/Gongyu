package com.ren.gongyu.backup

import com.ren.gongyu.data.SettingsRepository

/**
 * 导出 / 恢复入口。库内数据走 [BackupRepository]（单事务），设置项单独写回 DataStore：
 * DataStore 不在 Room 事务里，所以顺序是「先写库（失败整批回滚）→ 再写设置」。
 */
class BackupService(
    private val repository: BackupRepository,
    private val settingsRepository: SettingsRepository
) {
    suspend fun export(appVersion: String): String {
        val snapshot = repository.snapshot().copy(
            appVersion = appVersion,
            settings = settingsRepository.get()
        )
        return BackupCodec.encode(snapshot)
    }

    fun parse(text: String): BackupParseResult = BackupCodec.decode(text)

    suspend fun restore(backup: BackupFile): BackupRestoreResult {
        val result = repository.restore(backup)
        return restoreSettings(backup, result)
    }

    suspend fun restoreSettings(backup: BackupFile, result: BackupRestoreResult): BackupRestoreResult {
        val incoming = backup.settings ?: return result
        return try {
            settingsRepository.update { incoming }
            result.copy(settingsApplied = true, settingsFailed = false)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            result.copy(settingsFailed = true)
        }
    }
}
