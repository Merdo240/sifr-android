package com.sifr.app.presentation.screens.pairing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sifr.app.core.security.DeviceIdentityManager
import com.sifr.app.domain.models.BluetoothConnectionState
import com.sifr.app.domain.models.BluetoothPeerDevice
import com.sifr.app.domain.models.SyncProgress
import com.sifr.app.domain.models.TrustedPeer
import com.sifr.app.domain.repository.SyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PairingUiState(
    val connectionState: BluetoothConnectionState = BluetoothConnectionState.DISCONNECTED,
    val isBluetoothEnabled: Boolean = false,
    val hasPermissions: Boolean = false,
    val isScanning: Boolean = false,
    val pairedDevices: List<BluetoothPeerDevice> = emptyList(),
    val discoveredDevices: List<BluetoothPeerDevice> = emptyList(),
    val trustedPeers: List<TrustedPeer> = emptyList(),
    val syncProgress: SyncProgress = SyncProgress(),
    val localFingerprintShort: String = ""
)

@HiltViewModel
class PairingViewModel @Inject constructor(
    private val syncRepository: SyncRepository,
    identityManager: DeviceIdentityManager
) : ViewModel() {

    private val localFingerprintShort = runCatching {
        identityManager.getLocalIdentity().fingerprintShort
    }.getOrDefault("—")

    val uiState: StateFlow<PairingUiState> = combine(
        combine(
            syncRepository.connectionState,
            syncRepository.isBluetoothEnabled,
            syncRepository.hasRequiredPermissions,
            syncRepository.isScanning
        ) { conn, enabled, perms, scanning ->
            listOf(conn, enabled, perms, scanning)
        },
        combine(
            syncRepository.pairedDevices,
            syncRepository.discoveredDevices,
            syncRepository.observeTrustedPeers(),
            syncRepository.syncProgress
        ) { paired, discovered, trusted, progress ->
            listOf(paired, discovered, trusted, progress)
        }
    ) { first, second ->
        @Suppress("UNCHECKED_CAST")
        PairingUiState(
            connectionState = first[0] as BluetoothConnectionState,
            isBluetoothEnabled = first[1] as Boolean,
            hasPermissions = first[2] as Boolean,
            isScanning = first[3] as Boolean,
            pairedDevices = second[0] as List<BluetoothPeerDevice>,
            discoveredDevices = second[1] as List<BluetoothPeerDevice>,
            trustedPeers = second[2] as List<TrustedPeer>,
            syncProgress = second[3] as SyncProgress,
            localFingerprintShort = localFingerprintShort
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PairingUiState(localFingerprintShort = localFingerprintShort)
    )

    fun refreshState() = syncRepository.refreshBluetoothState()
    fun startDiscovery() = syncRepository.startDiscovery()
    fun stopDiscovery() = syncRepository.stopDiscovery()
    fun startHosting() = syncRepository.startHosting()
    fun connectToDevice(address: String) = syncRepository.connectToDevice(address)
    fun disconnect() = syncRepository.disconnect()
    fun confirmSas(accepted: Boolean) = syncRepository.confirmSasAndTrust(accepted)

    fun removeTrustedPeer(deviceId: String) {
        viewModelScope.launch {
            syncRepository.removeTrustedPeer(deviceId)
        }
    }

    override fun onCleared() {
        syncRepository.stopDiscovery()
        super.onCleared()
    }
}
