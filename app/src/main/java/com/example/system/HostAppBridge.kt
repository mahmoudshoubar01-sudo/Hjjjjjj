package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileOutputStream

data class HostAppInfo(
    val packageName: String,
    val label: String,
    val versionName: String
)

data class InspectedApkInfo(
    val packageName: String,
    val appLabel: String,
    val versionName: String,
    val minSdk: Int,
    val sizeBytes: Long,
    val savedCopyPath: String,
    val requestedPermissions: List<String>
)

/**
 * Play-compliant PackageManager bridge:
 * - Queries only launcher activities declared in <queries> (no QUERY_ALL_PACKAGES).
 * - Launches real installed apps via standard intents.
 * - Inspects user-selected .apk archives read-only via Storage Access Framework
 *   (no dynamic code execution or REQUEST_INSTALL_PACKAGES).
 */
object HostAppBridge {

    fun queryLaunchableHostApps(context: Context): List<HostAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return resolved
            .filter { it.activityInfo.packageName != context.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm).toString()
                val version = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0)).versionName ?: "1.0"
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkg, 0).versionName ?: "1.0"
                    }
                }.getOrDefault("1.0")
                HostAppInfo(packageName = pkg, label = label, versionName = version)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchHostApp(context: Context, packageName: String): Boolean {
        return runCatching {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun openExternalUrl(context: Context, url: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun inspectApkFromUri(context: Context, deviceId: String, uri: Uri): InspectedApkInfo? {
        return runCatching {
            val name = queryDisplayName(context, uri) ?: "package_${System.currentTimeMillis()}.apk"
            val targetDir = VmStorageManager.ensureFolder(context, deviceId, "Download")
            val safeName = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val destFile = File(targetDir, safeName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output -> input.copyTo(output) }
            } ?: return null

            val pm = context.packageManager
            val flags = PackageManager.GET_PERMISSIONS
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(destFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(destFile.absolutePath, flags)
            }

            if (pkgInfo != null) {
                pkgInfo.applicationInfo?.sourceDir = destFile.absolutePath
                pkgInfo.applicationInfo?.publicSourceDir = destFile.absolutePath
                val label = pkgInfo.applicationInfo?.let { pm.getApplicationLabel(it).toString() }
                    ?: safeName.removeSuffix(".apk")
                InspectedApkInfo(
                    packageName = pkgInfo.packageName,
                    appLabel = label,
                    versionName = pkgInfo.versionName ?: "1.0",
                    minSdk = pkgInfo.applicationInfo?.minSdkVersion ?: 24,
                    sizeBytes = destFile.length(),
                    savedCopyPath = destFile.absolutePath,
                    requestedPermissions = pkgInfo.requestedPermissions?.toList().orEmpty()
                )
            } else {
                InspectedApkInfo(
                    packageName = "archive.unparsed.${System.currentTimeMillis() % 10000}",
                    appLabel = safeName.removeSuffix(".apk"),
                    versionName = "Unknown",
                    minSdk = 24,
                    sizeBytes = destFile.length(),
                    savedCopyPath = destFile.absolutePath,
                    requestedPermissions = emptyList()
                )
            }
        }.getOrNull()
    }

    fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }
}
