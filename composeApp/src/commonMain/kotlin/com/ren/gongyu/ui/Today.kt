package com.ren.gongyu.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/**
 * 当天日期，跨过午夜会自动更新。
 *
 * 屏幕里不要再用 `remember { Clock.System.todayIn(...) }`：没有 key 的 remember
 * 在进程存活期间会一直返回首次组合那天的日期。这里每 60 秒对一次系统日期，
 * 日期变了就写回 state 触发重组；App 在后台被冻结时，恢复前台后挂起的协程会
 * 立即继续，因此回到前台同样能换到当天。
 */
@Composable
fun rememberToday(): LocalDate {
    var today by remember {
        mutableStateOf(Clock.System.todayIn(TimeZone.currentSystemDefault()))
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            val current = Clock.System.todayIn(TimeZone.currentSystemDefault())
            if (current != today) today = current
        }
    }
    return today
}
