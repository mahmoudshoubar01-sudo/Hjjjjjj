package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        VirtualDeviceEntity::class,
        VirtualAppEntity::class,
        ContactEntity::class,
        CallLogEntity::class,
        MessageEntity::class,
        NoteEntity::class,
        CalendarEventEntity::class,
        AlarmEntity::class,
        VirtualFileEntity::class,
        DownloadEntity::class,
        BookmarkEntity::class,
        BackupSnapshotEntity::class,
        SyncQueueEntity::class,
        ActivityLogEntity::class,
        SystemImageEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class VirtualOsDatabase : RoomDatabase() {
    abstract fun dao(): VirtualOsDao

    companion object {
        const val DB_NAME = "virtual_android_17.db"

        /**
         * Explicit non-destructive SQLite3 migration from v1 to v2:
         * - Creates activity_logs and system_images tables.
         * - Creates performance indexes across device-scoped tables.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `activity_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `deviceId` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `detail` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `system_images` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `deviceId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `androidVersion` TEXT NOT NULL,
                        `architecture` TEXT NOT NULL,
                        `localPath` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                // Indexes for fast isolated device queries
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_virtual_devices_lastActiveAt` ON `virtual_devices` (`lastActiveAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_virtual_apps_deviceId` ON `virtual_apps` (`deviceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_virtual_apps_deviceId_appId` ON `virtual_apps` (`deviceId`, `appId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_contacts_deviceId` ON `contacts` (`deviceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_call_logs_deviceId_timestamp` ON `call_logs` (`deviceId`, `timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_messages_deviceId_threadAddress` ON `messages` (`deviceId`, `threadAddress`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_deviceId_updatedAt` ON `notes` (`deviceId`, `updatedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_calendar_events_deviceId_dateKey` ON `calendar_events` (`deviceId`, `dateKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarms_deviceId` ON `alarms` (`deviceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_virtual_files_deviceId_relativeFolder` ON `virtual_files` (`deviceId`, `relativeFolder`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_downloads_deviceId_status` ON `downloads` (`deviceId`, `status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookmarks_deviceId` ON `bookmarks` (`deviceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_backup_snapshots_deviceId_createdAt` ON `backup_snapshots` (`deviceId`, `createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sync_queue_deviceId_status` ON `sync_queue` (`deviceId`, `status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_activity_logs_deviceId_timestamp` ON `activity_logs` (`deviceId`, `timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_system_images_deviceId` ON `system_images` (`deviceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_system_images_addedAt` ON `system_images` (`addedAt`)")
            }
        }

        @Volatile
        private var INSTANCE: VirtualOsDatabase? = null

        fun getInstance(context: Context): VirtualOsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VirtualOsDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
