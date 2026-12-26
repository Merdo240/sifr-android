package com.sifr.app

import com.sifr.app.bluetooth.authentication.PeerAuthProtocol
import com.sifr.app.core.security.DeviceIdentityManager
import com.sifr.app.core.security.SoftwareIdentityKeyProvider
import com.sifr.app.data.sync.ConflictResolver
import com.sifr.app.data.sync.SyncEngine
import com.sifr.app.domain.models.RecordItem
import com.sifr.app.domain.models.SyncStatus
import com.sifr.app.domain.repository.MergeSummary
import com.sifr.app.domain.repository.RecordRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.util.UUID

class SyncEngineIntegrationTest {

    private class InMemoryRecordRepository(
        private val deviceId: String
    ) : RecordRepository {
        private val store = LinkedHashMap<String, RecordItem>()
        private val state = MutableStateFlow<List<RecordItem>>(emptyList())

        private fun emit() {
            state.value = store.values.toList()
        }

        override fun observeActiveRecords(): Flow<List<RecordItem>> =
            state.map { list -> list.filter { !it.isDeleted } }

        override fun searchActiveRecords(query: String): Flow<List<RecordItem>> =
            observeActiveRecords()

        override fun observeActiveCount(): Flow<Int> =
            observeActiveRecords().map { it.size }

        override fun observePendingSyncCount(): Flow<Int> =
            observeActiveRecords().map { list -> list.count { it.syncStatus == SyncStatus.PENDING_UPLOAD } }

        override fun observeActiveById(id: String): Flow<RecordItem?> =
            observeActiveRecords().map { list -> list.find { it.id == id } }

        override suspend fun getById(id: String): RecordItem? = store[id]
        override suspend fun getAllIncludingDeleted(): List<RecordItem> = store.values.toList()

        override suspend fun addRecord(motherName: String, personName: String, note: String?): Result<RecordItem> {
            val item = RecordItem(
                id = UUID.randomUUID().toString(),
                motherName = motherName,
                personName = personName,
                note = note,
                createdAt = 1000L,
                updatedAt = 1000L,
                revision = 1L,
                deviceId = deviceId,
                syncStatus = SyncStatus.PENDING_UPLOAD
            )
            store[item.id] = item
            emit()
            return Result.success(item)
        }

        override suspend fun updateRecord(id: String, motherName: String, personName: String, note: String?): Result<RecordItem> {
            val existing = store[id] ?: return Result.failure(NoSuchElementException())
            val updated = existing.copy(
                motherName = motherName,
                personName = personName,
                note = note,
                updatedAt = existing.updatedAt + 1000L,
                revision = existing.revision + 1L,
                deviceId = deviceId,
                syncStatus = SyncStatus.PENDING_UPLOAD
            )
            store[id] = updated
            emit()
            return Result.success(updated)
        }

        override suspend fun softDeleteRecord(id: String): Result<Unit> {
            val existing = store[id] ?: return Result.failure(NoSuchElementException())
            store[id] = existing.copy(
                deletedAt = existing.updatedAt + 1000L,
                updatedAt = existing.updatedAt + 1000L,
                revision = existing.revision + 1L,
                deviceId = deviceId,
                syncStatus = SyncStatus.PENDING_UPLOAD
            )
            emit()
            return Result.success(Unit)
        }

        override suspend fun mergeIncomingRecords(records: List<RecordItem>): MergeSummary {
            var inserted = 0; var updated = 0; var kept = 0; var noop = 0; var conflicts = 0; var del = 0
            for (r in records) {
                val res = ConflictResolver.resolve(store[r.id], r)
                store[r.id] = res.winner
                when (res.action) {
                    ConflictResolver.ResolutionAction.INSERT -> { inserted++; if (res.winner.isDeleted) del++ }
                    ConflictResolver.ResolutionAction.UPDATE_FROM_REMOTE -> { updated++; if (res.winner.isDeleted) del++ }
                    ConflictResolver.ResolutionAction.KEEP_LOCAL -> kept++
                    ConflictResolver.ResolutionAction.NO_OP_IDENTICAL -> noop++
                    ConflictResolver.ResolutionAction.CONFLICT_RESOLVED -> { conflicts++; if (res.winner.isDeleted) del++ }
                }
            }
            emit()
            return MergeSummary(inserted, updated, kept, noop, conflicts, del)
        }

        override suspend fun markRecordsSynced(ids: List<String>) {
            for (id in ids) {
                store[id]?.let { store[id] = it.copy(syncStatus = SyncStatus.SYNCED) }
            }
            emit()
        }

        override suspend fun clearAllRecords() {
            store.clear(); emit()
        }
    }

    private data class PipeSession(
        val clientChannel: PeerAuthProtocol.SecureChannel,
        val serverChannel: PeerAuthProtocol.SecureChannel,
        val serverIn: PipedInputStream,
        val serverOut: PipedOutputStream
    )

    private suspend fun establishChannels(
        idA: DeviceIdentityManager,
        idB: DeviceIdentityManager
    ): PipeSession = kotlinx.coroutines.coroutineScope {
        val cIn = PipedInputStream(128 * 1024); val sOut = PipedOutputStream(cIn)
        val sIn = PipedInputStream(128 * 1024); val cOut = PipedOutputStream(sIn)
        val aDeferred = async(Dispatchers.IO) {
            PeerAuthProtocol(idA).performHandshake(cIn, cOut, PeerAuthProtocol.Role.CLIENT, "A", { _, _ -> true }, { _, _, _ -> true })
        }
        val bDeferred = async(Dispatchers.IO) {
            PeerAuthProtocol(idB).performHandshake(sIn, sOut, PeerAuthProtocol.Role.SERVER, "B", { _, _ -> true }, { _, _, _ -> true })
        }
        val a = (aDeferred.await() as PeerAuthProtocol.AuthOutcome.Authenticated).session
        val b = (bDeferred.await() as PeerAuthProtocol.AuthOutcome.Authenticated).session
        PipeSession(a, b, sIn, sOut)
    }

    @Test
    fun `bidirectional sync converges new records edits and tombstones idempotently`() = runBlocking {
        val idA = DeviceIdentityManager(SoftwareIdentityKeyProvider())
        val idB = DeviceIdentityManager(SoftwareIdentityKeyProvider())
        val repoA = InMemoryRecordRepository(idA.getLocalIdentity().deviceId)
        val repoB = InMemoryRecordRepository(idB.getLocalIdentity().deviceId)
        val engineA = SyncEngine(repoA)
        val engineB = SyncEngine(repoB)

        val recFromA = repoA.addRecord("أمينة", "خالد", "من الجهاز أ").getOrThrow()
        val recToDelete = repoA.addRecord("سلمى", "بدر", "سيُحذف").getOrThrow()
        val recFromB = repoB.addRecord("هدى", "ماجد", "من الجهاز ب").getOrThrow()

        // First sync
        val s1 = establishChannels(idA, idB)
        val syncA1 = async(Dispatchers.IO) {
            engineA.runBidirectionalSync(s1.clientChannel, PeerAuthProtocol.Role.CLIENT, idA.getLocalIdentity().deviceId)
        }
        val syncB1 = async(Dispatchers.IO) {
            engineB.runBidirectionalSync(s1.serverChannel, PeerAuthProtocol.Role.SERVER, idB.getLocalIdentity().deviceId)
        }
        val statsA1 = syncA1.await()
        val statsB1 = syncB1.await()
        s1.clientChannel.close(); s1.serverChannel.close()

        assertEquals(2, statsA1.sentCount)
        assertEquals(1, statsA1.receivedCount)
        assertEquals(3, repoA.getAllIncludingDeleted().size)
        assertEquals(3, repoB.getAllIncludingDeleted().size)
        assertEquals(1, statsB1.sentCount)

        // Device A edits one record, Device B deletes another (tombstone)
        repoA.updateRecord(recFromB.id, "هدى المعدلة", "ماجد", "تعديل أ")
        repoB.softDeleteRecord(recToDelete.id)

        val s2 = establishChannels(idA, idB)
        val syncA2 = async(Dispatchers.IO) {
            engineA.runBidirectionalSync(s2.clientChannel, PeerAuthProtocol.Role.CLIENT, idA.getLocalIdentity().deviceId)
        }
        val syncB2 = async(Dispatchers.IO) {
            engineB.runBidirectionalSync(s2.serverChannel, PeerAuthProtocol.Role.SERVER, idB.getLocalIdentity().deviceId)
        }
        syncA2.await(); syncB2.await()
        s2.clientChannel.close(); s2.serverChannel.close()

        assertEquals("هدى المعدلة", repoB.getById(recFromB.id)?.motherName)
        assertTrue(repoA.getById(recToDelete.id)?.isDeleted == true)
        assertEquals("أمينة", repoB.getById(recFromA.id)?.motherName)

        // Third sync must be completely idempotent (0 sent, 0 received)
        val s3 = establishChannels(idA, idB)
        val syncA3 = async(Dispatchers.IO) {
            engineA.runBidirectionalSync(s3.clientChannel, PeerAuthProtocol.Role.CLIENT, idA.getLocalIdentity().deviceId)
        }
        val syncB3 = async(Dispatchers.IO) {
            engineB.runBidirectionalSync(s3.serverChannel, PeerAuthProtocol.Role.SERVER, idB.getLocalIdentity().deviceId)
        }
        val statsA3 = syncA3.await(); syncB3.await()
        s3.clientChannel.close(); s3.serverChannel.close()

        assertEquals(0, statsA3.sentCount)
        assertEquals(0, statsA3.receivedCount)
    }

    @Test
    fun `disconnect mid sync preserves existing local records intact`() = runBlocking {
        val idA = DeviceIdentityManager(SoftwareIdentityKeyProvider())
        val idB = DeviceIdentityManager(SoftwareIdentityKeyProvider())
        val repoA = InMemoryRecordRepository(idA.getLocalIdentity().deviceId)
        val original = repoA.addRecord("عائشة", "سعيد", "محفوظ").getOrThrow()

        val s = establishChannels(idA, idB)
        // Simulate real RFCOMM socket disconnect by closing the peer's underlying streams
        s.serverIn.close()
        s.serverOut.close()
        s.serverChannel.close()

        var failed = false
        try {
            SyncEngine(repoA).runBidirectionalSync(
                s.clientChannel,
                PeerAuthProtocol.Role.CLIENT,
                idA.getLocalIdentity().deviceId
            )
        } catch (_: Exception) {
            failed = true
        } finally {
            s.clientChannel.close()
        }

        // Disconnect must surface an error and leave local records intact
        assertTrue(failed)
        assertEquals("عائشة", repoA.getById(original.id)?.motherName)
    }
}
