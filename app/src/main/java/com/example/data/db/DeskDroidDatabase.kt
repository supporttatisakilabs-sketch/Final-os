package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
        TerminalHistoryEntity::class
    ],
    version = 1,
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

    companion object {
        @Volatile
        private var INSTANCE: DeskDroidDatabase? = null

        fun getInstance(context: Context): DeskDroidDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DeskDroidDatabase::class.java,
                    "deskdroid_os.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
