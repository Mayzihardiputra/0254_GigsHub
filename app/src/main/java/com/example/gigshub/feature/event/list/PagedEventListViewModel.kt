package com.example.gigshub.feature.event.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.PagedResult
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

/** Isi utama layar daftar event (FR-18): Loading, Error, atau Content (Content kosong = Empty). */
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

/**
 * State layar daftar event dengan pencarian dan filter bertipe [F]
 * (status pada Kelola Event, genre/kota pada katalog).
 */
data class EventListUiState<F>(
    val query: String = "",
    val filter: F,
    val content: EventListContent = EventListContent.Loading,
    /** true bila ada kata kunci atau filter aktif; dipakai untuk memilih pesan Empty. */
    val isFiltering: Boolean = false,
)

/**
 * Logika bersama daftar event berhalaman: pencarian dengan debounce 500 ms, filter,
 * muat ulang, dan paginasi 10 item per halaman (FR-13, FR-17, FR-18, NFR-05).
 *
 * [fetchPage] berupa parameter konstruktor (bukan fungsi abstract) karena halaman pertama
 * mulai dimuat dari blok init, sebelum properti milik subclass selesai diinisialisasi.
 */
@OptIn(FlowPreview::class)
abstract class PagedEventListViewModel<F>(
    private val defaultFilter: F,
    private val fetchPage: suspend (query: String, filter: F, page: Int) -> Resource<PagedResult<Event>>,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventListUiState(filter = defaultFilter))
    val uiState: StateFlow<EventListUiState<F>> = _uiState.asStateFlow()

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(defaultFilter)

    /** Dinaikkan untuk memuat ulang halaman pertama dengan kata kunci dan filter yang sama. */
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
                filter,
                reloadCounter,
            ) { keyword, selected, _ -> keyword to selected }
                .collectLatest { (keyword, selected) -> loadFirstPage(keyword, selected) }
        }
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value).withFilteringFlag() }
        query.value = value
    }

    protected fun onFilterChange(value: F) {
        _uiState.update { it.copy(filter = value).withFilteringFlag() }
        filter.value = value
    }

    open fun reload() {
        reloadCounter.update { it + 1 }
    }

    /** Dipanggil saat item terakhir terlihat; diabaikan bila sedang memuat atau sudah halaman terakhir. */
    fun loadMore() {
        val content = _uiState.value.content as? EventListContent.Content ?: return
        if (!content.canLoadMore || content.isLoadingMore) return

        _uiState.update { it.copy(content = content.copy(isLoadingMore = true, loadMoreError = null)) }
        loadMoreJob = viewModelScope.launch {
            val result = fetchPage(query.value.trim(), filter.value, currentPage + 1)
            val latest = _uiState.value.content as? EventListContent.Content ?: return@launch
            val updated = when (result) {
                is Resource.Success -> {
                    currentPage = result.data.currentPage
                    val known = latest.events.map { it.idEvent }.toSet()
                    latest.copy(
                        events = latest.events + result.data.items.filterNot { it.idEvent in known },
                        total = result.data.total,
                        canLoadMore = result.data.hasNextPage,
                        isLoadingMore = false,
                    )
                }
                is Resource.Error -> latest.copy(isLoadingMore = false, loadMoreError = result.message)
            }
            _uiState.update { it.copy(content = updated) }
        }
    }

    private suspend fun loadFirstPage(keyword: String, selected: F) {
        loadMoreJob?.cancel()
        _uiState.update { it.copy(content = EventListContent.Loading) }

        val content = when (val result = fetchPage(keyword, selected, 1)) {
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
        _uiState.update { it.copy(content = content) }
    }

    private fun EventListUiState<F>.withFilteringFlag() =
        copy(isFiltering = query.isNotBlank() || filter != defaultFilter)

    companion object {
        const val SEARCH_DEBOUNCE_MS = 500L
    }
}
