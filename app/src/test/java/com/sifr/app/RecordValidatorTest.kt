package com.sifr.app

import com.sifr.app.core.constants.AppConstants
import com.sifr.app.core.utils.TextSanitizer
import com.sifr.app.core.validation.RecordValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordValidatorTest {

    @Test
    fun `valid Arabic record passes and trims whitespace`() {
        val result = RecordValidator.validateInput(
            rawMotherName = "  فاطمة   أحمد  ",
            rawPersonName = "  محمد علي ",
            rawNote = "  ملاحظة   مختصرة \n\n\n\n سطر ثاني  "
        )
        assertTrue(result.isValid)
        assertEquals("فاطمة أحمد", result.motherName)
        assertEquals("محمد علي", result.personName)
        assertEquals("ملاحظة مختصرة\n\nسطر ثاني", result.note)
        assertNull(result.motherNameError)
        assertNull(result.personNameError)
        assertNull(result.noteError)
    }

    @Test
    fun `empty or whitespace-only required fields fail`() {
        val result = RecordValidator.validateInput("   ", "\t\n", null)
        assertFalse(result.isValid)
        assertNotNull(result.motherNameError)
        assertNotNull(result.personNameError)
        assertNull(result.noteError)
    }

    @Test
    fun `optional blank note normalizes to null`() {
        val result = RecordValidator.validateInput("أمينة", "خالد", "   ")
        assertTrue(result.isValid)
        assertNull(result.note)
    }

    @Test
    fun `fields exceeding max length fail validation`() {
        val tooLongName = "أ".repeat(AppConstants.MAX_MOTHER_NAME_LENGTH + 1)
        val tooLongPerson = "ب".repeat(AppConstants.MAX_PERSON_NAME_LENGTH + 1)
        val tooLongNote = "ن".repeat(AppConstants.MAX_NOTE_LENGTH + 1)
        val result = RecordValidator.validateInput(tooLongName, tooLongPerson, tooLongNote)
        assertFalse(result.isValid)
        assertNotNull(result.motherNameError)
        assertNotNull(result.personNameError)
        assertNotNull(result.noteError)
    }

    @Test
    fun `bidi override and control characters are stripped`() {
        val dirty = "سارة\u202E\u0007\u2066 محمد"
        val cleaned = TextSanitizer.sanitizeSingleLine(dirty, 100)
        assertEquals("سارة محمد", cleaned)
    }

    @Test
    fun `path traversal characters are stripped from filenames`() {
        val cleaned = TextSanitizer.sanitizeFileName("../../etc/passwd?bad.sifr")
        assertFalse(cleaned.contains(".."))
        assertFalse(cleaned.contains("/"))
        assertFalse(cleaned.contains("\\"))
    }

    @Test
    fun `uuid validator accepts valid v4 and rejects malformed`() {
        assertTrue(RecordValidator.isValidUuid("8f4e2a91-6c3b-4d7f-9e1a-2b5c8d0f4a63"))
        assertFalse(RecordValidator.isValidUuid("not-a-uuid"))
        assertFalse(RecordValidator.isValidUuid(""))
    }
}
