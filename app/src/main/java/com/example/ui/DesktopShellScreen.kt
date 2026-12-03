package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DesktopAppType
import com.example.model.DesktopGridSlot
import com.example.model.DesktopIconSize
import com.example.model.DesktopSessionPhase
import com.example.model.DesktopSortMode
import com.example.model.DragPayload
import com.example.model.FileItemNode
import com.example.model.FileMimeCategory
import com.example.model.GlobalSearchKind
import com.example.model.PermissionActionType
import com.example.model.PermissionStatusItem
import com.example.model.RightClickTarget
import com.example.model.ShutdownExitMode
import com.example.model.WindowSnapMode
import com.example.model.computeShouldShowBootLockGate
import com.example.model.filterWindowsForDesktop
import com.example.system.SystemLockController
import com.example.ui.apps.AppDrawerWindow
import com.example.ui.apps.BitLockerVaultWindow
import com.example.ui.apps.CalculatorWindow
import com.example.ui.apps.CalendarWindow
import com.example.ui.apps.CameraWindow
import com.example.ui.apps.ClipboardHistoryWindow
import com.example.ui.apps.ClockWindow
import com.example.ui.apps.DeskBrowserWindow
import com.example.ui.apps.DeskCodeEditorWindow
import com.example.ui.apps.DesktopPinnedStickyNoteCard
import com.example.ui.apps.FileExplorerWindow
import com.example.ui.apps.GalleryMediaWindow
import com.example.ui.apps.GroupPolicyWindow
import com.example.ui.apps.MediaViewerWindow
import com.example.ui.apps.NotepadWindow
import com.example.ui.apps.PaintStudioWindow
import com.example.ui.apps.PermissionsHubWindow
import com.example.ui.apps.RecycleBinWindow
import com.example.ui.apps.SettingsWindow
import com.example.ui.apps.SnippingToolWindow
import com.example.ui.apps.StickyNotesWindow
import com.example.ui.apps.SystemMonitorWindow
import com.example.ui.apps.TaskManagerWindow
import com.example.ui.apps.TerminalWindow
import com.example.ui.components.AltTabSwitcherOverlay
import com.example.ui.components.BootLockGateOverlay
import com.example.ui.components.CalendarFlyoutOverlay
import com.example.ui.components.ControlCenterOverlay
import com.example.ui.components.CursorHoverTooltipOverlay
import com.example.ui.components.DesktopDropChoiceDialog
import com.example.ui.components.DesktopDropHotZoneBanner
import com.example.ui.components.DesktopMouseOverlayLayer
import com.example.ui.components.DesktopTaskbar
import com.example.ui.components.DesktopWallpaper
import com.example.ui.components.DesktopWindowFrame
import com.example.ui.components.DragPayloadGhostPill
import com.example.ui.components.DrawableAppIcon
import com.example.ui.components.HiddenTrayFlyout
import com.example.ui.components.InsideGuardNoticeDialog
import com.example.ui.components.LocalOsMouseController
import com.example.ui.components.LocalOsOverlayHost
import com.example.ui.components.LocalSnapToDefaultButton
import com.example.ui.components.MarqueeSelectionOverlay
import com.example.ui.components.OsInWindowDialog
import com.example.ui.components.OsInWindowDropdownMenu
import com.example.ui.components.OsMenuItem
import com.example.ui.components.OsOverlayHostState
import com.example.ui.components.OsOverlayPortalHost
import com.example.ui.components.OsToastNotificationBanner
import com.example.ui.components.PcBootSplashScreen
import com.example.ui.components.QuickShortcutBarOverlay
import com.example.ui.components.RunCommandDialog
import com.example.ui.components.ShutdownDialogAndOverlay
import com.example.ui.components.StartMenuOverlay
import com.example.ui.components.TaskViewOverlay
import com.example.ui.components.VolumeOsdOverlay
import com.example.ui.components.WidgetsFlyoutOverlay
import com.example.ui.components.Win11ContextMenuActionRow
import com.example.ui.components.Win11ContextQuickAction
import com.example.ui.components.Win11FluentButton
import com.example.ui.components.Win11OobeWizard
import com.example.ui.components.Win11ShortcutHintText
import com.example.ui.components.Win11SignInScreen
import com.example.ui.components.Win11SnapLayoutsPopup
import com.example.ui.components.Win11TaskbarLivePreviewPopup
import com.example.ui.components.Win11TextBox
import com.example.ui.components.WindowEdgeSnapPreviewOverlay
import com.example.ui.components.appColorForType
import com.example.ui.components.appIconForType
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoolGray
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeskDroidTheme
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.IceWhite
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LocalWin11Palette
import com.example.ui.theme.NightLightAmber
import com.example.ui.theme.ShutdownRed
import com.example.viewmodel.DeskDroidViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private data class DesktopShortcut(
    val id: String,
    val label: String,
    val appType: DesktopAppType? = null,
    val packageName: String? = null,
    val filePath: String? = null,
    val isDirectory: Boolean = false,
    val category: FileMimeCategory = FileMimeCategory.OTHER,
    val isRealDesktopFile: Boolean = false,
    val isPinnedFileShortcut: Boolean = false,
    val isShutdown: Boolean = false
)

private fun desktopFileIconAndTint(category: FileMimeCategory, isDir: Boolean): Pair<ImageVector, Color> {
    if (isDir) return Icons.Rounded.Folder to AmberWarning
    return when (category) {
        FileMimeCategory.FOLDER -> Icons.Rounded.Folder to AmberWarning
        FileMimeCategory.IMAGE -> Icons.Rounded.Image to Color(0xFFA78BFA)
        FileMimeCategory.VIDEO -> Icons.Rounded.VideoFile to Color(0xFFF472B6)
        FileMimeCategory.AUDIO -> Icons.Rounded.AudioFile to EmeraldSuccess
        FileMimeCategory.TEXT -> Icons.Rounded.Description to CyanAccent
        FileMimeCategory.APK -> Icons.Rounded.Android to Color(0xFF34D399)
        FileMimeCategory.ARCHIVE -> Icons.Rounded.Archive to IndigoAccent
        FileMimeCategory.OTHER -> Icons.Rounded.InsertDriveFile to CoolGray
    }
}

@Composable
fun DesktopShellScreen(
    viewModel: DeskDroidViewModel,
    onRequestShutdownExit: suspend (ShutdownExitMode) -> Boolean
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val density = LocalDensity.current
    val rootView = LocalView.current

    val sessionPhase by viewModel.sessionPhase.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val windows by viewModel.windows.collectAsStateWithLifecycle()
    val isStartMenuOpen by viewModel.isStartMenuOpen.collectAsStateWithLifecycle()
    val isControlCenterOpen by viewModel.isControlCenterOpen.collectAsStateWithLifecycle()
    val isCalendarOpen by viewModel.isCalendarFlyoutOpen.collectAsStateWithLifecycle()
    val isTaskViewOpen by viewModel.isTaskViewOpen.collectAsStateWithLifecycle()
    val isWidgetsOpen by viewModel.isWidgetsOpen.collectAsStateWithLifecycle()
    val isHiddenTrayOpen by viewModel.isHiddenTrayOpen.collectAsStateWithLifecycle()
    val recommendedItems by viewModel.recommendedItems.collectAsStateWithLifecycle()
    val isShutdownDialogOpen by viewModel.isShutdownDialogOpen.collectAsStateWithLifecycle()
    val isShuttingDown by viewModel.isShuttingDown.collectAsStateWithLifecycle()
    val isShutdownInProgress by viewModel.isShutdownInProgress.collectAsStateWithLifecycle()
    val desktopSortMode by viewModel.desktopSortMode.collectAsStateWithLifecycle()
    val insideGuardNotice by viewModel.insideGuardNotice.collectAsStateWithLifecycle()
    val pendingBlockedPackage by viewModel.pendingBlockedPackage.collectAsStateWithLifecycle()
    val volumeFraction by viewModel.volumeFraction.collectAsStateWithLifecycle()
    val isVolumeHudVisible by viewModel.isVolumeHudVisible.collectAsStateWithLifecycle()
    val brightnessFraction by viewModel.brightnessFraction.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val galleryMedia by viewModel.galleryMedia.collectAsStateWithLifecycle()
    val isLoadingGallery by viewModel.isLoadingGallery.collectAsStateWithLifecycle()
    val currentDir by viewModel.currentDirectory.collectAsStateWithLifecycle()
    val files by viewModel.files.collectAsStateWithLifecycle()
    val desktopFiles by viewModel.desktopFiles.collectAsStateWithLifecycle()
    val isMouseRepositionMode by viewModel.isMouseRepositionMode.collectAsStateWithLifecycle()
    val recycleEntries by viewModel.recycleEntries.collectAsStateWithLifecycle()
    val clipboardPath by viewModel.clipboardFilePath.collectAsStateWithLifecycle()
    val fileStatus by viewModel.fileStatusMessage.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val telemetryHistory by viewModel.telemetryHistory.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val browserTabs by viewModel.browserTabs.collectAsStateWithLifecycle()
    val activeBrowserTabId by viewModel.activeBrowserTabId.collectAsStateWithLifecycle()
    val notepadText by viewModel.notepadContent.collectAsStateWithLifecycle()
    val notepadPath by viewModel.notepadFilePath.collectAsStateWithLifecycle()
    val notepadTabs by viewModel.notepadTabs.collectAsStateWithLifecycle()
    val activeNotepadTabId by viewModel.activeNotepadTabId.collectAsStateWithLifecycle()
    val codeWorkspaceRoot by viewModel.codeWorkspaceRoot.collectAsStateWithLifecycle()
    val codeWorkspaceFiles by viewModel.codeWorkspaceFiles.collectAsStateWithLifecycle()
    val codeEditorTabs by viewModel.codeEditorTabs.collectAsStateWithLifecycle()
    val activeCodeTabId by viewModel.activeCodeTabId.collectAsStateWithLifecycle()
    val clipboardFilePaths by viewModel.clipboardFilePaths.collectAsStateWithLifecycle()
    val isAltTabOpen by viewModel.isAltTabOpen.collectAsStateWithLifecycle()
    val altTabSelectedIndex by viewModel.altTabSelectedIndex.collectAsStateWithLifecycle()
    val terminalUiState by viewModel.terminalUiState.collectAsStateWithLifecycle()
    val pendingTerminalPermission by viewModel.pendingTerminalPermission.collectAsStateWithLifecycle()
    val virtualDesktops by viewModel.virtualDesktops.collectAsStateWithLifecycle()
    val activeDesktopIndex by viewModel.activeDesktopIndex.collectAsStateWithLifecycle()
    val explorerTabs by viewModel.explorerTabs.collectAsStateWithLifecycle()
    val activeExplorerTabId by viewModel.activeExplorerTabId.collectAsStateWithLifecycle()
    val selectedExplorerPaths by viewModel.selectedExplorerPaths.collectAsStateWithLifecycle()
    val explorerPickerRequest by viewModel.explorerPickerRequest.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val livePhoneNotifications by viewModel.livePhoneNotifications.collectAsStateWithLifecycle()
    val activeToastNotification by viewModel.activeToastNotification.collectAsStateWithLifecycle()
    val isRunDialogOpen by viewModel.isRunDialogOpen.collectAsStateWithLifecycle()
    val requestedSettingsTab by viewModel.requestedSettingsTab.collectAsStateWithLifecycle()
    val vaultEntries by viewModel.vaultEntries.collectAsStateWithLifecycle()
    val vaultStatusMessage by viewModel.vaultStatusMessage.collectAsStateWithLifecycle()
    val latestScreenshotPath by viewModel.latestScreenshotPath.collectAsStateWithLifecycle()
    val recentScreenshots by viewModel.recentScreenshots.collectAsStateWithLifecycle()
    val globalFileSearchHits by viewModel.globalFileSearchHits.collectAsStateWithLifecycle()
    var startSearchQuery by remember { mutableStateOf("") }

    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val isImeOpen = imeBottomPx > navBottomPx + 40

    LaunchedEffect(preferences.isFloatingMouseVisible) {
        if (!preferences.isFloatingMouseVisible) {
            viewModel.mouseController.updateTrackpadBounds(Rect.Zero)
        }
    }

    LaunchedEffect(isControlCenterOpen) {
        if (!isControlCenterOpen) {
            viewModel.mouseController.updateControlCenterVolumeBounds(Rect.Zero)
        }
    }

    LaunchedEffect(viewModel.mouseController.isAutoScrollMode) {
        while (viewModel.mouseController.isAutoScrollMode) {
            viewModel.mouseController.tickAutoScrollStep(rootView)
            delay(16L)
        }
    }

    val trailPoints = viewModel.mouseController.cursorTrailPoints
    LaunchedEffect(trailPoints) {
        if (trailPoints.isNotEmpty()) {
            delay(220L)
            viewModel.mouseController.clearCursorTrails()
        }
    }

    val uiScope = rememberCoroutineScope()
    val osOverlayHost = remember { OsOverlayHostState() }
    var rootSizePx by remember { mutableStateOf(IntSize.Zero) }
    var rootBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var showDesktopContextMenu by remember { mutableStateOf(false) }
    var activeRightClickTarget by remember { mutableStateOf<RightClickTarget>(RightClickTarget.DesktopWallpaper) }
    var contextMenuAnchorPx by remember { mutableStateOf(Offset(140f, 120f)) }
    var showDesktopNewFolderDialog by remember { mutableStateOf(false) }
    var lastRuntimePermRequestMs by remember { mutableLongStateOf(0L) }
    var selectedShortcutIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var lastShortcutTapId by remember { mutableStateOf<String?>(null) }
    var lastShortcutTapMs by remember { mutableLongStateOf(0L) }
    var workspaceRootBounds by remember { mutableStateOf(Rect(0f, 0f, 1080f, 1800f)) }
    var shortcutBoundsMap by remember { mutableStateOf<Map<String, Rect>>(emptyMap()) }
    var renameFileTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var renamePinnedTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var propertiesInfo by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var pendingFolderDrop by remember { mutableStateOf<Triple<DragPayload, String, String>?>(null) }
    var expandedContextSubmenu by remember(showDesktopContextMenu) { mutableStateOf<String?>(null) }

    DisposableEffect(rootView, viewModel) {
        viewModel.mouseController.targetHostView = rootView
        viewModel.mouseController.onRightClickRequested = { target, anchor ->
            if (target is RightClickTarget.DesktopShortcutItem && target.id !in selectedShortcutIds) {
                selectedShortcutIds = setOf(target.id)
            }
            activeRightClickTarget = target
            contextMenuAnchorPx = anchor
            showDesktopContextMenu = true
        }
        onDispose {
            viewModel.mouseController.onRightClickRequested = null
        }
    }

    LaunchedEffect(sessionPhase) {
        if (sessionPhase != DesktopSessionPhase.DESKTOP) {
            showDesktopContextMenu = false
            osOverlayHost.dismissAll()
        }
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemState()
        viewModel.loadDirectory(currentDir)
    }

    fun launchSettingsSafely(intents: List<Intent>) {
        uiScope.launch {
            viewModel.markExternalLaunchInFlight()
            SystemLockController.launchSettingsWithFallback(
                activity = activity,
                context = context,
                fallbackIntents = intents,
                launcherCallback = { settingsLauncher.launch(it) }
            )
        }
    }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { resultMap ->
        val elapsedMs = System.currentTimeMillis() - lastRuntimePermRequestMs
        val hasDenied = resultMap.values.any { !it }
        viewModel.refreshSystemState()
        viewModel.loadDirectory(currentDir)
        // If Android auto-denied without showing a prompt (permanently denied), open App Permissions Settings
        if (hasDenied && elapsedMs < 400L) {
            launchSettingsSafely(SystemLockController.openAppDetailsIntents(context))
        }
    }

    var pendingJitAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val jitSinglePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.refreshSystemState()
        pendingJitAction?.invoke()
        pendingJitAction = null
    }

    fun runWithJitPermission(permission: String, action: () -> Unit) {
        if (SystemLockController.hasPermission(context, permission)) {
            action()
        } else {
            pendingJitAction = action
            jitSinglePermLauncher.launch(permission)
        }
    }

    LaunchedEffect(pendingTerminalPermission) {
        val perm = pendingTerminalPermission ?: return@LaunchedEffect
        viewModel.consumePendingTerminalPermission()
        runWithJitPermission(perm) {}
    }

    fun requestAllRuntimePermissions() {
        val perms = buildList {
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_IMAGES)
                add(Manifest.permission.READ_MEDIA_VIDEO)
                add(Manifest.permission.READ_MEDIA_AUDIO)
                add(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        }.toTypedArray()
        lastRuntimePermRequestMs = System.currentTimeMillis()
        runtimePermLauncher.launch(perms)
    }

    fun openPhoneAppPermissionsSettings() {
        launchSettingsSafely(SystemLockController.openAppDetailsIntents(context))
    }

    fun handlePermissionAction(item: PermissionStatusItem) {
        when (item.actionType) {
            PermissionActionType.RUNTIME_PERMISSION -> {
                if (item.isGranted || item.manifestPermissions.isEmpty()) {
                    openPhoneAppPermissionsSettings()
                } else {
                    lastRuntimePermRequestMs = System.currentTimeMillis()
                    runtimePermLauncher.launch(item.manifestPermissions.toTypedArray())
                }
            }
            PermissionActionType.ALL_FILES_ACCESS -> {
                launchSettingsSafely(SystemLockController.openAllFilesAccessIntents(context))
            }
            PermissionActionType.WRITE_SETTINGS -> {
                launchSettingsSafely(SystemLockController.openWriteSettingsIntents(context))
            }
            PermissionActionType.DEFAULT_LAUNCHER -> {
                launchSettingsSafely(SystemLockController.openDefaultLauncherIntents(context))
            }
            PermissionActionType.SCREEN_PINNING_LOCK -> {
                if (activity != null) {
                    if (SystemLockController.isInLockTaskMode(context)) {
                        viewModel.openShutdownPrompt()
                    } else {
                        SystemLockController.startStrictLockTask(activity)
                        viewModel.refreshSystemState()
                    }
                }
            }
            PermissionActionType.NOTIFICATION_LISTENER -> {
                launchSettingsSafely(SystemLockController.openNotificationListenerSettingsIntents())
            }
            PermissionActionType.ACCESSIBILITY_SHADE -> {
                launchSettingsSafely(SystemLockController.openAccessibilitySettingsIntents())
            }
            PermissionActionType.DEVICE_OWNER_GUIDE -> Unit
        }
    }

    fun requestDefaultLauncherAction() {
        launchSettingsSafely(SystemLockController.openDefaultLauncherIntents(context))
    }

    fun openHomeSettingsFallbackAction() {
        launchSettingsSafely(
            listOf(
                SystemLockController.openHomeSettingsFallbackIntent(),
                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
                Intent(Settings.ACTION_SETTINGS)
            )
        )
    }

    fun activateScreenPinningAction() {
        if (activity != null) {
            SystemLockController.startStrictLockTask(activity)
            viewModel.refreshSystemState()
        }
    }

    fun openPinningSecuritySettingsAction() {
        launchSettingsSafely(SystemLockController.openSecuritySettingsIntents())
    }

    // STRICT BACK BLOCK: Back button NEVER exits DeskDroid OS.
    BackHandler(enabled = true) {
        when {
            insideGuardNotice != null -> viewModel.dismissInsideGuardNotice()
            isRunDialogOpen -> viewModel.dismissRunDialog()
            isShutdownDialogOpen -> viewModel.dismissShutdownPrompt()
            isStartMenuOpen || isControlCenterOpen || isCalendarOpen || isTaskViewOpen || isWidgetsOpen || isHiddenTrayOpen -> {
                viewModel.closeOverlays()
            }
            else -> Unit
        }
    }

    val shouldShowBootLockGate = computeShouldShowBootLockGate(
        requireMandatoryLockGate = preferences.requireMandatoryLockGate,
        isDefaultLauncher = telemetry.isDefaultLauncher,
        isInLockTaskMode = telemetry.isInLockTaskMode,
        isShuttingDown = isShuttingDown,
        isShutdownInProgress = isShutdownInProgress,
        sessionPhase = sessionPhase
    )

    val desktopWindows = remember(windows, activeDesktopIndex) {
        filterWindowsForDesktop(windows, activeDesktopIndex)
    }
    val focusedWindow = remember(desktopWindows) {
        desktopWindows.filterNot { it.isMinimized }.maxByOrNull { it.zIndex }
    }
    val sortedWindows = remember(desktopWindows) {
        desktopWindows.sortedBy { it.zIndex }
    }

    val desktopShortcuts = remember(
        installedApps,
        preferences.pinnedPackages,
        preferences.pinnedDesktopFiles,
        preferences.desktopIconOrder,
        desktopFiles,
        desktopSortMode
    ) {
        val core = mutableListOf(
            DesktopShortcut("pc", "This PC", appType = DesktopAppType.FILE_EXPLORER),
            DesktopShortcut("recycle", "Recycle Bin", appType = DesktopAppType.RECYCLE_BIN),
            DesktopShortcut("browser", "Microsoft Edge", appType = DesktopAppType.BROWSER),
            DesktopShortcut("gallery", "Photos & Media", appType = DesktopAppType.GALLERY),
            DesktopShortcut("snip", "Snipping Tool", appType = DesktopAppType.SNIPPING_TOOL),
            DesktopShortcut("vault", "BitLocker Vault", appType = DesktopAppType.BITLOCKER_VAULT),
            DesktopShortcut("gpedit", "Group Policy", appType = DesktopAppType.GROUP_POLICY),
            DesktopShortcut("code_editor", "DeskCode Editor", appType = DesktopAppType.CODE_EDITOR),
            DesktopShortcut("sticky_notes", "Sticky Notes", appType = DesktopAppType.STICKY_NOTES),
            DesktopShortcut("clock", "Clock", appType = DesktopAppType.CLOCK),
            DesktopShortcut("calendar", "Calendar", appType = DesktopAppType.CALENDAR),
            DesktopShortcut("clipboard", "Clipboard", appType = DesktopAppType.CLIPBOARD),
            DesktopShortcut("taskmgr", "Task Manager", appType = DesktopAppType.TASK_MANAGER),
            DesktopShortcut("paint", "Paint", appType = DesktopAppType.PAINT),
            DesktopShortcut("notepad", "Notepad", appType = DesktopAppType.NOTEPAD),
            DesktopShortcut("camera", "Camera", appType = DesktopAppType.CAMERA),
            DesktopShortcut("terminal", "Windows Terminal", appType = DesktopAppType.TERMINAL),
            DesktopShortcut("calc", "Calculator", appType = DesktopAppType.CALCULATOR),
            DesktopShortcut("apps", "All apps", appType = DesktopAppType.APP_DRAWER),
            DesktopShortcut("monitor", "System Info", appType = DesktopAppType.SYSTEM_MONITOR),
            DesktopShortcut("perms", "Windows Security", appType = DesktopAppType.PERMISSIONS_HUB),
            DesktopShortcut("settings", "Settings", appType = DesktopAppType.SETTINGS)
        )
        val pinnedApps = preferences.pinnedPackages.mapNotNull { pkg ->
            installedApps.firstOrNull { it.packageName == pkg }?.let { app ->
                DesktopShortcut("pin_$pkg", app.label, packageName = pkg)
            }
        }
        val pinnedFiles = preferences.pinnedDesktopFiles.map { item ->
            DesktopShortcut(
                id = item.id,
                label = item.label,
                filePath = item.path,
                isDirectory = item.isDirectory,
                category = item.category,
                isPinnedFileShortcut = true
            )
        }
        val realDesktop = desktopFiles.map { node ->
            DesktopShortcut(
                id = "dfile_${node.path}",
                label = node.name,
                filePath = node.path,
                isDirectory = node.isDirectory,
                category = node.category,
                isRealDesktopFile = true
            )
        }
        val baseSorted = when (desktopSortMode) {
            DesktopSortMode.NAME -> (core + realDesktop + pinnedFiles + pinnedApps).sortedBy { it.label.lowercase() }
            DesktopSortMode.TYPE -> core + realDesktop.sortedWith(compareBy<DesktopShortcut> { !it.isDirectory }.thenBy { it.label.lowercase() }) +
                pinnedFiles.sortedBy { it.label.lowercase() } + pinnedApps.sortedBy { it.label.lowercase() }
        }
        val customOrder = preferences.desktopIconOrder
        if (customOrder.isEmpty()) {
            baseSorted
        } else {
            val rankMap = customOrder.withIndex().associate { it.value to it.index }
            baseSorted.sortedWith(compareBy { rankMap[it.id] ?: Int.MAX_VALUE })
        }
    }

    LaunchedEffect(desktopShortcuts, sessionPhase) {
        viewModel.mouseController.clearShortcutRegions()
        shortcutBoundsMap = emptyMap()
    }

    // Mouse-driven desktop rubber-band marquee selection sync
    val mouseMarqueeRect = viewModel.mouseController.marqueeSelectionRect
    LaunchedEffect(mouseMarqueeRect) {
        if (mouseMarqueeRect != null && viewModel.mouseController.isDesktopMarqueeActive) {
            selectedShortcutIds = shortcutBoundsMap
                .filterValues { it.overlaps(mouseMarqueeRect) }
                .keys
        }
    }

    // 2D Desktop Grid Dimensions & Resolved Slot Map (for Free Icon Placement & Drag Reorder)
    val cellDp = preferences.iconSize.cellDp
    val iconBoxDp = preferences.iconSize.iconDp
    val gridWsWidthDp = with(density) { workspaceRootBounds.width.toDp().value }.coerceAtLeast(320f)
    val gridWsHeightDp = with(density) { workspaceRootBounds.height.toDp().value }.coerceAtLeast(240f)
    val gridCols = ((gridWsWidthDp - 20f) / (cellDp + 8f)).toInt().coerceAtLeast(3)
    val gridRows = ((gridWsHeightDp - 24f) / (cellDp + 10f)).toInt().coerceAtLeast(3)

    val resolvedIconSlots = remember(
        desktopShortcuts,
        preferences.autoArrangeDesktopIcons,
        preferences.desktopIconGridPositions,
        gridCols,
        gridRows
    ) {
        val result = linkedMapOf<String, DesktopGridSlot>()
        if (preferences.autoArrangeDesktopIcons) {
            desktopShortcuts.forEachIndexed { idx, shortcut ->
                result[shortcut.id] = DesktopGridSlot(col = idx / gridRows, row = idx % gridRows)
            }
        } else {
            val occupied = mutableSetOf<DesktopGridSlot>()
            val saved = preferences.desktopIconGridPositions
            desktopShortcuts.forEach { shortcut ->
                val raw = saved[shortcut.id]
                if (raw != null) {
                    val clamped = DesktopGridSlot(
                        col = raw.col.coerceIn(0, (gridCols - 1).coerceAtLeast(0)),
                        row = raw.row.coerceIn(0, (gridRows - 1).coerceAtLeast(0))
                    )
                    if (occupied.add(clamped)) {
                        result[shortcut.id] = clamped
                    }
                }
            }
            var scanCol = 0
            var scanRow = 0
            desktopShortcuts.forEach { shortcut ->
                if (shortcut.id !in result) {
                    while (DesktopGridSlot(scanCol, scanRow) in occupied) {
                        scanRow++
                        if (scanRow >= gridRows) {
                            scanRow = 0
                            scanCol++
                        }
                    }
                    val slot = DesktopGridSlot(scanCol, scanRow)
                    occupied.add(slot)
                    result[shortcut.id] = slot
                }
            }
        }
        result
    }

    val activeDragPayload = viewModel.mouseController.activeDragPayload
    val hoveredDesktopGridSlot = remember(
        activeDragPayload,
        viewModel.mouseController.cursorPosition,
        viewModel.mouseController.isDragOverDesktop,
        workspaceRootBounds,
        cellDp,
        gridCols,
        gridRows
    ) {
        val isDesktopIconPayload = activeDragPayload is DragPayload.DesktopIconReorder ||
            activeDragPayload is DragPayload.PinnedFileShortcut ||
            (activeDragPayload is DragPayload.FileOrFolder && activeDragPayload.fromDesktop)
        if (!isDesktopIconPayload || !viewModel.mouseController.isDragOverDesktop) {
            null
        } else {
            val localX = viewModel.mouseController.cursorPosition.x - workspaceRootBounds.left
            val localY = viewModel.mouseController.cursorPosition.y - workspaceRootBounds.top
            val xDp = with(density) { localX.toDp().value }
            val yDp = with(density) { localY.toDp().value }
            DesktopGridSlot(
                col = ((xDp - 10f) / (cellDp + 8f)).toInt().coerceIn(0, (gridCols - 1).coerceAtLeast(0)),
                row = ((yDp - 10f) / (cellDp + 10f)).toInt().coerceIn(0, (gridRows - 1).coerceAtLeast(0))
            )
        }
    }

    // Complete payload drag-and-drop cleanly when Left button / Drag-Lock / Touch drag ends
    val isLeftHeld = viewModel.mouseController.isLeftButtonHeld
    val isDragLockActive = viewModel.mouseController.isDragActive
    LaunchedEffect(activeDragPayload, isLeftHeld, isDragLockActive) {
        if (activeDragPayload != null && !isLeftHeld && !isDragLockActive) {
            val dropShortcutId = viewModel.mouseController.hoveredShortcutId
            val dropFolderId = viewModel.mouseController.hoveredDropFolderId
            val hoveredExplorerPath = viewModel.mouseController.hoveredFileExplorerPath
            val overDesktop = viewModel.mouseController.isDragOverDesktop
            val slotAtDrop = hoveredDesktopGridSlot
            val result = viewModel.mouseController.finishPayloadDrag() ?: return@LaunchedEffect
            val (payload, pos) = result

            val targetShortcut = desktopShortcuts.firstOrNull { it.id == (dropFolderId ?: dropShortcutId) }
            if (targetShortcut != null && targetShortcut.appType == DesktopAppType.RECYCLE_BIN) {
                when (payload) {
                    is DragPayload.FileOrFolder -> viewModel.deletePathToRecycleBin(payload.item.path)
                    is DragPayload.MultipleFiles -> viewModel.deletePathsToRecycleBin(payload.items.map { it.path })
                    is DragPayload.PinnedFileShortcut -> viewModel.unpinDesktopFileShortcut(payload.shortcut.id)
                    is DragPayload.DesktopIconReorder -> {
                        val ds = desktopShortcuts.firstOrNull { it.id == payload.shortcutId }
                        when {
                            ds?.filePath != null && ds.isRealDesktopFile -> viewModel.deletePathToRecycleBin(ds.filePath)
                            ds?.isPinnedFileShortcut == true -> viewModel.unpinDesktopFileShortcut(ds.id)
                            ds?.packageName != null -> viewModel.togglePinPackage(ds.packageName)
                        }
                    }
                    else -> Unit
                }
                return@LaunchedEffect
            }

            if (targetShortcut != null && targetShortcut.isDirectory && targetShortcut.filePath != null) {
                val srcPaths = when (payload) {
                    is DragPayload.FileOrFolder -> listOf(payload.item.path)
                    is DragPayload.MultipleFiles -> payload.items.map { it.path }
                    is DragPayload.PinnedFileShortcut -> listOf(payload.shortcut.path)
                    else -> emptyList()
                }.filter { it != targetShortcut.filePath }
                if (srcPaths.isNotEmpty()) {
                    pendingFolderDrop = Triple(payload, targetShortcut.filePath, targetShortcut.label)
                    return@LaunchedEffect
                }
            }

            if (!overDesktop && hoveredExplorerPath != null && (payload is DragPayload.FileOrFolder || payload is DragPayload.MultipleFiles)) {
                val destNode = files.firstOrNull { it.path == hoveredExplorerPath && it.isDirectory }
                val containsDest = when (payload) {
                    is DragPayload.FileOrFolder -> payload.item.path == destNode?.path
                    is DragPayload.MultipleFiles -> payload.items.any { it.path == destNode?.path }
                    else -> false
                }
                if (destNode != null && !containsDest) {
                    pendingFolderDrop = Triple(payload, destNode.path, destNode.name)
                    return@LaunchedEffect
                }
            }

            if (overDesktop || targetShortcut != null) {
                when (payload) {
                    is DragPayload.FileOrFolder -> {
                        val draggedId = "dfile_${payload.item.path}"
                        if (payload.fromDesktop && targetShortcut != null && targetShortcut.id != draggedId) {
                            viewModel.swapDesktopIconSlots(draggedId, targetShortcut.id, resolvedIconSlots)
                        } else if (payload.fromDesktop && slotAtDrop != null) {
                            viewModel.placeDesktopIconAtSlot(draggedId, slotAtDrop.col, slotAtDrop.row, resolvedIconSlots)
                        } else if (!payload.fromDesktop) {
                            viewModel.mouseController.queueDesktopDrop(payload, pos)
                        }
                    }
                    is DragPayload.MultipleFiles -> {
                        if (!payload.fromDesktop) {
                            viewModel.mouseController.queueDesktopDrop(payload, pos)
                        }
                    }
                    is DragPayload.PinnedFileShortcut -> {
                        if (targetShortcut != null && targetShortcut.id != payload.shortcut.id) {
                            viewModel.swapDesktopIconSlots(payload.shortcut.id, targetShortcut.id, resolvedIconSlots)
                        } else if (slotAtDrop != null) {
                            viewModel.placeDesktopIconAtSlot(payload.shortcut.id, slotAtDrop.col, slotAtDrop.row, resolvedIconSlots)
                        }
                    }
                    is DragPayload.InstalledApp -> viewModel.pinPackageToDesktop(payload.packageName)
                    is DragPayload.BuiltInApp -> viewModel.openAppWindow(payload.appType)
                    is DragPayload.DesktopIconReorder -> {
                        if (targetShortcut != null && targetShortcut.id != payload.shortcutId) {
                            viewModel.swapDesktopIconSlots(payload.shortcutId, targetShortcut.id, resolvedIconSlots)
                        } else if (slotAtDrop != null) {
                            viewModel.placeDesktopIconAtSlot(payload.shortcutId, slotAtDrop.col, slotAtDrop.row, resolvedIconSlots)
                        }
                    }
                }
            }
        }
    }

    DeskDroidTheme(
        isDarkTheme = preferences.isDarkTheme,
        accentPreset = preferences.accentPreset
    ) {
        val pal = LocalWin11Palette.current
        CompositionLocalProvider(
            LocalOsOverlayHost provides osOverlayHost,
            LocalOsMouseController provides viewModel.mouseController,
            LocalSnapToDefaultButton provides preferences.snapCursorToDefaultButton
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    rootBoundsInRoot = coords.boundsInRoot()
                }
                .onSizeChanged { size ->
                    rootSizePx = size
                    viewModel.mouseController.updateScreenSize(
                        size.width.toFloat(),
                        size.height.toFloat()
                    )
                }
                .onPreviewKeyEvent { ev ->
                    if (sessionPhase != DesktopSessionPhase.DESKTOP || ev.type != KeyEventType.KeyDown) {
                        return@onPreviewKeyEvent false
                    }
                    when {
                        ev.isAltPressed && ev.key == Key.Tab -> {
                            viewModel.openOrCycleAltTab(reverse = ev.isShiftPressed)
                            true
                        }
                        isAltTabOpen && ev.key == Key.Enter -> {
                            viewModel.commitAltTabSelection()
                            true
                        }
                        ev.key == Key.Escape -> {
                            when {
                                isAltTabOpen -> viewModel.dismissAltTab()
                                showDesktopContextMenu -> showDesktopContextMenu = false
                                isRunDialogOpen -> viewModel.dismissRunDialog()
                                else -> viewModel.closeOverlays()
                            }
                            true
                        }
                        ev.key == Key.F5 -> {
                            viewModel.refreshDesktopFiles()
                            viewModel.refreshSystemState()
                            viewModel.loadDirectory(currentDir)
                            viewModel.refreshRecycleBin()
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.R -> {
                            viewModel.openRunDialog()
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.C && selectedShortcutIds.isNotEmpty() -> {
                            val paths = desktopShortcuts
                                .filter { it.id in selectedShortcutIds && it.filePath != null }
                                .mapNotNull { it.filePath }
                            if (paths.isNotEmpty()) {
                                viewModel.copyPathsToClipboard(paths)
                                true
                            } else false
                        }
                        ev.isCtrlPressed && ev.key == Key.X && selectedShortcutIds.isNotEmpty() -> {
                            val paths = desktopShortcuts
                                .filter { it.id in selectedShortcutIds && it.filePath != null }
                                .mapNotNull { it.filePath }
                            if (paths.isNotEmpty()) {
                                viewModel.cutPathsToClipboard(paths)
                                true
                            } else false
                        }
                        ev.isCtrlPressed && ev.key == Key.V && (clipboardPath != null || clipboardFilePaths.isNotEmpty()) && sortedWindows.none { !it.isMinimized } -> {
                            viewModel.pasteClipboardToDesktop()
                            true
                        }
                        ev.key == Key.Delete && selectedShortcutIds.isNotEmpty() && sortedWindows.none { !it.isMinimized } -> {
                            val paths = desktopShortcuts
                                .filter { it.id in selectedShortcutIds && it.isRealDesktopFile && it.filePath != null }
                                .mapNotNull { it.filePath }
                            if (paths.isNotEmpty()) {
                                viewModel.deletePathsToRecycleBin(paths)
                                selectedShortcutIds = emptySet()
                                true
                            } else false
                        }
                        else -> false
                    }
                }
        ) {
        when (sessionPhase) {
            DesktopSessionPhase.BOOTING -> {
                PcBootSplashScreen()
            }

            DesktopSessionPhase.OOBE_SETUP -> {
                Win11OobeWizard(
                    permissions = permissions,
                    telemetry = telemetry,
                    requireMandatoryLockGate = preferences.requireMandatoryLockGate,
                    onActionPermission = { handlePermissionAction(it) },
                    onRequestDefaultLauncher = { requestDefaultLauncherAction() },
                    onOpenHomeSettingsFallback = { openHomeSettingsFallbackAction() },
                    onActivateScreenPinning = { activateScreenPinningAction() },
                    onOpenPinningSecuritySettings = { openPinningSecuritySettingsAction() },
                    onRefreshStatus = { viewModel.refreshSystemState() },
                    onSkipSetup = { viewModel.skipStorageOobe() },
                    onFinishSetup = { viewModel.completeStorageOobe() },
                    onShutdownClick = { viewModel.openShutdownPrompt() }
                )
            }

            DesktopSessionPhase.SIGN_IN -> {
                Win11SignInScreen(
                    userName = preferences.pcUserName,
                    wallpaperVariant = preferences.wallpaperVariant,
                    telemetry = telemetry,
                    requiredPin = preferences.shutdownPin,
                    onSignIn = { viewModel.signInToDesktop() },
                    onRestart = { viewModel.restartPcSession() },
                    onShutdown = { viewModel.openShutdownPrompt() }
                )
            }

            DesktopSessionPhase.DESKTOP -> {
                DesktopWallpaper(variant = preferences.wallpaperVariant)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                ) {
                    // Full-Bleed Windows 11 Pro Desktop Workspace (Compacts cleanly above IME keyboard)
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                val bounds = coords.boundsInRoot()
                                workspaceRootBounds = bounds
                                viewModel.mouseController.updateWorkspaceBounds(bounds)
                            }
                            .then(
                                if (viewModel.mouseController.isDragOverDesktop) {
                                    Modifier.border(2.dp, CyanAccent.copy(alpha = 0.65f))
                                } else {
                                    Modifier
                                }
                            )
                            .pointerInput(desktopShortcuts) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startLocal = down.position
                                    val startRoot = workspaceRootBounds.topLeft + startLocal
                                    var didDrag = false
                                    var didLongPress = false

                                    val longPressJob = uiScope.launch {
                                        delay(500L)
                                        if (!didDrag &&
                                            viewModel.mouseController.activeDragPayload == null &&
                                            !viewModel.mouseController.isLeftButtonHeld &&
                                            !viewModel.mouseController.isDispatchingSyntheticEvent
                                        ) {
                                            didLongPress = true
                                            activeRightClickTarget = RightClickTarget.DesktopWallpaper
                                            contextMenuAnchorPx = workspaceRootBounds.topLeft + startLocal
                                            showDesktopContextMenu = true
                                        }
                                    }

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                            if (change == null || !change.pressed) break

                                            val curLocal = change.position
                                            val dist = hypot(
                                                (curLocal.x - startLocal.x).toDouble(),
                                                (curLocal.y - startLocal.y).toDouble()
                                            ).toFloat()

                                            if (dist > 12f && viewModel.mouseController.activeDragPayload == null) {
                                                didDrag = true
                                                longPressJob.cancel()
                                                val curRoot = workspaceRootBounds.topLeft + curLocal
                                                val marquee = Rect(
                                                    left = min(startRoot.x, curRoot.x),
                                                    top = min(startRoot.y, curRoot.y),
                                                    right = max(startRoot.x, curRoot.x),
                                                    bottom = max(startRoot.y, curRoot.y)
                                                )
                                                viewModel.mouseController.marqueeSelectionRect = marquee
                                                selectedShortcutIds = shortcutBoundsMap
                                                    .filterValues { it.overlaps(marquee) }
                                                    .keys
                                                change.consume()
                                            }
                                        }
                                        if (!didDrag && !didLongPress) {
                                            selectedShortcutIds = emptySet()
                                            viewModel.closeOverlays()
                                        }
                                    } finally {
                                        longPressJob.cancel()
                                        viewModel.mouseController.marqueeSelectionRect = null
                                    }
                                }
                            }
                    ) {
                        val wsWidthDp = maxWidth.value
                        val wsHeightDp = maxHeight.value
                        viewModel.updateWorkspaceViewportDp(wsWidthDp, wsHeightDp)

                        // Free 2D Windows 11 Desktop Icon Grid
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            hoveredDesktopGridSlot?.let { slot ->
                                Box(
                                    modifier = Modifier
                                        .offset(
                                            x = (slot.col * (cellDp + 8) + 10).dp,
                                            y = (slot.row * (cellDp + 10) + 10).dp
                                        )
                                        .width(cellDp.dp)
                                        .height((cellDp + 4).dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(pal.accent.copy(alpha = 0.16f))
                                        .border(1.5.dp, pal.accent.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                                )
                            }

                            desktopShortcuts.forEach { shortcut ->
                                val slot = resolvedIconSlots[shortcut.id] ?: DesktopGridSlot(0, 0)
                                val pinnedApp = shortcut.packageName?.let { pkg ->
                                    installedApps.firstOrNull { it.packageName == pkg }
                                }
                                val isSelected = shortcut.id in selectedShortcutIds
                                val isHovered = viewModel.mouseController.hoveredShortcutId == shortcut.id
                                val isDropTarget = viewModel.mouseController.hoveredDropFolderId == shortcut.id
                                var shortcutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .offset(
                                            x = (slot.col * (cellDp + 8) + 10).dp,
                                            y = (slot.row * (cellDp + 10) + 10).dp
                                        )
                                        .width(cellDp.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            when {
                                                isDropTarget -> EmeraldSuccess.copy(alpha = 0.28f)
                                                isSelected -> pal.accent.copy(alpha = 0.28f)
                                                isHovered -> Color.White.copy(alpha = 0.16f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .border(
                                            width = if (isSelected || isHovered || isDropTarget) 1.dp else 0.dp,
                                            color = when {
                                                isDropTarget -> EmeraldSuccess
                                                isSelected -> pal.accent.copy(alpha = 0.85f)
                                                isHovered -> pal.accent.copy(alpha = 0.48f)
                                                else -> Color.Transparent
                                            },
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .onGloballyPositioned { coords ->
                                            shortcutCoords = coords
                                            val bounds = coords.boundsInRoot()
                                            shortcutBoundsMap = shortcutBoundsMap + (shortcut.id to bounds)
                                            viewModel.mouseController.registerShortcutRegion(
                                                rect = bounds,
                                                item = RightClickTarget.DesktopShortcutItem(
                                                    id = shortcut.id,
                                                    label = shortcut.label,
                                                    appType = shortcut.appType,
                                                    packageName = shortcut.packageName,
                                                    filePath = shortcut.filePath,
                                                    isDirectory = shortcut.isDirectory,
                                                    isRealDesktopFile = shortcut.isRealDesktopFile,
                                                    isPinnedFileShortcut = shortcut.isPinnedFileShortcut
                                                )
                                            )
                                        }
                                        .pointerInput(shortcut.id, shortcut.filePath, selectedShortcutIds) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val isMouseDrag = viewModel.mouseController.isLeftButtonHeld ||
                                                    viewModel.mouseController.isDragActive
                                                var totalDx = 0f
                                                var totalDy = 0f
                                                var startedFinger = false
                                                var startedAny = false
                                                try {
                                                    while (true) {
                                                        val ev = awaitPointerEvent()
                                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                                                        if (ch == null || !ch.pressed) break
                                                        val d = ch.positionChange()
                                                        totalDx += d.x
                                                        totalDy += d.y
                                                        val dist = hypot(totalDx.toDouble(), totalDy.toDouble()).toFloat()
                                                        if (!startedAny && viewModel.mouseController.activeDragPayload == null) {
                                                            if ((isMouseDrag && dist > 8f) || (!isMouseDrag && dist > 22f)) {
                                                                startedAny = true
                                                                if (!isMouseDrag) startedFinger = true
                                                                val selectedRealNodes = if (shortcut.id in selectedShortcutIds && selectedShortcutIds.size > 1) {
                                                                    desktopShortcuts
                                                                        .filter { it.id in selectedShortcutIds && it.isRealDesktopFile && it.filePath != null }
                                                                        .mapNotNull { ds ->
                                                                            val f = File(ds.filePath!!)
                                                                            FileItemNode(
                                                                                name = f.name,
                                                                                path = f.absolutePath,
                                                                                isDirectory = ds.isDirectory,
                                                                                sizeBytes = if (ds.isDirectory) 0L else f.length(),
                                                                                lastModified = f.lastModified(),
                                                                                extension = f.extension.lowercase(),
                                                                                category = ds.category
                                                                            )
                                                                        }
                                                                } else emptyList()

                                                                val payload = when {
                                                                    selectedRealNodes.size > 1 -> DragPayload.MultipleFiles(selectedRealNodes, fromDesktop = true)
                                                                    shortcut.isRealDesktopFile && shortcut.filePath != null -> {
                                                                        val f = File(shortcut.filePath)
                                                                        DragPayload.FileOrFolder(
                                                                            item = FileItemNode(
                                                                                name = f.name,
                                                                                path = f.absolutePath,
                                                                                isDirectory = shortcut.isDirectory,
                                                                                sizeBytes = if (shortcut.isDirectory) 0L else f.length(),
                                                                                lastModified = f.lastModified(),
                                                                                extension = f.extension.lowercase(),
                                                                                category = shortcut.category
                                                                            ),
                                                                            fromDesktop = true
                                                                        )
                                                                    }
                                                                    shortcut.isPinnedFileShortcut && shortcut.filePath != null -> {
                                                                        val foundPin = preferences.pinnedDesktopFiles.firstOrNull { it.id == shortcut.id }
                                                                        if (foundPin != null) {
                                                                            DragPayload.PinnedFileShortcut(foundPin)
                                                                        } else {
                                                                            DragPayload.DesktopIconReorder(shortcut.id, shortcut.label)
                                                                        }
                                                                    }
                                                                    else -> DragPayload.DesktopIconReorder(shortcut.id, shortcut.label)
                                                                }
                                                                viewModel.mouseController.startPayloadDrag(payload)
                                                                if (startedFinger) {
                                                                    shortcutCoords?.let { c ->
                                                                        viewModel.mouseController.updateFingerDragPosition(c.localToRoot(ch.position))
                                                                    }
                                                                }
                                                                ch.consume()
                                                            }
                                                        } else if (startedFinger && d != Offset.Zero) {
                                                            shortcutCoords?.let { c ->
                                                                viewModel.mouseController.updateFingerDragPosition(c.localToRoot(ch.position))
                                                            }
                                                            ch.consume()
                                                        }
                                                    }
                                                } finally {
                                                    if (startedFinger) {
                                                        viewModel.mouseController.endFingerDragHold()
                                                    }
                                                }
                                            }
                                        }
                                        .clickable {
                                            viewModel.closeOverlays()
                                            val now = System.currentTimeMillis()
                                            val isDoubleClick = lastShortcutTapId == shortcut.id && (now - lastShortcutTapMs) <= 460L
                                            selectedShortcutIds = setOf(shortcut.id)
                                            if (isDoubleClick) {
                                                lastShortcutTapMs = 0L
                                                when {
                                                    shortcut.isShutdown -> viewModel.openShutdownPrompt()
                                                    shortcut.filePath != null -> viewModel.openDesktopFileOrFolder(shortcut.filePath)
                                                    shortcut.appType != null -> {
                                                        if (shortcut.appType == DesktopAppType.GALLERY) {
                                                            viewModel.refreshGalleryMedia()
                                                        } else if (shortcut.appType == DesktopAppType.CLIPBOARD) {
                                                            viewModel.syncSystemClipboard()
                                                        }
                                                        viewModel.openAppWindow(shortcut.appType)
                                                    }
                                                    shortcut.packageName != null -> viewModel.launchInstalledOrInsideApp(shortcut.packageName, activity)
                                                }
                                            } else {
                                                lastShortcutTapId = shortcut.id
                                                lastShortcutTapMs = now
                                            }
                                        }
                                        .padding(vertical = 4.dp, horizontal = 3.dp)
                                        .testTag("desktop_icon_${shortcut.id}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(iconBoxDp.dp)
                                    ) {
                                        when {
                                            shortcut.isShutdown -> Icon(
                                                imageVector = Icons.Rounded.PowerSettingsNew,
                                                contentDescription = shortcut.label,
                                                tint = ShutdownRed,
                                                modifier = Modifier.size((iconBoxDp * 0.72f).dp)
                                            )
                                            shortcut.filePath != null -> {
                                                val (fIcon, fTint) = desktopFileIconAndTint(shortcut.category, shortcut.isDirectory)
                                                Icon(
                                                    imageVector = fIcon,
                                                    contentDescription = shortcut.label,
                                                    tint = fTint,
                                                    modifier = Modifier.size((iconBoxDp * 0.74f).dp)
                                                )
                                                if (shortcut.isPinnedFileShortcut) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PushPin,
                                                        contentDescription = "Shortcut",
                                                        tint = CyanAccent,
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .size(12.dp)
                                                    )
                                                }
                                            }
                                            shortcut.appType != null -> Icon(
                                                imageVector = appIconForType(shortcut.appType),
                                                contentDescription = shortcut.label,
                                                tint = appColorForType(shortcut.appType),
                                                modifier = Modifier.size((iconBoxDp * 0.74f).dp)
                                            )
                                            else -> DrawableAppIcon(
                                                drawable = pinnedApp?.icon,
                                                contentDescription = shortcut.label,
                                                modifier = Modifier.size((iconBoxDp * 0.76f).dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = shortcut.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            shadow = Shadow(
                                                color = Color(0xE0000000),
                                                offset = Offset(1f, 1.5f),
                                                blurRadius = 4f
                                            )
                                        ),
                                        color = IceWhite,
                                        maxLines = 2,
                                        lineHeight = 12.sp,
                                        textAlign = TextAlign.Center,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Pinned Sticky Notes pinned onto the Desktop Canvas
                        val pinnedStickyNotes = remember(preferences.stickyNotes) {
                            preferences.stickyNotes.filter { it.isPinnedToDesktop }
                        }
                        if (pinnedStickyNotes.isNotEmpty()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .padding(top = 18.dp, end = 14.dp)
                            ) {
                                pinnedStickyNotes.take(4).forEach { note ->
                                    DesktopPinnedStickyNoteCard(
                                        note = note,
                                        onUpdateNote = { viewModel.updateStickyNote(it) },
                                        onUnpin = { viewModel.togglePinStickyNote(note.id) },
                                        onDelete = { viewModel.deleteStickyNote(note.id) }
                                    )
                                }
                            }
                        }

                        if (preferences.topEdgeSystemShadeEnabled) {
                            var shadeDragAccum by remember { mutableStateOf(0f) }
                            var shadeTriggered by remember { mutableStateOf(false) }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth(0.35f)
                                    .height(10.dp)
                                    .clickable { viewModel.pullDownPhoneNotificationShade() }
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                shadeDragAccum = 0f
                                                shadeTriggered = false
                                            },
                                            onVerticalDrag = { _, dragAmount ->
                                                shadeDragAccum += dragAmount
                                                if (!shadeTriggered && shadeDragAccum > 26f) {
                                                    shadeTriggered = true
                                                    viewModel.pullDownPhoneNotificationShade()
                                                }
                                            }
                                        )
                                    }
                                    .testTag("top_edge_shade_handle")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(42.dp)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.24f))
                                )
                            }
                        }

                            // Active Multi-Window Stack
                            sortedWindows.forEach { win ->
                                DesktopWindowFrame(
                                    window = win,
                                    isFocused = win.id == focusedWindow?.id,
                                    workspaceWidthDp = wsWidthDp,
                                    workspaceHeightDp = wsHeightDp,
                                    mouseController = viewModel.mouseController,
                                    onFocus = { viewModel.focusWindow(win.id) },
                                    onMinimize = { viewModel.toggleMinimizeWindow(win.id) },
                                    onToggleMaximize = { viewModel.toggleMaximizeWindow(win.id) },
                                    onSnapMode = { viewModel.setWindowSnapMode(win.id, it) },
                                    onClose = { viewModel.closeWindow(win.id) },
                                    onMove = { dx, dy -> viewModel.moveWindow(win.id, dx, dy) },
                                    onResize = { dw, dh -> viewModel.resizeWindow(win.id, dw, dh) },
                                    onResizeEdge = { dx, dy, dw, dh ->
                                        viewModel.resizeWindowWithOffset(win.id, dx, dy, dw, dh)
                                    }
                                ) {
                                    when (win.appType) {
                                        DesktopAppType.FILE_EXPLORER -> FileExplorerWindow(
                                            currentPath = currentDir,
                                            files = files,
                                            telemetry = telemetry,
                                            hasAllFilesPermission = SystemLockController.hasAllFilesAccess(context),
                                            clipboardPath = clipboardPath,
                                            statusMessage = fileStatus,
                                            explorerTabs = explorerTabs,
                                            activeTabId = activeExplorerTabId,
                                            viewMode = preferences.explorerViewMode,
                                            showHiddenFiles = preferences.explorerShowHidden,
                                            workspaceRootPath = viewModel.getWorkspaceRootPath(),
                                            externalRootPath = viewModel.getExternalRootPath(),
                                            desktopRootPath = viewModel.getDesktopDirectoryPath(),
                                            selectedPaths = selectedExplorerPaths,
                                            onSelectedPathsChange = { viewModel.updateSelectedExplorerPaths(it) },
                                            onChangeViewMode = { viewModel.setExplorerViewMode(it) },
                                            onToggleShowHidden = { viewModel.setExplorerShowHidden(it) },
                                            pickerRequest = explorerPickerRequest,
                                            onRequestPicker = { isMove, paths -> viewModel.requestExplorerDestinationPicker(isMove, paths) },
                                            onDismissPicker = { viewModel.dismissExplorerDestinationPicker() },
                                            onMoveItemsToFolder = { paths, dest -> viewModel.movePathsToFolder(paths, dest) },
                                            onCopyItemsToFolder = { paths, dest -> viewModel.copyPathsToFolder(paths, dest) },
                                            onListPickerDirs = { path -> viewModel.listSubdirectoriesForPicker(path) },
                                            onCreateFolderInPicker = { parent, name, cb -> viewModel.createFolderInPicker(parent, name, cb) },
                                            onSelectTab = { viewModel.selectExplorerTab(it) },
                                            onAddTab = { viewModel.addExplorerTab() },
                                            onCloseTab = { viewModel.closeExplorerTab(it) },
                                            onSetThisPcHome = { viewModel.setActiveExplorerThisPcHome(it) },
                                            onNavigateToPath = { viewModel.loadDirectory(it) },
                                            onCompressZip = { viewModel.compressPathToZip(it.path) },
                                            onExtractZip = { viewModel.extractZipArchive(it.path) },
                                            mouseController = viewModel.mouseController,
                                            onNavigateBack = { viewModel.navigateExplorerBack() },
                                            onNavigateForward = { viewModel.navigateExplorerForward() },
                                            onNavigateUp = { viewModel.navigateUpDirectory() },
                                            onRefresh = { viewModel.loadDirectory(currentDir, pushHistory = false) },
                                            onQuickLocation = { viewModel.navigateToQuickLocation(it) },
                                            onOpenRecycleBin = { viewModel.openAppWindow(DesktopAppType.RECYCLE_BIN) },
                                            onOpenItem = { viewModel.openFileItem(it) },
                                            onCreateFolder = { viewModel.createNewFolder(it) },
                                            onCreateTextFile = { viewModel.createNewTextFile(it) },
                                            onRenameItem = { item, name -> viewModel.renameFile(item, name) },
                                            onDeleteItem = { viewModel.moveFileToRecycleBin(it) },
                                            onCopyItem = { viewModel.copyFileToClipboard(it) },
                                            onCutItem = { viewModel.cutFileToClipboard(it) },
                                            onPasteHere = { viewModel.pasteClipboardHere() },
                                            onCopyToDesktop = { viewModel.copyItemToDesktop(it.path) },
                                            onMoveToDesktop = { viewModel.moveItemToDesktop(it.path) },
                                            onCreateDesktopShortcut = { viewModel.pinFileOrFolderToDesktop(it) },
                                            onRequestStoragePermission = {
                                                launchSettingsSafely(SystemLockController.openAllFilesAccessIntents(context))
                                            },
                                            onClearStatus = { viewModel.clearFileStatusMessage() },
                                            clipboardCount = clipboardFilePaths.size,
                                            onCopyItems = { nodes -> viewModel.copyPathsToClipboard(nodes.map { it.path }) },
                                            onCutItems = { nodes -> viewModel.cutPathsToClipboard(nodes.map { it.path }) },
                                            onDeleteItems = { nodes -> viewModel.deletePathsToRecycleBin(nodes.map { it.path }) },
                                            onCompressItemsZip = { nodes -> viewModel.compressPathsToZip(nodes.map { it.path }) },
                                            onCopyItemsToDesktop = { nodes -> viewModel.copyPathsToDesktop(nodes.map { it.path }) },
                                            onMoveItemsToDesktop = { nodes -> viewModel.movePathsToDesktop(nodes.map { it.path }) },
                                            onCreateDesktopShortcuts = { nodes -> viewModel.pinPathsToDesktop(nodes) },
                                            onOpenInCodeEditor = { node -> viewModel.openFileInCodeEditor(node.path) },
                                            onOpenFolderInTerminal = { dirPath -> viewModel.openFolderInTerminal(dirPath) }
                                        )
                                        DesktopAppType.RECYCLE_BIN -> RecycleBinWindow(
                                            entries = recycleEntries,
                                            onRestore = { viewModel.restoreRecycleEntry(it) },
                                            onDeleteForever = { viewModel.permanentlyDeleteRecycleEntry(it) },
                                            onEmptyBin = { viewModel.emptyRecycleBin() },
                                            onRefresh = { viewModel.refreshRecycleBin() }
                                        )
                                        DesktopAppType.BROWSER -> DeskBrowserWindow(
                                            tabs = browserTabs,
                                            activeTabId = activeBrowserTabId,
                                            webApps = viewModel.builtInWebApps,
                                            bookmarks = preferences.bookmarks,
                                            onSelectTab = { viewModel.selectBrowserTab(it) },
                                            onAddTab = { viewModel.addBrowserTab() },
                                            onCloseTab = { viewModel.closeBrowserTab(it) },
                                            onUpdateTab = { id, url, title, ua ->
                                                viewModel.updateBrowserTab(id, url, title, ua)
                                            },
                                            onAddBookmark = { title, url -> viewModel.addBrowserBookmark(title, url) },
                                            windowId = win.id,
                                            mouseController = viewModel.mouseController,
                                            strictMouseOnlyMode = preferences.strictMouseOnlyMode
                                        )
                                        DesktopAppType.TASK_MANAGER -> TaskManagerWindow(
                                            windows = windows,
                                            installedApps = installedApps,
                                            telemetry = telemetry,
                                            history = telemetryHistory,
                                            onFocusWindow = { viewModel.focusWindow(it) },
                                            onEndTaskWindow = { viewModel.closeWindow(it) }
                                        )
                                        DesktopAppType.PAINT -> PaintStudioWindow(
                                            photosDir = viewModel.getCapturedPhotosDir(),
                                            onSavedPng = { path ->
                                                val parent = File(path).parent
                                                if (parent == currentDir) viewModel.loadDirectory(currentDir)
                                            }
                                        )
                                        DesktopAppType.CAMERA -> CameraWindow(
                                            photosDir = viewModel.getCapturedPhotosDir(),
                                            onPhotoSaved = { path ->
                                                val parent = File(path).parent
                                                if (parent == currentDir) viewModel.loadDirectory(currentDir)
                                            }
                                        )
                                        DesktopAppType.APP_DRAWER -> AppDrawerWindow(
                                            apps = installedApps,
                                            isLoading = isLoadingApps,
                                            insideOnlyMode = preferences.insideOnlyMode,
                                            pinnedPackages = preferences.pinnedPackages,
                                            mouseController = viewModel.mouseController,
                                            onRefresh = { viewModel.refreshInstalledApps() },
                                            onLaunchApp = { viewModel.launchInstalledOrInsideApp(it, activity) },
                                            onTogglePin = { viewModel.togglePinPackage(it) },
                                            onOpenAppInfo = { viewModel.openAppInfo(it, activity) }
                                        )
                                        DesktopAppType.NOTEPAD -> NotepadWindow(
                                            text = notepadText,
                                            currentFilePath = notepadPath,
                                            onTextChange = { viewModel.updateNotepadText(it) },
                                            onNewNote = { viewModel.createNewNote() },
                                            onSave = { viewModel.saveCurrentNote(it) },
                                            tabs = notepadTabs,
                                            activeTabId = activeNotepadTabId,
                                            onSelectTab = { viewModel.selectNotepadTab(it) },
                                            onAddTab = { viewModel.addNotepadTab() },
                                            onCloseTab = { viewModel.closeNotepadTab(it) }
                                        )
                                        DesktopAppType.CODE_EDITOR -> DeskCodeEditorWindow(
                                            workspaceRoot = codeWorkspaceRoot,
                                            workspaceFiles = codeWorkspaceFiles,
                                            tabs = codeEditorTabs,
                                            activeTabId = activeCodeTabId,
                                            onSelectWorkspaceRoot = { viewModel.refreshCodeWorkspaceTree(it) },
                                            onRefreshTree = { viewModel.refreshCodeWorkspaceTree() },
                                            onOpenFile = { viewModel.openFileInCodeEditor(it) },
                                            onSelectTab = { viewModel.selectCodeTab(it) },
                                            onAddTab = { viewModel.addNewCodeTab(it) },
                                            onCloseTab = { viewModel.closeCodeTab(it) },
                                            onUpdateTabContent = { id, content -> viewModel.updateCodeTabContent(id, content) },
                                            onSaveTab = { id, name -> viewModel.saveCodeTab(id, name) },
                                            onRunInTerminal = { viewModel.runCodeTabInTerminal(it) }
                                        )
                                        DesktopAppType.STICKY_NOTES -> StickyNotesWindow(
                                            notes = preferences.stickyNotes,
                                            onAddNote = { title, content, color -> viewModel.addStickyNote(title, content, color) },
                                            onUpdateNote = { viewModel.updateStickyNote(it) },
                                            onDeleteNote = { viewModel.deleteStickyNote(it) },
                                            onTogglePin = { viewModel.togglePinStickyNote(it) }
                                        )
                                        DesktopAppType.SYSTEM_MONITOR -> SystemMonitorWindow(
                                            telemetry = telemetry,
                                            installedAppCount = installedApps.size,
                                            onOpenPermissions = { viewModel.openAppWindow(DesktopAppType.PERMISSIONS_HUB) }
                                        )
                                        DesktopAppType.PERMISSIONS_HUB -> PermissionsHubWindow(
                                            permissions = permissions,
                                            onGrantAllRuntime = { requestAllRuntimePermissions() },
                                            onOpenPhoneAppPermissions = { openPhoneAppPermissionsSettings() },
                                            onActionPermission = { handlePermissionAction(it) },
                                            onRefresh = { viewModel.refreshSystemState() }
                                        )
                                        DesktopAppType.MEDIA_VIEWER -> MediaViewerWindow(
                                            filePath = win.payload,
                                            folderFiles = files,
                                            onSelectMediaPath = { p -> viewModel.openDesktopFileOrFolder(p) }
                                        )
                                        DesktopAppType.GALLERY -> GalleryMediaWindow(
                                            mediaItems = galleryMedia,
                                            isLoading = isLoadingGallery,
                                            hasStoragePermission = SystemLockController.hasAllFilesAccess(context),
                                            onRefresh = { viewModel.refreshGalleryMedia() },
                                            onRequestStoragePermission = {
                                                launchSettingsSafely(SystemLockController.openAllFilesAccessIntents(context))
                                            }
                                        )
                                        DesktopAppType.CLOCK -> ClockWindow(
                                            alarms = preferences.clockAlarms,
                                            onAddAlarm = { h, m, lbl ->
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    runWithJitPermission(Manifest.permission.POST_NOTIFICATIONS) {
                                                        viewModel.addClockAlarm(h, m, lbl)
                                                    }
                                                } else {
                                                    viewModel.addClockAlarm(h, m, lbl)
                                                }
                                            },
                                            onToggleAlarm = { viewModel.toggleClockAlarm(it) },
                                            onDeleteAlarm = { viewModel.deleteClockAlarm(it) },
                                            focusTasks = preferences.focusTasks,
                                            focusCompletedToday = preferences.focusCompletedToday,
                                            onAddFocusTask = { viewModel.addFocusTask(it) },
                                            onToggleFocusTask = { viewModel.toggleFocusTask(it) },
                                            onDeleteFocusTask = { viewModel.deleteFocusTask(it) },
                                            onFocusSessionCompleted = { viewModel.recordFocusSessionCompleted() }
                                        )
                                        DesktopAppType.CALENDAR -> CalendarWindow(
                                            events = preferences.calendarEvents,
                                            onAddEvent = { dateKey, title, time ->
                                                viewModel.addCalendarEvent(dateKey, title, time)
                                            },
                                            onDeleteEvent = { viewModel.deleteCalendarEvent(it) }
                                        )
                                        DesktopAppType.CLIPBOARD -> ClipboardHistoryWindow(
                                            entries = preferences.clipboardEntries,
                                            onCopyClip = { viewModel.copyToClipboardAndRecord(it.text) },
                                            onTogglePin = { viewModel.toggleClipboardPin(it) },
                                            onDeleteClip = { viewModel.deleteClipboardEntry(it) },
                                            onClearUnpinned = { viewModel.clearUnpinnedClipboard() },
                                            onSyncSystemClipboard = { viewModel.syncSystemClipboard() }
                                        )
                                        DesktopAppType.CALCULATOR -> CalculatorWindow()
                                        DesktopAppType.TERMINAL -> TerminalWindow(
                                            uiState = terminalUiState,
                                            onEnsureBootstrapped = { force -> viewModel.ensureTerminalBootstrapped(force) },
                                            onOpenTab = { profile -> viewModel.openTerminalTab(profile) },
                                            onSelectTab = { id -> viewModel.selectTerminalTab(id) },
                                            onCloseTab = { id -> viewModel.closeTerminalTab(id) },
                                            onClearTab = { viewModel.clearTerminalTab() },
                                            onAdjustFontSize = { delta -> viewModel.adjustTerminalFontSize(delta) },
                                            onToggleExtraKeysBar = { viewModel.toggleTerminalExtraKeysBar() },
                                            onToggleCtrl = { doubleTap -> viewModel.toggleTerminalCtrl(doubleTap) },
                                            onToggleAlt = { doubleTap -> viewModel.toggleTerminalAlt(doubleTap) },
                                            onConsumeSingleModifiers = { viewModel.consumeTerminalSingleTapModifiers() },
                                            onInterruptProcess = { viewModel.interruptTerminalProcess() },
                                            onSendEof = { viewModel.sendTerminalEof() },
                                            onAutocomplete = { current -> viewModel.autocompleteTerminalInput(current) },
                                            onClearAutocomplete = { viewModel.clearTerminalAutocomplete() },
                                            onNanoChange = { content -> viewModel.updateTerminalNanoContent(content) },
                                            onNanoSave = { viewModel.saveTerminalNano() },
                                            onNanoClose = { save -> viewModel.closeTerminalNano(save) },
                                            onCopyAll = { text -> viewModel.copyToClipboardAndRecord(text) },
                                            onOpenUrl = { url -> viewModel.openWebAppInBrowser(url, url) },
                                            onSubmitInput = { input -> viewModel.submitTerminalInput(input) },
                                            onToggleEngineMode = { viewModel.toggleTerminalEngineMode() },
                                            onInstallNativeBootstrap = { viewModel.installNativeTermuxBootstrap() },
                                            onSyncRepos = { viewModel.syncTerminalRepositories() },
                                            onInstallPackage = { name -> viewModel.installTerminalPackage(name) },
                                            onRemovePackage = { name -> viewModel.removeTerminalPackage(name) },
                                            onUpsertEnvVar = { k, v -> viewModel.upsertTerminalEnvVar(k, v) },
                                            onRemoveEnvVar = { k -> viewModel.removeTerminalEnvVar(k) },
                                            onUpsertAlias = { n, c -> viewModel.upsertTerminalAlias(n, c) },
                                            onRemoveAlias = { n -> viewModel.removeTerminalAlias(n) },
                                            onClearHistory = { viewModel.clearTerminalHistory() },
                                            onDismissRequestedDrawer = { viewModel.terminalEngine.requestDrawerTab(null) }
                                        )
                                        DesktopAppType.SETTINGS -> SettingsWindow(
                                            preferences = preferences,
                                            telemetry = telemetry,
                                            installedApps = installedApps,
                                            requestedTab = requestedSettingsTab,
                                            onConsumeRequestedTab = { viewModel.consumeRequestedSettingsTab() },
                                            onWallpaperChange = { viewModel.setWallpaperVariant(it) },
                                            onDarkThemeChange = { viewModel.setIsDarkTheme(it) },
                                            onAccentPresetChange = { viewModel.setAccentPreset(it) },
                                            onOrientationChange = { viewModel.setOrientationPreference(it) },
                                            onNightLightChange = { viewModel.setNightLightEnabled(it) },
                                            onIconSizeChange = { viewModel.setIconSize(it) },
                                            onPcUserNameChange = { viewModel.setPcUserName(it) },
                                            onFloatingMouseVisibleChange = { viewModel.setFloatingMouseVisible(it) },
                                            onFloatingMouseLockedChange = { viewModel.setFloatingMouseLocked(it) },
                                            onFloatingMouseScaleChange = { viewModel.setFloatingMouseScale(it) },
                                            onFloatingMousePresetPosition = { x, y ->
                                                viewModel.setFloatingMousePosition(x, y)
                                            },
                                            onEnterMouseRepositionMode = { viewModel.enterMouseRepositionMode() },
                                            onScrollInactiveWindowsChange = { viewModel.setScrollInactiveWindows(it) },
                                            onSwapMouseButtonsChange = { viewModel.setSwapMouseButtons(it) },
                                            onEnhancePointerPrecisionChange = { viewModel.setEnhancePointerPrecision(it) },
                                            onStrictMouseOnlyChange = { viewModel.setStrictMouseOnlyMode(it) },
                                            onSnapToDefaultButtonChange = { viewModel.setSnapCursorToDefaultButton(it) },
                                            onPointerTrailsChange = { viewModel.setShowPointerTrails(it) },
                                            onSensitivityChange = { viewModel.setTrackpadSensitivity(it) },
                                            onWheelScrollLinesChange = { viewModel.setWheelScrollLines(it) },
                                            onStrictLockToggle = { viewModel.setStrictLockOnStart(it) },
                                            onInsideOnlyToggle = { viewModel.setInsideOnlyMode(it) },
                                            onMandatoryGateToggle = { viewModel.setRequireMandatoryLockGate(it) },
                                            onSaveShutdownPin = { viewModel.setShutdownPin(it) },
                                            onShowBatteryPercentageChange = { viewModel.setShowBatteryPercentage(it) },
                                            onTaskbarLeftAlignedChange = { viewModel.setTaskbarLeftAligned(it) },
                                            onShowQuickShortcutBarChange = { viewModel.setShowQuickShortcutBar(it) },
                                            onShowWidgetsOnTaskbarChange = { viewModel.setShowWidgetsOnTaskbar(it) },
                                            onShowTaskViewOnTaskbarChange = { viewModel.setShowTaskViewOnTaskbar(it) },
                                            onUse24HourClockChange = { viewModel.setUse24HourClock(it) },
                                            onTopEdgeShadeChange = { viewModel.setTopEdgeSystemShadeEnabled(it) },
                                            onEnableWin11SoundsChange = { viewModel.setEnableWin11Sounds(it) },
                                            onSetPerAppLaunchOverride = { pkg, pref ->
                                                viewModel.setPerAppLaunchOverride(pkg, pref)
                                            },
                                            onOpenWifiSettings = {
                                                runWithJitPermission(Manifest.permission.ACCESS_FINE_LOCATION) {
                                                    viewModel.openSystemWifiPanel(activity)
                                                }
                                            },
                                            onOpenBluetoothSettings = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                    runWithJitPermission(Manifest.permission.BLUETOOTH_CONNECT) {
                                                        viewModel.openSystemBluetoothSettings(activity)
                                                    }
                                                } else {
                                                    viewModel.openSystemBluetoothSettings(activity)
                                                }
                                            },
                                            onOpenNotificationListenerSettings = {
                                                launchSettingsSafely(SystemLockController.openNotificationListenerSettingsIntents())
                                            },
                                            onOpenAccessibilityShadeSettings = {
                                                launchSettingsSafely(SystemLockController.openAccessibilitySettingsIntents())
                                            },
                                            onOpenGroupPolicy = { viewModel.openAppWindow(DesktopAppType.GROUP_POLICY) },
                                            onOpenPermissions = { viewModel.openAppWindow(DesktopAppType.PERMISSIONS_HUB) },
                                            onOpenPhoneAppPermissions = { openPhoneAppPermissionsSettings() }
                                        )
                                        DesktopAppType.SNIPPING_TOOL -> SnippingToolWindow(
                                            latestScreenshotPath = latestScreenshotPath,
                                            recentScreenshots = recentScreenshots,
                                            onCaptureNow = { act, view -> viewModel.captureDesktopScreenshot(act, view) },
                                            onOpenScreenshot = { path -> viewModel.openDesktopFileOrFolder(path) },
                                            onCopyPath = { path -> viewModel.copyToClipboardAndRecord(path) },
                                            onRefresh = { viewModel.refreshScreenshots() }
                                        )
                                        DesktopAppType.BITLOCKER_VAULT -> BitLockerVaultWindow(
                                            entries = vaultEntries,
                                            candidateFiles = (desktopFiles + files).distinctBy { it.path },
                                            hasPinConfigured = preferences.vaultPinHash.isNotEmpty(),
                                            requirePinPolicy = preferences.groupPolicy.requireVaultPin,
                                            statusMessage = vaultStatusMessage,
                                            onSetVaultPin = { viewModel.setVaultPin(it) },
                                            onLockFile = { path, pin -> viewModel.lockFileToVault(path, pin) },
                                            onUnlockEntry = { entry, pin -> viewModel.unlockVaultEntry(entry, pin) },
                                            onDeleteEntry = { entry -> viewModel.deleteVaultEntry(entry) },
                                            onRefresh = { viewModel.refreshVaultEntries() }
                                        )
                                        DesktopAppType.GROUP_POLICY -> GroupPolicyWindow(
                                            policy = preferences.groupPolicy,
                                            onUpdatePolicy = { viewModel.updateGroupPolicy(it) },
                                            onResetDefaults = { viewModel.resetGroupPolicyDefaults() }
                                        )
                                    }
                                }
                            }

                            // Cross-Boundary File Explorer -> Desktop Drop Hot-Zone Banner
                            val showDropHotZone = activeDragPayload != null && sortedWindows.any { !it.isMinimized }
                            DisposableEffect(showDropHotZone) {
                                onDispose {
                                    viewModel.mouseController.desktopDropHotZoneBounds = Rect.Zero
                                }
                            }
                            if (showDropHotZone) {
                                DesktopDropHotZoneBanner(
                                    visible = true,
                                    isHovered = viewModel.mouseController.isOverDesktopDropHotZone,
                                    payloadLabel = activeDragPayload?.label.orEmpty(),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .onGloballyPositioned { coords ->
                                            viewModel.mouseController.desktopDropHotZoneBounds = coords.boundsInRoot()
                                        }
                                )
                            }

                            // Cursor-Anchored Windows 11 Desktop Right-Click Context Menu (In-Window Overlay Portal)
                            OsInWindowDropdownMenu(
                                expanded = showDesktopContextMenu,
                                onDismissRequest = { showDesktopContextMenu = false },
                                anchorBoundsInRoot = Rect(offset = contextMenuAnchorPx, size = Size(1f, 1f))
                            ) {
                                when (val target = activeRightClickTarget) {
                                    is RightClickTarget.DesktopShortcutItem -> {
                                        val isMultiSelected = selectedShortcutIds.size > 1 && target.id in selectedShortcutIds
                                        if (target.filePath != null) {
                                            val path = target.filePath
                                            Win11ContextMenuActionRow(
                                                actions = listOf(
                                                    Win11ContextQuickAction("Cut", Icons.Rounded.ContentCut) {
                                                        showDesktopContextMenu = false
                                                        viewModel.cutPathToClipboard(path)
                                                    },
                                                    Win11ContextQuickAction("Copy", Icons.Rounded.ContentCopy) {
                                                        showDesktopContextMenu = false
                                                        viewModel.copyPathToClipboard(path)
                                                    },
                                                    Win11ContextQuickAction("Rename", Icons.Rounded.DriveFileRenameOutline) {
                                                        showDesktopContextMenu = false
                                                        if (target.isPinnedFileShortcut && !target.isRealDesktopFile) {
                                                            renamePinnedTarget = target.id to target.label
                                                        } else {
                                                            renameFileTarget = path to target.label
                                                        }
                                                    },
                                                    Win11ContextQuickAction("Compress", Icons.Rounded.FolderZip, tint = IndigoAccent) {
                                                        showDesktopContextMenu = false
                                                        viewModel.compressPathToZip(path)
                                                    },
                                                    Win11ContextQuickAction(
                                                        label = "Delete",
                                                        icon = Icons.Rounded.Delete,
                                                        tint = ShutdownRed,
                                                        enabled = target.isRealDesktopFile
                                                    ) {
                                                        showDesktopContextMenu = false
                                                        viewModel.deletePathToRecycleBin(path)
                                                    }
                                                )
                                            )
                                            HorizontalDivider(color = GlassBorder)
                                        }
                                        OsMenuItem(
                                            text = { Text("Open ${target.label}") },
                                            leadingIcon = { Icon(Icons.Rounded.OpenWith, contentDescription = null, tint = CyanAccent) },
                                            trailingContent = { Win11ShortcutHintText("Enter") },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                when {
                                                    target.filePath != null -> viewModel.openDesktopFileOrFolder(target.filePath)
                                                    target.appType != null -> {
                                                        if (target.appType == DesktopAppType.GALLERY) viewModel.refreshGalleryMedia()
                                                        else if (target.appType == DesktopAppType.CLIPBOARD) viewModel.syncSystemClipboard()
                                                        viewModel.openAppWindow(target.appType)
                                                    }
                                                    target.packageName != null -> viewModel.launchInstalledOrInsideApp(target.packageName, activity)
                                                }
                                            }
                                        )
                                        if (target.filePath != null) {
                                            val path = target.filePath
                                            if (target.isDirectory && clipboardPath != null) {
                                                OsMenuItem(
                                                    text = { Text("Paste into '${target.label}'") },
                                                    leadingIcon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = CyanAccent) },
                                                    trailingContent = { Win11ShortcutHintText("Ctrl+V") },
                                                    onClick = {
                                                        showDesktopContextMenu = false
                                                        viewModel.pasteClipboardToFolder(path)
                                                    }
                                                )
                                            }
                                            if (target.isPinnedFileShortcut) {
                                                OsMenuItem(
                                                    text = { Text("Unpin Shortcut") },
                                                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, tint = AmberWarning) },
                                                    onClick = {
                                                        showDesktopContextMenu = false
                                                        viewModel.unpinDesktopFileShortcut(target.id)
                                                    }
                                                )
                                            }
                                            if (path.endsWith(".zip", ignoreCase = true) && !target.isDirectory) {
                                                OsMenuItem(
                                                    text = { Text("Extract All...") },
                                                    leadingIcon = { Icon(Icons.Rounded.Unarchive, contentDescription = null, tint = EmeraldSuccess) },
                                                    onClick = {
                                                        showDesktopContextMenu = false
                                                        viewModel.extractZipArchive(path)
                                                    }
                                                )
                                            }
                                            OsMenuItem(
                                                text = { Text("Properties") },
                                                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                                trailingContent = { Win11ShortcutHintText("Alt+Enter") },
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    val f = File(path)
                                                    val sizeText = if (f.isDirectory) "${f.listFiles()?.size ?: 0} items" else DeskDroidViewModel.formatBytes(f.length())
                                                    val kind = if (f.isDirectory) "Folder" else "File"
                                                    propertiesInfo = Triple(target.label, path, "$kind • $sizeText")
                                                }
                                            )
                                        }
                                        if (isMultiSelected) {
                                            val selectedAnyPaths = desktopShortcuts
                                                .filter { it.id in selectedShortcutIds && it.filePath != null }
                                                .mapNotNull { it.filePath }
                                            val selectedDeletablePaths = desktopShortcuts
                                                .filter { it.id in selectedShortcutIds && it.isRealDesktopFile && it.filePath != null }
                                                .mapNotNull { it.filePath }
                                            if (selectedAnyPaths.isNotEmpty()) {
                                                HorizontalDivider(color = GlassBorder)
                                                OsMenuItem(
                                                    text = { Text("Copy ${selectedAnyPaths.size} Selected") },
                                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = CyanAccent) },
                                                    trailingContent = { Win11ShortcutHintText("Ctrl+C") },
                                                    onClick = {
                                                        showDesktopContextMenu = false
                                                        viewModel.copyPathsToClipboard(selectedAnyPaths)
                                                    }
                                                )
                                                OsMenuItem(
                                                    text = { Text("Cut ${selectedAnyPaths.size} Selected") },
                                                    leadingIcon = { Icon(Icons.Rounded.ContentCut, contentDescription = null) },
                                                    trailingContent = { Win11ShortcutHintText("Ctrl+X") },
                                                    onClick = {
                                                        showDesktopContextMenu = false
                                                        viewModel.cutPathsToClipboard(selectedAnyPaths)
                                                    }
                                                )
                                                OsMenuItem(
                                                    text = { Text("Compress ${selectedAnyPaths.size} to ZIP") },
                                                    leadingIcon = { Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = IndigoAccent) },
                                                    onClick = {
                                                        showDesktopContextMenu = false
                                                        viewModel.compressPathsToZip(selectedAnyPaths)
                                                    }
                                                )
                                            }
                                            if (selectedDeletablePaths.isNotEmpty()) {
                                                OsMenuItem(
                                                    text = { Text("Delete ${selectedDeletablePaths.size} Selected Items", color = ShutdownRed) },
                                                    leadingIcon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = ShutdownRed) },
                                                    trailingContent = { Win11ShortcutHintText("Del") },
                                                    onClick = {
                                                        showDesktopContextMenu = false
                                                        viewModel.deletePathsToRecycleBin(selectedDeletablePaths)
                                                        selectedShortcutIds = emptySet()
                                                    }
                                                )
                                            }
                                        }
                                        if (target.packageName != null) {
                                            OsMenuItem(
                                                text = { Text("Open in Phone App") },
                                                leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) },
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    viewModel.forceOpenExternalPhoneApp(target.packageName, activity)
                                                }
                                            )
                                            OsMenuItem(
                                                text = { Text("Unpin from Desktop") },
                                                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, tint = AmberWarning) },
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    viewModel.togglePinPackage(target.packageName)
                                                }
                                            )
                                            OsMenuItem(
                                                text = { Text("App Info & Permissions") },
                                                leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    viewModel.openAppInfo(target.packageName, activity)
                                                }
                                            )
                                        }
                                        if (target.appType == DesktopAppType.RECYCLE_BIN) {
                                            OsMenuItem(
                                                text = { Text("Empty Recycle Bin", color = ShutdownRed) },
                                                leadingIcon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = ShutdownRed) },
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    viewModel.emptyRecycleBin()
                                                }
                                            )
                                        }
                                        HorizontalDivider(color = GlassBorder)
                                        OsMenuItem(
                                            text = { Text("Refresh Desktop") },
                                            leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                            trailingContent = { Win11ShortcutHintText("F5") },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.refreshDesktopFiles()
                                                viewModel.refreshSystemState()
                                                viewModel.refreshInstalledApps()
                                            }
                                        )
                                    }

                                    is RightClickTarget.FileExplorerItem -> {
                                        val item = target.item
                                        val batchMode = item.path in selectedExplorerPaths && selectedExplorerPaths.size > 1
                                        val batchTargets = if (batchMode) {
                                            files.filter { it.path in selectedExplorerPaths }.ifEmpty { listOf(item) }
                                        } else {
                                            listOf(item)
                                        }
                                        val targetPaths = batchTargets.map { it.path }
                                        val batchSuffix = if (batchTargets.size > 1) " (${batchTargets.size})" else ""
                                        Win11ContextMenuActionRow(
                                            actions = listOfNotNull(
                                                Win11ContextQuickAction("Cut", Icons.Rounded.ContentCut) {
                                                    showDesktopContextMenu = false
                                                    viewModel.cutPathsToClipboard(targetPaths)
                                                },
                                                Win11ContextQuickAction("Copy", Icons.Rounded.ContentCopy) {
                                                    showDesktopContextMenu = false
                                                    viewModel.copyPathsToClipboard(targetPaths)
                                                },
                                                if (!batchMode) {
                                                    Win11ContextQuickAction("Rename", Icons.Rounded.DriveFileRenameOutline) {
                                                        showDesktopContextMenu = false
                                                        renameFileTarget = item.path to item.name
                                                    }
                                                } else null,
                                                Win11ContextQuickAction("Compress", Icons.Rounded.FolderZip, tint = IndigoAccent) {
                                                    showDesktopContextMenu = false
                                                    viewModel.compressPathsToZip(targetPaths)
                                                },
                                                Win11ContextQuickAction("Delete", Icons.Rounded.Delete, tint = ShutdownRed) {
                                                    showDesktopContextMenu = false
                                                    viewModel.deletePathsToRecycleBin(targetPaths)
                                                    if (batchMode) viewModel.updateSelectedExplorerPaths(emptySet())
                                                }
                                            )
                                        )
                                        HorizontalDivider(color = GlassBorder)
                                        OsMenuItem(
                                            text = { Text("Open ${item.name}") },
                                            leadingIcon = { Icon(Icons.Rounded.OpenWith, contentDescription = null, tint = CyanAccent) },
                                            trailingContent = { Win11ShortcutHintText("Enter") },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openFileItem(item)
                                            }
                                        )
                                        if (item.isDirectory && clipboardPath != null) {
                                            OsMenuItem(
                                                text = { Text("Paste into folder") },
                                                leadingIcon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = CyanAccent) },
                                                trailingContent = { Win11ShortcutHintText("Ctrl+V") },
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    viewModel.pasteClipboardToFolder(item.path)
                                                }
                                            )
                                        }
                                        HorizontalDivider(color = GlassBorder)
                                        OsMenuItem(
                                            text = { Text("Move to folder...$batchSuffix") },
                                            leadingIcon = { Icon(Icons.Rounded.DriveFileMove, contentDescription = null, tint = AmberWarning) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.requestExplorerDestinationPicker(isMove = true, paths = targetPaths)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Copy to folder...$batchSuffix") },
                                            leadingIcon = { Icon(Icons.Rounded.FileCopy, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.requestExplorerDestinationPicker(isMove = false, paths = targetPaths)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Copy to Desktop$batchSuffix") },
                                            leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.copyPathsToDesktop(targetPaths)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Move to Desktop$batchSuffix") },
                                            leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = AmberWarning) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.movePathsToDesktop(targetPaths)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Send to Desktop (Shortcut)$batchSuffix") },
                                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, tint = EmeraldSuccess) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.pinPathsToDesktop(batchTargets)
                                            }
                                        )
                                        if (!batchMode && !item.isDirectory && item.extension == "zip") {
                                            OsMenuItem(
                                                text = { Text("Extract All...") },
                                                leadingIcon = { Icon(Icons.Rounded.Unarchive, contentDescription = null, tint = EmeraldSuccess) },
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    viewModel.extractZipArchive(item.path)
                                                }
                                            )
                                        }
                                        HorizontalDivider(color = GlassBorder)
                                        OsMenuItem(
                                            text = { Text("Properties") },
                                            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                            trailingContent = { Win11ShortcutHintText("Alt+Enter") },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                if (batchMode) {
                                                    val totalSize = batchTargets.sumOf { if (it.isDirectory) 0L else it.sizeBytes }
                                                    propertiesInfo = Triple(
                                                        "${batchTargets.size} items selected",
                                                        currentDir,
                                                        "Multiple items • ${DeskDroidViewModel.formatBytes(totalSize)}"
                                                    )
                                                } else {
                                                    val sizeText = if (item.isDirectory) "${item.childCount} items" else DeskDroidViewModel.formatBytes(item.sizeBytes)
                                                    val kind = if (item.isDirectory) "Folder" else "File (${item.extension})"
                                                    propertiesInfo = Triple(item.name, item.path, "$kind • $sizeText")
                                                }
                                            }
                                        )
                                    }

                                    is RightClickTarget.TaskbarWindowPill -> {
                                        val isSnapOpen = expandedContextSubmenu == "pill_snap"
                                        OsMenuItem(
                                            text = { Text(if (target.isMinimized) "Restore ${target.title}" else "Minimize ${target.title}") },
                                            leadingIcon = { Icon(Icons.Rounded.Minimize, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                if (target.isMinimized) viewModel.focusWindow(target.windowId)
                                                else viewModel.toggleMinimizeWindow(target.windowId)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Maximize") },
                                            leadingIcon = { Icon(Icons.Rounded.CropSquare, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.setWindowSnapMode(target.windowId, WindowSnapMode.MAXIMIZED)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Snap Layout") },
                                            leadingIcon = { Icon(Icons.Rounded.ViewColumn, contentDescription = null) },
                                            trailingContent = {
                                                Icon(
                                                    imageVector = if (isSnapOpen) Icons.Rounded.ExpandMore else Icons.Rounded.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = CoolGray,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            onClick = { expandedContextSubmenu = if (isSnapOpen) null else "pill_snap" }
                                        )
                                        if (isSnapOpen) {
                                            listOf(
                                                "Snap Left (50%)" to WindowSnapMode.SNAP_LEFT,
                                                "Snap Right (50%)" to WindowSnapMode.SNAP_RIGHT,
                                                "Snap Top Left (25%)" to WindowSnapMode.TOP_LEFT,
                                                "Snap Top Right (25%)" to WindowSnapMode.TOP_RIGHT,
                                                "Snap Bottom Left (25%)" to WindowSnapMode.BOTTOM_LEFT,
                                                "Snap Bottom Right (25%)" to WindowSnapMode.BOTTOM_RIGHT,
                                                "Restore Floating" to WindowSnapMode.FLOATING
                                            ).forEach { (label, mode) ->
                                                OsMenuItem(
                                                    text = { Text(label) },
                                                    modifier = Modifier.padding(start = 18.dp),
                                                    onClick = {
                                                        showDesktopContextMenu = false
                                                        viewModel.setWindowSnapMode(target.windowId, mode)
                                                    }
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = GlassBorder)
                                        OsMenuItem(
                                            text = { Text("Close Window", color = ShutdownRed) },
                                            leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, tint = ShutdownRed) },
                                            trailingContent = { Win11ShortcutHintText("Alt+F4") },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.closeWindow(target.windowId)
                                            }
                                        )
                                    }

                                    RightClickTarget.StartButton -> {
                                        OsMenuItem(
                                            text = { Text("Windows Terminal") },
                                            leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openAppWindow(DesktopAppType.TERMINAL)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Task Manager") },
                                            leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openAppWindow(DesktopAppType.TASK_MANAGER)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("File Explorer") },
                                            leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null, tint = AmberWarning) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openAppWindow(DesktopAppType.FILE_EXPLORER)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Snipping Tool (Screenshot)") },
                                            leadingIcon = { Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = Color(0xFFF472B6)) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openAppWindow(DesktopAppType.SNIPPING_TOOL)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("BitLocker Personal Vault") },
                                            leadingIcon = { Icon(Icons.Rounded.EnhancedEncryption, contentDescription = null, tint = EmeraldSuccess) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openAppWindow(DesktopAppType.BITLOCKER_VAULT)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Group Policy (gpedit.msc)") },
                                            leadingIcon = { Icon(Icons.Rounded.Policy, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openAppWindow(DesktopAppType.GROUP_POLICY)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Run... (Win + R)") },
                                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = EmeraldSuccess) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openRunDialog()
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Settings") },
                                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openAppWindow(DesktopAppType.SETTINGS)
                                            }
                                        )
                                        HorizontalDivider(color = GlassBorder)
                                        OsMenuItem(
                                            text = { Text("Lock PC") },
                                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberWarning) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.lockPcScreen()
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Shut down", color = ShutdownRed) },
                                            leadingIcon = { Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = ShutdownRed) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openShutdownPrompt()
                                            }
                                        )
                                    }

                                    RightClickTarget.TaskbarArea -> {
                                        OsMenuItem(
                                            text = { Text("Task Manager") },
                                            leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openAppWindow(DesktopAppType.TASK_MANAGER)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text(if (preferences.taskbarLeftAligned) "Center Taskbar Icons" else "Align Taskbar Left") },
                                            leadingIcon = { Icon(Icons.Rounded.ViewColumn, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.setTaskbarLeftAligned(!preferences.taskbarLeftAligned)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text(if (preferences.showQuickShortcutBar) "Hide Quick Shortcut Bar" else "Show Quick Shortcut Bar") },
                                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.setShowQuickShortcutBar(!preferences.showQuickShortcutBar)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Run... (Win + R)") },
                                            leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openRunDialog()
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Show the desktop") },
                                            leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.minimizeAllWindows()
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Taskbar & mouse settings") },
                                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openSettingsAtTab(3)
                                            }
                                        )
                                        HorizontalDivider(color = GlassBorder)
                                        OsMenuItem(
                                            text = { Text("Lock PC") },
                                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberWarning) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.lockPcScreen()
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Shut down", color = ShutdownRed) },
                                            leadingIcon = { Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = ShutdownRed) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openShutdownPrompt()
                                            }
                                        )
                                    }

                                    is RightClickTarget.BrowserPage -> {
                                        val actions = viewModel.mouseController.getBrowserActions(target.windowId)
                                        OsMenuItem(
                                            text = { Text("Back") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                actions?.goBack?.invoke()
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Forward") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                actions?.goForward?.invoke()
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Reload") },
                                            leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                actions?.reload?.invoke()
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("New Tab") },
                                            leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                actions?.newTab?.invoke()
                                            }
                                        )
                                        HorizontalDivider(color = GlassBorder)
                                        OsMenuItem(
                                            text = { Text(if (actions?.isDesktopMode?.invoke() == true) "Switch to Mobile View" else "Switch to PC Desktop Site") },
                                            leadingIcon = { Icon(Icons.Rounded.Computer, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                actions?.toggleDesktopMode?.invoke()
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Copy Page URL") },
                                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                actions?.currentUrl?.invoke()?.let { url ->
                                                    if (url.isNotBlank()) viewModel.copyToClipboardAndRecord(url)
                                                }
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Bookmark This Page") },
                                            leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = EmeraldSuccess) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                actions?.bookmarkPage?.invoke()
                                            }
                                        )
                                    }

                                    is RightClickTarget.TextInputBox -> {
                                        val latestClip = preferences.clipboardEntries.firstOrNull()?.text
                                        if (!latestClip.isNullOrBlank()) {
                                            OsMenuItem(
                                                text = { Text("Copy Latest Clip Again") },
                                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = CyanAccent) },
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    viewModel.copyToClipboardAndRecord(latestClip)
                                                }
                                            )
                                        }
                                        OsMenuItem(
                                            text = { Text("Open Clipboard History (Win + V)") },
                                            leadingIcon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.syncSystemClipboard()
                                                viewModel.openAppWindow(DesktopAppType.CLIPBOARD)
                                            }
                                        )
                                    }

                                    is RightClickTarget.WindowFrame -> {
                                        val targetWin = windows.firstOrNull { it.id == target.windowId }
                                        val isWinSnapOpen = expandedContextSubmenu == "win_snap"
                                        OsMenuItem(
                                            text = { Text(if (targetWin?.isMaximized == true) "Restore Window" else "Maximize") },
                                            leadingIcon = { Icon(Icons.Rounded.CropSquare, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.toggleMaximizeWindow(target.windowId)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Minimize") },
                                            leadingIcon = { Icon(Icons.Rounded.Minimize, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.toggleMinimizeWindow(target.windowId)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Snap Layout") },
                                            leadingIcon = { Icon(Icons.Rounded.ViewColumn, contentDescription = null) },
                                            trailingContent = {
                                                Icon(
                                                    imageVector = if (isWinSnapOpen) Icons.Rounded.ExpandMore else Icons.Rounded.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = CoolGray,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            onClick = { expandedContextSubmenu = if (isWinSnapOpen) null else "win_snap" }
                                        )
                                        if (isWinSnapOpen) {
                                            listOf(
                                                "Snap Left (50%)" to WindowSnapMode.SNAP_LEFT,
                                                "Snap Right (50%)" to WindowSnapMode.SNAP_RIGHT,
                                                "Snap Top Left (25%)" to WindowSnapMode.TOP_LEFT,
                                                "Snap Top Right (25%)" to WindowSnapMode.TOP_RIGHT,
                                                "Snap Bottom Left (25%)" to WindowSnapMode.BOTTOM_LEFT,
                                                "Snap Bottom Right (25%)" to WindowSnapMode.BOTTOM_RIGHT,
                                                "Restore Floating" to WindowSnapMode.FLOATING
                                            ).forEach { (label, mode) ->
                                                OsMenuItem(
                                                    text = { Text(label) },
                                                    modifier = Modifier.padding(start = 18.dp),
                                                    onClick = {
                                                        showDesktopContextMenu = false
                                                        viewModel.setWindowSnapMode(target.windowId, mode)
                                                    }
                                                )
                                            }
                                        }
                                        OsMenuItem(
                                            text = { Text("Clipboard History") },
                                            leadingIcon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = CyanAccent) },
                                            trailingContent = { Win11ShortcutHintText("Win+V") },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.syncSystemClipboard()
                                                viewModel.openAppWindow(DesktopAppType.CLIPBOARD)
                                            }
                                        )
                                        HorizontalDivider(color = GlassBorder)
                                        OsMenuItem(
                                            text = { Text("Close ${target.title}", color = ShutdownRed) },
                                            leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, tint = ShutdownRed) },
                                            trailingContent = { Win11ShortcutHintText("Alt+F4") },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.closeWindow(target.windowId)
                                            }
                                        )
                                    }

                                    RightClickTarget.DesktopWallpaper -> {
                                        val isViewOpen = expandedContextSubmenu == "view"
                                        val isSortOpen = expandedContextSubmenu == "sort"
                                        val isNewOpen = expandedContextSubmenu == "new"
                                        OsMenuItem(
                                            text = { Text("View (${preferences.iconSize.name.lowercase().replaceFirstChar { it.uppercase() }})") },
                                            leadingIcon = { Icon(Icons.Rounded.ViewModule, contentDescription = null) },
                                            trailingContent = {
                                                Icon(
                                                    imageVector = if (isViewOpen) Icons.Rounded.ExpandMore else Icons.Rounded.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = CoolGray,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            onClick = { expandedContextSubmenu = if (isViewOpen) null else "view" }
                                        )
                                        if (isViewOpen) {
                                            listOf(
                                                "Small icons" to DesktopIconSize.SMALL,
                                                "Medium icons" to DesktopIconSize.MEDIUM,
                                                "Large icons" to DesktopIconSize.LARGE
                                            ).forEach { (label, sz) ->
                                                OsMenuItem(
                                                    text = {
                                                        Text(
                                                            text = if (preferences.iconSize == sz) "• $label" else label,
                                                            fontWeight = if (preferences.iconSize == sz) FontWeight.SemiBold else FontWeight.Normal
                                                        )
                                                    },
                                                    modifier = Modifier.padding(start = 18.dp),
                                                    onClick = {
                                                        showDesktopContextMenu = false
                                                        viewModel.setIconSize(sz)
                                                    }
                                                )
                                            }
                                            HorizontalDivider(color = GlassBorder)
                                            OsMenuItem(
                                                text = {
                                                    Text(
                                                        text = if (preferences.autoArrangeDesktopIcons) "✓ Auto arrange icons" else "Auto arrange icons",
                                                        fontWeight = if (preferences.autoArrangeDesktopIcons) FontWeight.SemiBold else FontWeight.Normal
                                                    )
                                                },
                                                modifier = Modifier.padding(start = 18.dp),
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    viewModel.setAutoArrangeDesktopIcons(!preferences.autoArrangeDesktopIcons)
                                                }
                                            )
                                            OsMenuItem(
                                                text = {
                                                    Text(
                                                        text = if (preferences.alignDesktopIconsToGrid) "✓ Align icons to grid" else "Align icons to grid",
                                                        fontWeight = if (preferences.alignDesktopIconsToGrid) FontWeight.SemiBold else FontWeight.Normal
                                                    )
                                                },
                                                modifier = Modifier.padding(start = 18.dp),
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    viewModel.setAlignDesktopIconsToGrid(!preferences.alignDesktopIconsToGrid)
                                                }
                                            )
                                        }

                                        OsMenuItem(
                                            text = { Text("Sort by (${desktopSortMode.label})") },
                                            leadingIcon = { Icon(Icons.Rounded.SortByAlpha, contentDescription = null) },
                                            trailingContent = {
                                                Icon(
                                                    imageVector = if (isSortOpen) Icons.Rounded.ExpandMore else Icons.Rounded.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = CoolGray,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            onClick = { expandedContextSubmenu = if (isSortOpen) null else "sort" }
                                        )
                                        if (isSortOpen) {
                                            listOf(DesktopSortMode.NAME, DesktopSortMode.TYPE).forEach { mode ->
                                                OsMenuItem(
                                                    text = {
                                                        Text(
                                                            text = if (desktopSortMode == mode) "• ${mode.label}" else mode.label,
                                                            fontWeight = if (desktopSortMode == mode) FontWeight.SemiBold else FontWeight.Normal
                                                        )
                                                    },
                                                    modifier = Modifier.padding(start = 18.dp),
                                                    onClick = {
                                                        showDesktopContextMenu = false
                                                        viewModel.setDesktopSortMode(mode)
                                                    }
                                                )
                                            }
                                        }

                                        OsMenuItem(
                                            text = { Text("Refresh") },
                                            leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                            trailingContent = { Win11ShortcutHintText("F5") },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.refreshDesktopFiles()
                                                viewModel.refreshSystemState()
                                                viewModel.loadDirectory(currentDir)
                                                viewModel.refreshRecycleBin()
                                            }
                                        )
                                        if (clipboardPath != null || clipboardFilePaths.isNotEmpty()) {
                                            val clipLabel = if (clipboardFilePaths.size > 1) {
                                                "Paste ${clipboardFilePaths.size} items"
                                            } else {
                                                val p = clipboardPath ?: clipboardFilePaths.first()
                                                "Paste '${File(p).name}'"
                                            }
                                            OsMenuItem(
                                                text = { Text(clipLabel) },
                                                leadingIcon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = EmeraldSuccess) },
                                                trailingContent = { Win11ShortcutHintText("Ctrl+V") },
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    viewModel.pasteClipboardToDesktop()
                                                }
                                            )
                                        }
                                        HorizontalDivider(color = GlassBorder)
                                        OsMenuItem(
                                            text = { Text("New") },
                                            leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = AmberWarning) },
                                            trailingContent = {
                                                Icon(
                                                    imageVector = if (isNewOpen) Icons.Rounded.ExpandMore else Icons.Rounded.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = CoolGray,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            onClick = { expandedContextSubmenu = if (isNewOpen) null else "new" }
                                        )
                                        if (isNewOpen) {
                                            OsMenuItem(
                                                text = { Text("Folder") },
                                                leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = AmberWarning) },
                                                modifier = Modifier.padding(start = 18.dp),
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    showDesktopNewFolderDialog = true
                                                }
                                            )
                                            OsMenuItem(
                                                text = { Text("Text Document") },
                                                leadingIcon = { Icon(Icons.Rounded.NoteAdd, contentDescription = null, tint = CyanAccent) },
                                                modifier = Modifier.padding(start = 18.dp),
                                                onClick = {
                                                    showDesktopContextMenu = false
                                                    val stamp = System.currentTimeMillis() % 10000
                                                    viewModel.createNewTextFileOnDesktop("Note_$stamp.txt")
                                                }
                                            )
                                        }
                                        HorizontalDivider(color = GlassBorder)
                                        OsMenuItem(
                                            text = { Text("Run...") },
                                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CyanAccent) },
                                            trailingContent = { Win11ShortcutHintText("Win+R") },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openRunDialog()
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Snipping Tool") },
                                            leadingIcon = { Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = Color(0xFFF472B6)) },
                                            trailingContent = { Win11ShortcutHintText("Win+Shift+S") },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openAppWindow(DesktopAppType.SNIPPING_TOOL)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Open in Terminal") },
                                            leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openAppWindow(DesktopAppType.TERMINAL)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Pull Down Phone Shade") },
                                            leadingIcon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = EmeraldSuccess) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.pullDownPhoneNotificationShade()
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Personalize") },
                                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openSettingsAtTab(3)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Shut down", color = ShutdownRed) },
                                            leadingIcon = { Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = ShutdownRed) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.openShutdownPrompt()
                                            }
                                        )
                                    }
                                }
                            }

                            // Windows 11 Pro Visual Overlays (Edge Snap Preview, Marquee Box, Snap Layouts, Taskbar Live Preview, Tooltips, Drag Ghost, Reposition Mode)
                            WindowEdgeSnapPreviewOverlay(
                                snapMode = viewModel.mouseController.windowEdgeSnapPreview
                            )

                            MarqueeSelectionOverlay(
                                marqueeRect = viewModel.mouseController.marqueeSelectionRect,
                                workspaceBounds = workspaceRootBounds
                            )

                            viewModel.mouseController.hoveredMaximizeWindow?.let { (winId, anchorRect) ->
                                val maxWin = windows.firstOrNull { it.id == winId }
                                if (maxWin != null) {
                                    Win11SnapLayoutsPopup(
                                        anchorRect = anchorRect,
                                        workspaceBounds = workspaceRootBounds,
                                        currentSnapMode = maxWin.snapMode,
                                        onSelectSnapMode = { mode -> viewModel.setWindowSnapMode(winId, mode) },
                                        onDismiss = { viewModel.mouseController.clearMaximizeHover() }
                                    )
                                }
                            }

                            viewModel.mouseController.hoveredTaskbarWindow?.let { (taskWin, anchorRect) ->
                                Win11TaskbarLivePreviewPopup(
                                    window = taskWin,
                                    anchorRect = anchorRect,
                                    workspaceBounds = workspaceRootBounds,
                                    onFocusOrRestore = { viewModel.focusWindow(taskWin.id) },
                                    onClose = { viewModel.closeWindow(taskWin.id) }
                                )
                            }

                            viewModel.mouseController.hoveredTooltip?.let { (tipText, anchorRect) ->
                                CursorHoverTooltipOverlay(
                                    text = tipText,
                                    anchorRect = anchorRect,
                                    workspaceBounds = workspaceRootBounds
                                )
                            }

                            viewModel.mouseController.activeDragPayload?.let { dragPayload ->
                                val dropLabel = viewModel.mouseController.hoveredDropFolderId?.let { fId ->
                                    desktopShortcuts.firstOrNull { it.id == fId }?.label
                                }
                                DragPayloadGhostPill(
                                    payload = dragPayload,
                                    cursorPosition = viewModel.mouseController.cursorPosition,
                                    isOverDesktop = viewModel.mouseController.isDragOverDesktop,
                                    hoveredDropFolderLabel = dropLabel,
                                    workspaceBounds = workspaceRootBounds
                                )
                            }

                            // Quick Keyboard Shortcut Bar (Win+R, Win+Shift+S, Win+V, Ctrl+Alt+Del)
                            QuickShortcutBarOverlay(
                                visible = preferences.showQuickShortcutBar,
                                onRunClick = { viewModel.openRunDialog() },
                                onSnipClick = { viewModel.openAppWindow(DesktopAppType.SNIPPING_TOOL) },
                                onClipboardClick = {
                                    viewModel.syncSystemClipboard()
                                    viewModel.openAppWindow(DesktopAppType.CLIPBOARD)
                                },
                                onLockClick = { viewModel.lockPcScreen() },
                                modifier = Modifier.align(Alignment.TopCenter)
                            )

                            // Transient Top-Right Windows 11 Toast Notification Banner
                            OsToastNotificationBanner(
                                toast = activeToastNotification,
                                onDismiss = { viewModel.dismissActiveToast() },
                                onClick = { n ->
                                    viewModel.dismissActiveToast()
                                    n.targetApp?.let { viewModel.openAppWindow(it) }
                                },
                                modifier = Modifier.align(Alignment.TopEnd)
                            )

                            // Windows 11 Volume HUD (pops up when adjusting sound with mouse wheel)
                            VolumeOsdOverlay(
                                visible = isVolumeHudVisible,
                                volumeFraction = volumeFraction,
                                isWheelVolumeMode = viewModel.mouseController.isWheelVolumeMode,
                                modifier = Modifier.align(Alignment.TopCenter)
                            )

                            // Windows 11 Task View Multi-Window + Virtual Desktop Switcher
                            TaskViewOverlay(
                                visible = isTaskViewOpen,
                                windows = windows,
                                virtualDesktops = virtualDesktops,
                                activeDesktopIndex = activeDesktopIndex,
                                onSelectDesktop = { viewModel.switchVirtualDesktop(it) },
                                onAddDesktop = { viewModel.addVirtualDesktop() },
                                onCloseDesktop = { viewModel.closeVirtualDesktop(it) },
                                onMoveWindowToDesktop = { winId, deskIdx ->
                                    viewModel.moveWindowToDesktop(winId, deskIdx)
                                },
                                onFocusWindow = { viewModel.focusWindow(it) },
                                onCloseWindow = { viewModel.closeWindow(it) },
                                onDismiss = { viewModel.closeOverlays() }
                            )

                            // Bottom-Left Windows 11 Widgets Flyout
                            WidgetsFlyoutOverlay(
                                visible = isWidgetsOpen,
                                telemetry = telemetry,
                                onOpenTaskManager = { viewModel.openAppWindow(DesktopAppType.TASK_MANAGER) },
                                onOpenBrowser = { viewModel.openAppWindow(DesktopAppType.BROWSER) },
                                onOpenSettings = { viewModel.openAppWindow(DesktopAppType.SETTINGS) },
                                modifier = Modifier.align(Alignment.BottomStart)
                            )

                            // Centered Windows 11 Start Menu (Pinned + Recommended + Global Search + Footer)
                            val searchHits = remember(startSearchQuery, globalFileSearchHits, installedApps) {
                                viewModel.buildGlobalSearchHits(startSearchQuery, globalFileSearchHits)
                            }
                            StartMenuOverlay(
                                visible = isStartMenuOpen,
                                installedApps = installedApps,
                                pinnedPackages = preferences.pinnedPackages,
                                recommendedItems = recommendedItems,
                                userName = preferences.pcUserName,
                                globalSearchHits = searchHits,
                                onSearchQueryChanged = { q ->
                                    startSearchQuery = q
                                    viewModel.updateGlobalSearchQuery(q)
                                },
                                onClickSearchHit = { hit ->
                                    viewModel.closeOverlays()
                                    when (hit.kind) {
                                        GlobalSearchKind.BUILTIN_APP -> hit.appType?.let { viewModel.openAppWindow(it) }
                                        GlobalSearchKind.INSTALLED_APP -> hit.packageName?.let { viewModel.launchInstalledOrInsideApp(it, activity) }
                                        GlobalSearchKind.SETTINGS_SECTION -> viewModel.openSettingsAtTab(hit.settingsTabIndex ?: 0)
                                        GlobalSearchKind.WORKSPACE_FILE -> hit.filePath?.let { viewModel.openDesktopFileOrFolder(it) }
                                    }
                                },
                                mouseController = viewModel.mouseController,
                                onDismiss = { viewModel.closeOverlays() },
                                onOpenBuiltInApp = { viewModel.openAppWindow(it) },
                                onOpenRecommended = { item ->
                                    viewModel.openAppWindow(item.appType, payload = item.payload, customTitle = item.title)
                                },
                                onLaunchInstalledApp = { viewModel.launchInstalledOrInsideApp(it, activity) },
                                onTogglePinApp = { viewModel.togglePinPackage(it) },
                                onLockPc = { viewModel.lockPcScreen() },
                                onRestartPc = { viewModel.restartPcSession() },
                                onShutdownClick = { viewModel.openShutdownPrompt() },
                                modifier = Modifier.align(
                                    if (preferences.taskbarLeftAligned) Alignment.BottomStart else Alignment.BottomCenter
                                )
                            )

                            // System Tray Hidden Icons Flyout (^)
                            HiddenTrayFlyout(
                                visible = isHiddenTrayOpen,
                                isMouseVisible = preferences.isFloatingMouseVisible,
                                isMouseLocked = preferences.isFloatingMouseLocked,
                                telemetry = telemetry,
                                onToggleMouseVisible = { viewModel.toggleFloatingMouseVisible() },
                                onToggleMouseLocked = { viewModel.toggleFloatingMouseLocked() },
                                onOpenPermissions = { viewModel.openAppWindow(DesktopAppType.PERMISSIONS_HUB) },
                                onShutdownClick = { viewModel.openShutdownPrompt() },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )

                            // Action Center Quick Settings Flyout (Real Volume & Brightness + Phone Shade)
                            ControlCenterOverlay(
                                visible = isControlCenterOpen,
                                preferences = preferences,
                                telemetry = telemetry,
                                isTrackpadVisible = preferences.isFloatingMouseVisible,
                                volumeFraction = volumeFraction,
                                brightnessFraction = brightnessFraction,
                                onVolumeChange = { viewModel.setVolumeFraction(it, showHud = false) },
                                onAdjustVolumeStep = { viewModel.adjustVolumeByStep(it) },
                                onBrightnessChange = { viewModel.setBrightnessFraction(it, activity) },
                                onVolumeZoneBoundsChanged = { rect ->
                                    viewModel.mouseController.updateControlCenterVolumeBounds(rect)
                                },
                                onOrientationChange = { viewModel.setOrientationPreference(it) },
                                onToggleNightLight = { viewModel.setNightLightEnabled(!preferences.nightLightEnabled) },
                                onToggleTheme = { viewModel.setIsDarkTheme(!preferences.isDarkTheme) },
                                onToggleTrackpad = { viewModel.toggleFloatingMouseVisible() },
                                onToggleLockTask = {
                                    if (activity != null) {
                                        if (SystemLockController.isInLockTaskMode(context)) {
                                            viewModel.openShutdownPrompt()
                                        } else {
                                            SystemLockController.startStrictLockTask(activity)
                                            viewModel.refreshSystemState()
                                        }
                                    }
                                },
                                onOpenPermissionsHub = { viewModel.openAppWindow(DesktopAppType.PERMISSIONS_HUB) },
                                onOpenSettings = { viewModel.openAppWindow(DesktopAppType.SETTINGS) },
                                onOpenWifiSettings = {
                                    runWithJitPermission(Manifest.permission.ACCESS_FINE_LOCATION) {
                                        viewModel.openSystemWifiPanel(activity)
                                    }
                                },
                                onOpenBluetoothSettings = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        runWithJitPermission(Manifest.permission.BLUETOOTH_CONNECT) {
                                            viewModel.openSystemBluetoothSettings(activity)
                                        }
                                    } else {
                                        viewModel.openSystemBluetoothSettings(activity)
                                    }
                                },
                                onPullPhoneShade = { viewModel.pullDownPhoneNotificationShade() },
                                onPullPhoneQuickSettings = { viewModel.pullDownPhoneQuickSettings() },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )

                            // Calendar & Action Center Notification Flyout (OS + Live Phone Notifications)
                            CalendarFlyoutOverlay(
                                visible = isCalendarOpen,
                                telemetry = telemetry,
                                notifications = notifications,
                                livePhoneNotifications = livePhoneNotifications,
                                isNotificationListenerEnabled = telemetry.isNotificationListenerEnabled,
                                onDismissNotification = { viewModel.dismissNotification(it) },
                                onClearAllNotifications = { viewModel.clearAllNotifications() },
                                onClickNotification = { n ->
                                    viewModel.dismissNotification(n.id)
                                    n.targetApp?.let { viewModel.openAppWindow(it) }
                                },
                                onClickLivePhoneNotification = { viewModel.clickLivePhoneNotification(it, activity) },
                                onDismissLivePhoneNotification = { viewModel.dismissLivePhoneNotification(it) },
                                onEnableNotificationListener = {
                                    launchSettingsSafely(SystemLockController.openNotificationListenerSettingsIntents())
                                },
                                onPullPhoneShade = { viewModel.pullDownPhoneNotificationShade() },
                                onOpenCalendarApp = {
                                    viewModel.closeOverlays()
                                    viewModel.openAppWindow(DesktopAppType.CALENDAR)
                                },
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )

                            // Windows 11 Alt+Tab Window Switcher HUD
                            AltTabSwitcherOverlay(
                                visible = isAltTabOpen,
                                windows = desktopWindows,
                                selectedIndex = altTabSelectedIndex,
                                onSelectWindow = { viewModel.selectAltTabWindow(it) },
                                onCloseWindow = { viewModel.closeWindow(it) },
                                onDismiss = { viewModel.dismissAltTab() }
                            )
                    }

                    // Exact 3-Zone Windows 11 Pro 24H2 Taskbar
                    DesktopTaskbar(
                        windows = desktopWindows,
                        focusedWindowId = focusedWindow?.id,
                        hoveredWindowId = viewModel.mouseController.hoveredTaskbarWindow?.first?.id,
                        telemetry = telemetry,
                        isStartMenuOpen = isStartMenuOpen,
                        isWidgetsOpen = isWidgetsOpen,
                        isHiddenTrayOpen = isHiddenTrayOpen,
                        isControlCenterOpen = isControlCenterOpen,
                        isCalendarOpen = isCalendarOpen,
                        isTaskViewOpen = isTaskViewOpen,
                        taskbarLeftAligned = preferences.taskbarLeftAligned,
                        showBatteryPercentage = preferences.showBatteryPercentage,
                        showWidgets = preferences.showWidgetsOnTaskbar,
                        showTaskView = preferences.showTaskViewOnTaskbar,
                        use24HourClock = preferences.use24HourClock,
                        unreadNotificationCount = notifications.size + livePhoneNotifications.size,
                        activeDesktopIndex = activeDesktopIndex,
                        onWidgetsClick = { viewModel.toggleWidgetsFlyout() },
                        onStartClick = { viewModel.toggleStartMenu() },
                        onStartLongPress = { bounds ->
                            activeRightClickTarget = RightClickTarget.StartButton
                            contextMenuAnchorPx = bounds.topLeft
                            showDesktopContextMenu = true
                        },
                        onStartBoundsChanged = { rect ->
                            viewModel.mouseController.updateStartButtonBounds(rect)
                        },
                        onTaskViewClick = { viewModel.toggleTaskView() },
                        onQuickOpenApp = { viewModel.openAppWindow(it) },
                        onWindowPillClick = { win ->
                            if (win.id == focusedWindow?.id && !win.isMinimized) {
                                viewModel.toggleMinimizeWindow(win.id)
                            } else {
                                viewModel.focusWindow(win.id)
                            }
                        },
                        onTaskbarWindowBoundsChanged = { win, rect ->
                            viewModel.mouseController.registerTaskbarWindowRegion(rect, win)
                        },
                        onTaskbarWindowDisposed = { winId ->
                            viewModel.mouseController.unregisterTaskbarWindowRegion(winId)
                        },
                        onMinimizeAllClick = { viewModel.minimizeAllWindows() },
                        onToggleHiddenTray = { viewModel.toggleHiddenTrayFlyout() },
                        onToggleControlCenter = { viewModel.toggleControlCenter() },
                        onToggleCalendar = { viewModel.toggleCalendarFlyout() },
                        onOpenClipboard = {
                            viewModel.syncSystemClipboard()
                            viewModel.openAppWindow(DesktopAppType.CLIPBOARD)
                        },
                        onVolumeAreaBoundsChanged = { rect ->
                            viewModel.mouseController.updateTaskbarVolumeBounds(rect)
                        },
                        onTaskbarBoundsChanged = { rect ->
                            viewModel.mouseController.updateTaskbarAreaBounds(rect)
                        },
                        onAltTabClick = { viewModel.openOrCycleAltTab() }
                    )
                }

                // Warm Eye-Care Night Light Tint
                if (preferences.nightLightEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NightLightAmber)
                    )
                }
            }
        }

        // Mandatory Lock Readiness Boot Gate (Default Home + Auto Screen Pinning)
        if (shouldShowBootLockGate) {
            BootLockGateOverlay(
                telemetry = telemetry,
                onRequestDefaultLauncher = { requestDefaultLauncherAction() },
                onOpenHomeSettingsFallback = { openHomeSettingsFallbackAction() },
                onActivateScreenPinning = { activateScreenPinningAction() },
                onOpenPinningSecuritySettings = { openPinningSecuritySettingsAction() },
                onRefreshStatus = { viewModel.refreshSystemState() },
                onShutdownClick = { viewModel.openShutdownPrompt() }
            )
        }

        if (showDesktopNewFolderDialog) {
            var folderName by remember { mutableStateOf("New Folder") }
            OsInWindowDialog(
                onDismissRequest = { showDesktopNewFolderDialog = false },
                title = { Text("Create New Folder on Desktop") },
                text = {
                    Win11TextBox(
                        value = folderName,
                        onValueChange = { folderName = it },
                        label = "Folder Name",
                        onSubmit = {
                            viewModel.createNewFolderOnDesktop(folderName)
                            showDesktopNewFolderDialog = false
                        }
                    )
                },
                confirmButton = {
                    Win11FluentButton(
                        text = "Create",
                        isPrimary = true,
                        onClick = {
                            viewModel.createNewFolderOnDesktop(folderName)
                            showDesktopNewFolderDialog = false
                        }
                    )
                },
                dismissButton = {
                    Win11FluentButton(
                        text = "Cancel",
                        isPrimary = false,
                        onClick = { showDesktopNewFolderDialog = false }
                    )
                }
            )
        }

        // Desktop Drop Action Choice (Copy / Move / Shortcut / Cancel)
        viewModel.mouseController.pendingDesktopDrop?.let { (dropPayload, _) ->
            when (dropPayload) {
                is DragPayload.FileOrFolder -> {
                    DesktopDropChoiceDialog(
                        payload = dropPayload,
                        targetFolderName = null,
                        onCopyHere = {
                            viewModel.copyItemToDesktop(dropPayload.item.path)
                            viewModel.mouseController.consumePendingDesktopDrop()
                        },
                        onMoveHere = {
                            viewModel.moveItemToDesktop(dropPayload.item.path)
                            viewModel.mouseController.consumePendingDesktopDrop()
                        },
                        onCreateShortcut = {
                            viewModel.pinFileOrFolderToDesktop(dropPayload.item)
                            viewModel.mouseController.consumePendingDesktopDrop()
                        },
                        onCancel = {
                            viewModel.mouseController.consumePendingDesktopDrop()
                        }
                    )
                }
                is DragPayload.MultipleFiles -> {
                    val paths = dropPayload.items.map { it.path }
                    DesktopDropChoiceDialog(
                        payload = dropPayload,
                        targetFolderName = null,
                        onCopyHere = {
                            viewModel.copyPathsToDesktop(paths)
                            viewModel.mouseController.consumePendingDesktopDrop()
                        },
                        onMoveHere = {
                            viewModel.movePathsToDesktop(paths)
                            viewModel.mouseController.consumePendingDesktopDrop()
                        },
                        onCreateShortcut = {
                            viewModel.pinPathsToDesktop(dropPayload.items)
                            viewModel.mouseController.consumePendingDesktopDrop()
                        },
                        onCancel = {
                            viewModel.mouseController.consumePendingDesktopDrop()
                        }
                    )
                }
                else -> viewModel.mouseController.consumePendingDesktopDrop()
            }
        }

        // Folder Drop Action Choice (Copy into folder / Move into folder / Cancel)
        pendingFolderDrop?.let { (dropPayload, destPath, destName) ->
            val srcPaths = when (dropPayload) {
                is DragPayload.FileOrFolder -> listOf(dropPayload.item.path)
                is DragPayload.MultipleFiles -> dropPayload.items.map { it.path }
                is DragPayload.PinnedFileShortcut -> listOf(dropPayload.shortcut.path)
                else -> emptyList()
            }
            if (srcPaths.isNotEmpty()) {
                DesktopDropChoiceDialog(
                    payload = dropPayload,
                    targetFolderName = destName,
                    onCopyHere = {
                        viewModel.copyPathsToFolder(srcPaths, destPath)
                        pendingFolderDrop = null
                    },
                    onMoveHere = {
                        viewModel.movePathsToFolder(srcPaths, destPath)
                        pendingFolderDrop = null
                    },
                    onCreateShortcut = { pendingFolderDrop = null },
                    onCancel = { pendingFolderDrop = null }
                )
            } else {
                pendingFolderDrop = null
            }
        }

        // Desktop / Explorer Right-Click Rename Dialog
        renameFileTarget?.let { (filePath, currentName) ->
            var newName by remember(filePath) { mutableStateOf(currentName) }
            OsInWindowDialog(
                onDismissRequest = { renameFileTarget = null },
                title = { Text("Rename") },
                text = {
                    Win11TextBox(
                        value = newName,
                        onValueChange = { newName = it },
                        label = "New Name",
                        onSubmit = {
                            viewModel.renamePath(filePath, newName)
                            renameFileTarget = null
                        }
                    )
                },
                confirmButton = {
                    Win11FluentButton(
                        text = "Save",
                        isPrimary = true,
                        onClick = {
                            viewModel.renamePath(filePath, newName)
                            renameFileTarget = null
                        }
                    )
                },
                dismissButton = {
                    Win11FluentButton(
                        text = "Cancel",
                        isPrimary = false,
                        onClick = { renameFileTarget = null }
                    )
                }
            )
        }

        // Pinned Desktop Shortcut Rename Dialog
        renamePinnedTarget?.let { (shortcutId, currentLabel) ->
            var newLabel by remember(shortcutId) { mutableStateOf(currentLabel) }
            OsInWindowDialog(
                onDismissRequest = { renamePinnedTarget = null },
                title = { Text("Rename Shortcut") },
                text = {
                    Win11TextBox(
                        value = newLabel,
                        onValueChange = { newLabel = it },
                        label = "Shortcut Name",
                        onSubmit = {
                            viewModel.renamePinnedDesktopShortcut(shortcutId, newLabel)
                            renamePinnedTarget = null
                        }
                    )
                },
                confirmButton = {
                    Win11FluentButton(
                        text = "Save",
                        isPrimary = true,
                        onClick = {
                            viewModel.renamePinnedDesktopShortcut(shortcutId, newLabel)
                            renamePinnedTarget = null
                        }
                    )
                },
                dismissButton = {
                    Win11FluentButton(
                        text = "Cancel",
                        isPrimary = false,
                        onClick = { renamePinnedTarget = null }
                    )
                }
            )
        }

        // Windows 11 File / Folder Properties Dialog
        propertiesInfo?.let { (title, path, details) ->
            OsInWindowDialog(
                onDismissRequest = { propertiesInfo = null },
                title = { Text("$title Properties") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(details, style = MaterialTheme.typography.bodyMedium, color = CyanAccent)
                        Text("Location: $path", style = MaterialTheme.typography.bodySmall, color = CoolGray)
                    }
                },
                confirmButton = {
                    Win11FluentButton(
                        text = "OK",
                        isPrimary = true,
                        onClick = { propertiesInfo = null }
                    )
                }
            )
        }

        // System / Inside-Only Lock Notice Dialog
        InsideGuardNoticeDialog(
            message = insideGuardNotice,
            canOpenExternalApp = !pendingBlockedPackage.isNullOrBlank(),
            onOpenExternalApp = {
                val pkg = pendingBlockedPackage
                if (!pkg.isNullOrBlank()) {
                    viewModel.forceOpenExternalPhoneApp(pkg, activity)
                } else {
                    viewModel.dismissInsideGuardNotice()
                }
            },
            onOpenBrowser = {
                viewModel.dismissInsideGuardNotice()
                viewModel.openAppWindow(DesktopAppType.BROWSER)
            },
            onDismiss = { viewModel.dismissInsideGuardNotice() }
        )

        // Shutdown Confirmation & Sequence Overlay
        ShutdownDialogAndOverlay(
            isDialogOpen = isShutdownDialogOpen,
            isShuttingDown = isShuttingDown,
            isDefaultLauncher = telemetry.isDefaultLauncher,
            requiredPin = preferences.shutdownPin,
            onDismiss = { viewModel.dismissShutdownPrompt() },
            onConfirmShutdown = { mode ->
                viewModel.beginShutdownSequence {
                    onRequestShutdownExit(mode)
                }
            }
        )

        // Win+R Run Command Dialog
        RunCommandDialog(
            visible = isRunDialogOpen,
            onDismiss = { viewModel.dismissRunDialog() },
            onExecute = { cmd -> viewModel.executeRunCommand(cmd) }
        )

        // Layer 2: In-Window Overlay Portal Host (Menus & Modal Dialogs always underneath Mouse Layer)
        OsOverlayPortalHost(state = osOverlayHost)

        // Fallback overlay mount only if rendered standalone outside MainActivity's split container
            if (!viewModel.mouseController.isSplitHostAttached) {
                DesktopMouseOverlayLayer(
                    viewModel = viewModel,
                    targetView = rootView
                )
            }
        }
    }
    }
}
