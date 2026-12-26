package com.sifr.app.data.backup

import android.content.ContentResolver
import android.net.Uri
import com.sifr.app.core.constants.SecurityConstants
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * Safe Android Storage Access Framework (SAF) reader/writer with strict size ceilings
 * and zero broad storage permissions or filesystem path traversal risks.
 */
class BackupManager(
    private val contentResolver: ContentResolver
) {
    fun writeBytes(uri: Uri, bytes: ByteArray) {
        if (bytes.size > SecurityConstants.MAX_BACKUP_FILE_BYTES) {
            throw IOException("حجم النسخة الاحتياطية يتجاوز الحد المسموح به")
        }
        val outputStream = contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("تعذر فتح الملف للكتابة")
        outputStream.use { stream ->
            stream.write(bytes)
            stream.flush()
        }
    }

    fun readBytesSafely(uri: Uri, maxBytes: Int = SecurityConstants.MAX_BACKUP_FILE_BYTES): ByteArray {
        val inputStream = contentResolver.openInputStream(uri)
            ?: throw IOException("تعذر فتح الملف المحدد للقراءة")
        inputStream.use { stream ->
            val buffer = ByteArray(8192)
            val output = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) {
                    throw IOException("حجم الملف يتجاوز الحد الأقصى المسموح به (10 م.ب)")
                }
                output.write(buffer, 0, read)
            }
            return output.toByteArray()
        }
    }
}
