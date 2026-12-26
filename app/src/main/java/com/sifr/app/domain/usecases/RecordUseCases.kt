package com.sifr.app.domain.usecases

import com.sifr.app.domain.models.RecordFilterOption
import com.sifr.app.domain.models.RecordItem
import com.sifr.app.domain.models.RecordSortOption
import com.sifr.app.domain.models.SyncStatus
import com.sifr.app.domain.repository.RecordRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

class ObserveRecordsUseCase @Inject constructor(
    private val recordRepository: RecordRepository
) {
    private val arabicCollator = Collator.getInstance(Locale("ar"))

    operator fun invoke(
        searchQuery: String,
        filterOption: RecordFilterOption,
        sortOption: RecordSortOption
    ): Flow<List<RecordItem>> {
        val baseFlow = if (searchQuery.isBlank()) {
            recordRepository.observeActiveRecords()
        } else {
            recordRepository.searchActiveRecords(searchQuery)
        }
        return baseFlow.map { records ->
            val filtered = when (filterOption) {
                RecordFilterOption.ALL -> records
                RecordFilterOption.WITH_NOTE -> records.filter { !it.note.isNullOrBlank() }
                RecordFilterOption.PENDING_SYNC -> records.filter {
                    it.syncStatus == SyncStatus.PENDING_UPLOAD
                }
            }
            when (sortOption) {
                RecordSortOption.UPDATED_DESC -> filtered.sortedByDescending { it.updatedAt }
                RecordSortOption.UPDATED_ASC -> filtered.sortedBy { it.updatedAt }
                RecordSortOption.MOTHER_ASC -> filtered.sortedWith { a, b ->
                    arabicCollator.compare(a.motherName, b.motherName)
                }
                RecordSortOption.PERSON_ASC -> filtered.sortedWith { a, b ->
                    arabicCollator.compare(a.personName, b.personName)
                }
            }
        }
    }
}

class AddRecordUseCase @Inject constructor(
    private val recordRepository: RecordRepository
) {
    suspend operator fun invoke(motherName: String, personName: String, note: String?) =
        recordRepository.addRecord(motherName, personName, note)
}

class UpdateRecordUseCase @Inject constructor(
    private val recordRepository: RecordRepository
) {
    suspend operator fun invoke(id: String, motherName: String, personName: String, note: String?) =
        recordRepository.updateRecord(id, motherName, personName, note)
}

class DeleteRecordUseCase @Inject constructor(
    private val recordRepository: RecordRepository
) {
    suspend operator fun invoke(id: String) = recordRepository.softDeleteRecord(id)
}
