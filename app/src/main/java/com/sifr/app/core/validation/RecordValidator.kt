package com.sifr.app.core.validation

import com.sifr.app.core.constants.AppConstants
import com.sifr.app.core.utils.TextSanitizer
import java.util.UUID

data class RecordValidationResult(
    val isValid: Boolean,
    val motherName: String,
    val personName: String,
    val note: String?,
    val motherNameError: String? = null,
    val personNameError: String? = null,
    val noteError: String? = null
)

object RecordValidator {

    fun validateInput(
        rawMotherName: String,
        rawPersonName: String,
        rawNote: String?
    ): RecordValidationResult {
        val motherTrimmed = TextSanitizer.sanitizeSingleLine(rawMotherName, AppConstants.MAX_MOTHER_NAME_LENGTH + 1)
        val personTrimmed = TextSanitizer.sanitizeSingleLine(rawPersonName, AppConstants.MAX_PERSON_NAME_LENGTH + 1)
        val noteNormalized = if (rawNote.isNullOrBlank()) null else {
            TextSanitizer.sanitizeMultiLine(rawNote, AppConstants.MAX_NOTE_LENGTH + 1)
        }

        val motherError = when {
            rawMotherName.trim().isEmpty() || motherTrimmed.isEmpty() ->
                "اسم الأم مطلوب"
            motherTrimmed.length > AppConstants.MAX_MOTHER_NAME_LENGTH ->
                "اسم الأم يجب ألا يتجاوز ${AppConstants.MAX_MOTHER_NAME_LENGTH} حرفًا"
            motherTrimmed.length < AppConstants.MIN_NAME_LENGTH ->
                "اسم الأم قصير جدًا"
            else -> null
        }

        val personError = when {
            rawPersonName.trim().isEmpty() || personTrimmed.isEmpty() ->
                "اسم الشخص مطلوب"
            personTrimmed.length > AppConstants.MAX_PERSON_NAME_LENGTH ->
                "اسم الشخص يجب ألا يتجاوز ${AppConstants.MAX_PERSON_NAME_LENGTH} حرفًا"
            personTrimmed.length < AppConstants.MIN_NAME_LENGTH ->
                "اسم الشخص قصير جدًا"
            else -> null
        }

        val noteError = when {
            rawNote != null && rawNote.trim().length > AppConstants.MAX_NOTE_LENGTH ->
                "الملاحظة يجب ألا تتجاوز ${AppConstants.MAX_NOTE_LENGTH} حرفًا"
            noteNormalized != null && noteNormalized.length > AppConstants.MAX_NOTE_LENGTH ->
                "الملاحظة يجب ألا تتجاوز ${AppConstants.MAX_NOTE_LENGTH} حرفًا"
            else -> null
        }

        return RecordValidationResult(
            isValid = motherError == null && personError == null && noteError == null,
            motherName = motherTrimmed.take(AppConstants.MAX_MOTHER_NAME_LENGTH),
            personName = personTrimmed.take(AppConstants.MAX_PERSON_NAME_LENGTH),
            note = noteNormalized?.take(AppConstants.MAX_NOTE_LENGTH),
            motherNameError = motherError,
            personNameError = personError,
            noteError = noteError
        )
    }

    fun isValidUuid(value: String): Boolean {
        if (value.length != 36) return false
        return runCatching {
            UUID.fromString(value).toString().equals(value, ignoreCase = true)
        }.getOrDefault(false)
    }

    fun isValidDeviceId(value: String): Boolean {
        return value.isNotBlank() && value.length in 8..128 && value.all {
            it.isLetterOrDigit() || it == '-' || it == '_' || it == ':'
        }
    }

    fun sanitizeSearchQuery(raw: String): String {
        return TextSanitizer.sanitizeSingleLine(raw, AppConstants.MAX_SEARCH_QUERY_LENGTH)
    }
}
