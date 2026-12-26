package com.sifr.app.core.validation

import com.sifr.app.core.constants.SyncConstants
import com.sifr.app.domain.models.RecordItem

object ProtocolValidator {

    fun isValidFrameLength(length: Int): Boolean {
        return length in 1..SyncConstants.MAX_FRAME_SIZE_BYTES
    }

    fun isValidMagicAndVersion(magic: String, version: Int): Boolean {
        return magic == SyncConstants.PROTOCOL_MAGIC && version == SyncConstants.PROTOCOL_VERSION
    }

    fun isValidRecordForSync(record: RecordItem): Boolean {
        if (!RecordValidator.isValidUuid(record.id)) return false
        if (!RecordValidator.isValidDeviceId(record.deviceId)) return false
        if (record.revision < 1L) return false
        if (record.createdAt <= 0L || record.updatedAt <= 0L) return false
        if (record.deletedAt != null && record.deletedAt <= 0L) return false
        return if (record.deletedAt == null) {
            RecordValidator.validateInput(record.motherName, record.personName, record.note).isValid
        } else {
            record.motherName.length <= 100 &&
                record.personName.length <= 100 &&
                (record.note?.length ?: 0) <= 500
        }
    }
}
