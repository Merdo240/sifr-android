package com.sifr.app.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sifr.app.core.constants.AppConstants
import com.sifr.app.core.utils.TextSanitizer
import com.sifr.app.domain.models.AppSettings
import com.sifr.app.domain.models.BackupMetadata
import com.sifr.app.domain.models.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sifrDataStore: DataStore<Preferences> by preferencesDataStore(
    name = AppConstants.DATASTORE_NAME
)

class AppPreferencesDataStore(
    private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_SYNC_TIME = longPreferencesKey("last_sync_time_ms")
        val LAST_BACKUP_TIME = longPreferencesKey("last_backup_time_ms")
        val LAST_BACKUP_SIZE = longPreferencesKey("last_backup_size_bytes")
        val LAST_BACKUP_RECORD_COUNT = intPreferencesKey("last_backup_record_count")
        val LAST_BACKUP_CHECKSUM = stringPreferencesKey("last_backup_checksum_short")
        val DEVICE_DISPLAY_NAME = stringPreferencesKey("device_display_name")
    }

    val settingsFlow: Flow<AppSettings> = context.sifrDataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_MODE]
        val themeMode = runCatching {
            if (themeName != null) ThemeMode.valueOf(themeName) else ThemeMode.DARK
        }.getOrDefault(ThemeMode.DARK)

        AppSettings(
            themeMode = themeMode,
            lastSyncTimeMillis = prefs[Keys.LAST_SYNC_TIME],
            backupMetadata = BackupMetadata(
                lastBackupAtMillis = prefs[Keys.LAST_BACKUP_TIME],
                lastBackupSizeBytes = prefs[Keys.LAST_BACKUP_SIZE],
                lastBackupRecordCount = prefs[Keys.LAST_BACKUP_RECORD_COUNT],
                lastBackupChecksumShort = prefs[Keys.LAST_BACKUP_CHECKSUM]
            ),
            deviceDisplayName = prefs[Keys.DEVICE_DISPLAY_NAME].orEmpty()
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.sifrDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setLastSyncTime(timestampMillis: Long) {
        context.sifrDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_TIME] = timestampMillis
        }
    }

    suspend fun setBackupMetadata(metadata: BackupMetadata) {
        context.sifrDataStore.edit { prefs ->
            metadata.lastBackupAtMillis?.let { prefs[Keys.LAST_BACKUP_TIME] = it }
            metadata.lastBackupSizeBytes?.let { prefs[Keys.LAST_BACKUP_SIZE] = it }
            metadata.lastBackupRecordCount?.let { prefs[Keys.LAST_BACKUP_RECORD_COUNT] = it }
            metadata.lastBackupChecksumShort?.let { prefs[Keys.LAST_BACKUP_CHECKSUM] = it }
        }
    }

    suspend fun setDeviceDisplayName(rawName: String) {
        val sanitized = TextSanitizer.sanitizeSingleLine(rawName, AppConstants.MAX_DEVICE_NAME_LENGTH)
        context.sifrDataStore.edit { prefs ->
            prefs[Keys.DEVICE_DISPLAY_NAME] = sanitized
        }
    }

    suspend fun clearAll() {
        context.sifrDataStore.edit { prefs ->
            val currentTheme = prefs[Keys.THEME_MODE]
            prefs.clear()
            if (currentTheme != null) {
                prefs[Keys.THEME_MODE] = currentTheme
            }
        }
    }
}
