package com.sifr.app.data.backup

import com.sifr.app.core.constants.SecurityConstants
import com.sifr.app.core.security.BackupCipher
import com.sifr.app.core.security.CryptoManager
import com.sifr.app.core.validation.BackupValidator
import com.sifr.app.domain.models.BackupImportPreview
import com.sifr.app.domain.models.RecordItem
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets

/**
 * Serializes, encrypts, validates, and decrypts portable `.sifr` backups.
 * Uses strict JSON parsing, schema validation, SHA-256 integrity checks,
 * PBKDF2-HMAC-SHA256 key derivation, and authenticated AES-256-GCM.
 */
class BackupSerializer(
    private val json: Json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
        explicitNulls = false
    }
) {

    class BackupFormatException(messageAr: String, cause: Throwable? = null) :
        Exception(messageAr, cause)

    data class DecryptedBackup(
        val envelope: BackupEnvelope,
        val payload: BackupPayload,
        val preview: BackupImportPreview
    )

    fun createEncryptedBackup(
        records: List<RecordItem>,
        sourceDeviceId: String,
        appVersion: String,
        createdAtMillis: Long,
        passphrase: CharArray,
        iterations: Int = SecurityConstants.PBKDF2_ITERATIONS
    ): Pair<ByteArray, BackupImportPreview> {
        when (val validation = BackupValidator.validateRecordsPayload(records)) {
            is BackupValidator.ValidationOutcome.Invalid ->
                throw BackupFormatException(validation.reasonAr)
            BackupValidator.ValidationOutcome.Valid -> Unit
        }

        val payload = BackupPayload(
            schemaVersion = SecurityConstants.BACKUP_SCHEMA_VERSION,
            exportedAt = createdAtMillis,
            sourceDeviceId = sourceDeviceId,
            records = records
        )
        val plaintextBytes = json.encodeToString(payload).toByteArray(StandardCharsets.UTF_8)
        val payloadHash = CryptoManager.sha256Hex(plaintextBytes)
        val aad = buildAad(
            format = SecurityConstants.BACKUP_FORMAT_ID,
            schemaVersion = SecurityConstants.BACKUP_SCHEMA_VERSION,
            createdAt = createdAtMillis,
            appVersion = appVersion,
            payloadSha256 = payloadHash
        )

        val encrypted = BackupCipher.encrypt(
            plaintext = plaintextBytes,
            passphrase = passphrase,
            associatedData = aad,
            iterations = iterations
        )
        plaintextBytes.fill(0)

        val envelope = BackupEnvelope(
            format = SecurityConstants.BACKUP_FORMAT_ID,
            schemaVersion = SecurityConstants.BACKUP_SCHEMA_VERSION,
            createdAt = createdAtMillis,
            appVersion = appVersion,
            encryption = BackupEncryptionHeader(
                algorithm = encrypted.algorithm,
                kdf = encrypted.kdf,
                iterations = encrypted.iterations,
                saltBase64 = encrypted.saltBase64,
                ivBase64 = encrypted.ivBase64
            ),
            payloadSha256 = payloadHash,
            ciphertextBase64 = encrypted.ciphertextBase64
        )
        val outputBytes = json.encodeToString(envelope).toByteArray(StandardCharsets.UTF_8)
        if (outputBytes.size > SecurityConstants.MAX_BACKUP_FILE_BYTES) {
            throw BackupFormatException("حجم النسخة الاحتياطية يتجاوز الحد الأقصى المسموح به")
        }

        val activeCount = records.count { !it.isDeleted }
        val preview = BackupImportPreview(
            schemaVersion = envelope.schemaVersion,
            createdAt = envelope.createdAt,
            appVersion = envelope.appVersion,
            recordCount = records.size,
            activeCount = activeCount,
            deletedCount = records.size - activeCount,
            fileSizeBytes = outputBytes.size.toLong(),
            sha256Short = payloadHash.take(12).uppercase()
        )
        return outputBytes to preview
    }

    fun decryptAndValidateBackup(
        fileBytes: ByteArray,
        passphrase: CharArray
    ): DecryptedBackup {
        if (fileBytes.isEmpty()) {
            throw BackupFormatException("ملف النسخة الاحتياطية فارغ")
        }
        if (fileBytes.size > SecurityConstants.MAX_BACKUP_FILE_BYTES) {
            throw BackupFormatException("حجم الملف يتجاوز الحد المسموح به (10 م.ب)")
        }

        val rawText = runCatching {
            fileBytes.toString(StandardCharsets.UTF_8)
        }.getOrElse {
            throw BackupFormatException("تعذر قراءة الملف كنص UTF-8 صالح", it)
        }

        val envelope = runCatching {
            json.decodeFromString<BackupEnvelope>(rawText)
        }.getOrElse {
            throw BackupFormatException("ملف النسخة الاحتياطية تالف أو بصيغة غير صالحة", it)
        }

        val envelopeValidation = BackupValidator.validateEnvelopeFields(
            format = envelope.format,
            schemaVersion = envelope.schemaVersion,
            algorithm = envelope.encryption.algorithm,
            kdf = envelope.encryption.kdf,
            iterations = envelope.encryption.iterations,
            saltBase64 = envelope.encryption.saltBase64,
            ivBase64 = envelope.encryption.ivBase64,
            ciphertextBase64 = envelope.ciphertextBase64,
            fileSizeBytes = fileBytes.size.toLong()
        )
        if (envelopeValidation is BackupValidator.ValidationOutcome.Invalid) {
            throw BackupFormatException(envelopeValidation.reasonAr)
        }

        val aad = buildAad(
            format = envelope.format,
            schemaVersion = envelope.schemaVersion,
            createdAt = envelope.createdAt,
            appVersion = envelope.appVersion,
            payloadSha256 = envelope.payloadSha256
        )

        val plaintextBytes = try {
            BackupCipher.decrypt(
                blob = BackupCipher.EncryptedBlob(
                    algorithm = envelope.encryption.algorithm,
                    kdf = envelope.encryption.kdf,
                    iterations = envelope.encryption.iterations,
                    saltBase64 = envelope.encryption.saltBase64,
                    ivBase64 = envelope.encryption.ivBase64,
                    ciphertextBase64 = envelope.ciphertextBase64
                ),
                passphrase = passphrase,
                associatedData = aad
            )
        } catch (ex: BackupCipher.WrongPassphraseOrCorruptException) {
            throw BackupFormatException(ex.message ?: "فشل فك التشفير", ex)
        }

        val computedHash = CryptoManager.sha256Hex(plaintextBytes)
        if (!CryptoManager.constantTimeEquals(
                computedHash.toByteArray(StandardCharsets.US_ASCII),
                envelope.payloadSha256.lowercase().toByteArray(StandardCharsets.US_ASCII)
            )
        ) {
            plaintextBytes.fill(0)
            throw BackupFormatException("فشل التحقق من سلامة محتوى النسخة الاحتياطية")
        }

        val payload = try {
            json.decodeFromString<BackupPayload>(plaintextBytes.toString(StandardCharsets.UTF_8))
        } catch (ex: Exception) {
            throw BackupFormatException("بنية السجلات داخل النسخة الاحتياطية غير صالحة", ex)
        } finally {
            plaintextBytes.fill(0)
        }

        if (payload.schemaVersion != envelope.schemaVersion) {
            throw BackupFormatException("تعارض في إصدار Schema داخل ملف النسخة الاحتياطية")
        }

        val recordsValidation = BackupValidator.validateRecordsPayload(payload.records)
        if (recordsValidation is BackupValidator.ValidationOutcome.Invalid) {
            throw BackupFormatException(recordsValidation.reasonAr)
        }

        val activeCount = payload.records.count { !it.isDeleted }
        val preview = BackupImportPreview(
            schemaVersion = envelope.schemaVersion,
            createdAt = envelope.createdAt,
            appVersion = envelope.appVersion,
            recordCount = payload.records.size,
            activeCount = activeCount,
            deletedCount = payload.records.size - activeCount,
            fileSizeBytes = fileBytes.size.toLong(),
            sha256Short = computedHash.take(12).uppercase()
        )
        return DecryptedBackup(envelope = envelope, payload = payload, preview = preview)
    }

    private fun buildAad(
        format: String,
        schemaVersion: Int,
        createdAt: Long,
        appVersion: String,
        payloadSha256: String
    ): ByteArray {
        return "$format|$schemaVersion|$createdAt|$appVersion|$payloadSha256"
            .toByteArray(StandardCharsets.UTF_8)
    }
}
