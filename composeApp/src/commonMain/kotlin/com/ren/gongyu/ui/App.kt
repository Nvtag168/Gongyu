package com.ren.gongyu.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.data.PlannedTimeBackfillRunner
import com.ren.gongyu.data.SettingsData
import com.ren.gongyu.ui.screens.ImportScreen
import com.ren.gongyu.ui.screens.MeScreen
import com.ren.gongyu.ui.screens.OnboardingScreen
import com.ren.gongyu.ui.screens.ReadingScreen
import com.ren.gongyu.ui.screens.RestoreScreen
import com.ren.gongyu.ui.screens.SettingsScreen
import com.ren.gongyu.ui.screens.TodoScreen
import com.ren.gongyu.ui.screens.WeekScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

private enum class MainTab(val label: String) {
    Week("周视图"),
    Todo("待办"),
    Reading("读书"),
    Me("我的")
}

private sealed interface Route {
    data object Main : Route
    data class Settings(val focusChangelog: Boolean) : Route
    data object Import : Route
    data object Restore : Route
}

@Composable
fun ArenApp(container: AppContainer) {
    ArenTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val settings by container.settingsRepository.settings.collectAsState(initial = SettingsData())
            var route by remember { mutableStateOf<Route>(Route.Main) }
            var tab by remember { mutableStateOf(MainTab.Week) }
            val scope = rememberCoroutineScope()

            // 微信读书状态提到 App 层，读书页与我的页共用。
            val today = rememberToday()
            var readingState by remember {
                mutableStateOf<ReadingState>(
                    if (WeReadGateway.getKey().isBlank()) ReadingState.NoKey else ReadingState.Loading
                )
            }
            fun refreshReading() {
                if (WeReadGateway.getKey().isBlank()) {
                    readingState = ReadingState.NoKey
                    return
                }
                readingState = ReadingState.Loading
                scope.launch {
                    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
                    readingState = try {
                        ReadingState.Ready(WeReadGateway.fetch(today))
                    } catch (e: Exception) {
                        ReadingState.Failed(e.message ?: "网络不通，检查网和 Key")
                    }
                }
            }
            // 完成引导或跨过午夜都重新拉一次，保证读书数据跟当天走。
            LaunchedEffect(settings.onboardingCompleted, today) {
                if (settings.onboardingCompleted) refreshReading()
            }
            // 设置里可选「每次打开读书页都刷新」；默认关，保持只在启动/跨天拉取。
            LaunchedEffect(tab, settings.readRefreshOnOpen) {
                if (tab == MainTab.Reading && settings.readRefreshOnOpen) refreshReading()
            }

            // 旧数据的一次性计划时段回填：放到后台协程，不阻塞首屏。
            LaunchedEffect(Unit) {
                if (!container.settingsRepository.get().onboardingCompleted) return@LaunchedEffect
                withContext(Dispatchers.Default) {
                    runCatching {
                        PlannedTimeBackfillRunner(
                            service = container.plannedTimeBackfillService,
                            isDone = { container.settingsRepository.get().plannedTimeBackfillDone },
                            markDone = {
                                container.settingsRepository.update {
                                    it.copy(plannedTimeBackfillDone = true)
                                }
                            }
                        ).runIfNeeded()
                    }
                }
            }

            if (!settings.onboardingCompleted) {
                Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
                    OnboardingScreen(
                        container = container,
                        onFinished = { route = Route.Main },
                        onImport = { route = Route.Import }
                    )
                }
                return@Surface
            }

            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(
                            WindowInsets.systemBars.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                            )
                        )
                ) {
                    when (val current = route) {
                        Route.Main -> {
                            // 切页动画：99% → 100% 轻微放大，无淡入。
                            val scale = remember(tab) { Animatable(0.99f) }
                            LaunchedEffect(tab) {
                                scale.snapTo(0.99f)
                                scale.animateTo(1f, tween(180))
                            }
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = scale.value
                                        scaleY = scale.value
                                    }
                            ) {
                                when (tab) {
                                    MainTab.Week -> WeekScreen(
                                        container = container,
                                        onOpenTodo = { tab = MainTab.Todo }
                                    )
                                    MainTab.Todo -> TodoScreen(container = container)
                                    MainTab.Reading -> ReadingScreen(
                                        container = container,
                                        state = readingState,
                                        onRefresh = { refreshReading() },
                                        onOpenSettings = { route = Route.Settings(false) }
                                    )
                                    MainTab.Me -> MeScreen(
                                        container = container,
                                        readingState = readingState,
                                        onOpenSettings = { focus ->
                                            route = Route.Settings(focus)
                                        }
                                    )
                                }
                            }
                        }

                        is Route.Settings -> SettingsScreen(
                            container = container,
                            focusChangelog = current.focusChangelog,
                            onBack = { route = Route.Main },
                            onOpenImport = { route = Route.Import },
                            onOpenRestore = { route = Route.Restore },
                            onReadingKeyChanged = { refreshReading() }
                        )

                        Route.Import -> ImportScreen(
                            container = container,
                            onBack = { route = Route.Main },
                            onDone = { route = Route.Main }
                        )

                        Route.Restore -> RestoreScreen(
                            container = container,
                            onBack = { route = Route.Main },
                            onDone = { route = Route.Main }
                        )
                    }
                }
                if (route == Route.Main) {
                    CapsuleNav(
                        selected = tab,
                        onSelect = { tab = it },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
            PlatformBackHandler(enabled = route != Route.Main) { route = Route.Main }
        }
    }
}

/** 底部导航：白底悬浮胶囊，选中蓝底白字。 */
@Composable
private fun CapsuleNav(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            .widthIn(max = 330.dp)
            .fillMaxWidth()
            .height(58.dp)
            .shadow(
                elevation = ArenTokens.NavShadowElevation,
                shape = RoundedCornerShape(50),
                ambientColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.NavShadowAlpha),
                spotColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.NavShadowAlpha)
            )
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.96f))
            .padding(6.dp)
    ) {
        Row(Modifier.fillMaxSize()) {
            MainTab.entries.forEach { item ->
                val isSelected = item == selected
                Box(
                    Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) ArenTokens.Accent else Color.Transparent)
                        .clickable { onSelect(item) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        item.label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
