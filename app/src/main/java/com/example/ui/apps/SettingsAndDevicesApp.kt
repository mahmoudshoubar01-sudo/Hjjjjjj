package com.example.ui.apps

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLogEntity
import com.example.data.BackupSnapshotEntity
import com.example.data.SqliteDiagnostics
import com.example.data.SyncQueueEntity
import com.example.data.SystemImageEntity
import com.example.data.VirtualDeviceEntity
import com.example.system.HostVirtualizationReport
import com.example.system.VmStorageManager
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsAndDevicesApp(
    activeDevice: VirtualDeviceEntity,
    devices: List<VirtualDeviceEntity>,
    avfReport: HostVirtualizationReport,
    usedStorageBytes: Long,
    isOnline: Boolean,
    autoSyncEnabled: Boolean,
    lastSyncMs: Long,
    syncQueue: List<SyncQueueEntity>,
    backups: List<BackupSnapshotEntity>,
    activityLogs: List<ActivityLogEntity>,
    systemImages: List<SystemImageEntity>,
    sqliteDiagnostics: SqliteDiagnostics?,
    onBack: () -> Unit,
    onSwitchDevice: (String) -> Unit,
    onCreateDevice: (name: String, wallpaper: String, resolution: String, quotaMb: Int) -> Unit,
    onUpdateDevice: ((VirtualDeviceEntity) -> VirtualDeviceEntity) -> Unit,
    onSetLock: (lockType: String, secret: String) -> Unit,
    onRestartDevice: () -> Unit,
    onShutDownDevice: () -> Unit,
    onFactoryReset: () -> Unit,
    onDeleteDevice: () -> Unit,
    onCreateBackup: (String) -> Unit,
    onExportRawSqlite: () -> Unit,
    onRefreshSqliteDiagnostics: () -> Unit,
    onRestoreBackup: (BackupSnapshotEntity) -> Unit,
    onDeleteBackup: (BackupSnapshotEntity) -> Unit,
    onImportSystemImage: (android.net.Uri) -> Unit,
    onDeleteSystemImage: (SystemImageEntity) -> Unit,
    onManualSync: () -> Unit,
    onSetAutoSync: (Boolean) -> Unit,
    onOpenRemoteVm: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) }
    var showCreateDevice by remember { mutableStateOf(false) }
    var showLockDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportSystemImage(uri)
    }

    LaunchedEffect(tab, activeDevice.id) {
        if (tab == 2) onRefreshSqliteDiagnostics()
    }

    AppWindowScaffold(
        title = "Settings",
        subtitle = activeDevice.name,
        onBack = onBack
    ) {
        Column(Modifier.fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Device") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Profiles") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("SQLite3") })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("AVF") })
            }

            when (tab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            SettingsCard("Display & Personalization") {
                                var editName by remember(activeDevice.id, activeDevice.name) { mutableStateOf(activeDevice.name) }
                                OutlinedTextField(
                                    value = editName,
                                    onValueChange = { editName = it },
                                    label = { Text("Device Name") },
                                    singleLine = true,
                                    trailingIcon = {
                                        TextButton(onClick = { onUpdateDevice { it.copy(name = editName.trim().ifBlank { it.name }) } }) {
                                            Text("Save")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(10.dp))
                                Text("Wallpaper", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("aurora" to "Aurora", "obsidian" to "Obsidian", "solstice" to "Solstice").forEach { (key, label) ->
                                        FilterChip(
                                            selected = activeDevice.wallpaperKey == key,
                                            onClick = { onUpdateDevice { it.copy(wallpaperKey = key) } },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("Resolution Profile", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("720×1600 (HD+)", "1080×2400 (FHD+)", "1440×3120 (QHD+)").forEach { res ->
                                        FilterChip(
                                            selected = activeDevice.resolutionPreset == res,
                                            onClick = { onUpdateDevice { it.copy(resolutionPreset = res) } },
                                            label = { Text(res.substringBefore(" ")) }
                                        )
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Dark Theme", style = MaterialTheme.typography.bodyLarge)
                                    Switch(
                                        checked = activeDevice.darkTheme,
                                        onCheckedChange = { dark -> onUpdateDevice { it.copy(darkTheme = dark) } }
                                    )
                                }
                            }
                        }
                        item {
                            SettingsCard("Security & Lock Screen") {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text("Protection: ${activeDevice.lockType}", style = MaterialTheme.typography.titleMedium)
                                        Text("Hashed via salted PBKDF2-SHA256", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Button(onClick = { showLockDialog = true }, modifier = Modifier.testTag("configure_lock_button")) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Configure")
                                    }
                                }
                            }
                        }
                        item {
                            SettingsCard("Internet & Offline Sync") {
                                val pendingCount = syncQueue.count { it.status == "PENDING" }
                                val lastText = if (lastSyncMs == 0L) "Never" else SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(lastSyncMs))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(if (isOnline) "Online" else "Offline", color = if (isOnline) Color(0xFF34D399) else Color(0xFFFBBF24), style = MaterialTheme.typography.titleMedium)
                                        Text("Queued: $pendingCount • Last sync: $lastText", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OutlinedButton(onClick = onManualSync) {
                                        Icon(Icons.Rounded.Sync, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Sync")
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Auto-sync when online", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = autoSyncEnabled, onCheckedChange = onSetAutoSync)
                                }
                            }
                        }
                        item {
                            SettingsCard("Power & Maintenance") {
                                Text("Isolated storage used: ${VmStorageManager.formatBytes(usedStorageBytes)} of ${activeDevice.storageQuotaMb / 1024} GB", style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = onRestartDevice, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Restart")
                                    }
                                    OutlinedButton(onClick = onShutDownDevice, modifier = Modifier.weight(1f).testTag("shutdown_device_button")) {
                                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Shut Down")
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = { showResetConfirm = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Factory Reset ${activeDevice.name}")
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Button(
                                onClick = { showCreateDevice = true },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_device_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Create Independent Virtual Phone")
                            }
                        }
                        items(devices, key = { it.id }) { dev ->
                            val isCurrent = dev.id == activeDevice.id
                            Surface(
                                color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(if (isCurrent) 1.5.dp else 0.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                                    .clickable { if (!isCurrent) onSwitchDevice(dev.id) }
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(dev.name, style = MaterialTheme.typography.titleMedium)
                                        Text("${dev.resolutionPreset} • ${dev.storageQuotaMb / 1024} GB • Lock: ${dev.lockType}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (isCurrent) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                        if (devices.size > 1) {
                            item {
                                OutlinedButton(
                                    onClick = { showDeleteConfirm = true },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Delete Current Device (${activeDevice.name})", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    var backupLabel by remember { mutableStateOf("") }
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            SettingsCard("SQLite3 Local Engine (No Cloud DB)") {
                                if (sqliteDiagnostics != null) {
                                    DiagRow("Database", sqliteDiagnostics.dbFileName)
                                    DiagRow("Schema Version", "v${sqliteDiagnostics.schemaVersion} (MIGRATION_1_2)")
                                    DiagRow("Journal Mode", sqliteDiagnostics.journalMode)
                                    DiagRow("File Size", VmStorageManager.formatBytes(sqliteDiagnostics.fileSizeBytes))
                                    DiagRow("Rows (Apps / Notes / Contacts)", "${sqliteDiagnostics.appCount} / ${sqliteDiagnostics.noteCount} / ${sqliteDiagnostics.contactCount}")
                                    DiagRow("Rows (Files / Activity Logs)", "${sqliteDiagnostics.fileCount} / ${sqliteDiagnostics.activityCount}")
                                }
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(onClick = onExportRawSqlite, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Rounded.Storage, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Export Raw SQLite3 .db Backup")
                                }
                            }
                        }
                        item {
                            SettingsCard("Profile JSON Backup & Restore") {
                                OutlinedTextField(
                                    value = backupLabel,
                                    onValueChange = { backupLabel = it },
                                    label = { Text("Snapshot label (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        onCreateBackup(backupLabel)
                                        backupLabel = ""
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("create_backup_button")
                                ) {
                                    Icon(Icons.Rounded.Backup, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Create Backup Snapshot")
                                }
                            }
                        }
                        items(backups, key = { it.id }) { snap ->
                            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(snap.label, style = MaterialTheme.typography.titleMedium)
                                        Text(snap.itemSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(VmStorageManager.formatBytes(snap.sizeBytes), style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily))
                                    }
                                    if (snap.filePath.endsWith(".json")) {
                                        IconButton(onClick = { onRestoreBackup(snap) }) {
                                            Icon(Icons.Rounded.Restore, contentDescription = "Restore backup", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteBackup(snap) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete backup", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                        item {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("Activity History (${activityLogs.size})", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        items(activityLogs.take(25), key = { it.id }) { log ->
                            val stamp = remember(log.timestamp) { SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp)) }
                            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(stamp, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("${log.category} • ${log.action}", style = MaterialTheme.typography.labelLarge)
                                        if (log.detail.isNotBlank()) {
                                            Text(log.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            SettingsCard("Real Virtualization Capability Report") {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(avfReport.activeExecutionMode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(avfReport.summaryReason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider()
                                Spacer(Modifier.height(10.dp))
                                DiagRow("Host Device", avfReport.deviceModel)
                                DiagRow("Host Android / SDK", "${avfReport.hostAndroidVersion} (API ${avfReport.hostSdkInt})")
                                DiagRow("Target SDK", "API ${avfReport.targetSdkInt} (Android 17)")
                                DiagRow("CPU ABIs", avfReport.supportedAbis.joinToString(", "))
                                DiagRow("Host RAM", "${avfReport.availableRamMb} MB free / ${avfReport.totalRamMb} MB total")
                                DiagRow("Host Storage", "${avfReport.availableStorageMb} MB available")
                                DiagRow("/dev/kvm Node", if (avfReport.hasKvmNode) "Present" else "Not exposed")
                                DiagRow("AVF Feature Flag", if (avfReport.hasVirtualizationFeature) "Supported" else "Unavailable")
                                DiagRow("MANAGE_VIRTUAL_MACHINE", if (avfReport.hasManageVmPermission) "Granted" else "Restricted (system-only)")
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = onOpenRemoteVm, modifier = Modifier.fillMaxWidth()) {
                                    Text("Open Cloud VM Stream & Touch Bridge")
                                }
                            }
                        }
                        item {
                            SettingsCard("Local Android System Images (${systemImages.size})") {
                                Text(
                                    "Import Android system image files (.img / .zip) via SAF to store locally in filesDir/vm_images/ with full metadata indexed in SQLite3.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { imagePicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Rounded.FileOpen, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Register System Image File")
                                }
                            }
                        }
                        items(systemImages, key = { it.id }) { img ->
                            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(img.name, style = MaterialTheme.typography.titleMedium)
                                        Text("${img.androidVersion} • ${img.architecture} • ${VmStorageManager.formatBytes(img.sizeBytes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteSystemImage(img) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete image", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDevice) {
        var name by remember { mutableStateOf("Work Phone") }
        var wall by remember { mutableStateOf("obsidian") }
        var res by remember { mutableStateOf("1080×2400 (FHD+)") }
        AlertDialog(
            onDismissRequest = { showCreateDevice = false },
            title = { Text("New Virtual Phone") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Device Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("aurora", "obsidian", "solstice").forEach { w ->
                            FilterChip(selected = wall == w, onClick = { wall = w }, label = { Text(w.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("720×1600 (HD+)", "1080×2400 (FHD+)").forEach { r ->
                            FilterChip(selected = res == r, onClick = { res = r }, label = { Text(r.substringBefore(" ")) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateDevice(name, wall, res, 8192)
                    showCreateDevice = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateDevice = false }) { Text("Cancel") } }
        )
    }

    if (showLockDialog) {
        var mode by remember { mutableStateOf(activeDevice.lockType) }
        var secret by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLockDialog = false },
            title = { Text("Lock Screen Security") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("NONE", "PIN", "PASSWORD").forEach { m ->
                            FilterChip(selected = mode == m, onClick = { mode = m; secret = "" }, label = { Text(m) })
                        }
                    }
                    if (mode != "NONE") {
                        OutlinedTextField(
                            value = secret,
                            onValueChange = { secret = if (mode == "PIN") it.filter(Char::isDigit).take(8) else it },
                            label = { Text(if (mode == "PIN") "New 4–8 digit PIN" else "New password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.testTag("lock_setup_input")
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val valid = mode == "NONE" || secret.length >= 4
                    if (valid) {
                        onSetLock(mode, secret)
                        showLockDialog = false
                    }
                }, modifier = Modifier.testTag("lock_setup_save")) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLockDialog = false }) { Text("Cancel") } }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Factory Reset ${activeDevice.name}?") },
            text = { Text("Clears all Room records, files, and lock credentials inside this profile. Saved backups in persistent storage are preserved.") },
            confirmButton = {
                Button(
                    onClick = { onFactoryReset(); showResetConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Factory Reset") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${activeDevice.name}?") },
            text = { Text("Removes this profile, its backups, and all isolated storage permanently.") },
            confirmButton = {
                Button(
                    onClick = { onDeleteDevice(); showDeleteConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(2.dp))
            content()
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.onSurface)
    }
}
