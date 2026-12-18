package com.example.ui.apps

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.BookmarkEntity
import com.example.data.DownloadEntity
import com.example.data.VirtualFileEntity
import com.example.system.VmStorageManager
import java.io.File

// -------------------- FILE MANAGER --------------------
@Composable
fun FileManagerApp(
    files: List<VirtualFileEntity>,
    usedBytes: Long,
    quotaMb: Int,
    onBack: () -> Unit,
    onImportUri: (android.net.Uri, folder: String) -> Unit,
    onCreateTextFile: (folder: String, name: String, content: String) -> Unit,
    onDeleteFile: (VirtualFileEntity) -> Unit
) {
    val folders = listOf("All") + VmStorageManager.defaultFolders
    var selectedFolder by remember { mutableStateOf("All") }
    var showCreate by remember { mutableStateOf(false) }
    var previewFile by remember { mutableStateOf<VirtualFileEntity?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val target = if (selectedFolder == "All") "Documents" else selectedFolder
            onImportUri(uri, target)
        }
    }

    val shown = files.filter { selectedFolder == "All" || it.relativeFolder == selectedFolder }

    AppWindowScaffold(
        title = "File Manager",
        subtitle = "${VmStorageManager.formatBytes(usedBytes)} / ${quotaMb / 1024} GB isolated",
        onBack = onBack,
        actions = {
            IconButton(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.testTag("files_import_button")) {
                Icon(Icons.Rounded.UploadFile, contentDescription = "Import file via SAF")
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Rounded.Add, contentDescription = "New text file")
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(folders) { folder ->
                    FilterChip(
                        selected = selectedFolder == folder,
                        onClick = { selectedFolder = folder },
                        label = { Text(folder) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (shown.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Folder is empty. Import via SAF or tap +.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(shown, key = { it.id }) { f ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (f.mimeType.startsWith("text/") || f.name.endsWith(".json") || f.name.endsWith(".txt")) {
                                    previewFile = f
                                }
                            }
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (f.mimeType.startsWith("text/")) Icons.Rounded.Description else Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(f.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("/${f.relativeFolder} • ${VmStorageManager.formatBytes(f.sizeBytes)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteFile(f) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete file", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("notes.txt") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create File") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("File name") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Content") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val target = if (selectedFolder == "All") "Documents" else selectedFolder
                    onCreateTextFile(target, name, body)
                    showCreate = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    if (previewFile != null) {
        val textContent = remember(previewFile) {
            runCatching { File(previewFile!!.absolutePath).readText().take(4000) }.getOrDefault("Unable to read file")
        }
        AlertDialog(
            onDismissRequest = { previewFile = null },
            title = { Text(previewFile!!.name) },
            text = { Text(textContent, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { previewFile = null }) { Text("Close") } }
        )
    }
}

// -------------------- BROWSER (REAL WEBVIEW) --------------------
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserApp(
    bookmarks: List<BookmarkEntity>,
    isOnline: Boolean,
    airplaneMode: Boolean,
    onBack: () -> Unit,
    onAddBookmark: (title: String, url: String) -> Unit,
    onDeleteBookmark: (Long) -> Unit
) {
    var urlInput by remember { mutableStateOf("https://developer.android.com") }
    var currentUrl by remember { mutableStateOf("https://developer.android.com") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val connected = isOnline && !airplaneMode

    AppWindowScaffold(
        title = "Browser",
        subtitle = if (connected) currentUrl else "Offline mode",
        onBack = onBack,
        actions = {
            IconButton(onClick = { onAddBookmark(currentUrl.removePrefix("https://").take(28), currentUrl) }) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Bookmark page")
            }
            IconButton(onClick = { webViewRef?.reload() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reload")
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { webViewRef?.goBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back page")
                }
                IconButton(onClick = { webViewRef?.goForward() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward page")
                }
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).testTag("browser_url_input")
                )
                Spacer(Modifier.width(6.dp))
                Button(onClick = {
                    val normalized = urlInput.trim().let {
                        if (it.startsWith("https://")) it else "https://${it.removePrefix("http://")}"
                    }
                    urlInput = normalized
                    currentUrl = normalized
                    webViewRef?.loadUrl(normalized)
                }) { Text("Go") }
            }

            if (bookmarks.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(bookmarks, key = { it.id }) { bm ->
                        FilterChip(
                            selected = currentUrl == bm.url,
                            onClick = {
                                urlInput = bm.url
                                currentUrl = bm.url
                                webViewRef?.loadUrl(bm.url)
                            },
                            label = { Text(bm.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Remove bookmark",
                                    modifier = Modifier.size(16.dp).clickable { onDeleteBookmark(bm.id) }
                                )
                            }
                        )
                    }
                }
            }

            if (!connected) {
                Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("You're Offline", style = MaterialTheme.typography.headlineMedium)
                        Text("Disable Airplane Mode or reconnect to load live HTTPS pages.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val next = request?.url?.toString() ?: return false
                                    return if (next.startsWith("https://")) {
                                        currentUrl = next
                                        urlInput = next
                                        false
                                    } else true
                                }
                            }
                            loadUrl(currentUrl)
                            webViewRef = this
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
            }
        }
    }
}

// -------------------- DOWNLOADS MANAGER (REAL OKHTTP) --------------------
@Composable
fun DownloadsApp(
    downloads: List<DownloadEntity>,
    isOnline: Boolean,
    onBack: () -> Unit,
    onStartDownload: (url: String, fileName: String) -> Unit,
    onDeleteDownload: (DownloadEntity) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }

    AppWindowScaffold(
        title = "Downloads",
        subtitle = if (isOnline) "Ready • Saved to /Download" else "Offline • New items queued",
        onBack = onBack,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Rounded.Download, contentDescription = "Add download URL")
            }
        }
    ) {
        if (downloads.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No downloads yet. Tap + to download an HTTPS file.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(downloads, key = { it.id }) { dl ->
                    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(dl.fileName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${dl.status} • ${dl.sourceUrl}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (!dl.errorMessage.isNullOrBlank()) {
                                        Text(dl.errorMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                IconButton(onClick = { onDeleteDownload(dl) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete download", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (dl.status == "DOWNLOADING") {
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(progress = { dl.progress / 100f }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var url by remember { mutableStateOf("https://") }
        var fileName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("New HTTPS Download") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("File URL (https://...)") }, singleLine = true)
                    OutlinedTextField(value = fileName, onValueChange = { fileName = it }, label = { Text("Save as (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onStartDownload(url, fileName)
                    showAdd = false
                }) { Text("Download") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}
