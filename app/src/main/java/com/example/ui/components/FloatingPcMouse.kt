package com.example.ui.components

import android.os.SystemClock
import android.view.View
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.system.VirtualMouseController
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt

private fun buildErgonomicMousePath(width: Float, height: Float, inset: Float = 0f): Path {
    val w = (width - inset * 2f).coerceAtLeast(10f)
    val h = (height - inset * 2f).coerceAtLeast(10f)
    val ox = inset
    val oy = inset

    return Path().apply {
        // Crown nose center-top
        moveTo(ox + w * 0.50f, oy + h * 0.005f)
        // Right front shoulder curve
        cubicTo(
            ox + w * 0.80f, oy + h * 0.005f,
            ox + w * 0.96f, oy + h * 0.11f,
            ox + w * 0.975f, oy + h * 0.28f
        )
        // Right ergonomic waist pinch -> broad palm swell
        cubicTo(
            ox + w * 0.99f, oy + h * 0.43f,
            ox + w * 0.92f, oy + h * 0.54f,
            ox + w * 0.945f, oy + h * 0.68f
        )
        // Right palm heel down to rounded tail
        cubicTo(
            ox + w * 0.975f, oy + h * 0.84f,
            ox + w * 0.84f, oy + h * 0.995f,
            ox + w * 0.50f, oy + h * 0.995f
        )
        // Left palm heel up to waist
        cubicTo(
            ox + w * 0.16f, oy + h * 0.995f,
            ox + w * 0.025f, oy + h * 0.84f,
            ox + w * 0.055f, oy + h * 0.68f
        )
        // Left ergonomic waist -> upper left shoulder
        cubicTo(
            ox + w * 0.08f, oy + h * 0.54f,
            ox + w * 0.01f, oy + h * 0.43f,
            ox + w * 0.025f, oy + h * 0.28f
        )
        // Left front nose curve back to crown
        cubicTo(
            ox + w * 0.04f, oy + h * 0.11f,
            ox + w * 0.20f, oy + h * 0.005f,
            ox + w * 0.50f, oy + h * 0.005f
        )
        close()
    }
}

private val ErgonomicMouseShape: Shape = GenericShape { size, _ ->
    addPath(buildErgonomicMousePath(size.width, size.height, inset = 0f))
}

@Composable
fun FloatingPcMouse(
    mouseController: VirtualMouseController,
    workspaceWidthDp: Float,
    workspaceHeightDp: Float,
    scale: Float,
    xFraction: Float,
    yFraction: Float,
    isLocked: Boolean,
    isRepositionMode: Boolean,
    sensitivity: Float,
    enhancePointerPrecision: Boolean = true,
    scrollInactiveWindows: Boolean = true,
    swapButtons: Boolean = false,
    isImeOpen: Boolean = false,
    onPositionChanged: (xFraction: Float, yFraction: Float) -> Unit,
    onExitRepositionMode: () -> Unit,
    onToggleLock: () -> Unit,
    onRightClickAction: () -> Unit,
    onAdjustVolume: (deltaSteps: Int) -> Unit,
    targetView: View? = LocalView.current,
    modifier: Modifier = Modifier
) {
    val dispatchTargetView = targetView ?: LocalView.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current

    val baseScale = scale.coerceIn(0.65f, 1.65f)
    val maxScaleForHeight = ((workspaceHeightDp - 16f) / 168f).coerceIn(0.58f, baseScale)
    val clampedScale = if (isImeOpen) maxScaleForHeight else baseScale

    val mouseWidthDp = 104f * clampedScale
    val mouseHeightDp = 168f * clampedScale
    val edgeMarginDp = 10f

    val wsWidthPx = with(density) { workspaceWidthDp.dp.toPx() }
    val wsHeightPx = with(density) { workspaceHeightDp.dp.toPx() }
    val mouseWidthPx = with(density) { mouseWidthDp.dp.toPx() }
    val mouseHeightPx = with(density) { mouseHeightDp.dp.toPx() }
    val marginPx = with(density) { edgeMarginDp.dp.toPx() }

    val maxLeftPx = (wsWidthPx - mouseWidthPx - marginPx).coerceAtLeast(marginPx)
    val maxTopPx = (wsHeightPx - mouseHeightPx - marginPx).coerceAtLeast(marginPx)
    val availW = (maxLeftPx - marginPx).coerceAtLeast(1f)
    val availH = (maxTopPx - marginPx).coerceAtLeast(1f)

    val targetXpx = (marginPx + xFraction.coerceIn(0f, 1f) * availW).coerceIn(marginPx, maxLeftPx)
    val targetYpx = if (isImeOpen) {
        (maxTopPx - marginPx * 0.5f).coerceIn(marginPx, maxTopPx)
    } else {
        (marginPx + yFraction.coerceIn(0f, 1f) * availH).coerceIn(marginPx, maxTopPx)
    }

    var isMovingByGrip by remember { mutableStateOf(false) }
    var dragXpx by remember(targetXpx, isRepositionMode) { mutableFloatStateOf(targetXpx) }
    var dragYpx by remember(targetYpx, isRepositionMode) { mutableFloatStateOf(targetYpx) }

    val animatedXpx by animateFloatAsState(
        targetValue = if (isRepositionMode || isMovingByGrip) dragXpx else targetXpx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ergo_mouse_x"
    )
    val animatedYpx by animateFloatAsState(
        targetValue = if (isRepositionMode || isMovingByGrip) dragYpx else targetYpx,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ergo_mouse_y"
    )

    var wheelRibPhase by remember { mutableFloatStateOf(0f) }
    var lastSensorTapUpMs by remember { mutableLongStateOf(0L) }
    var doneBadgeBounds by remember { mutableStateOf(Rect.Zero) }
    var moveGripBounds by remember { mutableStateOf(Rect.Zero) }

    val leftActsAsRight = swapButtons
    val rightActsAsLeft = swapButtons
    val leftPaddleActive = (!leftActsAsRight && mouseController.isLeftButtonHeld) ||
        (leftActsAsRight && mouseController.isRightButtonHeld)
    val rightPaddleActive = (!rightActsAsLeft && mouseController.isRightButtonHeld) ||
        (rightActsAsLeft && mouseController.isLeftButtonHeld)
    val middleWheelPressed = mouseController.isMiddleButtonHeld

    val leftDepress by animateFloatAsState(
        targetValue = if (leftPaddleActive) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "left_paddle_depress"
    )
    val rightDepress by animateFloatAsState(
        targetValue = if (rightPaddleActive) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "right_paddle_depress"
    )
    val wheelDepress by animateFloatAsState(
        targetValue = if (middleWheelPressed) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "wheel_depress"
    )

    val isOverVolume by remember {
        derivedStateOf { mouseController.isCursorOverVolumeZone() }
    }
    val isActiveGlow by remember {
        derivedStateOf {
            mouseController.isLeftButtonHeld ||
                mouseController.isRightButtonHeld ||
                mouseController.isMiddleButtonHeld ||
                mouseController.isDragActive ||
                mouseController.activeDragPayload != null ||
                mouseController.isAutoScrollMode
        }
    }

    val ledRimColor = when {
        isRepositionMode || isMovingByGrip -> EmeraldSuccess
        isActiveGlow -> CyanAccent
        isLocked -> AmberWarning.copy(alpha = 0.85f)
        else -> CyanAccent.copy(alpha = 0.56f)
    }

    Box(
        modifier = modifier
            .offset {
                val effX = if (isRepositionMode || isMovingByGrip) dragXpx else animatedXpx
                val effY = if (isRepositionMode || isMovingByGrip) dragYpx else animatedYpx
                IntOffset(
                    x = effX.coerceIn(marginPx, maxLeftPx).roundToInt(),
                    y = effY.coerceIn(marginPx, maxTopPx).roundToInt()
                )
            }
            .width(mouseWidthDp.dp)
            .height(mouseHeightDp.dp)
            .shadow(
                elevation = if (isActiveGlow || isMovingByGrip) 22.dp else 14.dp,
                shape = ErgonomicMouseShape,
                ambientColor = ledRimColor.copy(alpha = 0.45f),
                spotColor = ledRimColor.copy(alpha = 0.45f)
            )
            .clip(ErgonomicMouseShape)
            .onGloballyPositioned { coords ->
                mouseController.updateTrackpadBounds(coords.boundsInRoot())
            }
            // Reposition mode: drag anywhere on the mouse chassis except the Done button
            .pointerInput(isRepositionMode, maxLeftPx, maxTopPx, availW, availH) {
                if (!isRepositionMode) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (doneBadgeBounds.contains(down.position)) {
                        return@awaitEachGesture
                    }
                    down.consume()
                    dragXpx = animatedXpx
                    dragYpx = animatedYpx
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null) {
                                if (event.changes.none { it.pressed }) break else continue
                            }
                            if (!change.pressed) break
                            val delta = change.positionChange()
                            if (delta != Offset.Zero) {
                                dragXpx = (dragXpx + delta.x).coerceIn(marginPx, maxLeftPx)
                                dragYpx = (dragYpx + delta.y).coerceIn(marginPx, maxTopPx)
                                change.consume()
                            }
                        }
                    } finally {
                        val nextXFrac = ((dragXpx - marginPx) / availW).coerceIn(0f, 1f)
                        val nextYFrac = ((dragYpx - marginPx) / availH).coerceIn(0f, 1f)
                        onPositionChanged(nextXFrac, nextYFrac)
                    }
                }
            }
            .testTag("floating_pc_mouse")
    ) {
        // Matte Dark Metallic Ergonomic Chassis + Subtle Cyan LED Rim + Split Paddles Art
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Base Anodized Matte Dark Graphite Body
            drawPath(
                path = buildErgonomicMousePath(w, h, 0f),
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF282C34),
                        Color(0xFF1D2027),
                        Color(0xFF13151A),
                        Color(0xFF0C0D11)
                    )
                )
            )

            // Subtle overhead studio highlight across upper palm arch
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.42f),
                    radius = w * 0.60f
                ),
                topLeft = Offset(w * 0.08f, h * 0.14f),
                size = Size(w * 0.84f, h * 0.58f)
            )

            // 2. Sculpted Left & Right Click Paddle Press Shading
            val deckBottomY = h * 0.405f
            val channelHalfW = w * 0.135f
            val centerX = w * 0.50f

            // Left Paddle metallic contour
            val leftPaddlePath = Path().apply {
                moveTo(centerX - channelHalfW, h * 0.018f)
                lineTo(centerX - channelHalfW, deckBottomY)
                quadraticTo(w * 0.25f, deckBottomY + h * 0.024f, w * 0.03f, deckBottomY - h * 0.015f)
                cubicTo(w * 0.02f, h * 0.24f, w * 0.06f, h * 0.09f, w * 0.34f, h * 0.015f)
                close()
            }
            drawPath(
                path = leftPaddlePath,
                brush = Brush.verticalGradient(
                    colors = if (leftPaddleActive) {
                        listOf(
                            CyanAccent.copy(alpha = 0.24f * leftDepress),
                            Color(0xFF141820)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.055f),
                            Color.White.copy(alpha = 0.01f)
                        )
                    }
                )
            )

            // Right Paddle metallic contour
            val rightPaddlePath = Path().apply {
                moveTo(centerX + channelHalfW, h * 0.018f)
                lineTo(w * 0.66f, h * 0.015f)
                cubicTo(w * 0.94f, h * 0.09f, w * 0.98f, h * 0.24f, w * 0.97f, deckBottomY - h * 0.015f)
                quadraticTo(w * 0.75f, deckBottomY + h * 0.024f, centerX + channelHalfW, deckBottomY)
                close()
            }
            drawPath(
                path = rightPaddlePath,
                brush = Brush.verticalGradient(
                    colors = if (rightPaddleActive) {
                        listOf(
                            CyanAccent.copy(alpha = 0.24f * rightDepress),
                            Color(0xFF141820)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.055f),
                            Color.White.copy(alpha = 0.01f)
                        )
                    }
                )
            )

            // Precision recessed horizontal deck seam separating paddles from sensor palm deck
            drawPath(
                path = Path().apply {
                    moveTo(w * 0.035f, deckBottomY - h * 0.012f)
                    quadraticTo(w * 0.26f, deckBottomY + h * 0.026f, centerX - channelHalfW, deckBottomY)
                    moveTo(centerX + channelHalfW, deckBottomY)
                    quadraticTo(w * 0.74f, deckBottomY + h * 0.026f, w * 0.965f, deckBottomY - h * 0.012f)
                },
                color = Color.Black.copy(alpha = 0.68f),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = Path().apply {
                    moveTo(w * 0.045f, deckBottomY - h * 0.005f)
                    quadraticTo(w * 0.26f, deckBottomY + h * 0.031f, centerX - channelHalfW, deckBottomY + 1.5f)
                    moveTo(centerX + channelHalfW, deckBottomY + 1.5f)
                    quadraticTo(w * 0.74f, deckBottomY + h * 0.031f, w * 0.955f, deckBottomY - h * 0.005f)
                },
                color = Color.White.copy(alpha = 0.08f),
                style = Stroke(width = 0.8.dp.toPx(), cap = StrokeCap.Round)
            )

            // Recessed center scroll wheel well housing
            val wellTop = h * 0.05f
            val wellBottom = h * 0.39f
            drawRoundRect(
                color = Color(0xFF090B0E),
                topLeft = Offset(centerX - channelHalfW, wellTop),
                size = Size(channelHalfW * 2f, wellBottom - wellTop),
                cornerRadius = CornerRadius(channelHalfW, channelHalfW)
            )
            drawRoundRect(
                color = if (isActiveGlow || isOverVolume) CyanAccent.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.12f),
                topLeft = Offset(centerX - channelHalfW, wellTop),
                size = Size(channelHalfW * 2f, wellBottom - wellTop),
                cornerRadius = CornerRadius(channelHalfW, channelHalfW),
                style = Stroke(width = 1.dp.toPx())
            )

            // Subtle cyan LED micro-lines on left/right paddle crown edges when depressed
            if (leftDepress > 0.02f) {
                drawLine(
                    color = CyanAccent.copy(alpha = 0.85f * leftDepress),
                    start = Offset(w * 0.17f, h * 0.10f),
                    end = Offset(w * 0.29f, h * 0.055f),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            if (rightDepress > 0.02f) {
                drawLine(
                    color = CyanAccent.copy(alpha = 0.85f * rightDepress),
                    start = Offset(w * 0.83f, h * 0.10f),
                    end = Offset(w * 0.71f, h * 0.055f),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // 3. Satin Matte Optical Sensor Palm Deck Micro-Texture + Sensor Ring
            val sensorCenterY = h * 0.65f
            val dotCols = 5
            val dotRows = 4
            for (r in 0 until dotRows) {
                for (c in 0 until dotCols) {
                    val dx = w * (0.28f + c * 0.11f)
                    val dy = h * (0.50f + r * 0.085f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.045f),
                        radius = 1.dp.toPx(),
                        center = Offset(dx, dy)
                    )
                }
            }

            // Laser-etched optical sensor emblem on palm arch
            drawCircle(
                color = if (isActiveGlow) CyanAccent.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.09f),
                radius = w * 0.19f,
                center = Offset(centerX, sensorCenterY),
                style = Stroke(width = 0.9.dp.toPx())
            )
            drawCircle(
                color = if (isActiveGlow) CyanAccent else CyanAccent.copy(alpha = 0.55f),
                radius = 2.4.dp.toPx(),
                center = Offset(centerX, h * 0.835f)
            )
            drawCircle(
                color = CyanAccent.copy(alpha = if (isActiveGlow) 0.28f else 0.12f),
                radius = 6.dp.toPx(),
                center = Offset(centerX, h * 0.835f)
            )

            // Tiny spine lock status LED dot (amber when position locked)
            if (isLocked) {
                drawCircle(
                    color = AmberWarning,
                    radius = 2.2.dp.toPx(),
                    center = Offset(centerX, h * 0.44f)
                )
            }

            // 4. Subtle Cyan LED Perimeter Rim (outer soft bloom + crisp inner rim filament)
            val outerGlowPath = buildErgonomicMousePath(w, h, inset = 1.8.dp.toPx())
            drawPath(
                path = outerGlowPath,
                color = ledRimColor.copy(alpha = if (isActiveGlow || isRepositionMode) 0.42f else 0.20f),
                style = Stroke(width = 3.2.dp.toPx())
            )
            drawPath(
                path = buildErgonomicMousePath(w, h, inset = 1.2.dp.toPx()),
                color = ledRimColor.copy(alpha = if (isActiveGlow || isRepositionMode) 0.92f else 0.62f),
                style = Stroke(width = 1.15.dp.toPx())
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Split Deck: Left Paddle | Central 3D Knurled Scroll Wheel | Right Paddle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.41f)
            ) {
                // Left Ergonomic Click Paddle
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationY = leftDepress * 2.2f
                            scaleX = 1f - leftDepress * 0.015f
                            scaleY = 1f - leftDepress * 0.015f
                        }
                        .pointerInput(dispatchTargetView, isRepositionMode, leftActsAsRight, sensitivity, enhancePointerPrecision) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (isRepositionMode || mouseController.isDispatchingSyntheticEvent) {
                                    return@awaitEachGesture
                                }
                                down.consume()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (leftActsAsRight) {
                                    mouseController.isRightButtonHeld = true
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null) {
                                                if (event.changes.none { it.pressed }) break else continue
                                            }
                                            if (!change.pressed) break
                                        }
                                        onRightClickAction()
                                    } finally {
                                        mouseController.isRightButtonHeld = false
                                    }
                                } else {
                                    var totalMoveDist = 0f
                                    var dragMotionEngaged = false
                                    mouseController.beginLeftPress(dispatchTargetView)
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null) {
                                                if (event.changes.none { it.pressed }) break else continue
                                            }
                                            if (!change.pressed) break
                                            val delta = change.positionChange()
                                            if (delta != Offset.Zero) {
                                                totalMoveDist += hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                                                if (!dragMotionEngaged && totalMoveDist > 2.5f) {
                                                    dragMotionEngaged = true
                                                }
                                                if (dragMotionEngaged) {
                                                    change.consume()
                                                    mouseController.moveByAccelerated(
                                                        rawDelta = delta,
                                                        sensitivity = sensitivity,
                                                        enhancePrecision = enhancePointerPrecision,
                                                        targetView = dispatchTargetView
                                                    )
                                                }
                                            }
                                        }
                                    } finally {
                                        mouseController.endLeftPress(dispatchTargetView)
                                    }
                                }
                            }
                        }
                        .testTag("mouse_left_button")
                )

                // Central 3D Knurled Scroll Wheel (Smooth Vertical Scroll + Horizontal Tilt Back/Forward + Volume + Middle-Click)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width((27f * clampedScale).dp)
                        .fillMaxHeight()
                        .padding(
                            top = (9f * clampedScale).dp,
                            bottom = (6f * clampedScale).dp
                        )
                        .pointerInput(dispatchTargetView, isRepositionMode, scrollInactiveWindows) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (isRepositionMode || mouseController.isDispatchingSyntheticEvent) {
                                    return@awaitEachGesture
                                }
                                down.consume()
                                mouseController.isMiddleButtonHeld = true
                                val downTime = SystemClock.uptimeMillis()
                                var lastX = down.position.x
                                var lastY = down.position.y
                                var dxAccum = 0f
                                var dyAccum = 0f
                                var lockedAxis = 0 // 0=none, 1=vertical, 2=horizontal tilt
                                var movedPastSlop = false
                                var volAccumulator = 0f
                                var detentAccumulator = 0f
                                var horizTiltAccumulator = 0f

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null) {
                                            if (event.changes.none { it.pressed }) break else continue
                                        }
                                        if (!change.pressed) break
                                        val dx = change.position.x - lastX
                                        val dy = change.position.y - lastY
                                        lastX = change.position.x
                                        lastY = change.position.y
                                        dxAccum += dx
                                        dyAccum += dy

                                        if (lockedAxis == 0) {
                                            val absDx = abs(dxAccum)
                                            val absDy = abs(dyAccum)
                                            if (absDx > 7f || absDy > 7f) {
                                                movedPastSlop = true
                                                mouseController.isMiddleButtonHeld = false
                                                lockedAxis = if (absDx > absDy * 1.25f) 2 else 1
                                            }
                                        }

                                        if (lockedAxis == 1 && dy != 0f) {
                                            change.consume()
                                            wheelRibPhase += dy * 0.18f
                                            detentAccumulator += abs(dy)
                                            if (detentAccumulator >= 24f) {
                                                detentAccumulator = 0f
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            if (mouseController.isCursorOverVolumeZone()) {
                                                volAccumulator += dy
                                                val stepThreshold = 16f
                                                while (volAccumulator <= -stepThreshold) {
                                                    onAdjustVolume(1)
                                                    volAccumulator += stepThreshold
                                                }
                                                while (volAccumulator >= stepThreshold) {
                                                    onAdjustVolume(-1)
                                                    volAccumulator -= stepThreshold
                                                }
                                            } else {
                                                mouseController.performWheelScrollStep(
                                                    targetView = dispatchTargetView,
                                                    dragAmountPx = dy,
                                                    scrollInactiveWindows = scrollInactiveWindows
                                                )
                                            }
                                        } else if (lockedAxis == 2 && dx != 0f) {
                                            change.consume()
                                            horizTiltAccumulator += dx
                                            val tiltStep = 28f
                                            while (horizTiltAccumulator >= tiltStep) {
                                                horizTiltAccumulator -= tiltStep
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                mouseController.performWheelHorizontalTilt(
                                                    isForward = true,
                                                    targetView = dispatchTargetView,
                                                    scrollInactiveWindows = scrollInactiveWindows
                                                )
                                            }
                                            while (horizTiltAccumulator <= -tiltStep) {
                                                horizTiltAccumulator += tiltStep
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                mouseController.performWheelHorizontalTilt(
                                                    isForward = false,
                                                    targetView = dispatchTargetView,
                                                    scrollInactiveWindows = scrollInactiveWindows
                                                )
                                            }
                                        }
                                    }
                                    val elapsed = SystemClock.uptimeMillis() - downTime
                                    if (!movedPastSlop && elapsed < 290L) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        mouseController.performMiddleClick(dispatchTargetView)
                                    }
                                } finally {
                                    mouseController.isMiddleButtonHeld = false
                                    if (movedPastSlop && lockedAxis == 1) {
                                        mouseController.endWheelScroll(dispatchTargetView)
                                    }
                                }
                            }
                        }
                        .testTag("mouse_scroll_wheel")
                ) {
                    // 3D Cylindrical Metallic Scroll Wheel with Rotating Knurled Ribs
                    Canvas(
                        modifier = Modifier
                            .width((13.5f * clampedScale).dp)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = 1f - wheelDepress * 0.08f
                                scaleY = 1f - wheelDepress * 0.06f
                                translationY = wheelDepress * 1.5f
                            }
                    ) {
                        val ww = size.width
                        val wh = size.height
                        val wheelCorner = CornerRadius(ww * 0.45f, ww * 0.45f)

                        // Wheel cylindrical metallic gradient (curved 3D light falloff)
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = if (isOverVolume || mouseController.isAutoScrollMode) {
                                    listOf(
                                        Color(0xFF0A2433),
                                        Color(0xFF174A66),
                                        Color(0xFF216A91),
                                        Color(0xFF133A52),
                                        Color(0xFF081A24)
                                    )
                                } else {
                                    listOf(
                                        Color(0xFF171A20),
                                        Color(0xFF343A46),
                                        Color(0xFF4B5363),
                                        Color(0xFF2B303A),
                                        Color(0xFF14171D)
                                    )
                                }
                            ),
                            cornerRadius = wheelCorner
                        )

                        // Subtle horizontal sheen across wheel center
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.45f),
                                    Color.White.copy(alpha = 0.16f),
                                    Color.Black.copy(alpha = 0.45f)
                                )
                            ),
                            cornerRadius = wheelCorner
                        )

                        // 7 Animated Cylindrical Knurled Tread Ribs
                        val ribCount = 7
                        val padY = wh * 0.12f
                        val usableH = wh - padY * 2f
                        val phaseMod = ((wheelRibPhase % 1f) + 1f) % 1f
                        for (i in 0 until ribCount) {
                            val norm = ((i + phaseMod) / ribCount.toFloat()).coerceIn(0f, 1f)
                            val y = padY + norm * usableH
                            // Cosine shading makes center ribs brighter like a curved 3D cylinder
                            val angle = (norm - 0.5f) * Math.PI
                            val brightness = cos(angle).toFloat().coerceIn(0.15f, 1f)
                            val ribColor = if (isOverVolume || mouseController.isAutoScrollMode) {
                                CyanAccent.copy(alpha = 0.35f + 0.60f * brightness)
                            } else {
                                Color.White.copy(alpha = 0.16f + 0.52f * brightness)
                            }
                            drawLine(
                                color = Color.Black.copy(alpha = 0.55f * brightness),
                                start = Offset(ww * 0.18f, y - 0.7.dp.toPx()),
                                end = Offset(ww * 0.82f, y - 0.7.dp.toPx()),
                                strokeWidth = 1.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = ribColor,
                                start = Offset(ww * 0.20f, y),
                                end = Offset(ww * 0.80f, y),
                                strokeWidth = (1.1f * brightness).coerceAtLeast(0.6f).dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        // Wheel metallic rim
                        drawRoundRect(
                            color = if (isOverVolume || mouseController.isAutoScrollMode || middleWheelPressed) {
                                CyanAccent.copy(alpha = 0.88f)
                            } else {
                                Color.White.copy(alpha = 0.25f)
                            },
                            cornerRadius = wheelCorner,
                            style = Stroke(width = 0.9.dp.toPx())
                        )
                    }

                    if (isOverVolume || mouseController.isAutoScrollMode) {
                        Text(
                            text = if (isOverVolume) "VOL" else "PAN",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (7f * clampedScale).coerceIn(6f, 9f).sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.Black,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .clip(RoundedCornerShape(3.dp))
                                .background(CyanAccent)
                                .padding(horizontal = 3.dp, vertical = 0.5.dp)
                        )
                    }
                }

                // Right Ergonomic Click Paddle
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationY = rightDepress * 2.2f
                            scaleX = 1f - rightDepress * 0.015f
                            scaleY = 1f - rightDepress * 0.015f
                        }
                        .pointerInput(dispatchTargetView, isRepositionMode, rightActsAsLeft, sensitivity, enhancePointerPrecision) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (isRepositionMode || mouseController.isDispatchingSyntheticEvent) {
                                    return@awaitEachGesture
                                }
                                down.consume()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (rightActsAsLeft) {
                                    var totalMoveDist = 0f
                                    var dragMotionEngaged = false
                                    mouseController.beginLeftPress(dispatchTargetView)
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null) {
                                                if (event.changes.none { it.pressed }) break else continue
                                            }
                                            if (!change.pressed) break
                                            val delta = change.positionChange()
                                            if (delta != Offset.Zero) {
                                                totalMoveDist += hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                                                if (!dragMotionEngaged && totalMoveDist > 2.5f) {
                                                    dragMotionEngaged = true
                                                }
                                                if (dragMotionEngaged) {
                                                    change.consume()
                                                    mouseController.moveByAccelerated(
                                                        rawDelta = delta,
                                                        sensitivity = sensitivity,
                                                        enhancePrecision = enhancePointerPrecision,
                                                        targetView = dispatchTargetView
                                                    )
                                                }
                                            }
                                        }
                                    } finally {
                                        mouseController.endLeftPress(dispatchTargetView)
                                    }
                                } else {
                                    mouseController.isRightButtonHeld = true
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null) {
                                                if (event.changes.none { it.pressed }) break else continue
                                            }
                                            if (!change.pressed) break
                                        }
                                        onRightClickAction()
                                    } finally {
                                        mouseController.isRightButtonHeld = false
                                    }
                                }
                            }
                        }
                        .testTag("mouse_right_button")
                )
            }

            // Optical Sensor Palm Deck (Anti-jitter steering + Crisp Tap-click + One-Hand Tap-and-Drag)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.50f)
                    .pointerInput(sensitivity, enhancePointerPrecision, dispatchTargetView, isRepositionMode) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (isRepositionMode || mouseController.isDispatchingSyntheticEvent) {
                                return@awaitEachGesture
                            }
                            if (moveGripBounds.contains(down.position)) {
                                return@awaitEachGesture
                            }
                            down.consume()
                            val downTime = SystemClock.uptimeMillis()
                            val isQuickSecondTap = (downTime - lastSensorTapUpMs) in 1L..290L
                            var totalDist = 0f
                            var engagedMotion = false
                            var tapDragEngaged = false

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null) {
                                        if (event.changes.none { it.pressed }) break else continue
                                    }
                                    if (!change.pressed) break

                                    val delta = change.positionChange()
                                    if (delta != Offset.Zero) {
                                        totalDist += hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                                        // Micro-deadzone prevents tiny thumb wobble from shifting cursor off target before click
                                        if (!engagedMotion && totalDist > 2.5f) {
                                            engagedMotion = true
                                        }
                                        if (isQuickSecondTap &&
                                            !tapDragEngaged &&
                                            totalDist > 11f &&
                                            !mouseController.isDragActive &&
                                            !mouseController.isLeftButtonHeld
                                        ) {
                                            tapDragEngaged = true
                                            mouseController.beginLeftPress(dispatchTargetView)
                                        }
                                        change.consume()
                                        if (engagedMotion) {
                                            mouseController.moveByAccelerated(
                                                rawDelta = delta,
                                                sensitivity = sensitivity,
                                                enhancePrecision = enhancePointerPrecision,
                                                targetView = dispatchTargetView
                                            )
                                        }
                                    }
                                }

                                val elapsed = SystemClock.uptimeMillis() - downTime
                                if (totalDist <= 10.5f && elapsed < 270L && !isRepositionMode) {
                                    lastSensorTapUpMs = SystemClock.uptimeMillis()
                                    mouseController.performLeftClick(dispatchTargetView)
                                } else if (!tapDragEngaged) {
                                    lastSensorTapUpMs = 0L
                                }
                            } finally {
                                if (tapDragEngaged) {
                                    mouseController.endLeftPress(dispatchTargetView)
                                    lastSensorTapUpMs = 0L
                                }
                            }
                        }
                    }
                    .testTag("mouse_sensor_pad")
            ) {
                // Discreet state badge only when actively dragging, auto-panning, or repositioning
                if (isRepositionMode) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.OpenWith,
                            contentDescription = "Moving Mouse",
                            tint = EmeraldSuccess,
                            modifier = Modifier.size((18f * clampedScale).dp)
                        )
                        Text(
                            text = "MOVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = (8f * clampedScale).coerceIn(7f, 11f).sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = EmeraldSuccess
                        )
                    }
                } else if (mouseController.isDragActive || mouseController.isLeftButtonHeld || mouseController.activeDragPayload != null) {
                    Text(
                        text = "DRAG",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (7.5f * clampedScale).coerceIn(6.5f, 10f).sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CyanAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x990A1A24))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                } else if (mouseController.isAutoScrollMode) {
                    Text(
                        text = "PAN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (7.5f * clampedScale).coerceIn(6.5f, 10f).sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CyanAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x990A1A24))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }

            // Tiny Bottom-Edge Move Grip Handle (or Done button in Reposition Mode)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.09f)
                    .onGloballyPositioned { coords ->
                        moveGripBounds = coords.boundsInParent()
                    }
                    .pointerInput(isLocked, isRepositionMode, maxLeftPx, maxTopPx, availW, availH) {
                        if (isLocked || isRepositionMode) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (mouseController.isDispatchingSyntheticEvent) return@awaitEachGesture
                            down.consume()
                            isMovingByGrip = true
                            dragXpx = animatedXpx
                            dragYpx = animatedYpx
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null) {
                                        if (event.changes.none { it.pressed }) break else continue
                                    }
                                    if (!change.pressed) break
                                    val delta = change.positionChange()
                                    if (delta != Offset.Zero) {
                                        dragXpx = (dragXpx + delta.x).coerceIn(marginPx, maxLeftPx)
                                        dragYpx = (dragYpx + delta.y).coerceIn(marginPx, maxTopPx)
                                        change.consume()
                                    }
                                }
                            } finally {
                                isMovingByGrip = false
                                val nextXFrac = ((dragXpx - marginPx) / availW).coerceIn(0f, 1f)
                                val nextYFrac = ((dragYpx - marginPx) / availH).coerceIn(0f, 1f)
                                onPositionChanged(nextXFrac, nextYFrac)
                            }
                        }
                    }
                    .testTag("mouse_bottom_move_grip")
            ) {
                if (isRepositionMode) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size((18f * clampedScale).coerceIn(16f, 22f).dp)
                            .clip(CircleShape)
                            .background(EmeraldSuccess)
                            .onGloballyPositioned { coords ->
                                doneBadgeBounds = coords.boundsInParent()
                            }
                            .clickable { onExitRepositionMode() }
                            .testTag("floating_mouse_lock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Finish Repositioning",
                            tint = Color.Black,
                            modifier = Modifier.size((12f * clampedScale).coerceIn(10f, 15f).dp)
                        )
                    }
                } else {
                    // Subtle 3-tick knurled grip strip along bottom heel edge
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((3f * clampedScale).dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isMovingByGrip) EmeraldSuccess.copy(alpha = 0.35f)
                                else Color.White.copy(alpha = 0.08f)
                            )
                            .padding(
                                horizontal = (7f * clampedScale).dp,
                                vertical = (2.5f * clampedScale).dp
                            )
                    ) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .width((3f * clampedScale).dp)
                                    .height((1.5f * clampedScale).dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        when {
                                            isMovingByGrip -> EmeraldSuccess
                                            isLocked -> AmberWarning.copy(alpha = 0.55f)
                                            else -> CyanAccent.copy(alpha = 0.65f)
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}
