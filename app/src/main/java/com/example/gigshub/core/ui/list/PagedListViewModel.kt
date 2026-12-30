package com.example.gigshub.core.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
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

/** Isi utama layar daftar berhalaman (FR-18): Loading, Error, atau Content (Content kosong = Empty). */
sealed interface PagedListContent<out T> {
    data object Loading : PagedListContent<Nothing>
    data class Error(val message: String) : PagedListContent<Nothing>
    data class Content<T>(
        val items: List<T>,
        val total: Int,
        val canLoadMore: Boolean,
        val isLoadingMore: Boolean = false,
        val loadMoreError: String? = null,
        /** true selama muat ulang diam-diam; halaman berikutnya baru dimuat setelah selesai. */
        val isRefreshing: Boolean = false,
    ) : PagedListContent<T>
}

/**
 * State layar daftar berisi [T] dengan pencarian dan filter bertipe [F]
 * (mis. status pada Kelola Event dan Pesanan Saya, genre/kota pada katalog).
 */
data class PagedListUiState<T, F>(
    val query: String = "",
    val filter: F,
    val content: PagedListContent<T> = PagedListContent.Loading,
    /** true bila ada kata kunci atau filter aktif; dipakai untuk memilih pesan Empty. */
    val isFiltering: Boolean = false,
)

/**
 * Logika bersama daftar berhalaman: pencarian dengan debounce 500 ms, filter,
 * muat ulang, dan paginasi 10 item per halaman (NFR-05). [itemId] dipakai untuk mencegah item ganda.
 *
 * [fetchPage] berupa parameter konstruktor (bukan fungsi abstract) karena halaman pertama
 * mulai dimuat dari blok init, sebelum properti milik subclass selesai diinisialisasi.
 */
@OptIn(FlowPreview::class)
abstract class PagedListViewModel<T, F>(
    private val defaultFilter: F,
    private val itemId: (T) -> Long,
    private val fetchPage: suspend (query: String, filter: F, page: Int) -> Resource<PagedResult<T>>,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PagedListUiState<T, F>(filter = defaultFilter))
    val uiState: StateFlow<PagedListUiState<T, F>> = _uiState.asStateFlow()

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(defaultFilter)

    /** Dinaikkan untuk memuat ulang halaman pertama dengan kata kunci dan filter yang sama. */
    private val reloadCounter = MutableStateFlow(0)

    private var currentPage = 1
    private var hasBeenShown = false
    private var loadMoreJob: Job? = null
    private var refreshJob: Job? = null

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

    /**
     * Muat ulang diam-diam semua halaman yang sudah tampil, mis. saat kembali dari layar detail.
     * Daftar lama dan posisi gulir tetap ada; bila gagal, data lama dibiarkan.
     */
    fun refresh() {
        val shown = _uiState.value.content as? PagedListContent.Content<T> ?: return
        loadMoreJob?.cancel()
        refreshJob?.cancel()
        _uiState.update { it.copy(content = shown.copy(isLoadingMore = false, isRefreshing = true)) }
        refreshJob = viewModelScope.launch {
            val items = mutableListOf<T>()
            var page = 0
            var last: PagedResult<T>? = null
            do {
                val result = fetchPage(query.value.trim(), filter.value, page + 1)
                if (result !is Resource.Success) {
                    stopRefreshing()
                    return@launch
                }
                last = result.data
                items += result.data.items
                page++
            } while (page < currentPage && result.data.hasNextPage)

            currentPage = page
            val refreshed = PagedListContent.Content(
                items = items.distinctBy(itemId),
                total = last?.total ?: items.size,
                canLoadMore = last?.hasNextPage == true,
            )
            _uiState.update { it.copy(content = refreshed) }
        }
    }

    /**
     * Dipanggil setiap layar daftar tampil: perbarui diam-diam, atau coba lagi bila sebelumnya gagal dimuat.
     * Saat pertama tampil dilewati, karena daftar memang baru saja dimuat.
     */
    fun onShown() {
        if (!hasBeenShown) {
            hasBeenShown = true
            return
        }
        if (_uiState.value.content is PagedListContent.Error) reload() else refresh()
    }

    /**
     * Setelah data diubah pengguna: muat ulang diam-diam, atau dari awal bila daftar gagal/masih dimuat,
     * supaya perubahannya pasti terlihat.
     */
    protected fun refreshOrReload() {
        if (_uiState.value.content is PagedListContent.Content) refresh() else reload()
    }

    private fun stopRefreshing() = _uiState.update { state ->
        val content = state.content as? PagedListContent.Content<T> ?: return@update state
        state.copy(content = content.copy(isRefreshing = false))
    }

    /** Dipanggil saat item terakhir terlihat; diabaikan bila sedang memuat atau sudah halaman terakhir. */
    fun loadMore() {
        val content = _uiState.value.content as? PagedListContent.Content<T> ?: return
        if (!content.canLoadMore || content.isLoadingMore || content.isRefreshing) return

        _uiState.update { it.copy(content = content.copy(isLoadingMore = true, loadMoreError = null)) }
        loadMoreJob = viewModelScope.launch {
            val result = fetchPage(query.value.trim(), filter.value, currentPage + 1)
            val latest = _uiState.value.content as? PagedListContent.Content<T> ?: return@launch
            val updated = when (result) {
                is Resource.Success -> {
                    currentPage = result.data.currentPage
                    val known = latest.items.map(itemId).toSet()
                    latest.copy(
                        items = latest.items + result.data.items.filterNot { itemId(it) in known },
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
        refreshJob?.cancel()
        _uiState.update { it.copy(content = PagedListContent.Loading) }

        val content = when (val result = fetchPage(keyword, selected, 1)) {
            is Resource.Success -> {
                currentPage = result.data.currentPage
                PagedListContent.Content(
                    items = result.data.items,
                    total = result.data.total,
                    canLoadMore = result.data.hasNextPage,
                )
            }
            is Resource.Error -> PagedListContent.Error(result.message)
        }
        _uiState.update { it.copy(content = content) }
    }

    private fun PagedListUiState<T, F>.withFilteringFlag() =
        copy(isFiltering = query.isNotBlank() || filter != defaultFilter)

    companion object {
        const val SEARCH_DEBOUNCE_MS = 500L
    }
}
