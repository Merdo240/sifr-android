package com.sifr.app.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sifr.app.domain.models.SyncLogSummary

@Entity(tableName = "sync_logs")
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "timestamp")
    val timestamp: Long,
    @ColumnInfo(name = "peer_fingerprint_short")
    val peerFingerprintShort: String,
    @ColumnInfo(name = "sent_count")
    val sentCount: Int,
    @ColumnInfo(name = "received_count")
    val receivedCount: Int,
    @ColumnInfo(name = "conflicts_resolved")
    val conflictsResolved: Int,
    @ColumnInfo(name = "success")
    val success: Boolean,
    @ColumnInfo(name = "error_code")
    val errorCode: String?
) {
    fun toDomain(): SyncLogSummary = SyncLogSummary(
        id = id,
        timestamp = timestamp,
        peerFingerprintShort = peerFingerprintShort,
        sentCount = sentCount,
        receivedCount = receivedCount,
        conflictsResolved = conflictsResolved,
        success = success,
        errorCode = errorCode
    )
}
