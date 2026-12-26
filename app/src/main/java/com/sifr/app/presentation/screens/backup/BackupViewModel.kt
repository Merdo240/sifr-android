package com.sifr.app.presentation.screens.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sifr.app.core.constants.AppConstants
import com.sifr.app.core.utils.DateFormatter
import com.sifr.app.core.validation.BackupValidator
import com.sifr.app.domain.models.BackupImportPreview
import com.sifr.app.domain.models.BackupMetadata
import com.sifr.app.domain.repository.BackupRepository
import com.sifr.app.domain.repository.RecordRepository
import com.sifr.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BackupUiState(
    val backupMetadata: BackupMetadata = BackupMetadata(),
    val activeRecordCount: Int = 0,
    val exportPassphrase: String = "",
    val exportConfirmPassphrase: String = "",
    val importPassphrase: String = "",
    val showExportPassphrase: Boolean = false,
    val showImportPassphrase: Boolean = false,
    val isBusy: Boolean = false,
    val pendingImportUri: Uri? = null,
    val importPreview: BackupImportPreview? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupRepository: BackupRepository,
    settingsRepository: SettingsRepository,
    recordRepository: RecordRepository
) : ViewModel() {

    private val localState = MutableStateFlow(BackupUiState())

    val uiState: StateFlow<BackupUiState> = combine(
        localState,
        settingsRepository.settingsFlow,
        recordRepository.observeActiveCount()
    ) { state, settings, count ->
        state.copy(
            backupMetadata = settings.backupMetadata,
            activeRecordCount = count
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BackupUiState()
    )

    fun onExportPassphraseChange(value: String) {
        localState.update { it.copy(exportPassphrase = value, errorMessage = null) }
    }

    fun onExportConfirmPassphraseChange(value: String) {
        localState.update { it.copy(exportConfirmPassphrase = value, errorMessage = null) }
    }

    fun onImportPassphraseChange(value: String) {
        localState.update { it.copy(importPassphrase = value, errorMessage = null) }
    }

    fun toggleExportPassphraseVisibility() {
        localState.update { it.copy(showExportPassphrase = !it.showExportPassphrase) }
    }

    fun toggleImportPassphraseVisibility() {
        localState.update { it.copy(showImportPassphrase = !it.showImportPassphrase) }
    }

    fun suggestedExportFileName(): String {
        val stamp = DateFormatter.formatFileTimestamp(System.currentTimeMillis())
        return "sifr_backup_$stamp.${AppConstants.BACKUP_FILE_EXTENSION}"
    }

    fun validateExportPassphrase(): Boolean {
        val state = localState.value
        val check = BackupValidator.validatePassphrase(state.exportPassphrase)
        if (check is BackupValidator.ValidationOutcome.Invalid) {
            localState.update { it.copy(errorMessage = check.reasonAr, statusMessage = null) }
            return false
        }
        if (state.exportPassphrase != state.exportConfirmPassphrase) {
            localState.update {
                it.copy(
                    errorMessage = "تأكيد كلمة المرور غير متطابق",
                    statusMessage = null
                )
            }
            return false
        }
        return true
    }

    fun performExport(uri: Uri) {
        val passphrase = localState.value.exportPassphrase
        if (!validateExportPassphrase()) return

        localState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
        viewModelScope.launch {
            val result = backupRepository.exportBackup(uri, passphrase)
            if (result.isSuccess) {
                val info = result.getOrNull()
                localState.update {
                    it.copy(
                        isBusy = false,
                        exportPassphrase = "",
                        exportConfirmPassphrase = "",
                        statusMessage = "تم تصدير نسخة مشفرة بنجاح (${info?.importedOrExportedCount ?: 0} سجل · ${DateFormatter.formatFileSize(info?.sizeBytes)})"
                    )
                }
            } else {
                localState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "تعذر إنشاء النسخة الاحتياطية"
                    )
                }
            }
        }
    }

    fun validateImportPassphrase(): Boolean {
        if (localState.value.importPassphrase.isBlank()) {
            localState.update {
                it.copy(
                    errorMessage = "أدخل كلمة مرور النسخة الاحتياطية أولاً قبل اختيار الملف",
                    statusMessage = null
                )
            }
            return false
        }
        return true
    }

    fun onImportFileSelected(uri: Uri) {
        val passphrase = localState.value.importPassphrase
        if (!validateImportPassphrase()) return

        localState.update {
            it.copy(
                isBusy = true,
                errorMessage = null,
                statusMessage = null,
                pendingImportUri = uri,
                importPreview = null
            )
        }
        viewModelScope.launch {
            val result = backupRepository.previewAndVerifyBackup(uri, passphrase)
            if (result.isSuccess) {
                localState.update {
                    it.copy(
                        isBusy = false,
                        importPreview = result.getOrNull()
                    )
                }
            } else {
                localState.update {
                    it.copy(
                        isBusy = false,
                        pendingImportUri = null,
                        errorMessage = result.exceptionOrNull()?.message ?: "تعذر التحقق من ملف النسخة الاحتياطية"
                    )
                }
            }
        }
    }

    fun dismissImportPreview() {
        localState.update { it.copy(pendingImportUri = null, importPreview = null) }
    }

    fun confirmRestore() {
        val uri = localState.value.pendingImportUri ?: return
        val passphrase = localState.value.importPassphrase
        localState.update { it.copy(isBusy = true, errorMessage = null, importPreview = null) }
        viewModelScope.launch {
            val result = backupRepository.restoreBackup(uri, passphrase)
            if (result.isSuccess) {
                val info = result.getOrNull()
                localState.update {
                    it.copy(
                        isBusy = false,
                        pendingImportUri = null,
                        importPassphrase = "",
                        statusMessage = "اكتملت الاستعادة بنجاح (تم دمج ${info?.mergedCount ?: 0} · وتخطي ${info?.skippedCount ?: 0} متطابق)"
                    )
                }
            } else {
                localState.update {
                    it.copy(
                        isBusy = false,
                        pendingImportUri = null,
                        errorMessage = result.exceptionOrNull()?.message ?: "تعذر استعادة النسخة الاحتياطية"
                    )
                }
            }
        }
    }

    fun clearMessages() {
        localState.update { it.copy(statusMessage = null, errorMessage = null) }
    }
}
