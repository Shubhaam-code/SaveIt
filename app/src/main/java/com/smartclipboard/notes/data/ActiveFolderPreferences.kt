package com.smartclipboard.notes.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.activeFolderDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "smart_clipboard_prefs"
)

/**
 * Persists user preferences (Active Folder ID and Auto Capture state) across app restarts
 * using DataStore Preferences.
 */
class ActiveFolderPreferences(private val context: Context) {

    private val activeFolderIdKey = longPreferencesKey("active_folder_id")
    private val autoCaptureEnabledKey = booleanPreferencesKey("auto_capture_enabled")

    val activeFolderId: Flow<Long?> = context.activeFolderDataStore.data.map { prefs ->
        prefs[activeFolderIdKey]
    }

    val autoCaptureEnabled: Flow<Boolean> = context.activeFolderDataStore.data.map { prefs ->
        prefs[autoCaptureEnabledKey] ?: true
    }

    suspend fun setActiveFolderId(folderId: Long?) {
        context.activeFolderDataStore.edit { prefs ->
            if (folderId == null) {
                prefs.remove(activeFolderIdKey)
            } else {
                prefs[activeFolderIdKey] = folderId
            }
        }
    }

    suspend fun setAutoCaptureEnabled(enabled: Boolean) {
        context.activeFolderDataStore.edit { prefs ->
            prefs[autoCaptureEnabledKey] = enabled
        }
    }
}
