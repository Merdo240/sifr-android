package com.sifr.app.di

import com.sifr.app.bluetooth.authentication.PeerAuthProtocol
import com.sifr.app.bluetooth.connection.BluetoothController
import com.sifr.app.core.security.DeviceIdentityManager
import com.sifr.app.core.utils.TimeProvider
import com.sifr.app.data.backup.BackupManager
import com.sifr.app.data.backup.BackupSerializer
import com.sifr.app.data.local.dao.PeerDao
import com.sifr.app.data.local.dao.RecordDao
import com.sifr.app.data.local.dao.SyncLogDao
import com.sifr.app.data.local.database.SifrDatabase
import com.sifr.app.data.local.datastore.AppPreferencesDataStore
import com.sifr.app.data.repository.BackupRepositoryImpl
import com.sifr.app.data.repository.RecordRepositoryImpl
import com.sifr.app.data.repository.SettingsRepositoryImpl
import com.sifr.app.data.repository.SyncRepositoryImpl
import com.sifr.app.data.sync.SyncEngine
import com.sifr.app.domain.repository.BackupRepository
import com.sifr.app.domain.repository.RecordRepository
import com.sifr.app.domain.repository.SettingsRepository
import com.sifr.app.domain.repository.SyncRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideRecordRepository(
        database: SifrDatabase,
        recordDao: RecordDao,
        identityManager: DeviceIdentityManager,
        timeProvider: TimeProvider
    ): RecordRepository = RecordRepositoryImpl(database, recordDao, identityManager, timeProvider)

    @Provides
    @Singleton
    fun provideSyncRepository(
        bluetoothController: BluetoothController,
        authProtocol: PeerAuthProtocol,
        syncEngine: SyncEngine,
        identityManager: DeviceIdentityManager,
        peerDao: PeerDao,
        syncLogDao: SyncLogDao,
        preferencesDataStore: AppPreferencesDataStore,
        recordRepository: RecordRepository,
        timeProvider: TimeProvider
    ): SyncRepository = SyncRepositoryImpl(
        bluetoothController = bluetoothController,
        authProtocol = authProtocol,
        syncEngine = syncEngine,
        identityManager = identityManager,
        peerDao = peerDao,
        syncLogDao = syncLogDao,
        preferencesDataStore = preferencesDataStore,
        recordRepository = recordRepository,
        timeProvider = timeProvider
    )

    @Provides
    @Singleton
    fun provideBackupRepository(
        backupManager: BackupManager,
        backupSerializer: BackupSerializer,
        recordRepository: RecordRepository,
        identityManager: DeviceIdentityManager,
        preferencesDataStore: AppPreferencesDataStore,
        timeProvider: TimeProvider
    ): BackupRepository = BackupRepositoryImpl(
        backupManager = backupManager,
        backupSerializer = backupSerializer,
        recordRepository = recordRepository,
        identityManager = identityManager,
        preferencesDataStore = preferencesDataStore,
        timeProvider = timeProvider
    )

    @Provides
    @Singleton
    fun provideSettingsRepository(
        preferencesDataStore: AppPreferencesDataStore,
        database: SifrDatabase,
        recordDao: RecordDao,
        peerDao: PeerDao,
        syncLogDao: SyncLogDao
    ): SettingsRepository = SettingsRepositoryImpl(
        preferencesDataStore = preferencesDataStore,
        database = database,
        recordDao = recordDao,
        peerDao = peerDao,
        syncLogDao = syncLogDao
    )
}
