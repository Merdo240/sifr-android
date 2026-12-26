package com.sifr.app.domain.repository

import android.net.Uri
import com.sifr.app.domain.models.AppSettings
import com.sifr.app.domain.models.BackupImportPreview
import com.sifr.app.domain.models.BackupOperationResult
import com.sifr.app.domain.models.BluetoothConnectionState
import com.sifr.app.domain.models.BluetoothPeerDevice
import com.sifr.app.domain.models.RecordItem
import com.sifr.app.domain.models.SyncLogSummary
import com.sifr.app.domain.models.SyncProgress
import com.sifr.app.domain.models.ThemeMode
import com.sifr.app.domain.models.TrustedPeer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface RecordRepository {
    fun observeActiveRecords(): Flow<List<RecordItem>>
    fun searchActiveRecords(query: String): Flow<List<RecordItem>>
    fun observeActiveCount(): Flow<Int>
    fun observePendingSyncCount(): Flow<Int>
    fun observeActiveById(id: String): Flow<RecordItem?>
    suspend fun getById(id: String): RecordItem?
    suspend fun getAllIncludingDeleted(): List<RecordItem>
    suspend fun addRecord(motherName: String, personName: String, note: String?): Result<RecordItem>
    suspend fun updateRecord(id: String, motherName: String, personName: String, note: String?): Result<RecordItem>
    suspend fun softDeleteRecord(id: String): Result<Unit>
    suspend fun mergeIncomingRecords(records: List<RecordItem>): MergeSummary
    suspend fun markRecordsSynced(ids: List<String>)
    suspend fun clearAllRecords()
}

data class MergeSummary(
    val insertedCount: Int,
    val updatedCount: Int,
    val keptLocalCount: Int,
    val noOpCount: Int,
    val conflictsResolvedCount: Int,
    val deletedAppliedCount: Int
) {
    val totalApplied: Int get() = insertedCount + updatedCount + conflictsResolvedCount
}

interface SyncRepository {
    val connectionState: StateFlow<BluetoothConnectionState>
    val syncProgress: StateFlow<SyncProgress>
    val pairedDevices: StateFlow<List<BluetoothPeerDevice>>
    val discoveredDevices: StateFlow<List<BluetoothPeerDevice>>
    val isScanning: StateFlow<Boolean>
    val isBluetoothEnabled: StateFlow<Boolean>
    val hasRequiredPermissions: StateFlow<Boolean>

    fun observeTrustedPeers(): Flow<List<TrustedPeer>>
    fun observeRecentLogs(): Flow<List<SyncLogSummary>>
    fun refreshBluetoothState()
    fun startDiscovery()
    fun stopDiscovery()
    fun startHosting()
    fun stopHosting()
    fun connectToDevice(address: String)
    fun confirmSasAndTrust(accepted: Boolean)
    fun startSyncNow()
    fun disconnect()
    suspend fun removeTrustedPeer(deviceId: String)
    suspend fun clearSyncHistoryAndPeers()
}

interface BackupRepository {
    suspend fun exportBackup(destinationUri: Uri, passphrase: String): Result<BackupOperationResult>
    suspend fun previewAndVerifyBackup(sourceUri: Uri, passphrase: String): Result<BackupImportPreview>
    suspend fun restoreBackup(sourceUri: Uri, passphrase: String): Result<BackupOperationResult>
}

interface SettingsRepository {
    val settingsFlow: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setDeviceDisplayName(name: String)
    suspend fun clearAllAppData()
}
