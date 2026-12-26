package com.sifr.app.domain.models

enum class SyncStateKind(val labelAr: String) {
    UNPAIRED("غير مقترن"),
    PAIRED("مقترن"),
    READY("جاهز للمزامنة"),
    SYNCING("جارٍ المزامنة"),
    AWAITING_VERIFICATION("بانتظار التحقق"),
    COMPLETED("اكتملت المزامنة"),
    ERROR("حدث خطأ")
}

data class SyncProgress(
    val state: SyncStateKind = SyncStateKind.UNPAIRED,
    val connectedDeviceName: String? = null,
    val connectedDeviceAddress: String? = null,
    val peerFingerprintShort: String? = null,
    val verificationCode: String? = null,
    val sentCount: Int = 0,
    val receivedCount: Int = 0,
    val mergedCount: Int = 0,
    val conflictsResolvedCount: Int = 0,
    val deletedAppliedCount: Int = 0,
    val progressFraction: Float? = null,
    val statusMessage: String = "لم يتم الاتصال بجهاز بعد",
    val errorMessage: String? = null,
    val lastSyncTimeMillis: Long? = null,
    val isHosting: Boolean = false
)

data class SyncLogSummary(
    val id: Long = 0,
    val timestamp: Long,
    val peerFingerprintShort: String,
    val sentCount: Int,
    val receivedCount: Int,
    val conflictsResolved: Int,
    val success: Boolean,
    val errorCode: String? = null
)

data class TrustedPeer(
    val deviceId: String,
    val displayName: String,
    val bluetoothAddress: String,
    val publicKeyBase64: String,
    val fingerprintHex: String,
    val trustedAt: Long,
    val lastSeenAt: Long
) {
    val fingerprintShort: String
        get() = fingerprintHex.take(12).chunked(4).joinToString(" ")
}
