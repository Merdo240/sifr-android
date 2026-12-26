package com.sifr.app.data.repository

import android.net.Uri
import com.sifr.app.BuildConfig
import com.sifr.app.core.security.DeviceIdentityManager
import com.sifr.app.core.utils.TimeProvider
import com.sifr.app.core.validation.BackupValidator
import com.sifr.app.data.backup.BackupManager
import com.sifr.app.data.backup.BackupSerializer
import com.sifr.app.data.local.datastore.AppPreferencesDataStore
import com.sifr.app.domain.models.BackupImportPreview
import com.sifr.app.domain.models.BackupMetadata
import com.sifr.app.domain.models.BackupOperationResult
import com.sifr.app.domain.repository.BackupRepository
import com.sifr.app.domain.repository.RecordRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackupRepositoryImpl(
    private val backupManager: BackupManager,
    private val backupSerializer: BackupSerializer,
    private val recordRepository: RecordRepository,
    private val identityManager: DeviceIdentityManager,
    private val preferencesDataStore: AppPreferencesDataStore,
    private val timeProvider: TimeProvider
) : BackupRepository {

    override suspend fun exportBackup(
        destinationUri: Uri,
        passphrase: String
    ): Result<BackupOperationResult> = withContext(Dispatchers.IO) {
        val passphraseValidation = BackupValidator.validatePassphrase(passphrase)
        if (passphraseValidation is BackupValidator.ValidationOutcome.Invalid) {
            return@withContext Result.failure(IllegalArgumentException(passphraseValidation.reasonAr))
        }

        val chars = passphrase.toCharArray()
        try {
            val allRecords = recordRepository.getAllIncludingDeleted()
            val now = timeProvider.nowMillis()
            val (bytes, preview) = backupSerializer.createEncryptedBackup(
                records = allRecords,
                sourceDeviceId = identityManager.getLocalIdentity().deviceId,
                appVersion = BuildConfig.VERSION_NAME,
                createdAtMillis = now,
                passphrase = chars
            )
            backupManager.writeBytes(destinationUri, bytes)
            preferencesDataStore.setBackupMetadata(
                BackupMetadata(
                    lastBackupAtMillis = now,
                    lastBackupSizeBytes = bytes.size.toLong(),
                    lastBackupRecordCount = preview.recordCount,
                    lastBackupChecksumShort = preview.sha256Short
                )
            )
            Result.success(
                BackupOperationResult(
                    importedOrExportedCount = preview.recordCount,
                    sizeBytes = bytes.size.toLong(),
                    timestampMillis = now
                )
            )
        } catch (ex: Exception) {
            Result.failure(ex)
        } finally {
            chars.fill('\u0000')
        }
    }

    override suspend fun previewAndVerifyBackup(
        sourceUri: Uri,
        passphrase: String
    ): Result<BackupImportPreview> = withContext(Dispatchers.IO) {
        if (passphrase.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("أدخل كلمة مرور النسخة الاحتياطية"))
        }
        val chars = passphrase.toCharArray()
        try {
            val fileBytes = backupManager.readBytesSafely(sourceUri)
            val decrypted = backupSerializer.decryptAndValidateBackup(fileBytes, chars)
            Result.success(decrypted.preview)
        } catch (ex: Exception) {
            Result.failure(ex)
        } finally {
            chars.fill('\u0000')
        }
    }

    override suspend fun restoreBackup(
        sourceUri: Uri,
        passphrase: String
    ): Result<BackupOperationResult> = withContext(Dispatchers.IO) {
        if (passphrase.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("أدخل كلمة مرور النسخة الاحتياطية"))
        }
        val chars = passphrase.toCharArray()
        try {
            val fileBytes = backupManager.readBytesSafely(sourceUri)
            val decrypted = backupSerializer.decryptAndValidateBackup(fileBytes, chars)
            val mergeSummary = recordRepository.mergeIncomingRecords(decrypted.payload.records)
            val now = timeProvider.nowMillis()
            Result.success(
                BackupOperationResult(
                    importedOrExportedCount = decrypted.payload.records.size,
                    mergedCount = mergeSummary.insertedCount + mergeSummary.updatedCount,
                    skippedCount = mergeSummary.noOpCount + mergeSummary.keptLocalCount,
                    conflictsResolved = mergeSummary.conflictsResolvedCount,
                    sizeBytes = fileBytes.size.toLong(),
                    timestampMillis = now
                )
            )
        } catch (ex: Exception) {
            Result.failure(ex)
        } finally {
            chars.fill('\u0000')
        }
    }
}
