package com.sifr.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.sifr.app.data.local.entities.SyncLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncLogDao {

    @Query("SELECT * FROM sync_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 20): Flow<List<SyncLogEntity>>

    @Query("SELECT MAX(timestamp) FROM sync_logs WHERE success = 1")
    suspend fun getLastSuccessfulSyncTime(): Long?

    @Insert
    suspend fun insert(log: SyncLogEntity)

    @Query("DELETE FROM sync_logs WHERE id NOT IN (SELECT id FROM sync_logs ORDER BY timestamp DESC LIMIT 100)")
    suspend fun pruneOldLogs()

    @Query("DELETE FROM sync_logs")
    suspend fun deleteAll()
}
