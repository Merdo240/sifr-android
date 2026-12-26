package com.sifr.app.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sifr.app.domain.models.RecordItem
import com.sifr.app.domain.models.SyncStatus

@Entity(
    tableName = "records",
    indices = [
        Index(value = ["deleted_at"]),
        Index(value = ["updated_at"]),
        Index(value = ["mother_name"]),
        Index(value = ["person_name"]),
        Index(value = ["sync_status"])
    ]
)
data class RecordEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "mother_name")
    val motherName: String,
    @ColumnInfo(name = "person_name")
    val personName: String,
    @ColumnInfo(name = "note")
    val note: String?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "deleted_at")
    val deletedAt: Long?,
    @ColumnInfo(name = "revision")
    val revision: Long,
    @ColumnInfo(name = "device_id")
    val deviceId: String,
    @ColumnInfo(name = "sync_status")
    val syncStatus: SyncStatus
) {
    fun toDomain(): RecordItem = RecordItem(
        id = id,
        motherName = motherName,
        personName = personName,
        note = note,
        createdAt = createdAt,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
        revision = revision,
        deviceId = deviceId,
        syncStatus = syncStatus
    )

    companion object {
        fun fromDomain(record: RecordItem): RecordEntity = RecordEntity(
            id = record.id,
            motherName = record.motherName,
            personName = record.personName,
            note = record.note,
            createdAt = record.createdAt,
            updatedAt = record.updatedAt,
            deletedAt = record.deletedAt,
            revision = record.revision,
            deviceId = record.deviceId,
            syncStatus = record.syncStatus
        )
    }
}
