package com.example.data

import android.content.Context
import android.net.Uri
import com.example.system.SecurityUtils
import com.example.system.VmStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class SqliteDiagnostics(
    val dbFileName: String,
    val dbPath: String,
    val schemaVersion: Int,
    val fileSizeBytes: Long,
    val journalMode: String,
    val appCount: Int,
    val noteCount: Int,
    val contactCount: Int,
    val fileCount: Int,
    val activityCount: Int
)

class VirtualOsRepository(
    private val context: Context,
    private val dao: VirtualOsDao,
    val prefs: PreferencesRepository
) {
    val devices: Flow<List<VirtualDeviceEntity>> = dao.observeDevices()

    fun observeApps(deviceId: String) = dao.observeApps(deviceId)
    fun observeContacts(deviceId: String) = dao.observeContacts(deviceId)
    fun observeCallLogs(deviceId: String) = dao.observeCallLogs(deviceId)
    fun observeMessages(deviceId: String) = dao.observeMessages(deviceId)
    fun observeNotes(deviceId: String) = dao.observeNotes(deviceId)
    fun observeEvents(deviceId: String) = dao.observeEvents(deviceId)
    fun observeAlarms(deviceId: String) = dao.observeAlarms(deviceId)
    fun observeFiles(deviceId: String) = dao.observeFiles(deviceId)
    fun observeDownloads(deviceId: String) = dao.observeDownloads(deviceId)
    fun observeBookmarks(deviceId: String) = dao.observeBookmarks(deviceId)
    fun observeBackups(deviceId: String) = dao.observeBackups(deviceId)
    fun observeSyncQueue(deviceId: String) = dao.observeSyncQueue(deviceId)
    fun observeActivityLogs(deviceId: String) = dao.observeActivityLogs(deviceId)
    fun observeSystemImages(deviceId: String) = dao.observeSystemImages(deviceId)

    suspend fun logActivity(deviceId: String, category: String, action: String, detail: String = "") {
        dao.insertActivityLog(
            ActivityLogEntity(
                deviceId = deviceId,
                category = category,
                action = action,
                detail = detail
            )
        )
    }

    suspend fun getSqliteDiagnostics(deviceId: String): SqliteDiagnostics = withContext(Dispatchers.IO) {
        val dbFile = context.getDatabasePath(VirtualOsDatabase.DB_NAME)
        val size = if (dbFile.exists()) dbFile.length() else 0L
        SqliteDiagnostics(
            dbFileName = VirtualOsDatabase.DB_NAME,
            dbPath = dbFile.absolutePath,
            schemaVersion = 2,
            fileSizeBytes = size,
            journalMode = "WAL (Write-Ahead Logging)",
            appCount = dao.countApps(deviceId),
            noteCount = dao.countNotes(deviceId),
            contactCount = dao.countContacts(deviceId),
            fileCount = dao.countFiles(deviceId),
            activityCount = dao.countActivityLogs(deviceId)
        )
    }

    suspend fun exportRawSqliteBackup(device: VirtualDeviceEntity): BackupSnapshotEntity? =
        withContext(Dispatchers.IO) {
            val dbFile = context.getDatabasePath(VirtualOsDatabase.DB_NAME)
            if (!dbFile.exists()) return@withContext null
            val dir = VmStorageManager.backupsDir(context, device.id)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val dest = File(dir, "sqlite3_${stamp}.db")
            dbFile.copyTo(dest, overwrite = true)
            val snapshot = BackupSnapshotEntity(
                deviceId = device.id,
                label = "SQLite3 DB ($stamp)",
                filePath = dest.absolutePath,
                sizeBytes = dest.length(),
                itemSummary = "Raw SQLite3 v2 database copy"
            )
            dao.insertBackup(snapshot)
            logActivity(device.id, "STORAGE", "SQLite3 DB exported", dest.name)
            snapshot
        }

    suspend fun registerSystemImageFromUri(
        deviceId: String,
        uri: Uri,
        displayName: String,
        androidVersion: String,
        architecture: String
    ): SystemImageEntity? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = VmStorageManager.systemImagesDir(context)
            val safe = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val dest = File(dir, safe)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            } ?: return@withContext null
            val img = SystemImageEntity(
                deviceId = deviceId,
                name = safe,
                androidVersion = androidVersion,
                architecture = architecture,
                localPath = dest.absolutePath,
                sizeBytes = dest.length(),
                status = "LOCAL_STORED"
            )
            dao.insertSystemImage(img)
            logActivity(deviceId, "VM", "System image indexed", safe)
            img
        }.getOrNull()
    }

    suspend fun deleteSystemImage(image: SystemImageEntity) = withContext(Dispatchers.IO) {
        runCatching { File(image.localPath).delete() }
        dao.deleteSystemImage(image.id)
        logActivity(image.deviceId, "VM", "System image removed", image.name)
    }

    suspend fun ensureDefaultDeviceSeeded(): String {
        val existing = dao.getAllDevicesOnce()
        if (existing.isNotEmpty()) {
            return existing.maxByOrNull { it.lastActiveAt }!!.id
        }
        val primaryId = "vm_primary_17"
        val device = VirtualDeviceEntity(
            id = primaryId,
            name = "Virtual Phone 17",
            modelTag = "Virtual 17 • Primary",
            wallpaperKey = "aurora",
            resolutionPreset = "1080×2400 (FHD+)",
            storageQuotaMb = 8192,
            darkTheme = true
        )
        dao.upsertDevice(device)
        seedDeviceDefaults(device.id, includeSampleRecords = true)
        logActivity(primaryId, "SYSTEM", "Profile initialized", "Seeded Android 17 workspace on SQLite3 v2")
        prefs.setActiveDeviceId(primaryId)
        return primaryId
    }

    suspend fun createDevice(
        name: String,
        wallpaperKey: String,
        resolutionPreset: String,
        storageQuotaMb: Int
    ): VirtualDeviceEntity {
        val id = "vm_${UUID.randomUUID().toString().take(8)}"
        val device = VirtualDeviceEntity(
            id = id,
            name = name.trim().ifBlank { "Virtual Device" },
            modelTag = "Virtual 17 • Profile",
            wallpaperKey = wallpaperKey,
            resolutionPreset = resolutionPreset,
            storageQuotaMb = storageQuotaMb,
            darkTheme = true
        )
        dao.upsertDevice(device)
        seedDeviceDefaults(id, includeSampleRecords = false)
        logActivity(id, "SYSTEM", "Virtual device created", device.name)
        prefs.setActiveDeviceId(id)
        return device
    }

    private suspend fun seedDeviceDefaults(deviceId: String, includeSampleRecords: Boolean) {
        VmStorageManager.initDeviceDirectories(context, deviceId)
        dao.insertApps(BuiltInApps.defaultsForDevice(deviceId))
        dao.insertBookmark(BookmarkEntity(deviceId = deviceId, title = "Android Developers", url = "https://developer.android.com"))
        dao.insertBookmark(BookmarkEntity(deviceId = deviceId, title = "AVF Documentation", url = "https://source.android.com/docs/core/virtualization"))

        if (includeSampleRecords) {
            dao.upsertNote(
                NoteEntity(
                    deviceId = deviceId,
                    title = "Welcome to Virtual 17",
                    content = "All device data lives locally in SQLite3 (Room v2 with WAL, indexes, migrations, and atomic transactions). No Firebase or mandatory cloud database is used.\n\nUse Settings -> AVF to inspect real host virtualization status or open Cloud VM to stream a remote Cuttlefish/QEMU/Redroid Android 17 guest over WebSocket.",
                    colorKey = "cyan",
                    isPinned = true
                )
            )
            val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            dao.upsertEvent(
                CalendarEventEntity(
                    deviceId = deviceId,
                    title = "Local SQLite3 backup check",
                    description = "Export a JSON or raw .db backup snapshot of this device.",
                    dateKey = todayKey,
                    timeLabel = "18:00"
                )
            )
            dao.upsertContact(
                ContactEntity(
                    deviceId = deviceId,
                    name = "Virtual Support",
                    phone = "+15550100017",
                    email = "help@example.invalid",
                    note = "Local profile entry — edit or delete anytime",
                    isFavorite = false
                )
            )
        }
    }

    suspend fun updateDevice(device: VirtualDeviceEntity) {
        dao.upsertDevice(device.copy(lastActiveAt = System.currentTimeMillis()))
    }

    suspend fun setDeviceLock(device: VirtualDeviceEntity, lockType: String, rawSecret: String) {
        if (lockType == "NONE" || rawSecret.isBlank()) {
            dao.upsertDevice(device.copy(lockType = "NONE", lockHash = "", lockSalt = ""))
            logActivity(device.id, "SECURITY", "Lock screen disabled")
        } else {
            val salt = SecurityUtils.generateSalt()
            val hash = SecurityUtils.hashSecret(rawSecret, salt)
            dao.upsertDevice(device.copy(lockType = lockType, lockHash = hash, lockSalt = salt))
            logActivity(device.id, "SECURITY", "Lock screen enabled", lockType)
        }
    }

    suspend fun deleteDevice(deviceId: String): String? {
        val all = dao.getAllDevicesOnce()
        if (all.size <= 1) return null
        dao.purgeDeviceDataTransaction(deviceId, includeBackups = true)
        dao.deleteDeviceById(deviceId)
        VmStorageManager.deleteDeviceStorage(context, deviceId)
        VmStorageManager.backupsDir(context, deviceId).deleteRecursively()
        val next = dao.getAllDevicesOnce().firstOrNull()?.id
        if (next != null) prefs.setActiveDeviceId(next)
        return next
    }

    suspend fun factoryResetDevice(device: VirtualDeviceEntity) {
        dao.purgeDeviceDataTransaction(device.id, includeBackups = false)
        VmStorageManager.deleteDeviceStorage(context, device.id)
        val reset = device.copy(
            lockType = "NONE",
            lockHash = "",
            lockSalt = "",
            brightness = 0.88f,
            wifiEnabled = true,
            bluetoothEnabled = false,
            airplaneMode = false,
            dndEnabled = false,
            lastActiveAt = System.currentTimeMillis()
        )
        dao.upsertDevice(reset)
        seedDeviceDefaults(device.id, includeSampleRecords = false)
        logActivity(device.id, "SYSTEM", "Factory reset completed", "Backups preserved in persistent folder")
    }

    private suspend fun enqueueSync(deviceId: String, type: String, op: String, summary: String, online: Boolean) {
        dao.insertSyncItem(
            SyncQueueEntity(
                deviceId = deviceId,
                entityType = type,
                operation = op,
                payloadSummary = summary,
                status = if (online) "SYNCED" else "PENDING"
            )
        )
    }

    suspend fun flushSyncQueue(deviceId: String): Int {
        val pending = dao.flushSyncQueueTransaction(deviceId)
        if (pending > 0) {
            logActivity(deviceId, "SYNC", "Offline queue synchronized", "$pending item(s)")
        }
        prefs.setLastSyncMs(System.currentTimeMillis())
        return pending
    }

    suspend fun saveContact(contact: ContactEntity, online: Boolean) {
        dao.upsertContact(contact.copy(syncStatus = if (online) "SYNCED" else "PENDING"))
        enqueueSync(contact.deviceId, "CONTACT", "UPSERT", contact.name, online)
        logActivity(contact.deviceId, "APP", "Contact saved", contact.name)
    }

    suspend fun deleteContact(id: Long) = dao.deleteContact(id)

    suspend fun logCall(deviceId: String, name: String, number: String, direction: String, durationSec: Int = 0) {
        dao.insertCallLog(
            CallLogEntity(
                deviceId = deviceId,
                contactName = name,
                phoneNumber = number,
                direction = direction,
                durationSec = durationSec
            )
        )
        logActivity(deviceId, "APP", "Call logged", "$direction • $name")
    }

    suspend fun sendMessage(deviceId: String, address: String, senderName: String, body: String, online: Boolean) {
        dao.insertMessage(
            MessageEntity(
                deviceId = deviceId,
                threadAddress = address,
                senderName = senderName,
                body = body,
                isOutgoing = true,
                syncStatus = if (online) "SYNCED" else "PENDING"
            )
        )
        enqueueSync(deviceId, "MESSAGE", "SEND", "To $senderName", online)
        logActivity(deviceId, "APP", "Message saved", "To $senderName")
    }

    suspend fun deleteThread(deviceId: String, address: String) = dao.deleteThread(deviceId, address)

    suspend fun saveNote(note: NoteEntity, online: Boolean) {
        dao.upsertNote(
            note.copy(
                updatedAt = System.currentTimeMillis(),
                syncStatus = if (online) "SYNCED" else "PENDING"
            )
        )
        enqueueSync(note.deviceId, "NOTE", "UPSERT", note.title, online)
        logActivity(note.deviceId, "APP", "Note saved", note.title)
    }

    suspend fun deleteNote(id: Long) = dao.deleteNote(id)

    suspend fun saveEvent(event: CalendarEventEntity, online: Boolean) {
        dao.upsertEvent(event.copy(syncStatus = if (online) "SYNCED" else "PENDING"))
        enqueueSync(event.deviceId, "CALENDAR", "UPSERT", event.title, online)
        logActivity(event.deviceId, "APP", "Calendar event saved", event.title)
    }

    suspend fun deleteEvent(id: Long) = dao.deleteEvent(id)

    suspend fun saveAlarm(alarm: AlarmEntity): Long {
        val id = dao.upsertAlarm(alarm)
        logActivity(alarm.deviceId, "APP", "Alarm updated", String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute))
        return id
    }

    suspend fun deleteAlarm(id: Long) = dao.deleteAlarm(id)

    suspend fun registerFile(file: VirtualFileEntity) {
        dao.insertFile(file)
        logActivity(file.deviceId, "STORAGE", "File indexed", "/${file.relativeFolder}/${file.name}")
    }

    suspend fun removeFile(entity: VirtualFileEntity) {
        runCatching { File(entity.absolutePath).delete() }
        dao.deleteFile(entity.id)
        logActivity(entity.deviceId, "STORAGE", "File deleted", entity.name)
    }

    suspend fun addDownload(download: DownloadEntity): Long = dao.insertDownload(download)
    suspend fun updateDownload(download: DownloadEntity) = dao.updateDownload(download)
    suspend fun deleteDownload(entity: DownloadEntity) {
        if (entity.localPath.isNotBlank()) runCatching { File(entity.localPath).delete() }
        dao.deleteDownload(entity.id)
    }

    suspend fun addBookmark(deviceId: String, title: String, url: String) =
        dao.insertBookmark(BookmarkEntity(deviceId = deviceId, title = title, url = url))
    suspend fun deleteBookmark(id: Long) = dao.deleteBookmark(id)

    suspend fun upsertApp(app: VirtualAppEntity) {
        dao.upsertApp(app)
        logActivity(app.deviceId, "APP", "App record updated", "${app.label} (${app.versionName})")
    }

    suspend fun updateApp(app: VirtualAppEntity) = dao.updateApp(app)
    suspend fun removeAppRow(rowId: Long) = dao.deleteAppRow(rowId)

    // Real JSON Backup & Restore saved in persistent backupsDir
    suspend fun createBackup(device: VirtualDeviceEntity, label: String): BackupSnapshotEntity =
        withContext(Dispatchers.IO) {
            val contacts = dao.getContactsOnce(device.id)
            val notes = dao.getNotesOnce(device.id)
            val events = dao.getEventsOnce(device.id)
            val alarms = dao.getAlarmsOnce(device.id)
            val messages = dao.getMessagesOnce(device.id)

            val root = JSONObject().apply {
                put("schemaVersion", 2)
                put("deviceId", device.id)
                put("deviceName", device.name)
                put("wallpaperKey", device.wallpaperKey)
                put("resolutionPreset", device.resolutionPreset)
                put("exportedAt", System.currentTimeMillis())

                put("contacts", JSONArray().apply {
                    contacts.forEach {
                        put(JSONObject().apply {
                            put("name", it.name); put("phone", it.phone)
                            put("email", it.email); put("note", it.note)
                            put("isFavorite", it.isFavorite)
                        })
                    }
                })
                put("notes", JSONArray().apply {
                    notes.forEach {
                        put(JSONObject().apply {
                            put("title", it.title); put("content", it.content)
                            put("colorKey", it.colorKey); put("isPinned", it.isPinned)
                        })
                    }
                })
                put("events", JSONArray().apply {
                    events.forEach {
                        put(JSONObject().apply {
                            put("title", it.title); put("description", it.description)
                            put("dateKey", it.dateKey); put("timeLabel", it.timeLabel)
                        })
                    }
                })
                put("alarms", JSONArray().apply {
                    alarms.forEach {
                        put(JSONObject().apply {
                            put("hour", it.hour); put("minute", it.minute)
                            put("label", it.label); put("enabled", it.enabled)
                            put("repeatDays", it.repeatDays)
                        })
                    }
                })
                put("messages", JSONArray().apply {
                    messages.forEach {
                        put(JSONObject().apply {
                            put("threadAddress", it.threadAddress)
                            put("senderName", it.senderName)
                            put("body", it.body)
                            put("isOutgoing", it.isOutgoing)
                            put("timestamp", it.timestamp)
                        })
                    }
                })
            }

            val dir = VmStorageManager.backupsDir(context, device.id)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val file = File(dir, "backup_${stamp}.json")
            file.writeText(root.toString(2))

            val summary = "${notes.size} notes • ${contacts.size} contacts • ${events.size} events • ${alarms.size} alarms"
            val snapshot = BackupSnapshotEntity(
                deviceId = device.id,
                label = label.ifBlank { "Snapshot $stamp" },
                filePath = file.absolutePath,
                sizeBytes = file.length(),
                itemSummary = summary
            )
            dao.insertBackup(snapshot)
            logActivity(device.id, "STORAGE", "Backup created", snapshot.label)
            snapshot
        }

    suspend fun restoreBackup(snapshot: BackupSnapshotEntity): Boolean = withContext(Dispatchers.IO) {
        if (!snapshot.filePath.endsWith(".json")) {
            return@withContext false
        }
        runCatching {
            val file = File(snapshot.filePath)
            if (!file.exists()) return@withContext false
            val root = JSONObject(file.readText())
            val deviceId = snapshot.deviceId

            val contacts = buildList {
                root.optJSONArray("contacts")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(ContactEntity(deviceId = deviceId, name = o.optString("name"), phone = o.optString("phone"), email = o.optString("email"), note = o.optString("note"), isFavorite = o.optBoolean("isFavorite")))
                    }
                }
            }
            val notes = buildList {
                root.optJSONArray("notes")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(NoteEntity(deviceId = deviceId, title = o.optString("title"), content = o.optString("content"), colorKey = o.optString("colorKey", "cyan"), isPinned = o.optBoolean("isPinned")))
                    }
                }
            }
            val events = buildList {
                root.optJSONArray("events")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(CalendarEventEntity(deviceId = deviceId, title = o.optString("title"), description = o.optString("description"), dateKey = o.optString("dateKey"), timeLabel = o.optString("timeLabel", "09:00")))
                    }
                }
            }
            val alarms = buildList {
                root.optJSONArray("alarms")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(AlarmEntity(deviceId = deviceId, hour = o.optInt("hour", 7), minute = o.optInt("minute", 0), label = o.optString("label", "Alarm"), enabled = o.optBoolean("enabled", true), repeatDays = o.optString("repeatDays", "Daily")))
                    }
                }
            }
            val messages = buildList {
                root.optJSONArray("messages")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(MessageEntity(deviceId = deviceId, threadAddress = o.optString("threadAddress"), senderName = o.optString("senderName"), body = o.optString("body"), isOutgoing = o.optBoolean("isOutgoing"), timestamp = o.optLong("timestamp", System.currentTimeMillis())))
                    }
                }
            }

            dao.restoreBackupTransaction(deviceId, contacts, notes, events, alarms, messages)
            logActivity(deviceId, "STORAGE", "Backup restored", snapshot.label)
            true
        }.getOrDefault(false)
    }

    suspend fun deleteBackup(snapshot: BackupSnapshotEntity) {
        runCatching { File(snapshot.filePath).delete() }
        dao.deleteBackup(snapshot.id)
    }
}
