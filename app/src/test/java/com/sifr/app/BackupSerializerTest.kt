package com.sifr.app

import com.sifr.app.core.constants.SecurityConstants
import com.sifr.app.data.backup.BackupSerializer
import com.sifr.app.domain.models.RecordItem
import com.sifr.app.domain.models.SyncStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class BackupSerializerTest {

    private val serializer = BackupSerializer()
    private val testIterations = SecurityConstants.MIN_ALLOWED_PBKDF2_ITERATIONS

    private fun sampleRecords(): List<RecordItem> = listOf(
        RecordItem(
            id = UUID.randomUUID().toString(),
            motherName = "مريم حسن",
            personName = "يوسف عمر",
            note = "سجل نشط",
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_000_100_000L,
            deletedAt = null,
            revision = 2L,
            deviceId = "sifr-abcdef12",
            syncStatus = SyncStatus.SYNCED
        ),
        RecordItem(
            id = UUID.randomUUID().toString(),
            motherName = "ليلى سعيد",
            personName = "طارق",
            note = null,
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_000_200_000L,
            deletedAt = 1_700_000_200_000L,
            revision = 3L,
            deviceId = "sifr-abcdef12",
            syncStatus = SyncStatus.PENDING_UPLOAD
        )
    )

    @Test
    fun `encrypted backup roundtrip preserves active and tombstone records`() {
        val original = sampleRecords()
        val (bytes, exportPreview) = serializer.createEncryptedBackup(
            records = original,
            sourceDeviceId = "sifr-abcdef12",
            appVersion = "1.0.0",
            createdAtMillis = 1_700_000_500_000L,
            passphrase = "StrongPassphrase#2026".toCharArray(),
            iterations = testIterations
        )
        assertEquals(2, exportPreview.recordCount)
        assertEquals(1, exportPreview.activeCount)
        assertEquals(1, exportPreview.deletedCount)

        // Ensure plaintext motherName is NOT exposed inside encrypted JSON file
        val fileText = bytes.toString(Charsets.UTF_8)
        assertTrue(!fileText.contains("مريم حسن"))
        assertTrue(!fileText.contains("يوسف عمر"))

        val decrypted = serializer.decryptAndValidateBackup(
            fileBytes = bytes,
            passphrase = "StrongPassphrase#2026".toCharArray()
        )
        assertEquals(original.size, decrypted.payload.records.size)
        assertEquals(original[0].motherName, decrypted.payload.records[0].motherName)
        assertTrue(decrypted.payload.records[1].isDeleted)
    }

    @Test(expected = BackupSerializer.BackupFormatException::class)
    fun `wrong passphrase fails decryption cleanly`() {
        val (bytes, _) = serializer.createEncryptedBackup(
            records = sampleRecords(),
            sourceDeviceId = "sifr-abcdef12",
            appVersion = "1.0.0",
            createdAtMillis = 1_700_000_500_000L,
            passphrase = "CorrectPassword1!".toCharArray(),
            iterations = testIterations
        )
        serializer.decryptAndValidateBackup(bytes, "WrongPassword2!".toCharArray())
    }

    @Test(expected = BackupSerializer.BackupFormatException::class)
    fun `tampered ciphertext is rejected by GCM tag`() {
        val (bytes, _) = serializer.createEncryptedBackup(
            records = sampleRecords(),
            sourceDeviceId = "sifr-abcdef12",
            appVersion = "1.0.0",
            createdAtMillis = 1_700_000_500_000L,
            passphrase = "CorrectPassword1!".toCharArray(),
            iterations = testIterations
        )
        val tampered = bytes.toString(Charsets.UTF_8)
            .replaceFirst("A", "B")
            .toByteArray(Charsets.UTF_8)
        serializer.decryptAndValidateBackup(tampered, "CorrectPassword1!".toCharArray())
    }

    @Test(expected = BackupSerializer.BackupFormatException::class)
    fun `malformed JSON is rejected`() {
        serializer.decryptAndValidateBackup(
            "{broken-json".toByteArray(Charsets.UTF_8),
            "CorrectPassword1!".toCharArray()
        )
    }

    @Test(expected = BackupSerializer.BackupFormatException::class)
    fun `duplicate UUIDs inside backup payload are rejected`() {
        val id = UUID.randomUUID().toString()
        val duplicate = sampleRecords().map { it.copy(id = id) }
        serializer.createEncryptedBackup(
            records = duplicate,
            sourceDeviceId = "sifr-abcdef12",
            appVersion = "1.0.0",
            createdAtMillis = 1_700_000_500_000L,
            passphrase = "CorrectPassword1!".toCharArray(),
            iterations = testIterations
        )
    }
}
