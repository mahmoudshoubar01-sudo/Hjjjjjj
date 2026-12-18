package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VirtualOsDao {
    // Devices
    @Query("SELECT * FROM virtual_devices ORDER BY lastActiveAt DESC")
    fun observeDevices(): Flow<List<VirtualDeviceEntity>>

    @Query("SELECT * FROM virtual_devices WHERE id = :deviceId LIMIT 1")
    suspend fun getDeviceById(deviceId: String): VirtualDeviceEntity?

    @Query("SELECT * FROM virtual_devices")
    suspend fun getAllDevicesOnce(): List<VirtualDeviceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevice(device: VirtualDeviceEntity)

    @Query("DELETE FROM virtual_devices WHERE id = :deviceId")
    suspend fun deleteDeviceById(deviceId: String)

    // Apps
    @Query("SELECT * FROM virtual_apps WHERE deviceId = :deviceId ORDER BY isBuiltIn DESC, label ASC")
    fun observeApps(deviceId: String): Flow<List<VirtualAppEntity>>

    @Query("SELECT * FROM virtual_apps WHERE deviceId = :deviceId")
    suspend fun getAppsOnce(deviceId: String): List<VirtualAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApps(apps: List<VirtualAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApp(app: VirtualAppEntity)

    @Update
    suspend fun updateApp(app: VirtualAppEntity)

    @Query("DELETE FROM virtual_apps WHERE rowId = :rowId")
    suspend fun deleteAppRow(rowId: Long)

    @Query("DELETE FROM virtual_apps WHERE deviceId = :deviceId")
    suspend fun deleteAppsForDevice(deviceId: String)

    // Contacts
    @Query("SELECT * FROM contacts WHERE deviceId = :deviceId ORDER BY isFavorite DESC, name ASC")
    fun observeContacts(deviceId: String): Flow<List<ContactEntity>>

    @Query("SELECT * FROM contacts WHERE deviceId = :deviceId")
    suspend fun getContactsOnce(deviceId: String): List<ContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContact(contact: ContactEntity): Long

    @Query("DELETE FROM contacts WHERE id = :id")
    suspend fun deleteContact(id: Long)

    @Query("DELETE FROM contacts WHERE deviceId = :deviceId")
    suspend fun deleteContactsForDevice(deviceId: String)

    // Call logs
    @Query("SELECT * FROM call_logs WHERE deviceId = :deviceId ORDER BY timestamp DESC")
    fun observeCallLogs(deviceId: String): Flow<List<CallLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCallLog(log: CallLogEntity)

    @Query("DELETE FROM call_logs WHERE deviceId = :deviceId")
    suspend fun deleteCallLogsForDevice(deviceId: String)

    // Messages
    @Query("SELECT * FROM messages WHERE deviceId = :deviceId ORDER BY timestamp ASC")
    fun observeMessages(deviceId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE deviceId = :deviceId")
    suspend fun getMessagesOnce(deviceId: String): List<MessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Query("DELETE FROM messages WHERE deviceId = :deviceId AND threadAddress = :threadAddress")
    suspend fun deleteThread(deviceId: String, threadAddress: String)

    @Query("DELETE FROM messages WHERE deviceId = :deviceId")
    suspend fun deleteMessagesForDevice(deviceId: String)

    // Notes
    @Query("SELECT * FROM notes WHERE deviceId = :deviceId ORDER BY isPinned DESC, updatedAt DESC")
    fun observeNotes(deviceId: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE deviceId = :deviceId")
    suspend fun getNotesOnce(deviceId: String): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    @Query("DELETE FROM notes WHERE deviceId = :deviceId")
    suspend fun deleteNotesForDevice(deviceId: String)

    // Calendar
    @Query("SELECT * FROM calendar_events WHERE deviceId = :deviceId ORDER BY dateKey ASC, timeLabel ASC")
    fun observeEvents(deviceId: String): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events WHERE deviceId = :deviceId")
    suspend fun getEventsOnce(deviceId: String): List<CalendarEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(event: CalendarEventEntity)

    @Query("DELETE FROM calendar_events WHERE id = :id")
    suspend fun deleteEvent(id: Long)

    @Query("DELETE FROM calendar_events WHERE deviceId = :deviceId")
    suspend fun deleteEventsForDevice(deviceId: String)

    // Alarms
    @Query("SELECT * FROM alarms WHERE deviceId = :deviceId ORDER BY hour ASC, minute ASC")
    fun observeAlarms(deviceId: String): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE deviceId = :deviceId")
    suspend fun getAlarmsOnce(deviceId: String): List<AlarmEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(alarm: AlarmEntity): Long

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteAlarm(id: Long)

    @Query("DELETE FROM alarms WHERE deviceId = :deviceId")
    suspend fun deleteAlarmsForDevice(deviceId: String)

    // Virtual Files
    @Query("SELECT * FROM virtual_files WHERE deviceId = :deviceId ORDER BY createdAt DESC")
    fun observeFiles(deviceId: String): Flow<List<VirtualFileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: VirtualFileEntity)

    @Query("DELETE FROM virtual_files WHERE id = :id")
    suspend fun deleteFile(id: Long)

    @Query("DELETE FROM virtual_files WHERE deviceId = :deviceId")
    suspend fun deleteFilesForDevice(deviceId: String)

    // Downloads
    @Query("SELECT * FROM downloads WHERE deviceId = :deviceId ORDER BY createdAt DESC")
    fun observeDownloads(deviceId: String): Flow<List<DownloadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownload(download: DownloadEntity): Long

    @Update
    suspend fun updateDownload(download: DownloadEntity)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteDownload(id: Long)

    @Query("DELETE FROM downloads WHERE deviceId = :deviceId")
    suspend fun deleteDownloadsForDevice(deviceId: String)

    // Bookmarks
    @Query("SELECT * FROM bookmarks WHERE deviceId = :deviceId ORDER BY createdAt DESC")
    fun observeBookmarks(deviceId: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("DELETE FROM bookmarks WHERE deviceId = :deviceId")
    suspend fun deleteBookmarksForDevice(deviceId: String)

    // Backups
    @Query("SELECT * FROM backup_snapshots WHERE deviceId = :deviceId ORDER BY createdAt DESC")
    fun observeBackups(deviceId: String): Flow<List<BackupSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackup(backup: BackupSnapshotEntity)

    @Query("DELETE FROM backup_snapshots WHERE id = :id")
    suspend fun deleteBackup(id: Long)

    @Query("DELETE FROM backup_snapshots WHERE deviceId = :deviceId")
    suspend fun deleteBackupsForDevice(deviceId: String)

    // Sync Queue
    @Query("SELECT * FROM sync_queue WHERE deviceId = :deviceId ORDER BY createdAt DESC")
    fun observeSyncQueue(deviceId: String): Flow<List<SyncQueueEntity>>

    @Query("SELECT * FROM sync_queue WHERE deviceId = :deviceId AND status = 'PENDING'")
    suspend fun getPendingSyncItems(deviceId: String): List<SyncQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncItem(item: SyncQueueEntity)

    @Query("UPDATE sync_queue SET status = 'SYNCED' WHERE deviceId = :deviceId AND status = 'PENDING'")
    suspend fun markAllSyncDone(deviceId: String)

    @Query("UPDATE contacts SET syncStatus = 'SYNCED' WHERE deviceId = :deviceId AND syncStatus = 'PENDING'")
    suspend fun markContactsSynced(deviceId: String)

    @Query("UPDATE messages SET syncStatus = 'SYNCED' WHERE deviceId = :deviceId AND syncStatus = 'PENDING'")
    suspend fun markMessagesSynced(deviceId: String)

    @Query("UPDATE notes SET syncStatus = 'SYNCED' WHERE deviceId = :deviceId AND syncStatus = 'PENDING'")
    suspend fun markNotesSynced(deviceId: String)

    @Query("UPDATE calendar_events SET syncStatus = 'SYNCED' WHERE deviceId = :deviceId AND syncStatus = 'PENDING'")
    suspend fun markEventsSynced(deviceId: String)

    @Query("DELETE FROM sync_queue WHERE deviceId = :deviceId")
    suspend fun deleteSyncQueueForDevice(deviceId: String)

    // Activity & Transaction History (v2)
    @Query("SELECT * FROM activity_logs WHERE deviceId = :deviceId ORDER BY timestamp DESC LIMIT 120")
    fun observeActivityLogs(deviceId: String): Flow<List<ActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: ActivityLogEntity)

    @Query("DELETE FROM activity_logs WHERE deviceId = :deviceId")
    suspend fun deleteActivityLogsForDevice(deviceId: String)

    // System Images Metadata (v2)
    @Query("SELECT * FROM system_images WHERE deviceId = :deviceId ORDER BY addedAt DESC")
    fun observeSystemImages(deviceId: String): Flow<List<SystemImageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSystemImage(image: SystemImageEntity)

    @Query("DELETE FROM system_images WHERE id = :id")
    suspend fun deleteSystemImage(id: Long)

    @Query("DELETE FROM system_images WHERE deviceId = :deviceId")
    suspend fun deleteSystemImagesForDevice(deviceId: String)

    // Counts for SQLite3 Diagnostics
    @Query("SELECT COUNT(*) FROM virtual_apps WHERE deviceId = :deviceId")
    suspend fun countApps(deviceId: String): Int

    @Query("SELECT COUNT(*) FROM notes WHERE deviceId = :deviceId")
    suspend fun countNotes(deviceId: String): Int

    @Query("SELECT COUNT(*) FROM contacts WHERE deviceId = :deviceId")
    suspend fun countContacts(deviceId: String): Int

    @Query("SELECT COUNT(*) FROM virtual_files WHERE deviceId = :deviceId")
    suspend fun countFiles(deviceId: String): Int

    @Query("SELECT COUNT(*) FROM activity_logs WHERE deviceId = :deviceId")
    suspend fun countActivityLogs(deviceId: String): Int

    // Atomic SQLite3 Transactions
    @Transaction
    suspend fun purgeDeviceDataTransaction(deviceId: String, includeBackups: Boolean) {
        deleteAppsForDevice(deviceId)
        deleteContactsForDevice(deviceId)
        deleteCallLogsForDevice(deviceId)
        deleteMessagesForDevice(deviceId)
        deleteNotesForDevice(deviceId)
        deleteEventsForDevice(deviceId)
        deleteAlarmsForDevice(deviceId)
        deleteFilesForDevice(deviceId)
        deleteDownloadsForDevice(deviceId)
        deleteBookmarksForDevice(deviceId)
        deleteActivityLogsForDevice(deviceId)
        deleteSystemImagesForDevice(deviceId)
        if (includeBackups) deleteBackupsForDevice(deviceId)
        deleteSyncQueueForDevice(deviceId)
    }

    @Transaction
    suspend fun flushSyncQueueTransaction(deviceId: String): Int {
        val pending = getPendingSyncItems(deviceId).size
        markAllSyncDone(deviceId)
        markContactsSynced(deviceId)
        markMessagesSynced(deviceId)
        markNotesSynced(deviceId)
        markEventsSynced(deviceId)
        return pending
    }

    @Transaction
    suspend fun restoreBackupTransaction(
        deviceId: String,
        contacts: List<ContactEntity>,
        notes: List<NoteEntity>,
        events: List<CalendarEventEntity>,
        alarms: List<AlarmEntity>,
        messages: List<MessageEntity>
    ) {
        deleteContactsForDevice(deviceId)
        deleteNotesForDevice(deviceId)
        deleteEventsForDevice(deviceId)
        deleteAlarmsForDevice(deviceId)
        deleteMessagesForDevice(deviceId)
        contacts.forEach { upsertContact(it) }
        notes.forEach { upsertNote(it) }
        events.forEach { upsertEvent(it) }
        alarms.forEach { upsertAlarm(it) }
        messages.forEach { insertMessage(it) }
    }
}
