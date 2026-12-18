package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "virtual_devices",
    indices = [Index(value = ["lastActiveAt"])]
)
data class VirtualDeviceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val modelTag: String = "Pixel Virtual 17",
    val wallpaperKey: String = "aurora",
    val resolutionPreset: String = "1080×2400 (FHD+)",
    val storageQuotaMb: Int = 8192,
    val darkTheme: Boolean = true,
    val lockType: String = "NONE",
    val lockHash: String = "",
    val lockSalt: String = "",
    val brightness: Float = 0.88f,
    val wifiEnabled: Boolean = true,
    val bluetoothEnabled: Boolean = false,
    val airplaneMode: Boolean = false,
    val dndEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val lastActiveAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "virtual_apps",
    indices = [Index(value = ["deviceId"]), Index(value = ["deviceId", "appId"])]
)
data class VirtualAppEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val deviceId: String,
    val appId: String,
    val label: String,
    val category: String,
    val versionName: String = "17.0.1",
    val isBuiltIn: Boolean = true,
    val isHostApp: Boolean = false,
    val isInstalled: Boolean = true,
    val isPinnedOnHome: Boolean = false,
    val storageUsedKb: Long = 1024,
    val permissionCamera: Boolean = false,
    val permissionNotifications: Boolean = true,
    val permissionNetwork: Boolean = true,
    val permissionStorage: Boolean = true,
    val apkPath: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "contacts",
    indices = [Index(value = ["deviceId"])]
)
data class ContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val name: String,
    val phone: String,
    val email: String = "",
    val note: String = "",
    val isFavorite: Boolean = false,
    val syncStatus: String = "SYNCED"
)

@Entity(
    tableName = "call_logs",
    indices = [Index(value = ["deviceId", "timestamp"])]
)
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val contactName: String,
    val phoneNumber: String,
    val direction: String,
    val durationSec: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "messages",
    indices = [Index(value = ["deviceId", "threadAddress"])]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val threadAddress: String,
    val senderName: String,
    val body: String,
    val isOutgoing: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val syncStatus: String = "SYNCED"
)

@Entity(
    tableName = "notes",
    indices = [Index(value = ["deviceId", "updatedAt"])]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val title: String,
    val content: String,
    val colorKey: String = "cyan",
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = "SYNCED"
)

@Entity(
    tableName = "calendar_events",
    indices = [Index(value = ["deviceId", "dateKey"])]
)
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val title: String,
    val description: String = "",
    val dateKey: String,
    val timeLabel: String = "09:00",
    val syncStatus: String = "SYNCED"
)

@Entity(
    tableName = "alarms",
    indices = [Index(value = ["deviceId"])]
)
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val hour: Int,
    val minute: Int,
    val label: String = "Alarm",
    val enabled: Boolean = true,
    val repeatDays: String = "Daily"
)

@Entity(
    tableName = "virtual_files",
    indices = [Index(value = ["deviceId", "relativeFolder"])]
)
data class VirtualFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val name: String,
    val absolutePath: String,
    val relativeFolder: String,
    val mimeType: String,
    val sizeBytes: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "downloads",
    indices = [Index(value = ["deviceId", "status"])]
)
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val fileName: String,
    val sourceUrl: String,
    val localPath: String = "",
    val status: String = "QUEUED",
    val progress: Int = 0,
    val totalBytes: Long = 0,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["deviceId"])]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "backup_snapshots",
    indices = [Index(value = ["deviceId", "createdAt"])]
)
data class BackupSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val label: String,
    val filePath: String,
    val sizeBytes: Long,
    val itemSummary: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sync_queue",
    indices = [Index(value = ["deviceId", "status"])]
)
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val entityType: String,
    val operation: String,
    val payloadSummary: String,
    val status: String = "PENDING",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "activity_logs",
    indices = [Index(value = ["deviceId", "timestamp"])]
)
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val category: String, // "SYSTEM", "APP", "STORAGE", "SECURITY", "SYNC", "VM"
    val action: String,
    val detail: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "system_images",
    indices = [Index(value = ["deviceId"]), Index(value = ["addedAt"])]
)
data class SystemImageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deviceId: String,
    val name: String,
    val androidVersion: String = "Android 17 (API 37)",
    val architecture: String = "arm64-v8a",
    val localPath: String,
    val sizeBytes: Long,
    val status: String = "LOCAL_STORED", // "LOCAL_STORED", "REMOTE_ONLY"
    val addedAt: Long = System.currentTimeMillis()
)
