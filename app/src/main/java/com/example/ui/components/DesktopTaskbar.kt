package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DesktopAppType
import com.example.model.DesktopWindow
import com.example.model.SystemTelemetry
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalWin11Palette
import com.example.ui.theme.ShutdownRed
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DesktopTaskbar(
    windows: List<DesktopWindow>,
    focusedWindowId: String?,
    hoveredWindowId: String? = null,
    telemetry: SystemTelemetry,
    isStartMenuOpen: Boolean,
    isWidgetsOpen: Boolean,
    isHiddenTrayOpen: Boolean,
    isControlCenterOpen: Boolean,
    isCalendarOpen: Boolean,
    isTaskViewOpen: Boolean,
    taskbarLeftAligned: Boolean = false,
    showBatteryPercentage: Boolean = true,
    showWidgets: Boolean = true,
    showTaskView: Boolean = true,
    use24HourClock: Boolean = false,
    unreadNotificationCount: Int = 0,
    activeDesktopIndex: Int = 1,
    onWidgetsClick: () -> Unit,
    onStartClick: () -> Unit,
    onStartLongPress: (Rect) -> Unit = {},
    onStartBoundsChanged: (Rect) -> Unit = {},
    onTaskViewClick: () -> Unit,
    onQuickOpenApp: (DesktopAppType) -> Unit,
    onWindowPillClick: (DesktopWindow) -> Unit,
    onTaskbarWindowBoundsChanged: (DesktopWindow, Rect) -> Unit = { _, _ -> },
    onTaskbarWindowDisposed: (String) -> Unit = {},
    onMinimizeAllClick: () -> Unit,
    onToggleHiddenTray: () -> Unit,
    onToggleControlCenter: () -> Unit,
    onToggleCalendar: () -> Unit,
    onOpenClipboard: () -> Unit = {},
    onVolumeAreaBoundsChanged: (Rect) -> Unit = {},
    onTaskbarBoundsChanged: (Rect) -> Unit = {},
    onAltTabClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = MaterialTheme.colorScheme.primary
    val pal = LocalWin11Palette.current
    var clockText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var startBounds by remember { mutableStateOf(Rect.Zero) }

    LaunchedEffect(use24HourClock) {
        val timeFmt = SimpleDateFormat(if (use24HourClock) "HH:mm" else "h:mm a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        while (true) {
            val now = Date()
            clockText = timeFmt.format(now)
            dateText = dateFmt.format(now)
            delay(5000L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                onTaskbarBoundsChanged(coords.boundsInRoot())
            }
            .background(pal.glassTaskbar)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(pal.glassBorder)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 6.dp)
        ) {
            // LEFT ZONE: Authentic Windows 11 Widgets Tile (shown when centered taskbar & enabled)
            if (showWidgets && !taskbarLeftAligned) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .height(36.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isWidgetsOpen) pal.controlFill else Color.Transparent)
                        .clickable(onClick = onWidgetsClick)
                        .padding(horizontal = 8.dp)
                        .testTag("taskbar_widgets_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = "Widgets",
                        tint = pal.folderAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = "${telemetry.cpuPercent.toInt()}% CPU",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = pal.textPrimary
                        )
                        Text(
                            text = "D$activeDesktopIndex • Widgets",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = pal.textSecondary
                        )
                    }
                }
            }

            // CENTER OR LEFT-ALIGNED ZONE: Start + Search + Task View + Pinned & Active Windows
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = if (taskbarLeftAligned) {
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(end = if (showBatteryPercentage) 226.dp else 196.dp)
                        .horizontalScroll(rememberScrollState())
                } else {
                    Modifier
                        .align(Alignment.Center)
                        .padding(
                            start = if (showWidgets) 108.dp else 12.dp,
                            end = if (showBatteryPercentage) 226.dp else 196.dp
                        )
                        .horizontalScroll(rememberScrollState())
                }
            ) {
                // Start Button (Left-click = Start Menu, Right-click or Long-press = Win+X Quick Link Menu)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isStartMenuOpen) pal.controlFill else Color.Transparent)
                        .onGloballyPositioned { coords ->
                            val rect = coords.boundsInRoot()
                            startBounds = rect
                            onStartBoundsChanged(rect)
                        }
                        .combinedClickable(
                            onClick = onStartClick,
                            onLongClick = { onStartLongPress(startBounds) }
                        )
                        .testTag("taskbar_start_button")
                ) {
                    Win11StartLogo(modifier = Modifier.size(18.dp))
                }

                // Windows 11 Search Box
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .height(32.dp)
                        .width(114.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(pal.controlFill)
                        .border(1.dp, pal.glassBorder, RoundedCornerShape(16.dp))
                        .clickable(onClick = onStartClick)
                        .padding(horizontal = 10.dp)
                        .testTag("taskbar_search_pill")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = pal.textPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.textSecondary
                    )
                }

                // Task View (Tap = Task View, Long-press = Alt+Tab Switcher)
                if (showTaskView) {
                    Win11TaskbarIcon(
                        isActive = isTaskViewOpen,
                        isOpen = isTaskViewOpen || activeDesktopIndex > 1,
                        onClick = onTaskViewClick,
                        onLongClick = onAltTabClick,
                        testTag = "taskbar_task_view"
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DynamicFeed,
                            contentDescription = "Task View",
                            tint = if (isTaskViewOpen) accent else pal.textPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Pinned Core Windows 11 Apps
                val pinnedBuiltIns = remember {
                    listOf(
                        DesktopAppType.FILE_EXPLORER,
                        DesktopAppType.BROWSER,
                        DesktopAppType.NOTEPAD,
                        DesktopAppType.CODE_EDITOR,
                        DesktopAppType.STICKY_NOTES,
                        DesktopAppType.TERMINAL,
                        DesktopAppType.SNIPPING_TOOL,
                        DesktopAppType.SETTINGS
                    )
                }
                pinnedBuiltIns.forEach { type ->
                    val matchingWin = windows.firstOrNull { it.appType == type }
                    val isOpen = matchingWin != null
                    val isActive = matchingWin != null && matchingWin.id == focusedWindowId && !matchingWin.isMinimized
                    val isHovered = matchingWin != null && matchingWin.id == hoveredWindowId
                    if (matchingWin != null) {
                        DisposableEffect(matchingWin.id) {
                            onDispose { onTaskbarWindowDisposed(matchingWin.id) }
                        }
                    }
                    Win11TaskbarIcon(
                        isActive = isActive,
                        isHovered = isHovered,
                        isOpen = isOpen,
                        onClick = {
                            if (matchingWin != null) onWindowPillClick(matchingWin)
                            else onQuickOpenApp(type)
                        },
                        testTag = "taskbar_pinned_${type.name.lowercase()}",
                        modifier = if (matchingWin != null) {
                            Modifier.onGloballyPositioned { coords ->
                                onTaskbarWindowBoundsChanged(matchingWin, coords.boundsInRoot())
                            }
                        } else {
                            Modifier
                        }
                    ) {
                        Icon(
                            imageVector = appIconForType(type),
                            contentDescription = type.defaultTitle,
                            tint = appColorForType(type),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Active Non-Pinned Windows
                windows.filterNot { it.appType in pinnedBuiltIns }.forEach { win ->
                    val isActive = win.id == focusedWindowId && !win.isMinimized
                    val isHovered = win.id == hoveredWindowId
                    DisposableEffect(win.id) {
                        onDispose { onTaskbarWindowDisposed(win.id) }
                    }
                    Win11TaskbarIcon(
                        isActive = isActive,
                        isHovered = isHovered,
                        isOpen = true,
                        onClick = { onWindowPillClick(win) },
                        testTag = "taskbar_win_${win.id}",
                        modifier = Modifier.onGloballyPositioned { coords ->
                            onTaskbarWindowBoundsChanged(win, coords.boundsInRoot())
                        }
                    ) {
                        Icon(
                            imageVector = appIconForType(win.appType),
                            contentDescription = win.title,
                            tint = appColorForType(win.appType),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // RIGHT ZONE: Windows 11 24H2 System Tray (^ Chevron | Clipboard | Quick Settings + Battery % | Clock/Notifications | Show Desktop)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                // Hidden Icons Chevron (^)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp, 34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isHiddenTrayOpen) pal.controlFill else Color.Transparent)
                        .clickable(onClick = onToggleHiddenTray)
                        .testTag("taskbar_hidden_tray_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Show hidden icons",
                        tint = pal.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Quick Clipboard History (Win + V)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp, 34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenClipboard)
                        .testTag("taskbar_clipboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = "Clipboard History",
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Unified Quick Settings Pill (Wi-Fi + Sound + Color-Coded Battery %)
                val batteryTint = when {
                    telemetry.isCharging -> pal.successGreen
                    telemetry.batteryPercent <= 20 -> ShutdownRed
                    telemetry.batteryPercent <= 50 -> pal.folderAmber
                    else -> pal.textPrimary
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isControlCenterOpen) pal.controlFill else Color.Transparent)
                        .onGloballyPositioned { coords ->
                            onVolumeAreaBoundsChanged(coords.boundsInRoot())
                        }
                        .clickable(onClick = onToggleControlCenter)
                        .padding(horizontal = 6.dp)
                        .testTag("taskbar_control_center")
                ) {
                    Icon(
                        imageVector = if (telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = telemetry.networkLabel,
                        tint = pal.textPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Sound",
                        tint = pal.textPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = "Battery ${telemetry.batteryPercent}%",
                        tint = batteryTint,
                        modifier = Modifier.size(14.dp)
                    )
                    if (showBatteryPercentage) {
                        Text(
                            text = "${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = batteryTint,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("taskbar_battery_percent")
                        )
                    }
                }

                // Clock & Date + Action Center Notification Count Pill -> Calendar & Notification Flyout
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isCalendarOpen) pal.controlFill else Color.Transparent)
                        .clickable(onClick = onToggleCalendar)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("taskbar_clock_button")
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = clockText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = pal.textPrimary
                        )
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = pal.textSecondary
                        )
                    }
                    if (unreadNotificationCount > 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(accent)
                                .testTag("taskbar_notification_badge")
                        ) {
                            Text(
                                text = if (unreadNotificationCount > 9) "9+" else unreadNotificationCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = pal.onAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Far-Right Show Desktop Sliver
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .padding(vertical = 9.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(pal.textMuted.copy(alpha = 0.35f))
                        .clickable(onClick = onMinimizeAllClick)
                        .testTag("taskbar_show_desktop")
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Win11TaskbarIcon(
    isActive: Boolean,
    isHovered: Boolean = false,
    isOpen: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    testTag: String,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    val pal = LocalWin11Palette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(38.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(
                when {
                    isActive -> pal.controlFill
                    isHovered -> pal.controlFill.copy(alpha = 0.65f)
                    else -> Color.Transparent
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag(testTag)
    ) {
        iconContent()
        if (isOpen) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .width(if (isActive) 16.dp else 6.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(if (isActive) MaterialTheme.colorScheme.primary else pal.textSecondary)
            )
        }
    }
}

