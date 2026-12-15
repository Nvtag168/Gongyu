package com.ren.gongyu.data

import com.ren.gongyu.backup.BackupRepository
import com.ren.gongyu.backup.BackupService
import com.ren.gongyu.data.db.ArenDatabase
import com.ren.gongyu.import.TodoImportService

/** 手动依赖注入容器（开发指令 2.2：不引 DI 框架）。 */
class AppContainer(
    val database: ArenDatabase,
    val settingsRepository: SettingsRepository
) {
    val scheduleRepository = ScheduleRepository(database)
    val todoRepository = TodoRepository(database)
    val sampleDataService = SampleDataService(database)
    val todoImportService = TodoImportService(database)
    val plannedTimeBackfillService = PlannedTimeBackfillService(database)
    val backupService = BackupService(BackupRepository(database), settingsRepository)
}
