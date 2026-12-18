package com.example.gigshub.feature.event.manage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.repository.EventRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Isi utama layar daftar (FR-18): Loading, Error, atau Content (Content kosong = Empty). */
sealed interface EventListContent {
    data object Loading : EventListContent
    data class Error(val message: String) : EventListContent
    data class Content(
        val events: List<Event>,
        val total: Int,
        val canLoadMore: Boolean,
        val isLoadingMore: Boolean = false,
        val loadMoreError: String? = null,
    ) : EventListContent
}

data class ManageEventsUiState(
    val query: String = "",
    val statusFilter: EventStatus? = null,
    val content: EventListContent = EventListContent.Loading,
) {
    /** Dipakai untuk memilih pesan Empty: "tidak ada hasil" vs "belum ada event". */
    val isFiltering: Boolean get() = query.isNotBlank() || statusFilter != null
}

/**
 * Kelola Event (Organizer): daftar event milik sendiri dengan pencarian (debounce 500 ms, NFR-05),
 * filter status, dan paginasi 10 item per halaman (FR-13, FR-17, FR-18).
 */
@OptIn(FlowPreview::class)
class ManageEventsViewModel(
    private val eventRepository: EventRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ManageEventsUiState())
    val uiState: StateFlow<ManageEventsUiState> = _uiState.asStateFlow()

    private val query = MutableStateFlow("")
    private val statusFilter = MutableStateFlow<EventStatus?>(null)

    /** Dinaikkan untuk memuat ulang halaman pertama dengan filter yang sama (Coba Lagi / kembali dari form). */
    private val reloadCounter = MutableStateFlow(0)

    private var currentPage = 1
    private var loadMoreJob: Job? = null

    init {
        viewModelScope.launch {
            combine(
                // Kata kunci kosong langsung diproses; mengetik ditunggu 500 ms agar tidak membanjiri server.
                query.debounce { if (it.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
                    .map { it.trim() }
                    .distinctUntilChanged(),
                statusFilter,
                reloadCounter,
            ) { keyword, status, _ -> keyword to status }
                .collectLatest { (keyword, status) -> loadFirstPage(keyword, status) }
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
        query.value = value
    }

    fun onStatusFilterChange(status: EventStatus?) {
        _uiState.update { it.copy(statusFilter = status) }
        statusFilter.value = status
    }

    fun reload() {
        reloadCounter.update { it + 1 }
    }

    /** Dipanggil saat item terakhir terlihat; diabaikan bila sedang memuat atau sudah halaman terakhir. */
    fun loadMore() {
        val content = _uiState.value.content as? EventListContent.Content ?: return
        if (!content.canLoadMore || content.isLoadingMore) return

        _uiState.update { it.withContent(content.copy(isLoadingMore = true, loadMoreError = null)) }
        loadMoreJob = viewModelScope.launch {
            val result = eventRepository.getMyEvents(
                query = query.value.trim(),
                status = statusFilter.value,
                page = currentPage + 1,
            )
            val latest = _uiState.value.content as? EventListContent.Content ?: return@launch
            when (result) {
                is Resource.Success -> {
                    currentPage = result.data.currentPage
                    val known = latest.events.map { it.idEvent }.toSet()
                    _uiState.update {
                        it.withContent(
                            latest.copy(
                                events = latest.events + result.data.items.filterNot { e -> e.idEvent in known },
                                total = result.data.total,
                                canLoadMore = result.data.hasNextPage,
                                isLoadingMore = false,
                            )
                        )
                    }
                }
                is Resource.Error -> _uiState.update {
                    it.withContent(latest.copy(isLoadingMore = false, loadMoreError = result.message))
                }
            }
        }
    }

    private suspend fun loadFirstPage(keyword: String, status: EventStatus?) {
        loadMoreJob?.cancel()
        _uiState.update { it.withContent(EventListContent.Loading) }

        val content = when (val result = eventRepository.getMyEvents(query = keyword, status = status, page = 1)) {
            is Resource.Success -> {
                currentPage = result.data.currentPage
                EventListContent.Content(
                    events = result.data.items,
                    total = result.data.total,
                    canLoadMore = result.data.hasNextPage,
                )
            }
            is Resource.Error -> EventListContent.Error(result.message)
        }
        _uiState.update { it.withContent(content) }
    }

    private fun ManageEventsUiState.withContent(content: EventListContent) = copy(content = content)

    companion object {
        const val SEARCH_DEBOUNCE_MS = 500L
    }
}
