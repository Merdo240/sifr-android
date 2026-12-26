package com.sifr.app.core.utils

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatter {
    private val arabicLocale = Locale("ar")
    private val fullFormatter = DateTimeFormatter.ofPattern("d MMM yyyy · HH:mm", arabicLocale)
    private val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", arabicLocale)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", arabicLocale)
    private val fileStampFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm", Locale.US)

    fun formatDateTime(epochMillis: Long?): String {
        if (epochMillis == null || epochMillis <= 0L) return "—"
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(fullFormatter)
    }

    fun formatRelativeOrDate(epochMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String {
        if (epochMillis == null || epochMillis <= 0L) return "لم تتم بعد"
        val diffMs = (nowMillis - epochMillis).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        return when {
            minutes < 1 -> "الآن"
            minutes < 60 -> "منذ $minutes د"
            minutes < 24 * 60 -> {
                val hours = minutes / 60
                "منذ $hours س"
            }
            minutes < 48 * 60 -> "أمس · " + Instant.ofEpochMilli(epochMillis)
                .atZone(ZoneId.systemDefault()).format(timeFormatter)
            else -> Instant.ofEpochMilli(epochMillis)
                .atZone(ZoneId.systemDefault()).format(dateFormatter)
        }
    }

    fun formatFileTimestamp(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(fileStampFormatter)
    }

    fun formatFileSize(bytes: Long?): String {
        if (bytes == null || bytes < 0L) return "—"
        return when {
            bytes < 1024 -> "$bytes بايت"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f ك.ب", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f م.ب", bytes / (1024.0 * 1024.0))
        }
    }
}
