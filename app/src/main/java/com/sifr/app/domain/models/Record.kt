package com.sifr.app.domain.models

import kotlinx.serialization.Serializable

@Serializable
enum class SyncStatus {
    SYNCED,
    PENDING_UPLOAD,
    CONFLICT_RESOLVED
}

@Serializable
data class RecordItem(
    val id: String,
    val motherName: String,
    val personName: String,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val revision: Long = 1L,
    val deviceId: String,
    val syncStatus: SyncStatus = SyncStatus.PENDING_UPLOAD
) {
    val isDeleted: Boolean get() = deletedAt != null
}

enum class RecordSortOption(val labelAr: String) {
    UPDATED_DESC("الأحدث تعديلاً"),
    UPDATED_ASC("الأقدم تعديلاً"),
    MOTHER_ASC("اسم الأم (أ - ي)"),
    PERSON_ASC("اسم الشخص (أ - ي)")
}

enum class RecordFilterOption(val labelAr: String) {
    ALL("الكل"),
    WITH_NOTE("بملاحظة"),
    PENDING_SYNC("بانتظار المزامنة")
}
