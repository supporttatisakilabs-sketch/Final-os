package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_preferences")
data class AppPreferenceEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Entity(tableName = "desktop_pinned_items")
data class DesktopPinnedItemEntity(
    @PrimaryKey val id: String,
    val label: String,
    val path: String,
    val isDirectory: Boolean,
    val categoryName: String,
    val sortOrder: Int
)

@Entity(tableName = "desktop_grid_slots")
data class DesktopGridSlotEntity(
    @PrimaryKey val shortcutId: String,
    val col: Int,
    val row: Int
)

@Entity(tableName = "sticky_notes")
data class StickyNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val colorName: String,
    val isPinnedToDesktop: Boolean,
    val updatedAt: Long
)

@Entity(tableName = "focus_tasks")
data class FocusTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val isDone: Boolean,
    val sortOrder: Int
)

@Entity(tableName = "clipboard_entries")
data class ClipboardEntryEntity(
    @PrimaryKey val id: String,
    val text: String,
    val timestamp: Long,
    val isPinned: Boolean
)

@Entity(tableName = "clock_alarms")
data class ClockAlarmEntity(
    @PrimaryKey val id: String,
    val hour: Int,
    val minute: Int,
    val label: String,
    val isEnabled: Boolean
)

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey val id: String,
    val dateKey: String,
    val title: String,
    val timeLabel: String
)

@Entity(tableName = "browser_bookmarks")
data class BookmarkEntity(
    @PrimaryKey val url: String,
    val title: String,
    val sortOrder: Int
)

@Entity(tableName = "editor_tabs")
data class EditorTabEntity(
    @PrimaryKey val id: String,
    val editorKind: String, // "NOTEPAD" or "CODE"
    val title: String,
    val filePath: String,
    val content: String,
    val language: String,
    val isDirty: Boolean,
    val isActive: Boolean,
    val sortOrder: Int
)

@Entity(tableName = "terminal_tabs")
data class TerminalTabEntity(
    @PrimaryKey val id: String,
    val title: String,
    val profileName: String,
    val cwd: String,
    val displayCwd: String,
    val promptLabel: String,
    val serializedLines: String,
    val isActive: Boolean,
    val sortOrder: Int
)

@Entity(tableName = "terminal_history")
data class TerminalHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val command: String,
    val executedAt: Long
)

@Entity(tableName = "termux_repos")
data class TermuxRepoEntity(
    @PrimaryKey val id: String,
    val url: String,
    val distribution: String,
    val component: String,
    val enabled: Boolean,
    val lastSyncedAt: Long,
    val packageCount: Int
)

@Entity(tableName = "termux_packages")
data class TermuxPackageEntity(
    @PrimaryKey val name: String,
    val version: String,
    val installedVersion: String?,
    val section: String,
    val description: String,
    val sizeKb: Int,
    val installedSizeKb: Int,
    val dependenciesJson: String,
    val providesJson: String,
    val filenameUrl: String,
    val sha256: String,
    val homepage: String,
    val executionKind: String,
    val isCore: Boolean,
    val isInstalled: Boolean,
    val installedFilesJson: String,
    val updatedAt: Long
)

@Entity(tableName = "termux_env_vars")
data class TermuxEnvVarEntity(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAt: Long
)

@Entity(tableName = "termux_aliases")
data class TermuxAliasEntity(
    @PrimaryKey val name: String,
    val command: String,
    val updatedAt: Long
)

