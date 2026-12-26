package com.sifr.app.di

import android.content.Context
import com.sifr.app.bluetooth.authentication.PeerAuthProtocol
import com.sifr.app.bluetooth.connection.BluetoothController
import com.sifr.app.core.security.DeviceIdentityManager
import com.sifr.app.data.sync.SyncEngine
import com.sifr.app.domain.repository.RecordRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BluetoothModule {

    @Provides
    @Singleton
    fun provideBluetoothController(@ApplicationContext context: Context): BluetoothController =
        BluetoothController(context)

    @Provides
    @Singleton
    fun providePeerAuthProtocol(
        identityManager: DeviceIdentityManager,
        json: Json
    ): PeerAuthProtocol = PeerAuthProtocol(identityManager, json)

    @Provides
    @Singleton
    fun provideSyncEngine(
        recordRepository: RecordRepository,
        json: Json
    ): SyncEngine = SyncEngine(recordRepository, json)
}
