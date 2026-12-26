package com.sifr.app.presentation.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sifr.app.core.security.DeviceIdentityManager
import com.sifr.app.domain.models.AppSettings
import com.sifr.app.domain.models.ThemeMode
import com.sifr.app.domain.models.TrustedPeer
import com.sifr.app.domain.repository.SettingsRepository
import com.sifr.app.domain.repository.SyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val trustedPeers: List<TrustedPeer> = emptyList(),
    val localFingerprintShort: String = "",
    val feedbackMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val syncRepository: SyncRepository,
    identityManager: DeviceIdentityManager
) : ViewModel() {

    private val localFingerprint = runCatching {
        identityManager.getLocalIdentity().fingerprintShort
    }.getOrDefault("—")

    private val feedback = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settingsFlow,
        syncRepository.observeTrustedPeers(),
        feedback
    ) { settings, peers, message ->
        SettingsUiState(
            settings = settings,
            trustedPeers = peers,
            localFingerprintShort = localFingerprint,
            feedbackMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(localFingerprintShort = localFingerprint)
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setDeviceDisplayName(name: String) {
        viewModelScope.launch {
            settingsRepository.setDeviceDisplayName(name)
            feedback.value = "تم تحديث اسم الجهاز"
        }
    }

    fun removeTrustedPeer(deviceId: String) {
        viewModelScope.launch {
            syncRepository.removeTrustedPeer(deviceId)
            feedback.value = "تمت إزالة الجهاز من القائمة الموثوقة"
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            syncRepository.disconnect()
            settingsRepository.clearAllAppData()
            feedback.value = "تم مسح جميع بيانات التطبيق المحلية"
        }
    }

    fun clearFeedback() {
        feedback.value = null
    }
}
