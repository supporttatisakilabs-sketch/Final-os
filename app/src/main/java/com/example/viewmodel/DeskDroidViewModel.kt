package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Environment
import android.provider.Settings
import android.view.View
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DesktopPreferencesRepository
import com.example.data.SystemRepository
import com.example.model.AppLaunchResolution
import com.example.model.AppRoutePreference
import com.example.model.BrowserBookmark
import com.example.model.BrowserTab
import com.example.model.CalendarEventItem
import com.example.model.ClipboardEntry
import com.example.model.ClockAlarmItem
import com.example.model.CodeEditorTabItem
import com.example.model.DesktopAppType
import com.example.model.DesktopGridSlot
import com.example.model.DesktopIconSize
import com.example.model.DesktopPinnedItem
import com.example.model.DesktopPreferencesState
import com.example.model.DesktopSessionPhase
import com.example.model.DesktopSortMode
import com.example.model.DesktopWindow
import com.example.model.ExplorerSortField
import com.example.model.ExplorerTabState
import com.example.model.ExplorerViewMode
import com.example.model.FileItemNode
import com.example.model.FileMimeCategory
import com.example.model.FocusTaskItem
import com.example.model.GalleryMediaItem
import com.example.model.GlobalSearchHit
import com.example.model.GlobalSearchKind
import com.example.model.GroupPolicyState
import com.example.model.InstalledAppInfo
import com.example.model.NotepadTabItem
import com.example.model.NotificationSeverity
import com.example.model.OrientationPreference
import com.example.model.OsNotificationItem
import com.example.model.PermissionStatusItem
import com.example.model.RecentActivityItem
import com.example.model.RecycleBinEntry
import com.example.model.RunCommandResolution
import com.example.model.StickyNoteColor
import com.example.model.StickyNoteItem
import com.example.model.SystemTelemetry
import com.example.model.TelemetrySample
import com.example.model.TerminalLine
import com.example.model.TerminalProfile
import com.example.model.TerminalUiState
import com.example.model.TrackpadSide
import com.example.model.VaultEntry
import com.example.model.VirtualDesktop
import com.example.model.WebAppShortcut
import com.example.model.Win11AccentPreset
import com.example.model.WindowSnapMode
import com.example.model.resolveRunCommand
import com.example.system.ArchiveAndVaultOperations
import com.example.system.DeskDroidAccessibilityService
import com.example.system.InOsAppRouter
import com.example.system.LiveNotificationBridge
import com.example.system.LivePhoneNotification
import com.example.system.ScreenshotCaptureHelper
import com.example.system.SystemLockController
import com.example.system.VirtualMouseController
import com.example.system.Win11SoundEngine
import com.example.system.Win11SoundKind
import com.example.system.terminal.AnsiParser
import com.example.system.terminal.TerminalShellEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class DeskDroidViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = DesktopPreferencesRepository(application)
    private val systemRepo = SystemRepository(application)
    private val soundEngine = Win11SoundEngine()

    val mouseController = VirtualMouseController()

    val preferences: StateFlow<DesktopPreferencesState> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DesktopPreferencesState()
    )

    private val _sessionPhase = MutableStateFlow(DesktopSessionPhase.BOOTING)
    val sessionPhase: StateFlow<DesktopSessionPhase> = _sessionPhase.asStateFlow()

    private val _hasAutoPromptedStartupPerms = MutableStateFlow(false)
    val hasAutoPromptedStartupPerms: StateFlow<Boolean> = _hasAutoPromptedStartupPerms.asStateFlow()

    private val _windows = MutableStateFlow<List<DesktopWindow>>(emptyList())
    val windows: StateFlow<List<DesktopWindow>> = _windows.asStateFlow()

    private val _isStartMenuOpen = MutableStateFlow(false)
    val isStartMenuOpen: StateFlow<Boolean> = _isStartMenuOpen.asStateFlow()

    private val _isControlCenterOpen = MutableStateFlow(false)
    val isControlCenterOpen: StateFlow<Boolean> = _isControlCenterOpen.asStateFlow()

    private val _isCalendarFlyoutOpen = MutableStateFlow(false)
    val isCalendarFlyoutOpen: StateFlow<Boolean> = _isCalendarFlyoutOpen.asStateFlow()

    private val _isTaskViewOpen = MutableStateFlow(false)
    val isTaskViewOpen: StateFlow<Boolean> = _isTaskViewOpen.asStateFlow()

    private val _isWidgetsOpen = MutableStateFlow(false)
    val isWidgetsOpen: StateFlow<Boolean> = _isWidgetsOpen.asStateFlow()

    private val _isHiddenTrayOpen = MutableStateFlow(false)
    val isHiddenTrayOpen: StateFlow<Boolean> = _isHiddenTrayOpen.asStateFlow()

    private val _isRunDialogOpen = MutableStateFlow(false)
    val isRunDialogOpen: StateFlow<Boolean> = _isRunDialogOpen.asStateFlow()

    private val _requestedSettingsTab = MutableStateFlow<Int?>(null)
    val requestedSettingsTab: StateFlow<Int?> = _requestedSettingsTab.asStateFlow()

    private val _virtualDesktops = MutableStateFlow(
        listOf(
            VirtualDesktop(1, "Desktop 1"),
            VirtualDesktop(2, "Desktop 2")
        )
    )
    val virtualDesktops: StateFlow<List<VirtualDesktop>> = _virtualDesktops.asStateFlow()

    private val _activeDesktopIndex = MutableStateFlow(1)
    val activeDesktopIndex: StateFlow<Int> = _activeDesktopIndex.asStateFlow()

    private val _notifications = MutableStateFlow<List<OsNotificationItem>>(emptyList())
    val notifications: StateFlow<List<OsNotificationItem>> = _notifications.asStateFlow()

    val livePhoneNotifications: StateFlow<List<LivePhoneNotification>> = LiveNotificationBridge.liveNotifications

    private val _activeToastNotification = MutableStateFlow<OsNotificationItem?>(null)
    val activeToastNotification: StateFlow<OsNotificationItem?> = _activeToastNotification.asStateFlow()
    private var toastAutoHideJob: Job? = null

    private val _recommendedItems = MutableStateFlow(
        listOf(
            RecentActivityItem(
                id = "rec_this_pc",
                title = "This PC & Internal Storage",
                subtitle = "Recently accessed",
                appType = DesktopAppType.FILE_EXPLORER
            ),
            RecentActivityItem(
                id = "rec_edge",
                title = "Microsoft Edge",
                subtitle = "Desktop Browser • Ready",
                appType = DesktopAppType.BROWSER
            ),
            RecentActivityItem(
                id = "rec_notepad",
                title = "DeskDroid Notes",
                subtitle = "Pinned workspace note",
                appType = DesktopAppType.NOTEPAD
            ),
            RecentActivityItem(
                id = "rec_settings",
                title = "Mouse & Personalization",
                subtitle = "Windows 11 Settings",
                appType = DesktopAppType.SETTINGS
            )
        )
    )
    val recommendedItems: StateFlow<List<RecentActivityItem>> = _recommendedItems.asStateFlow()

    private val _isShutdownDialogOpen = MutableStateFlow(false)
    val isShutdownDialogOpen: StateFlow<Boolean> = _isShutdownDialogOpen.asStateFlow()

    private val _isShuttingDown = MutableStateFlow(false)
    val isShuttingDown: StateFlow<Boolean> = _isShuttingDown.asStateFlow()

    private val _isShutdownInProgress = MutableStateFlow(false)
    val isShutdownInProgress: StateFlow<Boolean> = _isShutdownInProgress.asStateFlow()

    private var pendingFreshBootAfterShutdown = false
    private var hasStoppedDuringShutdown = false
    private var shutdownJob: Job? = null
    private var suppressAutoLockUntilMs: Long = 0L

    private val _isTrackpadVisible = MutableStateFlow(true)
    val isTrackpadVisible: StateFlow<Boolean> = _isTrackpadVisible.asStateFlow()

    private val _desktopSortMode = MutableStateFlow(DesktopSortMode.NAME)
    val desktopSortMode: StateFlow<DesktopSortMode> = _desktopSortMode.asStateFlow()

    private val _insideGuardNotice = MutableStateFlow<String?>(null)
    val insideGuardNotice: StateFlow<String?> = _insideGuardNotice.asStateFlow()

    private val _pendingBlockedPackage = MutableStateFlow<String?>(null)
    val pendingBlockedPackage: StateFlow<String?> = _pendingBlockedPackage.asStateFlow()

    private val _volumeFraction = MutableStateFlow(systemRepo.getMediaVolumeFraction())
    val volumeFraction: StateFlow<Float> = _volumeFraction.asStateFlow()

    private val _isVolumeHudVisible = MutableStateFlow(false)
    val isVolumeHudVisible: StateFlow<Boolean> = _isVolumeHudVisible.asStateFlow()

    private val _brightnessFraction = MutableStateFlow(0.85f)
    val brightnessFraction: StateFlow<Float> = _brightnessFraction.asStateFlow()

    private var volumeHudJob: Job? = null

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isLoadingApps = MutableStateFlow(true)
    val isLoadingApps: StateFlow<Boolean> = _isLoadingApps.asStateFlow()

    private val _galleryMedia = MutableStateFlow<List<GalleryMediaItem>>(emptyList())
    val galleryMedia: StateFlow<List<GalleryMediaItem>> = _galleryMedia.asStateFlow()

    private val _isLoadingGallery = MutableStateFlow(false)
    val isLoadingGallery: StateFlow<Boolean> = _isLoadingGallery.asStateFlow()

    private val _currentDirectory = MutableStateFlow(systemRepo.getPrimaryStorageRoot().absolutePath)
    val currentDirectory: StateFlow<String> = _currentDirectory.asStateFlow()

    private val _files = MutableStateFlow<List<FileItemNode>>(emptyList())
    val files: StateFlow<List<FileItemNode>> = _files.asStateFlow()

    private val _desktopFiles = MutableStateFlow<List<FileItemNode>>(emptyList())
    val desktopFiles: StateFlow<List<FileItemNode>> = _desktopFiles.asStateFlow()

    private val _isMouseRepositionMode = MutableStateFlow(false)
    val isMouseRepositionMode: StateFlow<Boolean> = _isMouseRepositionMode.asStateFlow()

    private var settingsWindowIdHiddenForReposition: String? = null

    private val _recycleEntries = MutableStateFlow<List<RecycleBinEntry>>(emptyList())
    val recycleEntries: StateFlow<List<RecycleBinEntry>> = _recycleEntries.asStateFlow()

    private val _clipboardFilePath = MutableStateFlow<String?>(null)
    val clipboardFilePath: StateFlow<String?> = _clipboardFilePath.asStateFlow()

    private val _clipboardFilePaths = MutableStateFlow<List<String>>(emptyList())
    val clipboardFilePaths: StateFlow<List<String>> = _clipboardFilePaths.asStateFlow()

    private val _clipboardIsCut = MutableStateFlow(false)
    val clipboardIsCut: StateFlow<Boolean> = _clipboardIsCut.asStateFlow()

    private val _fileStatusMessage = MutableStateFlow<String?>(null)
    val fileStatusMessage: StateFlow<String?> = _fileStatusMessage.asStateFlow()

    private val _isAltTabOpen = MutableStateFlow(false)
    val isAltTabOpen: StateFlow<Boolean> = _isAltTabOpen.asStateFlow()

    private val _altTabSelectedIndex = MutableStateFlow(0)
    val altTabSelectedIndex: StateFlow<Int> = _altTabSelectedIndex.asStateFlow()

    private val _telemetry = MutableStateFlow(SystemTelemetry())
    val telemetry: StateFlow<SystemTelemetry> = _telemetry.asStateFlow()

    private val _telemetryHistory = MutableStateFlow<List<TelemetrySample>>(emptyList())
    val telemetryHistory: StateFlow<List<TelemetrySample>> = _telemetryHistory.asStateFlow()

    private val _permissions = MutableStateFlow<List<PermissionStatusItem>>(emptyList())
    val permissions: StateFlow<List<PermissionStatusItem>> = _permissions.asStateFlow()

    private val initialTab = BrowserTab(
        id = UUID.randomUUID().toString(),
        title = "Google",
        url = "https://www.google.com",
        isDesktopMode = true
    )
    private val _browserTabs = MutableStateFlow(listOf(initialTab))
    val browserTabs: StateFlow<List<BrowserTab>> = _browserTabs.asStateFlow()

    private val _activeBrowserTabId = MutableStateFlow(initialTab.id)
    val activeBrowserTabId: StateFlow<String> = _activeBrowserTabId.asStateFlow()

    val builtInWebApps = listOf(
        WebAppShortcut("google", "Google", "https://www.google.com", "Search"),
        WebAppShortcut("youtube", "YouTube", "https://www.youtube.com", "Video"),
        WebAppShortcut("whatsapp", "WhatsApp", "https://web.whatsapp.com", "Chat"),
        WebAppShortcut("facebook", "Facebook", "https://www.facebook.com", "Social"),
        WebAppShortcut("gmail", "Gmail", "https://mail.google.com", "Mail"),
        WebAppShortcut("maps", "Maps", "https://maps.google.com", "Maps"),
        WebAppShortcut("github", "GitHub", "https://github.com", "Dev"),
        WebAppShortcut("wiki", "Wikipedia", "https://en.wikipedia.org", "Info")
    )

    private val _notepadContent = MutableStateFlow(DesktopPreferencesState().notepadText)
    val notepadContent: StateFlow<String> = _notepadContent.asStateFlow()

    private val _notepadFilePath = MutableStateFlow("")
    val notepadFilePath: StateFlow<String> = _notepadFilePath.asStateFlow()

    private val initialNotepadTab = NotepadTabItem(
        id = UUID.randomUUID().toString(),
        title = "Welcome Note",
        filePath = "",
        content = DesktopPreferencesState().notepadText,
        isDirty = false
    )
    private val _notepadTabs = MutableStateFlow(listOf(initialNotepadTab))
    val notepadTabs: StateFlow<List<NotepadTabItem>> = _notepadTabs.asStateFlow()

    private val _activeNotepadTabId = MutableStateFlow(initialNotepadTab.id)
    val activeNotepadTabId: StateFlow<String> = _activeNotepadTabId.asStateFlow()

    private val _codeWorkspaceRoot = MutableStateFlow(systemRepo.getWorkspaceFallbackRoot().absolutePath)
    val codeWorkspaceRoot: StateFlow<String> = _codeWorkspaceRoot.asStateFlow()

    private val _codeWorkspaceFiles = MutableStateFlow<List<FileItemNode>>(emptyList())
    val codeWorkspaceFiles: StateFlow<List<FileItemNode>> = _codeWorkspaceFiles.asStateFlow()

    private val initialCodeTab = CodeEditorTabItem(
        id = UUID.randomUUID().toString(),
        title = "hello.py",
        filePath = "",
        content = "# DeskCode Editor — Windows 11 Pro Workspace\ndef greet(name: str) -> str:\n    return f\"Welcome to DeskDroid OS, {name}!\"\n\nprint(greet(\"Developer\"))\n",
        language = "python",
        isDirty = false
    )
    private val _codeEditorTabs = MutableStateFlow(listOf(initialCodeTab))
    val codeEditorTabs: StateFlow<List<CodeEditorTabItem>> = _codeEditorTabs.asStateFlow()

    private val _activeCodeTabId = MutableStateFlow(initialCodeTab.id)
    val activeCodeTabId: StateFlow<String> = _activeCodeTabId.asStateFlow()

    private val _terminalLines = MutableStateFlow(
        listOf(
            TerminalLine("Microsoft-style DeskDroid OS [Version 11.0.22631]"),
            TerminalLine("(c) DeskDroid Workstation Shell. Type 'help' for commands.")
        )
    )
    val terminalLines: StateFlow<List<TerminalLine>> = _terminalLines.asStateFlow()

    val terminalEngine = TerminalShellEngine(
        context = application,
        scope = viewModelScope,
        onDeskDroidBridge = { raw -> executeDeskDroidTerminalBridge(raw) }
    )
    val terminalUiState: StateFlow<TerminalUiState> = terminalEngine.uiState

    private val _pendingTerminalPermission = MutableStateFlow<String?>(null)
    val pendingTerminalPermission: StateFlow<String?> = _pendingTerminalPermission.asStateFlow()
    fun consumePendingTerminalPermission() { _pendingTerminalPermission.value = null }

    private val initialExplorerTab = ExplorerTabState(
        id = UUID.randomUUID().toString(),
        title = "This PC",
        path = systemRepo.getPrimaryStorageRoot().absolutePath,
        showThisPcHome = true
    )
    private val _explorerTabs = MutableStateFlow(listOf(initialExplorerTab))
    val explorerTabs: StateFlow<List<ExplorerTabState>> = _explorerTabs.asStateFlow()

    private val _activeExplorerTabId = MutableStateFlow(initialExplorerTab.id)
    val activeExplorerTabId: StateFlow<String> = _activeExplorerTabId.asStateFlow()

    private val _selectedExplorerPaths = MutableStateFlow<Set<String>>(emptySet())
    val selectedExplorerPaths: StateFlow<Set<String>> = _selectedExplorerPaths.asStateFlow()

    private val _explorerPickerRequest = MutableStateFlow<Pair<Boolean, List<String>>?>(null)
    val explorerPickerRequest: StateFlow<Pair<Boolean, List<String>>?> = _explorerPickerRequest.asStateFlow()

    private val _vaultEntries = MutableStateFlow<List<VaultEntry>>(emptyList())
    val vaultEntries: StateFlow<List<VaultEntry>> = _vaultEntries.asStateFlow()

    private val _vaultStatusMessage = MutableStateFlow<String?>(null)
    val vaultStatusMessage: StateFlow<String?> = _vaultStatusMessage.asStateFlow()

    private val _latestScreenshotPath = MutableStateFlow<String?>(null)
    val latestScreenshotPath: StateFlow<String?> = _latestScreenshotPath.asStateFlow()

    private val _recentScreenshots = MutableStateFlow<List<File>>(emptyList())
    val recentScreenshots: StateFlow<List<File>> = _recentScreenshots.asStateFlow()

    private val _globalFileSearchHits = MutableStateFlow<List<FileItemNode>>(emptyList())
    val globalFileSearchHits: StateFlow<List<FileItemNode>> = _globalFileSearchHits.asStateFlow()
    private var globalSearchJob: Job? = null

    @Volatile
    private var hasUserEditedNotepad = false
    @Volatile
    private var hasUserEditedCode = false
    @Volatile
    private var hasUserEditedTerminal = false
    private var notepadSaveJob: Job? = null
    private var codeSaveJob: Job? = null
    private var terminalSaveJob: Job? = null
    private var directoryLoadJob: Job? = null

    private var maxZIndex = 10
    private var lastViewportWidthDp = 760f
    private var lastViewportHeightDp = 380f

    init {
        mouseController.onDragHoverFocusWindow = { windowId ->
            focusWindow(windowId)
        }
        mouseController.onMiddleClickTaskbarWindow = { win ->
            if (win.isMinimized) {
                focusWindow(win.id)
            } else {
                openAppWindow(win.appType, customTitle = win.title, payload = win.payload)
            }
        }
        mouseController.onWheelTiltBack = {
            val topWin = _windows.value
                .filter { !it.isMinimized }
                .maxByOrNull { it.zIndex }
            when (topWin?.appType) {
                DesktopAppType.FILE_EXPLORER -> navigateExplorerBack()
                DesktopAppType.BROWSER -> mouseController.getBrowserActions(topWin.id)?.goBack?.invoke()
                else -> {}
            }
        }
        mouseController.onWheelTiltForward = {
            val topWin = _windows.value
                .filter { !it.isMinimized }
                .maxByOrNull { it.zIndex }
            when (topWin?.appType) {
                DesktopAppType.FILE_EXPLORER -> navigateExplorerForward()
                DesktopAppType.BROWSER -> mouseController.getBrowserActions(topWin.id)?.goForward?.invoke()
                else -> {}
            }
        }
        mouseController.onTopEdgeShadePull = {
            pullDownPhoneNotificationShade()
        }
        terminalEngine.onTabsOrOutputChanged = { tabs, activeId ->
            hasUserEditedTerminal = true
            scheduleSaveTerminalTabs(tabs, activeId)
        }
        terminalEngine.onCommandRecorded = { command ->
            viewModelScope.launch {
                prefsRepo.recordTerminalHistory(command)
            }
        }
        terminalEngine.onFontSizeChanged = { sizeSp ->
            viewModelScope.launch {
                prefsRepo.setTerminalFontSizeSp(sizeSp)
            }
        }
        terminalEngine.onRequestPermission = { perm ->
            _pendingTerminalPermission.value = perm
        }
        terminalEngine.onOpenTarget = { target, isUrl ->
            if (isUrl) {
                openWebAppInBrowser(target, target)
            } else {
                openDesktopFileOrFolder(target)
            }
        }

        refreshSystemState()
        refreshInstalledApps()
        refreshGalleryMedia()
        val initialDir = _currentDirectory.value
        directoryLoadJob = viewModelScope.launch {
            val loaded = systemRepo.listDirectory(
                initialDir,
                includeHidden = preferences.value.explorerShowHidden
            )
            if (_currentDirectory.value == initialDir) {
                _files.value = loaded
            }
        }
        refreshCodeWorkspaceTree(_codeWorkspaceRoot.value)
        refreshDesktopFiles()
        refreshRecycleBin()
        refreshVaultEntries()
        refreshScreenshots()
        restorePersistedWorkspaceSessions()
        startBootSequence()

        viewModelScope.launch {
            preferences.collect { pref ->
                mouseController.wheelScrollLines = pref.wheelScrollLines
                mouseController.topEdgeShadeEnabled = pref.topEdgeSystemShadeEnabled
                mouseController.showPointerTrailsEnabled = pref.showPointerTrails
            }
        }

        viewModelScope.launch {
            while (isActive) {
                val t = systemRepo.collectTelemetry(_windows.value.count { !it.isMinimized })
                _telemetry.value = t
                val ramPct = if (t.ramTotalMb > 0L) {
                    (t.ramUsedMb.toFloat() / t.ramTotalMb.toFloat() * 100f).coerceIn(0f, 100f)
                } else 0f
                _telemetryHistory.update { list ->
                    (list + TelemetrySample(t.cpuPercent, ramPct)).takeLast(30)
                }
                _permissions.value = SystemLockController.buildPermissionList(getApplication())
                delay(1200L)
            }
        }
    }

    private fun restorePersistedWorkspaceSessions() {
        viewModelScope.launch {
            val initPrefs = prefsRepo.getInitialPreferences()
            terminalEngine.setFontSizeSp(initPrefs.terminalFontSizeSp)

            val (savedNotes, activeNoteId) = prefsRepo.loadNotepadTabs()
            if (savedNotes.isNotEmpty() && !hasUserEditedNotepad) {
                _notepadTabs.value = savedNotes
                val activeTab = savedNotes.firstOrNull { it.id == activeNoteId } ?: savedNotes.first()
                _activeNotepadTabId.value = activeTab.id
                _notepadContent.value = activeTab.content
                _notepadFilePath.value = activeTab.filePath
            } else if (!hasUserEditedNotepad && initPrefs.notepadText != DesktopPreferencesState().notepadText) {
                _notepadContent.value = initPrefs.notepadText
                _notepadFilePath.value = initPrefs.notepadPath
                _notepadTabs.update { list ->
                    if (list.size == 1 && !list.first().isDirty) {
                        listOf(
                            list.first().copy(
                                title = if (initPrefs.notepadPath.isNotBlank()) File(initPrefs.notepadPath).name else "Welcome Note",
                                filePath = initPrefs.notepadPath,
                                content = initPrefs.notepadText,
                                isDirty = false
                            )
                        )
                    } else list
                }
            }

            val (savedCodeTabs, activeCodeId) = prefsRepo.loadCodeEditorTabs()
            if (savedCodeTabs.isNotEmpty() && !hasUserEditedCode) {
                _codeEditorTabs.value = savedCodeTabs
                _activeCodeTabId.value = savedCodeTabs.firstOrNull { it.id == activeCodeId }?.id
                    ?: savedCodeTabs.first().id
            }

            val (savedTermTabs, activeTermId) = prefsRepo.loadTerminalTabs()
            val savedHistory = prefsRepo.loadTerminalHistory()
            if (savedTermTabs.isNotEmpty() && !hasUserEditedTerminal) {
                val restoredTabs = savedTermTabs.map { ent ->
                    val profile = runCatching { TerminalProfile.valueOf(ent.profileName) }
                        .getOrDefault(TerminalProfile.TERMUX_BASH)
                    com.example.model.TerminalTabSession(
                        id = ent.id,
                        title = ent.title,
                        profile = profile,
                        cwd = ent.cwd,
                        displayCwd = ent.displayCwd,
                        promptLabel = ent.promptLabel,
                        lines = DesktopPreferencesRepository.deserializeAnsiLines(ent.serializedLines),
                        commandHistory = savedHistory
                    )
                }
                terminalEngine.restoreSavedSession(
                    savedTabs = restoredTabs,
                    savedActiveTabId = activeTermId,
                    fontSizeSp = initPrefs.terminalFontSizeSp
                )
            }
        }
    }

    private fun scheduleSaveTerminalTabs(
        tabs: List<com.example.model.TerminalTabSession>,
        activeId: String
    ) {
        val snapshotTabs = tabs.toList()
        val isStreaming = snapshotTabs.any { it.isRunningProcess }
        terminalSaveJob?.cancel()
        terminalSaveJob = viewModelScope.launch {
            if (isStreaming) delay(300L)
            prefsRepo.saveTerminalTabs(snapshotTabs, activeId)
        }
    }

    private fun scheduleSaveNotepadTabs(debounce: Boolean) {
        val tabs = _notepadTabs.value
        val activeId = _activeNotepadTabId.value
        notepadSaveJob?.cancel()
        notepadSaveJob = viewModelScope.launch {
            if (debounce) delay(350L)
            prefsRepo.saveNotepadTabs(tabs, activeId)
        }
    }

    private fun scheduleSaveCodeTabs(debounce: Boolean) {
        val tabs = _codeEditorTabs.value
        val activeId = _activeCodeTabId.value
        codeSaveJob?.cancel()
        codeSaveJob = viewModelScope.launch {
            if (debounce) delay(350L)
            prefsRepo.saveCodeEditorTabs(tabs, activeId)
        }
    }

    private fun startBootSequence() {
        viewModelScope.launch {
            _sessionPhase.value = DesktopSessionPhase.BOOTING
            val initPrefs = prefsRepo.getInitialPreferences()
            soundEngine.play(Win11SoundKind.BOOT, initPrefs.enableWin11Sounds)
            delay(1200L)
            val perms = SystemLockController.buildPermissionList(getApplication())
            _permissions.value = perms
            val t = systemRepo.collectTelemetry(0)
            _telemetry.value = t

            val hasStorage = SystemLockController.hasAllFilesAccess(getApplication())
            val needsStorageOobe = !hasStorage && !initPrefs.hasCompletedStorageOobe
            val missingMandatoryLock = initPrefs.requireMandatoryLockGate &&
                (!t.isDefaultLauncher || !t.isInLockTaskMode)

            _sessionPhase.value = if (needsStorageOobe || missingMandatoryLock) {
                DesktopSessionPhase.OOBE_SETUP
            } else {
                DesktopSessionPhase.SIGN_IN
            }
        }
    }

    fun markStartupPermissionsPrompted() {
        _hasAutoPromptedStartupPerms.value = true
    }

    fun skipStorageOobe() {
        viewModelScope.launch {
            prefsRepo.setHasCompletedStorageOobe(true)
            _sessionPhase.value = DesktopSessionPhase.SIGN_IN
        }
    }

    fun completeStorageOobe() {
        viewModelScope.launch {
            prefsRepo.setHasCompletedStorageOobe(true)
            _sessionPhase.value = DesktopSessionPhase.SIGN_IN
        }
    }

    fun proceedFromOobe() {
        completeStorageOobe()
    }

    fun signInToDesktop() {
        _sessionPhase.value = DesktopSessionPhase.DESKTOP
        soundEngine.play(Win11SoundKind.SIGN_IN, preferences.value.enableWin11Sounds)
        if (_notifications.value.isEmpty()) {
            pushNotification(
                appTitle = "DeskDroid OS 11 Pro",
                title = "Welcome back, ${preferences.value.pcUserName}",
                body = "Windows 11 Pro workspace, Virtual Desktops, Snipping Tool & BitLocker Vault ready.",
                severity = NotificationSeverity.INFO,
                playSound = false
            )
        }
    }

    fun lockPcScreen() {
        closeOverlays()
        _sessionPhase.value = DesktopSessionPhase.SIGN_IN
    }

    fun restartPcSession() {
        closeOverlays()
        _windows.value = emptyList()
        startBootSequence()
    }

    fun updateWorkspaceViewportDp(widthDp: Float, heightDp: Float) {
        lastViewportWidthDp = widthDp
        lastViewportHeightDp = heightDp
    }

    fun refreshSystemState() {
        viewModelScope.launch {
            _telemetry.value = systemRepo.collectTelemetry(_windows.value.count { !it.isMinimized })
            _permissions.value = SystemLockController.buildPermissionList(getApplication())
            _volumeFraction.value = systemRepo.getMediaVolumeFraction()
        }
    }

    fun setVolumeFraction(fraction: Float, showHud: Boolean = true) {
        _volumeFraction.value = systemRepo.setMediaVolumeFraction(fraction, showUi = false)
        if (showHud) triggerVolumeHud()
    }

    fun adjustVolumeByStep(deltaSteps: Int) {
        _volumeFraction.value = systemRepo.stepMediaVolume(deltaSteps, showUi = false)
        triggerVolumeHud()
    }

    private fun triggerVolumeHud() {
        volumeHudJob?.cancel()
        _isVolumeHudVisible.value = true
        volumeHudJob = viewModelScope.launch {
            delay(1600L)
            _isVolumeHudVisible.value = false
        }
    }

    fun setBrightnessFraction(fraction: Float, activity: Activity?) {
        val clamped = fraction.coerceIn(0.08f, 1f)
        _brightnessFraction.value = clamped
        if (activity != null) {
            runCatching {
                val attrs = activity.window.attributes
                attrs.screenBrightness = clamped
                activity.window.attributes = attrs
            }
            if (SystemLockController.canWriteSystemSettings(activity)) {
                runCatching {
                    Settings.System.putInt(
                        activity.contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                    )
                    Settings.System.putInt(
                        activity.contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS,
                        (clamped * 255f).toInt().coerceIn(15, 255)
                    )
                }
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            _installedApps.value = systemRepo.loadInstalledApps()
            _isLoadingApps.value = false
        }
    }

    fun refreshGalleryMedia() {
        viewModelScope.launch {
            _isLoadingGallery.value = true
            _galleryMedia.value = systemRepo.scanGalleryMedia()
            _isLoadingGallery.value = false
        }
    }

    fun getWorkspaceRootPath(): String = systemRepo.getWorkspaceFallbackRoot().absolutePath
    fun getExternalRootPath(): String = systemRepo.getPrimaryStorageRoot().absolutePath

    fun openAppWindow(appType: DesktopAppType, payload: String? = null, customTitle: String? = null) {
        closeOverlays()

        if (appType == DesktopAppType.BITLOCKER_VAULT) refreshVaultEntries()
        else if (appType == DesktopAppType.SNIPPING_TOOL) refreshScreenshots()
        else if (appType == DesktopAppType.TERMINAL) terminalEngine.initializeBootstrapIfNeeded()
        else if (appType == DesktopAppType.CODE_EDITOR) refreshCodeWorkspaceTree(_codeWorkspaceRoot.value)

        val existing = _windows.value.firstOrNull {
            it.appType == appType && (payload == null || it.payload == payload)
        }
        if (existing != null && appType != DesktopAppType.MEDIA_VIEWER) {
            if (existing.desktopIndex != 0 && existing.desktopIndex != _activeDesktopIndex.value) {
                _activeDesktopIndex.value = existing.desktopIndex
            }
            focusWindow(existing.id)
            soundEngine.play(Win11SoundKind.CLICK, preferences.value.enableWin11Sounds)
            return
        }

        val isLandscape = lastViewportWidthDp >= lastViewportHeightDp
        val defaultW = if (isLandscape) {
            (lastViewportWidthDp * 0.72f).coerceIn(420f, 840f)
        } else {
            (lastViewportWidthDp * 0.94f).coerceAtLeast(280f)
        }
        val defaultH = if (isLandscape) {
            (lastViewportHeightDp * 0.84f).coerceIn(280f, 620f)
        } else {
            (lastViewportHeightDp * 0.72f).coerceAtLeast(320f)
        }

        val offsetStep = (_windows.value.size % 5) * 16f
        val startX = if (isLandscape) (72f + offsetStep).coerceAtMost((lastViewportWidthDp - defaultW).coerceAtLeast(12f)) else 10f
        val startY = if (isLandscape) (14f + offsetStep) else (16f + offsetStep)

        maxZIndex += 1
        val newWindow = DesktopWindow(
            id = UUID.randomUUID().toString(),
            appType = appType,
            title = customTitle ?: appType.defaultTitle,
            xDp = startX,
            yDp = startY,
            widthDp = defaultW,
            heightDp = defaultH,
            isMinimized = false,
            snapMode = if (!isLandscape && appType == DesktopAppType.BROWSER) WindowSnapMode.MAXIMIZED else WindowSnapMode.FLOATING,
            zIndex = maxZIndex,
            payload = payload,
            desktopIndex = _activeDesktopIndex.value
        )
        _windows.update { it + newWindow }
        soundEngine.play(Win11SoundKind.CLICK, preferences.value.enableWin11Sounds)
        recordRecommended(
            title = customTitle ?: appType.defaultTitle,
            subtitle = if (payload != null) "Opened just now" else "Windows app • Just now",
            appType = appType,
            payload = payload
        )
    }

    private fun recordRecommended(
        title: String,
        subtitle: String,
        appType: DesktopAppType,
        payload: String? = null
    ) {
        val key = "${appType.name}_${payload ?: title}"
        _recommendedItems.update { current ->
            val filtered = current.filterNot { it.id == key }
            (listOf(RecentActivityItem(key, title, subtitle, appType, payload)) + filtered).take(6)
        }
    }

    fun focusWindow(windowId: String) {
        _isTaskViewOpen.value = false
        maxZIndex += 1
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId) win.copy(isMinimized = false, zIndex = maxZIndex) else win
            }
        }
    }

    fun toggleMinimizeWindow(windowId: String) {
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId) win.copy(isMinimized = !win.isMinimized) else win
            }
        }
    }

    fun setWindowSnapMode(windowId: String, mode: WindowSnapMode) {
        maxZIndex += 1
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId) win.copy(snapMode = mode, isMinimized = false, zIndex = maxZIndex) else win
            }
        }
    }

    fun toggleMaximizeWindow(windowId: String) {
        maxZIndex += 1
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId) {
                    val next = if (win.snapMode == WindowSnapMode.MAXIMIZED) WindowSnapMode.FLOATING else WindowSnapMode.MAXIMIZED
                    win.copy(snapMode = next, isMinimized = false, zIndex = maxZIndex)
                } else win
            }
        }
    }

    fun closeWindow(windowId: String) {
        _windows.update { list -> list.filterNot { it.id == windowId } }
    }

    fun moveWindow(windowId: String, deltaXDp: Float, deltaYDp: Float) {
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId && win.snapMode == WindowSnapMode.FLOATING) {
                    val maxX = (lastViewportWidthDp - 80f).coerceAtLeast(40f)
                    val maxY = (lastViewportHeightDp - 42f).coerceAtLeast(40f)
                    win.copy(
                        xDp = (win.xDp + deltaXDp).coerceIn(-win.widthDp + 100f, maxX),
                        yDp = (win.yDp + deltaYDp).coerceIn(0f, maxY)
                    )
                } else win
            }
        }
    }

    fun resizeWindow(windowId: String, deltaWDp: Float, deltaHDp: Float) {
        resizeWindowWithOffset(windowId, 0f, 0f, deltaWDp, deltaHDp)
    }

    fun resizeWindowWithOffset(
        windowId: String,
        deltaXDp: Float,
        deltaYDp: Float,
        deltaWDp: Float,
        deltaHDp: Float
    ) {
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId && win.snapMode == WindowSnapMode.FLOATING) {
                    val minW = 260f
                    val minH = 220f
                    val maxW = lastViewportWidthDp.coerceAtLeast(minW)
                    val maxH = lastViewportHeightDp.coerceAtLeast(minH)

                    val rawNewW = (win.widthDp + deltaWDp).coerceIn(minW, maxW)
                    val actualDw = rawNewW - win.widthDp
                    val nextX = if (deltaXDp != 0f) {
                        (win.xDp - actualDw).coerceIn(0f, (maxW - minW).coerceAtLeast(0f))
                    } else {
                        win.xDp
                    }

                    val rawNewH = (win.heightDp + deltaHDp).coerceIn(minH, maxH)
                    val actualDh = rawNewH - win.heightDp
                    val nextY = if (deltaYDp != 0f) {
                        (win.yDp - actualDh).coerceIn(0f, (maxH - minH).coerceAtLeast(0f))
                    } else {
                        win.yDp
                    }

                    win.copy(
                        xDp = nextX,
                        yDp = nextY,
                        widthDp = rawNewW,
                        heightDp = rawNewH
                    )
                } else win
            }
        }
    }

    fun minimizeAllWindows() {
        closeOverlays()
        _windows.update { list -> list.map { it.copy(isMinimized = true) } }
    }

    fun toggleStartMenu() {
        val next = !_isStartMenuOpen.value
        closeOverlays()
        _isStartMenuOpen.value = next
    }

    fun toggleControlCenter() {
        val next = !_isControlCenterOpen.value
        closeOverlays()
        _isControlCenterOpen.value = next
    }

    fun toggleCalendarFlyout() {
        val next = !_isCalendarFlyoutOpen.value
        closeOverlays()
        _isCalendarFlyoutOpen.value = next
    }

    fun toggleTaskView() {
        val next = !_isTaskViewOpen.value
        closeOverlays()
        _isTaskViewOpen.value = next
    }

    fun toggleWidgetsFlyout() {
        val next = !_isWidgetsOpen.value
        closeOverlays()
        _isWidgetsOpen.value = next
    }

    fun toggleHiddenTrayFlyout() {
        val next = !_isHiddenTrayOpen.value
        closeOverlays()
        _isHiddenTrayOpen.value = next
    }

    fun closeOverlays() {
        _isStartMenuOpen.value = false
        _isControlCenterOpen.value = false
        _isCalendarFlyoutOpen.value = false
        _isTaskViewOpen.value = false
        _isWidgetsOpen.value = false
        _isHiddenTrayOpen.value = false
        _isAltTabOpen.value = false
    }

    fun openOrCycleAltTab(reverse: Boolean = false) {
        val visible = _windows.value.filter { it.desktopIndex == 0 || it.desktopIndex == _activeDesktopIndex.value }
            .sortedByDescending { it.zIndex }
        if (visible.isEmpty()) {
            _isAltTabOpen.value = false
            return
        }
        if (!_isAltTabOpen.value) {
            closeOverlays()
            _altTabSelectedIndex.value = if (visible.size > 1) 1 else 0
            _isAltTabOpen.value = true
        } else {
            val step = if (reverse) -1 else 1
            _altTabSelectedIndex.value = (_altTabSelectedIndex.value + step + visible.size) % visible.size
        }
    }

    fun selectAltTabWindow(windowId: String) {
        _isAltTabOpen.value = false
        focusWindow(windowId)
    }

    fun commitAltTabSelection() {
        val visible = _windows.value.filter { it.desktopIndex == 0 || it.desktopIndex == _activeDesktopIndex.value }
            .sortedByDescending { it.zIndex }
        val target = visible.getOrNull(_altTabSelectedIndex.value)
        _isAltTabOpen.value = false
        if (target != null) {
            focusWindow(target.id)
        }
    }

    fun dismissAltTab() {
        _isAltTabOpen.value = false
    }

    // Virtual Desktops (Win + Tab)
    fun addVirtualDesktop() {
        val current = _virtualDesktops.value
        val nextIdx = (current.maxOfOrNull { it.index } ?: 1) + 1
        _virtualDesktops.value = current + VirtualDesktop(nextIdx, "Desktop $nextIdx")
        _activeDesktopIndex.value = nextIdx
        soundEngine.play(Win11SoundKind.CLICK, preferences.value.enableWin11Sounds)
    }

    fun switchVirtualDesktop(index: Int) {
        if (_virtualDesktops.value.any { it.index == index }) {
            _activeDesktopIndex.value = index
            _isTaskViewOpen.value = false
            soundEngine.play(Win11SoundKind.CLICK, preferences.value.enableWin11Sounds)
        }
    }

    fun closeVirtualDesktop(index: Int) {
        val current = _virtualDesktops.value
        if (current.size <= 1) return
        val remaining = current.filterNot { it.index == index }
        val fallbackIdx = remaining.first().index
        _windows.update { list ->
            list.map { win ->
                if (win.desktopIndex == index) win.copy(desktopIndex = fallbackIdx) else win
            }
        }
        _virtualDesktops.value = remaining
        if (_activeDesktopIndex.value == index) {
            _activeDesktopIndex.value = fallbackIdx
        }
    }

    fun moveWindowToDesktop(windowId: String, targetDesktopIndex: Int) {
        _windows.update { list ->
            list.map { win ->
                if (win.id == windowId) win.copy(desktopIndex = targetDesktopIndex) else win
            }
        }
        soundEngine.play(Win11SoundKind.CLICK, preferences.value.enableWin11Sounds)
    }

    // Action Center Notifications & Toasts
    fun pushNotification(
        appTitle: String,
        title: String,
        body: String,
        severity: NotificationSeverity = NotificationSeverity.INFO,
        targetApp: DesktopAppType? = null,
        playSound: Boolean = true
    ) {
        val item = OsNotificationItem(
            id = UUID.randomUUID().toString(),
            appTitle = appTitle,
            title = title,
            body = body,
            severity = severity,
            targetApp = targetApp
        )
        _notifications.update { (listOf(item) + it).take(30) }
        _activeToastNotification.value = item
        if (playSound) {
            val s = if (severity == NotificationSeverity.SECURITY || severity == NotificationSeverity.WARNING) {
                Win11SoundKind.ERROR
            } else {
                Win11SoundKind.NOTIFY
            }
            soundEngine.play(s, preferences.value.enableWin11Sounds)
        }
        toastAutoHideJob?.cancel()
        toastAutoHideJob = viewModelScope.launch {
            delay(3800L)
            if (_activeToastNotification.value?.id == item.id) {
                _activeToastNotification.value = null
            }
        }
    }

    fun dismissActiveToast() {
        toastAutoHideJob?.cancel()
        _activeToastNotification.value = null
    }

    fun dismissNotification(id: String) {
        _notifications.update { it.filterNot { n -> n.id == id } }
        if (_activeToastNotification.value?.id == id) {
            _activeToastNotification.value = null
        }
    }

    fun clearAllNotifications() {
        _notifications.value = emptyList()
        _activeToastNotification.value = null
        LiveNotificationBridge.clearAllDismissible()
    }

    fun dismissLivePhoneNotification(key: String) {
        LiveNotificationBridge.dismissNotification(key)
    }

    fun clickLivePhoneNotification(item: LivePhoneNotification, activity: Activity?) {
        closeOverlays()
        viewModelScope.launch {
            markExternalLaunchInFlight()
            if (activity != null && SystemLockController.isInLockTaskMode(activity)) {
                SystemLockController.releaseLockTaskAndWait(activity)
            }
            LiveNotificationBridge.launchNotification(getApplication(), item.key)
        }
    }

    fun pullDownPhoneNotificationShade(): Boolean {
        closeOverlays()
        val opened = DeskDroidAccessibilityService.openNotificationShade()
        if (!opened) {
            pushNotification(
                appTitle = "System Shade Bridge",
                title = "Enable Accessibility Shade Access",
                body = "Grant System Shade Mouse Pull-Down in Privacy & security or Windows Security to pull down your phone's real notification bar.",
                severity = NotificationSeverity.INFO,
                targetApp = DesktopAppType.SETTINGS
            )
        }
        return opened
    }

    fun pullDownPhoneQuickSettings(): Boolean {
        closeOverlays()
        val opened = DeskDroidAccessibilityService.openQuickSettings()
        if (!opened) {
            pushNotification(
                appTitle = "System Shade Bridge",
                title = "Enable Accessibility Shade Access",
                body = "Grant System Shade Mouse Pull-Down in Privacy & security or Windows Security to open phone Quick Settings.",
                severity = NotificationSeverity.INFO,
                targetApp = DesktopAppType.SETTINGS
            )
        }
        return opened
    }

    // Win + R Run Command Dialog
    fun openRunDialog() {
        closeOverlays()
        if (!preferences.value.groupPolicy.allowRunDialog) {
            pushNotification(
                appTitle = "Local Group Policy",
                title = "Blocked by Administrator Policy",
                body = "Run (Win+R) has been disabled in gpedit.msc.",
                severity = NotificationSeverity.SECURITY,
                targetApp = DesktopAppType.GROUP_POLICY
            )
            return
        }
        _isRunDialogOpen.value = true
    }

    fun dismissRunDialog() {
        _isRunDialogOpen.value = false
    }

    fun consumeRequestedSettingsTab() {
        _requestedSettingsTab.value = null
    }

    fun executeRunCommand(rawCommand: String) {
        if (!preferences.value.groupPolicy.allowRunDialog) {
            _isRunDialogOpen.value = false
            pushNotification("Local Group Policy", "Run Blocked", "Disabled in gpedit.msc.", NotificationSeverity.SECURITY)
            return
        }
        when (val res = resolveRunCommand(rawCommand)) {
            is RunCommandResolution.OpenApp -> {
                if (res.appType == DesktopAppType.TERMINAL && !preferences.value.groupPolicy.allowTerminal) {
                    _isRunDialogOpen.value = false
                    pushNotification("Local Group Policy", "Terminal Blocked", "Command Prompt/Terminal is disabled in gpedit.msc.", NotificationSeverity.SECURITY, DesktopAppType.GROUP_POLICY)
                    return
                }
                _isRunDialogOpen.value = false
                res.settingsTabIndex?.let { _requestedSettingsTab.value = it }
                openAppWindow(res.appType)
            }
            is RunCommandResolution.OpenUrl -> {
                _isRunDialogOpen.value = false
                openWebAppInBrowser(res.title, res.url)
            }
            is RunCommandResolution.OpenPath -> {
                _isRunDialogOpen.value = false
                openDesktopFileOrFolder(res.path)
            }
            is RunCommandResolution.Unknown -> {
                _isRunDialogOpen.value = false
                pushNotification(
                    appTitle = "Run",
                    title = "Windows cannot find '${res.command}'",
                    body = "Try: cmd, calc, notepad, mspaint, explorer, msedge, gpedit.msc, bitlocker, snip, taskmgr, ms-settings:",
                    severity = NotificationSeverity.WARNING
                )
            }
        }
    }

    fun openSettingsAtTab(tabIndex: Int) {
        _requestedSettingsTab.value = tabIndex
        openAppWindow(DesktopAppType.SETTINGS)
    }

    // Global Start Search
    fun updateGlobalSearchQuery(query: String) {
        globalSearchJob?.cancel()
        if (query.trim().length < 2 || !preferences.value.groupPolicy.allowGlobalFileIndex) {
            _globalFileSearchHits.value = emptyList()
            return
        }
        globalSearchJob = viewModelScope.launch {
            delay(140L)
            _globalFileSearchHits.value = systemRepo.searchWorkspaceFiles(query)
        }
    }

    fun buildGlobalSearchHits(query: String, workspaceFiles: List<FileItemNode>): List<GlobalSearchHit> {
        val clean = query.trim()
        if (clean.isEmpty()) return emptyList()
        val hits = mutableListOf<GlobalSearchHit>()

        DesktopAppType.entries.forEach { app ->
            val title = app.defaultTitle
            if (title.contains(clean, ignoreCase = true) || app.name.contains(clean, ignoreCase = true)) {
                val score = if (title.startsWith(clean, ignoreCase = true)) 100 else 75
                hits.add(
                    GlobalSearchHit(
                        id = "app_${app.name}",
                        title = title,
                        subtitle = "Windows 11 System App",
                        kind = GlobalSearchKind.BUILTIN_APP,
                        appType = app,
                        score = score
                    )
                )
            }
        }

        val settingsSections = listOf(
            Triple("Display, Orientation, Sound & Lock Gate", "Settings > System", 0),
            Triple("Mouse Wheel, Sensitivity, Precision & Bluetooth", "Settings > Bluetooth & devices", 1),
            Triple("Wi-Fi, Network Diagnostics & IPv4", "Settings > Network & internet", 2),
            Triple("Wallpaper, Accent Colors, Icons & Taskbar", "Settings > Personalization", 3),
            Triple("App Launch Routing (In-OS vs Android Native)", "Settings > Apps", 4),
            Triple("PC User Name, Windows Hello PIN & Account", "Settings > Accounts", 5),
            Triple("Clock 12h/24h, Date & World Time", "Settings > Time & language", 6),
            Triple("Inside-Only Lock, System Shade & Notification Bridge", "Settings > Privacy & security", 7),
            Triple("DeskDroid OS 11 Pro 24H2 & Diagnostics", "Settings > Windows Update", 8)
        )
        settingsSections.forEachIndexed { idx, (label, sub, tabIdx) ->
            if (label.contains(clean, ignoreCase = true) || sub.contains(clean, ignoreCase = true)) {
                hits.add(
                    GlobalSearchHit(
                        id = "set_$idx",
                        title = label,
                        subtitle = sub,
                        kind = GlobalSearchKind.SETTINGS_SECTION,
                        appType = DesktopAppType.SETTINGS,
                        settingsTabIndex = tabIdx,
                        score = 70
                    )
                )
            }
        }

        _installedApps.value.forEach { app ->
            if (app.label.contains(clean, ignoreCase = true) || app.packageName.contains(clean, ignoreCase = true)) {
                val score = if (app.label.startsWith(clean, ignoreCase = true)) 90 else 65
                hits.add(
                    GlobalSearchHit(
                        id = "pkg_${app.packageName}",
                        title = app.label,
                        subtitle = app.packageName,
                        kind = GlobalSearchKind.INSTALLED_APP,
                        packageName = app.packageName,
                        score = score
                    )
                )
            }
        }

        workspaceFiles.forEach { file ->
            hits.add(
                GlobalSearchHit(
                    id = "file_${file.path}",
                    title = file.name,
                    subtitle = file.path,
                    kind = GlobalSearchKind.WORKSPACE_FILE,
                    filePath = file.path,
                    score = if (file.name.startsWith(clean, ignoreCase = true)) 80 else 60
                )
            )
        }

        return hits.sortedByDescending { it.score }.take(24)
    }

    fun toggleTrackpadVisible() {
        toggleFloatingMouseVisible()
    }

    fun setDesktopSortMode(mode: DesktopSortMode) {
        _desktopSortMode.value = mode
        viewModelScope.launch {
            prefsRepo.saveDesktopIconOrder(emptyList())
        }
    }

    fun openShutdownPrompt() {
        closeOverlays()
        _isShutdownDialogOpen.value = true
    }

    fun dismissShutdownPrompt() {
        _isShutdownDialogOpen.value = false
    }

    fun beginShutdownSequence(onExecuteExit: suspend () -> Boolean) {
        if (_isShutdownInProgress.value) return
        shutdownJob?.cancel()
        shutdownJob = viewModelScope.launch {
            closeOverlays()
            _isShutdownDialogOpen.value = false
            _isShuttingDown.value = true
            _isShutdownInProgress.value = true
            pendingFreshBootAfterShutdown = true
            hasStoppedDuringShutdown = false

            delay(420L)
            val exitSucceeded = runCatching { onExecuteExit() }.getOrDefault(false)

            // Safety watchdog so "Shutting down..." never hangs forever if OS cancels exit
            delay(1200L)
            _isShuttingDown.value = false
            _isShutdownInProgress.value = false
            if (!hasStoppedDuringShutdown) {
                pendingFreshBootAfterShutdown = false
                if (!exitSucceeded) {
                    _insideGuardNotice.value =
                        "Could not automatically exit Screen Pinning or Default Home. Disable Screen Pinning or switch Home launcher in Android Settings."
                }
                refreshSystemState()
            }
        }
    }

    fun onActivityStopped() {
        if (pendingFreshBootAfterShutdown) {
            hasStoppedDuringShutdown = true
            _isShuttingDown.value = false
            _isShutdownInProgress.value = false
        }
    }

    fun onActivityForegrounded() {
        if (pendingFreshBootAfterShutdown && (hasStoppedDuringShutdown || !_isShutdownInProgress.value)) {
            shutdownJob?.cancel()
            shutdownJob = null
            _isShuttingDown.value = false
            _isShutdownInProgress.value = false
            _isShutdownDialogOpen.value = false
            pendingFreshBootAfterShutdown = false
            hasStoppedDuringShutdown = false
            closeOverlays()
            _windows.value = emptyList()
            startBootSequence()
        }
    }

    fun dismissInsideGuardNotice() {
        _insideGuardNotice.value = null
        _pendingBlockedPackage.value = null
    }

    fun launchInstalledOrInsideApp(packageName: String, activity: Activity? = null): Boolean {
        closeOverlays()
        val appLabel = _installedApps.value.firstOrNull { it.packageName == packageName }?.label ?: packageName

        val resolution = InOsAppRouter.resolve(
            packageName = packageName,
            appLabel = appLabel,
            overrides = preferences.value.perAppLaunchOverrides
        )
        when (resolution) {
            is AppLaunchResolution.BuiltInWindow -> {
                if (resolution.appType == DesktopAppType.GALLERY) {
                    refreshGalleryMedia()
                }
                openAppWindow(resolution.appType)
                return true
            }
            is AppLaunchResolution.InOsWebApp -> {
                openWebAppInBrowser(resolution.title, resolution.url)
                return true
            }
            is AppLaunchResolution.ExternalNativeApp -> {
                if (preferences.value.insideOnlyMode) {
                    _pendingBlockedPackage.value = packageName
                    _insideGuardNotice.value =
                        "Inside-Only Lock is active: '$appLabel' requires releasing the desktop lock to open directly."
                    return false
                }
                launchExternalPhoneAppNow(packageName, appLabel, activity)
                return true
            }
        }
    }

    fun forceOpenExternalPhoneApp(packageName: String, activity: Activity?) {
        val appLabel = _installedApps.value.firstOrNull { it.packageName == packageName }?.label ?: packageName
        dismissInsideGuardNotice()
        launchExternalPhoneAppNow(packageName, appLabel, activity)
    }

    fun markExternalLaunchInFlight(durationMs: Long = 2200L) {
        suppressAutoLockUntilMs = System.currentTimeMillis() + durationMs
    }

    fun shouldSuppressAutoLock(): Boolean {
        return _isShuttingDown.value ||
            _isShutdownInProgress.value ||
            System.currentTimeMillis() < suppressAutoLockUntilMs
    }

    private fun launchExternalPhoneAppNow(packageName: String, appLabel: String, activity: Activity?) {
        viewModelScope.launch {
            markExternalLaunchInFlight()
            if (activity != null && SystemLockController.isInLockTaskMode(activity)) {
                SystemLockController.releaseLockTaskAndWait(activity)
            }
            val launched = systemRepo.launchInstalledApp(packageName)
            if (!launched) {
                _pendingBlockedPackage.value = null
                _insideGuardNotice.value =
                    "Unable to open '$appLabel' ($packageName) directly on this device."
            }
        }
    }

    fun openAppInfo(packageName: String, activity: Activity? = null) {
        viewModelScope.launch {
            markExternalLaunchInFlight()
            if (activity != null && SystemLockController.isInLockTaskMode(activity)) {
                SystemLockController.releaseLockTaskAndWait(activity)
            }
            systemRepo.openAppDetails(packageName)
        }
    }

    fun togglePinPackage(packageName: String) {
        viewModelScope.launch { prefsRepo.togglePinnedPackage(packageName) }
    }

    // Multi-tab Browser
    fun openWebAppInBrowser(title: String, url: String) {
        val existing = _browserTabs.value.firstOrNull { it.url.startsWith(url) }
        if (existing != null) {
            _activeBrowserTabId.value = existing.id
        } else {
            val tab = BrowserTab(UUID.randomUUID().toString(), title, url, true)
            _browserTabs.update { it + tab }
            _activeBrowserTabId.value = tab.id
        }
        openAppWindow(DesktopAppType.BROWSER)
    }

    fun addBrowserTab(url: String = "https://www.google.com", title: String = "New Tab") {
        val tab = BrowserTab(UUID.randomUUID().toString(), title, url, true)
        _browserTabs.update { it + tab }
        _activeBrowserTabId.value = tab.id
    }

    fun selectBrowserTab(tabId: String) {
        _activeBrowserTabId.value = tabId
    }

    fun closeBrowserTab(tabId: String) {
        val current = _browserTabs.value
        if (current.size <= 1) {
            val reset = BrowserTab(UUID.randomUUID().toString(), "Google", "https://www.google.com", true)
            _browserTabs.value = listOf(reset)
            _activeBrowserTabId.value = reset.id
            return
        }
        val filtered = current.filterNot { it.id == tabId }
        _browserTabs.value = filtered
        if (_activeBrowserTabId.value == tabId) {
            _activeBrowserTabId.value = filtered.last().id
        }
    }

    fun updateBrowserTab(
        tabId: String,
        url: String? = null,
        title: String? = null,
        isDesktopMode: Boolean? = null
    ) {
        _browserTabs.update { list ->
            list.map { tab ->
                if (tab.id == tabId) {
                    tab.copy(
                        url = url ?: tab.url,
                        title = title ?: tab.title,
                        isDesktopMode = isDesktopMode ?: tab.isDesktopMode
                    )
                } else tab
            }
        }
    }

    fun addBrowserBookmark(title: String, url: String) {
        viewModelScope.launch {
            prefsRepo.addBookmark(BrowserBookmark(title.ifBlank { url }, url))
        }
    }

    // File Explorer Tabs, Directory & Archive Ops
    private fun explorerTitleForPath(path: String, showThisPc: Boolean): String {
        if (showThisPc) return "This PC"
        val extRoot = systemRepo.getPrimaryStorageRoot().absolutePath
        val wsRoot = systemRepo.getWorkspaceFallbackRoot().absolutePath
        return when (path) {
            extRoot -> "Internal (D:)"
            wsRoot -> "Local Disk (C:)"
            else -> File(path).name.ifBlank { "This PC" }
        }
    }

    fun updateSelectedExplorerPaths(paths: Set<String>) {
        _selectedExplorerPaths.value = paths
        mouseController.selectedFileExplorerPaths = paths
    }

    fun requestExplorerDestinationPicker(isMove: Boolean, paths: List<String>) {
        val clean = paths.distinct()
        if (clean.isEmpty()) return
        _explorerPickerRequest.value = isMove to clean
    }

    fun dismissExplorerDestinationPicker() {
        _explorerPickerRequest.value = null
    }

    fun setExplorerViewMode(mode: ExplorerViewMode) {
        viewModelScope.launch {
            prefsRepo.setExplorerViewMode(mode)
        }
    }

    fun setExplorerShowHidden(show: Boolean) {
        viewModelScope.launch {
            prefsRepo.setExplorerShowHidden(show)
            val activeTab = _explorerTabs.value.firstOrNull { it.id == _activeExplorerTabId.value }
            if (activeTab == null || !activeTab.showThisPcHome) {
                loadDirectory(_currentDirectory.value, pushHistory = false, includeHiddenOverride = show)
            }
        }
    }

    suspend fun listSubdirectoriesForPicker(path: String): List<FileItemNode> {
        return systemRepo.listDirectoriesOnly(path, includeHidden = preferences.value.explorerShowHidden)
    }

    fun createFolderInPicker(parentPath: String, name: String, onCreated: (String?) -> Unit) {
        viewModelScope.launch {
            val clean = name.trim()
            val ok = systemRepo.createFolder(parentPath, clean)
            if (ok) {
                val createdPath = File(parentPath, clean).absolutePath
                if (parentPath == _currentDirectory.value) {
                    loadDirectory(_currentDirectory.value, pushHistory = false)
                }
                onCreated(createdPath)
            } else {
                _fileStatusMessage.value = "Could not create folder '$clean'"
                onCreated(null)
            }
        }
    }

    fun addExplorerTab(initialPath: String = systemRepo.getPrimaryStorageRoot().absolutePath, showThisPc: Boolean = true) {
        val tab = ExplorerTabState(
            id = UUID.randomUUID().toString(),
            title = explorerTitleForPath(initialPath, showThisPc),
            path = initialPath,
            showThisPcHome = showThisPc
        )
        _explorerTabs.update { it + tab }
        _activeExplorerTabId.value = tab.id
        updateSelectedExplorerPaths(emptySet())
        if (!showThisPc) {
            loadDirectory(initialPath)
        }
    }

    fun selectExplorerTab(tabId: String) {
        val tab = _explorerTabs.value.firstOrNull { it.id == tabId } ?: return
        _activeExplorerTabId.value = tabId
        updateSelectedExplorerPaths(emptySet())
        if (!tab.showThisPcHome) {
            loadDirectory(tab.path, pushHistory = false)
        }
    }

    fun closeExplorerTab(tabId: String) {
        val current = _explorerTabs.value
        if (current.size <= 1) {
            val resetPath = systemRepo.getPrimaryStorageRoot().absolutePath
            val reset = ExplorerTabState(UUID.randomUUID().toString(), "This PC", resetPath, true)
            _explorerTabs.value = listOf(reset)
            _activeExplorerTabId.value = reset.id
            updateSelectedExplorerPaths(emptySet())
            return
        }
        val filtered = current.filterNot { it.id == tabId }
        _explorerTabs.value = filtered
        if (_activeExplorerTabId.value == tabId) {
            val next = filtered.last()
            _activeExplorerTabId.value = next.id
            updateSelectedExplorerPaths(emptySet())
            if (!next.showThisPcHome) loadDirectory(next.path, pushHistory = false)
        }
    }

    fun setActiveExplorerThisPcHome(show: Boolean) {
        val activeId = _activeExplorerTabId.value
        if (show) updateSelectedExplorerPaths(emptySet())
        _explorerTabs.update { list ->
            list.map { tab ->
                if (tab.id == activeId) {
                    tab.copy(
                        showThisPcHome = show,
                        title = explorerTitleForPath(tab.path, show)
                    )
                } else tab
            }
        }
    }

    fun loadDirectory(path: String, pushHistory: Boolean = true, includeHiddenOverride: Boolean? = null) {
        if (path != _currentDirectory.value) {
            updateSelectedExplorerPaths(emptySet())
        }
        _currentDirectory.value = path
        val activeId = _activeExplorerTabId.value
        _explorerTabs.update { list ->
            list.map { tab ->
                if (tab.id == activeId) {
                    val nextBack = if (pushHistory && !tab.showThisPcHome && tab.path != path && tab.path.isNotBlank()) {
                        (tab.backStack + tab.path).takeLast(25)
                    } else {
                        tab.backStack
                    }
                    val nextForward = if (pushHistory) emptyList() else tab.forwardStack
                    tab.copy(
                        path = path,
                        title = explorerTitleForPath(path, false),
                        showThisPcHome = false,
                        backStack = nextBack,
                        forwardStack = nextForward
                    )
                } else tab
            }
        }
        val includeHidden = includeHiddenOverride ?: preferences.value.explorerShowHidden
        directoryLoadJob?.cancel()
        directoryLoadJob = viewModelScope.launch {
            val loaded = systemRepo.listDirectory(path, includeHidden = includeHidden)
            if (_currentDirectory.value == path) {
                _files.value = loaded
            }
        }
    }

    fun navigateExplorerBack() {
        val activeId = _activeExplorerTabId.value
        val activeTab = _explorerTabs.value.firstOrNull { it.id == activeId } ?: return
        val prevPath = activeTab.backStack.lastOrNull()
        if (prevPath != null) {
            val poppedBack = activeTab.backStack.dropLast(1)
            val nextForward = if (!activeTab.showThisPcHome && activeTab.path.isNotBlank()) {
                (activeTab.forwardStack + activeTab.path).takeLast(25)
            } else {
                activeTab.forwardStack
            }
            _explorerTabs.update { list ->
                list.map { tab ->
                    if (tab.id == activeId) {
                        tab.copy(backStack = poppedBack, forwardStack = nextForward)
                    } else tab
                }
            }
            loadDirectory(prevPath, pushHistory = false)
        } else if (!activeTab.showThisPcHome) {
            navigateUpDirectory()
        }
    }

    fun navigateExplorerForward() {
        val activeId = _activeExplorerTabId.value
        val activeTab = _explorerTabs.value.firstOrNull { it.id == activeId } ?: return
        val nextPath = activeTab.forwardStack.lastOrNull() ?: return
        val poppedForward = activeTab.forwardStack.dropLast(1)
        val nextBack = if (!activeTab.showThisPcHome && activeTab.path.isNotBlank()) {
            (activeTab.backStack + activeTab.path).takeLast(25)
        } else {
            activeTab.backStack
        }
        _explorerTabs.update { list ->
            list.map { tab ->
                if (tab.id == activeId) {
                    tab.copy(backStack = nextBack, forwardStack = poppedForward)
                } else tab
            }
        }
        loadDirectory(nextPath, pushHistory = false)
    }

    fun navigateUpDirectory() {
        val current = File(_currentDirectory.value)
        val parent = current.parentFile ?: return
        if (parent.canRead()) {
            loadDirectory(parent.absolutePath)
        }
    }

    fun navigateToQuickLocation(kind: String) {
        val extRoot = systemRepo.getPrimaryStorageRoot()
        val wsRoot = systemRepo.getWorkspaceFallbackRoot()
        val hasAllFiles = SystemLockController.hasAllFilesAccess(getApplication())
        fun resolveFolder(extDirName: String, wsDirName: String): File {
            val extTarget = File(extRoot, extDirName)
            if (hasAllFiles && extRoot.absolutePath != wsRoot.absolutePath && extTarget.exists() && extTarget.canRead()) {
                return extTarget
            }
            val wsTarget = File(wsRoot, wsDirName)
            if (!wsTarget.exists()) wsTarget.mkdirs()
            return wsTarget
        }
        val target = when (kind) {
            "C_DRIVE" -> wsRoot
            "D_DRIVE" -> if (hasAllFiles && extRoot.exists() && extRoot.canRead()) extRoot else wsRoot
            "DESKTOP" -> systemRepo.getDesktopDir()
            "DOWNLOADS" -> resolveFolder(Environment.DIRECTORY_DOWNLOADS, "Downloads")
            "DOCUMENTS" -> resolveFolder(Environment.DIRECTORY_DOCUMENTS, "Documents")
            "PICTURES" -> resolveFolder(Environment.DIRECTORY_PICTURES, "Pictures")
            "MUSIC" -> resolveFolder(Environment.DIRECTORY_MUSIC, "Music")
            "MOVIES" -> resolveFolder(Environment.DIRECTORY_MOVIES, "Videos")
            else -> extRoot
        }
        val valid = if (target.exists() && target.canRead()) target else wsRoot
        loadDirectory(valid.absolutePath)
    }

    fun openFileItem(item: FileItemNode) {
        if (item.isDirectory) {
            loadDirectory(item.path)
            return
        }
        when (item.category) {
            FileMimeCategory.TEXT -> {
                val codeExts = setOf("kt", "java", "py", "js", "ts", "html", "css", "json", "xml", "sh", "c", "cpp", "rs", "go")
                if (item.extension in codeExts) {
                    openFileInCodeEditor(item.path)
                } else {
                    openFileInNotepad(item.path)
                }
            }
            FileMimeCategory.IMAGE, FileMimeCategory.VIDEO, FileMimeCategory.AUDIO -> {
                openAppWindow(DesktopAppType.MEDIA_VIEWER, payload = item.path, customTitle = item.name)
            }
            FileMimeCategory.ARCHIVE -> {
                if (item.extension == "zip") {
                    extractZipArchive(item.path)
                } else {
                    _fileStatusMessage.value = "${item.name} (${formatBytes(item.sizeBytes)})"
                }
            }
            else -> {
                _fileStatusMessage.value = "${item.name} (${formatBytes(item.sizeBytes)})"
            }
        }
    }

    fun compressPathToZip(sourcePath: String) {
        if (!preferences.value.groupPolicy.allowZipArchive) {
            pushNotification("Local Group Policy", "ZIP Compression Blocked", "Archive compression is disabled in gpedit.msc.", NotificationSeverity.SECURITY, DesktopAppType.GROUP_POLICY)
            return
        }
        viewModelScope.launch {
            systemRepo.compressToZip(sourcePath).onSuccess { zipFile ->
                _fileStatusMessage.value = "Created archive: ${zipFile.name}"
                pushNotification("File Explorer", "Compressed to ZIP", "Saved ${zipFile.name} (${formatBytes(zipFile.length())})", NotificationSeverity.SUCCESS, DesktopAppType.FILE_EXPLORER)
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
            }.onFailure { err ->
                _fileStatusMessage.value = "ZIP failed: ${err.message}"
                soundEngine.play(Win11SoundKind.ERROR, preferences.value.enableWin11Sounds)
            }
        }
    }

    fun extractZipArchive(zipPath: String) {
        if (!preferences.value.groupPolicy.allowZipArchive) {
            pushNotification("Local Group Policy", "ZIP Extraction Blocked", "Archive extraction is disabled in gpedit.msc.", NotificationSeverity.SECURITY, DesktopAppType.GROUP_POLICY)
            return
        }
        viewModelScope.launch {
            systemRepo.extractZipArchive(zipPath).onSuccess { destDir ->
                _fileStatusMessage.value = "Extracted to: ${destDir.name}"
                pushNotification("File Explorer", "Archive Extracted", "Extracted into folder '${destDir.name}'", NotificationSeverity.SUCCESS, DesktopAppType.FILE_EXPLORER)
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
            }.onFailure { err ->
                _fileStatusMessage.value = "Extract failed: ${err.message}"
                soundEngine.play(Win11SoundKind.ERROR, preferences.value.enableWin11Sounds)
            }
        }
    }

    fun createNewFolder(name: String) {
        viewModelScope.launch {
            val ok = systemRepo.createFolder(_currentDirectory.value, name)
            _fileStatusMessage.value = if (ok) "Created folder '$name'" else "Could not create folder"
            if (ok) loadDirectory(_currentDirectory.value)
        }
    }

    fun createNewTextFile(name: String) {
        viewModelScope.launch {
            val created = systemRepo.createTextFile(_currentDirectory.value, name)
            _fileStatusMessage.value = if (created != null) "Created '${created.name}'" else "Could not create file"
            if (created != null) loadDirectory(_currentDirectory.value)
        }
    }

    fun renameFile(item: FileItemNode, newName: String) {
        viewModelScope.launch {
            val ok = systemRepo.renameFileOrFolder(item.path, newName)
            _fileStatusMessage.value = if (ok) "Renamed to '$newName'" else "Rename failed"
            if (ok) loadDirectory(_currentDirectory.value)
        }
    }

    fun moveFileToRecycleBin(item: FileItemNode) {
        if (!preferences.value.groupPolicy.allowFileDelete) {
            pushNotification("Local Group Policy", "Delete Blocked", "File deletion is disabled in gpedit.msc.", NotificationSeverity.SECURITY, DesktopAppType.GROUP_POLICY)
            return
        }
        viewModelScope.launch {
            val ok = systemRepo.moveToRecycleBin(item.path)
            _fileStatusMessage.value = if (ok) "Moved '${item.name}' to Recycle Bin" else "Delete failed"
            if (ok) {
                soundEngine.play(Win11SoundKind.RECYCLE, preferences.value.enableWin11Sounds)
                loadDirectory(_currentDirectory.value)
                refreshRecycleBin()
            }
        }
    }

    fun refreshRecycleBin() {
        viewModelScope.launch {
            _recycleEntries.value = systemRepo.listRecycleBin()
        }
    }

    fun restoreRecycleEntry(entry: RecycleBinEntry) {
        viewModelScope.launch {
            if (systemRepo.restoreFromRecycleBin(entry)) {
                _fileStatusMessage.value = "Restored '${entry.name}'"
                refreshRecycleBin()
                loadDirectory(_currentDirectory.value)
            }
        }
    }

    fun permanentlyDeleteRecycleEntry(entry: RecycleBinEntry) {
        viewModelScope.launch {
            if (systemRepo.permanentlyDeleteFromBin(entry)) {
                refreshRecycleBin()
            }
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            systemRepo.emptyRecycleBin()
            refreshRecycleBin()
        }
    }

    fun copyFileToClipboard(item: FileItemNode) {
        copyPathsToClipboard(listOf(item.path))
    }

    fun cutFileToClipboard(item: FileItemNode) {
        cutPathsToClipboard(listOf(item.path))
    }

    fun copyPathsToClipboard(paths: List<String>) {
        val clean = paths.distinct()
        if (clean.isEmpty()) return
        _clipboardFilePaths.value = clean
        _clipboardFilePath.value = clean.firstOrNull()
        _clipboardIsCut.value = false
        _fileStatusMessage.value = if (clean.size == 1) "Copied '${File(clean.first()).name}'" else "Copied ${clean.size} items"
    }

    fun cutPathsToClipboard(paths: List<String>) {
        val clean = paths.distinct()
        if (clean.isEmpty()) return
        _clipboardFilePaths.value = clean
        _clipboardFilePath.value = clean.firstOrNull()
        _clipboardIsCut.value = true
        _fileStatusMessage.value = if (clean.size == 1) "Cut '${File(clean.first()).name}'" else "Cut ${clean.size} items"
    }

    fun pasteClipboardHere() {
        val sources = _clipboardFilePaths.value.ifEmpty { listOfNotNull(_clipboardFilePath.value) }
        if (sources.isEmpty()) return
        val isCut = _clipboardIsCut.value
        viewModelScope.launch {
            val okCount = if (isCut) {
                systemRepo.moveFilesBatch(sources, _currentDirectory.value)
            } else {
                systemRepo.copyFilesBatch(sources, _currentDirectory.value)
            }
            if (okCount > 0 && isCut) {
                _clipboardFilePaths.value = emptyList()
                _clipboardFilePath.value = null
            }
            _fileStatusMessage.value = if (okCount > 0) "Pasted $okCount item(s)" else "Paste failed"
            if (okCount > 0) {
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
            }
        }
    }

    fun clearFileStatusMessage() {
        _fileStatusMessage.value = null
    }

    // Desktop Home Files, Shortcuts, Drag-Drop & Full Computer File Ops
    fun getDesktopDirectoryPath(): String = systemRepo.getDesktopDir().absolutePath

    fun refreshDesktopFiles() {
        viewModelScope.launch {
            _desktopFiles.value = systemRepo.listDirectory(systemRepo.getDesktopDir().absolutePath)
        }
    }

    fun pinPackageToDesktop(packageName: String) {
        viewModelScope.launch { prefsRepo.pinPackage(packageName) }
    }

    fun pinFileOrFolderToDesktop(item: FileItemNode) {
        viewModelScope.launch {
            val current = preferences.value.pinnedDesktopFiles
            if (current.any { it.path == item.path }) {
                _fileStatusMessage.value = "'${item.name}' is already on Desktop"
                return@launch
            }
            val newShortcut = DesktopPinnedItem(
                id = "pinfile_${UUID.randomUUID().toString().take(8)}",
                label = item.name,
                path = item.path,
                isDirectory = item.isDirectory,
                category = item.category
            )
            prefsRepo.savePinnedDesktopFiles(current + newShortcut)
            _fileStatusMessage.value = "Created shortcut for '${item.name}' on Desktop"
        }
    }

    fun unpinDesktopFileShortcut(shortcutId: String) {
        viewModelScope.launch {
            val updated = preferences.value.pinnedDesktopFiles.filterNot { it.id == shortcutId }
            prefsRepo.savePinnedDesktopFiles(updated)
        }
    }

    fun copyItemToDesktop(sourcePath: String) {
        viewModelScope.launch {
            val desktopPath = systemRepo.getDesktopDir().absolutePath
            val ok = systemRepo.copyFile(sourcePath, desktopPath)
            _fileStatusMessage.value = if (ok) "Copied '${File(sourcePath).name}' to Desktop" else "Copy to Desktop failed"
            if (ok) {
                refreshDesktopFiles()
                if (_currentDirectory.value == desktopPath) loadDirectory(desktopPath)
            }
        }
    }

    fun moveItemToDesktop(sourcePath: String) {
        viewModelScope.launch {
            val desktopPath = systemRepo.getDesktopDir().absolutePath
            val ok = systemRepo.moveFile(sourcePath, desktopPath)
            _fileStatusMessage.value = if (ok) "Moved '${File(sourcePath).name}' to Desktop" else "Move to Desktop failed"
            if (ok) {
                // If a pinned shortcut pointed to old path, update its path
                val fileName = File(sourcePath).name
                val newPath = File(desktopPath, fileName).absolutePath
                val updatedPins = preferences.value.pinnedDesktopFiles.map {
                    if (it.path == sourcePath) it.copy(path = newPath) else it
                }
                prefsRepo.savePinnedDesktopFiles(updatedPins)
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
            }
        }
    }

    fun copyItemToFolder(sourcePath: String, destFolderPath: String) {
        viewModelScope.launch {
            val ok = systemRepo.copyFile(sourcePath, destFolderPath)
            _fileStatusMessage.value = if (ok) "Copied '${File(sourcePath).name}' into '${File(destFolderPath).name}'" else "Copy failed"
            if (ok) {
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
            }
        }
    }

    fun moveItemToFolder(sourcePath: String, destFolderPath: String) {
        viewModelScope.launch {
            val ok = systemRepo.moveFile(sourcePath, destFolderPath)
            _fileStatusMessage.value = if (ok) "Moved '${File(sourcePath).name}' into '${File(destFolderPath).name}'" else "Move failed"
            if (ok) {
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
            }
        }
    }

    fun pasteClipboardToDesktop() {
        val sources = _clipboardFilePaths.value.ifEmpty { listOfNotNull(_clipboardFilePath.value) }
        if (sources.isEmpty()) return
        val isCut = _clipboardIsCut.value
        viewModelScope.launch {
            val desktopPath = systemRepo.getDesktopDir().absolutePath
            val okCount = if (isCut) {
                systemRepo.moveFilesBatch(sources, desktopPath)
            } else {
                systemRepo.copyFilesBatch(sources, desktopPath)
            }
            if (okCount > 0 && isCut) {
                _clipboardFilePaths.value = emptyList()
                _clipboardFilePath.value = null
            }
            _fileStatusMessage.value = if (okCount > 0) "Pasted $okCount item(s) to Desktop" else "Paste failed"
            if (okCount > 0) {
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
            }
        }
    }

    fun pasteClipboardToFolder(destFolderPath: String) {
        val sources = _clipboardFilePaths.value.ifEmpty { listOfNotNull(_clipboardFilePath.value) }
        if (sources.isEmpty()) return
        val isCut = _clipboardIsCut.value
        viewModelScope.launch {
            val okCount = if (isCut) {
                systemRepo.moveFilesBatch(sources, destFolderPath)
            } else {
                systemRepo.copyFilesBatch(sources, destFolderPath)
            }
            if (okCount > 0 && isCut) {
                _clipboardFilePaths.value = emptyList()
                _clipboardFilePath.value = null
            }
            _fileStatusMessage.value = if (okCount > 0) "Pasted $okCount item(s) into '${File(destFolderPath).name}'" else "Paste failed"
            if (okCount > 0) {
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
            }
        }
    }

    fun copyPathsToDesktop(paths: List<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val desktopPath = systemRepo.getDesktopDir().absolutePath
            val okCount = systemRepo.copyFilesBatch(paths, desktopPath)
            _fileStatusMessage.value = if (okCount > 0) "Copied $okCount item(s) to Desktop" else "Copy to Desktop failed"
            if (okCount > 0) {
                refreshDesktopFiles()
                if (_currentDirectory.value == desktopPath) loadDirectory(desktopPath)
            }
        }
    }

    fun movePathsToDesktop(paths: List<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val desktopPath = systemRepo.getDesktopDir().absolutePath
            val okCount = systemRepo.moveFilesBatch(paths, desktopPath)
            _fileStatusMessage.value = if (okCount > 0) "Moved $okCount item(s) to Desktop" else "Move to Desktop failed"
            if (okCount > 0) {
                val movedNames = paths.associateWith { File(desktopPath, File(it).name).absolutePath }
                val updatedPins = preferences.value.pinnedDesktopFiles.map { pin ->
                    movedNames[pin.path]?.let { pin.copy(path = it) } ?: pin
                }
                prefsRepo.savePinnedDesktopFiles(updatedPins)
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
            }
        }
    }

    fun copyPathsToFolder(paths: List<String>, destFolderPath: String) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val okCount = systemRepo.copyFilesBatch(paths, destFolderPath)
            _fileStatusMessage.value = if (okCount > 0) "Copied $okCount item(s) into '${File(destFolderPath).name}'" else "Copy failed"
            if (okCount > 0) {
                updateSelectedExplorerPaths(emptySet())
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value, pushHistory = false)
            }
        }
    }

    fun movePathsToFolder(paths: List<String>, destFolderPath: String) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val okCount = systemRepo.moveFilesBatch(paths, destFolderPath)
            _fileStatusMessage.value = if (okCount > 0) "Moved $okCount item(s) into '${File(destFolderPath).name}'" else "Move failed"
            if (okCount > 0) {
                val movedNames = paths.associateWith { File(destFolderPath, File(it).name).absolutePath }
                val updatedPins = preferences.value.pinnedDesktopFiles.map { pin ->
                    movedNames[pin.path]?.let { pin.copy(path = it) } ?: pin
                }
                prefsRepo.savePinnedDesktopFiles(updatedPins)
                updateSelectedExplorerPaths(emptySet())
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value, pushHistory = false)
            }
        }
    }

    fun pinPathsToDesktop(items: List<FileItemNode>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val current = preferences.value.pinnedDesktopFiles
            val existingPaths = current.map { it.path }.toSet()
            val newPins = items.filter { it.path !in existingPaths }.map { item ->
                DesktopPinnedItem(
                    id = "pinfile_${UUID.randomUUID().toString().take(8)}",
                    label = item.name,
                    path = item.path,
                    isDirectory = item.isDirectory,
                    category = item.category
                )
            }
            if (newPins.isNotEmpty()) {
                prefsRepo.savePinnedDesktopFiles(current + newPins)
                _fileStatusMessage.value = "Created ${newPins.size} shortcut(s) on Desktop"
            } else {
                _fileStatusMessage.value = "Selected item(s) already pinned to Desktop"
            }
        }
    }

    fun deletePathsToRecycleBin(paths: List<String>) {
        if (paths.isEmpty()) return
        if (!preferences.value.groupPolicy.allowFileDelete) {
            pushNotification("Local Group Policy", "Delete Blocked", "File deletion is disabled in gpedit.msc.", NotificationSeverity.SECURITY, DesktopAppType.GROUP_POLICY)
            return
        }
        viewModelScope.launch {
            val okCount = systemRepo.moveBatchToRecycleBin(paths)
            _fileStatusMessage.value = if (okCount > 0) "Moved $okCount item(s) to Recycle Bin" else "Delete failed"
            if (okCount > 0) {
                soundEngine.play(Win11SoundKind.RECYCLE, preferences.value.enableWin11Sounds)
                val deletedSet = paths.toSet()
                val updatedPins = preferences.value.pinnedDesktopFiles.filterNot { it.path in deletedSet }
                prefsRepo.savePinnedDesktopFiles(updatedPins)
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
                refreshRecycleBin()
            }
        }
    }

    fun compressPathsToZip(paths: List<String>, targetDirPath: String? = null) {
        if (paths.isEmpty()) return
        if (!preferences.value.groupPolicy.allowZipArchive) {
            pushNotification("Local Group Policy", "ZIP Compression Blocked", "Archive compression is disabled in gpedit.msc.", NotificationSeverity.SECURITY, DesktopAppType.GROUP_POLICY)
            return
        }
        viewModelScope.launch {
            systemRepo.compressMultipleToZip(paths, targetDirPath).onSuccess { zipFile ->
                _fileStatusMessage.value = "Created archive: ${zipFile.name}"
                pushNotification("File Explorer", "Compressed to ZIP", "Saved ${zipFile.name} (${formatBytes(zipFile.length())})", NotificationSeverity.SUCCESS, DesktopAppType.FILE_EXPLORER)
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
            }.onFailure { err ->
                _fileStatusMessage.value = "ZIP failed: ${err.message}"
                soundEngine.play(Win11SoundKind.ERROR, preferences.value.enableWin11Sounds)
            }
        }
    }

    fun createNewFolderOnDesktop(name: String) {
        viewModelScope.launch {
            val desktopPath = systemRepo.getDesktopDir().absolutePath
            val ok = systemRepo.createFolder(desktopPath, name)
            _fileStatusMessage.value = if (ok) "Created folder '$name' on Desktop" else "Could not create folder"
            if (ok) {
                refreshDesktopFiles()
                if (_currentDirectory.value == desktopPath) loadDirectory(desktopPath)
            }
        }
    }

    fun createNewTextFileOnDesktop(name: String) {
        viewModelScope.launch {
            val desktopPath = systemRepo.getDesktopDir().absolutePath
            val created = systemRepo.createTextFile(desktopPath, name)
            _fileStatusMessage.value = if (created != null) "Created '${created.name}' on Desktop" else "Could not create file"
            if (created != null) {
                refreshDesktopFiles()
                openFileItem(
                    FileItemNode(
                        name = created.name,
                        path = created.absolutePath,
                        isDirectory = false,
                        sizeBytes = 0L,
                        lastModified = created.lastModified(),
                        extension = created.extension.lowercase(),
                        category = FileMimeCategory.TEXT
                    )
                )
            }
        }
    }

    fun openDesktopFileOrFolder(path: String) {
        val file = File(path)
        if (!file.exists()) {
            _fileStatusMessage.value = "Target no longer exists: ${file.name}"
            return
        }
        if (file.isDirectory) {
            loadDirectory(file.absolutePath)
            openAppWindow(DesktopAppType.FILE_EXPLORER)
            return
        }
        val ext = file.extension.lowercase()
        val cat = when (ext) {
            "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic" -> FileMimeCategory.IMAGE
            "mp4", "mkv", "avi", "mov", "webm", "3gp" -> FileMimeCategory.VIDEO
            "mp3", "wav", "ogg", "m4a", "flac", "aac" -> FileMimeCategory.AUDIO
            "txt", "md", "log", "json", "xml", "csv", "kt", "java", "py", "js", "html", "css" -> FileMimeCategory.TEXT
            "apk" -> FileMimeCategory.APK
            "zip", "rar", "7z", "tar", "gz" -> FileMimeCategory.ARCHIVE
            else -> FileMimeCategory.OTHER
        }
        openFileItem(
            FileItemNode(
                name = file.name,
                path = file.absolutePath,
                isDirectory = false,
                sizeBytes = file.length(),
                lastModified = file.lastModified(),
                extension = ext,
                category = cat
            )
        )
    }

    fun copyPathToClipboard(path: String) {
        copyPathsToClipboard(listOf(path))
    }

    fun cutPathToClipboard(path: String) {
        cutPathsToClipboard(listOf(path))
    }

    fun renamePath(path: String, newName: String) {
        viewModelScope.launch {
            val oldFile = File(path)
            val ok = systemRepo.renameFileOrFolder(path, newName)
            _fileStatusMessage.value = if (ok) "Renamed to '$newName'" else "Rename failed"
            if (ok) {
                val newPath = File(oldFile.parentFile, newName.trim()).absolutePath
                val updatedPins = preferences.value.pinnedDesktopFiles.map {
                    if (it.path == path) it.copy(label = newName.trim(), path = newPath) else it
                }
                prefsRepo.savePinnedDesktopFiles(updatedPins)
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
            }
        }
    }

    fun deletePathToRecycleBin(path: String) {
        if (!preferences.value.groupPolicy.allowFileDelete) {
            pushNotification("Local Group Policy", "Delete Blocked", "File deletion is disabled in gpedit.msc.", NotificationSeverity.SECURITY, DesktopAppType.GROUP_POLICY)
            return
        }
        viewModelScope.launch {
            val fileName = File(path).name
            val ok = systemRepo.moveToRecycleBin(path)
            _fileStatusMessage.value = if (ok) "Moved '$fileName' to Recycle Bin" else "Delete failed"
            if (ok) {
                soundEngine.play(Win11SoundKind.RECYCLE, preferences.value.enableWin11Sounds)
                val updatedPins = preferences.value.pinnedDesktopFiles.filterNot { it.path == path }
                prefsRepo.savePinnedDesktopFiles(updatedPins)
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
                refreshRecycleBin()
            }
        }
    }

    fun renamePinnedDesktopShortcut(shortcutId: String, newLabel: String) {
        val clean = newLabel.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val updated = preferences.value.pinnedDesktopFiles.map {
                if (it.id == shortcutId) it.copy(label = clean) else it
            }
            prefsRepo.savePinnedDesktopFiles(updated)
        }
    }

    fun reorderDesktopShortcuts(draggedId: String, targetId: String, currentIds: List<String>) {
        if (draggedId == targetId) return
        val mutable = currentIds.toMutableList()
        val fromIdx = mutable.indexOf(draggedId)
        val toIdx = mutable.indexOf(targetId)
        if (fromIdx == -1 || toIdx == -1) return
        val item = mutable.removeAt(fromIdx)
        mutable.add(toIdx, item)
        viewModelScope.launch {
            prefsRepo.saveDesktopIconOrder(mutable)
        }
    }

    fun setAutoArrangeDesktopIcons(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setAutoArrangeDesktopIcons(enabled)
        if (enabled) {
            prefsRepo.saveDesktopIconGridPositions(emptyMap())
        }
    }

    fun setAlignDesktopIconsToGrid(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setAlignDesktopIconsToGrid(enabled)
    }

    fun placeDesktopIconAtSlot(
        shortcutId: String,
        targetCol: Int,
        targetRow: Int,
        currentResolvedSlots: Map<String, DesktopGridSlot>
    ) {
        val next = currentResolvedSlots.toMutableMap()
        val oldSlot = next[shortcutId]
        val destSlot = DesktopGridSlot(targetCol.coerceAtLeast(0), targetRow.coerceAtLeast(0))
        val occupant = next.entries.firstOrNull { it.key != shortcutId && it.value == destSlot }?.key
        next[shortcutId] = destSlot
        if (occupant != null && oldSlot != null) {
            next[occupant] = oldSlot
        }
        viewModelScope.launch {
            prefsRepo.setAutoArrangeDesktopIcons(false)
            prefsRepo.saveDesktopIconGridPositions(next)
        }
    }

    fun swapDesktopIconSlots(
        draggedId: String,
        targetId: String,
        currentResolvedSlots: Map<String, DesktopGridSlot>
    ) {
        if (draggedId == targetId) return
        val next = currentResolvedSlots.toMutableMap()
        val a = next[draggedId]
        val b = next[targetId]
        if (a != null && b != null) {
            next[draggedId] = b
            next[targetId] = a
            viewModelScope.launch {
                prefsRepo.setAutoArrangeDesktopIcons(false)
                prefsRepo.saveDesktopIconGridPositions(next)
            }
        }
    }

    fun getCapturedPhotosDir(): File {
        val extPictures = File(systemRepo.getPrimaryStorageRoot(), "Pictures/DeskDroid")
        if (extPictures.exists() || extPictures.mkdirs()) return extPictures
        val fallback = File(systemRepo.getWorkspaceFallbackRoot(), "Photos")
        fallback.mkdirs()
        return fallback
    }

    // Multi-Tab Notepad
    fun openFileInNotepad(path: String) {
        hasUserEditedNotepad = true
        val existing = _notepadTabs.value.firstOrNull { it.filePath == path }
        if (existing != null) {
            _activeNotepadTabId.value = existing.id
            _notepadContent.value = existing.content
            _notepadFilePath.value = existing.filePath
            scheduleSaveNotepadTabs(debounce = false)
            openAppWindow(DesktopAppType.NOTEPAD, payload = path, customTitle = existing.title)
            return
        }
        viewModelScope.launch {
            systemRepo.readTextFile(path).onSuccess { text ->
                val f = File(path)
                val tab = NotepadTabItem(
                    id = UUID.randomUUID().toString(),
                    title = f.name,
                    filePath = path,
                    content = text,
                    isDirty = false
                )
                _notepadTabs.update { it + tab }
                _activeNotepadTabId.value = tab.id
                _notepadContent.value = text
                _notepadFilePath.value = path
                scheduleSaveNotepadTabs(debounce = false)
                openAppWindow(DesktopAppType.NOTEPAD, payload = path, customTitle = f.name)
            }.onFailure {
                _fileStatusMessage.value = "Could not open text file: ${it.message}"
            }
        }
    }

    fun addNotepadTab() {
        hasUserEditedNotepad = true
        val idx = _notepadTabs.value.size + 1
        val tab = NotepadTabItem(
            id = UUID.randomUUID().toString(),
            title = "Untitled $idx",
            filePath = "",
            content = "",
            isDirty = false
        )
        _notepadTabs.update { it + tab }
        _activeNotepadTabId.value = tab.id
        _notepadContent.value = ""
        _notepadFilePath.value = ""
        scheduleSaveNotepadTabs(debounce = false)
    }

    fun selectNotepadTab(tabId: String) {
        hasUserEditedNotepad = true
        val tab = _notepadTabs.value.firstOrNull { it.id == tabId } ?: return
        _activeNotepadTabId.value = tabId
        _notepadContent.value = tab.content
        _notepadFilePath.value = tab.filePath
        scheduleSaveNotepadTabs(debounce = false)
    }

    fun closeNotepadTab(tabId: String) {
        hasUserEditedNotepad = true
        val current = _notepadTabs.value
        if (current.size <= 1) {
            val reset = NotepadTabItem(
                id = UUID.randomUUID().toString(),
                title = "Untitled 1",
                filePath = "",
                content = "",
                isDirty = false
            )
            _notepadTabs.value = listOf(reset)
            _activeNotepadTabId.value = reset.id
            _notepadContent.value = ""
            _notepadFilePath.value = ""
            scheduleSaveNotepadTabs(debounce = false)
            return
        }
        val filtered = current.filterNot { it.id == tabId }
        _notepadTabs.value = filtered
        if (_activeNotepadTabId.value == tabId) {
            val next = filtered.last()
            _activeNotepadTabId.value = next.id
            _notepadContent.value = next.content
            _notepadFilePath.value = next.filePath
        }
        scheduleSaveNotepadTabs(debounce = false)
    }

    fun updateNotepadText(text: String) {
        hasUserEditedNotepad = true
        _notepadContent.value = text
        val activeId = _activeNotepadTabId.value
        _notepadTabs.update { list ->
            list.map { tab ->
                if (tab.id == activeId) tab.copy(content = text, isDirty = true) else tab
            }
        }
        scheduleSaveNotepadTabs(debounce = true)
    }

    fun createNewNote() {
        addNotepadTab()
    }

    fun saveCurrentNote(customFileName: String? = null) {
        hasUserEditedNotepad = true
        viewModelScope.launch {
            val activeId = _activeNotepadTabId.value
            val activeTab = _notepadTabs.value.firstOrNull { it.id == activeId }
            val contentToSave = activeTab?.content ?: _notepadContent.value
            val existingPath = activeTab?.filePath ?: _notepadFilePath.value
            val targetPath = when {
                !customFileName.isNullOrBlank() -> {
                    val notesDir = File(systemRepo.getPrimaryStorageRoot(), "Documents")
                    val targetDir = if (notesDir.exists() || notesDir.mkdirs()) notesDir else systemRepo.getWorkspaceFallbackRoot()
                    val clean = if (customFileName.contains(".")) customFileName else "$customFileName.txt"
                    File(targetDir, clean).absolutePath
                }
                existingPath.isNotBlank() -> existingPath
                else -> {
                    val notesDir = File(systemRepo.getWorkspaceFallbackRoot(), "Notes")
                    notesDir.mkdirs()
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    File(notesDir, "Note_$stamp.txt").absolutePath
                }
            }
            systemRepo.writeTextFile(targetPath, contentToSave).onSuccess { savedPath ->
                val savedName = File(savedPath).name
                _notepadFilePath.value = savedPath
                _notepadTabs.update { list ->
                    list.map { tab ->
                        if (tab.id == activeId) {
                            tab.copy(title = savedName, filePath = savedPath, isDirty = false)
                        } else tab
                    }
                }
                prefsRepo.saveNotepad(contentToSave, savedPath)
                prefsRepo.saveNotepadTabs(_notepadTabs.value, _activeNotepadTabId.value)
                _fileStatusMessage.value = "Saved: $savedName"
                if (_currentDirectory.value == File(savedPath).parent) {
                    loadDirectory(_currentDirectory.value)
                }
            }.onFailure {
                prefsRepo.saveNotepad(contentToSave, existingPath)
                prefsRepo.saveNotepadTabs(_notepadTabs.value, _activeNotepadTabId.value)
                _fileStatusMessage.value = "Saved in internal workspace"
            }
        }
    }

    // DeskCode Editor
    fun refreshCodeWorkspaceTree(dirPath: String = _codeWorkspaceRoot.value) {
        _codeWorkspaceRoot.value = dirPath
        viewModelScope.launch {
            _codeWorkspaceFiles.value = systemRepo.listDirectory(dirPath)
        }
    }

    fun openFileInCodeEditor(path: String) {
        hasUserEditedCode = true
        val f = File(path)
        if (f.isDirectory) {
            refreshCodeWorkspaceTree(f.absolutePath)
            openAppWindow(DesktopAppType.CODE_EDITOR)
            return
        }
        val existing = _codeEditorTabs.value.firstOrNull { it.filePath == path }
        if (existing != null) {
            _activeCodeTabId.value = existing.id
            scheduleSaveCodeTabs(debounce = false)
            f.parent?.let { refreshCodeWorkspaceTree(it) }
            openAppWindow(DesktopAppType.CODE_EDITOR, payload = path, customTitle = existing.title)
            return
        }
        viewModelScope.launch {
            systemRepo.readTextFile(path).onSuccess { text ->
                val lang = inferCodeLanguage(f.extension.lowercase())
                val tab = CodeEditorTabItem(
                    id = UUID.randomUUID().toString(),
                    title = f.name,
                    filePath = f.absolutePath,
                    content = text,
                    language = lang,
                    isDirty = false
                )
                _codeEditorTabs.update { it + tab }
                _activeCodeTabId.value = tab.id
                scheduleSaveCodeTabs(debounce = false)
                f.parent?.let { refreshCodeWorkspaceTree(it) }
                openAppWindow(DesktopAppType.CODE_EDITOR, payload = path, customTitle = f.name)
            }.onFailure {
                _fileStatusMessage.value = "Could not open file in DeskCode: ${it.message}"
            }
        }
    }

    fun addNewCodeTab(fileName: String = "script_${_codeEditorTabs.value.size + 1}.py") {
        hasUserEditedCode = true
        val ext = fileName.substringAfterLast('.', "txt").lowercase()
        val tab = CodeEditorTabItem(
            id = UUID.randomUUID().toString(),
            title = fileName,
            filePath = "",
            content = "",
            language = inferCodeLanguage(ext),
            isDirty = false
        )
        _codeEditorTabs.update { it + tab }
        _activeCodeTabId.value = tab.id
        scheduleSaveCodeTabs(debounce = false)
    }

    fun selectCodeTab(tabId: String) {
        hasUserEditedCode = true
        _activeCodeTabId.value = tabId
        scheduleSaveCodeTabs(debounce = false)
    }

    fun closeCodeTab(tabId: String) {
        hasUserEditedCode = true
        val current = _codeEditorTabs.value
        if (current.size <= 1) {
            val reset = CodeEditorTabItem(
                id = UUID.randomUUID().toString(),
                title = "scratch.py",
                filePath = "",
                content = "",
                language = "python",
                isDirty = false
            )
            _codeEditorTabs.value = listOf(reset)
            _activeCodeTabId.value = reset.id
            scheduleSaveCodeTabs(debounce = false)
            return
        }
        val filtered = current.filterNot { it.id == tabId }
        _codeEditorTabs.value = filtered
        if (_activeCodeTabId.value == tabId) {
            _activeCodeTabId.value = filtered.last().id
        }
        scheduleSaveCodeTabs(debounce = false)
    }

    fun updateCodeTabContent(tabId: String, content: String) {
        hasUserEditedCode = true
        _codeEditorTabs.update { list ->
            list.map { if (it.id == tabId) it.copy(content = content, isDirty = true) else it }
        }
        scheduleSaveCodeTabs(debounce = true)
    }

    fun saveCodeTab(tabId: String, customFileName: String? = null) {
        hasUserEditedCode = true
        val tab = _codeEditorTabs.value.firstOrNull { it.id == tabId } ?: return
        viewModelScope.launch {
            val targetPath = when {
                !customFileName.isNullOrBlank() -> File(_codeWorkspaceRoot.value, customFileName.trim()).absolutePath
                tab.filePath.isNotBlank() -> tab.filePath
                else -> File(_codeWorkspaceRoot.value, tab.title.ifBlank { "script.py" }).absolutePath
            }
            systemRepo.writeTextFile(targetPath, tab.content).onSuccess { savedPath ->
                val f = File(savedPath)
                _codeEditorTabs.update { list ->
                    list.map {
                        if (it.id == tabId) {
                            it.copy(
                                title = f.name,
                                filePath = savedPath,
                                language = inferCodeLanguage(f.extension.lowercase()),
                                isDirty = false
                            )
                        } else it
                    }
                }
                prefsRepo.saveCodeEditorTabs(_codeEditorTabs.value, _activeCodeTabId.value)
                _fileStatusMessage.value = "Saved ${f.name}"
                refreshCodeWorkspaceTree(_codeWorkspaceRoot.value)
                if (_currentDirectory.value == f.parent) loadDirectory(_currentDirectory.value)
            }.onFailure { err ->
                prefsRepo.saveCodeEditorTabs(_codeEditorTabs.value, _activeCodeTabId.value)
                _fileStatusMessage.value = "Save failed: ${err.message}"
            }
        }
    }

    fun runCodeTabInTerminal(tabId: String) {
        val tab = _codeEditorTabs.value.firstOrNull { it.id == tabId } ?: return
        viewModelScope.launch {
            val filePath = if (tab.filePath.isNotBlank() && !tab.isDirty) {
                tab.filePath
            } else {
                val fallbackPath = tab.filePath.ifBlank { File(_codeWorkspaceRoot.value, tab.title.ifBlank { "script.py" }).absolutePath }
                systemRepo.writeTextFile(fallbackPath, tab.content).getOrElse { fallbackPath }
            }
            val file = File(filePath)
            _codeEditorTabs.update { list ->
                list.map { if (it.id == tabId) it.copy(title = file.name, filePath = file.absolutePath, isDirty = false) else it }
            }
            val cmd = when (file.extension.lowercase()) {
                "py" -> "python \"${file.name}\""
                "js" -> "node \"${file.name}\""
                "sh" -> "bash \"${file.name}\""
                else -> "cat \"${file.name}\""
            }
            openFolderInTerminal(file.parent ?: _codeWorkspaceRoot.value, cmd)
        }
    }

    fun openFolderInTerminal(dirPath: String, commandToRun: String? = null) {
        openAppWindow(DesktopAppType.TERMINAL)
        viewModelScope.launch {
            terminalEngine.initializeBootstrapIfNeeded()
            var waitCount = 0
            while (terminalUiState.value.bootstrapStatus != com.example.model.TerminalBootstrapStatus.READY && waitCount < 40) {
                delay(100L)
                waitCount++
            }
            terminalEngine.openNewTab(TerminalProfile.TERMUX_BASH, initialDirPath = dirPath)
            if (!commandToRun.isNullOrBlank()) {
                submitTerminalInput(commandToRun)
            }
        }
    }

    private fun inferCodeLanguage(ext: String): String = when (ext) {
        "kt", "kts" -> "kotlin"
        "java" -> "java"
        "py" -> "python"
        "js", "ts" -> "javascript"
        "html", "htm" -> "html"
        "css" -> "css"
        "json" -> "json"
        "xml" -> "xml"
        "md" -> "markdown"
        "sh", "bash" -> "bash"
        else -> "text"
    }

    // Sticky Notes
    fun addStickyNote(
        title: String = "Quick Note",
        content: String = "",
        color: StickyNoteColor = StickyNoteColor.YELLOW
    ) = viewModelScope.launch {
        val note = StickyNoteItem(
            id = UUID.randomUUID().toString(),
            title = title.ifBlank { "Quick Note" },
            content = content,
            color = color,
            isPinnedToDesktop = false,
            updatedAt = System.currentTimeMillis()
        )
        prefsRepo.saveStickyNotes(listOf(note) + preferences.value.stickyNotes)
    }

    fun updateStickyNote(note: StickyNoteItem) = viewModelScope.launch {
        val updated = preferences.value.stickyNotes.map {
            if (it.id == note.id) note.copy(updatedAt = System.currentTimeMillis()) else it
        }
        prefsRepo.saveStickyNotes(updated)
    }

    fun deleteStickyNote(noteId: String) = viewModelScope.launch {
        prefsRepo.saveStickyNotes(preferences.value.stickyNotes.filterNot { it.id == noteId })
    }

    fun togglePinStickyNote(noteId: String) = viewModelScope.launch {
        val updated = preferences.value.stickyNotes.map {
            if (it.id == noteId) it.copy(isPinnedToDesktop = !it.isPinnedToDesktop, updatedAt = System.currentTimeMillis()) else it
        }
        prefsRepo.saveStickyNotes(updated)
    }

    // Focus Sessions Tasks
    fun addFocusTask(title: String) = viewModelScope.launch {
        val clean = title.trim()
        if (clean.isEmpty()) return@launch
        val item = FocusTaskItem(id = UUID.randomUUID().toString(), title = clean, isDone = false)
        prefsRepo.saveFocusTasks(preferences.value.focusTasks + item)
    }

    fun toggleFocusTask(id: String) = viewModelScope.launch {
        val updated = preferences.value.focusTasks.map {
            if (it.id == id) it.copy(isDone = !it.isDone) else it
        }
        prefsRepo.saveFocusTasks(updated)
    }

    fun deleteFocusTask(id: String) = viewModelScope.launch {
        prefsRepo.saveFocusTasks(preferences.value.focusTasks.filterNot { it.id == id })
    }

    fun recordFocusSessionCompleted() = viewModelScope.launch {
        val next = preferences.value.focusCompletedToday + 1
        prefsRepo.setFocusCompletedToday(next)
        pushNotification(
            appTitle = "Clock Focus",
            title = "Focus Session Complete",
            body = "Completed $next focus session(s) today. Take a quick break!",
            severity = NotificationSeverity.SUCCESS,
            targetApp = DesktopAppType.CLOCK
        )
    }

    // Settings
    fun setTrackpadSide(side: TrackpadSide) = viewModelScope.launch { prefsRepo.setTrackpadSide(side) }
    fun setTrackpadSensitivity(value: Float) = viewModelScope.launch { prefsRepo.setTrackpadSensitivity(value) }
    fun setFloatingMouseScale(scale: Float) = viewModelScope.launch { prefsRepo.setFloatingMouseScale(scale) }
    fun setFloatingMousePosition(xFraction: Float, yFraction: Float) = viewModelScope.launch {
        prefsRepo.setFloatingMousePosition(xFraction, yFraction)
    }
    fun setFloatingMouseLocked(locked: Boolean) = viewModelScope.launch { prefsRepo.setFloatingMouseLocked(locked) }
    fun toggleFloatingMouseLocked() = viewModelScope.launch {
        prefsRepo.setFloatingMouseLocked(!preferences.value.isFloatingMouseLocked)
    }
    fun setFloatingMouseVisible(visible: Boolean) = viewModelScope.launch {
        prefsRepo.setFloatingMouseVisible(visible)
    }
    fun toggleFloatingMouseVisible() = viewModelScope.launch {
        val next = !preferences.value.isFloatingMouseVisible
        _isTrackpadVisible.value = next
        prefsRepo.setFloatingMouseVisible(next)
    }
    fun resetFloatingMousePosition() = viewModelScope.launch {
        prefsRepo.setFloatingMousePosition(0.96f, 0.92f)
    }
    fun enterMouseRepositionMode() {
        val settingsWin = _windows.value.firstOrNull { it.appType == DesktopAppType.SETTINGS && !it.isMinimized }
        if (settingsWin != null) {
            settingsWindowIdHiddenForReposition = settingsWin.id
            toggleMinimizeWindow(settingsWin.id)
        }
        _isMouseRepositionMode.value = true
    }
    fun exitMouseRepositionMode() {
        _isMouseRepositionMode.value = false
        val winId = settingsWindowIdHiddenForReposition
        settingsWindowIdHiddenForReposition = null
        if (winId != null && _windows.value.any { it.id == winId }) {
            focusWindow(winId)
        }
    }
    fun setScrollInactiveWindows(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setScrollInactiveWindows(enabled)
    }
    fun setSwapMouseButtons(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setSwapMouseButtons(enabled)
    }
    fun setEnhancePointerPrecision(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setEnhancePointerPrecision(enabled)
    }
    fun setStrictMouseOnlyMode(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setStrictMouseOnlyMode(enabled)
    }
    fun setSnapCursorToDefaultButton(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setSnapCursorToDefaultButton(enabled)
    }
    fun setShowPointerTrails(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setShowPointerTrails(enabled)
    }
    fun setOrientationPreference(pref: OrientationPreference) = viewModelScope.launch { prefsRepo.setOrientationPreference(pref) }
    fun setWallpaperVariant(variant: Int) {
        if (!preferences.value.groupPolicy.allowTaskbarCustomization) {
            pushNotification("Local Group Policy", "Personalization Blocked", "Wallpaper & taskbar customization is restricted in gpedit.msc.", NotificationSeverity.SECURITY, DesktopAppType.GROUP_POLICY)
            return
        }
        viewModelScope.launch { prefsRepo.setWallpaperVariant(variant) }
    }
    fun setStrictLockOnStart(enabled: Boolean) = viewModelScope.launch { prefsRepo.setStrictLockOnStart(enabled) }
    fun setInsideOnlyMode(enabled: Boolean) = viewModelScope.launch { prefsRepo.setInsideOnlyMode(enabled) }
    fun setRequireMandatoryLockGate(enabled: Boolean) = viewModelScope.launch { prefsRepo.setRequireMandatoryLockGate(enabled) }
    fun setNightLightEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setNightLightEnabled(enabled) }
    fun setIconSize(size: DesktopIconSize) = viewModelScope.launch { prefsRepo.setIconSize(size) }
    fun setPcUserName(name: String) = viewModelScope.launch { prefsRepo.setPcUserName(name) }
    fun setShutdownPin(pin: String) = viewModelScope.launch { prefsRepo.setShutdownPin(pin) }
    fun setShowBatteryPercentage(enabled: Boolean) = viewModelScope.launch { prefsRepo.setShowBatteryPercentage(enabled) }
    fun setTaskbarLeftAligned(enabled: Boolean) {
        if (!preferences.value.groupPolicy.allowTaskbarCustomization) {
            pushNotification("Local Group Policy", "Taskbar Locked", "Taskbar alignment is disabled in gpedit.msc.", NotificationSeverity.SECURITY, DesktopAppType.GROUP_POLICY)
            return
        }
        viewModelScope.launch { prefsRepo.setTaskbarLeftAligned(enabled) }
    }
    fun setShowQuickShortcutBar(enabled: Boolean) {
        if (!preferences.value.groupPolicy.allowTaskbarCustomization) {
            pushNotification("Local Group Policy", "Taskbar Locked", "Shortcut bar toggle is disabled in gpedit.msc.", NotificationSeverity.SECURITY, DesktopAppType.GROUP_POLICY)
            return
        }
        viewModelScope.launch { prefsRepo.setShowQuickShortcutBar(enabled) }
    }
    fun setEnableWin11Sounds(enabled: Boolean) = viewModelScope.launch { prefsRepo.setEnableWin11Sounds(enabled) }
    fun setAccentPreset(preset: Win11AccentPreset) = viewModelScope.launch { prefsRepo.setAccentPreset(preset) }
    fun setWheelScrollLines(lines: Int) = viewModelScope.launch { prefsRepo.setWheelScrollLines(lines) }
    fun setUse24HourClock(enabled: Boolean) = viewModelScope.launch { prefsRepo.setUse24HourClock(enabled) }
    fun setTopEdgeSystemShadeEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setTopEdgeSystemShadeEnabled(enabled) }
    fun setShowWidgetsOnTaskbar(enabled: Boolean) = viewModelScope.launch { prefsRepo.setShowWidgetsOnTaskbar(enabled) }
    fun setShowTaskViewOnTaskbar(enabled: Boolean) = viewModelScope.launch { prefsRepo.setShowTaskViewOnTaskbar(enabled) }
    fun setIsDarkTheme(isDark: Boolean) = viewModelScope.launch { prefsRepo.setIsDarkTheme(isDark) }
    fun setPerAppLaunchOverride(packageName: String, preference: AppRoutePreference) = viewModelScope.launch {
        prefsRepo.setPerAppLaunchOverride(packageName, preference)
    }

    fun openSystemWifiPanel(activity: Activity?) {
        viewModelScope.launch {
            markExternalLaunchInFlight()
            SystemLockController.launchSettingsWithFallback(
                activity = activity,
                context = getApplication(),
                fallbackIntents = SystemLockController.openWifiSettingsIntents()
            )
        }
    }

    fun openSystemBluetoothSettings(activity: Activity?) {
        viewModelScope.launch {
            markExternalLaunchInFlight()
            SystemLockController.launchSettingsWithFallback(
                activity = activity,
                context = getApplication(),
                fallbackIntents = SystemLockController.openBluetoothSettingsIntents()
            )
        }
    }

    // Group Policy & BitLocker Vault & Snipping Tool
    fun updateGroupPolicy(policy: GroupPolicyState) {
        viewModelScope.launch {
            prefsRepo.saveGroupPolicy(policy)
            pushNotification("Group Policy", "Policies Updated", "Local Computer Policy rules applied immediately.", NotificationSeverity.INFO, DesktopAppType.GROUP_POLICY, playSound = false)
        }
    }

    fun resetGroupPolicyDefaults() {
        updateGroupPolicy(GroupPolicyState())
    }

    fun refreshVaultEntries() {
        viewModelScope.launch {
            _vaultEntries.value = systemRepo.listVaultEntries()
        }
    }

    fun setVaultPin(pin: String) {
        viewModelScope.launch {
            val hash = ArchiveAndVaultOperations.hashPinSha256(pin)
            prefsRepo.setVaultPinHash(hash)
            _vaultStatusMessage.value = "Vault PIN updated securely."
        }
    }

    fun lockFileToVault(sourcePath: String, pin: String) {
        val prefs = preferences.value
        if (prefs.groupPolicy.requireVaultPin) {
            if (prefs.vaultPinHash.isEmpty()) {
                _vaultStatusMessage.value = "Configure a Vault PIN first (required by Group Policy)."
                soundEngine.play(Win11SoundKind.ERROR, prefs.enableWin11Sounds)
                return
            }
            if (ArchiveAndVaultOperations.hashPinSha256(pin) != prefs.vaultPinHash) {
                _vaultStatusMessage.value = "Incorrect Vault PIN."
                soundEngine.play(Win11SoundKind.ERROR, prefs.enableWin11Sounds)
                return
            }
        }
        viewModelScope.launch {
            systemRepo.lockFileToVault(sourcePath, pin).onSuccess { entry ->
                _vaultStatusMessage.value = "Encrypted '${entry.originalName}' into BitLocker Vault."
                refreshVaultEntries()
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
                pushNotification("BitLocker Vault", "File Encrypted", "'${entry.originalName}' is now locked with AES-256-GCM.", NotificationSeverity.SECURITY, DesktopAppType.BITLOCKER_VAULT)
            }.onFailure { err ->
                _vaultStatusMessage.value = "Vault lock failed: ${err.message}"
                soundEngine.play(Win11SoundKind.ERROR, prefs.enableWin11Sounds)
            }
        }
    }

    fun unlockVaultEntry(entry: VaultEntry, pin: String) {
        val prefs = preferences.value
        if (prefs.groupPolicy.requireVaultPin && ArchiveAndVaultOperations.hashPinSha256(pin) != prefs.vaultPinHash) {
            _vaultStatusMessage.value = "Wrong PIN — cannot decrypt '${entry.originalName}'."
            soundEngine.play(Win11SoundKind.ERROR, prefs.enableWin11Sounds)
            return
        }
        viewModelScope.launch {
            systemRepo.unlockFileFromVault(entry, pin).onSuccess { restored ->
                _vaultStatusMessage.value = "Decrypted & restored '${restored.name}'."
                refreshVaultEntries()
                refreshDesktopFiles()
                loadDirectory(_currentDirectory.value)
                pushNotification("BitLocker Vault", "File Unlocked", "Restored '${restored.name}' to disk.", NotificationSeverity.SUCCESS, DesktopAppType.FILE_EXPLORER)
            }.onFailure {
                _vaultStatusMessage.value = "Decryption failed — verify your Vault PIN."
                soundEngine.play(Win11SoundKind.ERROR, prefs.enableWin11Sounds)
            }
        }
    }

    fun deleteVaultEntry(entry: VaultEntry) {
        viewModelScope.launch {
            systemRepo.deleteVaultEntry(entry)
            _vaultStatusMessage.value = "Permanently shredded '${entry.originalName}'."
            refreshVaultEntries()
        }
    }

    fun refreshScreenshots() {
        viewModelScope.launch {
            val dir = systemRepo.getScreenshotsDir()
            val shots = dir.listFiles()
                ?.filter { it.isFile && it.extension.lowercase() in setOf("png", "jpg", "jpeg") }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()
            _recentScreenshots.value = shots
            if (_latestScreenshotPath.value == null && shots.isNotEmpty()) {
                _latestScreenshotPath.value = shots.first().absolutePath
            }
        }
    }

    fun captureDesktopScreenshot(activity: Activity?, rootView: View?) {
        viewModelScope.launch {
            val prevCursor = mouseController.isCursorVisible
            mouseController.updateCursorVisibility(false)
            delay(50L)
            val result = ScreenshotCaptureHelper.captureAndSave(
                activity = activity,
                targetView = rootView,
                outputDir = systemRepo.getScreenshotsDir()
            )
            mouseController.updateCursorVisibility(prevCursor)

            result.onSuccess { file ->
                _latestScreenshotPath.value = file.absolutePath
                refreshScreenshots()
                refreshGalleryMedia()
                copyToClipboardAndRecord(file.absolutePath)
                pushNotification(
                    appTitle = "Snipping Tool",
                    title = "Screenshot Saved",
                    body = "Saved ${file.name} to Pictures/Screenshots (path copied).",
                    severity = NotificationSeverity.SUCCESS,
                    targetApp = DesktopAppType.SNIPPING_TOOL
                )
            }.onFailure { err ->
                pushNotification(
                    appTitle = "Snipping Tool",
                    title = "Capture Failed",
                    body = err.message ?: "Unable to capture desktop.",
                    severity = NotificationSeverity.WARNING
                )
            }
        }
    }

    // Clipboard History (Win + V)
    fun recordClipboardText(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val current = preferences.value.clipboardEntries
            val existing = current.firstOrNull { it.text == clean }
            val updated = listOf(
                ClipboardEntry(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    text = clean,
                    timestamp = System.currentTimeMillis(),
                    isPinned = existing?.isPinned ?: false
                )
            ) + current.filterNot { it.text == clean }
            prefsRepo.saveClipboardEntries(updated)
        }
    }

    fun copyToClipboardAndRecord(text: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        runCatching {
            cm?.setPrimaryClip(ClipData.newPlainText("DeskDroid", text))
        }
        recordClipboardText(text)
    }

    fun syncSystemClipboard() {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clipText = runCatching {
            cm.primaryClip?.getItemAt(0)?.coerceToText(getApplication())?.toString()
        }.getOrNull()
        if (!clipText.isNullOrBlank()) {
            recordClipboardText(clipText)
        }
    }

    fun toggleClipboardPin(id: String) = viewModelScope.launch {
        val updated = preferences.value.clipboardEntries.map {
            if (it.id == id) it.copy(isPinned = !it.isPinned) else it
        }
        prefsRepo.saveClipboardEntries(updated)
    }

    fun deleteClipboardEntry(id: String) = viewModelScope.launch {
        prefsRepo.saveClipboardEntries(preferences.value.clipboardEntries.filterNot { it.id == id })
    }

    fun clearUnpinnedClipboard() = viewModelScope.launch {
        prefsRepo.saveClipboardEntries(preferences.value.clipboardEntries.filter { it.isPinned })
    }

    // Clock Alarms
    fun addClockAlarm(hour: Int, minute: Int, label: String) = viewModelScope.launch {
        val updated = preferences.value.clockAlarms + ClockAlarmItem(
            id = UUID.randomUUID().toString(),
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            label = label,
            isEnabled = true
        )
        prefsRepo.saveClockAlarms(updated)
    }

    fun toggleClockAlarm(id: String) = viewModelScope.launch {
        val updated = preferences.value.clockAlarms.map {
            if (it.id == id) it.copy(isEnabled = !it.isEnabled) else it
        }
        prefsRepo.saveClockAlarms(updated)
    }

    fun deleteClockAlarm(id: String) = viewModelScope.launch {
        prefsRepo.saveClockAlarms(preferences.value.clockAlarms.filterNot { it.id == id })
    }

    // Calendar Events
    fun addCalendarEvent(dateKey: String, title: String, timeLabel: String) = viewModelScope.launch {
        val updated = preferences.value.calendarEvents + CalendarEventItem(
            id = UUID.randomUUID().toString(),
            dateKey = dateKey,
            title = title,
            timeLabel = timeLabel
        )
        prefsRepo.saveCalendarEvents(updated)
    }

    fun deleteCalendarEvent(id: String) = viewModelScope.launch {
        prefsRepo.saveCalendarEvents(preferences.value.calendarEvents.filterNot { it.id == id })
    }

    // Windows Terminal (Termux Edition) Controls & DeskDroid Bridge
    fun ensureTerminalBootstrapped(forceReset: Boolean = false) {
        terminalEngine.initializeBootstrapIfNeeded(forceReset)
    }

    fun openTerminalTab(profile: TerminalProfile = TerminalProfile.TERMUX_BASH) {
        terminalEngine.openNewTab(profile)
        soundEngine.play(Win11SoundKind.CLICK, preferences.value.enableWin11Sounds)
    }

    fun selectTerminalTab(tabId: String) {
        terminalEngine.selectTab(tabId)
    }

    fun closeTerminalTab(tabId: String) {
        terminalEngine.closeTab(tabId)
    }

    fun clearTerminalTab() {
        terminalEngine.clearActiveTab()
    }

    fun adjustTerminalFontSize(deltaSp: Float) {
        terminalEngine.adjustFontSize(deltaSp)
    }

    fun toggleTerminalExtraKeysBar() {
        terminalEngine.toggleExtraKeysBar()
    }

    fun toggleTerminalCtrl(doubleTapLock: Boolean = false) {
        terminalEngine.toggleCtrlModifier(doubleTapLock)
    }

    fun toggleTerminalAlt(doubleTapLock: Boolean = false) {
        terminalEngine.toggleAltModifier(doubleTapLock)
    }

    fun consumeTerminalSingleTapModifiers() {
        terminalEngine.consumeSingleTapModifiers()
    }

    fun interruptTerminalProcess() {
        terminalEngine.interruptActiveProcess()
    }

    fun sendTerminalEof() {
        terminalEngine.sendEofToActiveProcess()
    }

    fun autocompleteTerminalInput(current: String): String {
        return terminalEngine.computeTabAutocomplete(current)
    }

    fun clearTerminalAutocomplete() {
        terminalEngine.clearAutocompleteSuggestions()
    }

    fun updateTerminalNanoContent(content: String) {
        terminalEngine.updateNanoContent(content)
    }

    fun saveTerminalNano() {
        terminalEngine.saveNanoEditor()
    }

    fun closeTerminalNano(saveBeforeExit: Boolean = false) {
        terminalEngine.closeNanoEditor(saveBeforeExit)
    }

    fun submitTerminalInput(rawInput: String) {
        terminalEngine.initializeBootstrapIfNeeded()
        terminalEngine.submitInput(
            rawInput = rawInput,
            telemetry = _telemetry.value,
            allowTerminalPolicy = preferences.value.groupPolicy.allowTerminal
        )
    }

    fun runTerminalCommand(rawCommand: String) {
        submitTerminalInput(rawCommand)
    }

    fun toggleTerminalEngineMode() {
        terminalEngine.toggleEngineMode()
    }

    fun installNativeTermuxBootstrap() {
        terminalEngine.triggerNativeBootstrapInstall()
    }

    fun syncTerminalRepositories() {
        terminalEngine.syncRepositoriesNow()
    }

    fun installTerminalPackage(pkgName: String) {
        terminalEngine.installPackageFromUi(pkgName)
    }

    fun removeTerminalPackage(pkgName: String) {
        terminalEngine.removePackageFromUi(pkgName)
    }

    fun upsertTerminalEnvVar(key: String, value: String) {
        terminalEngine.upsertEnvVarFromUi(key, value)
    }

    fun removeTerminalEnvVar(key: String) {
        terminalEngine.removeEnvVarFromUi(key)
    }

    fun upsertTerminalAlias(name: String, command: String) {
        terminalEngine.upsertAliasFromUi(name, command)
    }

    fun removeTerminalAlias(name: String) {
        terminalEngine.removeAliasFromUi(name)
    }

    fun clearTerminalHistory() {
        terminalEngine.clearHistoryFromUi()
    }

    override fun onCleared() {
        super.onCleared()
        if (hasUserEditedTerminal) {
            val state = terminalEngine.uiState.value
            if (state.tabs.isNotEmpty()) {
                kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { prefsRepo.saveTerminalTabs(state.tabs, state.activeTabId) }
                }
            }
        }
        terminalEngine.shutdown()
    }

    private fun executeDeskDroidTerminalBridge(rawLine: String): List<String>? {
        val parts = rawLine.trim().split(" ", limit = 2)
        val verb = parts[0].lowercase()
        val arg = parts.getOrNull(1)?.trim().orEmpty()

        return when (verb) {
            "ver" -> listOf("DeskDroid OS 11 Pro 24H2 [11.0.26100] on ${_telemetry.value.androidVersion}")
            "systeminfo" -> listOf(
                "Host Name:    ${_telemetry.value.deviceModel}",
                "OS Version:   DeskDroid OS 11 Pro 24H2 (${_telemetry.value.androidVersion})",
                "Total Memory: ${_telemetry.value.ramTotalMb} MB (${_telemetry.value.ramUsedMb} MB used)",
                "CPU Load:     ${_telemetry.value.cpuPercent.toInt()}%",
                "Termux Root:  ${terminalEngine.packageManager.prefixDir.absolutePath}"
            )
            "desktop" -> listOf(
                "Active Virtual Desktop: Desktop ${_activeDesktopIndex.value} (${_virtualDesktops.value.size} total)"
            )
            "tasklist" -> if (_windows.value.isEmpty()) {
                listOf("No open desktop windows.")
            } else {
                _windows.value.map { w ->
                    "  [PID ${w.id.take(4)}] ${w.title} (Desktop ${w.desktopIndex}, ${w.snapMode})"
                }
            }
            "battery" -> listOf("${_telemetry.value.batteryPercent}% (${if (_telemetry.value.isCharging) "Charging" else "On Battery"})")
            "free" -> listOf("RAM: ${_telemetry.value.ramUsedMb} MB / ${_telemetry.value.ramTotalMb} MB")
            "df" -> listOf(
                String.format(
                    Locale.US,
                    "Storage Used: %.1f GB / %.1f GB",
                    _telemetry.value.storageUsedGb,
                    _telemetry.value.storageTotalGb
                )
            )
            "ip", "ipconfig" -> listOf("${_telemetry.value.networkLabel} | IPv4 Address: ${_telemetry.value.ipAddress}")
            "apps" -> _installedApps.value.take(25).map { app ->
                "${app.label} -> ${app.packageName}"
            } + "Total indexed apps: ${_installedApps.value.size}"
            "web", "termux-open-url" -> if (arg.isNotBlank()) {
                val target = if (arg.startsWith("http://") || arg.startsWith("https://")) arg else "https://$arg"
                openWebAppInBrowser(target, target)
                listOf(AnsiParser.green("Opened '$target' in Microsoft Edge."))
            } else {
                listOf("Usage: $verb <url>")
            }
            "termux-open" -> if (arg.isNotBlank()) {
                val tabCwd = terminalUiState.value.activeTab?.cwd ?: terminalEngine.packageManager.homeDir.absolutePath
                val resolved = terminalEngine.packageManager.resolveTerminalPath(arg, tabCwd)
                if (resolved.exists()) {
                    openDesktopFileOrFolder(resolved.absolutePath)
                    listOf(AnsiParser.green("Opened '${resolved.name}' inside DeskDroid OS."))
                } else {
                    listOf(AnsiParser.red("termux-open: '${arg}' not found"))
                }
            } else {
                listOf("Usage: termux-open <file_or_folder>")
            }
            "gpedit", "gpedit.msc" -> {
                openAppWindow(DesktopAppType.GROUP_POLICY)
                listOf("Opened Local Group Policy Editor.")
            }
            "open" -> {
                var ok = true
                when (arg.lowercase()) {
                    "browser", "edge" -> openAppWindow(DesktopAppType.BROWSER)
                    "files", "explorer", "thispc" -> openAppWindow(DesktopAppType.FILE_EXPLORER)
                    "recycle" -> openAppWindow(DesktopAppType.RECYCLE_BIN)
                    "taskmgr", "taskmanager" -> openAppWindow(DesktopAppType.TASK_MANAGER)
                    "paint" -> openAppWindow(DesktopAppType.PAINT)
                    "camera" -> openAppWindow(DesktopAppType.CAMERA)
                    "notes", "notepad" -> openAppWindow(DesktopAppType.NOTEPAD)
                    "gallery", "photos", "media" -> {
                        refreshGalleryMedia()
                        openAppWindow(DesktopAppType.GALLERY)
                    }
                    "clock", "alarm", "timer" -> openAppWindow(DesktopAppType.CLOCK)
                    "calendar" -> openAppWindow(DesktopAppType.CALENDAR)
                    "clipboard", "clip" -> openAppWindow(DesktopAppType.CLIPBOARD)
                    "perms", "permissions" -> openAppWindow(DesktopAppType.PERMISSIONS_HUB)
                    "settings" -> openAppWindow(DesktopAppType.SETTINGS)
                    "snip", "screenshot" -> openAppWindow(DesktopAppType.SNIPPING_TOOL)
                    "bitlocker", "vault" -> openAppWindow(DesktopAppType.BITLOCKER_VAULT)
                    "gpedit", "policy" -> openAppWindow(DesktopAppType.GROUP_POLICY)
                    "code", "vscode", "deskcode" -> openAppWindow(DesktopAppType.CODE_EDITOR)
                    "sticky", "stickynotes" -> openAppWindow(DesktopAppType.STICKY_NOTES)
                    else -> ok = false
                }
                if (ok) listOf("Launched $arg.") else listOf(AnsiParser.red("Unknown app '$arg'"))
            }
            "lock" -> {
                lockPcScreen()
                listOf("Workstation locked.")
            }
            "restart" -> {
                restartPcSession()
                listOf("Restarting DeskDroid session...")
            }
            "shutdown" -> {
                openShutdownPrompt()
                listOf("Opened shutdown prompt.")
            }
            else -> null
        }
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes < 1024L) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
            val mb = kb / 1024.0
            if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
            val gb = mb / 1024.0
            return String.format(Locale.US, "%.2f GB", gb)
        }
    }
}
