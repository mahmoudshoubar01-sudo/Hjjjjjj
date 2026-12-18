package com.example.ui.apps

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VirtualAppEntity
import com.example.system.HostAppBridge
import com.example.system.HostAppInfo
import com.example.ui.shell.VirtualAppIcon

/**
 * Play-compliant Application Store & Manager:
 * - Manages isolated built-in app profiles, permissions, pinning, and storage cleanup.
 * - Inspects user-selected .apk archives read-only via Storage Access Framework (no DCL / no REQUEST_INSTALL_PACKAGES).
 * - Queries and launches real host-installed apps via declared <queries> intents.
 * - Opens Google Play externally via Intent.ACTION_VIEW.
 */
@Composable
fun AppStoreManagerApp(
    apps: List<VirtualAppEntity>,
    hostApps: List<HostAppInfo>,
    onBack: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onInspectApk: (android.net.Uri) -> Unit,
    onUpdateApp: (VirtualAppEntity) -> Unit,
    onClearData: (VirtualAppEntity) -> Unit,
    onUninstall: (VirtualAppEntity) -> Unit,
    onReinstall: (VirtualAppEntity) -> Unit,
    onRefreshHostApps: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var managingApp by remember { mutableStateOf<VirtualAppEntity?>(null) }

    val apkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onInspectApk(uri)
    }

    AppWindowScaffold(
        title = "App Store & Manager",
        subtitle = "Sandboxed permissions • Host launcher bridge",
        onBack = onBack,
        actions = {
            IconButton(
                onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                modifier = Modifier.testTag("inspect_apk_button")
            ) {
                Icon(Icons.Rounded.FileOpen, contentDescription = "Inspect APK metadata")
            }
            IconButton(onClick = onRefreshHostApps) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh host apps")
            }
        }
    ) {
        Column(Modifier.fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Virtual Apps") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Host Apps (${hostApps.size})") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("APK Inspector") })
            }

            when (tab) {
                0 -> {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(apps, key = { it.rowId }) { app ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().clickable { managingApp = app }
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    VirtualAppIcon(app.appId, app.label, size = 44.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${app.category} • v${app.versionName} • ${app.storageUsedKb} KB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (app.isInstalled) {
                                        OutlinedButton(onClick = { onLaunchApp(app.appId) }) { Text("Open") }
                                    } else {
                                        Button(onClick = { onReinstall(app) }) { Text("Enable") }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Install External Apps", style = MaterialTheme.typography.titleMedium)
                                        Text("Opens Google Play via standard Android Intent.", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Button(onClick = {
                                        HostAppBridge.openExternalUrl(context, "https://play.google.com/store/apps")
                                    }) { Text("Play Store") }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        items(hostApps, key = { it.packageName }) { host ->
                            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    VirtualAppIcon("host:${host.packageName}", host.label, size = 44.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(host.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${host.packageName} • v${host.versionName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onLaunchApp("host:${host.packageName}") }) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Launch ${host.label}", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Read-Only APK Archive Inspector", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Select any .apk file via Storage Access Framework to extract its real package name, version, minimum SDK, and declared permissions inside this profile's isolated /Download directory.\n\nFor Android security and Google Play compliance, third-party APKs are never dynamically executed inside this process; full guest-OS APK installation requires a connected Remote Cloud VM (Cuttlefish/QEMU) or privileged host AVF.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                                    modifier = Modifier.testTag("pick_apk_cta")
                                ) {
                                    Icon(Icons.Rounded.FileOpen, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Select APK Archive")
                                }
                            }
                        }
                        val archives = apps.filter { !it.isBuiltIn }
                        if (archives.isNotEmpty()) {
                            Text("Inspected Archives (${archives.size})", style = MaterialTheme.typography.titleMedium)
                            archives.forEach { a ->
                                Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${a.label} v${a.versionName}", style = MaterialTheme.typography.titleMedium)
                                            Text("${a.appId.removePrefix("apk:")} • ${a.storageUsedKb} KB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onUninstall(a) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Remove archive", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (managingApp != null) {
        val current = apps.find { it.rowId == managingApp!!.rowId } ?: managingApp!!
        AlertDialog(
            onDismissRequest = { managingApp = null },
            title = { Text(current.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Version ${current.versionName} • ${current.storageUsedKb} KB isolated", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PermToggle("Pin on Home Screen", current.isPinnedOnHome) { onUpdateApp(current.copy(isPinnedOnHome = it)) }
                    PermToggle("Camera Permission", current.permissionCamera) { onUpdateApp(current.copy(permissionCamera = it)) }
                    PermToggle("Notifications", current.permissionNotifications) { onUpdateApp(current.copy(permissionNotifications = it)) }
                    PermToggle("Network Access", current.permissionNetwork) { onUpdateApp(current.copy(permissionNetwork = it)) }
                    PermToggle("Isolated Storage", current.permissionStorage) { onUpdateApp(current.copy(permissionStorage = it)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                        OutlinedButton(onClick = { onClearData(current) }) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Clear Data")
                        }
                        if (current.isInstalled) {
                            OutlinedButton(onClick = { onUninstall(current); managingApp = null }) {
                                Text(if (current.isBuiltIn) "Disable" else "Remove", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { managingApp = null }) { Text("Done") } }
        )
    }
}

@Composable
private fun PermToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
