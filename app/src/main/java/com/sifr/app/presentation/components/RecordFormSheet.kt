package com.sifr.app.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.sifr.app.core.constants.AppConstants

@Composable
fun RecordFormContent(
    motherName: String,
    personName: String,
    note: String,
    motherNameError: String?,
    personNameError: String?,
    noteError: String?,
    isSaving: Boolean,
    saveButtonLabel: String,
    onMotherNameChange: (String) -> Unit,
    onPersonNameChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        SifrTextField(
            value = motherName,
            onValueChange = onMotherNameChange,
            label = "اسم الأم *",
            placeholder = "أدخل اسم الأم",
            errorText = motherNameError,
            supportingText = if (motherNameError == null) {
                "${motherName.trim().length} / ${AppConstants.MAX_MOTHER_NAME_LENGTH}"
            } else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            )
        )

        SifrTextField(
            value = personName,
            onValueChange = onPersonNameChange,
            label = "اسم الشخص المرتبط *",
            placeholder = "أدخل اسم الشخص",
            errorText = personNameError,
            supportingText = if (personNameError == null) {
                "${personName.trim().length} / ${AppConstants.MAX_PERSON_NAME_LENGTH}"
            } else null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            )
        )

        SifrTextField(
            value = note,
            onValueChange = onNoteChange,
            label = "ملاحظة (اختيارية)",
            placeholder = "أضف ملاحظة مختصرة إن لزم الأمر",
            errorText = noteError,
            supportingText = if (noteError == null) {
                "${note.trim().length} / ${AppConstants.MAX_NOTE_LENGTH}"
            } else null,
            singleLine = false,
            minLines = 3,
            maxLines = 6,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() }
            )
        )

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SifrSecondaryButton(
                text = "إلغاء",
                onClick = onCancelClick,
                enabled = !isSaving,
                modifier = Modifier.weight(1f)
            )
            SifrPrimaryButton(
                text = if (isSaving) "جارٍ الحفظ..." else saveButtonLabel,
                onClick = {
                    focusManager.clearFocus()
                    onSaveClick()
                },
                enabled = !isSaving,
                icon = SifrIcons.Check,
                modifier = Modifier.weight(1.4f)
            )
        }
    }
}
