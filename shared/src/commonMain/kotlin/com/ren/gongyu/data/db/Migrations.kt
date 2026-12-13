package com.ren.gongyu.data.db

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection

/** 1 → 2：待办增加可空计划时段，不触碰旧数据。 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSql("ALTER TABLE `todos` ADD COLUMN `plannedStartMinute` INTEGER")
        connection.execSql("ALTER TABLE `todos` ADD COLUMN `plannedEndMinute` INTEGER")
    }
}

private fun SQLiteConnection.execSql(sql: String) {
    prepare(sql).use { it.step() }
}
