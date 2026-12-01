package com.example.ui.components

import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DesktopSessionPhase
import com.example.model.RightClickTarget
import com.example.model.computeShouldShowBootLockGate
import com.example.model.isDesktopMouseActive
import com.example.system.VirtualMouseController
import com.example.viewmodel.DeskDroidViewModel

/**
 * Isolated top sibling host container for the Floating Ergonomic PC Mouse & Cursor Overlay.
 *
 * In default hybrid mode, touches starting outside the floating mouse chassis pass straight
 * through (return false) to the underlying OS target host so both finger touch and the mouse
 * work simultaneously without pointer stream collisions or Compose re-entrancy drops.
 */
class MouseOverlayHostFrameLayout(
    context: Context,
    private val mouseController: VirtualMouseController
) : FrameLayout(context) {

    private var overlayOwnsCurrentTouchStream = false

    init {
        isFocusable = false
        isFocusableInTouchMode = false
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!mouseController.isMouseOverlayInteractive || mouseController.isDispatchingSyntheticEvent) {
            overlayOwnsCurrentTouchStream = false
            return false
        }

        if (mouseController.isStrictShieldActive || mouseController.isRepositionOverlayActive) {
            overlayOwnsCurrentTouchStream = when (ev.actionMasked) {
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> false
                else -> true
            }
            return super.dispatchTouchEvent(ev)
        }

        return when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val pt = Offset(ev.x, ev.y)
                val hitsMouse = mouseController.trackpadBounds.contains(pt)
                val hitsBanner = mouseController.repositionBannerBounds.contains(pt)
                if (hitsMouse || hitsBanner) {
                    overlayOwnsCurrentTouchStream = true
                    super.dispatchTouchEvent(ev)
                } else {
                    overlayOwnsCurrentTouchStream = false
                    false
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (overlayOwnsCurrentTouchStream) {
                    overlayOwnsCurrentTouchStream = false
                    super.dispatchTouchEvent(ev)
                } else {
                    false
                }
            }
            else -> {
                if (overlayOwnsCurrentTouchStream) {
                    super.dispatchTouchEvent(ev)
                } else {
                    false
                }
            }
        }
    }
}

@Composable
fun DesktopMouseOverlayLayer(
    viewModel: DeskDroidViewModel,
    targetView: View? = LocalView.current
) {
    val density = LocalDensity.current
    val sessionPhase by viewModel.sessionPhase.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val isShuttingDown by viewModel.isShuttingDown.collectAsStateWithLifecycle()
    val isShutdownInProgress by viewModel.isShutdownInProgress.collectAsStateWithLifecycle()
    val isShutdownDialogOpen by viewModel.isShutdownDialogOpen.collectAsStateWithLifecycle()
    val insideGuardNotice by viewModel.insideGuardNotice.collectAsStateWithLifecycle()
    val isMouseRepositionMode by viewModel.isMouseRepositionMode.collectAsStateWithLifecycle()

    val shouldShowBootLockGate = computeShouldShowBootLockGate(
        requireMandatoryLockGate = preferences.requireMandatoryLockGate,
        isDefaultLauncher = telemetry.isDefaultLauncher,
        isInLockTaskMode = telemetry.isInLockTaskMode,
        isShuttingDown = isShuttingDown,
        isShutdownInProgress = isShutdownInProgress,
        sessionPhase = sessionPhase
    )

    val mouseInteractiveActive = isDesktopMouseActive(
        isFloatingMouseVisible = preferences.isFloatingMouseVisible,
        sessionPhase = sessionPhase,
        shouldShowBootLockGate = shouldShowBootLockGate,
        isShuttingDown = isShuttingDown,
        isShutdownInProgress = isShutdownInProgress
    )

    val mouseController = viewModel.mouseController

    LaunchedEffect(
        mouseInteractiveActive,
        preferences.strictMouseOnlyMode,
        isMouseRepositionMode,
        targetView
    ) {
        if (!mouseInteractiveActive) {
            mouseController.resetOverlayInteraction(targetView)
        } else {
            mouseController.isMouseOverlayInteractive = true
            mouseController.isStrictShieldActive = preferences.strictMouseOnlyMode
            mouseController.isRepositionOverlayActive = isMouseRepositionMode
            if (!isMouseRepositionMode) {
                mouseController.repositionBannerBounds = Rect.Zero
            }
        }
    }

    if (!mouseInteractiveActive) return

    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val isImeOpen = imeBottomPx > navBottomPx + 40

    var overlaySizePx by remember { mutableStateOf(IntSize.Zero) }
    var overlayBoundsInRoot by remember { mutableStateOf(Rect.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                overlayBoundsInRoot = coords.boundsInRoot()
            }
            .onSizeChanged { size ->
                overlaySizePx = size
                mouseController.updateScreenSize(
                    size.width.toFloat(),
                    size.height.toFloat()
                )
            }
    ) {
        // Optional Strict Mouse-Only Touch Shield (ONLY active on unlocked Desktop Home if enabled)
        if (preferences.strictMouseOnlyMode) {
            val ownedMousePointers = remember { mutableSetOf<PointerId>() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (mouseController.isDispatchingSyntheticEvent) {
                                    continue
                                }
                                val mouseRect = mouseController.trackpadBounds
                                val bannerRect = mouseController.repositionBannerBounds
                                var hadBlockedDown = false
                                event.changes.forEach { change ->
                                    val rootPos = overlayBoundsInRoot.topLeft + change.position
                                    val isFreshDown = change.pressed && !change.previousPressed
                                    if (isFreshDown && (mouseRect.contains(rootPos) || bannerRect.contains(rootPos))) {
                                        ownedMousePointers.add(change.id)
                                    }
                                    val isMouseOwned = change.id in ownedMousePointers
                                    if (!change.pressed) {
                                        ownedMousePointers.remove(change.id)
                                    }
                                    if (!isMouseOwned) {
                                        if (isFreshDown) {
                                            hadBlockedDown = true
                                        }
                                        change.consume()
                                    }
                                }
                                if (hadBlockedDown) {
                                    mouseController.notifyBlockedFingerTouch()
                                }
                            }
                        }
                    }
                    .testTag("strict_mouse_only_shield")
            )
        }

        // Ergonomic PC Mouse Hardware Widget
        val rootWidthDp = with(density) {
            if (overlaySizePx.width > 0) overlaySizePx.width.toDp().value else 412f
        }
        val rootHeightDp = with(density) {
            if (overlaySizePx.height > 0) overlaySizePx.height.toDp().value else 860f
        }
        val effectiveMouseHeightDp = if (isImeOpen) {
            (rootHeightDp - with(density) { imeBottomPx.toDp().value }).coerceAtLeast(220f)
        } else {
            rootHeightDp
        }

        FloatingPcMouse(
            mouseController = mouseController,
            workspaceWidthDp = rootWidthDp,
            workspaceHeightDp = effectiveMouseHeightDp,
            scale = preferences.floatingMouseScale,
            xFraction = preferences.floatingMouseXFraction,
            yFraction = preferences.floatingMouseYFraction,
            isLocked = preferences.isFloatingMouseLocked,
            isRepositionMode = isMouseRepositionMode,
            sensitivity = preferences.trackpadSensitivity,
            enhancePointerPrecision = preferences.enhancePointerPrecision,
            scrollInactiveWindows = preferences.scrollInactiveWindows,
            swapButtons = preferences.swapMouseButtons,
            isImeOpen = isImeOpen,
            onPositionChanged = { xFrac, yFrac ->
                viewModel.setFloatingMousePosition(xFrac, yFrac)
            },
            onExitRepositionMode = { viewModel.exitMouseRepositionMode() },
            onToggleLock = { viewModel.toggleFloatingMouseLocked() },
            onRightClickAction = {
                if (sessionPhase == DesktopSessionPhase.DESKTOP &&
                    !shouldShowBootLockGate &&
                    !isShutdownDialogOpen &&
                    insideGuardNotice == null
                ) {
                    val target: RightClickTarget = mouseController.resolveRightClickTarget()
                    mouseController.onRightClickRequested?.invoke(target, mouseController.cursorPosition)
                }
            },
            onAdjustVolume = { deltaSteps ->
                viewModel.adjustVolumeByStep(deltaSteps)
            },
            targetView = targetView ?: mouseController.targetHostView
        )

        if (isMouseRepositionMode) {
            RepositionMouseBanner(
                onDone = { viewModel.exitMouseRepositionMode() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .onGloballyPositioned { coords ->
                        mouseController.repositionBannerBounds = coords.boundsInRoot()
                    }
            )
        }

        // Virtual Mouse Pointer (Always rendered on top of Desktop Home, non-blocking)
        MouseCursorOverlay(
            mouseController = mouseController,
            showPointerTrails = preferences.showPointerTrails
        )
    }
}
