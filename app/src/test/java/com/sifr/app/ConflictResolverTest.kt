package com.sifr.app

import com.sifr.app.data.sync.ConflictResolver
import com.sifr.app.domain.models.RecordItem
import com.sifr.app.domain.models.SyncStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class ConflictResolverTest {

    private fun record(
        id: String = UUID.randomUUID().toString(),
        mother: String = "فاطمة",
        person: String = "أحمد",
        note: String? = null,
        updatedAt: Long = 1000L,
        deletedAt: Long? = null,
        revision: Long = 1L,
        deviceId: String = "sifr-device-aaaa"
    ) = RecordItem(
        id = id,
        motherName = mother,
        personName = person,
        note = note,
        createdAt = 1000L,
        updatedAt = updatedAt,
        deletedAt = deletedAt,
        revision = revision,
        deviceId = deviceId,
        syncStatus = SyncStatus.PENDING_UPLOAD
    )

    @Test
    fun `new remote UUID is inserted and marked synced`() {
        val incoming = record()
        val result = ConflictResolver.resolve(local = null, incoming = incoming)
        assertEquals(ConflictResolver.ResolutionAction.INSERT, result.action)
        assertEquals(SyncStatus.SYNCED, result.winner.syncStatus)
        assertFalse(result.hadConflict)
    }

    @Test
    fun `identical record is idempotent no-op`() {
        val id = UUID.randomUUID().toString()
        val a = record(id = id, mother = "خديجة", person = "عمر", revision = 2L, updatedAt = 2000L)
        val b = record(id = id, mother = "خديجة", person = "عمر", revision = 2L, updatedAt = 2000L)
        val result = ConflictResolver.resolve(a, b)
        assertEquals(ConflictResolver.ResolutionAction.NO_OP_IDENTICAL, result.action)
        assertEquals(SyncStatus.SYNCED, result.winner.syncStatus)
    }

    @Test
    fun `higher revision wins even when wall clock is skewed behind`() {
        val id = UUID.randomUUID().toString()
        val local = record(id = id, mother = "قديم", revision = 2L, updatedAt = 9_999_999L, deviceId = "sifr-a")
        val remote = record(id = id, mother = "جديد", revision = 3L, updatedAt = 1_000L, deviceId = "sifr-b")
        val result = ConflictResolver.resolve(local, remote)
        assertEquals(ConflictResolver.ResolutionAction.UPDATE_FROM_REMOTE, result.action)
        assertEquals("جديد", result.winner.motherName)
        assertEquals(3L, result.winner.revision)
    }

    @Test
    fun `equal revision edit vs tombstone favors tombstone to prevent resurrection`() {
        val id = UUID.randomUUID().toString()
        val liveEdit = record(id = id, mother = "معدّل", revision = 4L, updatedAt = 5000L, deletedAt = null)
        val tombstone = record(id = id, mother = "محذوف", revision = 4L, updatedAt = 4000L, deletedAt = 4000L)

        val r1 = ConflictResolver.resolve(liveEdit, tombstone)
        val r2 = ConflictResolver.resolve(tombstone, liveEdit)

        assertTrue(r1.winner.isDeleted)
        assertTrue(r2.winner.isDeleted)
        assertTrue(r1.hadConflict)
        assertEquals(SyncStatus.CONFLICT_RESOLVED, r1.winner.syncStatus)
    }

    @Test
    fun `equal revision and timestamp breaks tie deterministically by deviceId`() {
        val id = UUID.randomUUID().toString()
        val devA = record(id = id, mother = "نسخة أ", revision = 2L, updatedAt = 3000L, deviceId = "sifr-11111111")
        val devB = record(id = id, mother = "نسخة ب", revision = 2L, updatedAt = 3000L, deviceId = "sifr-99999999")

        val fromA = ConflictResolver.resolve(devA, devB).winner
        val fromB = ConflictResolver.resolve(devB, devA).winner

        assertEquals(fromA.motherName, fromB.motherName)
        assertEquals("نسخة ب", fromA.motherName)
    }

    @Test
    fun `shouldSendToPeer detects missing newer and tombstone updates accurately`() {
        val r = record(revision = 3L, updatedAt = 5000L, deletedAt = null)
        assertTrue(ConflictResolver.shouldSendToPeer(r, null, null, null))
        assertTrue(ConflictResolver.shouldSendToPeer(r, 2L, 9000L, false))
        assertFalse(ConflictResolver.shouldSendToPeer(r, 4L, 1000L, false))
        assertFalse(ConflictResolver.shouldSendToPeer(r, 3L, 5000L, false))
    }
}
