package com.sifr.app.bluetooth.protocol

import com.sifr.app.core.constants.SyncConstants
import com.sifr.app.domain.models.RecordItem
import kotlinx.serialization.Serializable

@Serializable
data class HelloMessage(
    val magic: String = SyncConstants.PROTOCOL_MAGIC,
    val protocolVersion: Int = SyncConstants.PROTOCOL_VERSION,
    val deviceId: String,
    val deviceName: String,
    val identityPublicKeyBase64: String,
    val ephemeralPublicKeyBase64: String,
    val nonceBase64: String
)

@Serializable
data class AuthProofMessage(
    val signatureBase64: String,
    val confirmMacBase64: String
)

@Serializable
data class TrustDecisionMessage(
    val accepted: Boolean
)

@Serializable
data class EncryptedEnvelope(
    val sequence: Long,
    val ciphertextBase64: String
)

@Serializable
data class ManifestEntry(
    val id: String,
    val revision: Long,
    val updatedAt: Long,
    val isDeleted: Boolean
)

@Serializable
sealed class SyncSecurePayload {

    @Serializable
    data class Manifest(
        val senderDeviceId: String,
        val entries: List<ManifestEntry>
    ) : SyncSecurePayload()

    @Serializable
    data class ManifestChunk(
        val senderDeviceId: String,
        val chunkIndex: Int,
        val totalChunks: Int,
        val entries: List<ManifestEntry>
    ) : SyncSecurePayload()

    @Serializable
    data class RecordsBatch(
        val chunkIndex: Int,
        val totalChunks: Int,
        val records: List<RecordItem>
    ) : SyncSecurePayload()

    @Serializable
    data class SyncDone(
        val sentCount: Int,
        val receivedAppliedCount: Int,
        val conflictsResolved: Int,
        val deletedApplied: Int
    ) : SyncSecurePayload()

    @Serializable
    data class ErrorNotice(
        val code: String,
        val messageAr: String
    ) : SyncSecurePayload()
}
