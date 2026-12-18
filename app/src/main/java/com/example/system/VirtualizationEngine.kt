package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.io.File

data class HostVirtualizationReport(
    val hostAndroidVersion: String,
    val hostSdkInt: Int,
    val targetSdkInt: Int,
    val deviceModel: String,
    val supportedAbis: List<String>,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val availableStorageMb: Long,
    val hasKvmNode: Boolean,
    val hasVirtualizationFeature: Boolean,
    val hasManageVmPermission: Boolean,
    val activeExecutionMode: String,
    val summaryReason: String
)

/**
 * Probes real host hardware & Android permission state to determine whether
 * hardware-backed Android Virtualization Framework (AVF / pVM) is accessible
 * to this app process, or whether the app should run in Local Sandbox Workspace
 * / Cloud-Hosted Remote Android VM Stream mode.
 */
object VirtualizationEngine {
    private const val PERM_MANAGE_VM = "android.permission.MANAGE_VIRTUAL_MACHINE"
    private const val FEATURE_AVF = "android.software.virtualization_framework"

    fun probe(context: Context): HostVirtualizationReport {
        val pm = context.packageManager
        val hasKvm = try {
            File("/dev/kvm").exists()
        } catch (_: Exception) {
            false
        }
        val hasAvfFeature = try {
            pm.hasSystemFeature(FEATURE_AVF)
        } catch (_: Exception) {
            false
        }
        val hasManagePerm = pm.checkPermission(PERM_MANAGE_VM, context.packageName) ==
            PackageManager.PERMISSION_GRANTED

        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)

        val statFs = try {
            StatFs(Environment.getDataDirectory().path)
        } catch (_: Exception) {
            null
        }
        val availStorageMb = if (statFs != null) {
            (statFs.availableBlocksLong * statFs.blockSizeLong) / (1024L * 1024L)
        } else {
            0L
        }

        val canRunLocalPvm = hasKvm && hasAvfFeature && hasManagePerm
        val mode = if (canRunLocalPvm) {
            "AVF Hardware pVM Ready"
        } else {
            "Isolated Local Workspace + Remote VM Bridge"
        }
        val reason = when {
            canRunLocalPvm -> "KVM, AVF feature, and MANAGE_VIRTUAL_MACHINE permission are granted."
            !hasManagePerm && hasAvfFeature ->
                "Host supports AVF hardware, but android.permission.MANAGE_VIRTUAL_MACHINE is restricted to privileged system apps. Use the Remote Cloud VM bridge for a full guest Android 17 kernel or continue in the isolated local workspace."
            !hasKvm ->
                "Host kernel does not expose /dev/kvm to unprivileged apps. Full guest Android 17 OS requires a remote cloud-hosted VM (e.g., Cuttlefish/QEMU) while all local virtual profiles run offline on Room SQLite + app-private storage."
            else ->
                "On-device hypervisor virtualization is unavailable on this host profile. Remote VM bridge and local isolated workspace remain active."
        }

        return HostVirtualizationReport(
            hostAndroidVersion = Build.VERSION.RELEASE ?: "Unknown",
            hostSdkInt = Build.VERSION.SDK_INT,
            targetSdkInt = context.applicationInfo.targetSdkVersion,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            supportedAbis = Build.SUPPORTED_ABIS.toList(),
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            availableStorageMb = availStorageMb,
            hasKvmNode = hasKvm,
            hasVirtualizationFeature = hasAvfFeature,
            hasManageVmPermission = hasManagePerm,
            activeExecutionMode = mode,
            summaryReason = reason
        )
    }
}
