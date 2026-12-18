package com.example.ui.shell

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.VirtualDeviceEntity

@Composable
fun LockScreen(
    device: VirtualDeviceEntity,
    errorText: String?,
    onUnlockAttempt: (String) -> Unit
) {
    val timeText = rememberCurrentTimeString("HH:mm")
    val dateText = rememberCurrentTimeString("EEEE, MMMM d")
    var secret by remember(device.id, device.lockType) { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize()) {
        WallpaperBackdrop(wallpaperKey = device.wallpaperKey, dimAlpha = 0.38f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(device.name, style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }

            when (device.lockType) {
                "PIN" -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = errorText ?: "Enter PIN to unlock",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (errorText != null) Color(0xFFFB7185) else Color.White.copy(alpha = 0.8f)
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val dots = maxOf(4, secret.length.coerceAtMost(8))
                            repeat(dots) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(if (idx < secret.length) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.25f))
                                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                                )
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
                        rows.forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                                row.forEach { digit ->
                                    PinKey(digit) {
                                        if (secret.length < 8) {
                                            secret += digit
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (secret.isNotEmpty()) secret = secret.dropLast(1) },
                                modifier = Modifier.size(64.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete digit", tint = Color.White)
                            }
                            PinKey("0") {
                                if (secret.length < 8) secret += "0"
                            }
                            IconButton(
                                onClick = {
                                    onUnlockAttempt(secret)
                                    secret = ""
                                },
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF38BDF8))
                                    .testTag("lock_unlock_button")
                            ) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = "Unlock", tint = Color(0xFF001F2E))
                            }
                        }
                    }
                }
                "PASSWORD" -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = secret,
                            onValueChange = { secret = it },
                            label = { Text("Password", color = Color.White.copy(alpha = 0.8f)) },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF38BDF8),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.4f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("lock_password_input")
                        )
                        if (errorText != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(errorText, color = Color(0xFFFB7185), style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { onUnlockAttempt(secret) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color(0xFF001F2E)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("lock_unlock_button")
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Unlock ${device.name}", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                else -> {
                    Button(
                        onClick = { onUnlockAttempt("") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f), contentColor = Color.White),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(52.dp).testTag("lock_unlock_button")
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Tap to unlock")
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKey(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            .clickable(onClick = onClick)
            .testTag("pin_key_$label"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White
        )
    }
}
