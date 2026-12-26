package com.sifr.app.domain.models

data class BackupMetadata(
    val lastBackupAtMillis: Long? = null,
    val lastBackupSizeBytes: Long? = null,
    val lastBackupRecordCount: Int? = null,
    val lastBackupChecksumShort: String? = null
)

data class BackupImportPreview(
    val schemaVersion: Int,
    val createdAt: Long,
    val appVersion: String,
    val recordCount: Int,
    val activeCount: Int,
    val deletedCount: Int,
    val fileSizeBytes: Long,
    val sha256Short: String
)

data class BackupOperationResult(
    val importedOrExportedCount: Int,
    val mergedCount: Int = 0,
    val skippedCount: Int = 0,
    val conflictsResolved: Int = 0,
    val sizeBytes: Long = 0,
    val timestampMillis: Long
)
