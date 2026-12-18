package com.example.ui.shell

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BuiltInApps
import java.io.File

data class AppVisualMeta(
    val icon: ImageVector,
    val gradientStart: Color,
    val gradientEnd: Color
)

fun appVisualFor(appId: String): AppVisualMeta = when (appId) {
    BuiltInApps.PHONE -> AppVisualMeta(Icons.Rounded.Phone, Color(0xFF10B981), Color(0xFF047857))
    BuiltInApps.MESSAGES -> AppVisualMeta(Icons.Rounded.Message, Color(0xFF38BDF8), Color(0xFF0284C7))
    BuiltInApps.BROWSER -> AppVisualMeta(Icons.Rounded.Language, Color(0xFF60A5FA), Color(0xFF4F46E5))
    BuiltInApps.CAMERA -> AppVisualMeta(Icons.Rounded.CameraAlt, Color(0xFF475569), Color(0xFF1E293B))
    BuiltInApps.GALLERY -> AppVisualMeta(Icons.Rounded.PhotoLibrary, Color(0xFFF472B6), Color(0xFFDB2777))
    BuiltInApps.FILES -> AppVisualMeta(Icons.Rounded.Folder, Color(0xFFFBBF24), Color(0xFFD97706))
    BuiltInApps.NOTES -> AppVisualMeta(Icons.Rounded.EditNote, Color(0xFFFACC15), Color(0xFFCA8A04))
    BuiltInApps.CALCULATOR -> AppVisualMeta(Icons.Rounded.Calculate, Color(0xFF34D399), Color(0xFF0D9488))
    BuiltInApps.CALENDAR -> AppVisualMeta(Icons.Rounded.CalendarMonth, Color(0xFF818CF8), Color(0xFF4338CA))
    BuiltInApps.CLOCK -> AppVisualMeta(Icons.Rounded.Alarm, Color(0xFFA78BFA), Color(0xFF6D28D9))
    BuiltInApps.MUSIC -> AppVisualMeta(Icons.Rounded.MusicNote, Color(0xFFFB7185), Color(0xFFE11D48))
    BuiltInApps.VIDEO -> AppVisualMeta(Icons.Rounded.PlayCircle, Color(0xFFFB923C), Color(0xFFEA580C))
    BuiltInApps.DOWNLOADS -> AppVisualMeta(Icons.Rounded.Download, Color(0xFF2DD4BF), Color(0xFF0F766E))
    BuiltInApps.STORE -> AppVisualMeta(Icons.Rounded.Storefront, Color(0xFF38BDF8), Color(0xFF7C3AED))
    BuiltInApps.REMOTE_VM -> AppVisualMeta(Icons.Rounded.CloudQueue, Color(0xFF0EA5E9), Color(0xFF1D4ED8))
    BuiltInApps.SETTINGS -> AppVisualMeta(Icons.Rounded.Settings, Color(0xFF64748B), Color(0xFF334155))
    else -> AppVisualMeta(Icons.Rounded.Android, Color(0xFF22C55E), Color(0xFF15803D))
}

@Composable
fun VirtualAppIcon(
    appId: String,
    contentDescription: String,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val meta = appVisualFor(appId)
    val shape = RoundedCornerShape(size * 0.30f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(meta.gradientStart, meta.gradientEnd)))
            .border(1.dp, Color.White.copy(alpha = 0.24f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = meta.icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun WallpaperBackdrop(
    wallpaperKey: String,
    dimAlpha: Float = 0.18f,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        val customFile = if (wallpaperKey.startsWith("/")) File(wallpaperKey) else null
        if (customFile != null && customFile.exists()) {
            AsyncImage(
                model = customFile,
                contentDescription = "Virtual device wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val resId = when (wallpaperKey) {
                "obsidian" -> R.drawable.img_wallpaper_obsidian
                "solstice" -> R.drawable.img_wallpaper_solstice
                else -> R.drawable.img_wallpaper_aurora
            }
            Image(
                painter = painterResource(id = resId),
                contentDescription = "Virtual device wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070B14).copy(alpha = dimAlpha))
        )
    }
}
