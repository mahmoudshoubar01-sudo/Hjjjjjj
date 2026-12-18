package com.example.ui.apps

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CallLogEntity
import com.example.data.ContactEntity
import com.example.data.MessageEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PhoneApp(
    contacts: List<ContactEntity>,
    callLogs: List<CallLogEntity>,
    onBack: () -> Unit,
    onPlaceVirtualCall: (name: String, number: String) -> Unit,
    onSaveContact: (name: String, phone: String, email: String, note: String, isFav: Boolean, id: Long) -> Unit,
    onDeleteContact: (Long) -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var dialed by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    AppWindowScaffold(
        title = "Phone & Contacts",
        subtitle = "${contacts.size} contacts • Isolated profile",
        onBack = onBack,
        floatingActionButton = {
            if (tab == 2) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("add_contact_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add contact")
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Keypad") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Recents") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Contacts") })
            }

            when (tab) {
                0 -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = dialed.ifBlank { "Enter number" },
                                style = MaterialTheme.typography.headlineLarge,
                                color = if (dialed.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                            val matched = contacts.find { it.phone.replace(" ", "") == dialed.replace(" ", "") && dialed.isNotBlank() }
                            if (matched != null) {
                                Text(matched.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            val pad = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#"))
                            pad.forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                    row.forEach { key ->
                                        Box(
                                            modifier = Modifier
                                                .size(66.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .clickable { dialed += key }
                                                .testTag("dial_key_$key"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(key, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (dialed.isNotBlank()) {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialed"))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Open system dialer")
                                }
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981))
                                        .clickable {
                                            if (dialed.isNotBlank()) {
                                                val match = contacts.find { it.phone == dialed }?.name ?: dialed
                                                onPlaceVirtualCall(match, dialed)
                                                tab = 1
                                            }
                                        }
                                        .testTag("place_call_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Log virtual call", tint = Color.White, modifier = Modifier.size(28.dp))
                                }
                                IconButton(onClick = { if (dialed.isNotEmpty()) dialed = dialed.dropLast(1) }) {
                                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete")
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (callLogs.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No call logs yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(callLogs, key = { it.id }) { log ->
                                val fmt = remember(log.timestamp) { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(log.timestamp)) }
                                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            if (log.direction == "OUTGOING") Icons.Rounded.CallMade else Icons.Rounded.CallReceived,
                                            contentDescription = log.direction,
                                            tint = if (log.direction == "OUTGOING") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(log.contactName, style = MaterialTheme.typography.titleMedium)
                                            Text("${log.phoneNumber} • $fmt • ${log.durationSec}s", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onPlaceVirtualCall(log.contactName, log.phoneNumber) }) {
                                            Icon(Icons.Rounded.Call, contentDescription = "Call again", tint = Color(0xFF10B981))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (contacts.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Tap + to add a contact", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(contacts, key = { it.id }) { c ->
                                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(c.name, style = MaterialTheme.typography.titleMedium)
                                                if (c.isFavorite) {
                                                    Spacer(Modifier.width(6.dp))
                                                    Icon(Icons.Rounded.Star, contentDescription = "Favorite", tint = Color(0xFFFBBF24), modifier = Modifier.size(14.dp))
                                                }
                                            }
                                            Text(c.phone, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onPlaceVirtualCall(c.name, c.phone); tab = 1 }) {
                                            Icon(Icons.Rounded.Call, contentDescription = "Call ${c.name}", tint = Color(0xFF10B981))
                                        }
                                        IconButton(onClick = { onDeleteContact(c.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Delete ${c.name}", tint = MaterialTheme.colorScheme.error)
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

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("New Contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.testTag("contact_name_input"))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone number") }, singleLine = true, modifier = Modifier.testTag("contact_phone_input"))
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        onSaveContact(name, phone, email, "", false, 0)
                        showAddDialog = false
                    }
                }, modifier = Modifier.testTag("save_contact_button")) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun MessagesApp(
    messages: List<MessageEntity>,
    contacts: List<ContactEntity>,
    isOnline: Boolean,
    onBack: () -> Unit,
    onSendMessage: (address: String, senderName: String, body: String) -> Unit,
    onDeleteThread: (address: String) -> Unit
) {
    var activeAddress by remember { mutableStateOf<String?>(null) }
    var activeName by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var showNewThread by remember { mutableStateOf(false) }

    val threads = remember(messages) {
        messages.groupBy { it.threadAddress }
            .mapValues { (_, list) -> list.sortedBy { it.timestamp } }
            .entries
            .sortedByDescending { it.value.lastOrNull()?.timestamp ?: 0L }
    }

    if (activeAddress != null) {
        val threadMsgs = messages.filter { it.threadAddress == activeAddress }.sortedBy { it.timestamp }
        AppWindowScaffold(
            title = activeName.ifBlank { activeAddress!! },
            subtitle = if (isOnline) activeAddress else "$activeAddress • Offline queue",
            onBack = { activeAddress = null },
            actions = {
                IconButton(onClick = {
                    onDeleteThread(activeAddress!!)
                    activeAddress = null
                }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete conversation", tint = MaterialTheme.colorScheme.error)
                }
            }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(threadMsgs, key = { it.id }) { m ->
                        val align = if (m.isOutgoing) Alignment.End else Alignment.Start
                        val bg = if (m.isOutgoing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        val fg = if (m.isOutgoing) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = align) {
                            Surface(color = bg, shape = RoundedCornerShape(18.dp)) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text(m.body, color = fg, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = if (m.syncStatus == "PENDING") "Queued offline" else "Saved",
                                        color = fg.copy(alpha = 0.7f),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Message…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("message_compose_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSendMessage(activeAddress!!, activeName, draft)
                                draft = ""
                            }
                        },
                        modifier = Modifier.testTag("message_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    } else {
        AppWindowScaffold(
            title = "Messages",
            subtitle = if (isOnline) "Online • Synced" else "Offline • Saving locally",
            onBack = onBack,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showNewThread = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("new_message_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "New message")
                }
            }
        ) {
            if (threads.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No messages yet. Tap + to start a thread.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(threads, key = { it.key }) { (addr, list) ->
                        val latest = list.last()
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth().clickable {
                                activeAddress = addr
                                activeName = latest.senderName
                            }
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(46.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(latest.senderName.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(latest.senderName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(latest.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewThread) {
        var addr by remember { mutableStateOf(contacts.firstOrNull()?.phone ?: "") }
        var name by remember { mutableStateOf(contacts.firstOrNull()?.name ?: "") }
        AlertDialog(
            onDismissRequest = { showNewThread = false },
            title = { Text("New Conversation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Recipient name") }, singleLine = true)
                    OutlinedTextField(value = addr, onValueChange = { addr = it }, label = { Text("Phone number / address") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (addr.isNotBlank()) {
                        activeAddress = addr.trim()
                        activeName = name.trim().ifBlank { addr.trim() }
                        showNewThread = false
                    }
                }) { Text("Open") }
            },
            dismissButton = { TextButton(onClick = { showNewThread = false }) { Text("Cancel") } }
        )
    }
}
