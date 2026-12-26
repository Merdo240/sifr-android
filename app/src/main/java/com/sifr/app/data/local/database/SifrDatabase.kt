package com.sifr.app.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.sifr.app.core.constants.AppConstants
import com.sifr.app.data.local.dao.PeerDao
import com.sifr.app.data.local.dao.RecordDao
import com.sifr.app.data.local.dao.SyncLogDao
import com.sifr.app.data.local.entities.RecordEntity
import com.sifr.app.data.local.entities.SyncLogEntity
import com.sifr.app.data.local.entities.TrustedPeerEntity

@Database(
    entities = [
        RecordEntity::class,
        TrustedPeerEntity::class,
        SyncLogEntity::class
    ],
    version = AppConstants.DATABASE_VERSION,
    exportSchema = true
)
@TypeConverters(DatabaseConverters::class)
abstract class SifrDatabase : RoomDatabase() {
    abstract fun recordDao(): RecordDao
    abstract fun peerDao(): PeerDao
    abstract fun syncLogDao(): SyncLogDao
}
