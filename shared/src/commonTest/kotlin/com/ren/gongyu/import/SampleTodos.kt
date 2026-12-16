package com.ren.gongyu.import

// 没有私人 CSV 时使用合成数据，覆盖 63 条带时段和 54 条不带时段的记录。
fun sampleTodos(): String = buildString {
    appendLine("标题,截止日期,预计分钟,优先级,备注")
    for (i in 1..117) {
        val priority = if (i % 2 == 0) "高" else "低"
        val note = if (i <= 63) "16:00-17:00" else "无时段"
        appendLine("测试任务$i,2026-12-07,60,$priority,$note")
    }
}
