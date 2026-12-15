package com.ren.gongyu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.data.SettingsData
import com.ren.gongyu.data.db.PlanBlockEntity
import com.ren.gongyu.data.db.SemesterEntity
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.domain.OverviewStats
import com.ren.gongyu.domain.PlanCategory
import com.ren.gongyu.domain.WeekBlockKind
import com.ren.gongyu.domain.WeekLayoutRules
import com.ren.gongyu.domain.WeekMask
import com.ren.gongyu.domain.WeekPlan
import com.ren.gongyu.domain.WeekPlanItem
import com.ren.gongyu.domain.WeekTimedBlock
import com.ren.gongyu.domain.WeekTimeline
import com.ren.gongyu.import.WeekExpression
import com.ren.gongyu.ui.ArenTokens
import com.ren.gongyu.ui.components.AppCard
import com.ren.gongyu.ui.components.EmptyHint
import com.ren.gongyu.ui.components.PageHeader
import com.ren.gongyu.ui.components.PlusFab
import com.ren.gongyu.ui.components.ThinProgress
import com.ren.gongyu.ui.components.WeekdayChips
import com.ren.gongyu.ui.rememberToday
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

private val HourHeight: Dp = 56.dp
private val HourLabelWidth: Dp = 44.dp

/**
 * 周视图（第一页重点）：顶部本周完成数字卡，日期条 + 单日时间轴包一张白大卡。
 * 只显示选中那一天，左右滑换天；计划块浅色底 + 左色条，标题大字看得清。
 */
@Composable
fun WeekScreen(
    container: AppContainer,
    onOpenTodo: () -> Unit
) {
    val repo = container.scheduleRepository
    val semester by repo.activeSemester.collectAsState(initial = null)
    val sem = semester
    if (sem == null) {
        Column(Modifier.fillMaxSize().padding(horizontal = ArenTokens.PageMargin)) {
            Spacer(Modifier.height(20.dp))
            PageHeader(title = "周视图")
            EmptyHint("还没有学期，请重新完成引导")
        }
        return
    }

    val blocks by remember(sem.id) { repo.observePlanBlocks(sem.id) }.collectAsState(initial = emptyList())
    val oneOffs by remember(sem.id) { repo.observeOneOffs(sem.id) }.collectAsState(initial = emptyList())
    val todos by container.todoRepository.todos.collectAsState(initial = emptyList())
    val settings by container.settingsRepository.settings.collectAsState(initial = SettingsData())
    val scope = rememberCoroutineScope()

    val today = rememberToday()
    var nowMinute by remember { mutableIntStateOf(nowMinuteOfDay()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            nowMinute = nowMinuteOfDay()
        }
    }
    val startMonday = remember(sem.startMonday) { LocalDate.parse(sem.startMonday) }
    val currentWeek = remember(today, startMonday, sem.totalWeeks) {
        DateWeeks.weekOf(today, startMonday, sem.totalWeeks)
    }
    val defaultWeek = currentWeek ?: if (today < startMonday) 1 else sem.totalWeeks
    var selectedWeek by remember(sem.id) { mutableIntStateOf(defaultWeek) }
    LaunchedEffect(sem.startMonday, sem.totalWeeks) {
        selectedWeek = selectedWeek.coerceIn(1, sem.totalWeeks)
    }
    val week = selectedWeek
    val monday = DateWeeks.weekRange(startMonday, week).first
    val sunday = monday.plusDays(6)

    val items = remember(blocks, oneOffs, startMonday, week) {
        WeekPlan.expand(blocks, oneOffs, startMonday, week)
    }
    // 设置里可以隐藏周末：日期条、滑动和「有安排」小点都只到周五。
    val lastDay = if (settings.weekViewShowWeekend) 7 else 5
    val arrangedDays = remember(items, todos, monday, lastDay) {
        (1..lastDay).filter { day ->
            items.any { it.weekday == day } ||
                WeekTimeline.todoBlocksForDate(todos, monday.plusDays(day - 1)).isNotEmpty()
        }.toSet()
    }
    val hiddenBlocks = remember(items, todos, monday, lastDay) {
        (1..lastDay).sumOf { day ->
            val dayBlocks = items.filter { it.weekday == day }.map { WeekTimeline.planBlock(it) } +
                WeekTimeline.todoBlocksForDate(todos, monday.plusDays(day - 1))
            WeekTimeline.arrange(dayBlocks).sumOf { it.hiddenCount }
        }
    }
    var selectedDay by remember(sem.id) {
        mutableIntStateOf(
            WeekLayoutRules.defaultDay(today.dayOfWeek.isoDayNumber, settings.weekViewShowWeekend)
        )
    }
    LaunchedEffect(week) {
        selectedDay = WeekLayoutRules.defaultDay(today.dayOfWeek.isoDayNumber, settings.weekViewShowWeekend)
    }
    // 关掉周末显示时，如果正停在周六/周日，拉回周五。
    LaunchedEffect(lastDay) {
        selectedDay = selectedDay.coerceAtMost(lastDay)
    }
    // 跨过午夜后，选中周和选中日都拉回今天；跨周时顺带切到新一周。
    LaunchedEffect(today) {
        selectedWeek = defaultWeek.coerceIn(1, sem.totalWeeks)
        selectedDay = WeekLayoutRules.defaultDay(today.dayOfWeek.isoDayNumber, settings.weekViewShowWeekend)
    }
    var selectedItem by remember { mutableStateOf<WeekPlanItem?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var editingBlock by remember { mutableStateOf<PlanBlockEntity?>(null) }
    var deletingItem by remember { mutableStateOf<WeekPlanItem?>(null) }

    // 本周完成：分母为本周到期待办与本周完成取大，避免完成历史待办时 X > Y。
    val weekDone = (0..6).sumOf { offset ->
        OverviewStats.completedOn(todos, monday.plusDays(offset))
    }
    val weekDue = todos.count { todo ->
        val due = todo.dueDate?.let { DateWeeks.parseIsoDate(it) }
        due != null && due in monday..sunday
    }
    val weekTotal = maxOf(weekDue, weekDone)
    val weekPercent = if (weekTotal > 0) weekDone * 100 / weekTotal else 0

    val rangeText = if (monday.monthNumber == sunday.monthNumber) {
        "${monday.monthNumber}月${monday.dayOfMonth}日—${sunday.dayOfMonth}日"
    } else {
        "${monday.monthNumber}月${monday.dayOfMonth}日—${sunday.monthNumber}月${sunday.dayOfMonth}日"
    }
    val subtitle = when {
        currentWeek == null && today < startMonday -> "$rangeText · 学期尚未开始"
        currentWeek == null -> "$rangeText · 学期已结束"
        week == currentWeek -> "$rangeText · 今天${DateWeeks.weekdayNames[today.dayOfWeek.isoDayNumber - 1]}"
        else -> rangeText
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = ArenTokens.PageMargin)
        ) {
            Spacer(Modifier.height(20.dp))
            PageHeader(title = "周视图", subtitle = subtitle) {
                // 周切换白胶囊
                Row(
                    Modifier
                        .shadow(
                            elevation = ArenTokens.ShadowElevation,
                            shape = RoundedCornerShape(50),
                            ambientColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.ShadowAlpha),
                            spotColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.ShadowAlpha)
                        )
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WeekSwitchButton("‹", week > 1) { selectedWeek-- }
                    Text(
                        "第 $week 周",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    WeekSwitchButton("›", week < sem.totalWeeks) { selectedWeek++ }
                }
            }
            Spacer(Modifier.height(12.dp))

            // 本周完成数字卡
            AppCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
                Text(
                    "本周完成",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        "$weekDone",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 40.sp
                    )
                    Text(
                        " / $weekTotal 件",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "$weekPercent%",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = ArenTokens.Accent,
                            lineHeight = 28.sp
                        )
                        Text(
                            if (weekTotal - weekDone > 0) "还差 ${weekTotal - weekDone} 件" else "本周已完成",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                ThinProgress(
                    fraction = if (weekTotal > 0) weekDone.toFloat() / weekTotal else 0f
                )
            }
            Spacer(Modifier.height(ArenTokens.PanelGap))

            // 日期条 + 单日时间轴一张大卡
            val startHour = settings.weekViewStartHour.coerceIn(0, 23)
            val endHour = 24
            val totalHeight = HourHeight * (endHour - startHour)
            AppCard(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
            ) {
                DateStrip(
                    monday = monday,
                    selectedDay = selectedDay,
                    arrangedDays = arrangedDays,
                    isCurrentWeek = currentWeek == week,
                    today = today,
                    lastDay = lastDay,
                    onSelect = { selectedDay = it }
                )
                val date = monday.plusDays(selectedDay - 1)
                val isToday = currentWeek == week && today == date
                val dayBlocks = items.filter { it.weekday == selectedDay }
                    .map { WeekTimeline.planBlock(it) } +
                    WeekTimeline.todoBlocksForDate(todos, date)
                val dayDoneCount = dayBlocks.count { it.done }
                Row(
                    Modifier.fillMaxWidth().padding(top = 14.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        "${DateWeeks.weekdayNames[selectedDay - 1]} · ${date.monthNumber}月${date.dayOfMonth}日",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        buildString {
                            append("${dayBlocks.size} 件")
                            if (dayDoneCount > 0) append(" · 已完成 $dayDoneCount 件")
                            if (hiddenBlocks > 0) append(" · 另有 $hiddenBlocks 件重叠")
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))

                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val contentWidth = maxWidth
                    val vertical = rememberScrollState()
                    var dragDx by remember { mutableStateOf(0f) }
                    val swipeThreshold = with(LocalDensity.current) {
                        WeekLayoutRules.DAY_SWIPE_THRESHOLD_DP.dp.toPx()
                    }
                    Row(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(vertical)
                            .padding(bottom = WeekTimeline.TIMELINE_BOTTOM_PADDING_DP.dp)
                            .draggable(
                                orientation = Orientation.Horizontal,
                                state = rememberDraggableState { dragDx += it },
                                onDragStopped = {
                                    selectedDay = WeekLayoutRules.shiftDay(
                                        selectedDay, dragDx, swipeThreshold, lastDay
                                    )
                                    dragDx = 0f
                                }
                            )
                    ) {
                        HourAxis(startHour = startHour, endHour = endHour, height = totalHeight)
                        DayColumn(
                            width = contentWidth - HourLabelWidth,
                            startHour = startHour,
                            endHour = endHour,
                            height = totalHeight,
                            blocks = dayBlocks,
                            nowMinute = if (isToday) nowMinute else null,
                            onSelectPlan = { selectedItem = it },
                            onOpenTodo = { onOpenTodo() }
                        )
                    }
                }
            }
            Spacer(Modifier.height(96.dp))
        }

        PlusFab(
            contentDescription = "新建计划块",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 96.dp)
        ) { showAdd = true }
    }

    selectedItem?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedItem = null },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(item.title, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${DateWeeks.weekdayNames[item.weekday - 1]} · " +
                            "${DateWeeks.formatMinute(item.startMinute)}–${DateWeeks.formatMinute(item.endMinute)}"
                    )
                    item.category?.let { Text("类别：${PlanCategory.labelOf(it) ?: it}") }
                    item.note?.let { Text("备注：$it") }
                    Text(
                        if (item.fromOneOff) "单次日程" else "每周重复",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!item.fromOneOff) {
                        Text(
                            "可以编辑内容或整块删除；删块不影响已完成的待办和经验。",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                if (item.fromOneOff) {
                    TextButton(onClick = { selectedItem = null }) { Text("关闭") }
                } else {
                    Row {
                        TextButton(onClick = {
                            selectedItem = null
                            deletingItem = item
                        }) {
                            Text("删除", color = MaterialTheme.colorScheme.error)
                        }
                        TextButton(onClick = {
                            editingBlock = blocks.firstOrNull { it.id == item.sourceId }
                            selectedItem = null
                        }) { Text("编辑") }
                    }
                }
            },
            dismissButton = {
                if (!item.fromOneOff) {
                    TextButton(onClick = { selectedItem = null }) { Text("关闭") }
                }
            }
        )
    }

    deletingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingItem = null },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("删除计划块", fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "「${item.title}」会从这个学期的每周计划里移除。已经完成的待办不会回退，" +
                        "经验也不会扣回。",
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deletingItem = null
                    scope.launch { repo.deletePlanBlock(item.sourceId) }
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingItem = null }) { Text("取消") }
            }
        )
    }

    val editingTarget = editingBlock
    if (showAdd || editingTarget != null) {
        AddPlanBlockDialog(
            semester = sem,
            initialWeek = week,
            initial = editingTarget,
            defaultMinutes = settings.planBlockDefaultMinutes,
            onDismiss = {
                showAdd = false
                editingBlock = null
            },
            onSave = { title, weekday, start, end, mask, category, note ->
                scope.launch {
                    if (editingTarget == null) {
                        repo.addPlanBlock(
                            semesterId = sem.id,
                            title = title,
                            weekday = weekday,
                            startMinute = start,
                            endMinute = end,
                            weekMask = mask,
                            category = category,
                            note = note
                        )
                    } else {
                        repo.updatePlanBlock(
                            id = editingTarget.id,
                            title = title,
                            weekday = weekday,
                            startMinute = start,
                            endMinute = end,
                            weekMask = mask,
                            category = category,
                            note = note
                        )
                    }
                }
                showAdd = false
                editingBlock = null
            }
        )
    }
}

@Composable
private fun WeekSwitchButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 19.sp,
            color = if (enabled) ArenTokens.Accent else ArenTokens.TextFaint
        )
    }
}

/** 日期条：今天蓝底白字，选中浅蓝底，有安排的日期下小点；隐藏周末时只画周一到周五。 */
@Composable
private fun DateStrip(
    monday: LocalDate,
    selectedDay: Int,
    arrangedDays: Set<Int>,
    isCurrentWeek: Boolean,
    today: LocalDate,
    lastDay: Int,
    onSelect: (Int) -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (day in 1..lastDay) {
            val date = monday.plusDays(day - 1)
            val selected = day == selectedDay
            val isToday = isCurrentWeek && date == today
            Column(
                Modifier
                    .width(42.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        when {
                            isToday -> ArenTokens.Accent
                            selected -> ArenTokens.AccentSoft
                            else -> Color.Transparent
                        }
                    )
                    .clickable { onSelect(day) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    DateWeeks.weekdayNames[day - 1],
                    fontSize = 11.sp,
                    color = when {
                        isToday -> Color.White.copy(alpha = 0.85f)
                        selected -> ArenTokens.Accent
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Text(
                    "${date.dayOfMonth}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 22.sp,
                    color = when {
                        isToday -> Color.White
                        selected -> ArenTokens.Accent
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            if (day in arrangedDays) {
                                if (isToday) Color.White else ArenTokens.TextFaint
                            } else Color.Transparent
                        )
                )
            }
        }
    }
}

@Composable
private fun HourAxis(startHour: Int, endHour: Int, height: Dp) {
    Column(Modifier.width(HourLabelWidth).height(height)) {
        for (hour in startHour until endHour) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(HourHeight)
                    .padding(end = 10.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                Text(
                    "${hour.toString().padStart(2, '0')}:00",
                    fontSize = 11.sp,
                    color = ArenTokens.TextFaint,
                    modifier = Modifier.offset(y = (-7).dp)
                )
            }
        }
    }
}

@Composable
private fun DayColumn(
    width: Dp,
    startHour: Int,
    endHour: Int,
    height: Dp,
    blocks: List<WeekTimedBlock>,
    nowMinute: Int?,
    onSelectPlan: (WeekPlanItem) -> Unit,
    onOpenTodo: () -> Unit
) {
    Box(Modifier.width(width).height(height)) {
        // 小时细线
        for (hour in startHour..endHour) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .offset(y = HourHeight * (hour - startHour))
                    .background(ArenTokens.DividerLight)
            )
        }
        if (blocks.isEmpty()) {
            Text(
                "这天没有安排，点右下角 + 新建计划块",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        val groups = WeekTimeline.arrange(blocks)
        groups.forEach { group ->
            val slots = group.placements.size
            val slotWidth = if (slots > 1) (width - 4.dp) / slots else width
            group.placements.forEach { placement ->
                val block = placement.block
                val top = WeekTimeline.topDp(block.startMinute, startHour).dp
                val blockHeight = maxOf(
                    WeekTimeline.heightDp(block.startMinute, block.endMinute).dp,
                    38.dp
                )
                val blockModifier = Modifier.offset(
                    x = if (placement.slot == 1) slotWidth + 4.dp else 0.dp,
                    y = top
                )
                when (block.kind) {
                    WeekBlockKind.PLAN -> {
                        val plan = block.plan
                        if (plan != null) {
                            PlanBlockCard(
                                item = plan,
                                width = slotWidth,
                                height = blockHeight,
                                modifier = blockModifier,
                                onClick = { onSelectPlan(plan) }
                            )
                        }
                    }

                    WeekBlockKind.TODO -> TodoBlockCard(
                        block = block,
                        width = slotWidth,
                        height = blockHeight,
                        modifier = blockModifier,
                        onClick = onOpenTodo
                    )
                }
            }
        }
        // 当前时间朱砂红线（只在选中今天时）
        if (nowMinute != null && nowMinute in (startHour * 60)..(endHour * 60)) {
            val y = WeekTimeline.topDp(nowMinute, startHour).dp
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .offset(y = y)
                    .clip(RoundedCornerShape(1.dp))
                    .background(ArenTokens.NowLine)
            )
            Box(
                Modifier
                    .size(8.dp)
                    .offset(x = (-4).dp, y = y - 3.dp)
                    .clip(CircleShape)
                    .background(ArenTokens.NowLine)
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = y - 9.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    DateWeeks.formatMinute(nowMinute),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = ArenTokens.NowLine
                )
            }
        }
    }
}

/** 计划块：浅色底 + 左色条，标题 16 粗，右侧时间。 */
@Composable
private fun PlanBlockCard(
    item: WeekPlanItem,
    width: Dp,
    height: Dp,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(ArenTokens.BlockRadius))
            .background(ArenTokens.planFill(item.category))
            .clickable(onClick = onClick)
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(height)
                .background(ArenTokens.planBar(item.category))
        )
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                item.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 20.sp,
                maxLines = if (height >= 56.dp) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                color = ArenTokens.planTitleColor(item.category),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "${DateWeeks.formatMinute(item.startMinute)}–${DateWeeks.formatMinute(item.endMinute)}",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TodoBlockCard(
    block: WeekTimedBlock,
    width: Dp,
    height: Dp,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier
            .width(width)
            .height(height)
            .alpha(if (block.done) ArenTokens.DoneAlpha else 1f)
            .clip(RoundedCornerShape(ArenTokens.BlockRadius))
            .background(ArenTokens.AccentSoft)
            .clickable(onClick = onClick)
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(height)
                .background(ArenTokens.Accent)
        )
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                block.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 20.sp,
                maxLines = if (height >= 56.dp) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (block.done) TextDecoration.LineThrough else TextDecoration.None,
                color = ArenTokens.AccentDeep,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "${DateWeeks.formatMinute(block.startMinute)}–${DateWeeks.formatMinute(block.endMinute)}",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AddPlanBlockDialog(
    semester: SemesterEntity,
    initialWeek: Int,
    initial: PlanBlockEntity? = null,
    defaultMinutes: Int = 120,
    onDismiss: () -> Unit,
    onSave: (title: String, weekday: Int, start: Int, end: Int, mask: Long, category: String?, note: String?) -> Unit
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var weekday by remember(initial?.id) { mutableIntStateOf(initial?.weekday ?: 3) }
    var startText by remember(initial?.id) {
        mutableStateOf(initial?.startMinute?.let { DateWeeks.formatMinute(it) } ?: "19:00")
    }
    var endText by remember(initial?.id) {
        val defaultEnd = (19 * 60 + defaultMinutes).coerceAtMost(23 * 60 + 59)
        mutableStateOf(
            initial?.endMinute?.let { DateWeeks.formatMinute(it) }
                ?: DateWeeks.formatMinute(defaultEnd)
        )
    }
    var weeksText by remember(initial?.id) {
        mutableStateOf(
            initial?.let { maskToWeekText(it.weekMask, semester.totalWeeks) }
                ?: "$initialWeek-${semester.totalWeeks}"
        )
    }
    var category by remember(initial?.id) { mutableStateOf(initial?.category) }
    var note by remember(initial?.id) { mutableStateOf(initial?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(ArenTokens.PanelRadius),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                if (initial == null) "新建计划块" else "编辑计划块",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlanField(
                    value = title,
                    onValueChange = { title = it },
                    label = "标题（如：家教 / 复习 / 上课）",
                    modifier = Modifier.fillMaxWidth()
                )
                Text("星期", style = MaterialTheme.typography.bodyMedium)
                WeekdayChips(
                    selected = setOf(weekday),
                    modifier = Modifier.fillMaxWidth()
                ) { weekday = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlanField(
                        value = startText,
                        onValueChange = { startText = it },
                        label = "开始 HH:mm",
                        modifier = Modifier.weight(1f)
                    )
                    PlanField(
                        value = endText,
                        onValueChange = { endText = it },
                        label = "结束 HH:mm",
                        modifier = Modifier.weight(1f)
                    )
                }
                PlanField(
                    value = weeksText,
                    onValueChange = { weeksText = it },
                    label = "周次（如 14-19 / 1-16单 / 1,3,5-9）",
                    modifier = Modifier.fillMaxWidth()
                )
                Text("类别（可空）", style = MaterialTheme.typography.bodyMedium)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CategoryChip(
                        label = "未分类",
                        color = ArenTokens.planBar(null),
                        selected = category == null,
                        onClick = { category = null }
                    )
                    PlanCategory.entries.forEach { entry ->
                        CategoryChip(
                            label = entry.label,
                            color = ArenTokens.planBar(entry.key),
                            selected = category == entry.key,
                            onClick = { category = entry.key }
                        )
                    }
                }
                PlanField(
                    value = note,
                    onValueChange = { note = it },
                    label = "备注（可空）",
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false
                )
                error?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val start = DateWeeks.parseMinute(startText)
                    val end = DateWeeks.parseMinute(endText)
                    val weekResult = WeekExpression.parse(weeksText, semester.totalWeeks)
                    error = when {
                        title.isBlank() -> "标题不能为空"
                        start == null || end == null -> "时间格式应为 HH:mm"
                        start >= end -> "结束时间需要晚于开始时间"
                        weekResult.error != null -> weekResult.error
                        else -> null
                    }
                    if (error == null) {
                        onSave(
                            title.trim(),
                            weekday,
                            start!!,
                            end!!,
                            weekResult.mask!!,
                            category,
                            note.ifBlank { null }
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(ArenTokens.PillRadius)
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun PlanField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        shape = RoundedCornerShape(ArenTokens.ItemRadius),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ArenTokens.ItemBgLight,
            unfocusedContainerColor = ArenTokens.ItemBgLight,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = ArenTokens.PanelBorderLight
        ),
        modifier = modifier
    )
}

@Composable
private fun CategoryChip(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .clip(RoundedCornerShape(ArenTokens.PillRadius))
            .background(if (selected) color.copy(alpha = 0.12f) else Color.Transparent)
            .border(
                ArenTokens.Hairline,
                if (selected) color.copy(alpha = 0.40f) else ArenTokens.DividerLight,
                RoundedCornerShape(ArenTokens.PillRadius)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(5.dp))
        Text(label, fontSize = ArenTokens.FontAux, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)

/** 位图 → 周次表达式（连续周合并成区间，如 14-19）；编辑弹窗回填用。 */
private fun maskToWeekText(mask: Long, totalWeeks: Int): String {
    val weeks = WeekMask.weeks(mask, totalWeeks)
    if (weeks.isEmpty()) return ""
    val parts = mutableListOf<String>()
    var start = weeks.first()
    var prev = start
    for (week in weeks.drop(1)) {
        if (week == prev + 1) {
            prev = week
            continue
        }
        parts += if (start == prev) "$start" else "$start-$prev"
        start = week
        prev = week
    }
    parts += if (start == prev) "$start" else "$start-$prev"
    return parts.joinToString(",")
}

private fun nowMinuteOfDay(): Int {
    val time = Clock.System.now()
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .time
    return time.hour * 60 + time.minute
}
