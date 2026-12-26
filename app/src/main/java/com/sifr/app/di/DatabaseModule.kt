package com.sifr.app.di

import android.content.Context
import androidx.room.Room
import com.sifr.app.core.constants.AppConstants
import com.sifr.app.data.local.dao.PeerDao
import com.sifr.app.data.local.dao.RecordDao
import com.sifr.app.data.local.dao.SyncLogDao
import com.sifr.app.data.local.database.SifrDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SifrDatabase =
        Room.databaseBuilder(
            context,
            SifrDatabase::class.java,
            AppConstants.DATABASE_NAME
        )
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()

    @Provides
    fun provideRecordDao(database: SifrDatabase): RecordDao = database.recordDao()

    @Provides
    fun providePeerDao(database: SifrDatabase): PeerDao = database.peerDao()

    @Provides
    fun provideSyncLogDao(database: SifrDatabase): SyncLogDao = database.syncLogDao()
}
