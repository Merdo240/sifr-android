package com.sifr.app.data.local.database

import androidx.room.TypeConverter
import com.sifr.app.domain.models.SyncStatus

class DatabaseConverters {
    @TypeConverter
    fun fromSyncStatus(status: SyncStatus): String = status.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus =
        runCatching { SyncStatus.valueOf(value) }.getOrDefault(SyncStatus.PENDING_UPLOAD)
}
