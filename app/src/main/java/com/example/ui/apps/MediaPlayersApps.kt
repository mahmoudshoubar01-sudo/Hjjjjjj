package com.example.ui.apps

import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.VirtualFileEntity
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@Composable
fun MusicPlayerApp(
    files: List<VirtualFileEntity>,
    onBack: () -> Unit,
    onImportAudio: (Uri) -> Unit
) {
    val audioFiles = files.filter { it.mimeType.startsWith("audio/") }
    var currentFile by remember { mutableStateOf<VirtualFileEntity?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var posMs by remember { mutableIntStateOf(0) }
    var durMs by remember { mutableIntStateOf(1) }
    val player = remember { MediaPlayer() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportAudio(uri)
    }

    fun playTrack(file: VirtualFileEntity) {
        runCatching {
            player.reset()
            player.setDataSource(file.absolutePath)
            player.prepare()
            durMs = player.duration.coerceAtLeast(1)
            player.start()
            currentFile = file
            isPlaying = true
        }.onFailure { isPlaying = false }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            runCatching {
                posMs = player.currentPosition
                if (!player.isPlaying) isPlaying = false
            }
            delay(400)
        }
    }

    DisposableEffect(Unit) {
        onDispose { runCatching { player.release() } }
    }

    AppWindowScaffold(
        title = "Music Player",
        subtitle = "${audioFiles.size} audio tracks in /Music",
        onBack = onBack,
        actions = {
            IconButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Import audio file")
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
            if (audioFiles.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("No audio files yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { picker.launch(arrayOf("audio/*")) }) { Text("Import Audio") }
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(audioFiles, key = { it.id }) { f ->
                        val active = currentFile?.id == f.id
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().clickable { playTrack(f) }
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Text(f.name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Now Playing Bar
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(currentFile?.name ?: "Select or import an audio track", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Slider(
                        value = posMs.toFloat().coerceIn(0f, durMs.toFloat()),
                        onValueChange = { v ->
                            posMs = v.toInt()
                            runCatching { player.seekTo(posMs) }
                        },
                        valueRange = 0f..durMs.toFloat()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(formatMs(posMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily))
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable {
                                    if (currentFile != null) {
                                        runCatching {
                                            if (isPlaying) { player.pause(); isPlaying = false }
                                            else { player.start(); isPlaying = true }
                                        }
                                    } else {
                                        audioFiles.firstOrNull()?.let { playTrack(it) }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play or pause", tint = MaterialTheme.colorScheme.onPrimary)
                        }
                        Text(formatMs(durMs), style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily))
                    }
                }
            }
        }
    }
}

@Composable
fun VideoPlayerApp(
    files: List<VirtualFileEntity>,
    onBack: () -> Unit,
    onImportVideo: (Uri) -> Unit
) {
    val context = LocalContext.current
    val videos = files.filter { it.mimeType.startsWith("video/") }
    var selected by remember { mutableStateOf<VirtualFileEntity?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportVideo(uri)
    }

    AppWindowScaffold(
        title = "Video Player",
        subtitle = "${videos.size} video(s) in /Movies",
        onBack = onBack,
        actions = {
            IconButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }) {
                Icon(Icons.Rounded.Add, contentDescription = "Pick video")
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (selected != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                            }
                        },
                        update = { vv ->
                            vv.setVideoURI(Uri.fromFile(File(selected!!.absolutePath)))
                            vv.start()
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(selected!!.name, style = MaterialTheme.typography.titleMedium)
            }

            if (videos.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("No videos imported yet", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }) {
                            Text("Import Video")
                        }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(videos, key = { it.id }) { v ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().clickable { selected = v }
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Text(v.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Int): String {
    val sec = (ms / 1000) % 60
    val min = (ms / 60_000)
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
