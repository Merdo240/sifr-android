package com.sifr.app.data.sync

import com.sifr.app.bluetooth.authentication.PeerAuthProtocol
import com.sifr.app.bluetooth.protocol.ManifestEntry
import com.sifr.app.bluetooth.protocol.SyncSecurePayload
import com.sifr.app.core.constants.SyncConstants
import com.sifr.app.core.validation.ProtocolValidator
import com.sifr.app.domain.models.RecordItem
import com.sifr.app.domain.repository.RecordRepository
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Bidirectional, transactional, idempotent synchronization engine over an
 * authenticated AES-256-GCM encrypted SecureChannel.
 *
 * Uses strict half-duplex turn ordering (Client → Server, then Server → Client)
 * so RFCOMM blocking streams never deadlock.
 */
class SyncEngine(
    private val recordRepository: RecordRepository,
    private val json: Json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
        explicitNulls = false
    }
) {
    data class SyncSessionStats(
        val sentCount: Int,
        val receivedCount: Int,
        val mergedAppliedCount: Int,
        val conflictsResolvedCount: Int,
        val deletedAppliedCount: Int
    )

    data class ProgressUpdate(
        val fraction: Float,
        val sentCount: Int,
        val receivedCount: Int,
        val messageAr: String
    )

    class SyncProtocolException(messageAr: String, cause: Throwable? = null) :
        Exception(messageAr, cause)

    suspend fun runBidirectionalSync(
        channel: PeerAuthProtocol.SecureChannel,
        role: PeerAuthProtocol.Role,
        localDeviceId: String,
        onProgress: (ProgressUpdate) -> Unit = {}
    ): SyncSessionStats {
        onProgress(ProgressUpdate(0.08f, 0, 0, "جارٍ تجهيز قائمة السجلات المحلية..."))

        val localSnapshot = recordRepository.getAllIncludingDeleted()
        val localManifest = localSnapshot.map { record ->
            ManifestEntry(
                id = record.id,
                revision = record.revision,
                updatedAt = record.updatedAt,
                isDeleted = record.isDeleted
            )
        }

        // Phase 1: Exchange manifests
        val remoteManifestList = if (role == PeerAuthProtocol.Role.CLIENT) {
            sendManifest(channel, localDeviceId, localManifest)
            onProgress(ProgressUpdate(0.20f, 0, 0, "جارٍ استلام فهرس الجهاز الآخر..."))
            receiveManifest(channel)
        } else {
            val remote = receiveManifest(channel)
            onProgress(ProgressUpdate(0.20f, 0, 0, "جارٍ إرسال فهرس السجلات..."))
            sendManifest(channel, localDeviceId, localManifest)
            remote
        }

        val remoteManifestById = HashMap<String, ManifestEntry>(remoteManifestList.size)
        for (entry in remoteManifestList) {
            remoteManifestById[entry.id] = entry
        }

        // Phase 2: Diff records to transmit
        val toSend = localSnapshot.filter { local ->
            val remote = remoteManifestById[local.id]
            ConflictResolver.shouldSendToPeer(
                local = local,
                remoteRevision = remote?.revision,
                remoteUpdatedAt = remote?.updatedAt,
                remoteIsDeleted = remote?.isDeleted
            )
        }

        onProgress(
            ProgressUpdate(
                fraction = 0.32f,
                sentCount = 0,
                receivedCount = 0,
                messageAr = "جارٍ تبادل التغييرات (${toSend.size} سجل للإرسال)..."
            )
        )

        // Phase 3: Exchange encrypted record batches
        val (sentCount, receivedRecords) = if (role == PeerAuthProtocol.Role.CLIENT) {
            val sent = sendRecordBatches(channel, toSend) { progress, count ->
                onProgress(
                    ProgressUpdate(
                        fraction = 0.32f + progress * 0.28f,
                        sentCount = count,
                        receivedCount = 0,
                        messageAr = "جارٍ إرسال السجلات..."
                    )
                )
            }
            val received = receiveRecordBatches(channel) { progress, count ->
                onProgress(
                    ProgressUpdate(
                        fraction = 0.60f + progress * 0.22f,
                        sentCount = sent,
                        receivedCount = count,
                        messageAr = "جارٍ استقبال السجلات..."
                    )
                )
            }
            sent to received
        } else {
            val received = receiveRecordBatches(channel) { progress, count ->
                onProgress(
                    ProgressUpdate(
                        fraction = 0.32f + progress * 0.28f,
                        sentCount = 0,
                        receivedCount = count,
                        messageAr = "جارٍ استقبال السجلات..."
                    )
                )
            }
            val sent = sendRecordBatches(channel, toSend) { progress, count ->
                onProgress(
                    ProgressUpdate(
                        fraction = 0.60f + progress * 0.22f,
                        sentCount = count,
                        receivedCount = received.size,
                        messageAr = "جارٍ إرسال السجلات..."
                    )
                )
            }
            sent to received
        }

        onProgress(
            ProgressUpdate(
                fraction = 0.86f,
                sentCount = sentCount,
                receivedCount = receivedRecords.size,
                messageAr = "جارٍ دمج السجلات وحل التعارضات..."
            )
        )

        // Phase 4: Merge inside a single Room transaction (never wipes user data!)
        val mergeSummary = recordRepository.mergeIncomingRecords(receivedRecords)

        // Mark sent records as SYNCED only when they weren't superseded by an incoming revision
        val receivedIds = receivedRecords.mapTo(HashSet()) { it.id }
        val sentConfirmedIds = toSend
            .filter { it.id !in receivedIds }
            .map { it.id }
        recordRepository.markRecordsSynced(sentConfirmedIds)

        // Phase 5: Exchange completion acknowledgements
        val localDone = SyncSecurePayload.SyncDone(
            sentCount = sentCount,
            receivedAppliedCount = mergeSummary.totalApplied,
            conflictsResolved = mergeSummary.conflictsResolvedCount,
            deletedApplied = mergeSummary.deletedAppliedCount
        )
        if (role == PeerAuthProtocol.Role.CLIENT) {
            sendPayload(channel, localDone)
            receivePayload(channel) as? SyncSecurePayload.SyncDone
                ?: throw SyncProtocolException("لم يتم استلام تأكيد اكتمال المزامنة")
        } else {
            receivePayload(channel) as? SyncSecurePayload.SyncDone
                ?: throw SyncProtocolException("لم يتم استلام تأكيد اكتمال المزامنة")
            sendPayload(channel, localDone)
        }

        onProgress(
            ProgressUpdate(
                fraction = 1.0f,
                sentCount = sentCount,
                receivedCount = receivedRecords.size,
                messageAr = "اكتملت المزامنة بنجاح"
            )
        )

        return SyncSessionStats(
            sentCount = sentCount,
            receivedCount = receivedRecords.size,
            mergedAppliedCount = mergeSummary.totalApplied,
            conflictsResolvedCount = mergeSummary.conflictsResolvedCount,
            deletedAppliedCount = mergeSummary.deletedAppliedCount
        )
    }

    private fun sendManifest(
        channel: PeerAuthProtocol.SecureChannel,
        senderDeviceId: String,
        entries: List<ManifestEntry>
    ) {
        val chunks = if (entries.isEmpty()) listOf(emptyList()) else entries.chunked(MANIFEST_CHUNK_SIZE)
        if (chunks.size > SyncConstants.MAX_CHUNKS_PER_SESSION) {
            throw SyncProtocolException("عدد السجلات يتجاوز الحد المسموح به للمزامنة الواحدة")
        }
        chunks.forEachIndexed { index, chunk ->
            sendPayload(
                channel,
                SyncSecurePayload.ManifestChunk(
                    senderDeviceId = senderDeviceId,
                    chunkIndex = index,
                    totalChunks = chunks.size,
                    entries = chunk
                )
            )
        }
    }

    private fun receiveManifest(channel: PeerAuthProtocol.SecureChannel): List<ManifestEntry> {
        val collected = ArrayList<ManifestEntry>()
        var expectedTotal = -1
        var index = 0
        while (true) {
            val payload = receivePayload(channel)
            val chunk = payload as? SyncSecurePayload.ManifestChunk
                ?: throw SyncProtocolException("تسلسل رسائل المزامنة غير متوقع")
            if (chunk.totalChunks !in 1..SyncConstants.MAX_CHUNKS_PER_SESSION) {
                throw SyncProtocolException("عدد دفعات الفهرس خارج النطاق المسموح")
            }
            if (expectedTotal == -1) {
                expectedTotal = chunk.totalChunks
            } else if (expectedTotal != chunk.totalChunks) {
                throw SyncProtocolException("تعارض في عدد دفعات الفهرس")
            }
            if (chunk.chunkIndex != index) {
                throw SyncProtocolException("ترتيب دفعات الفهرس غير صالح")
            }
            if (collected.size + chunk.entries.size > SyncConstants.MAX_MANIFEST_ENTRIES) {
                throw SyncProtocolException("الفهرس الوارد يتجاوز الحد الأقصى المسموح به")
            }
            collected.addAll(chunk.entries)
            index++
            if (index >= expectedTotal) break
        }
        return collected
    }

    private fun sendRecordBatches(
        channel: PeerAuthProtocol.SecureChannel,
        records: List<RecordItem>,
        onBatchProgress: (Float, Int) -> Unit
    ): Int {
        val chunks = if (records.isEmpty()) listOf(emptyList()) else {
            records.chunked(SyncConstants.CHUNK_SIZE_RECORDS)
        }
        var sentSoFar = 0
        chunks.forEachIndexed { index, batch ->
            sendPayload(
                channel,
                SyncSecurePayload.RecordsBatch(
                    chunkIndex = index,
                    totalChunks = chunks.size,
                    records = batch
                )
            )
            sentSoFar += batch.size
            onBatchProgress((index + 1).toFloat() / chunks.size.toFloat(), sentSoFar)
        }
        return sentSoFar
    }

    private fun receiveRecordBatches(
        channel: PeerAuthProtocol.SecureChannel,
        onBatchProgress: (Float, Int) -> Unit
    ): List<RecordItem> {
        val collected = ArrayList<RecordItem>()
        var expectedTotal = -1
        var index = 0
        while (true) {
            val payload = receivePayload(channel)
            val batch = payload as? SyncSecurePayload.RecordsBatch
                ?: throw SyncProtocolException("تم استلام رسالة غير متوقعة أثناء نقل السجلات")
            if (batch.totalChunks !in 1..SyncConstants.MAX_CHUNKS_PER_SESSION) {
                throw SyncProtocolException("عدد دفعات السجلات خارج النطاق المسموح")
            }
            if (expectedTotal == -1) {
                expectedTotal = batch.totalChunks
            } else if (expectedTotal != batch.totalChunks) {
                throw SyncProtocolException("تعارض في عدد دفعات السجلات")
            }
            if (batch.chunkIndex != index) {
                throw SyncProtocolException("ترتيب دفعات السجلات غير صحيح")
            }
            if (batch.records.size > SyncConstants.CHUNK_SIZE_RECORDS) {
                throw SyncProtocolException("حجم دفعة السجلات يتجاوز الحد المسموح")
            }
            for (record in batch.records) {
                if (!ProtocolValidator.isValidRecordForSync(record)) {
                    throw SyncProtocolException("تم رفض سجل وارد لعدم صلاحية بياناته")
                }
            }
            collected.addAll(batch.records)
            index++
            onBatchProgress(index.toFloat() / expectedTotal.toFloat(), collected.size)
            if (index >= expectedTotal) break
        }
        return collected
    }

    private fun sendPayload(channel: PeerAuthProtocol.SecureChannel, payload: SyncSecurePayload) {
        val bytes = json.encodeToString<SyncSecurePayload>(payload).toByteArray(Charsets.UTF_8)
        channel.sendEncrypted(bytes)
    }

    private fun receivePayload(channel: PeerAuthProtocol.SecureChannel): SyncSecurePayload {
        val plaintext = channel.receiveEncrypted()
        val text = plaintext.toString(Charsets.UTF_8)
        val decoded = runCatching {
            json.decodeFromString<SyncSecurePayload>(text)
        }.getOrElse {
            throw SyncProtocolException("تم استلام حزمة بيانات غير صالحة أو تالفة", it)
        }
        if (decoded is SyncSecurePayload.ErrorNotice) {
            throw SyncProtocolException(decoded.messageAr)
        }
        return decoded
    }

    companion object {
        private const val MANIFEST_CHUNK_SIZE = 400
    }
}
