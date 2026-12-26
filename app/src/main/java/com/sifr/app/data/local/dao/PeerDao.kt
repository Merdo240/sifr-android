package com.sifr.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.sifr.app.data.local.entities.TrustedPeerEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PeerDao {

    @Query("SELECT * FROM trusted_peers ORDER BY last_seen_at DESC")
    fun observeTrustedPeers(): Flow<List<TrustedPeerEntity>>

    @Query("SELECT * FROM trusted_peers ORDER BY last_seen_at DESC")
    suspend fun getTrustedPeers(): List<TrustedPeerEntity>

    @Query("SELECT * FROM trusted_peers WHERE device_id = :deviceId LIMIT 1")
    suspend fun getByDeviceId(deviceId: String): TrustedPeerEntity?

    @Query("SELECT * FROM trusted_peers WHERE fingerprint_hex = :fingerprint LIMIT 1")
    suspend fun getByFingerprint(fingerprint: String): TrustedPeerEntity?

    @Upsert
    suspend fun upsert(peer: TrustedPeerEntity)

    @Query("UPDATE trusted_peers SET last_seen_at = :timestamp, bluetooth_address = :address, display_name = :name WHERE device_id = :deviceId")
    suspend fun touchPeer(deviceId: String, address: String, name: String, timestamp: Long)

    @Query("DELETE FROM trusted_peers WHERE device_id = :deviceId")
    suspend fun deleteByDeviceId(deviceId: String)

    @Query("DELETE FROM trusted_peers")
    suspend fun deleteAll()
}
