package com.sifr.app.data.backup

import com.sifr.app.core.constants.SecurityConstants
import com.sifr.app.domain.models.RecordItem
import kotlinx.serialization.Serializable

@Serializable
data class BackupEncryptionHeader(
    val algorithm: String,
    val kdf: String,
    val iterations: Int,
    val saltBase64: String,
    val ivBase64: String
)

@Serializable
data class BackupEnvelope(
    val format: String = SecurityConstants.BACKUP_FORMAT_ID,
    val schemaVersion: Int = SecurityConstants.BACKUP_SCHEMA_VERSION,
    val createdAt: Long,
    val appVersion: String,
    val encryption: BackupEncryptionHeader,
    val payloadSha256: String,
    val ciphertextBase64: String
)

@Serializable
data class BackupPayload(
    val schemaVersion: Int = SecurityConstants.BACKUP_SCHEMA_VERSION,
    val exportedAt: Long,
    val sourceDeviceId: String,
    val records: List<RecordItem>
)
