package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DesktopAppType
import com.example.model.DesktopPreferencesState
import com.example.model.DesktopWindow
import com.example.model.DragPayload
import com.example.model.GlobalSearchHit
import com.example.model.GlobalSearchKind
import com.example.model.InstalledAppInfo
import com.example.model.NotificationSeverity
import com.example.model.OrientationPreference
import com.example.model.OsNotificationItem
import com.example.model.RecentActivityItem
import com.example.model.ShutdownExitMode
import com.example.model.SystemTelemetry
import com.example.model.VirtualDesktop
import com.example.system.LivePhoneNotification
import com.example.system.VirtualMouseController
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalWin11Palette
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ShutdownRed
import com.example.ui.theme.WinBlue
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun StartMenuOverlay(
    visible: Boolean,
    installedApps: List<InstalledAppInfo>,
    pinnedPackages: Set<String>,
    recommendedItems: List<RecentActivityItem>,
    userName: String,
    globalSearchHits: List<GlobalSearchHit> = emptyList(),
    onSearchQueryChanged: (String) -> Unit = {},
    onClickSearchHit: (GlobalSearchHit) -> Unit = {},
    mouseController: VirtualMouseController? = null,
    onDismiss: () -> Unit,
    onOpenBuiltInApp: (DesktopAppType) -> Unit,
    onOpenRecommended: (RecentActivityItem) -> Unit,
    onLaunchInstalledApp: (String) -> Unit,
    onTogglePinApp: (String) -> Unit,
    onLockPc: () -> Unit,
    onRestartPc: () -> Unit,
    onShutdownClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 5 },
        exit = fadeOut() + slideOutVertically { it / 5 },
        modifier = modifier
    ) {
        val pal = LocalWin11Palette.current
        var searchQuery by remember { mutableStateOf("") }
        var showAllAppsTab by remember { mutableStateOf(false) }
        var showPowerMenu by remember { mutableStateOf(false) }

        val pinnedBuiltIn = remember {
            listOf(
                DesktopAppType.FILE_EXPLORER,
                DesktopAppType.BROWSER,
                DesktopAppType.CODE_EDITOR,
                DesktopAppType.NOTEPAD,
                DesktopAppType.STICKY_NOTES,
                DesktopAppType.GALLERY,
                DesktopAppType.CLOCK,
                DesktopAppType.CALENDAR,
                DesktopAppType.CLIPBOARD,
                DesktopAppType.SNIPPING_TOOL,
                DesktopAppType.BITLOCKER_VAULT,
                DesktopAppType.GROUP_POLICY,
                DesktopAppType.PAINT,
                DesktopAppType.CAMERA,
                DesktopAppType.CALCULATOR,
                DesktopAppType.TERMINAL,
                DesktopAppType.SETTINGS,
                DesktopAppType.PERMISSIONS_HUB,
                DesktopAppType.APP_DRAWER
            )
        }

        val filteredApps = remember(installedApps, searchQuery) {
            if (searchQuery.isBlank()) installedApps
            else installedApps.filter {
                it.label.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
            }
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = pal.glassElevated,
            modifier = Modifier
                .padding(10.dp)
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .height(430.dp)
                .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                .testTag("start_menu_overlay")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(1f).padding(16.dp)) {
                    // Win11 Fluent Search Box (4dp corner + bottom accent border)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(pal.inputFill)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(4.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = pal.accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search for apps, settings, and documents",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = pal.textSecondary
                                    )
                                }
                                DisposableEffect(visible) {
                                    onDispose { mouseController?.unregisterTextInputRegion("start_search") }
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = {
                                        searchQuery = it
                                        onSearchQueryChanged(it)
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = pal.textPrimary),
                                    cursorBrush = SolidColor(pal.accent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onGloballyPositioned { coords ->
                                            mouseController?.registerTextInputRegion("start_search", coords.boundsInRoot())
                                        }
                                        .testTag("start_menu_search")
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.5.dp)
                                .background(pal.accent)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                searchQuery.isNotBlank() -> "Global Search (${globalSearchHits.size})"
                                showAllAppsTab -> "All apps (${filteredApps.size})"
                                else -> "Pinned"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = pal.textPrimary
                        )
                        if (searchQuery.isBlank()) {
                            Text(
                                text = if (showAllAppsTab) "< Back" else "All apps >",
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.textPrimary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(pal.controlFill)
                                    .border(1.dp, pal.glassBorder, RoundedCornerShape(4.dp))
                                    .clickable { showAllAppsTab = !showAllAppsTab }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        } else {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.bodySmall,
                                color = pal.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(pal.controlFill)
                                    .clickable {
                                        searchQuery = ""
                                        onSearchQueryChanged("")
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (searchQuery.isNotBlank()) {
                        if (globalSearchHits.isEmpty()) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().weight(1f)) {
                                Text("No matching apps, settings, or workspace files.", style = MaterialTheme.typography.bodySmall, color = pal.textSecondary)
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth().weight(1f).testTag("start_global_search_results")
                            ) {
                                items(globalSearchHits, key = { it.id }) { hit ->
                                    val badge = when (hit.kind) {
                                        GlobalSearchKind.BUILTIN_APP -> "System App" to pal.accent
                                        GlobalSearchKind.INSTALLED_APP -> "Android App" to pal.successGreen
                                        GlobalSearchKind.SETTINGS_SECTION -> "Settings" to pal.folderAmber
                                        GlobalSearchKind.WORKSPACE_FILE -> "File" to Color(0xFFA78BFA)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(pal.controlFill.copy(alpha = 0.72f))
                                            .clickable { onClickSearchHit(hit) }
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        val icon = when {
                                            hit.appType != null -> appIconForType(hit.appType)
                                            hit.kind == GlobalSearchKind.WORKSPACE_FILE -> Icons.Rounded.FolderOpen
                                            else -> Icons.Rounded.Search
                                        }
                                        val tint = if (hit.appType != null) appColorForType(hit.appType) else badge.second
                                        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(hit.title, style = MaterialTheme.typography.bodySmall, color = pal.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(hit.subtitle, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = pal.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text(
                                            text = badge.first,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = badge.second,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(badge.second.copy(alpha = 0.14f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (!showAllAppsTab) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 80.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth().weight(0.58f)
                        ) {
                            items(pinnedBuiltIn) { appType ->
                                var tileCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .onGloballyPositioned { tileCoords = it }
                                        .pointerInput(appType, mouseController) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val isMouseDrag = mouseController?.isLeftButtonHeld == true || mouseController?.isDragActive == true
                                                var dx = 0f
                                                var dy = 0f
                                                var startedFinger = false
                                                var startedAny = false
                                                try {
                                                    while (true) {
                                                        val ev = awaitPointerEvent()
                                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                                                        if (ch == null || !ch.pressed) break
                                                        val d = ch.positionChange()
                                                        dx += d.x
                                                        dy += d.y
                                                        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                                        if (!startedAny && mouseController != null && mouseController.activeDragPayload == null) {
                                                            if ((isMouseDrag && dist > 8f) || (!isMouseDrag && dist > 20f)) {
                                                                startedAny = true
                                                                if (!isMouseDrag) startedFinger = true
                                                                mouseController.startPayloadDrag(DragPayload.BuiltInApp(appType, appType.defaultTitle))
                                                                if (startedFinger) {
                                                                    tileCoords?.let { c -> mouseController.updateFingerDragPosition(c.localToRoot(ch.position)) }
                                                                }
                                                                onDismiss()
                                                                ch.consume()
                                                            }
                                                        } else if (startedFinger && d != Offset.Zero) {
                                                            tileCoords?.let { c -> mouseController?.updateFingerDragPosition(c.localToRoot(ch.position)) }
                                                            ch.consume()
                                                        }
                                                    }
                                                } finally {
                                                    if (startedFinger) mouseController?.endFingerDragHold()
                                                }
                                            }
                                        }
                                        .clickable { onOpenBuiltInApp(appType) }
                                        .padding(5.dp)
                                        .testTag("start_builtin_${appType.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = appIconForType(appType),
                                        contentDescription = appType.defaultTitle,
                                        tint = appColorForType(appType),
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = appType.defaultTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = pal.textPrimary,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = pal.glassBorder)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Recommended", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                            Text(
                                text = "More >",
                                style = MaterialTheme.typography.labelSmall,
                                color = pal.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onOpenBuiltInApp(DesktopAppType.FILE_EXPLORER) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().weight(0.42f)
                        ) {
                            items(recommendedItems.take(4), key = { it.id }) { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(pal.controlFill.copy(alpha = 0.65f))
                                        .clickable { onOpenRecommended(item) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = appIconForType(item.appType),
                                        contentDescription = item.title,
                                        tint = appColorForType(item.appType),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = pal.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = pal.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val groupedApps = remember(filteredApps) {
                            filteredApps
                                .sortedBy { it.label.lowercase() }
                                .groupBy { app ->
                                    val first = app.label.trim().firstOrNull()?.uppercaseChar() ?: '#'
                                    if (first in 'A'..'Z') first.toString() else "#"
                                }
                        }
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        ) {
                            groupedApps.forEach { (sectionLetter, sectionApps) ->
                                item(key = "hdr_$sectionLetter") {
                                    Text(
                                        text = sectionLetter,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                items(sectionApps, key = { it.packageName }) { app ->
                                    val isPinned = app.packageName in pinnedPackages
                                    var rowCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(4.dp))
                                            .onGloballyPositioned { rowCoords = it }
                                            .pointerInput(app.packageName, mouseController) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    val isMouseDrag = mouseController?.isLeftButtonHeld == true || mouseController?.isDragActive == true
                                                    var dx = 0f
                                                    var dy = 0f
                                                    var startedFinger = false
                                                    var startedAny = false
                                                    try {
                                                        while (true) {
                                                            val ev = awaitPointerEvent()
                                                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                                                            if (ch == null || !ch.pressed) break
                                                            val d = ch.positionChange()
                                                            dx += d.x
                                                            dy += d.y
                                                            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                                                            if (!startedAny && mouseController != null && mouseController.activeDragPayload == null) {
                                                                if ((isMouseDrag && dist > 8f) || (!isMouseDrag && dist > 20f && abs(dx) > abs(dy) * 1.25f)) {
                                                                    startedAny = true
                                                                    if (!isMouseDrag) startedFinger = true
                                                                    mouseController.startPayloadDrag(DragPayload.InstalledApp(app.packageName, app.label))
                                                                    if (startedFinger) {
                                                                        rowCoords?.let { c -> mouseController.updateFingerDragPosition(c.localToRoot(ch.position)) }
                                                                    }
                                                                    onDismiss()
                                                                    ch.consume()
                                                                }
                                                            } else if (startedFinger && d != Offset.Zero) {
                                                                rowCoords?.let { c -> mouseController?.updateFingerDragPosition(c.localToRoot(ch.position)) }
                                                                ch.consume()
                                                            }
                                                        }
                                                    } finally {
                                                        if (startedFinger) mouseController?.endFingerDragHold()
                                                    }
                                                }
                                            }
                                            .clickable { onLaunchInstalledApp(app.packageName) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        DrawableAppIcon(
                                            drawable = app.icon,
                                            contentDescription = app.label,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = pal.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onTogglePinApp(app.packageName) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PushPin,
                                                contentDescription = "Pin",
                                                tint = if (isPinned) pal.accent else pal.textSecondary.copy(alpha = 0.55f),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = pal.glassBorder)

                // Win11 Start Footer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(pal.subtleFill)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(onClick = onLockPc)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.Black, modifier = Modifier.size(17.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(userName, style = MaterialTheme.typography.bodySmall, color = pal.textPrimary)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = {
                                onDismiss()
                                onOpenBuiltInApp(DesktopAppType.SETTINGS)
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = pal.textPrimary, modifier = Modifier.size(17.dp))
                        }

                        var powerBtnBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .onGloballyPositioned { powerBtnBounds = it.boundsInRoot() }
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(pal.controlFill)
                                    .border(1.dp, pal.glassBorder, RoundedCornerShape(4.dp))
                                    .clickable { showPowerMenu = true }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("start_menu_shutdown_button")
                            ) {
                                Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Power", tint = ShutdownRed, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Power", style = MaterialTheme.typography.bodySmall, color = pal.textPrimary)
                            }
                            OsInWindowDropdownMenu(
                                expanded = showPowerMenu,
                                onDismissRequest = { showPowerMenu = false },
                                anchorBoundsInRoot = powerBtnBounds
                            ) {
                                OsMenuItem(
                                    text = { Text("Lock") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    onClick = {
                                        showPowerMenu = false
                                        onLockPc()
                                    }
                                )
                                OsMenuItem(
                                    text = { Text("Restart") },
                                    leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
                                    onClick = {
                                        showPowerMenu = false
                                        onRestartPc()
                                    }
                                )
                                OsMenuItem(
                                    text = { Text("Shut down", color = ShutdownRed) },
                                    leadingIcon = { Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = ShutdownRed) },
                                    onClick = {
                                        showPowerMenu = false
                                        onShutdownClick()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ControlCenterOverlay(
    visible: Boolean,
    preferences: DesktopPreferencesState,
    telemetry: SystemTelemetry,
    isTrackpadVisible: Boolean,
    volumeFraction: Float,
    brightnessFraction: Float,
    onVolumeChange: (Float) -> Unit,
    onAdjustVolumeStep: (Int) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeZoneBoundsChanged: (Rect) -> Unit,
    onOrientationChange: (OrientationPreference) -> Unit,
    onToggleNightLight: () -> Unit,
    onToggleTheme: () -> Unit = {},
    onToggleTrackpad: () -> Unit,
    onToggleLockTask: () -> Unit,
    onOpenPermissionsHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWifiSettings: () -> Unit = {},
    onOpenBluetoothSettings: () -> Unit = {},
    onPullPhoneShade: () -> Unit = {},
    onPullPhoneQuickSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 5 },
        exit = fadeOut() + slideOutVertically { it / 5 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = pal.glassElevated,
            modifier = Modifier
                .padding(10.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                .testTag("control_center_overlay")
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickTileButton(
                        icon = Icons.Rounded.Wifi,
                        label = telemetry.networkLabel,
                        isActive = telemetry.isWifiConnected,
                        onClick = onOpenWifiSettings,
                        modifier = Modifier.weight(1f)
                    )
                    QuickTileButton(
                        icon = Icons.Rounded.Bluetooth,
                        label = if (telemetry.isBluetoothEnabled) "Bluetooth On" else "Bluetooth",
                        isActive = telemetry.isBluetoothEnabled,
                        onClick = onOpenBluetoothSettings,
                        modifier = Modifier.weight(1f)
                    )
                    QuickTileButton(
                        icon = Icons.Rounded.NightlightRound,
                        label = "Night light",
                        isActive = preferences.nightLightEnabled,
                        onClick = onToggleNightLight,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickTileButton(
                        icon = Icons.Rounded.ScreenRotation,
                        label = preferences.orientationPreference.label,
                        isActive = preferences.orientationPreference == OrientationPreference.LANDSCAPE,
                        onClick = {
                            val next = when (preferences.orientationPreference) {
                                OrientationPreference.LANDSCAPE -> OrientationPreference.PORTRAIT
                                OrientationPreference.PORTRAIT -> OrientationPreference.AUTO
                                OrientationPreference.AUTO -> OrientationPreference.LANDSCAPE
                            }
                            onOrientationChange(next)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTileButton(
                        icon = Icons.Rounded.Mouse,
                        label = "PC Mouse",
                        isActive = isTrackpadVisible,
                        onClick = onToggleTrackpad,
                        modifier = Modifier.weight(1f)
                    )
                    QuickTileButton(
                        icon = Icons.Rounded.Lock,
                        label = if (telemetry.isInLockTaskMode) "Pin Locked" else "Lock Screen",
                        isActive = telemetry.isInLockTaskMode,
                        onClick = onToggleLockTask,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickTileButton(
                        icon = Icons.Rounded.KeyboardArrowDown,
                        label = "Phone Shade",
                        isActive = telemetry.isAccessibilityServiceEnabled,
                        onClick = onPullPhoneShade,
                        modifier = Modifier.weight(1f)
                    )
                    QuickTileButton(
                        icon = if (preferences.isDarkTheme) Icons.Rounded.NightlightRound else Icons.Rounded.WbSunny,
                        label = if (preferences.isDarkTheme) "Dark Mica" else "Light Mica",
                        isActive = !preferences.isDarkTheme,
                        onClick = onToggleTheme,
                        modifier = Modifier.weight(1f)
                    )
                    QuickTileButton(
                        icon = Icons.Rounded.Security,
                        label = "Permissions",
                        isActive = telemetry.isDefaultLauncher,
                        onClick = onOpenPermissionsHub,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Brightness6, contentDescription = "Brightness", tint = pal.textPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Win11Slider(
                        value = brightnessFraction,
                        onValueChange = onBrightnessChange,
                        valueRange = 0.08f..1f,
                        testTag = "control_brightness_slider",
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${(brightnessFraction * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.textSecondary,
                        modifier = Modifier.width(34.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            onVolumeZoneBoundsChanged(coords.boundsInRoot())
                        }
                ) {
                    Icon(
                        imageVector = if (volumeFraction <= 0.01f) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = "Sound",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    IconButton(
                        onClick = { onAdjustVolumeStep(-1) },
                        modifier = Modifier.size(30.dp).testTag("control_volume_down")
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Volume Down", tint = pal.textPrimary, modifier = Modifier.size(15.dp))
                    }
                    Win11Slider(
                        value = volumeFraction,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        testTag = "control_volume_slider",
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { onAdjustVolumeStep(1) },
                        modifier = Modifier.size(30.dp).testTag("control_volume_up")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Volume Up", tint = pal.textPrimary, modifier = Modifier.size(15.dp))
                    }
                    Text(
                        text = "${(volumeFraction * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.textPrimary,
                        modifier = Modifier.width(34.dp)
                    )
                }

                HorizontalDivider(color = pal.glassBorder)

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${telemetry.batteryPercent}% • ${telemetry.ipAddress}",
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onPullPhoneQuickSettings, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Phone Tiles", tint = pal.textPrimary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = pal.textPrimary, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VolumeOsdOverlay(
    visible: Boolean,
    volumeFraction: Float,
    isWheelVolumeMode: Boolean,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = pal.glassElevated,
            modifier = Modifier
                .padding(top = 18.dp)
                .width(236.dp)
                .border(1.dp, pal.accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                .testTag("volume_osd_hud")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = if (volumeFraction <= 0.01f) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                    contentDescription = "Volume level",
                    tint = pal.accent,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isWheelVolumeMode) "Mouse Wheel Sound" else "Volume",
                            style = MaterialTheme.typography.labelSmall,
                            color = pal.textSecondary
                        )
                        Text(
                            text = "${(volumeFraction * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = pal.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { volumeFraction.coerceIn(0f, 1f) },
                        color = pal.accent,
                        trackColor = pal.subtleFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickTileButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    val accent = MaterialTheme.colorScheme.primary
    val fg = if (isActive) Color.Black else pal.textPrimary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (isActive) accent else pal.controlFill)
            .border(1.dp, if (isActive) accent else pal.glassBorder, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CalendarFlyoutOverlay(
    visible: Boolean,
    telemetry: SystemTelemetry,
    notifications: List<OsNotificationItem> = emptyList(),
    livePhoneNotifications: List<LivePhoneNotification> = emptyList(),
    isNotificationListenerEnabled: Boolean = false,
    onDismissNotification: (String) -> Unit = {},
    onClearAllNotifications: () -> Unit = {},
    onClickNotification: (OsNotificationItem) -> Unit = {},
    onClickLivePhoneNotification: (LivePhoneNotification) -> Unit = {},
    onDismissLivePhoneNotification: (String) -> Unit = {},
    onEnableNotificationListener: () -> Unit = {},
    onPullPhoneShade: () -> Unit = {},
    onOpenCalendarApp: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 5 },
        exit = fadeOut() + slideOutVertically { it / 5 },
        modifier = modifier
    ) {
        val pal = LocalWin11Palette.current
        val accent = MaterialTheme.colorScheme.primary
        val cal = remember { Calendar.getInstance() }
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val monthTitle = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()) }
        val fullDate = remember { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date()) }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalNotifCount = notifications.size + livePhoneNotifications.size

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(10.dp)
                .width(326.dp)
        ) {
            // Action Center Notification Stack (OS + Live Phone Notifications)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = pal.glassElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                    .testTag("action_center_notifications")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsNone, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Notifications ($totalNotifCount)",
                                style = MaterialTheme.typography.titleSmall,
                                color = pal.textPrimary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Phone Shade",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(pal.controlFill)
                                    .clickable(onClick = onPullPhoneShade)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                            if (totalNotifCount > 0) {
                                Text(
                                    text = "Clear all",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(pal.controlFill)
                                        .clickable(onClick = onClearAllNotifications)
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                        .testTag("notifications_clear_all")
                                )
                            }
                        }
                    }

                    if (!isNotificationListenerEnabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(AmberWarning.copy(alpha = 0.14f))
                                .border(1.dp, AmberWarning.copy(alpha = 0.38f), RoundedCornerShape(6.dp))
                                .clickable(onClick = onEnableNotificationListener)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Mirror live phone notifications here",
                                style = MaterialTheme.typography.labelSmall,
                                color = pal.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Enable",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AmberWarning
                            )
                        }
                    }

                    if (notifications.isEmpty() && livePhoneNotifications.isEmpty()) {
                        Text(
                            text = "No new notifications",
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.textSecondary,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 176.dp)
                        ) {
                            items(livePhoneNotifications, key = { "phone_${it.key}" }) { pn ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(pal.controlFill)
                                        .border(1.dp, EmeraldSuccess.copy(alpha = 0.42f), RoundedCornerShape(6.dp))
                                        .clickable { onClickLivePhoneNotification(pn) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.size(14.dp).padding(top = 2.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${pn.appName} • ${pn.title}", style = MaterialTheme.typography.labelSmall, color = pal.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(pn.text, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = pal.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (!pn.isOngoing) {
                                        IconButton(onClick = { onDismissLivePhoneNotification(pn.key) }, modifier = Modifier.size(20.dp)) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss phone notification", tint = pal.textSecondary, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }
                            items(notifications, key = { it.id }) { n ->
                                val tint = when (n.severity) {
                                    NotificationSeverity.SUCCESS -> EmeraldSuccess
                                    NotificationSeverity.WARNING -> AmberWarning
                                    NotificationSeverity.SECURITY -> ShutdownRed
                                    NotificationSeverity.INFO -> accent
                                }
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(pal.controlFill)
                                        .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                        .clickable { onClickNotification(n) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = when (n.severity) {
                                            NotificationSeverity.SUCCESS -> Icons.Rounded.CheckCircle
                                            NotificationSeverity.WARNING -> Icons.Rounded.WarningAmber
                                            NotificationSeverity.SECURITY -> Icons.Rounded.Security
                                            NotificationSeverity.INFO -> Icons.Rounded.Info
                                        },
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(14.dp).padding(top = 2.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${n.appTitle} • ${n.title}", style = MaterialTheme.typography.labelSmall, color = pal.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(n.body, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = pal.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onDismissNotification(n.id) }, modifier = Modifier.size(20.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = pal.textSecondary, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Monthly Calendar Surface
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = pal.glassElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(fullDate, style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                        Text(
                            text = "Open App",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanAccent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(pal.controlFill)
                                .clickable(onClick = onOpenCalendarApp)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    HorizontalDivider(color = pal.glassBorder)
                    Text(monthTitle, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = CyanAccent)

                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = pal.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(30.dp)
                            )
                        }
                    }

                    val dayNums = (1..daysInMonth).toList()
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(7),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.height(166.dp)
                    ) {
                        items(dayNums) { d ->
                            val isToday = d == today
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (isToday) CyanAccent else Color.Transparent)
                            ) {
                                Text(
                                    text = d.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isToday) Color.Black else pal.textPrimary
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = pal.glassBorder)
                    Text(
                        text = "System Healthy • ${telemetry.androidVersion}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccess
                    )
                }
            }
        }
    }
}

@Composable
fun TaskViewOverlay(
    visible: Boolean,
    windows: List<DesktopWindow>,
    virtualDesktops: List<VirtualDesktop> = listOf(VirtualDesktop(1, "Desktop 1")),
    activeDesktopIndex: Int = 1,
    onSelectDesktop: (Int) -> Unit = {},
    onAddDesktop: () -> Unit = {},
    onCloseDesktop: (Int) -> Unit = {},
    onMoveWindowToDesktop: (String, Int) -> Unit = { _, _ -> },
    onFocusWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val pal = LocalWin11Palette.current
    val visibleWindows = remember(windows, activeDesktopIndex) {
        windows.filter { it.desktopIndex == 0 || it.desktopIndex == activeDesktopIndex }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (pal.isDark) Color(0xC8101010) else Color(0xB8E2E8F0))
            .clickable(onClick = onDismiss)
            .padding(20.dp)
            .testTag("task_view_overlay")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Virtual Desktops Strip (Win + Tab)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                virtualDesktops.forEach { desk ->
                    val isCurrent = desk.index == activeDesktopIndex
                    val count = windows.count { it.desktopIndex == desk.index }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isCurrent) pal.accent.copy(alpha = 0.28f) else pal.glassElevated)
                            .border(
                                1.dp,
                                if (isCurrent) pal.accent else pal.glassBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectDesktop(desk.index) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("virtual_desktop_${desk.index}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DesktopWindows,
                            contentDescription = null,
                            tint = if (isCurrent) CyanAccent else pal.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(desk.name, style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                            Text("$count windows", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = pal.textSecondary)
                        }
                        if (virtualDesktops.size > 1) {
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = { onCloseDesktop(desk.index) },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close ${desk.name}", tint = pal.textSecondary, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(pal.controlFill)
                        .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                        .clickable(onClick = onAddDesktop)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("virtual_desktop_add_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "New desktop", tint = CyanAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New desktop", style = MaterialTheme.typography.bodySmall, color = pal.textPrimary)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Windows on Desktop $activeDesktopIndex (${visibleWindows.size})",
                style = MaterialTheme.typography.titleMedium,
                color = pal.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (visibleWindows.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text("No open windows on Desktop $activeDesktopIndex", style = MaterialTheme.typography.bodyMedium, color = pal.textSecondary)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 190.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(visibleWindows, key = { it.id }) { win ->
                        val nextDesktop = virtualDesktops.firstOrNull { it.index != activeDesktopIndex }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = pal.glassElevated,
                            modifier = Modifier
                                .height(122.dp)
                                .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
                                .clickable { onFocusWindow(win.id) }
                        ) {
                            Column(
                                verticalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(
                                            imageVector = appIconForType(win.appType),
                                            contentDescription = null,
                                            tint = appColorForType(win.appType),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = win.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = pal.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onCloseWindow(win.id) }, modifier = Modifier.size(24.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = pal.textSecondary, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (win.isMinimized) "Minimized" else win.snapMode.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanAccent
                                    )
                                    if (nextDesktop != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(pal.controlFill)
                                                .clickable { onMoveWindowToDesktop(win.id, nextDesktop.index) }
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        ) {
                                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("-> D${nextDesktop.index}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = pal.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShutdownDialogAndOverlay(
    isDialogOpen: Boolean,
    isShuttingDown: Boolean,
    isDefaultLauncher: Boolean,
    requiredPin: String,
    onDismiss: () -> Unit,
    onConfirmShutdown: (ShutdownExitMode) -> Unit
) {
    if (isDialogOpen && !isShuttingDown) {
        val pal = LocalWin11Palette.current
        var enteredPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf(false) }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB3080808))
                .clickable(onClick = onDismiss)
                .testTag("shutdown_dialog")
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = pal.glassElevated,
                modifier = Modifier
                    .padding(24.dp)
                    .widthIn(max = 410.dp)
                    .fillMaxWidth()
                    .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                    .clickable(enabled = true) {}
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = "Shut down icon",
                        tint = ShutdownRed,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Shut down DeskDroid OS?", style = MaterialTheme.typography.headlineSmall, color = pal.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isDefaultLauncher) {
                            "DeskDroid OS is set as your Default Home Launcher. Open Default Apps to pick your phone Home launcher or exit straight to Stock Home."
                        } else {
                            "Releases screen lock, closes desktop windows, and exits DeskDroid OS."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    if (requiredPin.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Win11TextBox(
                            value = enteredPin,
                            onValueChange = {
                                enteredPin = it
                                pinError = false
                            },
                            label = "Shutdown PIN",
                            placeholder = "Enter PIN",
                            isPassword = true,
                            isError = pinError,
                            errorText = if (pinError) "Incorrect Shutdown PIN" else null,
                            testTag = "shutdown_pin_input",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    if (isDefaultLauncher) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(ShutdownRed)
                                .clickable {
                                    if (requiredPin.isEmpty() || enteredPin == requiredPin) {
                                        onConfirmShutdown(ShutdownExitMode.SWITCH_HOME_SETTINGS)
                                    } else {
                                        pinError = true
                                    }
                                }
                                .padding(horizontal = 12.dp)
                                .testTag("shutdown_switch_home_button")
                        ) {
                            Text(
                                "Switch Home & Shut Down",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = pal.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(pal.controlFill)
                                .border(1.dp, pal.glassBorder, RoundedCornerShape(4.dp))
                                .clickable(onClick = onDismiss)
                                .testTag("shutdown_cancel_button")
                        ) {
                            Text(
                                "Cancel",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = pal.textPrimary
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isDefaultLauncher) pal.controlFill else ShutdownRed)
                                .border(1.dp, pal.glassBorder, RoundedCornerShape(4.dp))
                                .clickable {
                                    if (requiredPin.isEmpty() || enteredPin == requiredPin) {
                                        val mode = if (isDefaultLauncher) {
                                            ShutdownExitMode.QUICK_EXIT_TO_STOCK_HOME
                                        } else {
                                            ShutdownExitMode.DIRECT_EXIT
                                        }
                                        onConfirmShutdown(mode)
                                    } else {
                                        pinError = true
                                    }
                                }
                                .padding(horizontal = 8.dp)
                                .testTag("shutdown_confirm_button")
                        ) {
                            Text(
                                text = if (isDefaultLauncher) "Quick Exit Home" else "Shut Down",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = pal.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    if (isShuttingDown) {
        val pal = LocalWin11Palette.current
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(pal.deepBackdrop)
                .clickable(enabled = true) {}
                .testTag("shutting_down_screen")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = pal.accent)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Shutting down...", style = MaterialTheme.typography.titleMedium, color = pal.textPrimary)
            }
        }
    }
}

@Composable
fun InsideGuardNoticeDialog(
    message: String?,
    canOpenExternalApp: Boolean = false,
    onOpenExternalApp: () -> Unit = {},
    onOpenBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    if (message.isNullOrBlank()) return
    val pal = LocalWin11Palette.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99080808))
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = pal.glassElevated,
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                .clickable(enabled = true) {}
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = CyanAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("DeskDroid System Notice", style = MaterialTheme.typography.titleMedium, color = pal.textPrimary)
                }
                Text(message, style = MaterialTheme.typography.bodySmall, color = pal.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (canOpenExternalApp) {
                        Win11FluentButton(
                            text = "Open App",
                            isPrimary = true,
                            onClick = onOpenExternalApp,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Win11FluentButton(
                            text = "Open Edge",
                            isPrimary = false,
                            onClick = onOpenBrowser,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Win11FluentButton(
                        text = "OK",
                        isPrimary = !canOpenExternalApp,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun WidgetsFlyoutOverlay(
    visible: Boolean,
    telemetry: SystemTelemetry,
    onOpenTaskManager: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 5 },
        exit = fadeOut() + slideOutVertically { it / 5 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = pal.glassElevated,
            modifier = Modifier
                .padding(10.dp)
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .border(1.dp, pal.glassBorder, RoundedCornerShape(8.dp))
                .testTag("widgets_flyout_overlay")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WbSunny, contentDescription = null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Windows 11 Widgets", style = MaterialTheme.typography.titleSmall, color = pal.textPrimary)
                    }
                    Text(
                        text = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date()),
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.textSecondary
                    )
                }

                HorizontalDivider(color = pal.glassBorder)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(pal.controlFill)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(4.dp))
                            .clickable(onClick = onOpenTaskManager)
                            .padding(10.dp)
                    ) {
                        Text("Processor", style = MaterialTheme.typography.labelSmall, color = pal.textSecondary)
                        Text("${telemetry.cpuPercent.toInt()}%", style = MaterialTheme.typography.titleMedium, color = CyanAccent)
                        Text("RAM ${telemetry.ramUsedMb} MB", style = MaterialTheme.typography.labelSmall, color = pal.textPrimary)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(pal.controlFill)
                            .border(1.dp, pal.glassBorder, RoundedCornerShape(4.dp))
                            .clickable(onClick = onOpenSettings)
                            .padding(10.dp)
                    ) {
                        Text("Power & Net", style = MaterialTheme.typography.labelSmall, color = pal.textSecondary)
                        Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.titleMedium, color = EmeraldSuccess)
                        Text(telemetry.networkLabel, style = MaterialTheme.typography.labelSmall, color = pal.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(pal.controlFill)
                        .border(1.dp, pal.glassBorder, RoundedCornerShape(4.dp))
                        .clickable(onClick = onOpenBrowser)
                        .padding(10.dp)
                ) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Local Disk & Cloud", style = MaterialTheme.typography.bodySmall, color = pal.textPrimary)
                        Text(
                            text = String.format(Locale.US, "%.1f GB used of %.1f GB • Open Edge", telemetry.storageUsedGb, telemetry.storageTotalGb),
                            style = MaterialTheme.typography.labelSmall,
                            color = pal.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HiddenTrayFlyout(
    visible: Boolean,
    isMouseVisible: Boolean,
    isMouseLocked: Boolean,
    telemetry: SystemTelemetry,
    onToggleMouseVisible: () -> Unit,
    onToggleMouseLocked: () -> Unit,
    onOpenPermissions: () -> Unit,
    onShutdownClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 5 },
        exit = fadeOut() + slideOutVertically { it / 5 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = pal.glassElevated,
            modifier = Modifier
                .padding(10.dp)
                .width(196.dp)
                .border(1.dp, pal.glassBorder, RoundedCornerShape(6.dp))
                .testTag("hidden_tray_flyout")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(10.dp)) {
                Text("System Tray", style = MaterialTheme.typography.labelSmall, color = pal.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    TrayIconChip(
                        icon = Icons.Rounded.Mouse,
                        label = if (isMouseVisible) "Mouse" else "Hidden",
                        active = isMouseVisible,
                        onClick = onToggleMouseVisible,
                        modifier = Modifier.weight(1f)
                    )
                    TrayIconChip(
                        icon = if (isMouseLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        label = if (isMouseLocked) "Locked" else "Unlocked",
                        active = isMouseLocked,
                        onClick = onToggleMouseLocked,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    TrayIconChip(
                        icon = Icons.Rounded.Security,
                        label = if (telemetry.isInLockTaskMode) "Secured" else "Security",
                        active = telemetry.isInLockTaskMode,
                        onClick = onOpenPermissions,
                        modifier = Modifier.weight(1f)
                    )
                    TrayIconChip(
                        icon = Icons.Rounded.PowerSettingsNew,
                        label = "Shut down",
                        active = false,
                        tintOverride = ShutdownRed,
                        onClick = onShutdownClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrayIconChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    tintOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val pal = LocalWin11Palette.current
    val fg = tintOverride ?: if (active) Color.Black else pal.textPrimary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (active && tintOverride == null) CyanAccent else pal.controlFill)
            .border(1.dp, pal.glassBorder, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = fg, maxLines = 1)
    }
}
