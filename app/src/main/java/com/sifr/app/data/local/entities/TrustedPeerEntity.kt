package com.sifr.app.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sifr.app.domain.models.TrustedPeer

@Entity(tableName = "trusted_peers")
data class TrustedPeerEntity(
    @PrimaryKey
    @ColumnInfo(name = "device_id")
    val deviceId: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "bluetooth_address")
    val bluetoothAddress: String,
    @ColumnInfo(name = "public_key_base64")
    val publicKeyBase64: String,
    @ColumnInfo(name = "fingerprint_hex")
    val fingerprintHex: String,
    @ColumnInfo(name = "trusted_at")
    val trustedAt: Long,
    @ColumnInfo(name = "last_seen_at")
    val lastSeenAt: Long
) {
    fun toDomain(): TrustedPeer = TrustedPeer(
        deviceId = deviceId,
        displayName = displayName,
        bluetoothAddress = bluetoothAddress,
        publicKeyBase64 = publicKeyBase64,
        fingerprintHex = fingerprintHex,
        trustedAt = trustedAt,
        lastSeenAt = lastSeenAt
    )

    companion object {
        fun fromDomain(peer: TrustedPeer): TrustedPeerEntity = TrustedPeerEntity(
            deviceId = peer.deviceId,
            displayName = peer.displayName,
            bluetoothAddress = peer.bluetoothAddress,
            publicKeyBase64 = peer.publicKeyBase64,
            fingerprintHex = peer.fingerprintHex,
            trustedAt = peer.trustedAt,
            lastSeenAt = peer.lastSeenAt
        )
    }
}
