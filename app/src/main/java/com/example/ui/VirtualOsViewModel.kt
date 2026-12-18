package com.example.ui

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLogEntity
import com.example.data.AlarmEntity
import com.example.data.BackupSnapshotEntity
import com.example.data.BookmarkEntity
import com.example.data.BuiltInApps
import com.example.data.CallLogEntity
import com.example.data.CalendarEventEntity
import com.example.data.ContactEntity
import com.example.data.DownloadEntity
import com.example.data.MessageEntity
import com.example.data.NoteEntity
import com.example.data.SqliteDiagnostics
import com.example.data.SyncQueueEntity
import com.example.data.SystemImageEntity
import com.example.data.VirtualAppEntity
import com.example.data.VirtualDeviceEntity
import com.example.data.VirtualFileEntity
import com.example.data.VirtualOsRepository
import com.example.system.AlarmScheduler
import com.example.system.HostAppBridge
import com.example.system.HostAppInfo
import com.example.system.HostVirtualizationReport
import com.example.system.NetworkMonitor
import com.example.system.RemoteStreamUiState
import com.example.system.RemoteVmClient
import com.example.system.RemoteVmProbeResult
import com.example.system.SecurityUtils
import com.example.system.VirtualizationEngine
import com.example.system.VmStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class OsNotification(
    val id: Long = System.nanoTime(),
    val title: String,
    val body: String,
    val appId: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class ShellSurface {
    LOCK_SCREEN,
    HOME,
    APP_DRAWER,
    RECENTS,
    APP
}

data class VirtualOsShellState(
    val initialized: Boolean = false,
    val surface: ShellSurface = ShellSurface.HOME,
    val activeAppId: String? = null,
    val openTasks: List<String> = emptyList(),
    val notificationShadeOpen: Boolean = false,
    val isRebooting: Boolean = false,
    val isPoweredOff: Boolean = false,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val usedStorageBytes: Long = 0L,
    val unlockError: String? = null,
    val statusMessage: String? = null,
    val notifications: List<OsNotification> = emptyList(),
    val hostApps: List<HostAppInfo> = emptyList(),
    val remoteVmProbe: RemoteVmProbeResult? = null,
    val remoteVmChecking: Boolean = false,
    val sqliteDiagnostics: SqliteDiagnostics? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class VirtualOsViewModel(
    private val appContext: Context,
    private val repository: VirtualOsRepository,
    private val networkMonitor: NetworkMonitor,
    private val remoteVmClient: RemoteVmClient
) : ViewModel() {

    private val _shell = MutableStateFlow(VirtualOsShellState())
    val shell: StateFlow<VirtualOsShellState> = _shell.asStateFlow()

    val avfReport: HostVirtualizationReport = VirtualizationEngine.probe(appContext)

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), networkMonitor.isCurrentlyOnline())

    val devices: StateFlow<List<VirtualDeviceEntity>> = repository.devices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeDeviceId = MutableStateFlow<String?>(null)

    val activeDevice: StateFlow<VirtualDeviceEntity?> = combine(devices, _activeDeviceId) { list, id ->
        list.find { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val lastSyncMs: StateFlow<Long> = repository.prefs.lastSyncMs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val autoSyncEnabled: StateFlow<Boolean> = repository.prefs.autoSyncEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val remoteVmUrl: StateFlow<String> = repository.prefs.remoteVmUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val remoteVmToken: StateFlow<String> = repository.prefs.remoteVmToken
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val apps: StateFlow<List<VirtualAppEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeApps(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: StateFlow<List<ContactEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeContacts(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val callLogs: StateFlow<List<CallLogEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeCallLogs(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val messages: StateFlow<List<MessageEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeMessages(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeNotes(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val events: StateFlow<List<CalendarEventEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeEvents(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alarms: StateFlow<List<AlarmEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeAlarms(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val files: StateFlow<List<VirtualFileEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeFiles(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeDownloads(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeBookmarks(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backups: StateFlow<List<BackupSnapshotEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeBackups(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncQueue: StateFlow<List<SyncQueueEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeSyncQueue(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activityLogs: StateFlow<List<ActivityLogEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeActivityLogs(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val systemImages: StateFlow<List<SystemImageEntity>> = _activeDeviceId
        .flatMapLatest { id -> if (id != null) repository.observeSystemImages(id) else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val remoteStreamState: StateFlow<RemoteStreamUiState> = remoteVmClient.streamState

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    init {
        viewModelScope.launch {
            val savedId = repository.prefs.activeDeviceId.first()
            val seedId = repository.ensureDefaultDeviceSeeded()
            val list = repository.devices.first()
            val chosen = list.find { it.id == savedId } ?: list.find { it.id == seedId } ?: list.first()
            _activeDeviceId.value = chosen.id

            val startSurface = if (chosen.lockType != "NONE") ShellSurface.LOCK_SCREEN else ShellSurface.HOME
            refreshBattery()
            val usedBytes = withContext(Dispatchers.IO) { VmStorageManager.computeUsedBytes(appContext, chosen.id) }
            val hostApps = withContext(Dispatchers.IO) { HostAppBridge.queryLaunchableHostApps(appContext) }

            _shell.update {
                it.copy(
                    initialized = true,
                    surface = startSurface,
                    usedStorageBytes = usedBytes,
                    hostApps = hostApps,
                    notifications = listOf(
                        OsNotification(
                            title = "Virtual 17 Ready",
                            body = avfReport.activeExecutionMode,
                            appId = BuiltInApps.SETTINGS
                        )
                    )
                )
            }
        }

        // Auto-sync queued offline mutations when internet returns
        viewModelScope.launch {
            isOnline.collect { online ->
                val id = _activeDeviceId.value ?: return@collect
                if (online && autoSyncEnabled.value) {
                    val synced = repository.flushSyncQueue(id)
                    if (synced > 0) {
                        pushNotification("Sync Complete", "Synced $synced offline item(s).", BuiltInApps.SETTINGS)
                    }
                }
            }
        }
    }

    fun refreshBattery() {
        val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 92
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        _shell.update { it.copy(batteryPercent = pct, isCharging = charging) }
    }

    fun refreshStorage() {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = VmStorageManager.computeUsedBytes(appContext, id)
            _shell.update { it.copy(usedStorageBytes = bytes) }
        }
    }

    fun refreshHostApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = HostAppBridge.queryLaunchableHostApps(appContext)
            _shell.update { it.copy(hostApps = list) }
        }
    }

    fun clearStatusMessage() {
        _shell.update { it.copy(statusMessage = null) }
    }

    private fun showToast(msg: String) {
        _shell.update { it.copy(statusMessage = msg) }
    }

    fun pushNotification(title: String, body: String, appId: String) {
        _shell.update {
            it.copy(notifications = (listOf(OsNotification(title = title, body = body, appId = appId)) + it.notifications).take(12))
        }
    }

    fun dismissNotification(id: Long) {
        _shell.update { it.copy(notifications = it.notifications.filterNot { n -> n.id == id }) }
    }

    fun clearNotifications() {
        _shell.update { it.copy(notifications = emptyList()) }
    }

    fun toggleNotificationShade(open: Boolean) {
        _shell.update { it.copy(notificationShadeOpen = open) }
    }

    // Shell Navigation
    fun openHome() {
        _shell.update { it.copy(surface = ShellSurface.HOME, activeAppId = null, notificationShadeOpen = false) }
    }

    fun openDrawer() {
        _shell.update { it.copy(surface = ShellSurface.APP_DRAWER, notificationShadeOpen = false) }
    }

    fun openRecents() {
        _shell.update { it.copy(surface = ShellSurface.RECENTS, notificationShadeOpen = false) }
    }

    fun lockScreen() {
        _shell.update { it.copy(surface = ShellSurface.LOCK_SCREEN, unlockError = null, notificationShadeOpen = false) }
    }

    fun unlockAttempt(secret: String) {
        val device = activeDevice.value ?: return
        if (device.lockType == "NONE") {
            _shell.update { it.copy(surface = ShellSurface.HOME, unlockError = null) }
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            val ok = SecurityUtils.verifySecret(secret, device.lockHash, device.lockSalt)
            if (ok) {
                _shell.update { it.copy(surface = ShellSurface.HOME, unlockError = null) }
            } else {
                _shell.update { it.copy(unlockError = "Incorrect ${device.lockType.lowercase()}") }
            }
        }
    }

    fun launchApp(appId: String) {
        if (appId.startsWith("host:")) {
            val pkg = appId.removePrefix("host:")
            val ok = HostAppBridge.launchHostApp(appContext, pkg)
            if (!ok) showToast("Could not launch host package $pkg")
            return
        }
        _shell.update { state ->
            val tasks = (listOf(appId) + state.openTasks.filterNot { it == appId }).take(8)
            state.copy(
                surface = ShellSurface.APP,
                activeAppId = appId,
                openTasks = tasks,
                notificationShadeOpen = false
            )
        }
    }

    fun closeTask(appId: String) {
        _shell.update { state ->
            val tasks = state.openTasks.filterNot { it == appId }
            val nextSurface = if (state.activeAppId == appId) ShellSurface.RECENTS else state.surface
            state.copy(openTasks = tasks, activeAppId = if (state.activeAppId == appId) null else state.activeAppId, surface = nextSurface)
        }
    }

    fun clearAllTasks() {
        _shell.update { it.copy(openTasks = emptyList(), activeAppId = null, surface = ShellSurface.HOME) }
    }

    fun navigateBack(): Boolean {
        val s = _shell.value
        return when {
            s.notificationShadeOpen -> {
                toggleNotificationShade(false)
                true
            }
            s.surface == ShellSurface.APP || s.surface == ShellSurface.APP_DRAWER || s.surface == ShellSurface.RECENTS -> {
                openHome()
                true
            }
            else -> false
        }
    }

    // Virtual Device Management
    fun switchDevice(deviceId: String) {
        viewModelScope.launch {
            val target = devices.value.find { it.id == deviceId } ?: return@launch
            _activeDeviceId.value = deviceId
            repository.prefs.setActiveDeviceId(deviceId)
            val usedBytes = withContext(Dispatchers.IO) { VmStorageManager.computeUsedBytes(appContext, deviceId) }
            _shell.update {
                it.copy(
                    surface = if (target.lockType != "NONE") ShellSurface.LOCK_SCREEN else ShellSurface.HOME,
                    activeAppId = null,
                    openTasks = emptyList(),
                    usedStorageBytes = usedBytes,
                    notificationShadeOpen = false,
                    unlockError = null
                )
            }
            showToast("Switched to ${target.name}")
        }
    }

    fun createDevice(name: String, wallpaperKey: String, resolutionPreset: String, storageQuotaMb: Int) {
        viewModelScope.launch {
            val device = repository.createDevice(name, wallpaperKey, resolutionPreset, storageQuotaMb)
            _activeDeviceId.value = device.id
            refreshStorage()
            _shell.update { it.copy(surface = ShellSurface.HOME, openTasks = emptyList(), activeAppId = null) }
            showToast("Created ${device.name}")
        }
    }

    fun updateActiveDevice(transform: (VirtualDeviceEntity) -> VirtualDeviceEntity) {
        val current = activeDevice.value ?: return
        viewModelScope.launch { repository.updateDevice(transform(current)) }
    }

    fun setDeviceLock(lockType: String, rawSecret: String) {
        val current = activeDevice.value ?: return
        viewModelScope.launch {
            repository.setDeviceLock(current, lockType, rawSecret)
            showToast(if (lockType == "NONE") "Lock screen disabled" else "$lockType protection enabled")
        }
    }

    fun restartDevice() {
        viewModelScope.launch {
            _shell.update { it.copy(isRebooting = true, isPoweredOff = false, notificationShadeOpen = false) }
            delay(1300)
            val current = activeDevice.value
            if (current != null) repository.logActivity(current.id, "SYSTEM", "Device restarted")
            val dest = if (current != null && current.lockType != "NONE") ShellSurface.LOCK_SCREEN else ShellSurface.HOME
            _shell.update { it.copy(isRebooting = false, openTasks = emptyList(), activeAppId = null, surface = dest) }
            refreshBattery()
            refreshStorage()
            refreshSqliteDiagnostics()
            showToast("${current?.name ?: "Virtual 17"} restarted")
        }
    }

    fun shutDownDevice() {
        viewModelScope.launch {
            activeDevice.value?.let { repository.logActivity(it.id, "SYSTEM", "Device shut down") }
            remoteVmClient.disconnectStream()
            _shell.update { it.copy(isPoweredOff = true, notificationShadeOpen = false, openTasks = emptyList(), activeAppId = null) }
        }
    }

    fun powerOnDevice() {
        viewModelScope.launch {
            _shell.update { it.copy(isPoweredOff = false, isRebooting = true) }
            delay(900)
            val current = activeDevice.value
            if (current != null) repository.logActivity(current.id, "SYSTEM", "Device powered on")
            val dest = if (current != null && current.lockType != "NONE") ShellSurface.LOCK_SCREEN else ShellSurface.HOME
            _shell.update { it.copy(isRebooting = false, surface = dest) }
            refreshBattery()
            refreshStorage()
            refreshSqliteDiagnostics()
        }
    }

    fun refreshSqliteDiagnostics() {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch {
            val diag = repository.getSqliteDiagnostics(id)
            _shell.update { it.copy(sqliteDiagnostics = diag) }
        }
    }

    fun exportRawSqliteBackup() {
        val current = activeDevice.value ?: return
        viewModelScope.launch {
            val snap = repository.exportRawSqliteBackup(current)
            refreshStorage()
            refreshSqliteDiagnostics()
            showToast(if (snap != null) "Exported ${snap.label}" else "Database export failed")
        }
    }

    fun importSystemImage(uri: Uri) {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch {
            val name = HostAppBridge.queryDisplayName(appContext, uri) ?: "system_${System.currentTimeMillis()}.img"
            val saved = repository.registerSystemImageFromUri(
                deviceId = id,
                uri = uri,
                displayName = name,
                androidVersion = "Android 17 (API 37)",
                architecture = avfReport.supportedAbis.firstOrNull() ?: "arm64-v8a"
            )
            refreshStorage()
            showToast(if (saved != null) "Indexed system image: ${saved.name}" else "Could not import image")
        }
    }

    fun deleteSystemImage(img: SystemImageEntity) {
        viewModelScope.launch {
            repository.deleteSystemImage(img)
            refreshStorage()
        }
    }

    fun factoryResetActiveDevice() {
        val current = activeDevice.value ?: return
        viewModelScope.launch {
            repository.factoryResetDevice(current)
            refreshStorage()
            _shell.update { it.copy(openTasks = emptyList(), activeAppId = null, surface = ShellSurface.HOME) }
            showToast("Factory reset complete for ${current.name}")
        }
    }

    fun deleteActiveDevice() {
        val current = activeDevice.value ?: return
        viewModelScope.launch {
            val nextId = repository.deleteDevice(current.id)
            if (nextId != null) {
                _activeDeviceId.value = nextId
                refreshStorage()
                openHome()
                showToast("Deleted ${current.name}")
            } else {
                showToast("At least one virtual device is required")
            }
        }
    }

    // Contacts & Phone
    fun saveContact(name: String, phone: String, email: String, note: String, isFav: Boolean, existingId: Long = 0) {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch {
            repository.saveContact(ContactEntity(existingId, id, name.trim(), phone.trim(), email.trim(), note.trim(), isFav), isOnline.value)
        }
    }

    fun deleteContact(id: Long) = viewModelScope.launch { repository.deleteContact(id) }

    fun placeVirtualCall(name: String, number: String) {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch {
            repository.logCall(id, name.ifBlank { number }, number, "OUTGOING", (12..145).random())
            pushNotification("Call Logged", "Called ${name.ifBlank { number }}", BuiltInApps.PHONE)
        }
    }

    // Messages
    fun sendMessage(address: String, senderName: String, body: String) {
        val id = _activeDeviceId.value ?: return
        if (body.isBlank()) return
        viewModelScope.launch {
            repository.sendMessage(id, address.trim(), senderName.ifBlank { address }, body.trim(), isOnline.value)
        }
    }

    fun deleteThread(address: String) {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch { repository.deleteThread(id, address) }
    }

    // Notes
    fun saveNote(title: String, content: String, colorKey: String, isPinned: Boolean, existingId: Long = 0) {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch {
            repository.saveNote(NoteEntity(existingId, id, title.trim(), content.trim(), colorKey, isPinned), isOnline.value)
        }
    }

    fun deleteNote(id: Long) = viewModelScope.launch { repository.deleteNote(id) }

    // Calendar
    fun saveEvent(title: String, description: String, dateKey: String, timeLabel: String, existingId: Long = 0) {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch {
            repository.saveEvent(CalendarEventEntity(existingId, id, title.trim(), description.trim(), dateKey, timeLabel), isOnline.value)
        }
    }

    fun deleteEvent(id: Long) = viewModelScope.launch { repository.deleteEvent(id) }

    // Clock / Alarms
    fun saveAlarm(hour: Int, minute: Int, label: String, enabled: Boolean, repeatDays: String = "Daily", existingId: Long = 0) {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch {
            val rowId = repository.saveAlarm(AlarmEntity(existingId, id, hour, minute, label.ifBlank { "Alarm" }, enabled, repeatDays))
            if (enabled) AlarmScheduler.schedule(appContext, rowId, hour, minute, label.ifBlank { "Alarm" })
            else AlarmScheduler.cancel(appContext, rowId)
        }
    }

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.saveAlarm(alarm.copy(enabled = enabled))
            if (enabled) AlarmScheduler.schedule(appContext, alarm.id, alarm.hour, alarm.minute, alarm.label)
            else AlarmScheduler.cancel(appContext, alarm.id)
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch {
            AlarmScheduler.cancel(appContext, alarm.id)
            repository.deleteAlarm(alarm.id)
        }
    }

    // Files & Media
    fun registerSavedFile(file: File, folder: String, mimeType: String) {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch {
            repository.registerFile(
                VirtualFileEntity(
                    deviceId = id,
                    name = file.name,
                    absolutePath = file.absolutePath,
                    relativeFolder = folder,
                    mimeType = mimeType,
                    sizeBytes = file.length()
                )
            )
            refreshStorage()
        }
    }

    fun importUriToFolder(uri: Uri, folder: String) {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val copied = VmStorageManager.copyUriToDeviceFolder(appContext, id, folder, uri)
            if (copied != null) {
                val mime = appContext.contentResolver.getType(uri) ?: HostAppBridge.guessMimeType(copied.name)
                repository.registerFile(
                    VirtualFileEntity(
                        deviceId = id,
                        name = copied.name,
                        absolutePath = copied.absolutePath,
                        relativeFolder = folder,
                        mimeType = mime,
                        sizeBytes = copied.length()
                    )
                )
                refreshStorage()
                showToast("Imported ${copied.name} to /$folder")
            } else {
                showToast("Failed to import file")
            }
        }
    }

    fun createTextFile(folder: String, fileName: String, content: String) {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val dir = VmStorageManager.ensureFolder(appContext, id, folder)
            val safe = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "note_${System.currentTimeMillis()}.txt" }
            val file = File(dir, safe)
            file.writeText(content)
            repository.registerFile(
                VirtualFileEntity(
                    deviceId = id,
                    name = file.name,
                    absolutePath = file.absolutePath,
                    relativeFolder = folder,
                    mimeType = "text/plain",
                    sizeBytes = file.length()
                )
            )
            refreshStorage()
            showToast("Saved ${file.name}")
        }
    }

    fun deleteFile(entity: VirtualFileEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.removeFile(entity)
            refreshStorage()
        }
    }

    // Bookmarks
    fun addBookmark(title: String, url: String) {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch { repository.addBookmark(id, title, url) }
    }

    fun deleteBookmark(id: Long) = viewModelScope.launch { repository.deleteBookmark(id) }

    // Real OkHttp Downloads
    fun startDownload(url: String, customFileName: String = "") {
        val id = _activeDeviceId.value ?: return
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("https://")) {
            showToast("Only secure https:// downloads are permitted")
            return
        }
        val inferredName = customFileName.trim().ifBlank {
            Uri.parse(cleanUrl).lastPathSegment?.takeIf { it.isNotBlank() } ?: "download_${System.currentTimeMillis()}"
        }.replace(Regex("[^a-zA-Z0-9._-]"), "_")

        viewModelScope.launch(Dispatchers.IO) {
            val rowId = repository.addDownload(
                DownloadEntity(
                    deviceId = id,
                    fileName = inferredName,
                    sourceUrl = cleanUrl,
                    status = if (isOnline.value) "DOWNLOADING" else "QUEUED"
                )
            )
            if (!isOnline.value) {
                showToast("Offline — queued $inferredName")
                return@launch
            }
            val dir = VmStorageManager.ensureFolder(appContext, id, "Download")
            val dest = File(dir, inferredName)
            try {
                val request = Request.Builder().url(cleanUrl).build()
                downloadClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        repository.updateDownload(
                            DownloadEntity(
                                id = rowId, deviceId = id, fileName = inferredName, sourceUrl = cleanUrl,
                                status = "FAILED", errorMessage = "HTTP ${resp.code}"
                            )
                        )
                        return@launch
                    }
                    val body = resp.body ?: throw IllegalStateException("Empty body")
                    val total = body.contentLength()
                    var readTotal = 0L
                    body.byteStream().use { input ->
                        FileOutputStream(dest).use { out ->
                            val buf = ByteArray(8192)
                            var read: Int
                            while (input.read(buf).also { read = it } != -1) {
                                out.write(buf, 0, read)
                                readTotal += read
                                if (total > 0) {
                                    val pct = ((readTotal * 100) / total).toInt().coerceIn(0, 99)
                                    repository.updateDownload(
                                        DownloadEntity(
                                            id = rowId, deviceId = id, fileName = inferredName, sourceUrl = cleanUrl,
                                            localPath = dest.absolutePath, status = "DOWNLOADING",
                                            progress = pct, totalBytes = total
                                        )
                                    )
                                }
                            }
                        }
                    }
                    repository.updateDownload(
                        DownloadEntity(
                            id = rowId, deviceId = id, fileName = inferredName, sourceUrl = cleanUrl,
                            localPath = dest.absolutePath, status = "COMPLETED",
                            progress = 100, totalBytes = dest.length()
                        )
                    )
                    repository.registerFile(
                        VirtualFileEntity(
                            deviceId = id, name = inferredName, absolutePath = dest.absolutePath,
                            relativeFolder = "Download", mimeType = HostAppBridge.guessMimeType(inferredName),
                            sizeBytes = dest.length()
                        )
                    )
                    refreshStorage()
                    pushNotification("Download Complete", inferredName, BuiltInApps.DOWNLOADS)
                }
            } catch (e: Exception) {
                repository.updateDownload(
                    DownloadEntity(
                        id = rowId, deviceId = id, fileName = inferredName, sourceUrl = cleanUrl,
                        status = "FAILED", errorMessage = e.message ?: "Network error"
                    )
                )
            }
        }
    }

    fun deleteDownload(entity: DownloadEntity) = viewModelScope.launch(Dispatchers.IO) {
        repository.deleteDownload(entity)
        refreshStorage()
    }

    // Apps / APK Metadata Inspector
    fun inspectAndRegisterApk(uri: Uri) {
        val id = _activeDeviceId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val info = HostAppBridge.inspectApkFromUri(appContext, id, uri)
            if (info == null) {
                showToast("Could not read selected APK archive")
                return@launch
            }
            val appEntity = VirtualAppEntity(
                deviceId = id,
                appId = "apk:${info.packageName}",
                label = info.appLabel,
                category = "APK Archive",
                versionName = info.versionName,
                isBuiltIn = false,
                isHostApp = false,
                isInstalled = true,
                storageUsedKb = (info.sizeBytes / 1024L).coerceAtLeast(1L),
                permissionCamera = info.requestedPermissions.any { it.contains("CAMERA") },
                permissionNetwork = info.requestedPermissions.any { it.contains("INTERNET") },
                permissionNotifications = info.requestedPermissions.any { it.contains("NOTIFICATION") },
                apkPath = info.savedCopyPath
            )
            repository.upsertApp(appEntity)
            repository.registerFile(
                VirtualFileEntity(
                    deviceId = id,
                    name = File(info.savedCopyPath).name,
                    absolutePath = info.savedCopyPath,
                    relativeFolder = "Download",
                    mimeType = "application/vnd.android.package-archive",
                    sizeBytes = info.sizeBytes
                )
            )
            refreshStorage()
            showToast("Inspected ${info.appLabel} v${info.versionName} (read-only sandbox)")
        }
    }

    fun updateApp(app: VirtualAppEntity) = viewModelScope.launch { repository.updateApp(app) }
    fun clearAppData(app: VirtualAppEntity) = viewModelScope.launch {
        repository.updateApp(app.copy(storageUsedKb = 64L))
        showToast("Cleared isolated data for ${app.label}")
    }
    fun uninstallAppEntry(app: VirtualAppEntity) = viewModelScope.launch {
        if (app.isBuiltIn) {
            repository.updateApp(app.copy(isInstalled = false, isPinnedOnHome = false))
            showToast("Disabled ${app.label} on this profile")
        } else {
            app.apkPath?.let { runCatching { File(it).delete() } }
            repository.removeAppRow(app.rowId)
            refreshStorage()
            showToast("Removed ${app.label}")
        }
    }
    fun reinstallBuiltInApp(app: VirtualAppEntity) = viewModelScope.launch {
        repository.updateApp(app.copy(isInstalled = true, updatedAt = System.currentTimeMillis()))
        showToast("Enabled ${app.label}")
    }

    // Backups & Sync
    fun createBackup(label: String) {
        val current = activeDevice.value ?: return
        viewModelScope.launch {
            val snap = repository.createBackup(current, label)
            refreshStorage()
            showToast("Backup created: ${snap.label}")
        }
    }

    fun restoreBackup(snapshot: BackupSnapshotEntity) {
        viewModelScope.launch {
            val ok = repository.restoreBackup(snapshot)
            showToast(if (ok) "Restored ${snapshot.label}" else "Backup file missing or corrupted")
        }
    }

    fun deleteBackup(snapshot: BackupSnapshotEntity) {
        viewModelScope.launch {
            repository.deleteBackup(snapshot)
            refreshStorage()
        }
    }

    fun triggerManualSync() {
        val id = _activeDeviceId.value ?: return
        if (!isOnline.value) {
            showToast("Device is offline — changes remain queued in SQLite")
            return
        }
        viewModelScope.launch {
            val count = repository.flushSyncQueue(id)
            showToast(if (count > 0) "Synced $count queued item(s)" else "All profile data is up to date")
        }
    }

    fun setAutoSync(enabled: Boolean) = viewModelScope.launch { repository.prefs.setAutoSyncEnabled(enabled) }

    // Remote Cloud VM Gateway
    fun saveRemoteVmConfig(url: String, token: String) {
        viewModelScope.launch {
            repository.prefs.setRemoteVmConfig(url, token)
            showToast("Saved remote VM endpoint")
        }
    }

    fun testRemoteVmConnection(url: String, token: String) {
        viewModelScope.launch {
            _shell.update { it.copy(remoteVmChecking = true) }
            val result = remoteVmClient.probeHealth(url, token)
            activeDevice.value?.let {
                repository.logActivity(it.id, "VM", "Remote VM health check", result.message)
            }
            _shell.update { it.copy(remoteVmChecking = false, remoteVmProbe = result) }
        }
    }

    fun connectRemoteStream(url: String, token: String) {
        remoteVmClient.connectStream(url, token)
        activeDevice.value?.let {
            viewModelScope.launch { repository.logActivity(it.id, "VM", "Remote VM stream connecting", url) }
        }
    }

    fun disconnectRemoteStream() {
        remoteVmClient.disconnectStream()
    }

    fun sendRemoteTouch(action: String, normX: Float, normY: Float) {
        remoteVmClient.sendTouchEvent(action, normX, normY)
    }

    fun sendRemoteNavKey(key: String) {
        remoteVmClient.sendNavKey(key)
    }

    override fun onCleared() {
        super.onCleared()
        remoteVmClient.disconnectStream()
    }

    class Factory(
        private val context: Context,
        private val repository: VirtualOsRepository,
        private val networkMonitor: NetworkMonitor,
        private val remoteVmClient: RemoteVmClient
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VirtualOsViewModel(context.applicationContext, repository, networkMonitor, remoteVmClient) as T
        }
    }
}
