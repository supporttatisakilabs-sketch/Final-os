package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DesktopWindow
import com.example.model.DragPayload
import com.example.model.WindowSnapMode
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ShutdownRed
import com.example.ui.theme.WinBlue
import com.example.ui.theme.WinControlFill
import kotlin.math.roundToInt

@Composable
fun WindowEdgeSnapPreviewOverlay(
    snapMode: WindowSnapMode?,
    modifier: Modifier = Modifier
) {
    if (snapMode == null || snapMode == WindowSnapMode.FLOATING) return
    val accent = MaterialTheme.colorScheme.primary
    Box(modifier = modifier.fillMaxSize().padding(6.dp)) {
        val boxModifier = when (snapMode) {
            WindowSnapMode.MAXIMIZED -> Modifier.fillMaxSize()
            WindowSnapMode.SNAP_LEFT -> Modifier.fillMaxWidth(0.5f).fillMaxHeight().align(Alignment.CenterStart)
            WindowSnapMode.SNAP_RIGHT -> Modifier.fillMaxWidth(0.5f).fillMaxHeight().align(Alignment.CenterEnd)
            WindowSnapMode.TOP_LEFT -> Modifier.fillMaxWidth(0.5f).fillMaxHeight(0.5f).align(Alignment.TopStart)
            WindowSnapMode.TOP_RIGHT -> Modifier.fillMaxWidth(0.5f).fillMaxHeight(0.5f).align(Alignment.TopEnd)
            WindowSnapMode.BOTTOM_LEFT -> Modifier.fillMaxWidth(0.5f).fillMaxHeight(0.5f).align(Alignment.BottomStart)
            WindowSnapMode.BOTTOM_RIGHT -> Modifier.fillMaxWidth(0.5f).fillMaxHeight(0.5f).align(Alignment.BottomEnd)
            WindowSnapMode.FLOATING -> Modifier
        }
        Box(
            modifier = boxModifier
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(2.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
        )
    }
}

@Composable
fun MarqueeSelectionOverlay(
    marqueeRect: Rect?,
    workspaceBounds: Rect
) {
    if (marqueeRect == null) return
    val density = LocalDensity.current
    val leftPx = (marqueeRect.left - workspaceBounds.left).coerceAtLeast(0f)
    val topPx = (marqueeRect.top - workspaceBounds.top).coerceAtLeast(0f)
    val widthDp = with(density) { marqueeRect.width.coerceAtLeast(2f).toDp() }
    val heightDp = with(density) { marqueeRect.height.coerceAtLeast(2f).toDp() }

    Box(
        modifier = Modifier
            .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
            .width(widthDp)
            .height(heightDp)
            .background(WinBlue.copy(alpha = 0.24f))
            .border(1.dp, CyanAccent.copy(alpha = 0.90f))
    )
}

@Composable
fun Win11SnapLayoutsPopup(
    anchorRect: Rect,
    workspaceBounds: Rect,
    currentSnapMode: WindowSnapMode,
    onSelectSnapMode: (WindowSnapMode) -> Unit,
    onDismiss: () -> Unit
) {
    val density = LocalDensity.current
    val popupWpx = with(density) { 196.dp.toPx() }
    val rawLeft = anchorRect.right - workspaceBounds.left - popupWpx + 8f
    val rawTop = anchorRect.bottom - workspaceBounds.top + 6f
    val maxLeft = (workspaceBounds.width - popupWpx - 10f).coerceAtLeast(8f)
    val maxTop = (workspaceBounds.height - with(density) { 188.dp.toPx() }).coerceAtLeast(8f)

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = GlassElevated,
        modifier = Modifier
            .offset {
                IntOffset(
                    x = rawLeft.coerceIn(8f, maxLeft).roundToInt(),
                    y = rawTop.coerceIn(8f, maxTop).roundToInt()
                )
            }
            .width(196.dp)
            .shadow(12.dp, RoundedCornerShape(8.dp))
            .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            Text("Snap Layouts", style = MaterialTheme.typography.labelSmall, color = CoolGray)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                SnapTilePreview(
                    label = "Left 50%",
                    active = currentSnapMode == WindowSnapMode.SNAP_LEFT,
                    fillFractionStart = 0f,
                    fillFractionEnd = 0.5f,
                    onClick = {
                        onSelectSnapMode(WindowSnapMode.SNAP_LEFT)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                SnapTilePreview(
                    label = "Right 50%",
                    active = currentSnapMode == WindowSnapMode.SNAP_RIGHT,
                    fillFractionStart = 0.5f,
                    fillFractionEnd = 1f,
                    onClick = {
                        onSelectSnapMode(WindowSnapMode.SNAP_RIGHT)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                SnapTilePreview(
                    label = "Top L",
                    active = currentSnapMode == WindowSnapMode.TOP_LEFT,
                    fillFractionStart = 0f,
                    fillFractionEnd = 0.5f,
                    onClick = {
                        onSelectSnapMode(WindowSnapMode.TOP_LEFT)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                SnapTilePreview(
                    label = "Top R",
                    active = currentSnapMode == WindowSnapMode.TOP_RIGHT,
                    fillFractionStart = 0.5f,
                    fillFractionEnd = 1f,
                    onClick = {
                        onSelectSnapMode(WindowSnapMode.TOP_RIGHT)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                SnapTilePreview(
                    label = "Bot L",
                    active = currentSnapMode == WindowSnapMode.BOTTOM_LEFT,
                    fillFractionStart = 0f,
                    fillFractionEnd = 0.5f,
                    onClick = {
                        onSelectSnapMode(WindowSnapMode.BOTTOM_LEFT)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                SnapTilePreview(
                    label = "Bot R",
                    active = currentSnapMode == WindowSnapMode.BOTTOM_RIGHT,
                    fillFractionStart = 0.5f,
                    fillFractionEnd = 1f,
                    onClick = {
                        onSelectSnapMode(WindowSnapMode.BOTTOM_RIGHT)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                SnapTilePreview(
                    label = "Maximize",
                    active = currentSnapMode == WindowSnapMode.MAXIMIZED,
                    fillFractionStart = 0f,
                    fillFractionEnd = 1f,
                    onClick = {
                        onSelectSnapMode(WindowSnapMode.MAXIMIZED)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                SnapTilePreview(
                    label = "Floating",
                    active = currentSnapMode == WindowSnapMode.FLOATING,
                    fillFractionStart = 0.2f,
                    fillFractionEnd = 0.8f,
                    onClick = {
                        onSelectSnapMode(WindowSnapMode.FLOATING)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SnapTilePreview(
    label: String,
    active: Boolean,
    fillFractionStart: Float,
    fillFractionEnd: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (active) WinBlue.copy(alpha = 0.30f) else WinControlFill)
            .border(1.dp, if (active) CyanAccent else GlassBorder, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF1A1D22))
                .border(0.8.dp, GlassBorder, RoundedCornerShape(3.dp))
                .padding(2.dp)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (fillFractionStart > 0f) {
                    Spacer(modifier = Modifier.weight(fillFractionStart))
                }
                Box(
                    modifier = Modifier
                        .weight((fillFractionEnd - fillFractionStart).coerceAtLeast(0.1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (active) CyanAccent else CyanAccent.copy(alpha = 0.65f))
                )
                if (fillFractionEnd < 1f) {
                    Spacer(modifier = Modifier.weight(1f - fillFractionEnd))
                }
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = IceWhite, maxLines = 1)
    }
}

@Composable
fun Win11TaskbarLivePreviewPopup(
    window: DesktopWindow,
    anchorRect: Rect,
    workspaceBounds: Rect,
    onFocusOrRestore: () -> Unit,
    onClose: () -> Unit
) {
    val density = LocalDensity.current
    val cardWpx = with(density) { 188.dp.toPx() }
    val cardHpx = with(density) { 96.dp.toPx() }
    val centerX = (anchorRect.left + anchorRect.right) / 2f - workspaceBounds.left
    val rawLeft = centerX - cardWpx / 2f
    val maxLeft = (workspaceBounds.width - cardWpx - 8f).coerceAtLeast(8f)
    val topPx = (workspaceBounds.height - cardHpx - with(density) { 8.dp.toPx() }).coerceAtLeast(8f)

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = GlassElevated,
        modifier = Modifier
            .offset { IntOffset(rawLeft.coerceIn(8f, maxLeft).roundToInt(), topPx.roundToInt()) }
            .width(188.dp)
            .shadow(12.dp, RoundedCornerShape(8.dp))
            .border(1.dp, GlassBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onFocusOrRestore)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = appIconForType(window.appType),
                        contentDescription = window.title,
                        tint = appColorForType(window.appType),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = window.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = IceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Window", tint = ShutdownRed, modifier = Modifier.size(13.dp))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1B1F26))
                    .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
            ) {
                Text(
                    text = if (window.isMinimized) "Minimized • Click to restore" else "${window.snapMode.name} • Click to focus",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = CyanAccent
                )
            }
        }
    }
}

@Composable
fun CursorHoverTooltipOverlay(
    text: String,
    anchorRect: Rect,
    workspaceBounds: Rect
) {
    val density = LocalDensity.current
    val rawLeft = (anchorRect.left - workspaceBounds.left).coerceIn(8f, (workspaceBounds.width - with(density) { 180.dp.toPx() }).coerceAtLeast(8f))
    val rawTop = (anchorRect.top - workspaceBounds.top - with(density) { 30.dp.toPx() }).coerceAtLeast(8f)

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = Color(0xEE181B20),
        modifier = Modifier
            .offset { IntOffset(rawLeft.roundToInt(), rawTop.roundToInt()) }
            .border(1.dp, GlassBorder, RoundedCornerShape(4.dp))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = IceWhite,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun DragPayloadGhostPill(
    payload: DragPayload,
    cursorPosition: Offset,
    isOverDesktop: Boolean,
    hoveredDropFolderLabel: String?,
    workspaceBounds: Rect
) {
    val localX = (cursorPosition.x - workspaceBounds.left + 14f).coerceIn(4f, (workspaceBounds.width - 140f).coerceAtLeast(4f))
    val localY = (cursorPosition.y - workspaceBounds.top + 14f).coerceIn(4f, (workspaceBounds.height - 54f).coerceAtLeast(4f))

    val actionHint = when {
        hoveredDropFolderLabel != null -> "Drop into $hoveredDropFolderLabel"
        isOverDesktop && payload is DragPayload.FileOrFolder -> "Drop on Desktop (Copy / Move / Shortcut)"
        isOverDesktop && payload is DragPayload.InstalledApp -> "Pin to Desktop"
        isOverDesktop && payload is DragPayload.DesktopIconReorder -> "Move / Reorder Icon"
        else -> "Drag to Desktop or Folder"
    }

    val icon = when (payload) {
        is DragPayload.FileOrFolder -> if (payload.item.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile
        is DragPayload.PinnedFileShortcut -> if (payload.shortcut.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile
        is DragPayload.InstalledApp -> Icons.Rounded.Apps
        is DragPayload.BuiltInApp -> appIconForType(payload.appType)
        is DragPayload.DesktopIconReorder -> Icons.Rounded.OpenWith
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xEB1B212C),
        modifier = Modifier
            .offset { IntOffset(localX.roundToInt(), localY.roundToInt()) }
            .shadow(10.dp, RoundedCornerShape(8.dp))
            .border(1.2.dp, CyanAccent, RoundedCornerShape(8.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Icon(icon, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
            Column {
                Text(
                    text = payload.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = IceWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = actionHint,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = if (isOverDesktop || hoveredDropFolderLabel != null) EmeraldSuccess else CyanAccent,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun RepositionMouseBanner(
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xF015241D),
        modifier = modifier
            .padding(top = 12.dp)
            .shadow(12.dp, RoundedCornerShape(8.dp))
            .border(1.5.dp, EmeraldSuccess, RoundedCornerShape(8.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Rounded.OpenWith, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
            Column {
                Text("Reposition Mouse Mode", style = MaterialTheme.typography.labelMedium, color = IceWhite, fontWeight = FontWeight.SemiBold)
                Text("Drag mouse anywhere (or use bottom grip when unlocked)", style = MaterialTheme.typography.labelSmall, color = CoolGray)
            }
            Win11FluentButton(
                text = "Done",
                icon = Icons.Rounded.Check,
                isPrimary = true,
                onClick = onDone
            )
        }
    }
}

@Composable
fun DesktopDropChoiceDialog(
    payload: DragPayload,
    targetFolderName: String?,
    onCopyHere: () -> Unit,
    onMoveHere: () -> Unit,
    onCreateShortcut: () -> Unit,
    onCancel: () -> Unit
) {
    val targetTitle = targetFolderName ?: "Desktop"
    OsInWindowDialog(
        onDismissRequest = onCancel,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Drop onto $targetTitle", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Choose how to place '${payload.label}' in $targetTitle:",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoolGray
                )
                HorizontalDivider(color = GlassBorder)
                Win11FluentButton(
                    text = "Copy here",
                    icon = Icons.Rounded.ContentCopy,
                    isPrimary = true,
                    onClick = onCopyHere,
                    modifier = Modifier.fillMaxWidth()
                )
                Win11FluentButton(
                    text = "Move here",
                    icon = Icons.Rounded.DriveFileMove,
                    isPrimary = false,
                    onClick = onMoveHere,
                    modifier = Modifier.fillMaxWidth()
                )
                if (targetFolderName == null && payload is DragPayload.FileOrFolder) {
                    Win11FluentButton(
                        text = "Create shortcut on Desktop",
                        icon = Icons.Rounded.PushPin,
                        isPrimary = false,
                        onClick = onCreateShortcut,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Cancel") }
        }
    )
}
