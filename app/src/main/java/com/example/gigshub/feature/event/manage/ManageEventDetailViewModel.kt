package com.example.gigshub.feature.event.manage

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.toLoadState
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.Lineup
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.TicketCategory
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.domain.repository.LineupRepository
import com.example.gigshub.domain.repository.TicketCategoryRepository
import com.example.gigshub.feature.event.list.PagedEventListViewModel.Companion.SEARCH_DEBOUNCE_MS
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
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
    val ticketQuery: String = "",
    /** Filter status penjualan pada tab Tiket; null berarti semua status. */
    val ticketStatus: SalesStatus? = null,
    val tickets: LoadState<List<TicketCategory>> = LoadState.Loading,
)

/**
 * Detail event milik Organizer: tab Info, Lineup (FR-21, FR-24), dan Tiket (FR-27, FR-30).
 * Tambah/ubah/hapus dilakukan di formulir masing-masing; setelah kembali, [reload] dipanggil.
 */
@OptIn(FlowPreview::class)
class ManageEventDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val eventRepository: EventRepository,
    private val lineupRepository: LineupRepository,
    private val ticketCategoryRepository: TicketCategoryRepository,
) : ViewModel() {

    val idEvent: Long = checkNotNull(savedStateHandle.get<Long>(ARG_ID_EVENT)) {
        "Argumen $ARG_ID_EVENT wajib ada pada rute detail event Organizer."
    }

    private val _uiState = MutableStateFlow(ManageEventDetailUiState())
    val uiState: StateFlow<ManageEventDetailUiState> = _uiState.asStateFlow()

    private val lineupQuery = MutableStateFlow("")
    private val lineupReload = MutableStateFlow(0)
    private val ticketQuery = MutableStateFlow("")
    private val ticketStatus = MutableStateFlow<SalesStatus?>(null)
    private val ticketReload = MutableStateFlow(0)
    private var eventJob: Job? = null

    init {
        loadEvent()

        viewModelScope.launch {
            combine(lineupQuery.debounced(), lineupReload) { keyword, _ -> keyword }
                .collectLatest { keyword ->
                    _uiState.update { it.copy(lineups = LoadState.Loading) }
                    val result = lineupRepository.getLineups(idEvent, keyword).toLoadState()
                    _uiState.update { it.copy(lineups = result) }
                }
        }

        viewModelScope.launch {
            combine(ticketQuery.debounced(), ticketStatus, ticketReload) { keyword, status, _ -> keyword to status }
                .collectLatest { (keyword, status) ->
                    _uiState.update { it.copy(tickets = LoadState.Loading) }
                    val result = ticketCategoryRepository.getCategories(idEvent, keyword, status).toLoadState()
                    _uiState.update { it.copy(tickets = result) }
                }
        }
    }

    fun onLineupQueryChange(value: String) {
        _uiState.update { it.copy(lineupQuery = value) }
        lineupQuery.value = value
    }

    fun onTicketQueryChange(value: String) {
        _uiState.update { it.copy(ticketQuery = value) }
        ticketQuery.value = value
    }

    fun onTicketStatusChange(status: SalesStatus?) {
        _uiState.update { it.copy(ticketStatus = status) }
        ticketStatus.value = status
    }

    /** Muat ulang semua tab (Coba Lagi, atau setelah kembali dari formulir). */
    fun reload() {
        loadEvent()
        reloadLineups()
        reloadTickets()
    }

    fun reloadLineups() = lineupReload.update { it + 1 }

    fun reloadTickets() = ticketReload.update { it + 1 }

    fun loadEvent() {
        eventJob?.cancel()
        _uiState.update { it.copy(event = LoadState.Loading) }
        eventJob = viewModelScope.launch {
            val result = eventRepository.getEvent(idEvent).toLoadState()
            _uiState.update { it.copy(event = result) }
        }
    }

    /** Kata kunci kosong langsung diproses; mengetik ditunggu 500 ms agar tidak membanjiri server (NFR-05). */
    private fun Flow<String>.debounced(): Flow<String> =
        debounce { if (it.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
            .map { it.trim() }
            .distinctUntilChanged()

    companion object {
        /** Sama dengan nama properti pada Route.ManageEventDetail. */
        const val ARG_ID_EVENT = "idEvent"
    }
}
