package com.sifr.app.domain.models

enum class BluetoothConnectionState(val labelAr: String) {
    UNSUPPORTED("غير مدعوم"),
    PERMISSION_REQUIRED("يتطلب صلاحيات"),
    DISABLED("البلوتوث متوقف"),
    DISCONNECTED("غير متصل"),
    LISTENING("بانتظار الاتصال"),
    CONNECTING("جارٍ الاتصال"),
    AUTHENTICATING("جارٍ التحقق الأمني"),
    AWAITING_SAS_CONFIRM("تأكيد رمز الأمان"),
    CONNECTED("متصل وآمن"),
    ERROR("خطأ في الاتصال")
}

data class BluetoothPeerDevice(
    val name: String,
    val address: String,
    val isBonded: Boolean,
    val isTrusted: Boolean = false,
    val isConnected: Boolean = false,
    val fingerprintShort: String? = null
)
