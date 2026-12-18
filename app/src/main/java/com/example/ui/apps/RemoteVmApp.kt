package com.example.ui.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.system.HostVirtualizationReport
import com.example.system.RemoteStreamUiState
import com.example.system.RemoteVmProbeResult
import com.example.system.StreamConnectionState
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun RemoteVmApp(
    savedUrl: String,
    savedToken: String,
    avfReport: HostVirtualizationReport,
    probeResult: RemoteVmProbeResult?,
    streamState: RemoteStreamUiState,
    isChecking: Boolean,
    isOnline: Boolean,
    onBack: () -> Unit,
    onSaveConfig: (url: String, token: String) -> Unit,
    onTestConnection: (url: String, token: String) -> Unit,
    onConnectStream: (url: String, token: String) -> Unit,
    onDisconnectStream: () -> Unit,
    onSendTouch: (action: String, normX: Float, normY: Float) -> Unit,
    onSendNavKey: (String) -> Unit
) {
    var url by remember(savedUrl) { mutableStateOf(savedUrl) }
    var token by remember(savedToken) { mutableStateOf(savedToken) }

    AppWindowScaffold(
        title = "Cloud VM Stream",
        subtitle = "WebSocket screen & touch bridge (Cuttlefish / QEMU / Redroid)",
        onBack = onBack
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Remote Screen Viewport (real binary frames only — never simulated)
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Guest Viewport", style = MaterialTheme.typography.titleMedium)
                        val badgeColor = when (streamState.state) {
                            StreamConnectionState.CONNECTED -> Color(0xFF34D399)
                            StreamConnectionState.CONNECTING -> Color(0xFFFBBF24)
                            StreamConnectionState.ERROR -> MaterialTheme.colorScheme.error
                            StreamConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(streamState.state.name, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = badgeColor)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(9f / 14f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF04070D))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .pointerInput(streamState.state) {
                                if (streamState.state == StreamConnectionState.CONNECTED) {
                                    detectTapGestures { offset ->
                                        val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                        onSendTouch("tap", nx, ny)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = streamState.frameBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Live remote Android VM screen",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Icon(Icons.Rounded.CloudQueue, contentDescription = null, tint = Color(0xFF38BDF8))
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    streamState.statusMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Connect to a real wss://<host>/stream endpoint serving JPEG/PNG frames to interact with a cloud-hosted Android 17 guest OS.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.55f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Guest hardware navigation keys
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onSendNavKey("BACK") }, enabled = streamState.state == StreamConnectionState.CONNECTED) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Guest Back")
                        }
                        IconButton(onClick = { onSendNavKey("HOME") }, enabled = streamState.state == StreamConnectionState.CONNECTED) {
                            Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = "Guest Home")
                        }
                        IconButton(onClick = { onSendNavKey("RECENTS") }, enabled = streamState.state == StreamConnectionState.CONNECTED) {
                            Icon(Icons.Rounded.CropSquare, contentDescription = "Guest Recents")
                        }
                        IconButton(onClick = { onSendNavKey("POWER") }, enabled = streamState.state == StreamConnectionState.CONNECTED) {
                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Guest Power")
                        }
                    }
                    Text(
                        "Frames: ${streamState.framesReceived} • Input events sent: ${streamState.inputEventsSent} ${streamState.resolutionLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Connection config
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Gateway Configuration", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Gateway HTTPS URL") },
                        placeholder = { Text("https://vm.example.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = token,
                        onValueChange = { token = it },
                        label = { Text("Bearer Token (optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                onSaveConfig(url, token)
                                onTestConnection(url, token)
                            },
                            enabled = !isChecking && isOnline,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isChecking) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.height(18.dp).width(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.NetworkCheck, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Test /health")
                            }
                        }
                        if (streamState.state == StreamConnectionState.CONNECTED || streamState.state == StreamConnectionState.CONNECTING) {
                            OutlinedButton(onClick = onDisconnectStream, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.LinkOff, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Disconnect")
                            }
                        } else {
                            Button(
                                onClick = {
                                    onSaveConfig(url, token)
                                    onConnectStream(url, token)
                                },
                                enabled = isOnline,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Cast, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Stream")
                            }
                        }
                    }
                    if (!isOnline) {
                        Text("Offline — reconnect to probe or stream a remote cloud VM.", color = Color(0xFFFBBF24), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (probeResult != null) {
                Surface(
                    color = if (probeResult.reachable) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (probeResult.reachable) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (probeResult.reachable) Color(0xFF34D399) else MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                if (probeResult.reachable) "Gateway Online (${probeResult.latencyMs}ms)" else "Gateway Unreachable",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(probeResult.message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Protocol specification card
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Gateway Wire Protocol", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "• GET  https://<host>/health -> HTTP 200\n" +
                            "• WSS  wss://<host>/stream -> server sends binary JPEG/PNG/WebP frames\n" +
                            "• Client sends JSON: {\"type\":\"touch\",\"action\":\"tap\",\"x\":0.5,\"y\":0.5}\n" +
                            "• Client sends JSON: {\"type\":\"key\",\"key\":\"BACK|HOME|RECENTS|POWER\"}\n\n" +
                            "Local AVF mode: ${avfReport.activeExecutionMode}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
