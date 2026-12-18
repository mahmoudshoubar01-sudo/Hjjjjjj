package com.example.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalWifiOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BuiltInApps
import com.example.data.VirtualDeviceEntity
import com.example.ui.OsNotification
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun rememberCurrentTimeString(pattern: String = "HH:mm"): String {
    var timeText by remember(pattern) {
        mutableStateOf(SimpleDateFormat(pattern, Locale.getDefault()).format(Date()))
    }
    LaunchedEffect(pattern) {
        while (true) {
            timeText = SimpleDateFormat(pattern, Locale.getDefault()).format(Date())
            delay(15_000)
        }
    }
    return timeText
}

@Composable
fun OsStatusBar(
    deviceName: String,
    isOnline: Boolean,
    wifiEnabled: Boolean,
    airplaneMode: Boolean,
    batteryPercent: Int,
    isCharging: Boolean,
    notificationCount: Int,
    onPullShade: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeText = rememberCurrentTimeString("HH:mm")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.25f))
            .windowInsetsPadding(WindowInsets.statusBars)
            .clickable(onClick = onPullShade)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("os_status_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
            Text(
                text = deviceName,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (notificationCount > 0) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (airplaneMode) {
                Icon(Icons.Rounded.AirplanemodeActive, contentDescription = "Airplane mode", tint = Color.White, modifier = Modifier.size(15.dp))
            } else if (isOnline && wifiEnabled) {
                Icon(Icons.Rounded.Wifi, contentDescription = "Online", tint = Color(0xFF38BDF8), modifier = Modifier.size(15.dp))
            } else {
                Icon(Icons.Rounded.SignalWifiOff, contentDescription = "Offline", tint = Color(0xFFFBBF24), modifier = Modifier.size(15.dp))
            }
            Icon(
                if (isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                contentDescription = "Battery $batteryPercent percent",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "$batteryPercent%",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
            Icon(Icons.Rounded.ExpandMore, contentDescription = "Open quick settings", tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun OsNavigationBar(
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF070B14).copy(alpha = 0.90f))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("nav_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(22.dp))
        }
        IconButton(onClick = onHome, modifier = Modifier.testTag("nav_home_button")) {
            Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = "Home", tint = Color.White, modifier = Modifier.size(22.dp))
        }
        IconButton(onClick = onRecents, modifier = Modifier.testTag("nav_recents_button")) {
            Icon(Icons.Rounded.CropSquare, contentDescription = "Recent apps", tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun QuickSettingsShade(
    visible: Boolean,
    device: VirtualDeviceEntity,
    isOnline: Boolean,
    notifications: List<OsNotification>,
    onClose: () -> Unit,
    onUpdateDevice: ((VirtualDeviceEntity) -> VirtualDeviceEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onLock: () -> Unit,
    onRestart: () -> Unit,
    onOpenNotificationApp: (String) -> Unit,
    onDismissNotification: (Long) -> Unit,
    onClearNotifications: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B14).copy(alpha = 0.94f))
                .windowInsetsPadding(WindowInsets.statusBars)
                .clickable(onClick = onClose)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = rememberCurrentTimeString("EEEE, MMM d"),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = if (isOnline && !device.airplaneMode) "${device.name} • Online" else "${device.name} • Offline Mode",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOnline && !device.airplaneMode) Color(0xFF34D399) else Color(0xFFFBBF24)
                        )
                    }
                    Row {
                        IconButton(onClick = onLock, modifier = Modifier.testTag("shade_lock_button")) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Lock screen", tint = Color.White)
                        }
                        IconButton(onClick = onRestart, modifier = Modifier.testTag("shade_restart_button")) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = "Restart virtual device", tint = Color.White)
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("shade_settings_button")) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Quick settings 2x2 grid
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        icon = Icons.Rounded.Wifi,
                        label = "Wi-Fi",
                        sub = if (device.wifiEnabled) (if (isOnline) "Connected" else "No net") else "Off",
                        active = device.wifiEnabled && !device.airplaneMode,
                        onClick = { onUpdateDevice { it.copy(wifiEnabled = !it.wifiEnabled) } },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = Icons.Rounded.Bluetooth,
                        label = "Bluetooth",
                        sub = if (device.bluetoothEnabled) "Ready" else "Off",
                        active = device.bluetoothEnabled,
                        onClick = { onUpdateDevice { it.copy(bluetoothEnabled = !it.bluetoothEnabled) } },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        icon = Icons.Rounded.AirplanemodeActive,
                        label = "Airplane",
                        sub = if (device.airplaneMode) "On" else "Off",
                        active = device.airplaneMode,
                        onClick = { onUpdateDevice { it.copy(airplaneMode = !it.airplaneMode) } },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = Icons.Rounded.DoNotDisturbOn,
                        label = "Do Not Disturb",
                        sub = if (device.dndEnabled) "On" else "Off",
                        active = device.dndEnabled,
                        onClick = { onUpdateDevice { it.copy(dndEnabled = !it.dndEnabled) } },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickTile(
                        icon = Icons.Rounded.DarkMode,
                        label = "Theme",
                        sub = if (device.darkTheme) "Dark" else "Light",
                        active = device.darkTheme,
                        onClick = { onUpdateDevice { it.copy(darkTheme = !it.darkTheme) } },
                        modifier = Modifier.weight(1f)
                    )
                    QuickTile(
                        icon = Icons.Rounded.Settings,
                        label = "Virtual Devices",
                        sub = "Manage",
                        active = false,
                        onClick = { onOpenNotificationApp(BuiltInApps.SETTINGS) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(18.dp))

                // Brightness slider
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.BrightnessHigh, contentDescription = "Brightness", tint = Color(0xFF38BDF8), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Slider(
                        value = device.brightness,
                        onValueChange = { v -> onUpdateDevice { it.copy(brightness = v.coerceIn(0.35f, 1f)) } },
                        valueRange = 0.35f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF38BDF8),
                            activeTrackColor = Color(0xFF38BDF8)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Notifications (${notifications.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    if (notifications.isNotEmpty()) {
                        TextButton(onClick = onClearNotifications) {
                            Text("Clear all", color = Color(0xFF38BDF8))
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (notifications.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("No notifications", color = Color.White.copy(alpha = 0.5f))
                            }
                        }
                    } else {
                        items(notifications, key = { it.id }) { n ->
                            Surface(
                                color = Color(0xFF1E293B).copy(alpha = 0.9f),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenNotificationApp(n.appId) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VirtualAppIcon(n.appId, n.title, size = 36.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(n.title, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                        Text(n.body, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.72f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onDismissNotification(n.id) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss notification", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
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

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    sub: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (active) Color(0xFF38BDF8) else Color(0xFF1E293B)
    val fg = if (active) Color(0xFF001F2E) else Color.White
    Surface(
        color = bg,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, Color.White.copy(alpha = if (active) 0.35f else 0.08f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.75f), maxLines = 1)
            }
        }
    }
}
