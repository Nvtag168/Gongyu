package com.ren.gongyu.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.data.PlannedTimeBackfillRunner
import com.ren.gongyu.data.SettingsData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ren.gongyu.ui.screens.ImportScreen
import com.ren.gongyu.ui.screens.OnboardingScreen
import com.ren.gongyu.ui.screens.SettingsScreen
import com.ren.gongyu.ui.screens.TodayScreen
import com.ren.gongyu.ui.screens.WeekScreen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private enum class MainTab { Week, Today }

private sealed interface Route {
    data object Main : Route
    data object Settings : Route
    data object Import : Route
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
            var focusTodoId by remember { mutableStateOf<String?>(null) }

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

            // targetSdk 36 强制 edge-to-edge：内容区吃进状态栏与左右安全区；
            // 底部导航背景单独铺到屏幕最下沿，内容用 navigationBarsPadding 上移。
            Column(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .weight(1f)
                        .windowInsetsPadding(
                            WindowInsets.systemBars.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                            )
                        )
                ) {
                    when (route) {
                        Route.Main -> {
                            when (tab) {
                                MainTab.Week -> WeekScreen(
                                    container = container,
                                    onOpenSettings = { route = Route.Settings },
                                    onOpenToday = { todoId ->
                                        focusTodoId = todoId
                                        tab = MainTab.Today
                                    }
                                )

                                MainTab.Today -> TodayScreen(
                                    container = container,
                                    onOpenSettings = { route = Route.Settings },
                                    focusTodoId = focusTodoId,
                                    onFocusHandled = { focusTodoId = null }
                                )
                            }
                        }

                        Route.Settings -> SettingsScreen(
                            container = container,
                            onBack = { route = Route.Main },
                            onOpenImport = { route = Route.Import }
                        )

                        Route.Import -> ImportScreen(
                            container = container,
                            onBack = { route = Route.Main },
                            onDone = { route = Route.Main }
                        )
                    }
                }
                if (route == Route.Main) {
                    BottomBar(
                        selected = tab,
                        onSelect = {
                            focusTodoId = null
                            tab = it
                        }
                    )
                }
            }
            PlatformBackHandler(enabled = route != Route.Main) { route = Route.Main }
        }
    }
}

@Composable
private fun BottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            // 2.0.1：底栏上加一层极淡投影，与内容区分。
            .shadow(
                elevation = ArenTokens.NavShadowElevation,
                shape = RectangleShape,
                ambientColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.NavShadowAlpha),
                spotColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.NavShadowAlpha)
            )
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(58.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomItem("周视图", selected == MainTab.Week, Modifier.weight(1f)) { onSelect(MainTab.Week) }
            BottomItem("今日", selected == MainTab.Today, Modifier.weight(1f)) { onSelect(MainTab.Today) }
        }
    }
}

@Composable
private fun BottomItem(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(58.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
