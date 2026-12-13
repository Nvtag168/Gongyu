package com.ren.gongyu.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.data.SettingsData
import com.ren.gongyu.data.db.TodoEntity
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.domain.OverviewStats
import com.ren.gongyu.domain.PlanCategory
import com.ren.gongyu.domain.TodoPanelRules
import com.ren.gongyu.domain.TodoSorting
import com.ren.gongyu.domain.WeekPlan
import com.ren.gongyu.domain.WeekPlanItem
import androidx.compose.ui.graphics.graphicsLayer
import com.ren.gongyu.domain.XpRules
import com.ren.gongyu.domain.VisualSpec
import com.ren.gongyu.platform.isBlurEffectSupported
import com.ren.gongyu.ui.ArenTokens
import com.ren.gongyu.ui.components.EmptyHint
import com.ren.gongyu.ui.components.GearIconButton
import com.ren.gongyu.ui.components.Panel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import kotlinx.datetime.toLocalDateTime

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TodayScreen(
    container: AppContainer,
    onOpenSettings: () -> Unit,
    focusTodoId: String? = null,
    onFocusHandled: () -> Unit = {}
) {
    val semester by container.scheduleRepository.activeSemester.collectAsState(initial = null)
    val settings by container.settingsRepository.settings.collectAsState(initial = SettingsData())
    val todos by container.todoRepository.todos.collectAsState(initial = emptyList())
    val totalXp by container.todoRepository.totalXp.collectAsState(initial = 0)

    val sem = semester
    val blockFlow = remember(sem?.id) {
        sem?.let { container.scheduleRepository.observePlanBlocks(it.id) } ?: flowOf(emptyList())
    }
    val blocks by blockFlow.collectAsState(initial = emptyList())
    val oneOffFlow = remember(sem?.id) {
        sem?.let { container.scheduleRepository.observeOneOffs(it.id) } ?: flowOf(emptyList())
    }
    val oneOffs by oneOffFlow.collectAsState(initial = emptyList())

    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
    val startMonday = remember(sem?.startMonday) {
        sem?.startMonday?.let { DateWeeks.parseIsoDate(it) }
    }
    val currentWeek = remember(today, startMonday, sem?.totalWeeks) {
        if (startMonday == null || sem == null) null
        else DateWeeks.weekOf(today, startMonday, sem.totalWeeks)
    }

    val planItems: List<WeekPlanItem> = remember(blocks, oneOffs, startMonday, currentWeek, today) {
        if (startMonday != null && currentWeek != null) {
            WeekPlan.expand(blocks, oneOffs, startMonday, currentWeek).filter { it.date == today }
        } else {
            oneOffs.filter { it.date == today.toString() }.map { one ->
                WeekPlanItem(
                    title = one.title,
                    weekday = today.dayOfWeek.isoDayNumber,
                    date = today,
                    startMinute = one.startMinute,
                    endMinute = one.endMinute,
                    category = one.category,
                    note = one.note,
                    fromOneOff = true
                )
            }
        }
    }

    val todayTodos = remember(todos, today) {
        todos.filter { todo ->
            val due = todo.dueDate?.let { DateWeeks.parseIsoDate(it) }
            when {
                due == null -> false
                due == today -> true
                due < today && todo.status == "OPEN" -> true
                else -> false
            }
        }.sortedWith(TodoSorting.dailyComparator())
    }
    val sortedPlans = remember(planItems) {
        planItems.sortedWith(compareBy({ it.startMinute }, { it.endMinute }))
    }
    val openTodos = remember(todayTodos) { todayTodos.filter { it.status == "OPEN" } }
    val doneTodos = remember(todayTodos) { todayTodos.filter { it.status == "DONE" } }

    var completedExpanded by remember { mutableStateOf(false) }
    var highlightTodoId by remember { mutableStateOf<String?>(null) }
    var xpToast by remember { mutableStateOf<Int?>(null) }
    val scrollState = rememberScrollState()
    val todaySection = remember { BringIntoViewRequester() }

    LaunchedEffect(xpToast) {
        if (xpToast != null) {
            delay(1200)
            xpToast = null
        }
    }

    LaunchedEffect(focusTodoId) {
        val id = focusTodoId ?: return@LaunchedEffect
        when {
            openTodos.any { it.id == id } -> {
                highlightTodoId = id
                delay(80)
                todaySection.bringIntoView()
                delay(1200)
                highlightTodoId = null
            }

            doneTodos.any { it.id == id } -> {
                completedExpanded = true
                delay(80)
                todaySection.bringIntoView()
            }
        }
        onFocusHandled()
    }

    Column(Modifier.fillMaxSize().verticalScroll(scrollState)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${today.monthNumber} 月 ${today.dayOfMonth} 日",
                    style = MaterialTheme.typography.headlineMedium
                )
                val weekText = if (currentWeek != null) "第 $currentWeek 周 · " else ""
                Text(
                    "$weekText${DateWeeks.weekdayNames[today.dayOfWeek.isoDayNumber - 1]}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GearIconButton(onClick = onOpenSettings)
        }

        if (sem == null) {
            EmptyHint("还没有学期，请重新完成引导")
            return@Column
        }
        if (currentWeek == null) {
            Text(
                if (today < (startMonday ?: today)) "学期尚未开始" else "学期已结束",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        val level = XpRules.level(totalXp)
        val levelStart = XpRules.levelStart(level)
        val nextAt = XpRules.nextLevelAt(level)
        val progress = if (nextAt > levelStart) {
            ((totalXp - levelStart).toFloat() / (nextAt - levelStart)).coerceIn(0f, 1f)
        } else 0f
        val todayDone = OverviewStats.completedToday(todos, today)
        val todayTotal = OverviewStats.totalToday(todos, today)
        val streak = OverviewStats.streakDays(todos, today)
        val monday = remember(today) {
            today.minus(today.dayOfWeek.isoDayNumber - 1, DateTimeUnit.DAY)
        }
        val weekCounts = OverviewStats.weekCounts(todos, monday)

        Spacer(Modifier.height(4.dp))
        Panel(
            title = "概览",
            modifier = Modifier.padding(horizontal = 16.dp),
            shadowElevation = ArenTokens.OverviewShadowElevation
        ) {
            OverviewContent(
                done = todayDone,
                total = todayTotal,
                streak = streak,
                level = level,
                totalXp = totalXp,
                nextAt = nextAt,
                progress = progress,
                weekCounts = weekCounts,
                todayIndex = today.dayOfWeek.isoDayNumber - 1
            )
        }

        Spacer(Modifier.height(ArenTokens.PanelGap))
        Panel(
            title = "今日计划",
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            if (sortedPlans.isEmpty()) {
                Text(
                    "今天没有安排",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column {
                    sortedPlans.forEachIndexed { index, item ->
                        PlanRow(item)
                        if (index != sortedPlans.lastIndex) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(ArenTokens.DividerLight)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(ArenTokens.PanelGap))
        // 1.8.0：待办不再放进白色面板，直接浮在画布上，卡片与背景才有明度差。
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .bringIntoViewRequester(todaySection),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "今日待办",
                fontSize = ArenTokens.FontSection,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            Text(
                "共 ${todayTodos.size} 项",
                fontSize = ArenTokens.FontSection,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        if (todayTodos.isEmpty()) {
            Box(Modifier.padding(horizontal = 20.dp)) { TodoEmpty() }
        } else {
            Column(Modifier.padding(horizontal = 16.dp)) {
                // 2.0.0 浅露边堆叠：首张完整可读，后面每层仅露 8dp 空白边缘，不遮文字。
                val stackTodos = openTodos.take(ArenTokens.TodoStackMaxVisible)
                val stackTop = ArenTokens.TodoStackPeek * (stackTodos.size - 1).coerceAtLeast(0).toFloat()
                Column(Modifier.padding(top = stackTop)) {
                    Box(Modifier.fillMaxWidth()) {
                        // 逆序绘制：深层先画、首张最后画，首张文字永远在最上层。
                        stackTodos.indices.reversed().forEach { index ->
                            val todo = stackTodos[index]
                            TodoStackCard(
                                todo = todo,
                                today = today,
                                depth = index,
                                highlighted = todo.id == highlightTodoId,
                                restDays = settings.restDays.toSet(),
                                restDayBonus = settings.restDayXpBonus,
                                modifier = Modifier
                                    .offset(
                                        x = VisualSpec.stackXOffsetDp(index).dp,
                                        y = (-VisualSpec.stackOffsetDp(index, stackTodos.size)).dp
                                    )
                                    .zIndex(VisualSpec.zIndexFor(index, stackTodos.size)),
                                onCompleted = { xp -> xpToast = xp },
                                onComplete = {
                                    container.todoRepository.toggleDone(
                                        todoId = todo.id,
                                        restDays = settings.restDays.toSet(),
                                        restDayBonus = settings.restDayXpBonus
                                    )
                                }
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = xpToast != null, enter = fadeIn(tween(150)), exit = fadeOut(tween(200))) {
                    Text(
                        "已 +${xpToast ?: 0} 经验",
                        fontSize = ArenTokens.FontAux,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            if (doneTodos.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Column(Modifier.padding(horizontal = 16.dp)) {
                    FoldToggle(
                        label = if (completedExpanded) "收起已完成" else "已完成 ${doneTodos.size}",
                        expanded = completedExpanded,
                        onClick = { completedExpanded = !completedExpanded }
                    )
                    AnimatedVisibility(
                        visible = completedExpanded,
                        enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                        exit = fadeOut(tween(200)) + shrinkVertically(tween(200))
                    ) {
                        Column(
                            Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(ArenTokens.TodoCardGap)
                        ) {
                            doneTodos.forEach { todo ->
                                    TodoStackCard(
                                        todo = todo,
                                        today = today,
                                        depth = 0,
                                        highlighted = false,
                                    restDays = settings.restDays.toSet(),
                                    restDayBonus = settings.restDayXpBonus,
                                    onCompleted = { },
                                    onComplete = {
                                        container.todoRepository.toggleDone(
                                            todoId = todo.id,
                                            restDays = settings.restDays.toSet(),
                                            restDayBonus = settings.restDayXpBonus
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun OverviewContent(
    done: Int,
    total: Int,
    streak: Int,
    level: Int,
    totalXp: Int,
    nextAt: Int,
    progress: Float,
    weekCounts: List<Int>,
    todayIndex: Int
) {
    Row(verticalAlignment = Alignment.Bottom) {
        StatBlock("今日完成", "$done / $total")
        Spacer(Modifier.width(24.dp))
        StatBlock("连续", "$streak 天")
        Spacer(Modifier.weight(1f))
        WeekBars(weekCounts, todayIndex)
    }
    Spacer(Modifier.height(14.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Lv.$level",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.weight(1f))
        Text(
            "经验 $totalXp / $nextAt",
            fontSize = ArenTokens.FontAux,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Spacer(Modifier.height(8.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress)
                .height(5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(ArenTokens.GradientStart, ArenTokens.GradientEnd)
                    ),
                    RoundedCornerShape(3.dp)
                )
        )
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Column {
        Text(label, fontSize = ArenTokens.FontAux, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            fontSize = ArenTokens.FontPageTitle,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum")
        )
    }
}

/** 本周 7 天迷你完成柱状图：无坐标轴，仅柱与今天高亮。 */
@Composable
private fun WeekBars(counts: List<Int>, todayIndex: Int) {
    val max = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        counts.forEachIndexed { index, count ->
            val barHeight = if (count == 0) 4.dp else (8f + 28f * count / max).dp
            Box(
                Modifier.width(7.dp).height(36.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    Modifier
                        .width(7.dp)
                        .height(barHeight)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (index == todayIndex) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun TodoEmpty() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        Canvas(Modifier.size(26.dp)) {
            val stroke = 1.dp.toPx()
            drawCircle(color.copy(alpha = 0.55f), radius = size.minDimension / 2 - stroke / 2, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            drawLine(
                color = color.copy(alpha = 0.55f),
                start = androidx.compose.ui.geometry.Offset(size.width * 0.3f, size.height * 0.52f),
                end = androidx.compose.ui.geometry.Offset(size.width * 0.45f, size.height * 0.66f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
            drawLine(
                color = color.copy(alpha = 0.55f),
                start = androidx.compose.ui.geometry.Offset(size.width * 0.45f, size.height * 0.66f),
                end = androidx.compose.ui.geometry.Offset(size.width * 0.72f, size.height * 0.36f),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            "今天没有待办",
            fontSize = ArenTokens.FontAux,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PlanRow(item: WeekPlanItem) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(8.dp).background(ArenTokens.planBar(item.category), CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(item.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            "${DateWeeks.formatMinute(item.startMinute)}–${DateWeeks.formatMinute(item.endMinute)}",
            fontSize = ArenTokens.FontAux,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 通知中心式待办卡：玻璃卡在堆叠中互相压住 8dp，由外层 Layout 统一排布。 */
@Composable
private fun TodoStackCard(
    todo: TodoEntity,
    today: LocalDate,
    depth: Int,
    highlighted: Boolean,
    restDays: Set<Int>,
    restDayBonus: Boolean,
    modifier: Modifier = Modifier,
    onCompleted: (Int) -> Unit,
    onComplete: suspend () -> Unit
) {
    val shape = RoundedCornerShape(ArenTokens.TodoCardRadius)
    val scope = rememberCoroutineScope()
    val fade = remember(todo.id) { Animatable(1f) }
    var dismissed by remember(todo.id) { mutableStateOf(false) }
    var busy by remember(todo.id) { mutableStateOf(false) }

    Box(
        modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = 0.8f,
                    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                )
            )
    ) {
        if (!dismissed) {
            TodoCard(
                todo = todo,
                today = today,
                depth = depth,
                shape = shape,
                highlighted = highlighted,
                modifier = Modifier.alpha(fade.value),
                onToggle = {
                    if (!busy) {
                        busy = true
                        val earned = if (todo.status != "DONE") {
                            val now = Clock.System.now()
                                .toLocalDateTime(TimeZone.currentSystemDefault())
                            XpRules.calculate(
                                priority = todo.priority,
                                dueDate = todo.dueDate,
                                dueMinute = todo.dueMinute,
                                completedAt = now,
                                isRestDay = XpRules.isRestDay(now.date, restDays),
                                restDayBonus = restDayBonus
                            )
                        } else 0
                        scope.launch {
                            fade.animateTo(0f, tween(200))
                            dismissed = true
                            delay(220)
                            runCatching { onComplete() }
                            fade.snapTo(1f)
                            dismissed = false
                            busy = false
                            if (earned > 0) onCompleted(earned)
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun TodoCard(
    todo: TodoEntity,
    today: LocalDate,
    depth: Int,
    shape: androidx.compose.ui.graphics.Shape,
    highlighted: Boolean,
    modifier: Modifier,
    onToggle: () -> Unit
) {
    val done = todo.status == "DONE"
    val due = todo.dueDate?.let { DateWeeks.parseIsoDate(it) }
    val overdueDays = if (!done && due != null && due < today) due.daysUntil(today) else 0
    val plannedStart = todo.plannedStartMinute
    val plannedEnd = todo.plannedEndMinute
    val plannedText = if (plannedStart != null && plannedEnd != null) {
        "${DateWeeks.formatMinute(plannedStart)}-${DateWeeks.formatMinute(plannedEnd)}"
    } else {
        null
    }
    val dueText = when {
        done -> null
        overdueDays > 0 -> "逾期 $overdueDays 天"
        due == null -> "无截止"
        due == today -> "截止 ${DateWeeks.formatMinute(todo.dueMinute ?: 1439)}"
        else -> "截止 ${DateWeeks.shortDate(due)} ${DateWeeks.formatMinute(todo.dueMinute ?: 1439)}"
    }
    val sameAsPlanned = plannedText != null && due == today &&
        plannedEnd != null && todo.dueMinute == plannedEnd
    val meta = listOfNotNull(
        plannedText,
        dueText.takeUnless { sameAsPlanned },
        "预计 ${todo.estimatedMinutes} 分"
    ).take(2).joinToString(" · ")

    Box(
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = VisualSpec.stackShadowDp(depth).dp,
                shape = shape,
                ambientColor = ArenTokens.ShadowColor.copy(alpha = VisualSpec.stackShadowAlpha(depth)),
                spotColor = ArenTokens.ShadowColor.copy(alpha = VisualSpec.stackShadowAlpha(depth))
            )
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .alpha(if (done) 0.6f else 1f)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1.9.1：纯卡片，无图标、无色点、无描边。
            Column(Modifier.weight(1f)) {
                Text(
                    todo.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                )
                Text(
                    meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (overdueDays > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(12.dp))
            TodoCheckbox(checked = done, onToggle = onToggle)
        }
    }
}

/** 20dp 圆形勾选框，放在卡片右侧。 */
@Composable
private fun TodoCheckbox(checked: Boolean, onToggle: () -> Unit) {
    val progress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(180)
    )
    val borderColor = if (checked) MaterialTheme.colorScheme.primary else ArenTokens.BlockBorderLight
    Box(
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = progress))
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onToggle)
            .padding(4.dp)
    ) {
        if (checked) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = this.size.minDimension * 0.16f
                val white = Color.White.copy(alpha = progress)
                drawLine(
                    color = white,
                    start = androidx.compose.ui.geometry.Offset(this.size.width * 0.14f, this.size.height * 0.52f),
                    end = androidx.compose.ui.geometry.Offset(this.size.width * 0.42f, this.size.height * 0.78f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = white,
                    start = androidx.compose.ui.geometry.Offset(this.size.width * 0.42f, this.size.height * 0.78f),
                    end = androidx.compose.ui.geometry.Offset(this.size.width * 0.88f, this.size.height * 0.26f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun FoldToggle(label: String, expanded: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(4.dp))
        Text(
            if (expanded) "▴" else "▾",
            fontSize = ArenTokens.FontBadge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
