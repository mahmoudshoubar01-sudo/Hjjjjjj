package com.example

import android.app.Application
import com.example.data.PreferencesRepository
import com.example.data.VirtualOsDatabase
import com.example.data.VirtualOsRepository
import com.example.system.NetworkMonitor
import com.example.system.RemoteVmClient
import com.example.system.ensureAlarmChannel

class VirtualOsApplication : Application() {
    val database: VirtualOsDatabase by lazy { VirtualOsDatabase.getInstance(this) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(this) }
    val repository: VirtualOsRepository by lazy {
        VirtualOsRepository(this, database.dao(), preferencesRepository)
    }
    val networkMonitor: NetworkMonitor by lazy { NetworkMonitor(this) }
    val remoteVmClient: RemoteVmClient by lazy { RemoteVmClient() }

    override fun onCreate() {
        super.onCreate()
        ensureAlarmChannel(this)
    }
}
