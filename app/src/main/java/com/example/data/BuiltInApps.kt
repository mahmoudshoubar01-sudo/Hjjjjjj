package com.example.data

object BuiltInApps {
    const val PHONE = "builtin:phone"
    const val MESSAGES = "builtin:messages"
    const val CAMERA = "builtin:camera"
    const val GALLERY = "builtin:gallery"
    const val FILES = "builtin:files"
    const val BROWSER = "builtin:browser"
    const val CALCULATOR = "builtin:calculator"
    const val CALENDAR = "builtin:calendar"
    const val CLOCK = "builtin:clock"
    const val NOTES = "builtin:notes"
    const val MUSIC = "builtin:music"
    const val VIDEO = "builtin:video"
    const val DOWNLOADS = "builtin:downloads"
    const val STORE = "builtin:store"
    const val SETTINGS = "builtin:settings"
    const val REMOTE_VM = "builtin:remote_vm"

    fun defaultsForDevice(deviceId: String): List<VirtualAppEntity> = listOf(
        VirtualAppEntity(deviceId = deviceId, appId = PHONE, label = "Phone", category = "Communication", isPinnedOnHome = true, storageUsedKb = 1840),
        VirtualAppEntity(deviceId = deviceId, appId = MESSAGES, label = "Messages", category = "Communication", isPinnedOnHome = true, storageUsedKb = 2240),
        VirtualAppEntity(deviceId = deviceId, appId = BROWSER, label = "Browser", category = "Internet", isPinnedOnHome = true, permissionNetwork = true, storageUsedKb = 4120),
        VirtualAppEntity(deviceId = deviceId, appId = CAMERA, label = "Camera", category = "Media", isPinnedOnHome = true, permissionCamera = true, storageUsedKb = 3080),
        VirtualAppEntity(deviceId = deviceId, appId = GALLERY, label = "Gallery", category = "Media", isPinnedOnHome = true, storageUsedKb = 2560),
        VirtualAppEntity(deviceId = deviceId, appId = FILES, label = "Files", category = "System", isPinnedOnHome = true, storageUsedKb = 1920),
        VirtualAppEntity(deviceId = deviceId, appId = NOTES, label = "Notes", category = "Productivity", isPinnedOnHome = true, storageUsedKb = 980),
        VirtualAppEntity(deviceId = deviceId, appId = CALCULATOR, label = "Calculator", category = "Productivity", isPinnedOnHome = true, permissionNetwork = false, storageUsedKb = 620),
        VirtualAppEntity(deviceId = deviceId, appId = CALENDAR, label = "Calendar", category = "Productivity", isPinnedOnHome = true, storageUsedKb = 1150),
        VirtualAppEntity(deviceId = deviceId, appId = CLOCK, label = "Clock", category = "Productivity", isPinnedOnHome = true, permissionNotifications = true, storageUsedKb = 780),
        VirtualAppEntity(deviceId = deviceId, appId = MUSIC, label = "Music", category = "Media", isPinnedOnHome = false, storageUsedKb = 2100),
        VirtualAppEntity(deviceId = deviceId, appId = VIDEO, label = "Video", category = "Media", isPinnedOnHome = false, storageUsedKb = 2350),
        VirtualAppEntity(deviceId = deviceId, appId = DOWNLOADS, label = "Downloads", category = "Internet", isPinnedOnHome = false, storageUsedKb = 1480),
        VirtualAppEntity(deviceId = deviceId, appId = STORE, label = "App Store", category = "System", isPinnedOnHome = true, storageUsedKb = 2640),
        VirtualAppEntity(deviceId = deviceId, appId = REMOTE_VM, label = "Cloud VM", category = "System", isPinnedOnHome = true, storageUsedKb = 1520),
        VirtualAppEntity(deviceId = deviceId, appId = SETTINGS, label = "Settings", category = "System", isPinnedOnHome = true, storageUsedKb = 1790)
    )

    val dockAppIds = listOf(PHONE, MESSAGES, BROWSER, CAMERA)
}
