package com.example.system

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.model.DesktopAppType
import com.example.model.DesktopWindow
import com.example.model.DragPayload
import com.example.model.FileItemNode
import com.example.model.MouseCursorShape
import com.example.model.RightClickTarget
import com.example.model.WindowSnapMode
import kotlin.math.abs
import kotlin.math.roundToInt

data class BrowserPageActions(
    val currentUrl: () -> String,
    val currentTitle: () -> String,
    val isDesktopMode: () -> Boolean,
    val canGoBack: () -> Boolean,
    val canGoForward: () -> Boolean,
    val goBack: () -> Unit,
    val goForward: () -> Unit,
    val reload: () -> Unit,
    val newTab: () -> Unit,
    val toggleDesktopMode: () -> Unit,
    val bookmarkPage: () -> Unit
)

data class SyntheticTouchSpec(
    val action: Int,
    val windowPos: Offset,
    val downTimeMs: Long,
    val eventTimeMs: Long
)

interface TouchDispatchScheduler {
    val acceptsNullTargetInTests: Boolean get() = false
    fun postDelayed(delayMs: Long, block: () -> Unit)
    fun cancelPending()
    fun dispatchTouch(targetView: View?, spec: SyntheticTouchSpec): Boolean
}

class AndroidTouchDispatchScheduler(
    private val onDispatchingChanged: (Boolean) -> Unit
) : TouchDispatchScheduler {
    private val mainHandler: Handler by lazy { Handler(Looper.getMainLooper()) }
    private val pendingTokens = mutableListOf<Runnable>()

    override fun postDelayed(delayMs: Long, block: () -> Unit) {
        lateinit var runnable: Runnable
        runnable = Runnable {
            pendingTokens.remove(runnable)
            block()
        }
        pendingTokens.add(runnable)
        if (delayMs <= 0L) {
            mainHandler.post(runnable)
        } else {
            mainHandler.postDelayed(runnable, delayMs)
        }
    }

    override fun cancelPending() {
        val snapshot = pendingTokens.toList()
        pendingTokens.clear()
        snapshot.forEach { mainHandler.removeCallbacks(it) }
    }

    override fun dispatchTouch(targetView: View?, spec: SyntheticTouchSpec): Boolean {
        if (targetView == null) return false
        val loc = IntArray(2)
        targetView.getLocationInWindow(loc)
        val localX = spec.windowPos.x - loc[0]
        val localY = spec.windowPos.y - loc[1]

        val pointerProps = arrayOf(
            MotionEvent.PointerProperties().apply {
                id = 0
                toolType = MotionEvent.TOOL_TYPE_FINGER
            }
        )
        val pointerCoords = arrayOf(
            MotionEvent.PointerCoords().apply {
                x = localX
                y = localY
                pressure = if (spec.action == MotionEvent.ACTION_UP || spec.action == MotionEvent.ACTION_CANCEL) 0f else 1f
                size = 1f
            }
        )
        val event = runCatching {
            MotionEvent.obtain(
                spec.downTimeMs,
                spec.eventTimeMs,
                spec.action,
                1,
                pointerProps,
                pointerCoords,
                0,
                0,
                1f,
                1f,
                0,
                0,
                InputDevice.SOURCE_TOUCHSCREEN,
                0
            )
        }.getOrNull() ?: return false

        onDispatchingChanged(true)
        return try {
            targetView.dispatchTouchEvent(event)
        } finally {
            onDispatchingChanged(false)
            event.recycle()
        }
    }
}

@Stable
class VirtualMouseController(
    private val uptimeClock: () -> Long = { SystemClock.uptimeMillis() },
    customTouchScheduler: TouchDispatchScheduler? = null
) {
    var cursorPosition by mutableStateOf(Offset(260f, 260f))
        private set

    var isCursorVisible by mutableStateOf(true)
        private set

    var isDragActive by mutableStateOf(false)
        private set

    var isLeftButtonHeld by mutableStateOf(false)
        private set

    var isRightButtonHeld by mutableStateOf(false)

    var isMiddleButtonHeld by mutableStateOf(false)

    var isAutoScrollMode by mutableStateOf(false)
        private set

    var autoScrollAnchor by mutableStateOf(Offset.Zero)
        private set

    var isWheelVolumeMode by mutableStateOf(false)
        private set

    var cursorTrailPoints by mutableStateOf<List<Offset>>(emptyList())
        private set

    var blockedTouchPulseTimestamp by mutableLongStateOf(0L)
        private set

    var cursorShape by mutableStateOf(MouseCursorShape.ARROW)
        private set

    var lastClickTimestamp by mutableLongStateOf(0L)
        private set

    var lastClickPosition by mutableStateOf(Offset.Zero)
        private set

    var screenBounds by mutableStateOf(Rect(0f, 0f, 1080f, 1920f))
        private set

    var workspaceBounds by mutableStateOf(Rect(0f, 0f, 1080f, 1800f))
        private set

    var trackpadBounds by mutableStateOf(Rect.Zero)
        private set

    var taskbarVolumeBounds by mutableStateOf(Rect.Zero)
        private set

    var controlCenterVolumeBounds by mutableStateOf(Rect.Zero)
        private set

    var taskbarAreaBounds by mutableStateOf(Rect.Zero)
        private set

    var startButtonBounds by mutableStateOf(Rect.Zero)
        private set

    // Windows 11 Pro Hover States
    var hoveredShortcutId by mutableStateOf<String?>(null)
        private set

    var hoveredFileExplorerPath by mutableStateOf<String?>(null)
        private set

    var hoveredTaskbarWindow by mutableStateOf<Pair<DesktopWindow, Rect>?>(null)
        private set

    var hoveredMaximizeWindow by mutableStateOf<Pair<String, Rect>?>(null)
        private set

    var hoveredTooltip by mutableStateOf<Pair<String, Rect>?>(null)
        private set

    var hoveredWindowId by mutableStateOf<String?>(null)
        private set

    // Windows 11 Pro Drag & Drop Payload & Edge Snap States
    var activeDragPayload by mutableStateOf<DragPayload?>(null)
        private set

    var isDragOverDesktop by mutableStateOf(false)
        private set

    var isOverDesktopDropHotZone by mutableStateOf(false)
        private set

    var desktopDropHotZoneBounds by mutableStateOf(Rect.Zero)

    var explorerContentBounds by mutableStateOf(Rect.Zero)

    var isExplorerBoxSelectArmed by mutableStateOf(false)

    var explorerHasModalOpen by mutableStateOf(false)

    var selectedFileExplorerPaths by mutableStateOf<Set<String>>(emptySet())

    var explorerMarqueeRect by mutableStateOf<Rect?>(null)

    var explorerAutoScrollDelta by mutableStateOf(0f)
        private set

    var hoveredDropFolderId by mutableStateOf<String?>(null)
        private set

    var pendingDesktopDrop by mutableStateOf<Pair<DragPayload, Offset>?>(null)
        private set

    var windowEdgeSnapPreview by mutableStateOf<WindowSnapMode?>(null)

    var marqueeSelectionRect by mutableStateOf<Rect?>(null)

    var isDesktopMarqueeActive by mutableStateOf(false)
        private set

    var isExplorerMarqueeActive by mutableStateOf(false)
        private set

    var onDragHoverFocusWindow: ((String) -> Unit)? = null
    var onMiddleClickTaskbarWindow: ((DesktopWindow) -> Unit)? = null
    var onRightClickRequested: ((RightClickTarget, Offset) -> Unit)? = null
    var onWheelTiltBack: (() -> Unit)? = null
    var onWheelTiltForward: (() -> Unit)? = null
    var onTopEdgeShadePull: (() -> Unit)? = null

    var wheelScrollLines: Int = 3
    var topEdgeShadeEnabled: Boolean = true
    var showPointerTrailsEnabled: Boolean = false

    var targetHostView: View? by mutableStateOf(null)
    var isSplitHostAttached: Boolean by mutableStateOf(false)
    var isMouseOverlayInteractive: Boolean by mutableStateOf(false)
    var isStrictShieldActive: Boolean by mutableStateOf(false)
    var isRepositionOverlayActive: Boolean by mutableStateOf(false)
    var repositionBannerBounds: Rect by mutableStateOf(Rect.Zero)

    @Volatile
    var isDispatchingSyntheticEvent: Boolean = false
        private set

    private val touchScheduler: TouchDispatchScheduler = customTouchScheduler
        ?: AndroidTouchDispatchScheduler(onDispatchingChanged = { active ->
            isDispatchingSyntheticEvent = active
        })

    private val shortcutRegions = mutableMapOf<String, Pair<Rect, RightClickTarget.DesktopShortcutItem>>()
    private val fileExplorerItemRegions = mutableMapOf<String, Pair<Rect, FileItemNode>>()
    private val taskbarWindowRegions = mutableMapOf<String, Pair<Rect, DesktopWindow>>()
    private val browserTabRegions = mutableMapOf<String, Pair<Rect, () -> Unit>>()
    private val browserContentRegions = mutableMapOf<String, Rect>()
    private val browserActionsMap = mutableMapOf<String, BrowserPageActions>()
    private val maximizeButtonRegions = mutableMapOf<String, Rect>()
    private val tooltipRegions = mutableMapOf<String, Pair<Rect, String>>()
    private val windowRegions = mutableMapOf<String, Triple<Int, Rect, RightClickTarget.WindowFrame>>()
    private val resizeRegions = mutableMapOf<String, Rect>()
    private val textInputRegions = mutableMapOf<String, Rect>()

    private var dragDownTime: Long = 0L
    private var leftHoldDownTime: Long = 0L
    private var pendingEndAtMs: Long = 0L
    private var wheelTouchDownTime: Long = 0L
    private var wheelTouchCurrentY: Float = 0f
    private var isWheelTouchDragging: Boolean = false
    private var lastHoverDispatchMs: Long = 0L
    private var topEdgePullArmed: Boolean = false
    private var topEdgePullAccumY: Float = 0f
    private var lastTopEdgeTriggerMs: Long = -10_000L
    private var desktopMarqueeStart: Offset = Offset.Zero
    private var explorerMarqueeStart: Offset = Offset.Zero

    private var hoverMaxCandidateId: String? = null
    private var hoverMaxCandidateSinceMs: Long = 0L
    private var dragHoverTaskbarCandidateId: String? = null
    private var dragHoverTaskbarSinceMs: Long = 0L
    private var tooltipCandidateId: String? = null
    private var tooltipCandidateSinceMs: Long = 0L

    fun updateScreenSize(widthPx: Float, heightPx: Float) {
        if (widthPx > 0f && heightPx > 0f) {
            screenBounds = Rect(0f, 0f, widthPx, heightPx)
            cursorPosition = Offset(
                x = cursorPosition.x.coerceIn(4f, widthPx - 8f),
                y = cursorPosition.y.coerceIn(4f, heightPx - 8f)
            )
            refreshCursorAndHoverState()
        }
    }

    fun updateWorkspaceBounds(rect: Rect) {
        workspaceBounds = rect
    }

    fun updateTrackpadBounds(rect: Rect) {
        trackpadBounds = rect
    }

    fun updateTaskbarVolumeBounds(rect: Rect) {
        taskbarVolumeBounds = rect
    }

    fun updateControlCenterVolumeBounds(rect: Rect) {
        controlCenterVolumeBounds = rect
    }

    fun updateTaskbarAreaBounds(rect: Rect) {
        taskbarAreaBounds = rect
    }

    fun updateStartButtonBounds(rect: Rect) {
        startButtonBounds = rect
    }

    fun registerBrowserTabRegion(tabId: String, rect: Rect, onClose: () -> Unit) {
        browserTabRegions[tabId] = rect to onClose
    }

    fun unregisterBrowserTabRegion(tabId: String) {
        browserTabRegions.remove(tabId)
    }

    fun clearBrowserTabRegions() {
        browserTabRegions.clear()
    }

    fun registerBrowserContentRegion(windowId: String, rect: Rect) {
        browserContentRegions[windowId] = rect
    }

    fun unregisterBrowserContentRegion(windowId: String) {
        browserContentRegions.remove(windowId)
    }

    fun registerBrowserActions(windowId: String, actions: BrowserPageActions) {
        browserActionsMap[windowId] = actions
    }

    fun unregisterBrowserActions(windowId: String) {
        browserActionsMap.remove(windowId)
    }

    fun getBrowserActions(windowId: String): BrowserPageActions? {
        return browserActionsMap[windowId]
    }

    fun notifyBlockedFingerTouch() {
        blockedTouchPulseTimestamp = System.currentTimeMillis()
    }

    fun snapCursorTo(targetScreenPos: Offset) {
        isCursorVisible = true
        cursorPosition = Offset(
            x = targetScreenPos.x.coerceIn(4f, (screenBounds.width - 8f).coerceAtLeast(10f)),
            y = targetScreenPos.y.coerceIn(4f, (screenBounds.height - 8f).coerceAtLeast(10f))
        )
        refreshCursorAndHoverState()
    }

    fun registerShortcutRegion(rect: Rect, item: RightClickTarget.DesktopShortcutItem) {
        shortcutRegions[item.id] = rect to item
    }

    fun clearShortcutRegions() {
        shortcutRegions.clear()
    }

    fun registerFileExplorerItemRegion(rect: Rect, item: FileItemNode) {
        fileExplorerItemRegions[item.path] = rect to item
    }

    fun unregisterFileExplorerItemRegion(path: String) {
        fileExplorerItemRegions.remove(path)
    }

    fun clearFileExplorerItemRegions() {
        fileExplorerItemRegions.clear()
    }

    fun registerTaskbarWindowRegion(rect: Rect, window: DesktopWindow) {
        taskbarWindowRegions[window.id] = rect to window
    }

    fun unregisterTaskbarWindowRegion(windowId: String) {
        taskbarWindowRegions.remove(windowId)
    }

    fun registerMaximizeButtonRegion(windowId: String, rect: Rect) {
        maximizeButtonRegions[windowId] = rect
    }

    fun unregisterMaximizeButtonRegion(windowId: String) {
        maximizeButtonRegions.remove(windowId)
    }

    fun registerTooltipRegion(id: String, rect: Rect, text: String) {
        tooltipRegions[id] = rect to text
    }

    fun unregisterTooltipRegion(id: String) {
        tooltipRegions.remove(id)
    }

    fun registerWindowRegion(zIndex: Int, rect: Rect, target: RightClickTarget.WindowFrame) {
        windowRegions[target.windowId] = Triple(zIndex, rect, target)
    }

    fun unregisterWindowRegion(windowId: String) {
        windowRegions.remove(windowId)
        resizeRegions.remove(windowId)
        maximizeButtonRegions.remove(windowId)
        browserContentRegions.remove(windowId)
        resizeRegions.keys.filter { it.startsWith("${windowId}_") }.forEach { resizeRegions.remove(it) }
    }

    fun registerResizeRegion(key: String, rect: Rect) {
        resizeRegions[key] = rect
    }

    fun registerTextInputRegion(id: String, rect: Rect) {
        textInputRegions[id] = rect
    }

    fun unregisterTextInputRegion(id: String) {
        textInputRegions.remove(id)
    }

    fun clearMaximizeHover() {
        hoveredMaximizeWindow = null
        hoverMaxCandidateId = null
    }

    fun startPayloadDrag(payload: DragPayload) {
        activeDragPayload = payload
        isDragActive = true
        refreshCursorAndHoverState()
    }

    fun updateFingerDragPosition(screenPos: Offset) {
        isCursorVisible = true
        cursorPosition = Offset(
            x = screenPos.x.coerceIn(4f, (screenBounds.width - 8f).coerceAtLeast(10f)),
            y = screenPos.y.coerceIn(4f, (screenBounds.height - 8f).coerceAtLeast(10f))
        )
        refreshCursorAndHoverState()
    }

    fun endFingerDragHold() {
        isDragActive = false
        refreshCursorAndHoverState()
    }

    fun finishPayloadDrag(): Pair<DragPayload, Offset>? {
        val payload = activeDragPayload ?: return null
        val dropPos = cursorPosition
        activeDragPayload = null
        isDragActive = false
        isDragOverDesktop = false
        isOverDesktopDropHotZone = false
        hoveredDropFolderId = null
        dragHoverTaskbarCandidateId = null
        refreshCursorAndHoverState()
        return payload to dropPos
    }

    fun cancelPayloadDrag() {
        activeDragPayload = null
        isDragActive = false
        isDragOverDesktop = false
        isOverDesktopDropHotZone = false
        hoveredDropFolderId = null
        dragHoverTaskbarCandidateId = null
        refreshCursorAndHoverState()
    }

    fun queueDesktopDrop(payload: DragPayload, pos: Offset) {
        pendingDesktopDrop = payload to pos
    }

    fun consumePendingDesktopDrop() {
        pendingDesktopDrop = null
    }

    fun isCursorOverDesktopEmptyOrShortcut(): Boolean {
        val pos = cursorPosition
        if (!workspaceBounds.contains(pos)) return false
        if (trackpadBounds.contains(pos)) return false
        val overWindow = windowRegions.values.any { (_, rect, _) -> rect.contains(pos) }
        return !overWindow
    }

    fun isCursorOverVolumeZone(): Boolean {
        return taskbarVolumeBounds.contains(cursorPosition) ||
            controlCenterVolumeBounds.contains(cursorPosition)
    }

    fun toggleWheelVolumeMode() {
        isWheelVolumeMode = !isWheelVolumeMode
    }

    fun setWheelVolumeModeEnabled(enabled: Boolean) {
        isWheelVolumeMode = enabled
    }

    fun updateCursorVisibility(visible: Boolean) {
        isCursorVisible = visible
    }

    fun resolveRightClickTarget(): RightClickTarget {
        val pos = cursorPosition

        val topWindow = windowRegions.values
            .filter { (_, rect, _) -> rect.contains(pos) }
            .maxByOrNull { it.first }

        if (topWindow != null) {
            val winTarget = topWindow.third
            val textHit = textInputRegions.entries.firstOrNull { (_, rect) -> rect.contains(pos) }
            if (textHit != null) {
                return RightClickTarget.TextInputBox(textHit.key)
            }
            if (winTarget.appType == DesktopAppType.FILE_EXPLORER) {
                val fileHit = fileExplorerItemRegions.values.firstOrNull { (rect, _) -> rect.contains(pos) }
                if (fileHit != null) {
                    return RightClickTarget.FileExplorerItem(fileHit.second)
                }
            }
            if (winTarget.appType == DesktopAppType.BROWSER) {
                val contentRect = browserContentRegions[winTarget.windowId]
                if (contentRect != null && contentRect.contains(pos)) {
                    return RightClickTarget.BrowserPage(winTarget.windowId, winTarget.title)
                }
            }
            return winTarget
        }

        val taskbarHit = taskbarWindowRegions.values.firstOrNull { (rect, _) -> rect.contains(pos) }
        if (taskbarHit != null) {
            val win = taskbarHit.second
            return RightClickTarget.TaskbarWindowPill(
                windowId = win.id,
                appType = win.appType,
                title = win.title,
                isMinimized = win.isMinimized
            )
        }

        if (startButtonBounds.contains(pos)) {
            return RightClickTarget.StartButton
        }

        if (taskbarAreaBounds.contains(pos)) {
            return RightClickTarget.TaskbarArea
        }

        val shortcut = shortcutRegions.values.firstOrNull { (rect, _) -> rect.contains(pos) }
        if (shortcut != null) {
            return shortcut.second
        }

        return RightClickTarget.DesktopWallpaper
    }

    fun refreshCursorAndHoverState() {
        val pos = cursorPosition
        val now = uptimeClock()

        val topWindow = windowRegions.values
            .filter { (_, rect, _) -> rect.contains(pos) }
            .maxByOrNull { it.first }
        hoveredWindowId = topWindow?.third?.windowId

        // File Explorer item hover (only when top window is File Explorer)
        hoveredFileExplorerPath = if (topWindow?.third?.appType == DesktopAppType.FILE_EXPLORER) {
            fileExplorerItemRegions.values.firstOrNull { (rect, _) -> rect.contains(pos) }?.second?.path
        } else {
            null
        }

        // Desktop shortcut hover (when no window covers the shortcut)
        val hitShortcut = if (topWindow == null && !trackpadBounds.contains(pos)) {
            shortcutRegions.values.firstOrNull { (rect, _) -> rect.contains(pos) }?.second
        } else {
            null
        }
        hoveredShortcutId = hitShortcut?.id

        // Drag over desktop / hot-zone / folder feedback
        if (activeDragPayload != null) {
            val overHotZone = desktopDropHotZoneBounds != Rect.Zero && desktopDropHotZoneBounds.contains(pos)
            isOverDesktopDropHotZone = overHotZone
            isDragOverDesktop = overHotZone || (topWindow == null && workspaceBounds.contains(pos) && !trackpadBounds.contains(pos))
            hoveredDropFolderId = if (hitShortcut != null && (hitShortcut.isDirectory || hitShortcut.appType == DesktopAppType.RECYCLE_BIN)) {
                hitShortcut.id
            } else {
                null
            }
        } else {
            isOverDesktopDropHotZone = false
            isDragOverDesktop = false
            hoveredDropFolderId = null
        }

        // Taskbar Window Pill Hover (Live Preview + Drag-Hover Auto-Focus!)
        val hitTaskbar = taskbarWindowRegions.values.firstOrNull { (rect, _) -> rect.contains(pos) }
        if (hitTaskbar != null) {
            if (activeDragPayload != null) {
                hoveredTaskbarWindow = null
                val winId = hitTaskbar.second.id
                if (dragHoverTaskbarCandidateId != winId) {
                    dragHoverTaskbarCandidateId = winId
                    dragHoverTaskbarSinceMs = now
                } else if (now - dragHoverTaskbarSinceMs >= 580L) {
                    dragHoverTaskbarSinceMs = now + 10_000L
                    onDragHoverFocusWindow?.invoke(winId)
                }
            } else {
                dragHoverTaskbarCandidateId = null
                hoveredTaskbarWindow = hitTaskbar.second to hitTaskbar.first
            }
        } else {
            dragHoverTaskbarCandidateId = null
            hoveredTaskbarWindow = null
        }

        // Window Maximize Button Hover -> Windows 11 Snap Layouts Popup
        val hitMax = if (topWindow != null && activeDragPayload == null) {
            val topWinId = topWindow.third.windowId
            maximizeButtonRegions[topWinId]?.takeIf { it.contains(pos) }?.let { topWinId to it }
        } else {
            null
        }
        if (hitMax != null) {
            if (hoverMaxCandidateId != hitMax.first) {
                hoverMaxCandidateId = hitMax.first
                hoverMaxCandidateSinceMs = now
            } else if (now - hoverMaxCandidateSinceMs >= 260L) {
                hoveredMaximizeWindow = hitMax
            }
        } else {
            hoverMaxCandidateId = null
            // Keep Snap Layout menu open while cursor moves inside a generous zone below the max button
            val activeMax = hoveredMaximizeWindow
            if (activeMax != null) {
                val snapPopupZone = Rect(
                    left = activeMax.second.left - 180f,
                    top = activeMax.second.top - 12f,
                    right = activeMax.second.right + 40f,
                    bottom = activeMax.second.bottom + 185f
                )
                if (!snapPopupZone.contains(pos)) {
                    hoveredMaximizeWindow = null
                }
            }
        }

        // General Tooltip Hover
        val hitTooltip = if (activeDragPayload == null && hoveredTaskbarWindow == null && hoveredMaximizeWindow == null) {
            tooltipRegions.entries.firstOrNull { (_, pair) -> pair.first.contains(pos) }
        } else {
            null
        }
        if (hitTooltip != null) {
            if (tooltipCandidateId != hitTooltip.key) {
                tooltipCandidateId = hitTooltip.key
                tooltipCandidateSinceMs = now
                hoveredTooltip = null
            } else if (now - tooltipCandidateSinceMs >= 420L) {
                hoveredTooltip = hitTooltip.value.second to hitTooltip.value.first
            }
        } else {
            tooltipCandidateId = null
            hoveredTooltip = null
        }

        // Cursor Shape
        val nextShape = when {
            isAutoScrollMode -> MouseCursorShape.AUTOSCROLL
            isDragActive || isLeftButtonHeld || activeDragPayload != null -> MouseCursorShape.GRAB
            resizeRegions.values.any { it.contains(pos) } -> MouseCursorShape.RESIZE
            textInputRegions.values.any { it.contains(pos) } -> MouseCursorShape.IBEAM
            hitShortcut != null ||
                hitTaskbar != null ||
                hoveredFileExplorerPath != null ||
                isCursorOverVolumeZone() -> MouseCursorShape.HAND
            else -> MouseCursorShape.ARROW
        }
        if (cursorShape != nextShape) {
            cursorShape = nextShape
        }
    }

    fun moveByAccelerated(
        rawDelta: Offset,
        sensitivity: Float,
        targetView: View?,
        enhancePrecision: Boolean = true
    ) {
        val accel = if (enhancePrecision) {
            val speed = kotlin.math.hypot(rawDelta.x.toDouble(), rawDelta.y.toDouble()).toFloat()
            when {
                speed <= 2.2f -> 0.88f
                speed <= 8.5f -> 0.88f + ((speed - 2.2f) / 6.3f) * 0.82f
                else -> (1.70f + ((speed - 8.5f) / 12f)).coerceAtMost(2.85f)
            }
        } else {
            1.0f
        }
        moveBy(rawDelta, sensitivity * accel, targetView)
    }

    fun moveBy(delta: Offset, sensitivity: Float, targetView: View?) {
        isCursorVisible = true
        val newX = (cursorPosition.x + delta.x * sensitivity)
            .coerceIn(4f, (screenBounds.width - 8f).coerceAtLeast(10f))
        val newY = (cursorPosition.y + delta.y * sensitivity)
            .coerceIn(4f, (screenBounds.height - 8f).coerceAtLeast(10f))
        val nextPos = Offset(newX, newY)
        if (showPointerTrailsEnabled) {
            val lastTrail = cursorTrailPoints.lastOrNull()
            if (lastTrail == null || kotlin.math.hypot((nextPos.x - lastTrail.x).toDouble(), (nextPos.y - lastTrail.y).toDouble()) >= 7.0) {
                cursorTrailPoints = (cursorTrailPoints + nextPos).takeLast(6)
            }
        } else if (cursorTrailPoints.isNotEmpty()) {
            cursorTrailPoints = emptyList()
        }
        cursorPosition = nextPos

        if (isDesktopMarqueeActive) {
            marqueeSelectionRect = Rect(
                left = minOf(desktopMarqueeStart.x, nextPos.x),
                top = minOf(desktopMarqueeStart.y, nextPos.y),
                right = maxOf(desktopMarqueeStart.x, nextPos.x),
                bottom = maxOf(desktopMarqueeStart.y, nextPos.y)
            )
            refreshCursorAndHoverState()
            return
        }

        if (isExplorerMarqueeActive) {
            val bounds = explorerContentBounds
            val dist = kotlin.math.hypot(
                (nextPos.x - explorerMarqueeStart.x).toDouble(),
                (nextPos.y - explorerMarqueeStart.y).toDouble()
            ).toFloat()
            if (explorerMarqueeRect != null || dist > 12f) {
                val clampedX = if (bounds != Rect.Zero) nextPos.x.coerceIn(bounds.left, bounds.right) else nextPos.x
                val clampedY = if (bounds != Rect.Zero) nextPos.y.coerceIn(bounds.top, bounds.bottom) else nextPos.y
                explorerMarqueeRect = Rect(
                    left = minOf(explorerMarqueeStart.x, clampedX),
                    top = minOf(explorerMarqueeStart.y, clampedY),
                    right = maxOf(explorerMarqueeStart.x, clampedX),
                    bottom = maxOf(explorerMarqueeStart.y, clampedY)
                )
                explorerAutoScrollDelta = if (bounds != Rect.Zero && bounds.height > 120f) {
                    val edgeZone = 56f
                    when {
                        nextPos.y <= bounds.top + edgeZone -> {
                            val factor = ((bounds.top + edgeZone - nextPos.y) / edgeZone).coerceIn(0.25f, 1.35f)
                            -16f * factor
                        }
                        nextPos.y >= bounds.bottom - edgeZone -> {
                            val factor = ((nextPos.y - (bounds.bottom - edgeZone)) / edgeZone).coerceIn(0.25f, 1.35f)
                            16f * factor
                        }
                        else -> 0f
                    }
                } else 0f
            }
            refreshCursorAndHoverState()
            return
        }

        if (topEdgeShadeEnabled && !isLeftButtonHeld && !isDragActive && activeDragPayload == null) {
            if (newY <= 10f) {
                topEdgePullArmed = true
                topEdgePullAccumY = 0f
            } else if (topEdgePullArmed) {
                if (delta.y > 0f) {
                    topEdgePullAccumY += delta.y * sensitivity
                    if (topEdgePullAccumY >= 34f) {
                        topEdgePullArmed = false
                        topEdgePullAccumY = 0f
                        val nowMs = uptimeClock()
                        if (nowMs - lastTopEdgeTriggerMs > 900L) {
                            lastTopEdgeTriggerMs = nowMs
                            onTopEdgeShadePull?.invoke()
                        }
                    }
                } else if (delta.y < -6f || newY > 120f) {
                    topEdgePullArmed = false
                    topEdgePullAccumY = 0f
                }
            }
        } else {
            topEdgePullArmed = false
            topEdgePullAccumY = 0f
        }

        val effectiveTarget = targetView ?: targetHostView
        val hasTarget = effectiveTarget != null || touchScheduler.acceptsNullTargetInTests

        if (isAutoScrollMode && effectiveTarget != null) {
            val dyFromAnchor = newY - autoScrollAnchor.y
            if (abs(dyFromAnchor) >= 10f) {
                val panDy = dyFromAnchor * 0.14f
                performWheelScrollStep(effectiveTarget, panDy)
            }
            refreshCursorAndHoverState()
            return
        }

        if (isLeftButtonHeld && hasTarget) {
            val now = uptimeClock()
            val delayMs = (leftHoldDownTime + 1L - now).coerceAtLeast(0L)
            scheduleSyntheticTouch(
                targetView = effectiveTarget,
                action = MotionEvent.ACTION_MOVE,
                windowPos = cursorPosition,
                downTime = leftHoldDownTime,
                eventTime = maxOf(leftHoldDownTime + 1L, now + delayMs),
                delayMs = delayMs
            )
        } else if (isDragActive && activeDragPayload == null && hasTarget) {
            val now = uptimeClock()
            val delayMs = (dragDownTime + 1L - now).coerceAtLeast(0L)
            scheduleSyntheticTouch(
                targetView = effectiveTarget,
                action = MotionEvent.ACTION_MOVE,
                windowPos = cursorPosition,
                downTime = dragDownTime,
                eventTime = maxOf(dragDownTime + 1L, now + delayMs),
                delayMs = delayMs
            )
        } else if (effectiveTarget != null) {
            val now = uptimeClock()
            if (now - lastHoverDispatchMs >= 40L) {
                lastHoverDispatchMs = now
                val overBrowser = windowRegions.values.any { (_, rect, target) ->
                    target.appType == DesktopAppType.BROWSER && rect.contains(cursorPosition)
                }
                if (overBrowser) {
                    val webView = findDeepestViewByClass(
                        effectiveTarget.rootView ?: effectiveTarget,
                        cursorPosition,
                        WebView::class.java
                    )
                    if (webView != null) {
                        val hoverPos = cursorPosition
                        touchScheduler.postDelayed(0L) {
                            dispatchSyntheticHover(webView, hoverPos)
                        }
                    }
                }
            }
        }
        refreshCursorAndHoverState()
    }

    fun performMiddleClick(targetView: View?) {
        val pos = cursorPosition
        if (trackpadBounds.contains(pos)) return

        val tabHit = browserTabRegions.values.firstOrNull { (rect, _) -> rect.contains(pos) }
        if (tabHit != null) {
            tabHit.second.invoke()
            refreshCursorAndHoverState()
            return
        }

        val taskbarHit = taskbarWindowRegions.values.firstOrNull { (rect, _) -> rect.contains(pos) }
        if (taskbarHit != null && onMiddleClickTaskbarWindow != null) {
            onMiddleClickTaskbarWindow?.invoke(taskbarHit.second)
            refreshCursorAndHoverState()
            return
        }

        toggleAutoScrollMiddleClick(targetView)
    }

    fun tickAutoScrollStep(targetView: View?) {
        if (!isAutoScrollMode || targetView == null) return
        val dyFromAnchor = cursorPosition.y - autoScrollAnchor.y
        if (abs(dyFromAnchor) >= 12f) {
            val panDy = (dyFromAnchor * 0.12f).coerceIn(-36f, 36f)
            performWheelScrollStep(targetView, panDy)
        }
    }

    fun clearCursorTrails() {
        if (cursorTrailPoints.isNotEmpty()) {
            cursorTrailPoints = emptyList()
        }
    }

    fun toggleAutoScrollMiddleClick(targetView: View?) {
        if (isAutoScrollMode) {
            isAutoScrollMode = false
            endWheelScroll(targetView)
        } else {
            val pos = cursorPosition
            if (trackpadBounds.contains(pos)) return
            isAutoScrollMode = true
            autoScrollAnchor = pos
        }
        refreshCursorAndHoverState()
    }

    fun exitAutoScrollIfActive(targetView: View?) {
        if (isAutoScrollMode) {
            isAutoScrollMode = false
            endWheelScroll(targetView)
            refreshCursorAndHoverState()
        }
    }

    fun beginLeftPress(targetView: View?) {
        val effectiveTarget = targetView ?: targetHostView
        if (effectiveTarget == null && !touchScheduler.acceptsNullTargetInTests) return
        if (isAutoScrollMode) {
            exitAutoScrollIfActive(effectiveTarget)
            return
        }
        val pos = cursorPosition
        if (trackpadBounds.contains(pos)) return
        if (isDragActive) {
            toggleDragLock(effectiveTarget)
            return
        }

        val topWindow = windowRegions.values
            .filter { (_, rect, _) -> rect.contains(pos) }
            .maxByOrNull { it.first }

        if (activeDragPayload == null) {
            if (topWindow == null && workspaceBounds.contains(pos)) {
                val hitsShortcut = shortcutRegions.values.any { (rect, _) -> rect.contains(pos) }
                if (!hitsShortcut) {
                    isLeftButtonHeld = true
                    isDesktopMarqueeActive = true
                    desktopMarqueeStart = pos
                    marqueeSelectionRect = Rect(pos, pos)
                    refreshCursorAndHoverState()
                    return
                }
            } else if (topWindow?.third?.appType == DesktopAppType.FILE_EXPLORER &&
                !explorerHasModalOpen &&
                explorerContentBounds != Rect.Zero &&
                explorerContentBounds.contains(pos)
            ) {
                val hitItem = fileExplorerItemRegions.values.firstOrNull { (rect, _) -> rect.contains(pos) }?.second
                val hitsSelectedForPayloadDrag = hitItem != null && hitItem.path in selectedFileExplorerPaths
                if (isExplorerBoxSelectArmed || !hitsSelectedForPayloadDrag) {
                    isLeftButtonHeld = true
                    isExplorerMarqueeActive = true
                    explorerMarqueeStart = pos
                    explorerMarqueeRect = null
                    explorerAutoScrollDelta = 0f
                    refreshCursorAndHoverState()
                    return
                }
            }
        }

        val now = uptimeClock()
        val startDelay = if (pendingEndAtMs > now) (pendingEndAtMs - now + 12L) else 0L
        leftHoldDownTime = now + startDelay
        isLeftButtonHeld = true
        scheduleSyntheticTouch(
            targetView = effectiveTarget,
            action = MotionEvent.ACTION_DOWN,
            windowPos = pos,
            downTime = leftHoldDownTime,
            eventTime = leftHoldDownTime,
            delayMs = startDelay
        )
        refreshCursorAndHoverState()
    }

    fun endLeftPress(targetView: View?) {
        val effectiveTarget = targetView ?: targetHostView
        if (!isLeftButtonHeld) return
        isLeftButtonHeld = false
        if (isDesktopMarqueeActive) {
            isDesktopMarqueeActive = false
            val rect = marqueeSelectionRect
            marqueeSelectionRect = null
            val wasSimpleClick = rect == null || (rect.width < 8f && rect.height < 8f)
            if (wasSimpleClick && (effectiveTarget != null || touchScheduler.acceptsNullTargetInTests)) {
                performLeftClick(effectiveTarget)
                return
            }
            refreshCursorAndHoverState()
            return
        }
        if (isExplorerMarqueeActive) {
            isExplorerMarqueeActive = false
            val rect = explorerMarqueeRect
            explorerMarqueeRect = null
            explorerAutoScrollDelta = 0f
            val wasSimpleClick = rect == null || (rect.width < 12f && rect.height < 12f)
            if (wasSimpleClick && (effectiveTarget != null || touchScheduler.acceptsNullTargetInTests)) {
                performLeftClick(effectiveTarget)
                return
            }
            refreshCursorAndHoverState()
            return
        }
        if (activeDragPayload != null) {
            isDragActive = false
        }
        if (effectiveTarget != null || touchScheduler.acceptsNullTargetInTests) {
            val pos = cursorPosition
            lastClickPosition = pos
            lastClickTimestamp = System.currentTimeMillis()
            val now = uptimeClock()
            val minUpTime = leftHoldDownTime + 14L
            val releaseDelay = (minUpTime - now).coerceAtLeast(0L)
            val upEventTime = maxOf(minUpTime, now + releaseDelay)
            pendingEndAtMs = upEventTime
            scheduleSyntheticTouch(
                targetView = effectiveTarget,
                action = MotionEvent.ACTION_UP,
                windowPos = pos,
                downTime = leftHoldDownTime,
                eventTime = upEventTime,
                delayMs = releaseDelay
            )
        }
        refreshCursorAndHoverState()
    }

    fun performLeftClick(targetView: View?) {
        val effectiveTarget = targetView ?: targetHostView
        if (effectiveTarget == null && !touchScheduler.acceptsNullTargetInTests) return
        if (isAutoScrollMode) {
            exitAutoScrollIfActive(effectiveTarget)
            return
        }
        if (isDragActive) {
            toggleDragLock(effectiveTarget)
            return
        }
        val pos = cursorPosition
        if (trackpadBounds.contains(pos)) return

        lastClickPosition = pos
        lastClickTimestamp = System.currentTimeMillis()

        val now = uptimeClock()
        val startDelay = if (pendingEndAtMs > now) (pendingEndAtMs - now + 12L) else 0L
        val downTime = now + startDelay
        val upDelay = startDelay + 18L
        val upEventTime = downTime + 18L
        pendingEndAtMs = upEventTime

        scheduleSyntheticTouch(
            targetView = effectiveTarget,
            action = MotionEvent.ACTION_DOWN,
            windowPos = pos,
            downTime = downTime,
            eventTime = downTime,
            delayMs = startDelay
        )
        scheduleSyntheticTouch(
            targetView = effectiveTarget,
            action = MotionEvent.ACTION_UP,
            windowPos = pos,
            downTime = downTime,
            eventTime = upEventTime,
            delayMs = upDelay
        )
        refreshCursorAndHoverState()
    }

    fun performDoubleClick(targetView: View?) {
        val effectiveTarget = targetView ?: targetHostView
        if (effectiveTarget == null && !touchScheduler.acceptsNullTargetInTests) return
        performLeftClick(effectiveTarget)
        performLeftClick(effectiveTarget)
    }

    fun performWheelScrollStep(
        targetView: View?,
        dragAmountPx: Float,
        scrollInactiveWindows: Boolean = true
    ): Boolean {
        if (targetView == null || dragAmountPx == 0f) return false
        val pos = cursorPosition
        if (trackpadBounds.contains(pos)) return false
        val lineScale = wheelScrollLines.coerceIn(1, 8) / 3f
        val scaledDrag = dragAmountPx * lineScale

        // 1. Check if a WebView sits directly beneath the virtual cursor (works on inactive windows too!)
        val webViewUnderCursor = findDeepestViewByClass(
            targetView.rootView ?: targetView,
            pos,
            WebView::class.java
        )
        if (webViewUnderCursor != null) {
            val beforeY = webViewUnderCursor.scrollY
            val vScroll = (-scaledDrag / 14f).coerceIn(-8f, 8f)
            val sent = dispatchMouseWheelScrollToView(webViewUnderCursor, pos, vScroll)
            val dyPx = (scaledDrag * 2.6f).roundToInt()
            if (dyPx != 0 && webViewUnderCursor.scrollY == beforeY) {
                val dir = if (dyPx > 0) 1 else -1
                if (webViewUnderCursor.canScrollVertically(dir)) {
                    webViewUnderCursor.scrollBy(0, dyPx)
                    return true
                }
            }
            if (sent || webViewUnderCursor.scrollY != beforeY) return true
        }

        // 2. Dispatch mouse hover + mouse ACTION_SCROLL into Compose / root view at cursorPosition
        if (scrollInactiveWindows || hoveredWindowId == null) {
            dispatchSyntheticHover(targetView, pos)
            val vScroll = (-scaledDrag / 15f).coerceIn(-8f, 8f)
            if (dispatchMouseWheelScrollToView(targetView, pos, vScroll)) {
                return true
            }
        }

        // 3. Smooth multi-frame touch drag fallback across touchSlop for touch-only views
        val minY = 16f
        val maxY = (screenBounds.height - 20f).coerceAtLeast(36f)
        if (!isWheelTouchDragging) {
            isWheelTouchDragging = true
            wheelTouchDownTime = uptimeClock()
            wheelTouchCurrentY = pos.y.coerceIn(minY, maxY)
            scheduleSyntheticTouch(
                targetView = targetView,
                action = MotionEvent.ACTION_DOWN,
                windowPos = Offset(pos.x, wheelTouchCurrentY),
                downTime = wheelTouchDownTime,
                eventTime = wheelTouchDownTime,
                delayMs = 0L
            )
            val slopNudge = if (scaledDrag > 0f) -26f else 26f
            wheelTouchCurrentY = (wheelTouchCurrentY + slopNudge).coerceIn(minY, maxY)
            scheduleSyntheticTouch(
                targetView = targetView,
                action = MotionEvent.ACTION_MOVE,
                windowPos = Offset(pos.x, wheelTouchCurrentY),
                downTime = wheelTouchDownTime,
                eventTime = wheelTouchDownTime + 1L,
                delayMs = 1L
            )
        }

        val nextY = wheelTouchCurrentY - (scaledDrag * 2.4f)
        if (nextY < minY || nextY > maxY) {
            val prevDown = wheelTouchDownTime
            val prevEndTime = maxOf(prevDown + 2L, uptimeClock())
            scheduleSyntheticTouch(
                targetView = targetView,
                action = MotionEvent.ACTION_UP,
                windowPos = Offset(pos.x, wheelTouchCurrentY),
                downTime = prevDown,
                eventTime = prevEndTime,
                delayMs = 0L
            )
            wheelTouchDownTime = prevEndTime + 6L
            wheelTouchCurrentY = pos.y.coerceIn(minY, maxY)
            scheduleSyntheticTouch(
                targetView = targetView,
                action = MotionEvent.ACTION_DOWN,
                windowPos = Offset(pos.x, wheelTouchCurrentY),
                downTime = wheelTouchDownTime,
                eventTime = wheelTouchDownTime,
                delayMs = 6L
            )
        } else {
            wheelTouchCurrentY = nextY
            val now = uptimeClock()
            val delayMs = (wheelTouchDownTime + 2L - now).coerceAtLeast(0L)
            scheduleSyntheticTouch(
                targetView = targetView,
                action = MotionEvent.ACTION_MOVE,
                windowPos = Offset(pos.x, wheelTouchCurrentY),
                downTime = wheelTouchDownTime,
                eventTime = maxOf(wheelTouchDownTime + 2L, now + delayMs),
                delayMs = delayMs
            )
        }
        return true
    }

    fun endWheelScroll(targetView: View?) {
        if (isWheelTouchDragging) {
            isWheelTouchDragging = false
            if (targetView != null) {
                val now = uptimeClock()
                val minUp = wheelTouchDownTime + 4L
                val delayMs = (minUp - now).coerceAtLeast(0L)
                val endTime = maxOf(minUp, now + delayMs)
                scheduleSyntheticTouch(
                    targetView = targetView,
                    action = MotionEvent.ACTION_UP,
                    windowPos = Offset(cursorPosition.x, wheelTouchCurrentY),
                    downTime = wheelTouchDownTime,
                    eventTime = endTime,
                    delayMs = delayMs
                )
            }
        }
    }

    fun performScroll(targetView: View?, verticalDeltaPx: Float) {
        performWheelScrollStep(targetView, -verticalDeltaPx)
        endWheelScroll(targetView)
    }

    fun performWheelHorizontalTilt(
        isForward: Boolean,
        targetView: View?,
        scrollInactiveWindows: Boolean = true
    ): Boolean {
        val pos = cursorPosition
        val topWin = windowRegions.values
            .filter { (_, rect, _) -> rect.contains(pos) }
            .maxByOrNull { it.first }
            ?.third

        if (topWin?.appType == DesktopAppType.BROWSER) {
            val actions = browserActionsMap[topWin.windowId]
            if (actions != null) {
                if (isForward && actions.canGoForward()) {
                    actions.goForward()
                    return true
                } else if (!isForward && actions.canGoBack()) {
                    actions.goBack()
                    return true
                }
            }
        }

        if (topWin?.appType == DesktopAppType.FILE_EXPLORER) {
            if (isForward) onWheelTiltForward?.invoke() else onWheelTiltBack?.invoke()
            return true
        }

        val effectiveTarget = targetView ?: targetHostView
        if (effectiveTarget != null && (scrollInactiveWindows || hoveredWindowId == null)) {
            dispatchMouseHorizontalScrollToView(effectiveTarget, pos, if (isForward) 1.5f else -1.5f)
        }
        if (isForward) onWheelTiltForward?.invoke() else onWheelTiltBack?.invoke()
        return true
    }

    private fun dispatchMouseHorizontalScrollToView(targetView: View, windowPos: Offset, hScrollValue: Float): Boolean {
        val loc = IntArray(2)
        targetView.getLocationInWindow(loc)
        val localX = (windowPos.x - loc[0]).coerceIn(0f, targetView.width.toFloat().coerceAtLeast(1f))
        val localY = (windowPos.y - loc[1]).coerceIn(0f, targetView.height.toFloat().coerceAtLeast(1f))
        val now = uptimeClock()
        val pointerProps = arrayOf(
            MotionEvent.PointerProperties().apply {
                id = 0
                toolType = MotionEvent.TOOL_TYPE_MOUSE
            }
        )
        val pointerCoords = arrayOf(
            MotionEvent.PointerCoords().apply {
                x = localX
                y = localY
                setAxisValue(MotionEvent.AXIS_HSCROLL, hScrollValue)
            }
        )
        val event = runCatching {
            MotionEvent.obtain(
                now,
                now,
                MotionEvent.ACTION_SCROLL,
                1,
                pointerProps,
                pointerCoords,
                0,
                0,
                1f,
                1f,
                0,
                0,
                InputDevice.SOURCE_MOUSE,
                0
            )
        }.getOrNull() ?: return false

        isDispatchingSyntheticEvent = true
        return try {
            targetView.dispatchGenericMotionEvent(event)
        } finally {
            isDispatchingSyntheticEvent = false
            event.recycle()
        }
    }

    private fun <T : View> findDeepestViewByClass(root: View, windowPos: Offset, targetClass: Class<T>): T? {
        if (root.visibility != View.VISIBLE) return null
        val loc = IntArray(2)
        root.getLocationInWindow(loc)
        val left = loc[0].toFloat()
        val top = loc[1].toFloat()
        val right = left + root.width
        val bottom = top + root.height
        if (windowPos.x < left || windowPos.x > right || windowPos.y < top || windowPos.y > bottom) {
            return null
        }
        if (root is ViewGroup) {
            for (i in root.childCount - 1 downTo 0) {
                val child = root.getChildAt(i) ?: continue
                val found = findDeepestViewByClass(child, windowPos, targetClass)
                if (found != null) return found
            }
        }
        return if (targetClass.isInstance(root)) targetClass.cast(root) else null
    }

    private fun dispatchMouseWheelScrollToView(targetView: View, windowPos: Offset, vScrollValue: Float): Boolean {
        val loc = IntArray(2)
        targetView.getLocationInWindow(loc)
        val localX = (windowPos.x - loc[0]).coerceIn(0f, targetView.width.toFloat().coerceAtLeast(1f))
        val localY = (windowPos.y - loc[1]).coerceIn(0f, targetView.height.toFloat().coerceAtLeast(1f))

        val now = uptimeClock()
        val pointerProps = arrayOf(
            MotionEvent.PointerProperties().apply {
                id = 0
                toolType = MotionEvent.TOOL_TYPE_MOUSE
            }
        )
        val pointerCoords = arrayOf(
            MotionEvent.PointerCoords().apply {
                x = localX
                y = localY
                setAxisValue(MotionEvent.AXIS_VSCROLL, vScrollValue)
            }
        )
        val event = runCatching {
            MotionEvent.obtain(
                now,
                now,
                MotionEvent.ACTION_SCROLL,
                1,
                pointerProps,
                pointerCoords,
                0,
                0,
                1f,
                1f,
                0,
                0,
                InputDevice.SOURCE_MOUSE,
                0
            )
        }.getOrNull() ?: return false

        isDispatchingSyntheticEvent = true
        return try {
            targetView.dispatchGenericMotionEvent(event)
        } finally {
            isDispatchingSyntheticEvent = false
            event.recycle()
        }
    }

    private fun dispatchSyntheticHover(targetView: View, windowPos: Offset) {
        val loc = IntArray(2)
        targetView.getLocationInWindow(loc)
        val localX = (windowPos.x - loc[0]).coerceAtLeast(0f)
        val localY = (windowPos.y - loc[1]).coerceAtLeast(0f)
        val now = uptimeClock()
        val pointerProps = arrayOf(
            MotionEvent.PointerProperties().apply {
                id = 0
                toolType = MotionEvent.TOOL_TYPE_MOUSE
            }
        )
        val pointerCoords = arrayOf(
            MotionEvent.PointerCoords().apply {
                x = localX
                y = localY
            }
        )
        val hoverEvent = runCatching {
            MotionEvent.obtain(
                now,
                now,
                MotionEvent.ACTION_HOVER_MOVE,
                1,
                pointerProps,
                pointerCoords,
                0,
                0,
                1f,
                1f,
                0,
                0,
                InputDevice.SOURCE_MOUSE,
                0
            )
        }.getOrNull() ?: return

        isDispatchingSyntheticEvent = true
        try {
            targetView.dispatchGenericMotionEvent(hoverEvent)
        } finally {
            isDispatchingSyntheticEvent = false
            hoverEvent.recycle()
        }
    }

    fun toggleDragLock(targetView: View?) {
        val effectiveTarget = targetView ?: targetHostView
        if (effectiveTarget == null && !touchScheduler.acceptsNullTargetInTests) {
            isDragActive = false
            activeDragPayload = null
            refreshCursorAndHoverState()
            return
        }
        val pos = cursorPosition
        if (trackpadBounds.contains(pos) && !isDragActive) return

        val now = uptimeClock()
        if (!isDragActive) {
            val startDelay = if (pendingEndAtMs > now) (pendingEndAtMs - now + 12L) else 0L
            dragDownTime = now + startDelay
            isDragActive = true
            scheduleSyntheticTouch(
                targetView = effectiveTarget,
                action = MotionEvent.ACTION_DOWN,
                windowPos = pos,
                downTime = dragDownTime,
                eventTime = dragDownTime,
                delayMs = startDelay
            )
        } else {
            isDragActive = false
            val minUp = dragDownTime + 14L
            val releaseDelay = (minUp - now).coerceAtLeast(0L)
            val upTime = maxOf(minUp, now + releaseDelay)
            pendingEndAtMs = upTime
            scheduleSyntheticTouch(
                targetView = effectiveTarget,
                action = MotionEvent.ACTION_UP,
                windowPos = pos,
                downTime = dragDownTime,
                eventTime = upTime,
                delayMs = releaseDelay
            )
        }
        refreshCursorAndHoverState()
    }

    fun cancelDragIfNeeded(targetView: View?) {
        val effectiveTarget = targetView ?: targetHostView
        val hasTarget = effectiveTarget != null || touchScheduler.acceptsNullTargetInTests
        touchScheduler.cancelPending()
        pendingEndAtMs = 0L
        val now = uptimeClock()
        if (isLeftButtonHeld && hasTarget) {
            scheduleSyntheticTouch(
                targetView = effectiveTarget,
                action = MotionEvent.ACTION_CANCEL,
                windowPos = cursorPosition,
                downTime = leftHoldDownTime,
                eventTime = maxOf(leftHoldDownTime + 1L, now),
                delayMs = 0L
            )
        }
        isLeftButtonHeld = false
        isRightButtonHeld = false
        isMiddleButtonHeld = false
        if (isDragActive && hasTarget) {
            scheduleSyntheticTouch(
                targetView = effectiveTarget,
                action = MotionEvent.ACTION_CANCEL,
                windowPos = cursorPosition,
                downTime = dragDownTime,
                eventTime = maxOf(dragDownTime + 1L, now),
                delayMs = 0L
            )
        }
        if (isWheelTouchDragging && hasTarget) {
            scheduleSyntheticTouch(
                targetView = effectiveTarget,
                action = MotionEvent.ACTION_CANCEL,
                windowPos = Offset(cursorPosition.x, wheelTouchCurrentY),
                downTime = wheelTouchDownTime,
                eventTime = maxOf(wheelTouchDownTime + 1L, now),
                delayMs = 0L
            )
        }
        isWheelTouchDragging = false
        isDragActive = false
        isDesktopMarqueeActive = false
        isExplorerMarqueeActive = false
        isOverDesktopDropHotZone = false
        activeDragPayload = null
        windowEdgeSnapPreview = null
        marqueeSelectionRect = null
        explorerMarqueeRect = null
        explorerAutoScrollDelta = 0f
        refreshCursorAndHoverState()
    }

    fun resetOverlayInteraction(targetView: View?) {
        cancelDragIfNeeded(targetView)
        isAutoScrollMode = false
        isWheelVolumeMode = false
        isMouseOverlayInteractive = false
        isStrictShieldActive = false
        isRepositionOverlayActive = false
        repositionBannerBounds = Rect.Zero
        trackpadBounds = Rect.Zero
        cursorTrailPoints = emptyList()
        hoveredTaskbarWindow = null
        hoveredMaximizeWindow = null
        hoveredTooltip = null
        hoveredShortcutId = null
        hoveredFileExplorerPath = null
        hoveredWindowId = null
        hoverMaxCandidateId = null
        dragHoverTaskbarCandidateId = null
        tooltipCandidateId = null
        refreshCursorAndHoverState()
    }

    private fun scheduleSyntheticTouch(
        targetView: View?,
        action: Int,
        windowPos: Offset,
        downTime: Long,
        eventTime: Long,
        delayMs: Long
    ) {
        val spec = SyntheticTouchSpec(
            action = action,
            windowPos = windowPos,
            downTimeMs = downTime,
            eventTimeMs = eventTime
        )
        touchScheduler.postDelayed(delayMs) {
            touchScheduler.dispatchTouch(targetView, spec)
        }
    }
}
