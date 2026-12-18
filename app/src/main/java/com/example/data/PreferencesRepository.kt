package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.virtualOsDataStore: DataStore<Preferences> by preferencesDataStore(name = "virtual_os_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val ACTIVE_DEVICE_ID = stringPreferencesKey("active_device_id")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
        val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
        val REMOTE_VM_URL = stringPreferencesKey("remote_vm_url")
        val REMOTE_VM_TOKEN = stringPreferencesKey("remote_vm_token")
    }

    val activeDeviceId: Flow<String?> = context.virtualOsDataStore.data.map { it[Keys.ACTIVE_DEVICE_ID] }
    val lastSyncMs: Flow<Long> = context.virtualOsDataStore.data.map { it[Keys.LAST_SYNC_MS] ?: 0L }
    val autoSyncEnabled: Flow<Boolean> = context.virtualOsDataStore.data.map { it[Keys.AUTO_SYNC_ENABLED] ?: true }
    val remoteVmUrl: Flow<String> = context.virtualOsDataStore.data.map { it[Keys.REMOTE_VM_URL] ?: "" }
    val remoteVmToken: Flow<String> = context.virtualOsDataStore.data.map { it[Keys.REMOTE_VM_TOKEN] ?: "" }

    suspend fun setActiveDeviceId(id: String) {
        context.virtualOsDataStore.edit { it[Keys.ACTIVE_DEVICE_ID] = id }
    }

    suspend fun setLastSyncMs(timestamp: Long) {
        context.virtualOsDataStore.edit { it[Keys.LAST_SYNC_MS] = timestamp }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        context.virtualOsDataStore.edit { it[Keys.AUTO_SYNC_ENABLED] = enabled }
    }

    suspend fun setRemoteVmConfig(url: String, token: String) {
        context.virtualOsDataStore.edit {
            it[Keys.REMOTE_VM_URL] = url.trim()
            it[Keys.REMOTE_VM_TOKEN] = token.trim()
        }
    }
}
