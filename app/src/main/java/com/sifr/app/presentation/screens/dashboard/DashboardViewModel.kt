package com.sifr.app.presentation.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sifr.app.domain.models.RecordFilterOption
import com.sifr.app.domain.models.RecordItem
import com.sifr.app.domain.models.RecordSortOption
import com.sifr.app.domain.models.SyncProgress
import com.sifr.app.domain.repository.RecordRepository
import com.sifr.app.domain.repository.SyncRepository
import com.sifr.app.domain.usecases.DeleteRecordUseCase
import com.sifr.app.domain.usecases.ObserveRecordsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val records: List<RecordItem> = emptyList(),
    val totalActiveCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val searchQuery: String = "",
    val filterOption: RecordFilterOption = RecordFilterOption.ALL,
    val sortOption: RecordSortOption = RecordSortOption.UPDATED_DESC,
    val expandedRecordId: String? = null,
    val recordPendingDelete: RecordItem? = null,
    val syncProgress: SyncProgress = SyncProgress(),
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val observeRecordsUseCase: ObserveRecordsUseCase,
    private val deleteRecordUseCase: DeleteRecordUseCase,
    private val recordRepository: RecordRepository,
    private val syncRepository: SyncRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val filterOption = MutableStateFlow(RecordFilterOption.ALL)
    private val sortOption = MutableStateFlow(RecordSortOption.UPDATED_DESC)
    private val expandedRecordId = MutableStateFlow<String?>(null)
    private val recordPendingDelete = MutableStateFlow<RecordItem?>(null)
    private val feedbackMessage = MutableStateFlow<String?>(null)

    private val filteredRecordsFlow = combine(
        searchQuery,
        filterOption,
        sortOption
    ) { query, filter, sort ->
        Triple(query, filter, sort)
    }.flatMapLatest { (query, filter, sort) ->
        observeRecordsUseCase(query, filter, sort)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        combine(
            filteredRecordsFlow,
            recordRepository.observeActiveCount(),
            recordRepository.observePendingSyncCount()
        ) { list, count, pending -> Triple(list, count, pending) },
        combine(searchQuery, filterOption, sortOption) { q, f, s -> Triple(q, f, s) },
        combine(expandedRecordId, recordPendingDelete, feedbackMessage) { e, d, m -> Triple(e, d, m) },
        syncRepository.syncProgress
    ) { (records, activeCount, pendingCount), (q, f, s), (expanded, toDelete, feedback), progress ->
        DashboardUiState(
            records = records,
            totalActiveCount = activeCount,
            pendingSyncCount = pendingCount,
            searchQuery = q,
            filterOption = f,
            sortOption = s,
            expandedRecordId = expanded,
            recordPendingDelete = toDelete,
            syncProgress = progress,
            feedbackMessage = feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState()
    )

    fun onSearchQueryChange(value: String) {
        searchQuery.value = value
    }

    fun onFilterChange(option: RecordFilterOption) {
        filterOption.value = option
    }

    fun onSortChange(option: RecordSortOption) {
        sortOption.value = option
    }

    fun onToggleExpand(recordId: String) {
        expandedRecordId.value = if (expandedRecordId.value == recordId) null else recordId
    }

    fun onRequestDelete(record: RecordItem) {
        recordPendingDelete.value = record
    }

    fun onDismissDelete() {
        recordPendingDelete.value = null
    }

    fun onConfirmDelete() {
        val target = recordPendingDelete.value ?: return
        recordPendingDelete.value = null
        viewModelScope.launch {
            val result = deleteRecordUseCase(target.id)
            if (result.isSuccess) {
                if (expandedRecordId.value == target.id) expandedRecordId.value = null
                feedbackMessage.value = "تم حذف السجل (سيُزامَن الحذف مع الجهاز الآخر)"
            } else {
                feedbackMessage.value = result.exceptionOrNull()?.message ?: "تعذر حذف السجل"
            }
        }
    }

    fun clearFeedback() {
        feedbackMessage.value = null
    }
}
