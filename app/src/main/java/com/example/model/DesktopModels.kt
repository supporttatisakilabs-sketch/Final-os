package com.example.model

import android.graphics.drawable.Drawable

enum class DesktopAppType(val defaultTitle: String) {
    FILE_EXPLORER("File Explorer"),
    RECYCLE_BIN("Recycle Bin"),
    BROWSER("Microsoft Edge"),
    APP_DRAWER("All apps"),
    TASK_MANAGER("Task Manager"),
    PAINT("Paint"),
    NOTEPAD("Notepad"),
    SYSTEM_MONITOR("System Info"),
    PERMISSIONS_HUB("Windows Security"),
    MEDIA_VIEWER("Media Player"),
    GALLERY("Photos & Media"),
    CAMERA("Camera"),
    CALCULATOR("Calculator"),
    CLOCK("Clock"),
    CALENDAR("Calendar"),
    CLIPBOARD("Clipboard"),
    TERMINAL("Windows Terminal"),
    SETTINGS("Settings"),
    SNIPPING_TOOL("Snipping Tool"),
    BITLOCKER_VAULT("BitLocker Vault"),
    GROUP_POLICY("Group Policy"),
    CODE_EDITOR("DeskCode Editor"),
    STICKY_NOTES("Sticky Notes")
}

sealed class AppLaunchResolution {
    data class BuiltInWindow(val appType: DesktopAppType) : AppLaunchResolution()
    data class InOsWebApp(val title: String, val url: String) : AppLaunchResolution()
    data class ExternalNativeApp(val packageName: String) : AppLaunchResolution()
}

enum class MouseCursorShape {
    ARROW,
    HAND,
    IBEAM,
    RESIZE,
    GRAB,
    AUTOSCROLL
}

data class DesktopPinnedItem(
    val id: String,
    val label: String,
    val path: String,
    val isDirectory: Boolean,
    val category: FileMimeCategory = if (isDirectory) FileMimeCategory.FOLDER else FileMimeCategory.OTHER
)

sealed class DragPayload {
    abstract val label: String

    data class FileOrFolder(
        val item: FileItemNode,
        val fromDesktop: Boolean = false
    ) : DragPayload() {
        override val label: String get() = item.name
    }

    data class MultipleFiles(
        val items: List<FileItemNode>,
        val fromDesktop: Boolean = false
    ) : DragPayload() {
        override val label: String get() = "${items.size} items"
    }

    data class PinnedFileShortcut(
        val shortcut: DesktopPinnedItem
    ) : DragPayload() {
        override val label: String get() = shortcut.label
    }

    data class InstalledApp(
        val packageName: String,
        override val label: String
    ) : DragPayload()

    data class BuiltInApp(
        val appType: DesktopAppType,
        override val label: String
    ) : DragPayload()

    data class DesktopIconReorder(
        val shortcutId: String,
        override val label: String
    ) : DragPayload()
}

sealed class RightClickTarget {
    data object DesktopWallpaper : RightClickTarget()
    data class DesktopShortcutItem(
        val id: String,
        val label: String,
        val appType: DesktopAppType? = null,
        val packageName: String? = null,
        val filePath: String? = null,
        val isDirectory: Boolean = false,
        val isRealDesktopFile: Boolean = false,
        val isPinnedFileShortcut: Boolean = false
    ) : RightClickTarget()
    data class FileExplorerItem(
        val item: FileItemNode
    ) : RightClickTarget()
    data class WindowFrame(
        val windowId: String,
        val appType: DesktopAppType,
        val title: String
    ) : RightClickTarget()
    data class TaskbarWindowPill(
        val windowId: String,
        val appType: DesktopAppType,
        val title: String,
        val isMinimized: Boolean
    ) : RightClickTarget()
    data class TextInputBox(
        val id: String,
        val label: String = "Text Field"
    ) : RightClickTarget()
    data object TaskbarArea : RightClickTarget()
    data object StartButton : RightClickTarget()
    data class BrowserPage(
        val windowId: String,
        val title: String
    ) : RightClickTarget()
}

data class ClipboardEntry(
    val id: String,
    val text: String,
    val timestamp: Long,
    val isPinned: Boolean = false
)

data class ClockAlarmItem(
    val id: String,
    val hour: Int,
    val minute: Int,
    val label: String,
    val isEnabled: Boolean = true
)

data class CalendarEventItem(
    val id: String,
    val dateKey: String,
    val title: String,
    val timeLabel: String
)

data class GalleryMediaItem(
    val path: String,
    val name: String,
    val category: FileMimeCategory,
    val sizeBytes: Long,
    val lastModified: Long
)

enum class WindowSnapMode {
    FLOATING,
    MAXIMIZED,
    SNAP_LEFT,
    SNAP_RIGHT,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT
}

enum class DesktopSessionPhase {
    BOOTING,
    OOBE_SETUP,
    SIGN_IN,
    DESKTOP
}

fun computeShouldShowBootLockGate(
    requireMandatoryLockGate: Boolean,
    isDefaultLauncher: Boolean,
    isInLockTaskMode: Boolean,
    isShuttingDown: Boolean,
    isShutdownInProgress: Boolean,
    sessionPhase: DesktopSessionPhase
): Boolean {
    return requireMandatoryLockGate &&
        (!isDefaultLauncher || !isInLockTaskMode) &&
        !isShuttingDown &&
        !isShutdownInProgress &&
        sessionPhase != DesktopSessionPhase.BOOTING &&
        sessionPhase != DesktopSessionPhase.OOBE_SETUP
}

fun isDesktopMouseActive(
    isFloatingMouseVisible: Boolean,
    sessionPhase: DesktopSessionPhase,
    shouldShowBootLockGate: Boolean,
    isShuttingDown: Boolean,
    isShutdownInProgress: Boolean
): Boolean {
    return isFloatingMouseVisible &&
        sessionPhase == DesktopSessionPhase.DESKTOP &&
        !shouldShowBootLockGate &&
        !isShuttingDown &&
        !isShutdownInProgress
}

enum class ShutdownExitMode {
    SWITCH_HOME_SETTINGS,
    QUICK_EXIT_TO_STOCK_HOME,
    DIRECT_EXIT
}

enum class DesktopIconSize(val label: String, val iconDp: Int, val cellDp: Int) {
    SMALL("Small icons", 34, 72),
    MEDIUM("Medium icons", 42, 84),
    LARGE("Large icons", 52, 98)
}

enum class DesktopSortMode(val label: String) {
    NAME("Name"),
    TYPE("Item type")
}

data class DesktopGridSlot(
    val col: Int,
    val row: Int
)

enum class StickyNoteColor(val label: String, val darkBgHex: Long, val lightBgHex: Long, val accentHex: Long) {
    YELLOW("Sunburst", 0xFF3E351B, 0xFFFFF4B8, 0xFFF59E0B),
    CYAN("Sky Mica", 0xFF1A3344, 0xFFD9F2FF, 0xFF0EA5E9),
    ROSE("Rose Quartz", 0xFF42212C, 0xFFFFE0EA, 0xFFF43F5E),
    MINT("Fresh Mint", 0xFF1B3A2C, 0xFFD8F7E3, 0xFF10B981)
}

data class StickyNoteItem(
    val id: String,
    val title: String,
    val content: String,
    val color: StickyNoteColor = StickyNoteColor.YELLOW,
    val isPinnedToDesktop: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

data class FocusTaskItem(
    val id: String,
    val title: String,
    val isDone: Boolean = false
)

data class NotepadTabItem(
    val id: String,
    val title: String,
    val filePath: String = "",
    val content: String = "",
    val isDirty: Boolean = false
)

data class CodeEditorTabItem(
    val id: String,
    val title: String,
    val filePath: String,
    val content: String,
    val language: String,
    val isDirty: Boolean = false
)

enum class ExplorerSortField(val label: String) {
    NAME("Name"),
    DATE_MODIFIED("Date modified"),
    TYPE("Type"),
    SIZE("Size")
}

enum class ExplorerViewMode(val label: String) {
    DETAILS("Details"),
    TILES("Tiles"),
    LARGE_ICONS("Large icons")
}

data class DesktopWindow(
    val id: String,
    val appType: DesktopAppType,
    val title: String = appType.defaultTitle,
    val xDp: Float = 24f,
    val yDp: Float = 24f,
    val widthDp: Float = 520f,
    val heightDp: Float = 380f,
    val isMinimized: Boolean = false,
    val snapMode: WindowSnapMode = WindowSnapMode.FLOATING,
    val zIndex: Int = 1,
    val payload: String? = null,
    val desktopIndex: Int = 1
) {
    val isMaximized: Boolean get() = snapMode == WindowSnapMode.MAXIMIZED
}

fun filterWindowsForDesktop(
    windows: List<DesktopWindow>,
    activeDesktopIndex: Int
): List<DesktopWindow> = windows.filter { it.desktopIndex == 0 || it.desktopIndex == activeDesktopIndex }

data class BrowserTab(
    val id: String,
    val title: String,
    val url: String,
    val isDesktopMode: Boolean = true
)

data class WebAppShortcut(
    val id: String,
    val name: String,
    val url: String,
    val category: String
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val icon: Drawable? = null
)

enum class FileMimeCategory {
    FOLDER,
    IMAGE,
    VIDEO,
    AUDIO,
    TEXT,
    APK,
    ARCHIVE,
    OTHER
}

data class FileItemNode(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val extension: String,
    val category: FileMimeCategory,
    val childCount: Int = 0
)

data class RecycleBinEntry(
    val id: String,
    val name: String,
    val originalPath: String,
    val binPath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val deletedAt: Long
)

data class TelemetrySample(
    val cpuPercent: Float,
    val ramPercent: Float
)

enum class PermissionActionType {
    RUNTIME_PERMISSION,
    ALL_FILES_ACCESS,
    WRITE_SETTINGS,
    DEFAULT_LAUNCHER,
    SCREEN_PINNING_LOCK,
    NOTIFICATION_LISTENER,
    ACCESSIBILITY_SHADE,
    DEVICE_OWNER_GUIDE
}

data class PermissionStatusItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val isGranted: Boolean,
    val isCritical: Boolean,
    val actionType: PermissionActionType,
    val manifestPermissions: List<String> = emptyList()
)

data class SystemTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val cpuPercent: Float = 18f,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val networkLabel: String = "Offline",
    val isWifiConnected: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val ipAddress: String = "0.0.0.0",
    val androidVersion: String = "",
    val deviceModel: String = "",
    val isDefaultLauncher: Boolean = false,
    val isInLockTaskMode: Boolean = false,
    val isDeviceOwner: Boolean = false,
    val isNotificationListenerEnabled: Boolean = false,
    val isAccessibilityServiceEnabled: Boolean = false
)

enum class Win11AccentPreset(
    val label: String,
    val primaryHex: Long,
    val lightHex: Long
) {
    BLUE("Windows Blue", 0xFF0078D4, 0xFF60CDFF),
    TEAL("Ocean Teal", 0xFF038387, 0xFF4CC2FF),
    EMERALD("Emerald Mint", 0xFF10893E, 0xFF6CCB5F),
    VIOLET("Royal Violet", 0xFF8764B8, 0xFFC299FF),
    AMBER("Solar Gold", 0xFFD97706, 0xFFFCE100),
    ROSE("Crimson Rose", 0xFFE81123, 0xFFFF99A4)
}

enum class AppRoutePreference(val label: String) {
    AUTO("Auto (Smart)"),
    IN_OS("Inside OS"),
    EXTERNAL("Android Native")
}

enum class TrackpadSide(val label: String) {
    RIGHT("Right Side"),
    LEFT("Left Side")
}

enum class OrientationPreference(val label: String) {
    LANDSCAPE("Landscape PC"),
    PORTRAIT("Portrait"),
    AUTO("Auto Rotate")
}

data class BrowserBookmark(
    val title: String,
    val url: String
)

data class RecentActivityItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val appType: DesktopAppType,
    val payload: String? = null
)

data class DesktopPreferencesState(
    val pinnedPackages: Set<String> = emptySet(),
    val pinnedDesktopFiles: List<DesktopPinnedItem> = emptyList(),
    val desktopIconOrder: List<String> = emptyList(),
    val bookmarks: List<BrowserBookmark> = listOf(
        BrowserBookmark("Google", "https://www.google.com"),
        BrowserBookmark("YouTube", "https://www.youtube.com"),
        BrowserBookmark("WhatsApp Web", "https://web.whatsapp.com"),
        BrowserBookmark("Facebook", "https://www.facebook.com"),
        BrowserBookmark("Wikipedia", "https://en.wikipedia.org"),
        BrowserBookmark("GitHub", "https://github.com")
    ),
    val notepadText: String = "# DeskDroid OS Notes\nWelcome to your Windows 11 Pro workspace on Android.\nWrite notes or open any text file from File Explorer.",
    val notepadPath: String = "",
    val trackpadSide: TrackpadSide = TrackpadSide.RIGHT,
    val trackpadSensitivity: Float = 1.75f,
    val floatingMouseScale: Float = 1.0f,
    val floatingMouseXFraction: Float = 0.96f,
    val floatingMouseYFraction: Float = 0.92f,
    val isFloatingMouseLocked: Boolean = false,
    val isFloatingMouseVisible: Boolean = true,
    val scrollInactiveWindows: Boolean = true,
    val swapMouseButtons: Boolean = false,
    val enhancePointerPrecision: Boolean = true,
    val strictMouseOnlyMode: Boolean = false,
    val snapCursorToDefaultButton: Boolean = true,
    val showPointerTrails: Boolean = false,
    val orientationPreference: OrientationPreference = OrientationPreference.LANDSCAPE,
    val wallpaperVariant: Int = 0,
    val strictLockOnStart: Boolean = true,
    val insideOnlyMode: Boolean = false,
    val requireMandatoryLockGate: Boolean = false,
    val hasCompletedStorageOobe: Boolean = false,
    val nightLightEnabled: Boolean = false,
    val iconSize: DesktopIconSize = DesktopIconSize.MEDIUM,
    val pcUserName: String = "Admin PC",
    val shutdownPin: String = "",
    val clipboardEntries: List<ClipboardEntry> = emptyList(),
    val clockAlarms: List<ClockAlarmItem> = emptyList(),
    val calendarEvents: List<CalendarEventItem> = emptyList(),
    val showBatteryPercentage: Boolean = true,
    val taskbarLeftAligned: Boolean = false,
    val showQuickShortcutBar: Boolean = false,
    val enableWin11Sounds: Boolean = true,
    val groupPolicy: GroupPolicyState = GroupPolicyState(),
    val vaultPinHash: String = "",
    val accentPreset: Win11AccentPreset = Win11AccentPreset.BLUE,
    val wheelScrollLines: Int = 3,
    val use24HourClock: Boolean = false,
    val topEdgeSystemShadeEnabled: Boolean = true,
    val showWidgetsOnTaskbar: Boolean = true,
    val showTaskViewOnTaskbar: Boolean = true,
    val perAppLaunchOverrides: Map<String, AppRoutePreference> = emptyMap(),
    val isDarkTheme: Boolean = true,
    val autoArrangeDesktopIcons: Boolean = false,
    val alignDesktopIconsToGrid: Boolean = true,
    val desktopIconGridPositions: Map<String, DesktopGridSlot> = emptyMap(),
    val stickyNotes: List<StickyNoteItem> = emptyList(),
    val focusTasks: List<FocusTaskItem> = emptyList(),
    val focusCompletedToday: Int = 0,
    val terminalFontSizeSp: Float = 10.5f,
    val explorerViewMode: ExplorerViewMode = ExplorerViewMode.DETAILS,
    val explorerShowHidden: Boolean = false
)

data class VirtualDesktop(
    val index: Int,
    val name: String
)

data class ExplorerTabState(
    val id: String,
    val title: String,
    val path: String,
    val showThisPcHome: Boolean = false,
    val backStack: List<String> = emptyList(),
    val forwardStack: List<String> = emptyList()
)

enum class NotificationSeverity {
    INFO,
    SUCCESS,
    WARNING,
    SECURITY
}

data class OsNotificationItem(
    val id: String,
    val appTitle: String,
    val title: String,
    val body: String,
    val timestamp: Long = System.currentTimeMillis(),
    val severity: NotificationSeverity = NotificationSeverity.INFO,
    val targetApp: DesktopAppType? = null
)

data class GroupPolicyState(
    val allowRunDialog: Boolean = true,
    val allowTerminal: Boolean = true,
    val allowTaskbarCustomization: Boolean = true,
    val requireVaultPin: Boolean = true,
    val allowFileDelete: Boolean = true,
    val allowZipArchive: Boolean = true,
    val allowGlobalFileIndex: Boolean = true
)

data class VaultEntry(
    val id: String,
    val originalName: String,
    val originalPath: String,
    val encryptedBlobPath: String,
    val sizeBytes: Long,
    val lockedAt: Long
)

enum class GlobalSearchKind {
    BUILTIN_APP,
    INSTALLED_APP,
    SETTINGS_SECTION,
    WORKSPACE_FILE
}

data class GlobalSearchHit(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: GlobalSearchKind,
    val appType: DesktopAppType? = null,
    val packageName: String? = null,
    val filePath: String? = null,
    val settingsTabIndex: Int = 0,
    val score: Int = 0
)

sealed class RunCommandResolution {
    data class OpenApp(val appType: DesktopAppType, val settingsTabIndex: Int? = null) : RunCommandResolution()
    data class OpenUrl(val title: String, val url: String) : RunCommandResolution()
    data class OpenPath(val path: String) : RunCommandResolution()
    data class Unknown(val command: String) : RunCommandResolution()
}

fun resolveRunCommand(rawCommand: String): RunCommandResolution {
    val cmd = rawCommand.trim()
    if (cmd.isEmpty()) return RunCommandResolution.Unknown("")
    val lower = cmd.lowercase()
    return when {
        lower in setOf("cmd", "cmd.exe", "wt", "terminal", "powershell", "pwsh") ->
            RunCommandResolution.OpenApp(DesktopAppType.TERMINAL)
        lower in setOf("calc", "calc.exe", "calculator") ->
            RunCommandResolution.OpenApp(DesktopAppType.CALCULATOR)
        lower in setOf("notepad", "notepad.exe", "notes") ->
            RunCommandResolution.OpenApp(DesktopAppType.NOTEPAD)
        lower in setOf("mspaint", "paint", "mspaint.exe") ->
            RunCommandResolution.OpenApp(DesktopAppType.PAINT)
        lower in setOf("explorer", "explorer.exe", "files", "thispc") ->
            RunCommandResolution.OpenApp(DesktopAppType.FILE_EXPLORER)
        lower in setOf("msedge", "edge", "browser", "msedge.exe") ->
            RunCommandResolution.OpenApp(DesktopAppType.BROWSER)
        lower in setOf("gpedit", "gpedit.msc", "policy") ->
            RunCommandResolution.OpenApp(DesktopAppType.GROUP_POLICY)
        lower in setOf("bitlocker", "vault", "bde") ->
            RunCommandResolution.OpenApp(DesktopAppType.BITLOCKER_VAULT)
        lower in setOf("taskmgr", "taskmgr.exe", "taskmanager") ->
            RunCommandResolution.OpenApp(DesktopAppType.TASK_MANAGER)
        lower in setOf("snip", "snippingtool", "snippingtool.exe", "screenshot") ->
            RunCommandResolution.OpenApp(DesktopAppType.SNIPPING_TOOL)
        lower in setOf("clip", "clipbrd", "clipboard") ->
            RunCommandResolution.OpenApp(DesktopAppType.CLIPBOARD)
        lower in setOf("clock", "alarm", "timer") ->
            RunCommandResolution.OpenApp(DesktopAppType.CLOCK)
        lower in setOf("cal", "calendar") ->
            RunCommandResolution.OpenApp(DesktopAppType.CALENDAR)
        lower in setOf("msinfo32", "sysinfo", "dxdiag") ->
            RunCommandResolution.OpenApp(DesktopAppType.SYSTEM_MONITOR)
        lower in setOf("secpol.msc", "defender", "security") ->
            RunCommandResolution.OpenApp(DesktopAppType.PERMISSIONS_HUB)
        lower in setOf("code", "vscode", "deskcode", "editor") ->
            RunCommandResolution.OpenApp(DesktopAppType.CODE_EDITOR)
        lower in setOf("sticky", "stickynotes", "stikynot") ->
            RunCommandResolution.OpenApp(DesktopAppType.STICKY_NOTES)
        lower in setOf("focus", "pomodoro") ->
            RunCommandResolution.OpenApp(DesktopAppType.CLOCK)
        lower.startsWith("ms-settings:") -> {
            val tab = when {
                lower.contains("bluetooth") || lower.contains("devices") || lower.contains("mouse") || lower.contains("touchpad") -> 1
                lower.contains("network") || lower.contains("wifi") || lower.contains("internet") -> 2
                lower.contains("personalization") || lower.contains("taskbar") || lower.contains("themes") || lower.contains("colors") -> 3
                lower.contains("apps") || lower.contains("defaultapps") -> 4
                lower.contains("account") || lower.contains("signin") -> 5
                lower.contains("dateandtime") || lower.contains("time") || lower.contains("region") -> 6
                lower.contains("lock") || lower.contains("privacy") || lower.contains("security") -> 7
                lower.contains("windowsupdate") || lower.contains("update") -> 8
                else -> 0
            }
            RunCommandResolution.OpenApp(DesktopAppType.SETTINGS, settingsTabIndex = tab)
        }
        lower in setOf("settings", "control", "control.exe") ->
            RunCommandResolution.OpenApp(DesktopAppType.SETTINGS, settingsTabIndex = 0)
        lower.startsWith("http://") || lower.startsWith("https://") ->
            RunCommandResolution.OpenUrl(cmd, cmd)
        cmd.startsWith("/") ->
            RunCommandResolution.OpenPath(cmd)
        else -> RunCommandResolution.Unknown(cmd)
    }
}

data class TerminalLine(
    val text: String,
    val isCommand: Boolean = false,
    val isError: Boolean = false
)
