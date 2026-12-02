package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SelfImprovement
import com.example.model.CalendarEventItem
import com.example.model.ClipboardEntry
import com.example.model.ClockAlarmItem
import com.example.model.FocusTaskItem
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11PivotTab
import com.example.ui.components.Win11TextBox
import com.example.ui.components.Win11Toggle
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalWin11Palette
import com.example.ui.theme.ShutdownRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun ClockWindow(
    alarms: List<ClockAlarmItem>,
    onAddAlarm: (hour: Int, minute: Int, label: String) -> Unit,
    onToggleAlarm: (String) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    focusTasks: List<FocusTaskItem> = emptyList(),
    focusCompletedToday: Int = 0,
    onAddFocusTask: (String) -> Unit = {},
    onToggleFocusTask: (String) -> Unit = {},
    onDeleteFocusTask: (String) -> Unit = {},
    onFocusSessionCompleted: () -> Unit = {}
) {
    val pal = LocalWin11Palette.current
    var activeTab by remember { mutableIntStateOf(0) } // 0=Focus, 1=Timer, 2=Stopwatch, 3=Alarms, 4=World Clock

    // Focus session state
    var focusDurationMs by remember { mutableLongStateOf(25 * 60_000L) }
    var focusRemainingMs by remember { mutableLongStateOf(25 * 60_000L) }
    var focusRunning by remember { mutableStateOf(false) }
    var focusCompletedFlag by remember { mutableStateOf(false) }
    var newTaskDraft by remember { mutableStateOf("") }

    // Timer state
    var timerRemainingMs by remember { mutableLongStateOf(5 * 60_000L) }
    var timerRunning by remember { mutableStateOf(false) }
    var timerCompleted by remember { mutableStateOf(false) }

    // Stopwatch state
    var swElapsedMs by remember { mutableLongStateOf(0L) }
    var swRunning by remember { mutableStateOf(false) }
    var swLaps by remember { mutableStateOf<List<Long>>(emptyList()) }

    LaunchedEffect(focusRunning) {
        while (focusRunning && focusRemainingMs > 0L) {
            delay(200L)
            focusRemainingMs = (focusRemainingMs - 200L).coerceAtLeast(0L)
            if (focusRemainingMs == 0L) {
                focusRunning = false
                focusCompletedFlag = true
                onFocusSessionCompleted()
            }
        }
    }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerRemainingMs > 0L) {
            delay(200L)
            timerRemainingMs = (timerRemainingMs - 200L).coerceAtLeast(0L)
            if (timerRemainingMs == 0L) {
                timerRunning = false
                timerCompleted = true
            }
        }
    }

    LaunchedEffect(swRunning) {
        var lastTick = System.currentTimeMillis()
        while (swRunning) {
            delay(50L)
            val now = System.currentTimeMillis()
            swElapsedMs += (now - lastTick)
            lastTick = now
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.windowSurface)
            .padding(12.dp)
            .testTag("clock_window")
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            listOf("Focus", "Timer", "Stopwatch", "Alarms", "World Clock").forEachIndexed { idx, label ->
                Win11PivotTab(
                    selected = activeTab == idx,
                    label = label,
                    onClick = { activeTab = idx },
                    testTag = "clock_tab_${label.lowercase().replace(" ", "_")}"
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (activeTab) {
            0 -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(pal.controlFill)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SelfImprovement, contentDescription = null, tint = pal.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Focus Session", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val totalSec = (focusRemainingMs / 1000L).toInt()
                        val mins = totalSec / 60
                        val secs = totalSec % 60
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", mins, secs),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (focusCompletedFlag) EmeraldSuccess else pal.textPrimary
                        )
                        Text(
                            text = if (focusCompletedFlag) "Session complete!" else "$focusCompletedToday completed today",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (focusCompletedFlag) EmeraldSuccess else pal.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("25m" to 25 * 60_000L, "45m" to 45 * 60_000L, "5m Break" to 5 * 60_000L).forEach { (lbl, ms) ->
                                Win11FluentButton(
                                    text = lbl,
                                    isPrimary = false,
                                    onClick = {
                                        focusRunning = false
                                        focusCompletedFlag = false
                                        focusDurationMs = ms
                                        focusRemainingMs = ms
                                    }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Win11FluentButton(
                                text = if (focusRunning) "Pause" else "Start Focus",
                                isPrimary = true,
                                icon = if (focusRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                onClick = {
                                    if (focusRemainingMs > 0L) {
                                        focusCompletedFlag = false
                                        focusRunning = !focusRunning
                                    }
                                },
                                testTag = "focus_start_pause_button"
                            )
                            Win11FluentButton(
                                text = "Reset",
                                isPrimary = false,
                                onClick = {
                                    focusRunning = false
                                    focusCompletedFlag = false
                                    focusRemainingMs = focusDurationMs
                                }
                            )
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(pal.subtleFill)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text("Focus Tasks (${focusTasks.count { !it.isDone }})", style = MaterialTheme.typography.titleSmall, color = pal.accent)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Win11TextBox(
                                value = newTaskDraft,
                                onValueChange = { newTaskDraft = it },
                                placeholder = "Add focus task...",
                                onSubmit = {
                                    if (newTaskDraft.isNotBlank()) {
                                        onAddFocusTask(newTaskDraft)
                                        newTaskDraft = ""
                                    }
                                },
                                testTag = "focus_task_input",
                                modifier = Modifier.weight(1f)
                            )
                            Win11FluentButton(
                                text = "Add",
                                isPrimary = true,
                                onClick = {
                                    if (newTaskDraft.isNotBlank()) {
                                        onAddFocusTask(newTaskDraft)
                                        newTaskDraft = ""
                                    }
                                }
                            )
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.weight(1f)) {
                            items(focusTasks, key = { it.id }) { task ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(pal.controlFill)
                                        .clickable { onToggleFocusTask(task.id) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (task.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (task.isDone) EmeraldSuccess else pal.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (task.isDone) pal.textMuted else pal.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onDeleteFocusTask(task.id) }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = ShutdownRed, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val totalSec = (timerRemainingMs / 1000L).toInt()
                    val h = totalSec / 3600
                    val m = (totalSec % 3600) / 60
                    val s = totalSec % 60
                    Text(
                        text = String.format(Locale.US, "%02d:%02d:%02d", h, m, s),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (timerCompleted) AmberWarning else pal.textPrimary
                    )
                    if (timerCompleted) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Timer Complete!", style = MaterialTheme.typography.titleSmall, color = AmberWarning)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("1m" to 60_000L, "5m" to 300_000L, "10m" to 600_000L, "25m" to 1_500_000L).forEach { (label, ms) ->
                            Win11FluentButton(
                                text = label,
                                isPrimary = false,
                                onClick = {
                                    timerRunning = false
                                    timerCompleted = false
                                    timerRemainingMs = ms
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Win11FluentButton(
                            text = if (timerRunning) "Pause" else "Start",
                            isPrimary = true,
                            icon = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            onClick = {
                                if (timerRemainingMs > 0L) {
                                    timerCompleted = false
                                    timerRunning = !timerRunning
                                }
                            }
                        )
                        Win11FluentButton(
                            text = "Reset",
                            isPrimary = false,
                            icon = Icons.Rounded.Refresh,
                            onClick = {
                                timerRunning = false
                                timerCompleted = false
                                timerRemainingMs = 5 * 60_000L
                            }
                        )
                    }
                }
            }
            2 -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val mins = (swElapsedMs / 60_000L).toInt()
                    val secs = ((swElapsedMs % 60_000L) / 1000L).toInt()
                    val cs = ((swElapsedMs % 1000L) / 10L).toInt()
                    Text(
                        text = String.format(Locale.US, "%02d:%02d.%02d", mins, secs, cs),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CyanAccent
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Win11FluentButton(
                            text = if (swRunning) "Pause" else "Start",
                            isPrimary = true,
                            icon = if (swRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            onClick = { swRunning = !swRunning }
                        )
                        Win11FluentButton(
                            text = "Lap",
                            isPrimary = false,
                            enabled = swElapsedMs > 0L,
                            icon = Icons.Rounded.Flag,
                            onClick = { swLaps = listOf(swElapsedMs) + swLaps }
                        )
                        Win11FluentButton(
                            text = "Reset",
                            isPrimary = false,
                            onClick = {
                                swRunning = false
                                swElapsedMs = 0L
                                swLaps = emptyList()
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
                        items(swLaps.indices.toList()) { idx ->
                            val lapMs = swLaps[idx]
                            val lm = (lapMs / 60_000L).toInt()
                            val ls = ((lapMs % 60_000L) / 1000L).toInt()
                            val lcs = ((lapMs % 1000L) / 10L).toInt()
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(pal.controlFill)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Lap ${swLaps.size - idx}", color = pal.textSecondary, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    String.format(Locale.US, "%02d:%02d.%02d", lm, ls, lcs),
                                    color = pal.textPrimary,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
            3 -> {
                var newHour by remember { mutableIntStateOf(7) }
                var newMinute by remember { mutableIntStateOf(30) }
                var newLabel by remember { mutableStateOf("Morning Alarm") }

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Win11FluentButton(
                            text = String.format(Locale.US, "%02dH", newHour),
                            isPrimary = false,
                            onClick = { newHour = (newHour + 1) % 24 }
                        )
                        Win11FluentButton(
                            text = String.format(Locale.US, "%02dM", newMinute),
                            isPrimary = false,
                            onClick = { newMinute = (newMinute + 5) % 60 }
                        )
                        Win11TextBox(
                            value = newLabel,
                            onValueChange = { newLabel = it },
                            singleLine = true,
                            label = "Label",
                            modifier = Modifier.weight(1f)
                        )
                        Win11FluentButton(
                            text = "Add",
                            isPrimary = true,
                            icon = Icons.Rounded.Add,
                            onClick = {
                                onAddAlarm(newHour, newMinute, newLabel.ifBlank { "Alarm" })
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        items(alarms, key = { it.id }) { alarm ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(pal.controlFill)
                                    .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Alarm, contentDescription = null, tint = if (alarm.isEnabled) CyanAccent else pal.textSecondary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = pal.textPrimary
                                    )
                                    Text(alarm.label, style = MaterialTheme.typography.labelSmall, color = pal.textSecondary)
                                }
                                Win11Toggle(checked = alarm.isEnabled, onCheckedChange = { onToggleAlarm(alarm.id) })
                                IconButton(onClick = { onDeleteAlarm(alarm.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = ShutdownRed)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                var tickNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(Unit) {
                    while (true) {
                        tickNow = System.currentTimeMillis()
                        delay(1000L)
                    }
                }
                val cities = listOf(
                    "Local Device" to TimeZone.getDefault().id,
                    "Dhaka" to "Asia/Dhaka",
                    "London" to "Europe/London",
                    "New York" to "America/New_York",
                    "Dubai" to "Asia/Dubai",
                    "Tokyo" to "Asia/Tokyo"
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
                    items(cities) { (city, tzId) ->
                        val fmt = SimpleDateFormat("hh:mm:ss a • EEE, MMM d", Locale.getDefault()).apply {
                            timeZone = TimeZone.getTimeZone(tzId)
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(pal.controlFill)
                                .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
                                .padding(12.dp)
                        ) {
                            Text(city, style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                            Text(fmt.format(Date(tickNow)), style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarWindow(
    events: List<CalendarEventItem>,
    onAddEvent: (dateKey: String, title: String, timeLabel: String) -> Unit,
    onDeleteEvent: (String) -> Unit
) {
    val pal = LocalWin11Palette.current
    val todayCal = remember { Calendar.getInstance() }
    var year by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var month by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableIntStateOf(todayCal.get(Calendar.DAY_OF_MONTH)) }
    var newTitle by remember { mutableStateOf("") }
    var newTime by remember { mutableStateOf("10:00 AM") }

    val displayCal = remember(year, month) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val daysInMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val monthTitle = remember(year, month) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayCal.time)
    }
    val selectedDateKey = remember(year, month, selectedDay) {
        String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, selectedDay)
    }
    val dayEvents = remember(events, selectedDateKey) {
        events.filter { it.dateKey == selectedDateKey }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(pal.windowSurface)
            .padding(12.dp)
            .testTag("calendar_window")
    ) {
        Column(modifier = Modifier.weight(1.1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = {
                    if (month == 0) {
                        month = 11
                        year -= 1
                    } else month -= 1
                    selectedDay = 1
                }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous Month", tint = pal.textPrimary)
                }
                Text(monthTitle, style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                IconButton(onClick = {
                    if (month == 11) {
                        month = 0
                        year += 1
                    } else month += 1
                    selectedDay = 1
                }) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next Month", tint = pal.textPrimary)
                }
            }

            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa").forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val daysList = (1..daysInMonth).toList()
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(daysList) { day ->
                    val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                    val isSelected = day == selectedDay
                    val isToday = year == todayCal.get(Calendar.YEAR) &&
                        month == todayCal.get(Calendar.MONTH) &&
                        day == todayCal.get(Calendar.DAY_OF_MONTH)
                    val hasEvents = events.any { it.dateKey == dateKey }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                when {
                                    isSelected -> CyanAccent
                                    isToday -> pal.controlFill
                                    else -> Color.Transparent
                                }
                            )
                            .border(
                                width = if (isToday && !isSelected) 1.dp else 0.dp,
                                color = if (isToday && !isSelected) CyanAccent else Color.Transparent,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { selectedDay = day }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = day.toString(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color.Black else pal.textPrimary
                            )
                            if (hasEvents) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.Black else AmberWarning)
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
                .background(pal.subtleFill)
                .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                .padding(10.dp)
        ) {
            Text("Agenda • $selectedDateKey", style = MaterialTheme.typography.titleSmall, color = CyanAccent)
            Spacer(modifier = Modifier.height(6.dp))

            Win11TextBox(
                value = newTitle,
                onValueChange = { newTitle = it },
                singleLine = true,
                label = "Add Event / Reminder",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                Win11TextBox(
                    value = newTime,
                    onValueChange = { newTime = it },
                    singleLine = true,
                    label = "Time",
                    modifier = Modifier.weight(1f)
                )
                Win11FluentButton(
                    text = "Save",
                    isPrimary = true,
                    onClick = {
                        if (newTitle.isNotBlank()) {
                            onAddEvent(selectedDateKey, newTitle.trim(), newTime.trim().ifBlank { "All day" })
                            newTitle = ""
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = pal.glassBorder)
            Spacer(modifier = Modifier.height(6.dp))

            if (dayEvents.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Text("No events on this date", style = MaterialTheme.typography.bodySmall, color = pal.textSecondary)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    items(dayEvents, key = { it.id }) { ev ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(pal.controlFill)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Event, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.title, style = MaterialTheme.typography.bodySmall, color = pal.textPrimary)
                                Text(ev.timeLabel, style = MaterialTheme.typography.labelSmall, color = pal.textSecondary)
                            }
                            IconButton(onClick = { onDeleteEvent(ev.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = ShutdownRed, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClipboardHistoryWindow(
    entries: List<ClipboardEntry>,
    onCopyClip: (ClipboardEntry) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteClip: (String) -> Unit,
    onClearUnpinned: () -> Unit,
    onSyncSystemClipboard: () -> Unit
) {
    val pal = LocalWin11Palette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pal.windowSurface)
            .padding(12.dp)
            .testTag("clipboard_history_window")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text("Clipboard History (Win + V)", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                Text("${entries.size} saved clips", style = MaterialTheme.typography.labelSmall, color = pal.textSecondary)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Win11FluentButton(
                    text = "Sync System",
                    isPrimary = false,
                    onClick = onSyncSystemClipboard
                )
                Win11FluentButton(
                    text = "Clear All",
                    isPrimary = false,
                    onClick = onClearUnpinned
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (entries.isEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    "Copy any text in DeskDroid OS or press Sync System to store clips here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = pal.textSecondary
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(entries, key = { it.id }) { clip ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(pal.controlFill)
                            .border(
                                1.dp,
                                if (clip.isPinned) CyanAccent.copy(alpha = 0.5f) else pal.glassBorder,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable { onCopyClip(clip) }
                            .padding(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = clip.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.textPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onCopyClip(clip) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = CyanAccent, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onTogglePin(clip.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "Pin",
                                tint = if (clip.isPinned) AmberWarning else pal.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(onClick = { onDeleteClip(clip.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = ShutdownRed, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
