package com.ren.gongyu.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ren.gongyu.data.AppContainer
import com.ren.gongyu.data.SettingsData
import com.ren.gongyu.data.db.TodoEntity
import com.ren.gongyu.domain.DateWeeks
import com.ren.gongyu.domain.XpRules
import com.ren.gongyu.ui.ArenTokens
import com.ren.gongyu.ui.components.AppCard
import com.ren.gongyu.ui.components.CheckCircle
import com.ren.gongyu.ui.components.GroupHead
import com.ren.gongyu.ui.components.Hairline
import com.ren.gongyu.ui.components.PageHeader
import com.ren.gongyu.ui.components.PlusFab
import com.ren.gongyu.ui.rememberToday
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * 待办页：今天到期 / 这周 / 以后三组包一张大白卡，组间 8dp 底色带。
 * 勾选完成给经验（只结算一次，见 TodoRepository）。
 */
@Composable
fun TodoScreen(container: AppContainer) {
    val settings by container.settingsRepository.settings.collectAsState(initial = SettingsData())
    val todos by container.todoRepository.todos.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val today = rememberToday()
    var showAdd by remember { mutableStateOf(false) }
    var xpToast by remember { mutableStateOf<Int?>(null) }
    var editingTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var deletingTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var lastDeleted by remember { mutableStateOf<TodoEntity?>(null) }

    LaunchedEffect(xpToast) {
        if (xpToast != null) {
            delay(1400)
            xpToast = null
        }
    }
    // 删除后的撤销窗口：5 秒内可点「撤销」把整条待办写回去。
    LaunchedEffect(lastDeleted) {
        if (lastDeleted != null) {
            delay(5000)
            lastDeleted = null
        }
    }

    val sunday = today.plus(7 - today.dayOfWeek.isoDayNumber, DateTimeUnit.DAY)
    fun dueOf(todo: TodoEntity): LocalDate? = todo.dueDate?.let { DateWeeks.parseIsoDate(it) }

    val todayGroup = todos.filter { val d = dueOf(it); d != null && d <= today }
    val weekGroup = todos.filter { val d = dueOf(it); d != null && d > today && d <= sunday }
    val laterGroup = todos.filter { val d = dueOf(it); d == null || d > sunday }

    val todayOpen = todayGroup.count { it.status == "OPEN" }
    val weekOpen = weekGroup.count { it.status == "OPEN" }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ArenTokens.PageMargin)
    ) {
        Spacer(Modifier.height(20.dp))
        PageHeader(
            title = "待办",
            subtitle = "今天到期 $todayOpen 件 · 这周还剩 $weekOpen 件"
        ) {
            PlusFab(contentDescription = "新建待办", size = 46.dp) { showAdd = true }
        }
        Spacer(Modifier.height(12.dp))

        AppCard(contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)) {
            TodoGroup(
                title = "今天到期",
                note = "别拖到明天",
                todos = todayGroup,
                today = today,
                settings = settings,
                first = true,
                onToggle = { todo, earned ->
                    scope.launch {
                        container.todoRepository.toggleDone(
                            todo.id, settings.restDays.toSet(), settings.restDayXpBonus
                        )
                    }
                    if (earned > 0) xpToast = earned
                },
                onEdit = { editingTodo = it }
            )
            TodoGroup(
                title = "这周",
                note = null,
                todos = weekGroup,
                today = today,
                settings = settings,
                first = false,
                onToggle = { todo, earned ->
                    scope.launch {
                        container.todoRepository.toggleDone(
                            todo.id, settings.restDays.toSet(), settings.restDayXpBonus
                        )
                    }
                    if (earned > 0) xpToast = earned
                },
                onEdit = { editingTodo = it }
            )
            TodoGroup(
                title = "以后",
                note = "不急",
                todos = laterGroup,
                today = today,
                settings = settings,
                first = false,
                onToggle = { todo, earned ->
                    scope.launch {
                        container.todoRepository.toggleDone(
                            todo.id, settings.restDays.toSet(), settings.restDayXpBonus
                        )
                    }
                    if (earned > 0) xpToast = earned
                },
                onEdit = { editingTodo = it }
            )
            Spacer(Modifier.height(8.dp))
        }

        Text(
            "长按待办可改标题、备注、截止日期，也可以删除",
            fontSize = 12.sp,
            color = ArenTokens.TextFaint,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp)
        )

        if (xpToast != null) {
            Text(
                "已 +${xpToast} 经验",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = ArenTokens.Accent,
                modifier = Modifier.padding(start = 4.dp, top = 10.dp)
            )
        }
        Spacer(Modifier.height(110.dp))
    }

    // 删除后的撤销条：贴底悬浮，5 秒内有效，样式与底部导航胶囊一致。
    lastDeleted?.let { deleted ->
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = 100.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = ArenTokens.NavShadowElevation,
                    shape = RoundedCornerShape(50),
                    ambientColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.NavShadowAlpha),
                    spotColor = ArenTokens.ShadowColor.copy(alpha = ArenTokens.NavShadowAlpha)
                )
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surface)
                .padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "已删除「${deleted.title}」",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                "撤销",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = ArenTokens.Accent,
                modifier = Modifier
                    .clickable {
                        scope.launch { container.todoRepository.restoreTodo(deleted) }
                        lastDeleted = null
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
    }

    if (showAdd) {
        AddTodoDialog(
            today = today,
            onDismiss = { showAdd = false },
            onSave = { title, note, due, dueMinute, priority, estimate ->
                scope.launch {
                    container.todoRepository.addTodo(title, note, due, dueMinute, priority, estimate)
                }
                showAdd = false
            }
        )
    }

    editingTodo?.let { todo ->
        EditTodoDialog(
            todo = todo,
            today = today,
            onDismiss = { editingTodo = null },
            onDelete = {
                deletingTodo = todo
                editingTodo = null
            },
            onSave = { title, note, due, dueMinute ->
                scope.launch {
                    container.todoRepository.updateTodo(todo.id, title, note, due, dueMinute)
                }
                editingTodo = null
            }
        )
    }

    deletingTodo?.let { todo ->
        AlertDialog(
            onDismissRequest = { deletingTodo = null },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("删除待办", fontSize = 17.sp, fontWeight = FontWeight.Black) },
            text = {
                Text(
                    "「${todo.title}」会被删掉。已经到手的经验不会扣回，" +
                        "经验流水里只会解除和它的关联；删错了可以在下面点「撤销」找回。",
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    deletingTodo = null
                    scope.launch { container.todoRepository.deleteTodo(todo.id) }
                    lastDeleted = todo
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTodo = null }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun TodoGroup(
    title: String,
    note: String?,
    todos: List<TodoEntity>,
    today: LocalDate,
    settings: SettingsData,
    first: Boolean,
    onToggle: (TodoEntity, Int) -> Unit,
    onEdit: (TodoEntity) -> Unit
) {
    if (!first) {
        // 组间 8dp 底色带，横贯卡片（负边距抵消卡内边距）。
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(8.dp)
                .background(ArenTokens.BgLight)
        )
    }
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp)) {
        GroupHead(title, note)
        if (todos.isEmpty()) {
            Text(
                "没有待办",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 10.dp)
            )
        } else {
            todos.forEachIndexed { index, todo ->
                if (index > 0) Hairline(Modifier.padding(start = 36.dp))
                TodoRow(todo, today, settings, onToggle, onEdit)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TodoRow(
    todo: TodoEntity,
    today: LocalDate,
    settings: SettingsData,
    onToggle: (TodoEntity, Int) -> Unit,
    onEdit: (TodoEntity) -> Unit
) {
    val done = todo.status == "DONE"
    val due = todo.dueDate?.let { DateWeeks.parseIsoDate(it) }
    val overdueDays = if (!done && due != null && due < today) due.daysUntil(today) else 0
    val meta = when {
        done -> todo.note ?: "已完成"
        overdueDays > 0 -> "逾期 $overdueDays 天" + (todo.note?.let { " · $it" } ?: "")
        due == today -> "${DateWeeks.formatMinute(todo.dueMinute ?: 1439)} 前" +
            (todo.note?.let { " · $it" } ?: "")
        due != null -> "${DateWeeks.weekdayNames[due.dayOfWeek.isoDayNumber - 1]}前" +
            " · ${due.monthNumber}月${due.dayOfMonth}日" +
            (todo.note?.let { " · $it" } ?: "")
        else -> todo.note ?: "不急"
    }
    // 经验预估：和结算同一套规则，按现在完成算。
    val xp = remember(todo.id, todo.status, settings.restDays, settings.restDayXpBonus) {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        XpRules.calculate(
            priority = todo.priority,
            dueDate = todo.dueDate,
            dueMinute = todo.dueMinute,
            completedAt = now,
            isRestDay = XpRules.isRestDay(now.date, settings.restDays.toSet()),
            restDayBonus = settings.restDayXpBonus
        )
    }

    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = {}, onLongClick = { onEdit(todo) })
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        CheckCircle(checked = done) {
            onToggle(todo, if (!done && todo.xpAwarded == 0) xp else 0)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                todo.title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 22.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = if (done) ArenTokens.TextFaint else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
            )
            Text(
                meta,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = if (overdueDays > 0) ArenTokens.NowLine
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            "+$xp 经验",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (done) ArenTokens.TextFaint else ArenTokens.Accent,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}

@Composable
private fun AddTodoDialog(
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (String, String?, LocalDate?, Int?, Int, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var dueChoice by remember { mutableStateOf(0) } // 0 今天 1 明天 2 本周日 3 无日期
    var timeText by remember { mutableStateOf("22:00") }
    var priority by remember { mutableStateOf(1) }
    var estimateText by remember { mutableStateOf("30") }
    var error by remember { mutableStateOf<String?>(null) }

    val dueDate: LocalDate? = when (dueChoice) {
        0 -> today
        1 -> today.plus(1, DateTimeUnit.DAY)
        2 -> today.plus(7 - today.dayOfWeek.isoDayNumber, DateTimeUnit.DAY)
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("新建待办", fontSize = 17.sp, fontWeight = FontWeight.Black) },
        text = {
            Column(
                Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TodoField(title, { title = it }, "标题")
                TodoField(note, { note = it }, "备注（可空）")
                Text("截止", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("今天", "明天", "本周日", "无日期").forEachIndexed { index, label ->
                        ChoiceChip(label, dueChoice == index) { dueChoice = index }
                    }
                }
                if (dueDate != null) {
                    TodoField(timeText, { timeText = it }, "截止时间 HH:mm")
                }
                Text("优先级", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("低", "普通", "高").forEachIndexed { index, label ->
                        ChoiceChip(label, priority == index) { priority = index }
                    }
                }
                TodoField(estimateText, { estimateText = it.filter { c -> c.isDigit() }.take(4) }, "预计分钟")
                error?.let {
                    Text(it, fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val minute = if (dueDate != null) DateWeeks.parseMinute(timeText) else null
                    error = when {
                        title.isBlank() -> "标题不能为空"
                        dueDate != null && minute == null -> "时间格式应为 HH:mm"
                        else -> null
                    }
                    if (error == null) {
                        onSave(
                            title.trim(),
                            note.ifBlank { null },
                            dueDate,
                            minute,
                            priority,
                            estimateText.toIntOrNull() ?: 30
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(50)
            ) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun EditTodoDialog(
    todo: TodoEntity,
    today: LocalDate,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (String, String?, LocalDate?, Int?) -> Unit
) {
    var title by remember(todo.id) { mutableStateOf(todo.title) }
    var note by remember(todo.id) { mutableStateOf(todo.note ?: "") }
    var dueText by remember(todo.id) { mutableStateOf(todo.dueDate ?: "") }
    var timeText by remember(todo.id) {
        mutableStateOf(todo.dueMinute?.let { DateWeeks.formatMinute(it) } ?: "")
    }
    var error by remember { mutableStateOf<String?>(null) }

    val todayIso = DateWeeks.isoDate(today)
    val tomorrowIso = DateWeeks.isoDate(today.plus(1, DateTimeUnit.DAY))
    val sundayIso = DateWeeks.isoDate(today.plus(7 - today.dayOfWeek.isoDayNumber, DateTimeUnit.DAY))

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("编辑待办", fontSize = 17.sp, fontWeight = FontWeight.Black) },
        text = {
            Column(
                Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TodoField(title, { title = it }, "标题")
                TodoField(note, { note = it }, "备注（可空）")
                Text("改期", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChoiceChip("今天", dueText.trim() == todayIso) { dueText = todayIso }
                    ChoiceChip("明天", dueText.trim() == tomorrowIso) { dueText = tomorrowIso }
                    ChoiceChip("本周日", dueText.trim() == sundayIso) { dueText = sundayIso }
                    ChoiceChip("无日期", dueText.isBlank()) { dueText = "" }
                }
                TodoField(dueText, { dueText = it }, "截止日期 YYYY-MM-DD（留空 = 无日期）")
                TodoField(
                    timeText,
                    { timeText = it.filter { c -> c.isDigit() || c == ':' }.take(5) },
                    "截止时间 HH:mm（可空）"
                )
                Text(
                    "完成状态在卡片左侧圆圈里勾选，这里只改内容和日期。",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                error?.let {
                    Text(it, fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedDue = dueText.trim()
                    val due = if (trimmedDue.isEmpty()) null else DateWeeks.parseIsoDate(trimmedDue)
                    val minute = when {
                        trimmedDue.isEmpty() || timeText.isBlank() -> null
                        else -> DateWeeks.parseMinute(timeText)
                    }
                    error = when {
                        title.isBlank() -> "标题不能为空"
                        trimmedDue.isNotEmpty() && due == null -> "日期格式应为 YYYY-MM-DD"
                        trimmedDue.isEmpty() && timeText.isNotBlank() -> "没有截止日期时不用填时间"
                        trimmedDue.isNotEmpty() && timeText.isNotBlank() && minute == null ->
                            "时间格式应为 HH:mm"
                        else -> null
                    }
                    if (error == null) {
                        onSave(title.trim(), note.ifBlank { null }, due, minute)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(50)
            ) { Text("保存") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}

@Composable
private fun TodoField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ArenTokens.ItemBgLight,
            unfocusedContainerColor = ArenTokens.ItemBgLight,
            focusedBorderColor = ArenTokens.Accent,
            unfocusedBorderColor = ArenTokens.DividerLight
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) ArenTokens.Accent else ArenTokens.SurfaceMutedLight)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) androidx.compose.ui.graphics.Color.White
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
