package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.db.AppPreferenceEntity
import com.example.data.db.BookmarkEntity
import com.example.data.db.CalendarEventEntity
import com.example.data.db.ClipboardEntryEntity
import com.example.data.db.ClockAlarmEntity
import com.example.data.db.DeskDroidDatabase
import com.example.data.db.DesktopGridSlotEntity
import com.example.data.db.DesktopPinnedItemEntity
import com.example.data.db.EditorTabEntity
import com.example.data.db.FocusTaskEntity
import com.example.data.db.StickyNoteEntity
import com.example.data.db.TerminalHistoryEntity
import com.example.data.db.TerminalTabEntity
import com.example.model.AnsiSpan
import com.example.model.AnsiTerminalLine
import com.example.model.AppRoutePreference
import com.example.model.BrowserBookmark
import com.example.model.CalendarEventItem
import com.example.model.ClipboardEntry
import com.example.model.ClockAlarmItem
import com.example.model.CodeEditorTabItem
import com.example.model.DesktopGridSlot
import com.example.model.DesktopIconSize
import com.example.model.DesktopPinnedItem
import com.example.model.DesktopPreferencesState
import com.example.model.ExplorerViewMode
import com.example.model.FileMimeCategory
import com.example.model.FocusTaskItem
import com.example.model.GroupPolicyState
import com.example.model.NotepadTabItem
import com.example.model.OrientationPreference
import com.example.model.StickyNoteColor
import com.example.model.StickyNoteItem
import com.example.model.TerminalTabSession
import com.example.model.TrackpadSide
import com.example.model.Win11AccentPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.deskDroidDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "deskdroid_os_prefs"
)

class DesktopPreferencesRepository(private val context: Context) {

    private val db = DeskDroidDatabase.getInstance(context)
    private val prefDao = db.appPreferenceDao()
    private val workspaceDao = db.desktopWorkspaceDao()
    private val stickyDao = db.stickyNoteDao()
    private val focusDao = db.focusTaskDao()
    private val clipDao = db.clipboardEntryDao()
    private val alarmDao = db.clockAlarmDao()
    private val calendarDao = db.calendarEventDao()
    private val bookmarkDao = db.bookmarkDao()
    private val editorDao = db.editorTabDao()
    private val terminalDao = db.terminalSessionDao()

    private val migrationMutex = Mutex()
    @Volatile
    private var migrationChecked = false

    private object Keys {
        val PINNED_PACKAGES = stringSetPreferencesKey("pinned_packages")
        val PINNED_DESKTOP_FILES = stringPreferencesKey("pinned_desktop_files")
        val DESKTOP_ICON_ORDER = stringPreferencesKey("desktop_icon_order")
        val BOOKMARKS_SERIALIZED = stringPreferencesKey("bookmarks_serialized")
        val NOTEPAD_TEXT = stringPreferencesKey("notepad_text")
        val NOTEPAD_PATH = stringPreferencesKey("notepad_path")
        val TRACKPAD_SIDE = stringPreferencesKey("trackpad_side")
        val TRACKPAD_SENSITIVITY = floatPreferencesKey("trackpad_sensitivity")
        val FLOATING_MOUSE_SCALE = floatPreferencesKey("floating_mouse_scale")
        val FLOATING_MOUSE_POS_X = floatPreferencesKey("floating_mouse_pos_x")
        val FLOATING_MOUSE_POS_Y = floatPreferencesKey("floating_mouse_pos_y")
        val FLOATING_MOUSE_LOCKED = booleanPreferencesKey("floating_mouse_locked")
        val FLOATING_MOUSE_VISIBLE = booleanPreferencesKey("floating_mouse_visible")
        val SCROLL_INACTIVE_WINDOWS = booleanPreferencesKey("scroll_inactive_windows")
        val SWAP_MOUSE_BUTTONS = booleanPreferencesKey("swap_mouse_buttons")
        val ENHANCE_POINTER_PRECISION = booleanPreferencesKey("enhance_pointer_precision")
        val STRICT_MOUSE_ONLY_MODE = booleanPreferencesKey("strict_mouse_only_mode")
        val SNAP_CURSOR_DEFAULT_BTN = booleanPreferencesKey("snap_cursor_default_btn")
        val SHOW_POINTER_TRAILS = booleanPreferencesKey("show_pointer_trails")
        val ORIENTATION_PREF = stringPreferencesKey("orientation_pref")
        val WALLPAPER_VARIANT = intPreferencesKey("wallpaper_variant")
        val STRICT_LOCK_ON_START = booleanPreferencesKey("strict_lock_on_start")
        val INSIDE_ONLY_MODE = booleanPreferencesKey("inside_only_mode")
        val APP_LAUNCH_UNLOCKED_V2 = booleanPreferencesKey("app_launch_unlocked_v2")
        val REQUIRE_MANDATORY_LOCK_GATE = booleanPreferencesKey("require_mandatory_lock_gate")
        val NIGHT_LIGHT_ENABLED = booleanPreferencesKey("night_light_enabled")
        val ICON_SIZE = stringPreferencesKey("desktop_icon_size")
        val PC_USER_NAME = stringPreferencesKey("pc_user_name")
        val SHUTDOWN_PIN = stringPreferencesKey("shutdown_pin")
        val CLIPBOARD_SERIALIZED = stringPreferencesKey("clipboard_serialized")
        val ALARMS_SERIALIZED = stringPreferencesKey("alarms_serialized")
        val CALENDAR_EVENTS_SERIALIZED = stringPreferencesKey("calendar_events_serialized")
        val SHOW_BATTERY_PCT = booleanPreferencesKey("show_battery_pct")
        val TASKBAR_LEFT_ALIGNED = booleanPreferencesKey("taskbar_left_aligned")
        val SHOW_QUICK_SHORTCUT_BAR = booleanPreferencesKey("show_quick_shortcut_bar")
        val ENABLE_WIN11_SOUNDS = booleanPreferencesKey("enable_win11_sounds")
        val GROUP_POLICY_SERIALIZED = stringPreferencesKey("group_policy_serialized")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val WHEEL_SCROLL_LINES = intPreferencesKey("wheel_scroll_lines")
        val USE_24_HOUR_CLOCK = booleanPreferencesKey("use_24_hour_clock")
        val TOP_EDGE_SYSTEM_SHADE = booleanPreferencesKey("top_edge_system_shade")
        val SHOW_WIDGETS_ON_TASKBAR = booleanPreferencesKey("show_widgets_on_taskbar")
        val SHOW_TASK_VIEW_ON_TASKBAR = booleanPreferencesKey("show_task_view_on_taskbar")
        val PER_APP_LAUNCH_OVERRIDES = stringPreferencesKey("per_app_launch_overrides")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val AUTO_ARRANGE_DESKTOP_ICONS = booleanPreferencesKey("auto_arrange_desktop_icons")
        val ALIGN_DESKTOP_ICONS_TO_GRID = booleanPreferencesKey("align_desktop_icons_to_grid")
        val DESKTOP_GRID_POSITIONS = stringPreferencesKey("desktop_grid_positions")
        val STICKY_NOTES_SERIALIZED = stringPreferencesKey("sticky_notes_serialized")
        val FOCUS_TASKS_SERIALIZED = stringPreferencesKey("focus_tasks_serialized")
        val FOCUS_COMPLETED_TODAY = intPreferencesKey("focus_completed_today")
    }

    private object PrefKeys {
        const val MIGRATED_V1 = "migrated_from_datastore_v1"
        const val PINNED_PACKAGES = "pinned_packages"
        const val DESKTOP_ICON_ORDER = "desktop_icon_order"
        const val NOTEPAD_TEXT = "notepad_text"
        const val NOTEPAD_PATH = "notepad_path"
        const val TRACKPAD_SIDE = "trackpad_side"
        const val TRACKPAD_SENSITIVITY = "trackpad_sensitivity"
        const val FLOATING_MOUSE_SCALE = "floating_mouse_scale"
        const val FLOATING_MOUSE_POS_X = "floating_mouse_pos_x"
        const val FLOATING_MOUSE_POS_Y = "floating_mouse_pos_y"
        const val FLOATING_MOUSE_LOCKED = "floating_mouse_locked"
        const val FLOATING_MOUSE_VISIBLE = "floating_mouse_visible"
        const val SCROLL_INACTIVE_WINDOWS = "scroll_inactive_windows"
        const val SWAP_MOUSE_BUTTONS = "swap_mouse_buttons"
        const val ENHANCE_POINTER_PRECISION = "enhance_pointer_precision"
        const val STRICT_MOUSE_ONLY_MODE = "strict_mouse_only_mode"
        const val SNAP_CURSOR_DEFAULT_BTN = "snap_cursor_default_btn"
        const val SHOW_POINTER_TRAILS = "show_pointer_trails"
        const val ORIENTATION_PREF = "orientation_pref"
        const val WALLPAPER_VARIANT = "wallpaper_variant"
        const val STRICT_LOCK_ON_START = "strict_lock_on_start"
        const val INSIDE_ONLY_MODE = "inside_only_mode"
        const val REQUIRE_MANDATORY_LOCK_GATE = "require_mandatory_lock_gate"
        const val HAS_COMPLETED_STORAGE_OOBE = "has_completed_storage_oobe"
        const val NIGHT_LIGHT_ENABLED = "night_light_enabled"
        const val ICON_SIZE = "desktop_icon_size"
        const val PC_USER_NAME = "pc_user_name"
        const val SHUTDOWN_PIN = "shutdown_pin"
        const val SHOW_BATTERY_PCT = "show_battery_pct"
        const val TASKBAR_LEFT_ALIGNED = "taskbar_left_aligned"
        const val SHOW_QUICK_SHORTCUT_BAR = "show_quick_shortcut_bar"
        const val ENABLE_WIN11_SOUNDS = "enable_win11_sounds"
        const val GROUP_POLICY_SERIALIZED = "group_policy_serialized"
        const val VAULT_PIN_HASH = "vault_pin_hash"
        const val ACCENT_PRESET = "accent_preset"
        const val WHEEL_SCROLL_LINES = "wheel_scroll_lines"
        const val USE_24_HOUR_CLOCK = "use_24_hour_clock"
        const val TOP_EDGE_SYSTEM_SHADE = "top_edge_system_shade"
        const val SHOW_WIDGETS_ON_TASKBAR = "show_widgets_on_taskbar"
        const val SHOW_TASK_VIEW_ON_TASKBAR = "show_task_view_on_taskbar"
        const val PER_APP_LAUNCH_OVERRIDES = "per_app_launch_overrides"
        const val IS_DARK_THEME = "is_dark_theme"
        const val AUTO_ARRANGE_DESKTOP_ICONS = "auto_arrange_desktop_icons"
        const val ALIGN_DESKTOP_ICONS_TO_GRID = "align_desktop_icons_to_grid"
        const val FOCUS_COMPLETED_TODAY = "focus_completed_today"
        const val TERMINAL_FONT_SIZE_SP = "terminal_font_size_sp"
        const val EXPLORER_VIEW_MODE = "explorer_view_mode"
        const val EXPLORER_SHOW_HIDDEN = "explorer_show_hidden"
        const val EDITOR_KIND_NOTEPAD = "NOTEPAD"
        const val EDITOR_KIND_CODE = "CODE"
    }

    private data class WorkspaceBundle(
        val prefs: Map<String, String>,
        val pinnedItems: List<DesktopPinnedItem>,
        val gridSlots: Map<String, DesktopGridSlot>,
        val stickyNotes: List<StickyNoteItem>
    )

    private data class ProductivityBundle(
        val focusTasks: List<FocusTaskItem>,
        val clipboardEntries: List<ClipboardEntry>,
        val clockAlarms: List<ClockAlarmItem>,
        val calendarEvents: List<CalendarEventItem>,
        val bookmarks: List<BrowserBookmark>
    )

    private val workspaceFlow: Flow<WorkspaceBundle> = combine(
        prefDao.observeAll(),
        workspaceDao.observePinnedItems(),
        workspaceDao.observeGridSlots(),
        stickyDao.observeAll()
    ) { prefRows, pinnedRows, gridRows, stickyRows ->
        WorkspaceBundle(
            prefs = prefRows.associate { it.key to it.value },
            pinnedItems = pinnedRows.map { entity ->
                val cat = runCatching { FileMimeCategory.valueOf(entity.categoryName) }
                    .getOrDefault(if (entity.isDirectory) FileMimeCategory.FOLDER else FileMimeCategory.OTHER)
                DesktopPinnedItem(
                    id = entity.id,
                    label = entity.label,
                    path = entity.path,
                    isDirectory = entity.isDirectory,
                    category = cat
                )
            },
            gridSlots = gridRows.associate { it.shortcutId to DesktopGridSlot(it.col, it.row) },
            stickyNotes = stickyRows.map { entity ->
                StickyNoteItem(
                    id = entity.id,
                    title = entity.title,
                    content = entity.content,
                    color = runCatching { StickyNoteColor.valueOf(entity.colorName) }.getOrDefault(StickyNoteColor.YELLOW),
                    isPinnedToDesktop = entity.isPinnedToDesktop,
                    updatedAt = entity.updatedAt
                )
            }
        )
    }

    private val productivityFlow: Flow<ProductivityBundle> = combine(
        focusDao.observeAll(),
        clipDao.observeAll(),
        alarmDao.observeAll(),
        calendarDao.observeAll(),
        bookmarkDao.observeAll()
    ) { focusRows, clipRows, alarmRows, calRows, bookmarkRows ->
        ProductivityBundle(
            focusTasks = focusRows.map { FocusTaskItem(it.id, it.title, it.isDone) },
            clipboardEntries = clipRows.map { ClipboardEntry(it.id, it.text, it.timestamp, it.isPinned) },
            clockAlarms = alarmRows.map { ClockAlarmItem(it.id, it.hour, it.minute, it.label, it.isEnabled) },
            calendarEvents = calRows.map { CalendarEventItem(it.id, it.dateKey, it.title, it.timeLabel) },
            bookmarks = bookmarkRows.map { BrowserBookmark(it.title, it.url) }
        )
    }

    val preferencesFlow: Flow<DesktopPreferencesState> = flow {
        ensureMigrated()
        emitAll(
            combine(workspaceFlow, productivityFlow) { ws, prod ->
                buildPreferencesState(ws, prod)
            }
        )
    }

    suspend fun getInitialPreferences(): DesktopPreferencesState = preferencesFlow.first()

    private fun buildPreferencesState(
        ws: WorkspaceBundle,
        prod: ProductivityBundle
    ): DesktopPreferencesState {
        val defaultState = DesktopPreferencesState()
        val p = ws.prefs

        val pinnedPackages = p[PrefKeys.PINNED_PACKAGES]
            ?.split("\n")
            ?.filter { it.isNotBlank() }
            ?.toSet()
            ?: emptySet()

        val desktopIconOrder = p[PrefKeys.DESKTOP_ICON_ORDER]
            ?.split("\n")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        val trackpadSide = runCatching {
            TrackpadSide.valueOf(p[PrefKeys.TRACKPAD_SIDE] ?: TrackpadSide.RIGHT.name)
        }.getOrDefault(TrackpadSide.RIGHT)

        val orientation = runCatching {
            OrientationPreference.valueOf(p[PrefKeys.ORIENTATION_PREF] ?: OrientationPreference.LANDSCAPE.name)
        }.getOrDefault(OrientationPreference.LANDSCAPE)

        val iconSize = runCatching {
            DesktopIconSize.valueOf(p[PrefKeys.ICON_SIZE] ?: DesktopIconSize.MEDIUM.name)
        }.getOrDefault(DesktopIconSize.MEDIUM)

        val accentPreset = runCatching {
            Win11AccentPreset.valueOf(p[PrefKeys.ACCENT_PRESET] ?: Win11AccentPreset.BLUE.name)
        }.getOrDefault(Win11AccentPreset.BLUE)

        val explorerViewMode = runCatching {
            ExplorerViewMode.valueOf(p[PrefKeys.EXPLORER_VIEW_MODE] ?: ExplorerViewMode.DETAILS.name)
        }.getOrDefault(ExplorerViewMode.DETAILS)

        return DesktopPreferencesState(
            pinnedPackages = pinnedPackages,
            pinnedDesktopFiles = ws.pinnedItems,
            desktopIconOrder = desktopIconOrder,
            bookmarks = prod.bookmarks.ifEmpty { defaultState.bookmarks },
            notepadText = p[PrefKeys.NOTEPAD_TEXT] ?: defaultState.notepadText,
            notepadPath = p[PrefKeys.NOTEPAD_PATH] ?: "",
            trackpadSide = trackpadSide,
            trackpadSensitivity = (p[PrefKeys.TRACKPAD_SENSITIVITY]?.toFloatOrNull() ?: 1.75f).coerceIn(0.8f, 3.2f),
            floatingMouseScale = (p[PrefKeys.FLOATING_MOUSE_SCALE]?.toFloatOrNull() ?: 1.0f).coerceIn(0.65f, 1.65f),
            floatingMouseXFraction = (p[PrefKeys.FLOATING_MOUSE_POS_X]?.toFloatOrNull() ?: 0.96f).coerceIn(0f, 1f),
            floatingMouseYFraction = (p[PrefKeys.FLOATING_MOUSE_POS_Y]?.toFloatOrNull() ?: 0.92f).coerceIn(0f, 1f),
            isFloatingMouseLocked = p[PrefKeys.FLOATING_MOUSE_LOCKED]?.toBooleanStrictOrNull() ?: false,
            isFloatingMouseVisible = p[PrefKeys.FLOATING_MOUSE_VISIBLE]?.toBooleanStrictOrNull() ?: true,
            scrollInactiveWindows = p[PrefKeys.SCROLL_INACTIVE_WINDOWS]?.toBooleanStrictOrNull() ?: true,
            swapMouseButtons = p[PrefKeys.SWAP_MOUSE_BUTTONS]?.toBooleanStrictOrNull() ?: false,
            enhancePointerPrecision = p[PrefKeys.ENHANCE_POINTER_PRECISION]?.toBooleanStrictOrNull() ?: true,
            strictMouseOnlyMode = p[PrefKeys.STRICT_MOUSE_ONLY_MODE]?.toBooleanStrictOrNull() ?: false,
            snapCursorToDefaultButton = p[PrefKeys.SNAP_CURSOR_DEFAULT_BTN]?.toBooleanStrictOrNull() ?: true,
            showPointerTrails = p[PrefKeys.SHOW_POINTER_TRAILS]?.toBooleanStrictOrNull() ?: false,
            orientationPreference = orientation,
            wallpaperVariant = p[PrefKeys.WALLPAPER_VARIANT]?.toIntOrNull() ?: 0,
            strictLockOnStart = p[PrefKeys.STRICT_LOCK_ON_START]?.toBooleanStrictOrNull() ?: true,
            insideOnlyMode = p[PrefKeys.INSIDE_ONLY_MODE]?.toBooleanStrictOrNull() ?: false,
            requireMandatoryLockGate = p[PrefKeys.REQUIRE_MANDATORY_LOCK_GATE]?.toBooleanStrictOrNull() ?: false,
            hasCompletedStorageOobe = p[PrefKeys.HAS_COMPLETED_STORAGE_OOBE]?.toBooleanStrictOrNull() ?: false,
            nightLightEnabled = p[PrefKeys.NIGHT_LIGHT_ENABLED]?.toBooleanStrictOrNull() ?: false,
            iconSize = iconSize,
            pcUserName = p[PrefKeys.PC_USER_NAME] ?: "Admin PC",
            shutdownPin = p[PrefKeys.SHUTDOWN_PIN] ?: "",
            clipboardEntries = prod.clipboardEntries,
            clockAlarms = prod.clockAlarms,
            calendarEvents = prod.calendarEvents,
            showBatteryPercentage = p[PrefKeys.SHOW_BATTERY_PCT]?.toBooleanStrictOrNull() ?: true,
            taskbarLeftAligned = p[PrefKeys.TASKBAR_LEFT_ALIGNED]?.toBooleanStrictOrNull() ?: false,
            showQuickShortcutBar = p[PrefKeys.SHOW_QUICK_SHORTCUT_BAR]?.toBooleanStrictOrNull() ?: false,
            enableWin11Sounds = p[PrefKeys.ENABLE_WIN11_SOUNDS]?.toBooleanStrictOrNull() ?: true,
            groupPolicy = decodeGroupPolicy(p[PrefKeys.GROUP_POLICY_SERIALIZED]),
            vaultPinHash = p[PrefKeys.VAULT_PIN_HASH] ?: "",
            accentPreset = accentPreset,
            wheelScrollLines = (p[PrefKeys.WHEEL_SCROLL_LINES]?.toIntOrNull() ?: 3).coerceIn(1, 8),
            use24HourClock = p[PrefKeys.USE_24_HOUR_CLOCK]?.toBooleanStrictOrNull() ?: false,
            topEdgeSystemShadeEnabled = p[PrefKeys.TOP_EDGE_SYSTEM_SHADE]?.toBooleanStrictOrNull() ?: true,
            showWidgetsOnTaskbar = p[PrefKeys.SHOW_WIDGETS_ON_TASKBAR]?.toBooleanStrictOrNull() ?: true,
            showTaskViewOnTaskbar = p[PrefKeys.SHOW_TASK_VIEW_ON_TASKBAR]?.toBooleanStrictOrNull() ?: true,
            perAppLaunchOverrides = decodeAppLaunchOverrides(p[PrefKeys.PER_APP_LAUNCH_OVERRIDES]),
            isDarkTheme = p[PrefKeys.IS_DARK_THEME]?.toBooleanStrictOrNull() ?: true,
            autoArrangeDesktopIcons = p[PrefKeys.AUTO_ARRANGE_DESKTOP_ICONS]?.toBooleanStrictOrNull() ?: false,
            alignDesktopIconsToGrid = p[PrefKeys.ALIGN_DESKTOP_ICONS_TO_GRID]?.toBooleanStrictOrNull() ?: true,
            desktopIconGridPositions = ws.gridSlots,
            stickyNotes = ws.stickyNotes,
            focusTasks = prod.focusTasks,
            focusCompletedToday = p[PrefKeys.FOCUS_COMPLETED_TODAY]?.toIntOrNull() ?: 0,
            terminalFontSizeSp = (p[PrefKeys.TERMINAL_FONT_SIZE_SP]?.toFloatOrNull() ?: 10.5f).coerceIn(8.5f, 18.0f),
            explorerViewMode = explorerViewMode,
            explorerShowHidden = p[PrefKeys.EXPLORER_SHOW_HIDDEN]?.toBooleanStrictOrNull() ?: false
        )
    }

    private suspend fun ensureMigrated() {
        if (migrationChecked) return
        migrationMutex.withLock {
            if (migrationChecked) return
            withContext(Dispatchers.IO) {
                if (prefDao.getByKey(PrefKeys.MIGRATED_V1) == null) {
                    runCatching {
                        val legacy = context.deskDroidDataStore.data.first()
                        val entries = mutableListOf<AppPreferenceEntity>()

                        legacy[Keys.PINNED_PACKAGES]?.let { pkgs ->
                            entries += AppPreferenceEntity(PrefKeys.PINNED_PACKAGES, pkgs.joinToString("\n"))
                        }
                        legacy[Keys.DESKTOP_ICON_ORDER]?.let {
                            entries += AppPreferenceEntity(PrefKeys.DESKTOP_ICON_ORDER, it)
                        }
                        legacy[Keys.NOTEPAD_TEXT]?.let {
                            entries += AppPreferenceEntity(PrefKeys.NOTEPAD_TEXT, it)
                        }
                        legacy[Keys.NOTEPAD_PATH]?.let {
                            entries += AppPreferenceEntity(PrefKeys.NOTEPAD_PATH, it)
                        }
                        legacy[Keys.TRACKPAD_SIDE]?.let {
                            entries += AppPreferenceEntity(PrefKeys.TRACKPAD_SIDE, it)
                        }
                        legacy[Keys.TRACKPAD_SENSITIVITY]?.let {
                            entries += AppPreferenceEntity(PrefKeys.TRACKPAD_SENSITIVITY, it.toString())
                        }
                        legacy[Keys.FLOATING_MOUSE_SCALE]?.let {
                            entries += AppPreferenceEntity(PrefKeys.FLOATING_MOUSE_SCALE, it.toString())
                        }
                        legacy[Keys.FLOATING_MOUSE_POS_X]?.let {
                            entries += AppPreferenceEntity(PrefKeys.FLOATING_MOUSE_POS_X, it.toString())
                        }
                        legacy[Keys.FLOATING_MOUSE_POS_Y]?.let {
                            entries += AppPreferenceEntity(PrefKeys.FLOATING_MOUSE_POS_Y, it.toString())
                        }
                        legacy[Keys.FLOATING_MOUSE_LOCKED]?.let {
                            entries += AppPreferenceEntity(PrefKeys.FLOATING_MOUSE_LOCKED, it.toString())
                        }
                        legacy[Keys.FLOATING_MOUSE_VISIBLE]?.let {
                            entries += AppPreferenceEntity(PrefKeys.FLOATING_MOUSE_VISIBLE, it.toString())
                        }
                        legacy[Keys.SCROLL_INACTIVE_WINDOWS]?.let {
                            entries += AppPreferenceEntity(PrefKeys.SCROLL_INACTIVE_WINDOWS, it.toString())
                        }
                        legacy[Keys.SWAP_MOUSE_BUTTONS]?.let {
                            entries += AppPreferenceEntity(PrefKeys.SWAP_MOUSE_BUTTONS, it.toString())
                        }
                        legacy[Keys.ENHANCE_POINTER_PRECISION]?.let {
                            entries += AppPreferenceEntity(PrefKeys.ENHANCE_POINTER_PRECISION, it.toString())
                        }
                        legacy[Keys.STRICT_MOUSE_ONLY_MODE]?.let {
                            entries += AppPreferenceEntity(PrefKeys.STRICT_MOUSE_ONLY_MODE, it.toString())
                        }
                        legacy[Keys.SNAP_CURSOR_DEFAULT_BTN]?.let {
                            entries += AppPreferenceEntity(PrefKeys.SNAP_CURSOR_DEFAULT_BTN, it.toString())
                        }
                        legacy[Keys.SHOW_POINTER_TRAILS]?.let {
                            entries += AppPreferenceEntity(PrefKeys.SHOW_POINTER_TRAILS, it.toString())
                        }
                        legacy[Keys.ORIENTATION_PREF]?.let {
                            entries += AppPreferenceEntity(PrefKeys.ORIENTATION_PREF, it)
                        }
                        legacy[Keys.WALLPAPER_VARIANT]?.let {
                            entries += AppPreferenceEntity(PrefKeys.WALLPAPER_VARIANT, it.toString())
                        }
                        legacy[Keys.STRICT_LOCK_ON_START]?.let {
                            entries += AppPreferenceEntity(PrefKeys.STRICT_LOCK_ON_START, it.toString())
                        }
                        if (legacy[Keys.APP_LAUNCH_UNLOCKED_V2] == true) {
                            legacy[Keys.INSIDE_ONLY_MODE]?.let {
                                entries += AppPreferenceEntity(PrefKeys.INSIDE_ONLY_MODE, it.toString())
                            }
                        }
                        legacy[Keys.NIGHT_LIGHT_ENABLED]?.let {
                            entries += AppPreferenceEntity(PrefKeys.NIGHT_LIGHT_ENABLED, it.toString())
                        }
                        legacy[Keys.ICON_SIZE]?.let {
                            entries += AppPreferenceEntity(PrefKeys.ICON_SIZE, it)
                        }
                        legacy[Keys.PC_USER_NAME]?.let {
                            entries += AppPreferenceEntity(PrefKeys.PC_USER_NAME, it)
                        }
                        legacy[Keys.SHUTDOWN_PIN]?.let {
                            entries += AppPreferenceEntity(PrefKeys.SHUTDOWN_PIN, it)
                        }
                        legacy[Keys.SHOW_BATTERY_PCT]?.let {
                            entries += AppPreferenceEntity(PrefKeys.SHOW_BATTERY_PCT, it.toString())
                        }
                        legacy[Keys.TASKBAR_LEFT_ALIGNED]?.let {
                            entries += AppPreferenceEntity(PrefKeys.TASKBAR_LEFT_ALIGNED, it.toString())
                        }
                        legacy[Keys.SHOW_QUICK_SHORTCUT_BAR]?.let {
                            entries += AppPreferenceEntity(PrefKeys.SHOW_QUICK_SHORTCUT_BAR, it.toString())
                        }
                        legacy[Keys.ENABLE_WIN11_SOUNDS]?.let {
                            entries += AppPreferenceEntity(PrefKeys.ENABLE_WIN11_SOUNDS, it.toString())
                        }
                        legacy[Keys.GROUP_POLICY_SERIALIZED]?.let {
                            entries += AppPreferenceEntity(PrefKeys.GROUP_POLICY_SERIALIZED, it)
                        }
                        legacy[Keys.VAULT_PIN_HASH]?.let {
                            entries += AppPreferenceEntity(PrefKeys.VAULT_PIN_HASH, it)
                        }
                        legacy[Keys.ACCENT_PRESET]?.let {
                            entries += AppPreferenceEntity(PrefKeys.ACCENT_PRESET, it)
                        }
                        legacy[Keys.WHEEL_SCROLL_LINES]?.let {
                            entries += AppPreferenceEntity(PrefKeys.WHEEL_SCROLL_LINES, it.toString())
                        }
                        legacy[Keys.USE_24_HOUR_CLOCK]?.let {
                            entries += AppPreferenceEntity(PrefKeys.USE_24_HOUR_CLOCK, it.toString())
                        }
                        legacy[Keys.TOP_EDGE_SYSTEM_SHADE]?.let {
                            entries += AppPreferenceEntity(PrefKeys.TOP_EDGE_SYSTEM_SHADE, it.toString())
                        }
                        legacy[Keys.SHOW_WIDGETS_ON_TASKBAR]?.let {
                            entries += AppPreferenceEntity(PrefKeys.SHOW_WIDGETS_ON_TASKBAR, it.toString())
                        }
                        legacy[Keys.SHOW_TASK_VIEW_ON_TASKBAR]?.let {
                            entries += AppPreferenceEntity(PrefKeys.SHOW_TASK_VIEW_ON_TASKBAR, it.toString())
                        }
                        legacy[Keys.PER_APP_LAUNCH_OVERRIDES]?.let {
                            entries += AppPreferenceEntity(PrefKeys.PER_APP_LAUNCH_OVERRIDES, it)
                        }
                        legacy[Keys.IS_DARK_THEME]?.let {
                            entries += AppPreferenceEntity(PrefKeys.IS_DARK_THEME, it.toString())
                        }
                        legacy[Keys.AUTO_ARRANGE_DESKTOP_ICONS]?.let {
                            entries += AppPreferenceEntity(PrefKeys.AUTO_ARRANGE_DESKTOP_ICONS, it.toString())
                        }
                        legacy[Keys.ALIGN_DESKTOP_ICONS_TO_GRID]?.let {
                            entries += AppPreferenceEntity(PrefKeys.ALIGN_DESKTOP_ICONS_TO_GRID, it.toString())
                        }
                        legacy[Keys.FOCUS_COMPLETED_TODAY]?.let {
                            entries += AppPreferenceEntity(PrefKeys.FOCUS_COMPLETED_TODAY, it.toString())
                        }

                        // Migrate structured relational tables if legacy DataStore had entries
                        val legacyPinned = decodePinnedDesktopFiles(legacy[Keys.PINNED_DESKTOP_FILES])
                        if (legacyPinned.isNotEmpty()) {
                            workspaceDao.replacePinnedItems(
                                legacyPinned.mapIndexed { idx, item ->
                                    DesktopPinnedItemEntity(
                                        id = item.id,
                                        label = item.label,
                                        path = item.path,
                                        isDirectory = item.isDirectory,
                                        categoryName = item.category.name,
                                        sortOrder = idx
                                    )
                                }
                            )
                        }
                        val legacyGrid = decodeGridPositions(legacy[Keys.DESKTOP_GRID_POSITIONS])
                        if (legacyGrid.isNotEmpty()) {
                            workspaceDao.replaceGridSlots(
                                legacyGrid.entries.map { (id, slot) ->
                                    DesktopGridSlotEntity(id, slot.col, slot.row)
                                }
                            )
                        }
                        val legacySticky = decodeStickyNotes(legacy[Keys.STICKY_NOTES_SERIALIZED])
                        if (legacySticky.isNotEmpty()) {
                            stickyDao.replaceAll(
                                legacySticky.map {
                                    StickyNoteEntity(it.id, it.title, it.content, it.color.name, it.isPinnedToDesktop, it.updatedAt)
                                }
                            )
                        }
                        val legacyFocus = decodeFocusTasks(legacy[Keys.FOCUS_TASKS_SERIALIZED])
                        if (legacyFocus.isNotEmpty()) {
                            focusDao.replaceAll(
                                legacyFocus.mapIndexed { idx, t -> FocusTaskEntity(t.id, t.title, t.isDone, idx) }
                            )
                        }
                        val legacyClip = decodeClipboard(legacy[Keys.CLIPBOARD_SERIALIZED])
                        if (legacyClip.isNotEmpty()) {
                            clipDao.replaceAll(
                                legacyClip.take(25).map { ClipboardEntryEntity(it.id, it.text, it.timestamp, it.isPinned) }
                            )
                        }
                        val legacyAlarms = decodeAlarms(legacy[Keys.ALARMS_SERIALIZED])
                        if (legacyAlarms.isNotEmpty()) {
                            alarmDao.replaceAll(
                                legacyAlarms.map { ClockAlarmEntity(it.id, it.hour, it.minute, it.label, it.isEnabled) }
                            )
                        }
                        val legacyCal = decodeCalendarEvents(legacy[Keys.CALENDAR_EVENTS_SERIALIZED])
                        if (legacyCal.isNotEmpty()) {
                            calendarDao.replaceAll(
                                legacyCal.map { CalendarEventEntity(it.id, it.dateKey, it.title, it.timeLabel) }
                            )
                        }

                        val bookmarksRaw = legacy[Keys.BOOKMARKS_SERIALIZED]
                        val initialBookmarks = if (bookmarksRaw.isNullOrBlank()) {
                            DesktopPreferencesState().bookmarks
                        } else {
                            bookmarksRaw.split("\n").mapNotNull { line ->
                                val parts = line.split("||", limit = 2)
                                if (parts.size == 2) BrowserBookmark(parts[0], parts[1]) else null
                            }.ifEmpty { DesktopPreferencesState().bookmarks }
                        }
                        if (bookmarkDao.getAllOnce().isEmpty()) {
                            bookmarkDao.replaceAll(
                                initialBookmarks.distinctBy { it.url }.mapIndexed { idx, bm ->
                                    BookmarkEntity(url = bm.url, title = bm.title, sortOrder = idx)
                                }
                            )
                        }

                        entries += AppPreferenceEntity(PrefKeys.MIGRATED_V1, "true")
                        prefDao.upsertAll(entries)
                    }.onFailure {
                        prefDao.upsert(AppPreferenceEntity(PrefKeys.MIGRATED_V1, "true"))
                    }
                }
            }
            migrationChecked = true
        }
    }

    private suspend fun upsertPref(key: String, value: String) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            prefDao.upsert(AppPreferenceEntity(key, value))
        }
    }

    suspend fun togglePinnedPackage(packageName: String) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            val current = prefDao.getByKey(PrefKeys.PINNED_PACKAGES)?.value
                ?.split("\n")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
            val updated = if (packageName in current) current - packageName else current + packageName
            prefDao.upsert(AppPreferenceEntity(PrefKeys.PINNED_PACKAGES, updated.joinToString("\n")))
        }
    }

    suspend fun pinPackage(packageName: String) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            val current = prefDao.getByKey(PrefKeys.PINNED_PACKAGES)?.value
                ?.split("\n")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
            if (packageName !in current) {
                prefDao.upsert(AppPreferenceEntity(PrefKeys.PINNED_PACKAGES, (current + packageName).joinToString("\n")))
            }
        }
    }

    suspend fun savePinnedDesktopFiles(items: List<DesktopPinnedItem>) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            workspaceDao.replacePinnedItems(
                items.mapIndexed { idx, item ->
                    DesktopPinnedItemEntity(
                        id = item.id,
                        label = item.label,
                        path = item.path,
                        isDirectory = item.isDirectory,
                        categoryName = item.category.name,
                        sortOrder = idx
                    )
                }
            )
        }
    }

    suspend fun saveDesktopIconOrder(order: List<String>) {
        upsertPref(PrefKeys.DESKTOP_ICON_ORDER, order.distinct().joinToString("\n"))
    }

    suspend fun addBookmark(bookmark: BrowserBookmark) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            val existing = bookmarkDao.getAllOnce().map { BrowserBookmark(it.title, it.url) }
            val currentList = existing.ifEmpty { DesktopPreferencesState().bookmarks }
                .filterNot { it.url == bookmark.url }
            val updated = (listOf(bookmark) + currentList).take(12)
            bookmarkDao.replaceAll(
                updated.mapIndexed { idx, bm ->
                    BookmarkEntity(url = bm.url, title = bm.title, sortOrder = idx)
                }
            )
        }
    }

    suspend fun saveNotepad(text: String, path: String) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            prefDao.upsertAll(
                listOf(
                    AppPreferenceEntity(PrefKeys.NOTEPAD_TEXT, text),
                    AppPreferenceEntity(PrefKeys.NOTEPAD_PATH, path)
                )
            )
        }
    }

    suspend fun setTrackpadSide(side: TrackpadSide) = upsertPref(PrefKeys.TRACKPAD_SIDE, side.name)

    suspend fun setTrackpadSensitivity(value: Float) =
        upsertPref(PrefKeys.TRACKPAD_SENSITIVITY, value.coerceIn(0.8f, 3.2f).toString())

    suspend fun setFloatingMouseScale(scale: Float) =
        upsertPref(PrefKeys.FLOATING_MOUSE_SCALE, scale.coerceIn(0.65f, 1.65f).toString())

    suspend fun setFloatingMousePosition(xFraction: Float, yFraction: Float) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            prefDao.upsertAll(
                listOf(
                    AppPreferenceEntity(PrefKeys.FLOATING_MOUSE_POS_X, xFraction.coerceIn(0f, 1f).toString()),
                    AppPreferenceEntity(PrefKeys.FLOATING_MOUSE_POS_Y, yFraction.coerceIn(0f, 1f).toString())
                )
            )
        }
    }

    suspend fun setFloatingMouseLocked(locked: Boolean) = upsertPref(PrefKeys.FLOATING_MOUSE_LOCKED, locked.toString())
    suspend fun setFloatingMouseVisible(visible: Boolean) = upsertPref(PrefKeys.FLOATING_MOUSE_VISIBLE, visible.toString())
    suspend fun setScrollInactiveWindows(enabled: Boolean) = upsertPref(PrefKeys.SCROLL_INACTIVE_WINDOWS, enabled.toString())
    suspend fun setSwapMouseButtons(enabled: Boolean) = upsertPref(PrefKeys.SWAP_MOUSE_BUTTONS, enabled.toString())
    suspend fun setEnhancePointerPrecision(enabled: Boolean) = upsertPref(PrefKeys.ENHANCE_POINTER_PRECISION, enabled.toString())
    suspend fun setStrictMouseOnlyMode(enabled: Boolean) = upsertPref(PrefKeys.STRICT_MOUSE_ONLY_MODE, enabled.toString())
    suspend fun setSnapCursorToDefaultButton(enabled: Boolean) = upsertPref(PrefKeys.SNAP_CURSOR_DEFAULT_BTN, enabled.toString())
    suspend fun setShowPointerTrails(enabled: Boolean) = upsertPref(PrefKeys.SHOW_POINTER_TRAILS, enabled.toString())
    suspend fun setOrientationPreference(pref: OrientationPreference) = upsertPref(PrefKeys.ORIENTATION_PREF, pref.name)
    suspend fun setWallpaperVariant(variant: Int) = upsertPref(PrefKeys.WALLPAPER_VARIANT, variant.toString())
    suspend fun setStrictLockOnStart(enabled: Boolean) = upsertPref(PrefKeys.STRICT_LOCK_ON_START, enabled.toString())
    suspend fun setInsideOnlyMode(enabled: Boolean) = upsertPref(PrefKeys.INSIDE_ONLY_MODE, enabled.toString())
    suspend fun setRequireMandatoryLockGate(enabled: Boolean) = upsertPref(PrefKeys.REQUIRE_MANDATORY_LOCK_GATE, enabled.toString())
    suspend fun setHasCompletedStorageOobe(completed: Boolean) = upsertPref(PrefKeys.HAS_COMPLETED_STORAGE_OOBE, completed.toString())
    suspend fun setNightLightEnabled(enabled: Boolean) = upsertPref(PrefKeys.NIGHT_LIGHT_ENABLED, enabled.toString())
    suspend fun setIconSize(size: DesktopIconSize) = upsertPref(PrefKeys.ICON_SIZE, size.name)
    suspend fun setPcUserName(name: String) = upsertPref(PrefKeys.PC_USER_NAME, name.ifBlank { "Admin PC" })
    suspend fun setShutdownPin(pin: String) = upsertPref(PrefKeys.SHUTDOWN_PIN, pin.trim())

    suspend fun saveClipboardEntries(entries: List<ClipboardEntry>) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            clipDao.replaceAll(
                entries.take(25).map { ClipboardEntryEntity(it.id, it.text, it.timestamp, it.isPinned) }
            )
        }
    }

    suspend fun saveClockAlarms(alarms: List<ClockAlarmItem>) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            alarmDao.replaceAll(
                alarms.map { ClockAlarmEntity(it.id, it.hour, it.minute, it.label, it.isEnabled) }
            )
        }
    }

    suspend fun saveCalendarEvents(events: List<CalendarEventItem>) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            calendarDao.replaceAll(
                events.map { CalendarEventEntity(it.id, it.dateKey, it.title, it.timeLabel) }
            )
        }
    }

    suspend fun setShowBatteryPercentage(enabled: Boolean) = upsertPref(PrefKeys.SHOW_BATTERY_PCT, enabled.toString())
    suspend fun setTaskbarLeftAligned(enabled: Boolean) = upsertPref(PrefKeys.TASKBAR_LEFT_ALIGNED, enabled.toString())
    suspend fun setShowQuickShortcutBar(enabled: Boolean) = upsertPref(PrefKeys.SHOW_QUICK_SHORTCUT_BAR, enabled.toString())
    suspend fun setEnableWin11Sounds(enabled: Boolean) = upsertPref(PrefKeys.ENABLE_WIN11_SOUNDS, enabled.toString())

    suspend fun saveGroupPolicy(policy: GroupPolicyState) {
        val serialized = listOf(
            policy.allowRunDialog,
            policy.allowTerminal,
            policy.allowTaskbarCustomization,
            policy.requireVaultPin,
            policy.allowFileDelete,
            policy.allowZipArchive,
            policy.allowGlobalFileIndex
        ).joinToString("|")
        upsertPref(PrefKeys.GROUP_POLICY_SERIALIZED, serialized)
    }

    suspend fun setVaultPinHash(hash: String) = upsertPref(PrefKeys.VAULT_PIN_HASH, hash)
    suspend fun setAccentPreset(preset: Win11AccentPreset) = upsertPref(PrefKeys.ACCENT_PRESET, preset.name)
    suspend fun setWheelScrollLines(lines: Int) = upsertPref(PrefKeys.WHEEL_SCROLL_LINES, lines.coerceIn(1, 8).toString())
    suspend fun setUse24HourClock(enabled: Boolean) = upsertPref(PrefKeys.USE_24_HOUR_CLOCK, enabled.toString())
    suspend fun setTopEdgeSystemShadeEnabled(enabled: Boolean) = upsertPref(PrefKeys.TOP_EDGE_SYSTEM_SHADE, enabled.toString())
    suspend fun setShowWidgetsOnTaskbar(enabled: Boolean) = upsertPref(PrefKeys.SHOW_WIDGETS_ON_TASKBAR, enabled.toString())
    suspend fun setShowTaskViewOnTaskbar(enabled: Boolean) = upsertPref(PrefKeys.SHOW_TASK_VIEW_ON_TASKBAR, enabled.toString())

    suspend fun setPerAppLaunchOverride(packageName: String, preference: AppRoutePreference) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            val raw = prefDao.getByKey(PrefKeys.PER_APP_LAUNCH_OVERRIDES)?.value
            val current = decodeAppLaunchOverrides(raw).toMutableMap()
            if (preference == AppRoutePreference.AUTO) current.remove(packageName) else current[packageName] = preference
            prefDao.upsert(
                AppPreferenceEntity(
                    PrefKeys.PER_APP_LAUNCH_OVERRIDES,
                    current.entries.joinToString("\n") { "${it.key}||${it.value.name}" }
                )
            )
        }
    }

    suspend fun setIsDarkTheme(isDark: Boolean) = upsertPref(PrefKeys.IS_DARK_THEME, isDark.toString())
    suspend fun setAutoArrangeDesktopIcons(enabled: Boolean) = upsertPref(PrefKeys.AUTO_ARRANGE_DESKTOP_ICONS, enabled.toString())
    suspend fun setAlignDesktopIconsToGrid(enabled: Boolean) = upsertPref(PrefKeys.ALIGN_DESKTOP_ICONS_TO_GRID, enabled.toString())

    suspend fun saveDesktopIconGridPositions(positions: Map<String, DesktopGridSlot>) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            workspaceDao.replaceGridSlots(
                positions.entries.map { (id, slot) ->
                    DesktopGridSlotEntity(id, slot.col.coerceAtLeast(0), slot.row.coerceAtLeast(0))
                }
            )
        }
    }

    suspend fun saveStickyNotes(notes: List<StickyNoteItem>) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            stickyDao.replaceAll(
                notes.map {
                    StickyNoteEntity(it.id, it.title, it.content, it.color.name, it.isPinnedToDesktop, it.updatedAt)
                }
            )
        }
    }

    suspend fun saveFocusTasks(tasks: List<FocusTaskItem>) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            focusDao.replaceAll(
                tasks.mapIndexed { idx, t -> FocusTaskEntity(t.id, t.title, t.isDone, idx) }
            )
        }
    }

    suspend fun setFocusCompletedToday(count: Int) =
        upsertPref(PrefKeys.FOCUS_COMPLETED_TODAY, count.coerceAtLeast(0).toString())

    suspend fun setTerminalFontSizeSp(sizeSp: Float) =
        upsertPref(PrefKeys.TERMINAL_FONT_SIZE_SP, sizeSp.coerceIn(8.5f, 18.0f).toString())

    suspend fun setExplorerViewMode(mode: ExplorerViewMode) =
        upsertPref(PrefKeys.EXPLORER_VIEW_MODE, mode.name)

    suspend fun setExplorerShowHidden(show: Boolean) =
        upsertPref(PrefKeys.EXPLORER_SHOW_HIDDEN, show.toString())

    // Editor Tabs Persistence (Notepad + DeskCode)
    suspend fun loadNotepadTabs(): Pair<List<NotepadTabItem>, String> {
        ensureMigrated()
        return withContext(Dispatchers.IO) {
            val rows = editorDao.getByKindOnce(PrefKeys.EDITOR_KIND_NOTEPAD)
            val tabs = rows.map {
                NotepadTabItem(
                    id = it.id,
                    title = it.title,
                    filePath = it.filePath,
                    content = it.content,
                    isDirty = it.isDirty
                )
            }
            val activeId = rows.firstOrNull { it.isActive }?.id ?: tabs.firstOrNull()?.id.orEmpty()
            tabs to activeId
        }
    }

    suspend fun saveNotepadTabs(tabs: List<NotepadTabItem>, activeId: String) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            editorDao.replaceByKind(
                PrefKeys.EDITOR_KIND_NOTEPAD,
                tabs.mapIndexed { idx, tab ->
                    EditorTabEntity(
                        id = tab.id,
                        editorKind = PrefKeys.EDITOR_KIND_NOTEPAD,
                        title = tab.title,
                        filePath = tab.filePath,
                        content = tab.content,
                        language = "text",
                        isDirty = tab.isDirty,
                        isActive = tab.id == activeId,
                        sortOrder = idx
                    )
                }
            )
        }
    }

    suspend fun loadCodeEditorTabs(): Pair<List<CodeEditorTabItem>, String> {
        ensureMigrated()
        return withContext(Dispatchers.IO) {
            val rows = editorDao.getByKindOnce(PrefKeys.EDITOR_KIND_CODE)
            val tabs = rows.map {
                CodeEditorTabItem(
                    id = it.id,
                    title = it.title,
                    filePath = it.filePath,
                    content = it.content,
                    language = it.language,
                    isDirty = it.isDirty
                )
            }
            val activeId = rows.firstOrNull { it.isActive }?.id ?: tabs.firstOrNull()?.id.orEmpty()
            tabs to activeId
        }
    }

    suspend fun saveCodeEditorTabs(tabs: List<CodeEditorTabItem>, activeId: String) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            editorDao.replaceByKind(
                PrefKeys.EDITOR_KIND_CODE,
                tabs.mapIndexed { idx, tab ->
                    EditorTabEntity(
                        id = tab.id,
                        editorKind = PrefKeys.EDITOR_KIND_CODE,
                        title = tab.title,
                        filePath = tab.filePath,
                        content = tab.content,
                        language = tab.language,
                        isDirty = tab.isDirty,
                        isActive = tab.id == activeId,
                        sortOrder = idx
                    )
                }
            )
        }
    }

    // Windows Terminal Tabs + Scrollback + Command History Persistence
    suspend fun loadTerminalTabs(): Pair<List<TerminalTabEntity>, String> {
        ensureMigrated()
        return withContext(Dispatchers.IO) {
            val rows = terminalDao.getTabsOnce()
            val activeId = rows.firstOrNull { it.isActive }?.id ?: rows.firstOrNull()?.id.orEmpty()
            rows to activeId
        }
    }

    suspend fun saveTerminalTabs(tabs: List<TerminalTabSession>, activeId: String) {
        ensureMigrated()
        withContext(Dispatchers.IO) {
            terminalDao.replaceTabs(
                tabs.mapIndexed { idx, tab ->
                    TerminalTabEntity(
                        id = tab.id,
                        title = tab.title,
                        profileName = tab.profile.name,
                        cwd = tab.cwd,
                        displayCwd = tab.displayCwd,
                        promptLabel = tab.promptLabel,
                        serializedLines = serializeAnsiLines(tab.lines.takeLast(120)),
                        isActive = tab.id == activeId,
                        sortOrder = idx
                    )
                }
            )
        }
    }

    suspend fun loadTerminalHistory(): List<String> {
        ensureMigrated()
        return withContext(Dispatchers.IO) {
            terminalDao.getHistoryCommandsOnce()
        }
    }

    suspend fun recordTerminalHistory(command: String) {
        val clean = command.trim()
        if (clean.isEmpty()) return
        ensureMigrated()
        withContext(Dispatchers.IO) {
            terminalDao.insertHistory(
                TerminalHistoryEntity(command = clean, executedAt = System.currentTimeMillis())
            )
            terminalDao.trimOldHistory()
        }
    }

    companion object {
        fun serializeAnsiLines(lines: List<AnsiTerminalLine>): String {
            val arr = JSONArray()
            lines.forEach { line ->
                val obj = JSONObject()
                obj.put("id", line.id)
                obj.put("raw", line.rawText)
                obj.put("ts", line.timestamp)
                if (line.isCompactHint) obj.put("h", true)
                val spansArr = JSONArray()
                line.spans.forEach { sp ->
                    val sObj = JSONObject()
                    sObj.put("t", sp.text)
                    sp.fgColorArgb?.let { sObj.put("fg", it) }
                    sp.bgColorArgb?.let { sObj.put("bg", it) }
                    if (sp.isBold) sObj.put("b", true)
                    if (sp.isItalic) sObj.put("i", true)
                    if (sp.isUnderline) sObj.put("u", true)
                    if (sp.isDim) sObj.put("d", true)
                    sp.linkUrl?.let { sObj.put("lnk", it) }
                    spansArr.put(sObj)
                }
                obj.put("sp", spansArr)
                arr.put(obj)
            }
            return arr.toString()
        }

        fun deserializeAnsiLines(json: String): List<AnsiTerminalLine> {
            if (json.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(json)
                val out = ArrayList<AnsiTerminalLine>(arr.length())
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id", UUID.randomUUID().toString())
                    val raw = obj.optString("raw", "")
                    val ts = obj.optLong("ts", System.currentTimeMillis())
                    val spArr = obj.optJSONArray("sp")
                    val spans = if (spArr != null) {
                        buildList(spArr.length()) {
                            for (j in 0 until spArr.length()) {
                                val sObj = spArr.getJSONObject(j)
                                add(
                                    AnsiSpan(
                                        text = sObj.optString("t", ""),
                                        fgColorArgb = if (sObj.has("fg")) sObj.getLong("fg") else null,
                                        bgColorArgb = if (sObj.has("bg")) sObj.getLong("bg") else null,
                                        isBold = sObj.optBoolean("b", false),
                                        isItalic = sObj.optBoolean("i", false),
                                        isUnderline = sObj.optBoolean("u", false),
                                        isDim = sObj.optBoolean("d", false),
                                        linkUrl = if (sObj.has("lnk")) sObj.getString("lnk") else null
                                    )
                                )
                            }
                        }
                    } else {
                        listOf(AnsiSpan(raw))
                    }
                    val isHint = obj.optBoolean("h", false)
                    out.add(AnsiTerminalLine(id = id, spans = spans, rawText = raw, timestamp = ts, isCompactHint = isHint))
                }
                out
            }.getOrDefault(emptyList())
        }
    }

    private fun decodeAppLaunchOverrides(raw: String?): Map<String, AppRoutePreference> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, AppRoutePreference>()
        raw.split("\n").forEach { line ->
            val p = line.split("||", limit = 2)
            if (p.size == 2) {
                val pref = runCatching { AppRoutePreference.valueOf(p[1]) }.getOrNull()
                if (pref != null && p[0].isNotBlank()) {
                    result[p[0]] = pref
                }
            }
        }
        return result
    }

    private fun decodeGroupPolicy(raw: String?): GroupPolicyState {
        if (raw.isNullOrBlank()) return GroupPolicyState()
        val p = raw.split("|")
        return GroupPolicyState(
            allowRunDialog = p.getOrNull(0)?.toBooleanStrictOrNull() ?: true,
            allowTerminal = p.getOrNull(1)?.toBooleanStrictOrNull() ?: true,
            allowTaskbarCustomization = p.getOrNull(2)?.toBooleanStrictOrNull() ?: true,
            requireVaultPin = p.getOrNull(3)?.toBooleanStrictOrNull() ?: true,
            allowFileDelete = p.getOrNull(4)?.toBooleanStrictOrNull() ?: true,
            allowZipArchive = p.getOrNull(5)?.toBooleanStrictOrNull() ?: true,
            allowGlobalFileIndex = p.getOrNull(6)?.toBooleanStrictOrNull() ?: true
        )
    }

    private fun decodeClipboard(raw: String?): List<ClipboardEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val p = line.split("||", limit = 4)
            if (p.size == 4) {
                ClipboardEntry(
                    id = p[0],
                    timestamp = p[1].toLongOrNull() ?: 0L,
                    isPinned = p[2].toBooleanStrictOrNull() ?: false,
                    text = p[3].replace("\\n", "\n")
                )
            } else null
        }
    }

    private fun decodeAlarms(raw: String?): List<ClockAlarmItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val p = line.split("||", limit = 5)
            if (p.size == 5) {
                ClockAlarmItem(
                    id = p[0],
                    hour = p[1].toIntOrNull() ?: 7,
                    minute = p[2].toIntOrNull() ?: 0,
                    isEnabled = p[3].toBooleanStrictOrNull() ?: true,
                    label = p[4]
                )
            } else null
        }
    }

    private fun decodeCalendarEvents(raw: String?): List<CalendarEventItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val p = line.split("||", limit = 4)
            if (p.size == 4) {
                CalendarEventItem(
                    id = p[0],
                    dateKey = p[1],
                    timeLabel = p[2],
                    title = p[3]
                )
            } else null
        }
    }

    private fun decodePinnedDesktopFiles(raw: String?): List<DesktopPinnedItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val p = line.split("||", limit = 5)
            if (p.size >= 4) {
                val isDir = p[3].toBooleanStrictOrNull() ?: false
                val cat = p.getOrNull(4)?.let { name ->
                    runCatching { FileMimeCategory.valueOf(name) }.getOrNull()
                } ?: if (isDir) FileMimeCategory.FOLDER else FileMimeCategory.OTHER
                DesktopPinnedItem(
                    id = p[0],
                    label = p[1],
                    path = p[2],
                    isDirectory = isDir,
                    category = cat
                )
            } else null
        }
    }

    private fun decodeGridPositions(raw: String?): Map<String, DesktopGridSlot> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, DesktopGridSlot>()
        raw.split("\n").forEach { line ->
            val p = line.split("||", limit = 3)
            if (p.size == 3) {
                val col = p[1].toIntOrNull()
                val row = p[2].toIntOrNull()
                if (p[0].isNotBlank() && col != null && row != null) {
                    result[p[0]] = DesktopGridSlot(col.coerceAtLeast(0), row.coerceAtLeast(0))
                }
            }
        }
        return result
    }

    private fun decodeStickyNotes(raw: String?): List<StickyNoteItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val p = line.split("||", limit = 6)
            if (p.size == 6) {
                StickyNoteItem(
                    id = p[0],
                    title = p[1],
                    color = runCatching { StickyNoteColor.valueOf(p[2]) }.getOrDefault(StickyNoteColor.YELLOW),
                    isPinnedToDesktop = p[3].toBooleanStrictOrNull() ?: false,
                    updatedAt = p[4].toLongOrNull() ?: 0L,
                    content = p[5].replace("\\n", "\n")
                )
            } else null
        }
    }

    private fun decodeFocusTasks(raw: String?): List<FocusTaskItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val p = line.split("||", limit = 3)
            if (p.size == 3) {
                FocusTaskItem(
                    id = p[0],
                    isDone = p[1].toBooleanStrictOrNull() ?: false,
                    title = p[2]
                )
            } else null
        }
    }
}
