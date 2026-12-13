package com.ren.gongyu.data.db

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection

/**
 * 驱动无关的写事务。
 *
 * 不能用 Android 专属的 `androidx.room.withTransaction`：它走 SupportSQLiteOpenHelper
 * 旧路径，与 BundledSQLiteDriver 同时使用会在运行时报
 * “Cannot return a SupportSQLiteOpenHelper...”。这里统一走 Room KMP 的连接事务。
 */
suspend fun <R> ArenDatabase.writeTransaction(block: suspend () -> R): R =
    useWriterConnection { transactor ->
        transactor.immediateTransaction { block() }
    }
