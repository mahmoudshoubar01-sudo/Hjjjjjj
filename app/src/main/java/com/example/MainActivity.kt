package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.BuiltInApps
import com.example.ui.ShellSurface
import com.example.ui.VirtualOsViewModel
import com.example.ui.apps.AppStoreManagerApp
import com.example.ui.apps.BrowserApp
import com.example.ui.apps.CalculatorApp
import com.example.ui.apps.CalendarApp
import com.example.ui.apps.CameraApp
import com.example.ui.apps.ClockApp
import com.example.ui.apps.DownloadsApp
import com.example.ui.apps.FileManagerApp
import com.example.ui.apps.GalleryApp
import com.example.ui.apps.MessagesApp
import com.example.ui.apps.MusicPlayerApp
import com.example.ui.apps.NotesApp
import com.example.ui.apps.PhoneApp
import com.example.ui.apps.RemoteVmApp
import com.example.ui.apps.SettingsAndDevicesApp
import com.example.ui.apps.VideoPlayerApp
import com.example.ui.shell.AppDrawerScreen
import com.example.ui.shell.HomeLauncher
import com.example.ui.shell.LockScreen
import com.example.ui.shell.OsNavigationBar
import com.example.ui.shell.OsStatusBar
import com.example.ui.shell.QuickSettingsShade
import com.example.ui.shell.RecentsSwitcherScreen
import com.example.ui.shell.WallpaperBackdrop
import com.example.ui.theme.VirtualOsTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as VirtualOsApplication

        setContent {
            val vm: VirtualOsViewModel = viewModel(
                factory = VirtualOsViewModel.Factory(
                    context = app,
                    repository = app.repository,
                    networkMonitor = app.networkMonitor,
                    remoteVmClient = app.remoteVmClient
                )
            )
            VirtualOsRoot(vm)
        }
    }
}

@Composable
fun VirtualOsRoot(vm: VirtualOsViewModel) {
    val shell by vm.shell.collectAsStateWithLifecycle()
    val device by vm.activeDevice.collectAsStateWithLifecycle()
    val devices by vm.devices.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val callLogs by vm.callLogs.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val alarms by vm.alarms.collectAsStateWithLifecycle()
    val files by vm.files.collectAsStateWithLifecycle()
    val downloads by vm.downloads.collectAsStateWithLifecycle()
    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val backups by vm.backups.collectAsStateWithLifecycle()
    val syncQueue by vm.syncQueue.collectAsStateWithLifecycle()
    val activityLogs by vm.activityLogs.collectAsStateWithLifecycle()
    val systemImages by vm.systemImages.collectAsStateWithLifecycle()
    val remoteStreamState by vm.remoteStreamState.collectAsStateWithLifecycle()
    val lastSyncMs by vm.lastSyncMs.collectAsStateWithLifecycle()
    val autoSyncEnabled by vm.autoSyncEnabled.collectAsStateWithLifecycle()
    val remoteVmUrl by vm.remoteVmUrl.collectAsStateWithLifecycle()
    val remoteVmToken by vm.remoteVmToken.collectAsStateWithLifecycle()

    LaunchedEffect(shell.statusMessage) {
        if (shell.statusMessage != null) {
            delay(2600)
            vm.clearStatusMessage()
        }
    }

    BackHandler(enabled = shell.surface != ShellSurface.HOME && shell.surface != ShellSurface.LOCK_SCREEN || shell.notificationShadeOpen) {
        vm.navigateBack()
    }

    VirtualOsTheme(darkTheme = device?.darkTheme ?: true) {
        val currentDevice = device
        if (!shell.initialized || currentDevice == null) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xFF070B14)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color(0xFF38BDF8))
                    Spacer(Modifier.height(14.dp))
                    Text("Booting Virtual 17…", color = Color.White, style = MaterialTheme.typography.titleMedium)
                }
            }
            return@VirtualOsTheme
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (shell.surface == ShellSurface.LOCK_SCREEN) {
                LockScreen(
                    device = currentDevice,
                    errorText = shell.unlockError,
                    onUnlockAttempt = { vm.unlockAttempt(it) }
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    WallpaperBackdrop(wallpaperKey = currentDevice.wallpaperKey, dimAlpha = 0.22f)

                    Column(modifier = Modifier.fillMaxSize()) {
                        OsStatusBar(
                            deviceName = currentDevice.name,
                            isOnline = isOnline,
                            wifiEnabled = currentDevice.wifiEnabled,
                            airplaneMode = currentDevice.airplaneMode,
                            batteryPercent = shell.batteryPercent,
                            isCharging = shell.isCharging,
                            notificationCount = shell.notifications.size,
                            onPullShade = { vm.toggleNotificationShade(!shell.notificationShadeOpen) }
                        )

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (shell.surface) {
                                ShellSurface.HOME -> HomeLauncher(
                                    device = currentDevice,
                                    apps = apps,
                                    avfReport = vm.avfReport,
                                    isOnline = isOnline && !currentDevice.airplaneMode,
                                    usedStorageBytes = shell.usedStorageBytes,
                                    pendingSyncCount = syncQueue.count { it.status == "PENDING" },
                                    onLaunchApp = { vm.launchApp(it) },
                                    onOpenDrawer = { vm.openDrawer() },
                                    onOpenDeviceSettings = { vm.launchApp(BuiltInApps.SETTINGS) }
                                )

                                ShellSurface.APP_DRAWER -> AppDrawerScreen(
                                    apps = apps,
                                    hostApps = shell.hostApps,
                                    onLaunchApp = { vm.launchApp(it) }
                                )

                                ShellSurface.RECENTS -> RecentsSwitcherScreen(
                                    openTasks = shell.openTasks,
                                    apps = apps,
                                    onSelectTask = { vm.launchApp(it) },
                                    onCloseTask = { vm.closeTask(it) },
                                    onClearAll = { vm.clearAllTasks() }
                                )

                                ShellSurface.APP -> when (shell.activeAppId) {
                                    BuiltInApps.PHONE -> PhoneApp(
                                        contacts = contacts,
                                        callLogs = callLogs,
                                        onBack = { vm.openHome() },
                                        onPlaceVirtualCall = vm::placeVirtualCall,
                                        onSaveContact = vm::saveContact,
                                        onDeleteContact = vm::deleteContact
                                    )
                                    BuiltInApps.MESSAGES -> MessagesApp(
                                        messages = messages,
                                        contacts = contacts,
                                        isOnline = isOnline && !currentDevice.airplaneMode,
                                        onBack = { vm.openHome() },
                                        onSendMessage = vm::sendMessage,
                                        onDeleteThread = vm::deleteThread
                                    )
                                    BuiltInApps.CAMERA -> CameraApp(
                                        deviceId = currentDevice.id,
                                        onBack = { vm.openHome() },
                                        onPhotoSaved = { file -> vm.registerSavedFile(file, "DCIM", "image/jpeg") },
                                        onOpenGallery = { vm.launchApp(BuiltInApps.GALLERY) }
                                    )
                                    BuiltInApps.GALLERY -> GalleryApp(
                                        files = files,
                                        onBack = { vm.openHome() },
                                        onImportUri = { uri -> vm.importUriToFolder(uri, "DCIM") },
                                        onSetWallpaper = { key -> vm.updateActiveDevice { it.copy(wallpaperKey = key) } },
                                        onDeleteFile = vm::deleteFile
                                    )
                                    BuiltInApps.FILES -> FileManagerApp(
                                        files = files,
                                        usedBytes = shell.usedStorageBytes,
                                        quotaMb = currentDevice.storageQuotaMb,
                                        onBack = { vm.openHome() },
                                        onImportUri = vm::importUriToFolder,
                                        onCreateTextFile = vm::createTextFile,
                                        onDeleteFile = vm::deleteFile
                                    )
                                    BuiltInApps.BROWSER -> BrowserApp(
                                        bookmarks = bookmarks,
                                        isOnline = isOnline,
                                        airplaneMode = currentDevice.airplaneMode,
                                        onBack = { vm.openHome() },
                                        onAddBookmark = vm::addBookmark,
                                        onDeleteBookmark = vm::deleteBookmark
                                    )
                                    BuiltInApps.CALCULATOR -> CalculatorApp(onBack = { vm.openHome() })
                                    BuiltInApps.CALENDAR -> CalendarApp(
                                        events = events,
                                        onBack = { vm.openHome() },
                                        onSaveEvent = vm::saveEvent,
                                        onDeleteEvent = vm::deleteEvent
                                    )
                                    BuiltInApps.CLOCK -> ClockApp(
                                        alarms = alarms,
                                        onBack = { vm.openHome() },
                                        onSaveAlarm = { h, m, label, enabled -> vm.saveAlarm(h, m, label, enabled) },
                                        onToggleAlarm = vm::toggleAlarm,
                                        onDeleteAlarm = vm::deleteAlarm
                                    )
                                    BuiltInApps.NOTES -> NotesApp(
                                        notes = notes,
                                        onBack = { vm.openHome() },
                                        onSaveNote = vm::saveNote,
                                        onDeleteNote = vm::deleteNote
                                    )
                                    BuiltInApps.MUSIC -> MusicPlayerApp(
                                        files = files,
                                        onBack = { vm.openHome() },
                                        onImportAudio = { uri -> vm.importUriToFolder(uri, "Music") }
                                    )
                                    BuiltInApps.VIDEO -> VideoPlayerApp(
                                        files = files,
                                        onBack = { vm.openHome() },
                                        onImportVideo = { uri -> vm.importUriToFolder(uri, "Movies") }
                                    )
                                    BuiltInApps.DOWNLOADS -> DownloadsApp(
                                        downloads = downloads,
                                        isOnline = isOnline && !currentDevice.airplaneMode,
                                        onBack = { vm.openHome() },
                                        onStartDownload = vm::startDownload,
                                        onDeleteDownload = vm::deleteDownload
                                    )
                                    BuiltInApps.STORE -> AppStoreManagerApp(
                                        apps = apps,
                                        hostApps = shell.hostApps,
                                        onBack = { vm.openHome() },
                                        onLaunchApp = { vm.launchApp(it) },
                                        onInspectApk = vm::inspectAndRegisterApk,
                                        onUpdateApp = vm::updateApp,
                                        onClearData = vm::clearAppData,
                                        onUninstall = vm::uninstallAppEntry,
                                        onReinstall = vm::reinstallBuiltInApp,
                                        onRefreshHostApps = vm::refreshHostApps
                                    )
                                    BuiltInApps.REMOTE_VM -> RemoteVmApp(
                                        savedUrl = remoteVmUrl,
                                        savedToken = remoteVmToken,
                                        avfReport = vm.avfReport,
                                        probeResult = shell.remoteVmProbe,
                                        streamState = remoteStreamState,
                                        isChecking = shell.remoteVmChecking,
                                        isOnline = isOnline && !currentDevice.airplaneMode,
                                        onBack = { vm.openHome() },
                                        onSaveConfig = vm::saveRemoteVmConfig,
                                        onTestConnection = vm::testRemoteVmConnection,
                                        onConnectStream = vm::connectRemoteStream,
                                        onDisconnectStream = vm::disconnectRemoteStream,
                                        onSendTouch = vm::sendRemoteTouch,
                                        onSendNavKey = vm::sendRemoteNavKey
                                    )
                                    BuiltInApps.SETTINGS -> SettingsAndDevicesApp(
                                        activeDevice = currentDevice,
                                        devices = devices,
                                        avfReport = vm.avfReport,
                                        usedStorageBytes = shell.usedStorageBytes,
                                        isOnline = isOnline && !currentDevice.airplaneMode,
                                        autoSyncEnabled = autoSyncEnabled,
                                        lastSyncMs = lastSyncMs,
                                        syncQueue = syncQueue,
                                        backups = backups,
                                        activityLogs = activityLogs,
                                        systemImages = systemImages,
                                        sqliteDiagnostics = shell.sqliteDiagnostics,
                                        onBack = { vm.openHome() },
                                        onSwitchDevice = vm::switchDevice,
                                        onCreateDevice = vm::createDevice,
                                        onUpdateDevice = vm::updateActiveDevice,
                                        onSetLock = vm::setDeviceLock,
                                        onRestartDevice = vm::restartDevice,
                                        onShutDownDevice = vm::shutDownDevice,
                                        onFactoryReset = vm::factoryResetActiveDevice,
                                        onDeleteDevice = vm::deleteActiveDevice,
                                        onCreateBackup = vm::createBackup,
                                        onExportRawSqlite = vm::exportRawSqliteBackup,
                                        onRefreshSqliteDiagnostics = vm::refreshSqliteDiagnostics,
                                        onRestoreBackup = vm::restoreBackup,
                                        onDeleteBackup = vm::deleteBackup,
                                        onImportSystemImage = vm::importSystemImage,
                                        onDeleteSystemImage = vm::deleteSystemImage,
                                        onManualSync = vm::triggerManualSync,
                                        onSetAutoSync = vm::setAutoSync,
                                        onOpenRemoteVm = { vm.launchApp(BuiltInApps.REMOTE_VM) }
                                    )
                                    else -> HomeLauncher(
                                        device = currentDevice,
                                        apps = apps,
                                        avfReport = vm.avfReport,
                                        isOnline = isOnline && !currentDevice.airplaneMode,
                                        usedStorageBytes = shell.usedStorageBytes,
                                        pendingSyncCount = syncQueue.count { it.status == "PENDING" },
                                        onLaunchApp = { vm.launchApp(it) },
                                        onOpenDrawer = { vm.openDrawer() },
                                        onOpenDeviceSettings = { vm.launchApp(BuiltInApps.SETTINGS) }
                                    )
                                }

                                ShellSurface.LOCK_SCREEN -> Unit
                            }
                        }

                        OsNavigationBar(
                            onBack = { vm.navigateBack() },
                            onHome = { vm.openHome() },
                            onRecents = { vm.openRecents() }
                        )
                    }

                    QuickSettingsShade(
                        visible = shell.notificationShadeOpen,
                        device = currentDevice,
                        isOnline = isOnline,
                        notifications = shell.notifications,
                        onClose = { vm.toggleNotificationShade(false) },
                        onUpdateDevice = vm::updateActiveDevice,
                        onOpenSettings = { vm.launchApp(BuiltInApps.SETTINGS) },
                        onLock = { vm.lockScreen() },
                        onRestart = { vm.restartDevice() },
                        onOpenNotificationApp = { vm.launchApp(it) },
                        onDismissNotification = vm::dismissNotification,
                        onClearNotifications = vm::clearNotifications
                    )
                }
            }

            // Virtual brightness dimming overlay
            val dim = (1f - currentDevice.brightness).coerceIn(0f, 0.55f)
            if (dim > 0.02f) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
            }

            // Toast notification banner
            AnimatedVisibility(
                visible = shell.statusMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 86.dp, start = 24.dp, end = 24.dp)
            ) {
                Surface(color = Color(0xFF0F172A), shape = RoundedCornerShape(50)) {
                    Text(
                        text = shell.statusMessage.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }

            // Virtual device restart overlay
            AnimatedVisibility(visible = shell.isRebooting, enter = fadeIn(), exit = fadeOut()) {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF070B14)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color(0xFF38BDF8))
                        Spacer(Modifier.height(14.dp))
                        Text("Booting ${currentDevice.name}…", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            // Virtual device shut down overlay
            AnimatedVisibility(visible = shell.isPoweredOff, enter = fadeIn(), exit = fadeOut()) {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Powered off",
                            tint = Color(0xFF475569)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("${currentDevice.name} is powered off", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(18.dp))
                        Button(onClick = { vm.powerOnDevice() }) {
                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
                            Spacer(Modifier.height(0.dp))
                            Text("  Power On")
                        }
                    }
                }
            }
        }
    }
}
