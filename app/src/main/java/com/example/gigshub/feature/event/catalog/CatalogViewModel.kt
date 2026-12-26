package com.example.gigshub.feature.event.catalog

import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.CatalogFilterOptions
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.core.ui.list.PagedListUiState
import com.example.gigshub.core.ui.list.PagedListViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Filter katalog; null berarti semua genre / semua kota. */
data class CatalogFilter(val genre: String? = null, val kota: String? = null)

typealias CatalogUiState = PagedListUiState<Event, CatalogFilter>

/**
 * Katalog event untuk User (penonton): hanya event PUBLISHED, dengan pencarian judul/venue/kota/artis,
 * filter genre dan kota, serta paginasi (FR-13, FR-17, FR-18).
 */
class CatalogViewModel(
    private val eventRepository: EventRepository,
) : PagedListViewModel<Event, CatalogFilter>(
    defaultFilter = CatalogFilter(),
    itemId = { it.idEvent },
    fetchPage = { query, filter, page -> eventRepository.getCatalog(query, filter.genre, filter.kota, page) },
) {

    private val _filterOptions = MutableStateFlow(CatalogFilterOptions())
    /** Pilihan chip genre/kota; tetap kosong (chip tidak tampil) bila gagal dimuat. */
    val filterOptions: StateFlow<CatalogFilterOptions> = _filterOptions.asStateFlow()

    init {
        loadFilterOptions()
    }

    fun onGenreChange(genre: String?) = onFilterChange(uiState.value.filter.copy(genre = genre))

    fun onKotaChange(kota: String?) = onFilterChange(uiState.value.filter.copy(kota = kota))

    /** Coba Lagi juga memuat ulang pilihan filter yang sebelumnya gagal dimuat (mis. saat offline). */
    override fun reload() {
        super.reload()
        if (_filterOptions.value == CatalogFilterOptions()) loadFilterOptions()
    }

    private fun loadFilterOptions() {
        viewModelScope.launch {
            val result = eventRepository.getCatalogFilters()
            if (result is Resource.Success) _filterOptions.value = result.data
        }
    }
}
