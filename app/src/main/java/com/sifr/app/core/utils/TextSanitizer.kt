package com.sifr.app.core.utils

import java.text.Normalizer

/**
 * Normalizes and sanitizes user-provided and externally imported text.
 * Strips dangerous control characters and Unicode bidi override marks to
 * prevent display spoofing while preserving natural Arabic and Latin text.
 */
object TextSanitizer {

    private val BIDI_OVERRIDE_CHARS = setOf(
        '\u202A', '\u202B', '\u202C', '\u202D', '\u202E',
        '\u2066', '\u2067', '\u2068', '\u2069',
        '\u200E', '\u200F', '\u061C', '\uFEFF'
    )

    private val MULTISPACE_REGEX = Regex("[\\t\\x0B\\f\\r ]+")
    private val MULTILINE_REGEX = Regex("\\n{3,}")
    private val UNSAFE_FILENAME_REGEX = Regex("[^\\p{L}\\p{N}._-]+")

    fun sanitizeSingleLine(raw: String, maxLength: Int): String {
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFC)
        val filtered = buildString(normalized.length) {
            for (ch in normalized) {
                when {
                    ch in BIDI_OVERRIDE_CHARS -> continue
                    ch == '\n' || ch == '\r' || ch == '\t' -> append(' ')
                    Character.isISOControl(ch) -> continue
                    else -> append(ch)
                }
            }
        }
        return MULTISPACE_REGEX.replace(filtered.trim(), " ").take(maxLength).trim()
    }

    fun sanitizeMultiLine(raw: String?, maxLength: Int): String? {
        if (raw == null) return null
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFC)
        val filtered = buildString(normalized.length) {
            for (ch in normalized) {
                when {
                    ch in BIDI_OVERRIDE_CHARS -> continue
                    ch == '\r' -> continue
                    ch == '\n' -> append('\n')
                    ch == '\t' -> append(' ')
                    Character.isISOControl(ch) -> continue
                    else -> append(ch)
                }
            }
        }
        val cleaned = MULTILINE_REGEX.replace(filtered.trim(), "\n\n")
            .lines()
            .joinToString("\n") { line -> MULTISPACE_REGEX.replace(line.trim(), " ") }
            .trim()
            .take(maxLength)
            .trim()
        return cleaned.ifEmpty { null }
    }

    fun sanitizeDeviceName(raw: String?, maxLength: Int = 64): String {
        if (raw.isNullOrBlank()) return "جهاز غير معروف"
        val cleaned = sanitizeSingleLine(raw, maxLength)
        return cleaned.ifBlank { "جهاز غير معروف" }
    }

    fun sanitizeFileName(raw: String, maxLength: Int = 80): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace("..", "")
        val cleaned = UNSAFE_FILENAME_REGEX.replace(base, "_").trim('_', '.')
        return cleaned.take(maxLength).ifBlank { "sifr_backup" }
    }
}
