package com.ren.gongyu.data

import com.ren.gongyu.data.db.ArenDatabase
import com.ren.gongyu.data.db.writeTransaction
import com.ren.gongyu.import.PlannedTimeParser

/**
 * 一次性回填：升级到 1.1.x 后，旧待办的 planned 字段为 null，
 * 用与 CSV 相同的解析器从备注重新识别。
 */
class PlannedTimeBackfillService(private val db: ArenDatabase) {

    suspend fun run(): Int = db.writeTransaction {
        val todoDao = db.todoDao()
        var updated = 0
        todoDao.getAll().forEach { todo ->
            if (todo.plannedStartMinute == null && todo.plannedEndMinute == null && !todo.note.isNullOrBlank()) {
                val range = PlannedTimeParser.parse(todo.note)
                if (range != null) {
                    todoDao.update(
                        todo.copy(
                            plannedStartMinute = range.startMinute,
                            plannedEndMinute = range.endMinute
                        )
                    )
                    updated++
                }
            }
        }
        updated
    }
}

/** 用外部标记保证整个回填只执行一次。返回实际更新条数。 */
class PlannedTimeBackfillRunner(
    private val service: PlannedTimeBackfillService,
    private val isDone: suspend () -> Boolean,
    private val markDone: suspend () -> Unit
) {
    suspend fun runIfNeeded(): Int {
        if (isDone()) return 0
        val updated = service.run()
        markDone()
        return updated
    }
}
