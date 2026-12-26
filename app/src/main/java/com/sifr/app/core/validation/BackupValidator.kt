package com.sifr.app.core.validation

import com.sifr.app.core.constants.AppConstants
import com.sifr.app.core.constants.SecurityConstants
import com.sifr.app.domain.models.RecordItem
import java.util.Base64

object BackupValidator {

    sealed interface ValidationOutcome {
        data object Valid : ValidationOutcome
        data class Invalid(val reasonAr: String) : ValidationOutcome
    }

    fun validatePassphrase(passphrase: String): ValidationOutcome {
        return when {
            passphrase.length < SecurityConstants.MIN_PASSPHRASE_LENGTH ->
                ValidationOutcome.Invalid(
                    "كلمة مرور النسخة الاحتياطية يجب أن تكون ${SecurityConstants.MIN_PASSPHRASE_LENGTH} أحرف على الأقل"
                )
            passphrase.length > SecurityConstants.MAX_PASSPHRASE_LENGTH ->
                ValidationOutcome.Invalid(
                    "كلمة المرور طويلة جدًا"
                )
            passphrase.isBlank() ->
                ValidationOutcome.Invalid("كلمة المرور لا يمكن أن تكون فارغة أو مسافات فقط")
            else -> ValidationOutcome.Valid
        }
    }

    fun validateEnvelopeFields(
        format: String,
        schemaVersion: Int,
        algorithm: String,
        kdf: String,
        iterations: Int,
        saltBase64: String,
        ivBase64: String,
        ciphertextBase64: String,
        fileSizeBytes: Long
    ): ValidationOutcome {
        if (fileSizeBytes <= 0L) {
            return ValidationOutcome.Invalid("ملف النسخة الاحتياطية فارغ")
        }
        if (fileSizeBytes > SecurityConstants.MAX_BACKUP_FILE_BYTES) {
            return ValidationOutcome.Invalid("حجم الملف يتجاوز الحد المسموح به (10 م.ب)")
        }
        if (format != SecurityConstants.BACKUP_FORMAT_ID) {
            return ValidationOutcome.Invalid("صيغة الملف غير مدعومة أو ليست نسخة احتياطية من صِفر")
        }
        if (schemaVersion <= 0 || schemaVersion > SecurityConstants.BACKUP_SCHEMA_VERSION) {
            return ValidationOutcome.Invalid("إصدار بنية النسخة الاحتياطية غير متوافق ($schemaVersion)")
        }
        if (algorithm != SecurityConstants.AES_TRANSFORMATION) {
            return ValidationOutcome.Invalid("خوارزمية التشفير غير مدعومة")
        }
        if (kdf != SecurityConstants.KDF_ALGORITHM) {
            return ValidationOutcome.Invalid("آلية اشتقاق المفتاح غير مدعومة")
        }
        if (iterations !in SecurityConstants.MIN_ALLOWED_PBKDF2_ITERATIONS..SecurityConstants.MAX_ALLOWED_PBKDF2_ITERATIONS) {
            return ValidationOutcome.Invalid("معلمات التشفير خارج النطاق الآمن")
        }

        val salt = decodeBase64Safely(saltBase64)
            ?: return ValidationOutcome.Invalid("بيانات التشفير (salt) تالفة")
        if (salt.size != SecurityConstants.SALT_SIZE_BYTES) {
            return ValidationOutcome.Invalid("حجم بيانات التشفير (salt) غير صالح")
        }

        val iv = decodeBase64Safely(ivBase64)
            ?: return ValidationOutcome.Invalid("بيانات التشفير (IV) تالفة")
        if (iv.size != SecurityConstants.GCM_IV_SIZE_BYTES) {
            return ValidationOutcome.Invalid("حجم متجه التهيئة (IV) غير صالح")
        }

        val cipherBytes = decodeBase64Safely(ciphertextBase64)
            ?: return ValidationOutcome.Invalid("البيانات المشفرة تالفة")
        if (cipherBytes.size < SecurityConstants.GCM_TAG_BITS / 8) {
            return ValidationOutcome.Invalid("البيانات المشفرة ناقصة أو تالفة")
        }

        return ValidationOutcome.Valid
    }

    fun validateRecordsPayload(records: List<RecordItem>): ValidationOutcome {
        if (records.size > SecurityConstants.MAX_BACKUP_RECORD_COUNT) {
            return ValidationOutcome.Invalid("عدد السجلات يتجاوز الحد الأقصى المسموح به")
        }
        val seenIds = HashSet<String>(records.size)
        for (record in records) {
            if (!RecordValidator.isValidUuid(record.id)) {
                return ValidationOutcome.Invalid("تم العثور على معرّف سجل غير صالح")
            }
            if (!seenIds.add(record.id)) {
                return ValidationOutcome.Invalid("النسخة الاحتياطية تحتوي على معرّفات مكررة")
            }
            if (!RecordValidator.isValidDeviceId(record.deviceId)) {
                return ValidationOutcome.Invalid("معرّف الجهاز داخل السجل غير صالح")
            }
            if (record.revision < 1L) {
                return ValidationOutcome.Invalid("رقم مراجعة السجل غير صالح")
            }
            if (record.createdAt <= 0L || record.updatedAt <= 0L) {
                return ValidationOutcome.Invalid("الطابع الزمني داخل السجل غير صالح")
            }
            if (record.deletedAt != null && record.deletedAt <= 0L) {
                return ValidationOutcome.Invalid("وقت حذف السجل غير صالح")
            }
            if (record.deletedAt == null) {
                val res = RecordValidator.validateInput(
                    record.motherName,
                    record.personName,
                    record.note
                )
                if (!res.isValid) {
                    return ValidationOutcome.Invalid("أحد السجلات يحتوي على بيانات غير صالحة")
                }
            } else {
                // Tombstones still respect length limits
                if (record.motherName.length > AppConstants.MAX_MOTHER_NAME_LENGTH ||
                    record.personName.length > AppConstants.MAX_PERSON_NAME_LENGTH ||
                    (record.note?.length ?: 0) > AppConstants.MAX_NOTE_LENGTH
                ) {
                    return ValidationOutcome.Invalid("بيانات سجل محذوف تتجاوز الطول المسموح به")
                }
            }
        }
        return ValidationOutcome.Valid
    }

    private fun decodeBase64Safely(value: String): ByteArray? {
        if (value.isBlank()) return null
        return runCatching { Base64.getDecoder().decode(value) }.getOrNull()
    }
}
