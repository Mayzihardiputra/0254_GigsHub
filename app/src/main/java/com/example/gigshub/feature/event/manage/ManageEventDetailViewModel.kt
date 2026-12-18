package com.example.gigshub.feature.event.manage

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.toLoadState
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.Lineup
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.domain.repository.LineupRepository
import com.example.gigshub.feature.event.list.PagedEventListViewModel.Companion.SEARCH_DEBOUNCE_MS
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

data class ManageEventDetailUiState(
    val event: LoadState<Event> = LoadState.Loading,
    val lineupQuery: String = "",
    val lineups: LoadState<List<Lineup>> = LoadState.Loading,
)

/**
 * Detail event milik Organizer: tab Info dan tab Lineup (Read + Search lineup, FR-21, FR-24).
 * Tambah/ubah/hapus lineup dilakukan di formulir lineup; setelah kembali, [reload] dipanggil.
 */
@OptIn(FlowPreview::class)
class ManageEventDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val eventRepository: EventRepository,
    private val lineupRepository: LineupRepository,
) : ViewModel() {

    val idEvent: Long = checkNotNull(savedStateHandle.get<Long>(ARG_ID_EVENT)) {
        "Argumen $ARG_ID_EVENT wajib ada pada rute detail event Organizer."
    }

    private val _uiState = MutableStateFlow(ManageEventDetailUiState())
    val uiState: StateFlow<ManageEventDetailUiState> = _uiState.asStateFlow()

    private val lineupQuery = MutableStateFlow("")
    private val lineupReload = MutableStateFlow(0)
    private var eventJob: Job? = null

    init {
        loadEvent()
        viewModelScope.launch {
            combine(
                lineupQuery.debounce { if (it.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
                    .map { it.trim() }
                    .distinctUntilChanged(),
                lineupReload,
            ) { keyword, _ -> keyword }
                .collectLatest { keyword ->
                    _uiState.update { it.copy(lineups = LoadState.Loading) }
                    val result = lineupRepository.getLineups(idEvent, keyword).toLoadState()
                    _uiState.update { it.copy(lineups = result) }
                }
        }
    }

    fun onLineupQueryChange(value: String) {
        _uiState.update { it.copy(lineupQuery = value) }
        lineupQuery.value = value
    }

    /** Muat ulang info event dan lineup (Coba Lagi, atau setelah kembali dari formulir). */
    fun reload() {
        loadEvent()
        reloadLineups()
    }

    fun reloadLineups() = lineupReload.update { it + 1 }

    fun loadEvent() {
        eventJob?.cancel()
        _uiState.update { it.copy(event = LoadState.Loading) }
        eventJob = viewModelScope.launch {
            val result = eventRepository.getEvent(idEvent).toLoadState()
            _uiState.update { it.copy(event = result) }
        }
    }

    companion object {
        /** Sama dengan nama properti pada Route.ManageEventDetail. */
        const val ARG_ID_EVENT = "idEvent"
    }
}
