package com.sifr.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.sifr.app.data.local.entities.RecordEntity
import com.sifr.app.domain.models.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordDao {

    @Query("SELECT * FROM records WHERE deleted_at IS NULL ORDER BY updated_at DESC")
    fun observeActiveRecords(): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records ORDER BY updated_at DESC")
    suspend fun getAllRecordsIncludingDeleted(): List<RecordEntity>

    @Query("SELECT * FROM records WHERE deleted_at IS NULL ORDER BY updated_at DESC")
    suspend fun getActiveRecords(): List<RecordEntity>

    @Query("SELECT COUNT(*) FROM records WHERE deleted_at IS NULL")
    fun observeActiveCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM records WHERE deleted_at IS NULL AND sync_status = :status")
    fun observeCountByStatus(status: SyncStatus): Flow<Int>

    @Query("SELECT COUNT(*) FROM records WHERE deleted_at IS NOT NULL")
    suspend fun getTombstoneCount(): Int

    @Query("SELECT * FROM records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RecordEntity?

    @Query("SELECT * FROM records WHERE id = :id AND deleted_at IS NULL LIMIT 1")
    fun observeActiveById(id: String): Flow<RecordEntity?>

    @Query(
        """
        SELECT * FROM records
        WHERE deleted_at IS NULL AND (
            mother_name LIKE '%' || :query || '%' ESCAPE '\'
            OR person_name LIKE '%' || :query || '%' ESCAPE '\'
            OR COALESCE(note, '') LIKE '%' || :query || '%' ESCAPE '\'
        )
        ORDER BY updated_at DESC
        """
    )
    fun searchActiveRecords(query: String): Flow<List<RecordEntity>>

    @Upsert
    suspend fun upsert(record: RecordEntity)

    @Upsert
    suspend fun upsertAll(records: List<RecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplaceAll(records: List<RecordEntity>)

    @Query(
        """
        UPDATE records
        SET sync_status = :status
        WHERE id IN (:ids)
        """
    )
    suspend fun updateSyncStatus(ids: List<String>, status: SyncStatus)

    @Query("SELECT MAX(revision) FROM records")
    suspend fun getMaxRevision(): Long?

    @Query("DELETE FROM records")
    suspend fun deleteAll()
}
