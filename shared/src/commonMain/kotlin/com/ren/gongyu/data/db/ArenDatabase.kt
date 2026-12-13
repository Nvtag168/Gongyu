package com.ren.gongyu.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        SemesterEntity::class,
        PlanBlockEntity::class,
        OneOffEntity::class,
        TodoEntity::class,
        XpLogEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class ArenDatabase : RoomDatabase() {
    abstract fun semesterDao(): SemesterDao
    abstract fun planBlockDao(): PlanBlockDao
    abstract fun oneOffDao(): OneOffDao
    abstract fun todoDao(): TodoDao
    abstract fun xpLogDao(): XpLogDao
}
