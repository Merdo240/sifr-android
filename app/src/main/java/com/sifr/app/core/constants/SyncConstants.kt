package com.sifr.app.core.constants

import java.util.UUID

object SyncConstants {
    // Dedicated RFCOMM service UUID unique to Sifr (not generic SPP UUID)
    val SIFR_SERVICE_UUID: UUID = UUID.fromString("8f4e2a91-6c3b-4d7f-9e1a-2b5c8d0f4a63")
    const val SIFR_SERVICE_NAME = "SifrLocalSync"

    const val PROTOCOL_MAGIC = "SIFR"
    const val PROTOCOL_VERSION = 1

    const val FRAME_HEADER_BYTES = 4
    const val MAX_FRAME_SIZE_BYTES = 512 * 1024 // 512 KB strict ceiling
    const val MAX_CHUNKS_PER_SESSION = 2_000
    const val MAX_MANIFEST_ENTRIES = 50_000
    const val CHUNK_SIZE_RECORDS = 25

    const val CONNECT_TIMEOUT_MS = 15_000L
    const val ACCEPT_TIMEOUT_MS = 90_000L
    const val READ_TIMEOUT_MS = 20_000L
    const val HANDSHAKE_TIMEOUT_MS = 30_000L
    const val SAS_CONFIRM_TIMEOUT_MS = 60_000L
    const val DISCOVERY_TIMEOUT_MS = 12_000L
}
