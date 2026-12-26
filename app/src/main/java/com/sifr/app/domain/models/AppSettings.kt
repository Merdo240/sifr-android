package com.sifr.app.domain.models

enum class ThemeMode(val labelAr: String) {
    SYSTEM("حسب النظام"),
    DARK("الوضع الداكن"),
    LIGHT("الوضع النهاري")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val lastSyncTimeMillis: Long? = null,
    val backupMetadata: BackupMetadata = BackupMetadata(),
    val deviceDisplayName: String = ""
)
