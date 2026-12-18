package com.example.ui.apps

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.VirtualFileEntity
import com.example.system.VmStorageManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CameraApp(
    deviceId: String,
    onBack: () -> Unit,
    onPhotoSaved: (File) -> Unit,
    onOpenGallery: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var useFront by remember { mutableStateOf(false) }
    var captureStatus by remember { mutableStateOf<String?>(null) }
    val imageCapture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) permLauncher.launch(Manifest.permission.CAMERA)
    }

    AppWindowScaffold(
        title = "Camera",
        subtitle = if (hasPermission) "Live CameraX • Saving to /DCIM" else "Camera permission needed",
        onBack = onBack,
        actions = {
            IconButton(onClick = onOpenGallery) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Open gallery")
            }
        }
    ) {
        if (!hasPermission) {
            Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(14.dp))
                Text("Camera Access Required", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Grant camera permission to capture real photos directly into this virtual device's isolated /DCIM storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Allow Camera")
                }
            }
        } else {
            val previewView = remember { PreviewView(context) }

            DisposableEffect(useFront) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val listener = Runnable {
                    runCatching {
                        val provider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val selector = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                        provider.unbindAll()
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                    }.onFailure {
                        captureStatus = "Camera preview unavailable on this device/emulator"
                    }
                }
                cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))
                onDispose {
                    runCatching { cameraProviderFuture.get().unbindAll() }
                }
            }

            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

                if (captureStatus != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp)
                    ) {
                        Text(captureStatus!!, color = Color.White, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(vertical = 22.dp, horizontal = 32.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = onOpenGallery) { Text("Gallery", color = Color.White) }
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(4.dp, Color.White, CircleShape)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable {
                                val dir = VmStorageManager.ensureFolder(context, deviceId, "DCIM")
                                val name = "IMG_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
                                val outFile = File(dir, name)
                                val output = ImageCapture.OutputFileOptions.Builder(outFile).build()
                                imageCapture.takePicture(
                                    output,
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageSavedCallback {
                                        override fun onImageSaved(res: ImageCapture.OutputFileResults) {
                                            onPhotoSaved(outFile)
                                            captureStatus = "Saved $name"
                                        }
                                        override fun onError(exc: ImageCaptureException) {
                                            captureStatus = "Capture failed: ${exc.message}"
                                        }
                                    }
                                )
                            }
                            .testTag("camera_shutter_button")
                    )
                    IconButton(onClick = { useFront = !useFront }) {
                        Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch camera", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun GalleryApp(
    files: List<VirtualFileEntity>,
    onBack: () -> Unit,
    onImportUri: (android.net.Uri) -> Unit,
    onSetWallpaper: (String) -> Unit,
    onDeleteFile: (VirtualFileEntity) -> Unit
) {
    val images = files.filter { it.mimeType.startsWith("image/") }
    val bundled = listOf(
        Triple("aurora", "Aurora", R.drawable.img_wallpaper_aurora),
        Triple("obsidian", "Obsidian", R.drawable.img_wallpaper_obsidian),
        Triple("solstice", "Solstice", R.drawable.img_wallpaper_solstice)
    )
    var selectedFile by remember { mutableStateOf<VirtualFileEntity?>(null) }
    var selectedPreset by remember { mutableStateOf<Triple<String, String, Int>?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImportUri(uri)
    }

    AppWindowScaffold(
        title = "Gallery",
        subtitle = "${images.size} photos • ${bundled.size} wallpapers",
        onBack = onBack,
        actions = {
            IconButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.testTag("gallery_import_button")
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Import photo via Photo Picker")
            }
        }
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(bundled, key = { it.first }) { item ->
                Box(
                    modifier = Modifier
                        .aspectRatio(0.8f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedPreset = item }
                ) {
                    Image(
                        painter = painterResource(item.third),
                        contentDescription = item.second,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        item.second,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            items(images, key = { it.id }) { img ->
                Box(
                    modifier = Modifier
                        .aspectRatio(0.8f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedFile = img }
                ) {
                    AsyncImage(
                        model = File(img.absolutePath),
                        contentDescription = img.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    if (selectedFile != null) {
        val f = selectedFile!!
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AsyncImage(model = File(f.absolutePath), contentDescription = f.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).background(Color.Black.copy(alpha = 0.6f)).padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedFile = null }) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White) }
                Text(f.name, color = Color.White, modifier = Modifier.weight(1f))
                IconButton(onClick = { onSetWallpaper(f.absolutePath); selectedFile = null }) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = "Set wallpaper", tint = Color(0xFF38BDF8))
                }
                IconButton(onClick = { onDeleteFile(f); selectedFile = null }) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFFB7185))
                }
            }
        }
    }

    if (selectedPreset != null) {
        val p = selectedPreset!!
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            Image(painter = painterResource(p.third), contentDescription = p.second, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).background(Color.Black.copy(alpha = 0.72f)).padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(p.second, color = Color.White, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.width(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { selectedPreset = null }) { Text("Close", color = Color.White) }
                    Button(onClick = { onSetWallpaper(p.first); selectedPreset = null }) { Text("Set Wallpaper") }
                }
            }
        }
    }
}
