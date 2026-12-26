package com.sifr.app.data.repository

import androidx.room.withTransaction
import com.sifr.app.core.security.DeviceIdentityManager
import com.sifr.app.core.utils.TimeProvider
import com.sifr.app.core.validation.RecordValidator
import com.sifr.app.data.local.dao.RecordDao
import com.sifr.app.data.local.database.SifrDatabase
import com.sifr.app.data.local.entities.RecordEntity
import com.sifr.app.data.sync.ConflictResolver
import com.sifr.app.domain.models.RecordItem
import com.sifr.app.domain.models.SyncStatus
import com.sifr.app.domain.repository.MergeSummary
import com.sifr.app.domain.repository.RecordRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class RecordRepositoryImpl(
    private val database: SifrDatabase,
    private val recordDao: RecordDao,
    private val identityManager: DeviceIdentityManager,
    private val timeProvider: TimeProvider
) : RecordRepository {

    override fun observeActiveRecords(): Flow<List<RecordItem>> {
        return recordDao.observeActiveRecords().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun searchActiveRecords(query: String): Flow<List<RecordItem>> {
        val sanitized = RecordValidator.sanitizeSearchQuery(query)
        // Escape SQL LIKE wildcards so user input is treated literally
        val escaped = sanitized
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
        return recordDao.searchActiveRecords(escaped).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observeActiveCount(): Flow<Int> = recordDao.observeActiveCount()

    override fun observePendingSyncCount(): Flow<Int> =
        recordDao.observeCountByStatus(SyncStatus.PENDING_UPLOAD)

    override fun observeActiveById(id: String): Flow<RecordItem?> {
        return recordDao.observeActiveById(id).map { it?.toDomain() }
    }

    override suspend fun getById(id: String): RecordItem? =
        recordDao.getById(id)?.toDomain()

    override suspend fun getAllIncludingDeleted(): List<RecordItem> =
        recordDao.getAllRecordsIncludingDeleted().map { it.toDomain() }

    override suspend fun addRecord(
        motherName: String,
        personName: String,
        note: String?
    ): Result<RecordItem> {
        val validation = RecordValidator.validateInput(motherName, personName, note)
        if (!validation.isValid) {
            val msg = validation.motherNameError
                ?: validation.personNameError
                ?: validation.noteError
                ?: "البيانات المدخلة غير صالحة"
            return Result.failure(IllegalArgumentException(msg))
        }

        val now = timeProvider.nowMillis()
        val deviceId = identityManager.getLocalIdentity().deviceId
        val item = RecordItem(
            id = UUID.randomUUID().toString(),
            motherName = validation.motherName,
            personName = validation.personName,
            note = validation.note,
            createdAt = now,
            updatedAt = now,
            deletedAt = null,
            revision = 1L,
            deviceId = deviceId,
            syncStatus = SyncStatus.PENDING_UPLOAD
        )

        recordDao.upsert(RecordEntity.fromDomain(item))
        return Result.success(item)
    }

    override suspend fun updateRecord(
        id: String,
        motherName: String,
        personName: String,
        note: String?
    ): Result<RecordItem> {
        if (!RecordValidator.isValidUuid(id)) {
            return Result.failure(IllegalArgumentException("معرّف السجل غير صالح"))
        }
        val validation = RecordValidator.validateInput(motherName, personName, note)
        if (!validation.isValid) {
            val msg = validation.motherNameError
                ?: validation.personNameError
                ?: validation.noteError
                ?: "البيانات المدخلة غير صالحة"
            return Result.failure(IllegalArgumentException(msg))
        }

        return database.withTransaction {
            val existing = recordDao.getById(id)?.toDomain()
                ?: return@withTransaction Result.failure(
                    NoSuchElementException("السجل غير موجود أو تم حذفه")
                )
            if (existing.isDeleted) {
                return@withTransaction Result.failure(
                    IllegalStateException("لا يمكن تعديل سجل محذوف")
                )
            }

            val now = maxOf(timeProvider.nowMillis(), existing.updatedAt + 1L)
            val deviceId = identityManager.getLocalIdentity().deviceId
            val updated = existing.copy(
                motherName = validation.motherName,
                personName = validation.personName,
                note = validation.note,
                updatedAt = now,
                revision = existing.revision + 1L,
                deviceId = deviceId,
                syncStatus = SyncStatus.PENDING_UPLOAD
            )
            recordDao.upsert(RecordEntity.fromDomain(updated))
            Result.success(updated)
        }
    }

    override suspend fun softDeleteRecord(id: String): Result<Unit> {
        if (!RecordValidator.isValidUuid(id)) {
            return Result.failure(IllegalArgumentException("معرّف السجل غير صالح"))
        }
        return database.withTransaction {
            val existing = recordDao.getById(id)?.toDomain()
                ?: return@withTransaction Result.failure(
                    NoSuchElementException("السجل غير موجود")
                )
            if (existing.isDeleted) {
                return@withTransaction Result.success(Unit)
            }

            val now = maxOf(timeProvider.nowMillis(), existing.updatedAt + 1L)
            val deviceId = identityManager.getLocalIdentity().deviceId
            // Tombstone soft delete preserves UUID and increments revision so peer receives delete.
            val tombstone = existing.copy(
                deletedAt = now,
                updatedAt = now,
                revision = existing.revision + 1L,
                deviceId = deviceId,
                syncStatus = SyncStatus.PENDING_UPLOAD
            )
            recordDao.upsert(RecordEntity.fromDomain(tombstone))
            Result.success(Unit)
        }
    }

    override suspend fun mergeIncomingRecords(records: List<RecordItem>): MergeSummary {
        if (records.isEmpty()) {
            return MergeSummary(0, 0, 0, 0, 0, 0)
        }

        return database.withTransaction {
            var inserted = 0
            var updated = 0
            var keptLocal = 0
            var noOp = 0
            var conflicts = 0
            var deletedApplied = 0
            val toUpsert = ArrayList<RecordEntity>(records.size)

            for (incoming in records) {
                val local = recordDao.getById(incoming.id)?.toDomain()
                val resolution = ConflictResolver.resolve(local, incoming)
                when (resolution.action) {
                    ConflictResolver.ResolutionAction.INSERT -> {
                        inserted++
                        if (resolution.winner.isDeleted) deletedApplied++
                        toUpsert.add(RecordEntity.fromDomain(resolution.winner))
                    }
                    ConflictResolver.ResolutionAction.UPDATE_FROM_REMOTE -> {
                        updated++
                        if (resolution.winner.isDeleted && (local?.isDeleted != true)) {
                            deletedApplied++
                        }
                        toUpsert.add(RecordEntity.fromDomain(resolution.winner))
                    }
                    ConflictResolver.ResolutionAction.CONFLICT_RESOLVED -> {
                        conflicts++
                        if (resolution.winner.isDeleted && (local?.isDeleted != true)) {
                            deletedApplied++
                        }
                        toUpsert.add(RecordEntity.fromDomain(resolution.winner))
                    }
                    ConflictResolver.ResolutionAction.KEEP_LOCAL -> {
                        keptLocal++
                        toUpsert.add(RecordEntity.fromDomain(resolution.winner))
                    }
                    ConflictResolver.ResolutionAction.NO_OP_IDENTICAL -> {
                        noOp++
                        if (local != null && local.syncStatus != SyncStatus.SYNCED) {
                            toUpsert.add(RecordEntity.fromDomain(resolution.winner))
                        }
                    }
                }
            }

            if (toUpsert.isNotEmpty()) {
                recordDao.upsertAll(toUpsert)
            }

            MergeSummary(
                insertedCount = inserted,
                updatedCount = updated,
                keptLocalCount = keptLocal,
                noOpCount = noOp,
                conflictsResolvedCount = conflicts,
                deletedAppliedCount = deletedApplied
            )
        }
    }

    override suspend fun markRecordsSynced(ids: List<String>) {
        if (ids.isEmpty()) return
        ids.chunked(500).forEach { chunk ->
            recordDao.updateSyncStatus(chunk, SyncStatus.SYNCED)
        }
    }

    override suspend fun clearAllRecords() {
        recordDao.deleteAll()
    }
}
