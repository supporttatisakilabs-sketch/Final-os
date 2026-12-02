package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AppPreferenceDao {
    @Query("SELECT * FROM app_preferences")
    fun observeAll(): Flow<List<AppPreferenceEntity>>

    @Query("SELECT * FROM app_preferences WHERE `key` = :key LIMIT 1")
    suspend fun getByKey(key: String): AppPreferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: AppPreferenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<AppPreferenceEntity>)
}

@Dao
interface DesktopWorkspaceDao {
    @Query("SELECT * FROM desktop_pinned_items ORDER BY sortOrder ASC")
    fun observePinnedItems(): Flow<List<DesktopPinnedItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPinnedItems(items: List<DesktopPinnedItemEntity>)

    @Query("DELETE FROM desktop_pinned_items")
    suspend fun clearPinnedItems()

    @Transaction
    suspend fun replacePinnedItems(items: List<DesktopPinnedItemEntity>) {
        clearPinnedItems()
        if (items.isNotEmpty()) insertPinnedItems(items)
    }

    @Query("SELECT * FROM desktop_grid_slots")
    fun observeGridSlots(): Flow<List<DesktopGridSlotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGridSlots(slots: List<DesktopGridSlotEntity>)

    @Query("DELETE FROM desktop_grid_slots")
    suspend fun clearGridSlots()

    @Transaction
    suspend fun replaceGridSlots(slots: List<DesktopGridSlotEntity>) {
        clearGridSlots()
        if (slots.isNotEmpty()) insertGridSlots(slots)
    }
}

@Dao
interface StickyNoteDao {
    @Query("SELECT * FROM sticky_notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<StickyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notes: List<StickyNoteEntity>)

    @Query("DELETE FROM sticky_notes")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(notes: List<StickyNoteEntity>) {
        clearAll()
        if (notes.isNotEmpty()) insertAll(notes)
    }
}

@Dao
interface FocusTaskDao {
    @Query("SELECT * FROM focus_tasks ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<FocusTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<FocusTaskEntity>)

    @Query("DELETE FROM focus_tasks")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(tasks: List<FocusTaskEntity>) {
        clearAll()
        if (tasks.isNotEmpty()) insertAll(tasks)
    }
}

@Dao
interface ClipboardEntryDao {
    @Query("SELECT * FROM clipboard_entries ORDER BY isPinned DESC, timestamp DESC")
    fun observeAll(): Flow<List<ClipboardEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<ClipboardEntryEntity>)

    @Query("DELETE FROM clipboard_entries")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(entries: List<ClipboardEntryEntity>) {
        clearAll()
        if (entries.isNotEmpty()) insertAll(entries)
    }
}

@Dao
interface ClockAlarmDao {
    @Query("SELECT * FROM clock_alarms ORDER BY hour ASC, minute ASC")
    fun observeAll(): Flow<List<ClockAlarmEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(alarms: List<ClockAlarmEntity>)

    @Query("DELETE FROM clock_alarms")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(alarms: List<ClockAlarmEntity>) {
        clearAll()
        if (alarms.isNotEmpty()) insertAll(alarms)
    }
}

@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY dateKey ASC, timeLabel ASC")
    fun observeAll(): Flow<List<CalendarEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<CalendarEventEntity>)

    @Query("DELETE FROM calendar_events")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(events: List<CalendarEventEntity>) {
        clearAll()
        if (events.isNotEmpty()) insertAll(events)
    }
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM browser_bookmarks ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM browser_bookmarks ORDER BY sortOrder ASC")
    suspend fun getAllOnce(): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bookmarks: List<BookmarkEntity>)

    @Query("DELETE FROM browser_bookmarks")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(bookmarks: List<BookmarkEntity>) {
        clearAll()
        if (bookmarks.isNotEmpty()) insertAll(bookmarks)
    }
}

@Dao
interface EditorTabDao {
    @Query("SELECT * FROM editor_tabs WHERE editorKind = :kind ORDER BY sortOrder ASC")
    fun observeByKind(kind: String): Flow<List<EditorTabEntity>>

    @Query("SELECT * FROM editor_tabs WHERE editorKind = :kind ORDER BY sortOrder ASC")
    suspend fun getByKindOnce(kind: String): List<EditorTabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tabs: List<EditorTabEntity>)

    @Query("DELETE FROM editor_tabs WHERE editorKind = :kind")
    suspend fun clearByKind(kind: String)

    @Transaction
    suspend fun replaceByKind(kind: String, tabs: List<EditorTabEntity>) {
        clearByKind(kind)
        if (tabs.isNotEmpty()) insertAll(tabs)
    }
}

@Dao
interface TerminalSessionDao {
    @Query("SELECT * FROM terminal_tabs ORDER BY sortOrder ASC")
    suspend fun getTabsOnce(): List<TerminalTabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTabs(tabs: List<TerminalTabEntity>)

    @Query("DELETE FROM terminal_tabs")
    suspend fun clearTabs()

    @Transaction
    suspend fun replaceTabs(tabs: List<TerminalTabEntity>) {
        clearTabs()
        if (tabs.isNotEmpty()) insertTabs(tabs)
    }

    @Query("SELECT command FROM terminal_history ORDER BY id ASC LIMIT 500")
    suspend fun getHistoryCommandsOnce(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: TerminalHistoryEntity)

    @Query("DELETE FROM terminal_history WHERE id NOT IN (SELECT id FROM terminal_history ORDER BY id DESC LIMIT 500)")
    suspend fun trimOldHistory()

    @Query("DELETE FROM terminal_history")
    suspend fun clearHistory()
}

@Dao
interface TermuxCatalogDao {
    @Query("SELECT * FROM termux_repos ORDER BY id ASC")
    fun observeRepos(): Flow<List<TermuxRepoEntity>>

    @Query("SELECT * FROM termux_repos ORDER BY id ASC")
    suspend fun getReposOnce(): List<TermuxRepoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRepo(repo: TermuxRepoEntity)

    @Query("SELECT * FROM termux_packages ORDER BY name ASC")
    fun observePackages(): Flow<List<TermuxPackageEntity>>

    @Query("SELECT * FROM termux_packages ORDER BY name ASC")
    suspend fun getAllPackagesOnce(): List<TermuxPackageEntity>

    @Query("SELECT * FROM termux_packages WHERE isInstalled = 1 ORDER BY name ASC")
    suspend fun getInstalledPackagesOnce(): List<TermuxPackageEntity>

    @Query("SELECT * FROM termux_packages WHERE name = :name LIMIT 1")
    suspend fun getPackageByName(name: String): TermuxPackageEntity?

    @Query("SELECT * FROM termux_packages WHERE name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR providesJson LIKE '%' || :query || '%' ORDER BY isInstalled DESC, name ASC LIMIT :limit")
    suspend fun searchPackages(query: String, limit: Int = 200): List<TermuxPackageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPackages(packages: List<TermuxPackageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPackage(pkg: TermuxPackageEntity)

    @Query("DELETE FROM termux_packages")
    suspend fun clearAllPackages()

    @Transaction
    suspend fun replaceCatalogInChunks(packages: List<TermuxPackageEntity>) {
        clearAllPackages()
        packages.chunked(250).forEach { chunk ->
            upsertPackages(chunk)
        }
    }

    @Query("SELECT * FROM termux_env_vars ORDER BY key ASC")
    fun observeEnvVars(): Flow<List<TermuxEnvVarEntity>>

    @Query("SELECT * FROM termux_env_vars ORDER BY key ASC")
    suspend fun getEnvVarsOnce(): List<TermuxEnvVarEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEnvVar(entry: TermuxEnvVarEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEnvVars(entries: List<TermuxEnvVarEntity>)

    @Query("DELETE FROM termux_env_vars WHERE `key` = :key")
    suspend fun deleteEnvVar(key: String)

    @Query("SELECT * FROM termux_aliases ORDER BY name ASC")
    fun observeAliases(): Flow<List<TermuxAliasEntity>>

    @Query("SELECT * FROM termux_aliases ORDER BY name ASC")
    suspend fun getAliasesOnce(): List<TermuxAliasEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlias(entry: TermuxAliasEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAliases(entries: List<TermuxAliasEntity>)

    @Query("DELETE FROM termux_aliases WHERE name = :name")
    suspend fun deleteAlias(name: String)
}

