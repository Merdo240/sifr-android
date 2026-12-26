package com.sifr.app.presentation.screens.synchronization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sifr.app.domain.models.BluetoothConnectionState
import com.sifr.app.domain.models.SyncLogSummary
import com.sifr.app.domain.models.SyncProgress
import com.sifr.app.domain.repository.RecordRepository
import com.sifr.app.domain.repository.SyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class SyncUiState(
    val connectionState: BluetoothConnectionState = BluetoothConnectionState.DISCONNECTED,
    val syncProgress: SyncProgress = SyncProgress(),
    val pendingRecordCount: Int = 0,
    val recentLogs: List<SyncLogSummary> = emptyList(),
    val hasTrustedPeer: Boolean = false
)

@HiltViewModel
class SyncViewModel @Inject constructor(
    private val syncRepository: SyncRepository,
    recordRepository: RecordRepository
) : ViewModel() {

    val uiState: StateFlow<SyncUiState> = combine(
        syncRepository.connectionState,
        syncRepository.syncProgress,
        recordRepository.observePendingSyncCount(),
        syncRepository.observeRecentLogs(),
        syncRepository.observeTrustedPeers()
    ) { conn, progress, pending, logs, trusted ->
        SyncUiState(
            connectionState = conn,
            syncProgress = progress,
            pendingRecordCount = pending,
            recentLogs = logs,
            hasTrustedPeer = trusted.isNotEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SyncUiState()
    )

    fun startSyncNow() = syncRepository.startSyncNow()
    fun startHosting() = syncRepository.startHosting()
    fun disconnect() = syncRepository.disconnect()
    fun confirmSas(accepted: Boolean) = syncRepository.confirmSasAndTrust(accepted)
    fun refreshState() = syncRepository.refreshBluetoothState()
}
