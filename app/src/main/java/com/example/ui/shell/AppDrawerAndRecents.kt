package com.example.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VirtualAppEntity
import com.example.system.HostAppInfo

@Composable
fun AppDrawerScreen(
    apps: List<VirtualAppEntity>,
    hostApps: List<HostAppInfo>,
    onLaunchApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    val categories = listOf("All", "Communication", "Media", "Productivity", "Internet", "System", "Host Apps")
    var selectedCategory by remember { mutableStateOf("All") }

    val installedApps = apps.filter { it.isInstalled }
    val filteredBuiltIn = installedApps.filter { app ->
        val matchesQuery = query.isBlank() || app.label.contains(query, ignoreCase = true)
        val matchesCat = selectedCategory == "All" || app.category == selectedCategory
        selectedCategory != "Host Apps" && matchesQuery && matchesCat
    }
    val filteredHost = if (selectedCategory == "All" || selectedCategory == "Host Apps") {
        hostApps.filter { query.isBlank() || it.label.contains(query, ignoreCase = true) }
    } else emptyList()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070B14).copy(alpha = 0.88f))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search installed apps…", color = Color.White.copy(alpha = 0.55f)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF38BDF8)) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = Color.White)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF111827),
                unfocusedContainerColor = Color(0xFF111827),
                focusedBorderColor = Color(0xFF38BDF8),
                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth().testTag("drawer_search_input")
        )

        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF38BDF8),
                        selectedLabelColor = Color(0xFF001F2E),
                        labelColor = Color.White.copy(alpha = 0.85f)
                    )
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredBuiltIn, key = { "vm_${it.appId}" }) { app ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onLaunchApp(app.appId) }
                        .padding(4.dp)
                ) {
                    VirtualAppIcon(app.appId, app.label, size = 54.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
            items(filteredHost, key = { "host_${it.packageName}" }) { host ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onLaunchApp("host:${host.packageName}") }
                        .padding(4.dp)
                ) {
                    Box {
                        VirtualAppIcon("host:${host.packageName}", host.label, size = 54.dp)
                        Icon(
                            Icons.Rounded.OpenInNew,
                            contentDescription = "Host app",
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(16.dp)
                                .background(Color(0xFF0F172A), RoundedCornerShape(4.dp))
                                .padding(2.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = host.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFBAE6FD),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun RecentsSwitcherScreen(
    openTasks: List<String>,
    apps: List<VirtualAppEntity>,
    onSelectTask: (String) -> Unit,
    onCloseTask: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070B14).copy(alpha = 0.85f))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Recent Tasks (${openTasks.size})",
            style = MaterialTheme.typography.titleLarge,
            color = Color.White
        )
        Spacer(Modifier.height(18.dp))

        if (openTasks.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Text("No active virtual apps in memory", color = Color.White.copy(alpha = 0.6f))
            }
        } else {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(openTasks, key = { it }) { taskId ->
                    val label = apps.find { it.appId == taskId }?.label
                        ?: taskId.substringAfter(':').replaceFirstChar { it.uppercase() }
                    Surface(
                        color = Color(0xFF0F172A),
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .width(230.dp)
                            .height(340.dp)
                            .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f), RoundedCornerShape(26.dp))
                            .clickable { onSelectTask(taskId) }
                            .testTag("recent_task_$taskId")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    VirtualAppIcon(taskId, label, size = 32.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(label, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onCloseTask(taskId) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close $label", tint = Color.White.copy(alpha = 0.8f))
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                VirtualAppIcon(taskId, label, size = 76.dp)
                                Spacer(Modifier.height(14.dp))
                                Text("Running in isolated task", style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                            }
                            Text(
                                text = "Tap to resume",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onClearAll,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B), contentColor = Color.White),
                shape = RoundedCornerShape(50),
                modifier = Modifier.height(48.dp).testTag("recents_clear_all_button")
            ) {
                Icon(Icons.Rounded.ClearAll, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Clear all")
            }
        }
    }
}
