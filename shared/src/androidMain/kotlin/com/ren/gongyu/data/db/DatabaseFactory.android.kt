package com.ren.gongyu.data.db

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers

/** Android 数据库入口；库文件由 Room 解析到 context.getDatabasePath("aren.db")。 */
fun createArenDatabase(context: Context): ArenDatabase =
    Room.databaseBuilder<ArenDatabase>(context, name = "aren.db")
        .setDriver(BundledSQLiteDriver())
        .addMigrations(MIGRATION_1_2)
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
