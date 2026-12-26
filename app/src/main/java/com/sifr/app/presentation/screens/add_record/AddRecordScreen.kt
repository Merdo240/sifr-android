package com.sifr.app.presentation.screens.add_record

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sifr.app.presentation.components.RecordFormContent
import com.sifr.app.presentation.components.SifrTopBar
import com.sifr.app.presentation.theme.SifrThemeTokens
import kotlinx.coroutines.delay

@Composable
fun AddRecordScreen(
    onBackClick: () -> Unit,
    viewModel: AddRecordViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = SifrThemeTokens.colors
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(500)
            onBackClick()
        }
    }

    Scaffold(
        containerColor = colors.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(innerPadding)
                .imePadding()
        ) {
            SifrTopBar(
                title = "إضافة سجل جديد",
                subtitle = "يُحفظ محليًا ويُجهز للمزامنة",
                onBackClick = onBackClick
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (state.isSaved) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.elevatedSurface,
                        border = BorderStroke(1.dp, colors.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "تم حفظ السجل بنجاح",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.accent,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (!state.generalError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.generalError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.error,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RecordFormContent(
                        motherName = state.motherName,
                        personName = state.personName,
                        note = state.note,
                        motherNameError = state.motherNameError,
                        personNameError = state.personNameError,
                        noteError = state.noteError,
                        isSaving = state.isSaving,
                        saveButtonLabel = "حفظ السجل",
                        onMotherNameChange = viewModel::onMotherNameChange,
                        onPersonNameChange = viewModel::onPersonNameChange,
                        onNoteChange = viewModel::onNoteChange,
                        onSaveClick = viewModel::onSaveClick,
                        onCancelClick = onBackClick,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }
    }
}
