package com.sifr.app.di

import android.content.Context
import com.sifr.app.core.utils.SystemTimeProvider
import com.sifr.app.core.utils.TimeProvider
import com.sifr.app.data.backup.BackupManager
import com.sifr.app.data.backup.BackupSerializer
import com.sifr.app.data.local.datastore.AppPreferencesDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideTimeProvider(): TimeProvider = SystemTimeProvider()

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun providePreferencesDataStore(@ApplicationContext context: Context): AppPreferencesDataStore =
        AppPreferencesDataStore(context)

    @Provides
    @Singleton
    fun provideBackupManager(@ApplicationContext context: Context): BackupManager =
        BackupManager(context.contentResolver)

    @Provides
    @Singleton
    fun provideBackupSerializer(json: Json): BackupSerializer =
        BackupSerializer(json)
}
