package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AppPreferenceEntity::class,
        DesktopPinnedItemEntity::class,
        DesktopGridSlotEntity::class,
        StickyNoteEntity::class,
        FocusTaskEntity::class,
        ClipboardEntryEntity::class,
        ClockAlarmEntity::class,
        CalendarEventEntity::class,
        BookmarkEntity::class,
        EditorTabEntity::class,
        TerminalTabEntity::class,
        TerminalHistoryEntity::class,
        TermuxRepoEntity::class,
        TermuxPackageEntity::class,
        TermuxEnvVarEntity::class,
        TermuxAliasEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class DeskDroidDatabase : RoomDatabase() {
    abstract fun appPreferenceDao(): AppPreferenceDao
    abstract fun desktopWorkspaceDao(): DesktopWorkspaceDao
    abstract fun stickyNoteDao(): StickyNoteDao
    abstract fun focusTaskDao(): FocusTaskDao
    abstract fun clipboardEntryDao(): ClipboardEntryDao
    abstract fun clockAlarmDao(): ClockAlarmDao
    abstract fun calendarEventDao(): CalendarEventDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun editorTabDao(): EditorTabDao
    abstract fun terminalSessionDao(): TerminalSessionDao
    abstract fun termuxCatalogDao(): TermuxCatalogDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `termux_repos` (
                        `id` TEXT NOT NULL,
                        `url` TEXT NOT NULL,
                        `distribution` TEXT NOT NULL,
                        `component` TEXT NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        `lastSyncedAt` INTEGER NOT NULL,
                        `packageCount` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `termux_packages` (
                        `name` TEXT NOT NULL,
                        `version` TEXT NOT NULL,
                        `installedVersion` TEXT,
                        `section` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `sizeKb` INTEGER NOT NULL,
                        `installedSizeKb` INTEGER NOT NULL,
                        `dependenciesJson` TEXT NOT NULL,
                        `providesJson` TEXT NOT NULL,
                        `filenameUrl` TEXT NOT NULL,
                        `sha256` TEXT NOT NULL,
                        `homepage` TEXT NOT NULL,
                        `executionKind` TEXT NOT NULL,
                        `isCore` INTEGER NOT NULL,
                        `isInstalled` INTEGER NOT NULL,
                        `installedFilesJson` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`name`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `termux_env_vars` (
                        `key` TEXT NOT NULL,
                        `value` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`key`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `termux_aliases` (
                        `name` TEXT NOT NULL,
                        `command` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`name`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: DeskDroidDatabase? = null

        @Volatile
        private var INSTANCE_DB_PATH: String? = null

        fun getInstance(context: Context): DeskDroidDatabase {
            val appCtx = context.applicationContext
            val dbPath = runCatching { appCtx.getDatabasePath("deskdroid_os.db").absolutePath }.getOrDefault("deskdroid_os.db")
            val existing = INSTANCE
            if (existing != null && INSTANCE_DB_PATH == dbPath) {
                return existing
            }
            return synchronized(this) {
                val current = INSTANCE
                if (current != null && INSTANCE_DB_PATH == dbPath) {
                    current
                } else {
                    runCatching { current?.close() }
                    Room.databaseBuilder(
                        appCtx,
                        DeskDroidDatabase::class.java,
                        "deskdroid_os.db"
                    )
                        .addMigrations(MIGRATION_1_2)
                        .build()
                        .also {
                            INSTANCE = it
                            INSTANCE_DB_PATH = dbPath
                        }
                }
            }
        }
    }
}

