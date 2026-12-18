package com.example.system

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * Manages strictly isolated app-private storage directories per virtual device profile:
 *   filesDir/vms/<deviceId>/{DCIM,Documents,Download,Music,Movies,Backups}
 */
object VmStorageManager {
    val defaultFolders = listOf("DCIM", "Documents", "Download", "Music", "Movies", "Backups")

    fun deviceRoot(context: Context, deviceId: String): File {
        val safeId = deviceId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(File(context.filesDir, "vms"), safeId).apply { mkdirs() }
    }

    fun ensureFolder(context: Context, deviceId: String, folderName: String): File {
        val root = deviceRoot(context, deviceId)
        val safeFolder = folderName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "Documents" }
        return File(root, safeFolder).apply { mkdirs() }
    }

    fun backupsDir(context: Context, deviceId: String): File {
        val safeId = deviceId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(File(context.filesDir, "vm_backups"), safeId).apply { mkdirs() }
    }

    fun systemImagesDir(context: Context): File {
        return File(context.filesDir, "vm_images").apply { mkdirs() }
    }

    fun initDeviceDirectories(context: Context, deviceId: String) {
        defaultFolders.forEach { ensureFolder(context, deviceId, it) }
    }

    fun copyUriToDeviceFolder(
        context: Context,
        deviceId: String,
        folderName: String,
        uri: Uri,
        preferredName: String? = null
    ): File? {
        return runCatching {
            val dir = ensureFolder(context, deviceId, folderName)
            val rawName = preferredName
                ?: HostAppBridge.queryDisplayName(context, uri)
                ?: "import_${System.currentTimeMillis()}"
            val safeName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val dest = File(dir, safeName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { out -> input.copyTo(out) }
            } ?: return null
            dest
        }.getOrNull()
    }

    fun computeUsedBytes(context: Context, deviceId: String): Long {
        val root = deviceRoot(context, deviceId)
        return root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun deleteDeviceStorage(context: Context, deviceId: String) {
        deviceRoot(context, deviceId).deleteRecursively()
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
            bytes < 1024L * 1024L * 1024L -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
            else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }
}
