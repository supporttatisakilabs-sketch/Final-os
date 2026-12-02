package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DesktopWindow
import com.example.model.RightClickTarget
import com.example.model.WindowSnapMode
import com.example.system.VirtualMouseController
import com.example.ui.theme.LocalWin11Palette
import com.example.ui.theme.ShutdownRed

@Composable
fun DesktopWindowFrame(
    window: DesktopWindow,
    isFocused: Boolean,
    workspaceWidthDp: Float,
    workspaceHeightDp: Float,
    mouseController: VirtualMouseController? = null,
    onFocus: () -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onSnapMode: (WindowSnapMode) -> Unit,
    onClose: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onResizeEdge: ((dxDp: Float, dyDp: Float, dwDp: Float, dhDp: Float) -> Unit)? = null,
    content: @Composable () -> Unit
) {
    DisposableEffect(window.id, window.isMinimized) {
        onDispose {
            mouseController?.unregisterWindowRegion(window.id)
        }
    }

    if (window.isMinimized) return

    val pal = LocalWin11Palette.current
    val density = LocalDensity.current
    var showSnapMenu by remember { mutableStateOf(false) }
    var snapBtnBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    var isDirectDraggingOrResizing by remember { mutableStateOf(false) }

    val clampedFloatingW = window.widthDp.coerceAtMost(workspaceWidthDp)
    val clampedFloatingH = window.heightDp.coerceAtMost(workspaceHeightDp.coerceAtLeast(120f))
    val clampedFloatingX = window.xDp.coerceIn(0f, (workspaceWidthDp - clampedFloatingW).coerceAtLeast(0f))
    val clampedFloatingY = window.yDp.coerceIn(0f, (workspaceHeightDp - clampedFloatingH).coerceAtLeast(0f))

    val safeWsH = workspaceHeightDp.coerceAtLeast(120f)
    val (targetX, targetY, targetW, targetH) = when (window.snapMode) {
        WindowSnapMode.MAXIMIZED -> listOf(0f, 0f, workspaceWidthDp, safeWsH)
        WindowSnapMode.SNAP_LEFT -> listOf(0f, 0f, workspaceWidthDp / 2f, safeWsH)
        WindowSnapMode.SNAP_RIGHT -> listOf(workspaceWidthDp / 2f, 0f, workspaceWidthDp / 2f, safeWsH)
        WindowSnapMode.TOP_LEFT -> listOf(0f, 0f, workspaceWidthDp / 2f, safeWsH / 2f)
        WindowSnapMode.TOP_RIGHT -> listOf(workspaceWidthDp / 2f, 0f, workspaceWidthDp / 2f, safeWsH / 2f)
        WindowSnapMode.BOTTOM_LEFT -> listOf(0f, safeWsH / 2f, workspaceWidthDp / 2f, safeWsH / 2f)
        WindowSnapMode.BOTTOM_RIGHT -> listOf(workspaceWidthDp / 2f, safeWsH / 2f, workspaceWidthDp / 2f, safeWsH / 2f)
        WindowSnapMode.FLOATING -> listOf(
            clampedFloatingX,
            clampedFloatingY,
            clampedFloatingW,
            clampedFloatingH
        )
    }

    val snapSpring = spring<Float>(
        stiffness = Spring.StiffnessMediumLow,
        dampingRatio = Spring.DampingRatioNoBouncy
    )
    val animX by animateFloatAsState(targetValue = targetX, animationSpec = snapSpring, label = "win_x_${window.id}")
    val animY by animateFloatAsState(targetValue = targetY, animationSpec = snapSpring, label = "win_y_${window.id}")
    val animW by animateFloatAsState(targetValue = targetW, animationSpec = snapSpring, label = "win_w_${window.id}")
    val animH by animateFloatAsState(targetValue = targetH, animationSpec = snapSpring, label = "win_h_${window.id}")

    val effectiveX = if (isDirectDraggingOrResizing && window.snapMode == WindowSnapMode.FLOATING) targetX else animX
    val effectiveY = if (isDirectDraggingOrResizing && window.snapMode == WindowSnapMode.FLOATING) targetY else animY
    val effectiveW = if (isDirectDraggingOrResizing && window.snapMode == WindowSnapMode.FLOATING) targetW else animW
    val effectiveH = if (isDirectDraggingOrResizing && window.snapMode == WindowSnapMode.FLOATING) targetH else animH

    val cornerShape = if (window.snapMode == WindowSnapMode.FLOATING) {
        RoundedCornerShape(8.dp)
    } else {
        RoundedCornerShape(0.dp)
    }
    val borderColor = if (isFocused) pal.glassBorderActive else pal.glassBorder
    val titleBarColor = if (isFocused) pal.titleBarFocused else pal.titleBarUnfocused

    val handleEdgeResize: (Float, Float, Float, Float) -> Unit = { dx, dy, dw, dh ->
        if (onResizeEdge != null) {
            onResizeEdge(dx, dy, dw, dh)
        } else {
            onResize(dw, dh)
        }
    }

    Surface(
        shape = cornerShape,
        color = pal.glassSurface,
        modifier = Modifier
            .offset(x = effectiveX.dp, y = effectiveY.dp)
            .width(effectiveW.dp)
            .height(effectiveH.dp)
            .shadow(if (isFocused) 20.dp else 8.dp, cornerShape)
            .border(if (isFocused) 1.dp else 0.7.dp, borderColor, cornerShape)
            .onGloballyPositioned { coords ->
                mouseController?.registerWindowRegion(
                    zIndex = window.zIndex,
                    rect = coords.boundsInRoot(),
                    target = RightClickTarget.WindowFrame(window.id, window.appType, window.title)
                )
            }
            .pointerInput(window.id) {
                detectTapGestures(onPress = { onFocus() })
            }
            .testTag("window_${window.appType.name.lowercase()}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Windows 11 Pro Mica Title Bar (Drag to move + Edge Snap, Double-Click to Maximize/Restore)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .background(titleBarColor)
                        .pointerInput(window.id) {
                            detectTapGestures(
                                onPress = { onFocus() },
                                onDoubleTap = { onToggleMaximize() }
                            )
                        }
                        .pointerInput(window.id, window.snapMode, workspaceWidthDp) {
                            detectDragGestures(
                                onDragStart = {
                                    isDirectDraggingOrResizing = true
                                    onFocus()
                                    if (window.snapMode != WindowSnapMode.FLOATING) {
                                        onSnapMode(WindowSnapMode.FLOATING)
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dx = with(density) { dragAmount.x.toDp().value }
                                    val dy = with(density) { dragAmount.y.toDp().value }
                                    onMove(dx, dy)

                                    val cursorX = mouseController?.cursorPosition?.x
                                    val cursorY = mouseController?.cursorPosition?.y
                                    val wsPx = with(density) { workspaceWidthDp.dp.toPx() }
                                    val wsHPx = with(density) { workspaceHeightDp.dp.toPx() }
                                    val cornerPx = with(density) { 28.dp.toPx() }
                                    val edgePx = with(density) { 16.dp.toPx() }
                                    val edgePreview = if (cursorX != null && cursorY != null) {
                                        when {
                                            cursorX <= cornerPx && cursorY <= cornerPx -> WindowSnapMode.TOP_LEFT
                                            cursorX >= wsPx - cornerPx && cursorY <= cornerPx -> WindowSnapMode.TOP_RIGHT
                                            cursorX <= cornerPx && cursorY >= wsHPx - cornerPx -> WindowSnapMode.BOTTOM_LEFT
                                            cursorX >= wsPx - cornerPx && cursorY >= wsHPx - cornerPx -> WindowSnapMode.BOTTOM_RIGHT
                                            cursorY <= edgePx -> WindowSnapMode.MAXIMIZED
                                            cursorX <= edgePx -> WindowSnapMode.SNAP_LEFT
                                            cursorX >= wsPx - edgePx -> WindowSnapMode.SNAP_RIGHT
                                            else -> null
                                        }
                                    } else null
                                    mouseController?.windowEdgeSnapPreview = edgePreview
                                },
                                onDragEnd = {
                                    isDirectDraggingOrResizing = false
                                    val snap = mouseController?.windowEdgeSnapPreview
                                    mouseController?.windowEdgeSnapPreview = null
                                    if (snap != null) {
                                        onSnapMode(snap)
                                    }
                                },
                                onDragCancel = {
                                    isDirectDraggingOrResizing = false
                                    mouseController?.windowEdgeSnapPreview = null
                                }
                            )
                        }
                        .padding(start = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = appIconForType(window.appType),
                            contentDescription = null,
                            tint = appColorForType(window.appType),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = window.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = pal.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Win11 Right-Aligned Title Bar Controls: Snap | Min | Max (Hover for Snap Layouts!) | Close
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            Win11CaptionButton(
                                icon = Icons.Rounded.ViewColumn,
                                contentDescription = "Snap Layout",
                                tint = pal.textSecondary,
                                hoverBg = pal.controlFill.copy(alpha = 0.55f),
                                testTag = "win_snap_${window.id}",
                                onBoundsChanged = { snapBtnBounds = it },
                                onClick = { showSnapMenu = true }
                            )
                            OsInWindowDropdownMenu(
                                expanded = showSnapMenu,
                                onDismissRequest = { showSnapMenu = false },
                                anchorBoundsInRoot = snapBtnBounds
                            ) {
                                OsMenuItem(
                                    text = { Text("Snap Left (50%)") },
                                    onClick = {
                                        showSnapMenu = false
                                        onSnapMode(WindowSnapMode.SNAP_LEFT)
                                    }
                                )
                                OsMenuItem(
                                    text = { Text("Snap Right (50%)") },
                                    onClick = {
                                        showSnapMenu = false
                                        onSnapMode(WindowSnapMode.SNAP_RIGHT)
                                    }
                                )
                                OsMenuItem(
                                    text = { Text("Top Left (25%)") },
                                    onClick = {
                                        showSnapMenu = false
                                        onSnapMode(WindowSnapMode.TOP_LEFT)
                                    }
                                )
                                OsMenuItem(
                                    text = { Text("Top Right (25%)") },
                                    onClick = {
                                        showSnapMenu = false
                                        onSnapMode(WindowSnapMode.TOP_RIGHT)
                                    }
                                )
                                OsMenuItem(
                                    text = { Text("Bottom Left (25%)") },
                                    onClick = {
                                        showSnapMenu = false
                                        onSnapMode(WindowSnapMode.BOTTOM_LEFT)
                                    }
                                )
                                OsMenuItem(
                                    text = { Text("Bottom Right (25%)") },
                                    onClick = {
                                        showSnapMenu = false
                                        onSnapMode(WindowSnapMode.BOTTOM_RIGHT)
                                    }
                                )
                                OsMenuItem(
                                    text = { Text("Maximize") },
                                    onClick = {
                                        showSnapMenu = false
                                        onSnapMode(WindowSnapMode.MAXIMIZED)
                                    }
                                )
                                OsMenuItem(
                                    text = { Text("Floating Window") },
                                    onClick = {
                                        showSnapMenu = false
                                        onSnapMode(WindowSnapMode.FLOATING)
                                    }
                                )
                            }
                        }

                        Win11CaptionButton(
                            icon = Icons.Rounded.Minimize,
                            contentDescription = "Minimize",
                            tint = pal.textPrimary,
                            hoverBg = Color.Transparent,
                            testTag = "win_min_${window.id}",
                            onClick = onMinimize
                        )
                        Win11CaptionButton(
                            icon = if (window.isMaximized) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                            contentDescription = if (window.isMaximized) "Restore" else "Maximize",
                            tint = pal.textPrimary,
                            hoverBg = Color.Transparent,
                            testTag = "win_max_${window.id}",
                            onBoundsChanged = { rect ->
                                mouseController?.registerMaximizeButtonRegion(window.id, rect)
                            },
                            onClick = {
                                mouseController?.clearMaximizeHover()
                                onToggleMaximize()
                            }
                        )
                        Win11CaptionButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Close Window",
                            tint = Color.White,
                            hoverBg = ShutdownRed.copy(alpha = 0.85f),
                            testTag = "win_close_${window.id}",
                            onClick = onClose
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(pal.glassBorder)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    content()
                }
            }

            if (window.snapMode == WindowSnapMode.FLOATING) {
                // Top Edge Resize Strip
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .height(6.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .onGloballyPositioned { coords ->
                            mouseController?.registerResizeRegion("${window.id}_top", coords.boundsInRoot())
                        }
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = {
                                    isDirectDraggingOrResizing = true
                                    onFocus()
                                },
                                onDragEnd = { isDirectDraggingOrResizing = false },
                                onDragCancel = { isDirectDraggingOrResizing = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dy = with(density) { dragAmount.y.toDp().value }
                                    handleEdgeResize(0f, dy, 0f, -dy)
                                }
                            )
                        }
                )

                // Left Edge Resize Strip
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(8.dp)
                        .fillMaxHeight()
                        .padding(top = 36.dp, bottom = 18.dp)
                        .onGloballyPositioned { coords ->
                            mouseController?.registerResizeRegion("${window.id}_left", coords.boundsInRoot())
                        }
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = {
                                    isDirectDraggingOrResizing = true
                                    onFocus()
                                },
                                onDragEnd = { isDirectDraggingOrResizing = false },
                                onDragCancel = { isDirectDraggingOrResizing = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dx = with(density) { dragAmount.x.toDp().value }
                                    handleEdgeResize(dx, 0f, -dx, 0f)
                                }
                            )
                        }
                )

                // Right Edge Resize Strip
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(8.dp)
                        .fillMaxHeight()
                        .padding(top = 36.dp, bottom = 24.dp)
                        .onGloballyPositioned { coords ->
                            mouseController?.registerResizeRegion("${window.id}_right", coords.boundsInRoot())
                        }
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = {
                                    isDirectDraggingOrResizing = true
                                    onFocus()
                                },
                                onDragEnd = { isDirectDraggingOrResizing = false },
                                onDragCancel = { isDirectDraggingOrResizing = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dw = with(density) { dragAmount.x.toDp().value }
                                    handleEdgeResize(0f, 0f, dw, 0f)
                                }
                            )
                        }
                )

                // Bottom Edge Resize Strip
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .height(8.dp)
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 24.dp)
                        .onGloballyPositioned { coords ->
                            mouseController?.registerResizeRegion("${window.id}_bottom", coords.boundsInRoot())
                        }
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = {
                                    isDirectDraggingOrResizing = true
                                    onFocus()
                                },
                                onDragEnd = { isDirectDraggingOrResizing = false },
                                onDragCancel = { isDirectDraggingOrResizing = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dh = with(density) { dragAmount.y.toDp().value }
                                    handleEdgeResize(0f, 0f, 0f, dh)
                                }
                            )
                        }
                )

                // Top-Left Corner Resize Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(16.dp)
                        .onGloballyPositioned { coords ->
                            mouseController?.registerResizeRegion("${window.id}_tl", coords.boundsInRoot())
                        }
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = {
                                    isDirectDraggingOrResizing = true
                                    onFocus()
                                },
                                onDragEnd = { isDirectDraggingOrResizing = false },
                                onDragCancel = { isDirectDraggingOrResizing = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dx = with(density) { dragAmount.x.toDp().value }
                                    val dy = with(density) { dragAmount.y.toDp().value }
                                    handleEdgeResize(dx, dy, -dx, -dy)
                                }
                            )
                        }
                )

                // Top-Right Corner Resize Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .onGloballyPositioned { coords ->
                            mouseController?.registerResizeRegion("${window.id}_tr", coords.boundsInRoot())
                        }
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = {
                                    isDirectDraggingOrResizing = true
                                    onFocus()
                                },
                                onDragEnd = { isDirectDraggingOrResizing = false },
                                onDragCancel = { isDirectDraggingOrResizing = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dw = with(density) { dragAmount.x.toDp().value }
                                    val dy = with(density) { dragAmount.y.toDp().value }
                                    handleEdgeResize(0f, dy, dw, -dy)
                                }
                            )
                        }
                )

                // Bottom-Left Corner Resize Handle
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .size(18.dp)
                        .onGloballyPositioned { coords ->
                            mouseController?.registerResizeRegion("${window.id}_bl", coords.boundsInRoot())
                        }
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = {
                                    isDirectDraggingOrResizing = true
                                    onFocus()
                                },
                                onDragEnd = { isDirectDraggingOrResizing = false },
                                onDragCancel = { isDirectDraggingOrResizing = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dx = with(density) { dragAmount.x.toDp().value }
                                    val dh = with(density) { dragAmount.y.toDp().value }
                                    handleEdgeResize(dx, 0f, -dx, dh)
                                }
                            )
                        }
                )

                // Bottom-Right Corner Resize Handle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(24.dp)
                        .onGloballyPositioned { coords ->
                            mouseController?.registerResizeRegion(window.id, coords.boundsInRoot())
                        }
                        .pointerInput(window.id) {
                            detectDragGestures(
                                onDragStart = {
                                    isDirectDraggingOrResizing = true
                                    onFocus()
                                },
                                onDragEnd = { isDirectDraggingOrResizing = false },
                                onDragCancel = { isDirectDraggingOrResizing = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dw = with(density) { dragAmount.x.toDp().value }
                                    val dh = with(density) { dragAmount.y.toDp().value }
                                    handleEdgeResize(0f, 0f, dw, dh)
                                }
                            )
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = "Resize window",
                        tint = pal.accent.copy(alpha = 0.55f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Win11CaptionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    hoverBg: Color,
    testTag: String,
    onBoundsChanged: ((androidx.compose.ui.geometry.Rect) -> Unit)? = null,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(38.dp)
            .height(36.dp)
            .background(hoverBg)
            .then(
                if (onBoundsChanged != null) {
                    Modifier.onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) }
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
    }
}
