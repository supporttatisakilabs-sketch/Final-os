package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppRoutePreference
import com.example.model.BrowserBookmark
import com.example.model.CalendarEventItem
import com.example.model.ClipboardEntry
import com.example.model.ClockAlarmItem
import com.example.model.DesktopIconSize
import com.example.model.DesktopPinnedItem
import com.example.model.DesktopPreferencesState
import com.example.model.FileMimeCategory
import com.example.model.GroupPolicyState
import com.example.model.OrientationPreference
import com.example.model.TrackpadSide
import com.example.model.Win11AccentPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.deskDroidDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "deskdroid_os_prefs"
)

class DesktopPreferencesRepository(private val context: Context) {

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
    }

    val preferencesFlow: Flow<DesktopPreferencesState> = context.deskDroidDataStore.data.map { prefs ->
        val defaultState = DesktopPreferencesState()
        val bookmarksRaw = prefs[Keys.BOOKMARKS_SERIALIZED]
        val bookmarks = if (bookmarksRaw.isNullOrBlank()) {
            defaultState.bookmarks
        } else {
            bookmarksRaw.split("\n").mapNotNull { line ->
                val parts = line.split("||", limit = 2)
                if (parts.size == 2) BrowserBookmark(parts[0], parts[1]) else null
            }.ifEmpty { defaultState.bookmarks }
        }

        val trackpadSide = runCatching {
            TrackpadSide.valueOf(prefs[Keys.TRACKPAD_SIDE] ?: TrackpadSide.RIGHT.name)
        }.getOrDefault(TrackpadSide.RIGHT)

        val orientation = runCatching {
            OrientationPreference.valueOf(
                prefs[Keys.ORIENTATION_PREF] ?: OrientationPreference.LANDSCAPE.name
            )
        }.getOrDefault(OrientationPreference.LANDSCAPE)

        val iconSize = runCatching {
            DesktopIconSize.valueOf(prefs[Keys.ICON_SIZE] ?: DesktopIconSize.MEDIUM.name)
        }.getOrDefault(DesktopIconSize.MEDIUM)

        val clipboardEntries = decodeClipboard(prefs[Keys.CLIPBOARD_SERIALIZED])
        val clockAlarms = decodeAlarms(prefs[Keys.ALARMS_SERIALIZED])
        val calendarEvents = decodeCalendarEvents(prefs[Keys.CALENDAR_EVENTS_SERIALIZED])
        val pinnedDesktopFiles = decodePinnedDesktopFiles(prefs[Keys.PINNED_DESKTOP_FILES])
        val desktopIconOrder = prefs[Keys.DESKTOP_ICON_ORDER]
            ?.split("\n")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        DesktopPreferencesState(
            pinnedPackages = prefs[Keys.PINNED_PACKAGES] ?: emptySet(),
            pinnedDesktopFiles = pinnedDesktopFiles,
            desktopIconOrder = desktopIconOrder,
            bookmarks = bookmarks,
            notepadText = prefs[Keys.NOTEPAD_TEXT] ?: defaultState.notepadText,
            notepadPath = prefs[Keys.NOTEPAD_PATH] ?: "",
            trackpadSide = trackpadSide,
            trackpadSensitivity = prefs[Keys.TRACKPAD_SENSITIVITY] ?: 1.75f,
            floatingMouseScale = (prefs[Keys.FLOATING_MOUSE_SCALE] ?: 1.0f).coerceIn(0.65f, 1.65f),
            floatingMouseXFraction = (prefs[Keys.FLOATING_MOUSE_POS_X] ?: 0.96f).coerceIn(0f, 1f),
            floatingMouseYFraction = (prefs[Keys.FLOATING_MOUSE_POS_Y] ?: 0.92f).coerceIn(0f, 1f),
            isFloatingMouseLocked = prefs[Keys.FLOATING_MOUSE_LOCKED] ?: false,
            isFloatingMouseVisible = prefs[Keys.FLOATING_MOUSE_VISIBLE] ?: true,
            scrollInactiveWindows = prefs[Keys.SCROLL_INACTIVE_WINDOWS] ?: true,
            swapMouseButtons = prefs[Keys.SWAP_MOUSE_BUTTONS] ?: false,
            enhancePointerPrecision = prefs[Keys.ENHANCE_POINTER_PRECISION] ?: true,
            strictMouseOnlyMode = prefs[Keys.STRICT_MOUSE_ONLY_MODE] ?: false,
            snapCursorToDefaultButton = prefs[Keys.SNAP_CURSOR_DEFAULT_BTN] ?: true,
            showPointerTrails = prefs[Keys.SHOW_POINTER_TRAILS] ?: false,
            orientationPreference = orientation,
            wallpaperVariant = prefs[Keys.WALLPAPER_VARIANT] ?: 0,
            strictLockOnStart = prefs[Keys.STRICT_LOCK_ON_START] ?: true,
            insideOnlyMode = if (prefs[Keys.APP_LAUNCH_UNLOCKED_V2] == true) {
                prefs[Keys.INSIDE_ONLY_MODE] ?: false
            } else {
                false
            },
            requireMandatoryLockGate = prefs[Keys.REQUIRE_MANDATORY_LOCK_GATE] ?: true,
            nightLightEnabled = prefs[Keys.NIGHT_LIGHT_ENABLED] ?: false,
            iconSize = iconSize,
            pcUserName = prefs[Keys.PC_USER_NAME] ?: "Admin PC",
            shutdownPin = prefs[Keys.SHUTDOWN_PIN] ?: "",
            clipboardEntries = clipboardEntries,
            clockAlarms = clockAlarms,
            calendarEvents = calendarEvents,
            showBatteryPercentage = prefs[Keys.SHOW_BATTERY_PCT] ?: true,
            taskbarLeftAligned = prefs[Keys.TASKBAR_LEFT_ALIGNED] ?: false,
            showQuickShortcutBar = prefs[Keys.SHOW_QUICK_SHORTCUT_BAR] ?: false,
            enableWin11Sounds = prefs[Keys.ENABLE_WIN11_SOUNDS] ?: true,
            groupPolicy = decodeGroupPolicy(prefs[Keys.GROUP_POLICY_SERIALIZED]),
            vaultPinHash = prefs[Keys.VAULT_PIN_HASH] ?: "",
            accentPreset = runCatching {
                Win11AccentPreset.valueOf(prefs[Keys.ACCENT_PRESET] ?: Win11AccentPreset.BLUE.name)
            }.getOrDefault(Win11AccentPreset.BLUE),
            wheelScrollLines = (prefs[Keys.WHEEL_SCROLL_LINES] ?: 3).coerceIn(1, 8),
            use24HourClock = prefs[Keys.USE_24_HOUR_CLOCK] ?: false,
            topEdgeSystemShadeEnabled = prefs[Keys.TOP_EDGE_SYSTEM_SHADE] ?: true,
            showWidgetsOnTaskbar = prefs[Keys.SHOW_WIDGETS_ON_TASKBAR] ?: true,
            showTaskViewOnTaskbar = prefs[Keys.SHOW_TASK_VIEW_ON_TASKBAR] ?: true,
            perAppLaunchOverrides = decodeAppLaunchOverrides(prefs[Keys.PER_APP_LAUNCH_OVERRIDES])
        )
    }

    suspend fun togglePinnedPackage(packageName: String) {
        context.deskDroidDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES] ?: emptySet()
            prefs[Keys.PINNED_PACKAGES] = if (packageName in current) {
                current - packageName
            } else {
                current + packageName
            }
        }
    }

    suspend fun pinPackage(packageName: String) {
        context.deskDroidDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES] ?: emptySet()
            if (packageName !in current) {
                prefs[Keys.PINNED_PACKAGES] = current + packageName
            }
        }
    }

    suspend fun savePinnedDesktopFiles(items: List<DesktopPinnedItem>) {
        context.deskDroidDataStore.edit { prefs ->
            prefs[Keys.PINNED_DESKTOP_FILES] = items.joinToString("\n") { item ->
                val cleanLabel = item.label.replace("\n", " ").replace("||", " ")
                val cleanPath = item.path.replace("\n", " ").replace("||", " ")
                "${item.id}||$cleanLabel||$cleanPath||${item.isDirectory}||${item.category.name}"
            }
        }
    }

    suspend fun saveDesktopIconOrder(order: List<String>) {
        context.deskDroidDataStore.edit { prefs ->
            prefs[Keys.DESKTOP_ICON_ORDER] = order.distinct().joinToString("\n")
        }
    }

    suspend fun addBookmark(bookmark: BrowserBookmark) {
        context.deskDroidDataStore.edit { prefs ->
            val existing = prefs[Keys.BOOKMARKS_SERIALIZED]
            val currentList = if (existing.isNullOrBlank()) {
                DesktopPreferencesState().bookmarks
            } else {
                existing.split("\n").mapNotNull { line ->
                    val parts = line.split("||", limit = 2)
                    if (parts.size == 2) BrowserBookmark(parts[0], parts[1]) else null
                }
            }.filterNot { it.url == bookmark.url }
            val updated = (listOf(bookmark) + currentList).take(12)
            prefs[Keys.BOOKMARKS_SERIALIZED] = updated.joinToString("\n") { "${it.title}||${it.url}" }
        }
    }

    suspend fun saveNotepad(text: String, path: String) {
        context.deskDroidDataStore.edit { prefs ->
            prefs[Keys.NOTEPAD_TEXT] = text
            prefs[Keys.NOTEPAD_PATH] = path
        }
    }

    suspend fun setTrackpadSide(side: TrackpadSide) {
        context.deskDroidDataStore.edit { it[Keys.TRACKPAD_SIDE] = side.name }
    }

    suspend fun setTrackpadSensitivity(value: Float) {
        context.deskDroidDataStore.edit { it[Keys.TRACKPAD_SENSITIVITY] = value.coerceIn(0.8f, 3.2f) }
    }

    suspend fun setFloatingMouseScale(scale: Float) {
        context.deskDroidDataStore.edit { it[Keys.FLOATING_MOUSE_SCALE] = scale.coerceIn(0.65f, 1.65f) }
    }

    suspend fun setFloatingMousePosition(xFraction: Float, yFraction: Float) {
        context.deskDroidDataStore.edit { prefs ->
            prefs[Keys.FLOATING_MOUSE_POS_X] = xFraction.coerceIn(0f, 1f)
            prefs[Keys.FLOATING_MOUSE_POS_Y] = yFraction.coerceIn(0f, 1f)
        }
    }

    suspend fun setFloatingMouseLocked(locked: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.FLOATING_MOUSE_LOCKED] = locked }
    }

    suspend fun setFloatingMouseVisible(visible: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.FLOATING_MOUSE_VISIBLE] = visible }
    }

    suspend fun setScrollInactiveWindows(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.SCROLL_INACTIVE_WINDOWS] = enabled }
    }

    suspend fun setSwapMouseButtons(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.SWAP_MOUSE_BUTTONS] = enabled }
    }

    suspend fun setEnhancePointerPrecision(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.ENHANCE_POINTER_PRECISION] = enabled }
    }

    suspend fun setStrictMouseOnlyMode(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.STRICT_MOUSE_ONLY_MODE] = enabled }
    }

    suspend fun setSnapCursorToDefaultButton(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.SNAP_CURSOR_DEFAULT_BTN] = enabled }
    }

    suspend fun setShowPointerTrails(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.SHOW_POINTER_TRAILS] = enabled }
    }

    suspend fun setOrientationPreference(pref: OrientationPreference) {
        context.deskDroidDataStore.edit { it[Keys.ORIENTATION_PREF] = pref.name }
    }

    suspend fun setWallpaperVariant(variant: Int) {
        context.deskDroidDataStore.edit { it[Keys.WALLPAPER_VARIANT] = variant }
    }

    suspend fun setStrictLockOnStart(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.STRICT_LOCK_ON_START] = enabled }
    }

    suspend fun setInsideOnlyMode(enabled: Boolean) {
        context.deskDroidDataStore.edit {
            it[Keys.INSIDE_ONLY_MODE] = enabled
            it[Keys.APP_LAUNCH_UNLOCKED_V2] = true
        }
    }

    suspend fun setRequireMandatoryLockGate(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.REQUIRE_MANDATORY_LOCK_GATE] = enabled }
    }

    suspend fun setNightLightEnabled(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.NIGHT_LIGHT_ENABLED] = enabled }
    }

    suspend fun setIconSize(size: DesktopIconSize) {
        context.deskDroidDataStore.edit { it[Keys.ICON_SIZE] = size.name }
    }

    suspend fun setPcUserName(name: String) {
        context.deskDroidDataStore.edit { it[Keys.PC_USER_NAME] = name.ifBlank { "Admin PC" } }
    }

    suspend fun setShutdownPin(pin: String) {
        context.deskDroidDataStore.edit { it[Keys.SHUTDOWN_PIN] = pin.trim() }
    }

    suspend fun saveClipboardEntries(entries: List<ClipboardEntry>) {
        context.deskDroidDataStore.edit { prefs ->
            prefs[Keys.CLIPBOARD_SERIALIZED] = entries.take(25).joinToString("\n") { entry ->
                val encodedText = entry.text.replace("\n", "\\n").replace("||", " | ")
                "${entry.id}||${entry.timestamp}||${entry.isPinned}||$encodedText"
            }
        }
    }

    suspend fun saveClockAlarms(alarms: List<ClockAlarmItem>) {
        context.deskDroidDataStore.edit { prefs ->
            prefs[Keys.ALARMS_SERIALIZED] = alarms.joinToString("\n") { alarm ->
                val cleanLabel = alarm.label.replace("\n", " ").replace("||", " ")
                "${alarm.id}||${alarm.hour}||${alarm.minute}||${alarm.isEnabled}||$cleanLabel"
            }
        }
    }

    suspend fun saveCalendarEvents(events: List<CalendarEventItem>) {
        context.deskDroidDataStore.edit { prefs ->
            prefs[Keys.CALENDAR_EVENTS_SERIALIZED] = events.joinToString("\n") { ev ->
                val cleanTitle = ev.title.replace("\n", " ").replace("||", " ")
                val cleanTime = ev.timeLabel.replace("\n", " ").replace("||", " ")
                "${ev.id}||${ev.dateKey}||$cleanTime||$cleanTitle"
            }
        }
    }

    suspend fun setShowBatteryPercentage(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.SHOW_BATTERY_PCT] = enabled }
    }

    suspend fun setTaskbarLeftAligned(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.TASKBAR_LEFT_ALIGNED] = enabled }
    }

    suspend fun setShowQuickShortcutBar(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.SHOW_QUICK_SHORTCUT_BAR] = enabled }
    }

    suspend fun setEnableWin11Sounds(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.ENABLE_WIN11_SOUNDS] = enabled }
    }

    suspend fun saveGroupPolicy(policy: GroupPolicyState) {
        context.deskDroidDataStore.edit { prefs ->
            prefs[Keys.GROUP_POLICY_SERIALIZED] = listOf(
                policy.allowRunDialog,
                policy.allowTerminal,
                policy.allowTaskbarCustomization,
                policy.requireVaultPin,
                policy.allowFileDelete,
                policy.allowZipArchive,
                policy.allowGlobalFileIndex
            ).joinToString("|")
        }
    }

    suspend fun setVaultPinHash(hash: String) {
        context.deskDroidDataStore.edit { it[Keys.VAULT_PIN_HASH] = hash }
    }

    suspend fun setAccentPreset(preset: Win11AccentPreset) {
        context.deskDroidDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun setWheelScrollLines(lines: Int) {
        context.deskDroidDataStore.edit { it[Keys.WHEEL_SCROLL_LINES] = lines.coerceIn(1, 8) }
    }

    suspend fun setUse24HourClock(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.USE_24_HOUR_CLOCK] = enabled }
    }

    suspend fun setTopEdgeSystemShadeEnabled(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.TOP_EDGE_SYSTEM_SHADE] = enabled }
    }

    suspend fun setShowWidgetsOnTaskbar(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.SHOW_WIDGETS_ON_TASKBAR] = enabled }
    }

    suspend fun setShowTaskViewOnTaskbar(enabled: Boolean) {
        context.deskDroidDataStore.edit { it[Keys.SHOW_TASK_VIEW_ON_TASKBAR] = enabled }
    }

    suspend fun setPerAppLaunchOverride(packageName: String, preference: AppRoutePreference) {
        context.deskDroidDataStore.edit { prefs ->
            val current = decodeAppLaunchOverrides(prefs[Keys.PER_APP_LAUNCH_OVERRIDES]).toMutableMap()
            if (preference == AppRoutePreference.AUTO) {
                current.remove(packageName)
            } else {
                current[packageName] = preference
            }
            prefs[Keys.PER_APP_LAUNCH_OVERRIDES] = current.entries.joinToString("\n") { "${it.key}||${it.value.name}" }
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
}
