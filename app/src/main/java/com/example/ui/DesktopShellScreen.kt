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
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.ExpandMore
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
import com.example.ui.apps.SystemMonitorWindow
import com.example.ui.apps.TaskManagerWindow
import com.example.ui.apps.TerminalWindow
import com.example.ui.components.BootLockGateOverlay
import com.example.ui.components.CalendarFlyoutOverlay
import com.example.ui.components.ControlCenterOverlay
import com.example.ui.components.CursorHoverTooltipOverlay
import com.example.ui.components.DesktopDropChoiceDialog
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
    val terminalUiState by viewModel.terminalUiState.collectAsStateWithLifecycle()
    val hasAutoPromptedStartupPerms by viewModel.hasAutoPromptedStartupPerms.collectAsStateWithLifecycle()
    val virtualDesktops by viewModel.virtualDesktops.collectAsStateWithLifecycle()
    val activeDesktopIndex by viewModel.activeDesktopIndex.collectAsStateWithLifecycle()
    val explorerTabs by viewModel.explorerTabs.collectAsStateWithLifecycle()
    val activeExplorerTabId by viewModel.activeExplorerTabId.collectAsStateWithLifecycle()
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

    // Complete payload drag-and-drop cleanly when Left button / Drag-Lock / Touch drag ends
    val activeDragPayload = viewModel.mouseController.activeDragPayload
    val isLeftHeld = viewModel.mouseController.isLeftButtonHeld
    val isDragLockActive = viewModel.mouseController.isDragActive
    LaunchedEffect(activeDragPayload, isLeftHeld, isDragLockActive) {
        if (activeDragPayload != null && !isLeftHeld && !isDragLockActive) {
            val dropShortcutId = viewModel.mouseController.hoveredShortcutId
            val dropFolderId = viewModel.mouseController.hoveredDropFolderId
            val hoveredExplorerPath = viewModel.mouseController.hoveredFileExplorerPath
            val overDesktop = viewModel.mouseController.isDragOverDesktop
            val result = viewModel.mouseController.finishPayloadDrag() ?: return@LaunchedEffect
            val (payload, pos) = result

            val targetShortcut = desktopShortcuts.firstOrNull { it.id == (dropFolderId ?: dropShortcutId) }
            if (targetShortcut != null && targetShortcut.appType == DesktopAppType.RECYCLE_BIN) {
                when (payload) {
                    is DragPayload.FileOrFolder -> viewModel.deletePathToRecycleBin(payload.item.path)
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
                val srcPath = when (payload) {
                    is DragPayload.FileOrFolder -> payload.item.path
                    is DragPayload.PinnedFileShortcut -> payload.shortcut.path
                    else -> null
                }
                if (srcPath != null && srcPath != targetShortcut.filePath) {
                    pendingFolderDrop = Triple(payload, targetShortcut.filePath, targetShortcut.label)
                    return@LaunchedEffect
                }
            }

            if (!overDesktop && hoveredExplorerPath != null && payload is DragPayload.FileOrFolder) {
                val destNode = files.firstOrNull { it.path == hoveredExplorerPath && it.isDirectory }
                if (destNode != null && destNode.path != payload.item.path) {
                    pendingFolderDrop = Triple(payload, destNode.path, destNode.name)
                    return@LaunchedEffect
                }
            }

            if (overDesktop || targetShortcut != null) {
                when (payload) {
                    is DragPayload.FileOrFolder -> {
                        if (payload.fromDesktop && targetShortcut != null) {
                            viewModel.reorderDesktopShortcuts(
                                draggedId = "dfile_${payload.item.path}",
                                targetId = targetShortcut.id,
                                currentIds = desktopShortcuts.map { it.id }
                            )
                        } else if (!payload.fromDesktop) {
                            viewModel.mouseController.queueDesktopDrop(payload, pos)
                        }
                    }
                    is DragPayload.PinnedFileShortcut -> {
                        if (targetShortcut != null) {
                            viewModel.reorderDesktopShortcuts(
                                draggedId = payload.shortcut.id,
                                targetId = targetShortcut.id,
                                currentIds = desktopShortcuts.map { it.id }
                            )
                        }
                    }
                    is DragPayload.InstalledApp -> viewModel.pinPackageToDesktop(payload.packageName)
                    is DragPayload.BuiltInApp -> viewModel.openAppWindow(payload.appType)
                    is DragPayload.DesktopIconReorder -> {
                        if (targetShortcut != null && targetShortcut.id != payload.shortcutId) {
                            viewModel.reorderDesktopShortcuts(
                                draggedId = payload.shortcutId,
                                targetId = targetShortcut.id,
                                currentIds = desktopShortcuts.map { it.id }
                            )
                        }
                    }
                }
            }
        }
    }

    DeskDroidTheme(accentPreset = preferences.accentPreset) {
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
                    hasAutoPrompted = hasAutoPromptedStartupPerms,
                    onAutoPromptRuntimePermissions = {
                        viewModel.markStartupPermissionsPrompted()
                        requestAllRuntimePermissions()
                    },
                    onGrantAllRuntime = { requestAllRuntimePermissions() },
                    onActionPermission = { handlePermissionAction(it) },
                    onRequestDefaultLauncher = { requestDefaultLauncherAction() },
                    onOpenHomeSettingsFallback = { openHomeSettingsFallbackAction() },
                    onActivateScreenPinning = { activateScreenPinningAction() },
                    onOpenPinningSecuritySettings = { openPinningSecuritySettingsAction() },
                    onRefreshStatus = { viewModel.refreshSystemState() },
                    onFinishSetup = { viewModel.proceedFromOobe() },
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

                        // Left-Aligned Vertical Borderless Windows 11 Desktop Icon Columns
                        val cellDp = preferences.iconSize.cellDp
                        val iconBoxDp = preferences.iconSize.iconDp
                        val rowsPerColumn = ((wsHeightDp - 24f) / (cellDp + 10f)).toInt().coerceAtLeast(3)
                        val columns = remember(desktopShortcuts, rowsPerColumn) {
                            desktopShortcuts.chunked(rowsPerColumn)
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            columns.forEach { colShortcuts ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    colShortcuts.forEach { shortcut ->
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
                                                .width(cellDp.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    when {
                                                        isDropTarget -> EmeraldSuccess.copy(alpha = 0.28f)
                                                        isSelected -> CyanAccent.copy(alpha = 0.26f)
                                                        isHovered -> Color.White.copy(alpha = 0.14f)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .border(
                                                    width = if (isSelected || isHovered || isDropTarget) 1.dp else 0.dp,
                                                    color = when {
                                                        isDropTarget -> EmeraldSuccess
                                                        isSelected -> CyanAccent.copy(alpha = 0.80f)
                                                        isHovered -> CyanAccent.copy(alpha = 0.42f)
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
                                                .pointerInput(shortcut.id, shortcut.filePath) {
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
                                                                        val payload = when {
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
                                    onResize = { dw, dh -> viewModel.resizeWindow(win.id, dw, dh) }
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
                                            onRefresh = { viewModel.loadDirectory(currentDir) },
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
                                            onClearStatus = { viewModel.clearFileStatusMessage() }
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
                                            onSave = { viewModel.saveCurrentNote(it) }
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
                                            filePath = win.payload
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
                                            onAddAlarm = { h, m, lbl -> viewModel.addClockAlarm(h, m, lbl) },
                                            onToggleAlarm = { viewModel.toggleClockAlarm(it) },
                                            onDeleteAlarm = { viewModel.deleteClockAlarm(it) }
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
                                            onSubmitInput = { input -> viewModel.submitTerminalInput(input) }
                                        )
                                        DesktopAppType.SETTINGS -> SettingsWindow(
                                            preferences = preferences,
                                            telemetry = telemetry,
                                            installedApps = installedApps,
                                            requestedTab = requestedSettingsTab,
                                            onConsumeRequestedTab = { viewModel.consumeRequestedSettingsTab() },
                                            onWallpaperChange = { viewModel.setWallpaperVariant(it) },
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
                                            onOpenWifiSettings = { viewModel.openSystemWifiPanel(activity) },
                                            onOpenBluetoothSettings = { viewModel.openSystemBluetoothSettings(activity) },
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
                                            val selectedDeletablePaths = desktopShortcuts
                                                .filter { it.id in selectedShortcutIds && it.isRealDesktopFile && it.filePath != null }
                                                .mapNotNull { it.filePath }
                                            if (selectedDeletablePaths.isNotEmpty()) {
                                                OsMenuItem(
                                                    text = { Text("Delete ${selectedDeletablePaths.size} Selected Items", color = ShutdownRed) },
                                                    leadingIcon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = ShutdownRed) },
                                                    trailingContent = { Win11ShortcutHintText("Del") },
                                                    onClick = {
                                                        showDesktopContextMenu = false
                                                        selectedDeletablePaths.forEach { viewModel.deletePathToRecycleBin(it) }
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
                                        Win11ContextMenuActionRow(
                                            actions = listOf(
                                                Win11ContextQuickAction("Cut", Icons.Rounded.ContentCut) {
                                                    showDesktopContextMenu = false
                                                    viewModel.cutFileToClipboard(item)
                                                },
                                                Win11ContextQuickAction("Copy", Icons.Rounded.ContentCopy) {
                                                    showDesktopContextMenu = false
                                                    viewModel.copyFileToClipboard(item)
                                                },
                                                Win11ContextQuickAction("Rename", Icons.Rounded.DriveFileRenameOutline) {
                                                    showDesktopContextMenu = false
                                                    renameFileTarget = item.path to item.name
                                                },
                                                Win11ContextQuickAction("Compress", Icons.Rounded.FolderZip, tint = IndigoAccent) {
                                                    showDesktopContextMenu = false
                                                    viewModel.compressPathToZip(item.path)
                                                },
                                                Win11ContextQuickAction("Delete", Icons.Rounded.Delete, tint = ShutdownRed) {
                                                    showDesktopContextMenu = false
                                                    viewModel.moveFileToRecycleBin(item)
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
                                            text = { Text("Copy to Desktop") },
                                            leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = CyanAccent) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.copyItemToDesktop(item.path)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Move to Desktop") },
                                            leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = AmberWarning) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.moveItemToDesktop(item.path)
                                            }
                                        )
                                        OsMenuItem(
                                            text = { Text("Send to Desktop (Shortcut)") },
                                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, tint = EmeraldSuccess) },
                                            onClick = {
                                                showDesktopContextMenu = false
                                                viewModel.pinFileOrFolderToDesktop(item)
                                            }
                                        )
                                        if (!item.isDirectory && item.extension == "zip") {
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
                                                val sizeText = if (item.isDirectory) "${item.childCount} items" else DeskDroidViewModel.formatBytes(item.sizeBytes)
                                                val kind = if (item.isDirectory) "Folder" else "File (${item.extension})"
                                                propertiesInfo = Triple(item.name, item.path, "$kind • $sizeText")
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
                                        clipboardPath?.let { clipPath ->
                                            OsMenuItem(
                                                text = { Text("Paste '${File(clipPath).name}'") },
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
                                onOpenWifiSettings = { viewModel.openSystemWifiPanel(activity) },
                                onOpenBluetoothSettings = { viewModel.openSystemBluetoothSettings(activity) },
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
                        }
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
            if (dropPayload is DragPayload.FileOrFolder) {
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
            } else {
                viewModel.mouseController.consumePendingDesktopDrop()
            }
        }

        // Folder Drop Action Choice (Copy into folder / Move into folder / Cancel)
        pendingFolderDrop?.let { (dropPayload, destPath, destName) ->
            val srcPath = when (dropPayload) {
                is DragPayload.FileOrFolder -> dropPayload.item.path
                is DragPayload.PinnedFileShortcut -> dropPayload.shortcut.path
                else -> null
            }
            if (srcPath != null) {
                DesktopDropChoiceDialog(
                    payload = dropPayload,
                    targetFolderName = destName,
                    onCopyHere = {
                        viewModel.copyItemToFolder(srcPath, destPath)
                        pendingFolderDrop = null
                    },
                    onMoveHere = {
                        viewModel.moveItemToFolder(srcPath, destPath)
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
