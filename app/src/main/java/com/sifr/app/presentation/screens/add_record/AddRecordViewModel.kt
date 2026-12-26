package com.sifr.app.presentation.screens.add_record

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sifr.app.core.constants.AppConstants
import com.sifr.app.core.validation.RecordValidator
import com.sifr.app.domain.usecases.AddRecordUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecordFormUiState(
    val motherName: String = "",
    val personName: String = "",
    val note: String = "",
    val motherNameError: String? = null,
    val personNameError: String? = null,
    val noteError: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val generalError: String? = null,
    val lastUpdatedMillis: Long? = null,
    val isLoading: Boolean = false
)

@HiltViewModel
class AddRecordViewModel @Inject constructor(
    private val addRecordUseCase: AddRecordUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecordFormUiState())
    val uiState: StateFlow<RecordFormUiState> = _uiState.asStateFlow()

    private var lastSubmitElapsed = 0L

    fun onMotherNameChange(value: String) {
        val limited = value.take(AppConstants.MAX_MOTHER_NAME_LENGTH + 5)
        _uiState.update { state ->
            val validation = RecordValidator.validateInput(limited, state.personName, state.note)
            state.copy(
                motherName = limited,
                motherNameError = validation.motherNameError,
                generalError = null
            )
        }
    }

    fun onPersonNameChange(value: String) {
        val limited = value.take(AppConstants.MAX_PERSON_NAME_LENGTH + 5)
        _uiState.update { state ->
            val validation = RecordValidator.validateInput(state.motherName, limited, state.note)
            state.copy(
                personName = limited,
                personNameError = validation.personNameError,
                generalError = null
            )
        }
    }

    fun onNoteChange(value: String) {
        val limited = value.take(AppConstants.MAX_NOTE_LENGTH + 10)
        _uiState.update { state ->
            val validation = RecordValidator.validateInput(state.motherName, state.personName, limited)
            state.copy(
                note = limited,
                noteError = validation.noteError,
                generalError = null
            )
        }
    }

    fun onSaveClick() {
        val nowElapsed = SystemClock.elapsedRealtime()
        if (_uiState.value.isSaving || _uiState.value.isSaved) return
        if (nowElapsed - lastSubmitElapsed < AppConstants.DOUBLE_CLICK_GUARD_MS) return

        val current = _uiState.value
        val validation = RecordValidator.validateInput(
            current.motherName,
            current.personName,
            current.note
        )
        if (!validation.isValid) {
            _uiState.update {
                it.copy(
                    motherNameError = validation.motherNameError,
                    personNameError = validation.personNameError,
                    noteError = validation.noteError
                )
            }
            return
        }

        lastSubmitElapsed = nowElapsed
        _uiState.update { it.copy(isSaving = true, generalError = null) }

        viewModelScope.launch {
            val result = addRecordUseCase(
                motherName = validation.motherName,
                personName = validation.personName,
                note = validation.note
            )
            if (result.isSuccess) {
                _uiState.update { it.copy(isSaving = false, isSaved = true) }
            } else {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        generalError = result.exceptionOrNull()?.message ?: "تعذر حفظ السجل"
                    )
                }
            }
        }
    }
}
