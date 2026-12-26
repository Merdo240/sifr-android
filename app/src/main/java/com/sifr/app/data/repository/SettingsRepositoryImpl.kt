package com.sifr.app.data.repository

import androidx.room.withTransaction
import com.sifr.app.data.local.dao.PeerDao
import com.sifr.app.data.local.dao.RecordDao
import com.sifr.app.data.local.dao.SyncLogDao
import com.sifr.app.data.local.database.SifrDatabase
import com.sifr.app.data.local.datastore.AppPreferencesDataStore
import com.sifr.app.domain.models.AppSettings
import com.sifr.app.domain.models.ThemeMode
import com.sifr.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(
    private val preferencesDataStore: AppPreferencesDataStore,
    private val database: SifrDatabase,
    private val recordDao: RecordDao,
    private val peerDao: PeerDao,
    private val syncLogDao: SyncLogDao
) : SettingsRepository {

    override val settingsFlow: Flow<AppSettings> = preferencesDataStore.settingsFlow

    override suspend fun setThemeMode(mode: ThemeMode) {
        preferencesDataStore.setThemeMode(mode)
    }

    override suspend fun setDeviceDisplayName(name: String) {
        preferencesDataStore.setDeviceDisplayName(name)
    }

    override suspend fun clearAllAppData() {
        database.withTransaction {
            recordDao.deleteAll()
            peerDao.deleteAll()
            syncLogDao.deleteAll()
        }
        preferencesDataStore.clearAll()
    }
}
