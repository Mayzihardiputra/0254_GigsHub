package com.example.gigshub.feature.event.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.repository.EventRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface EventDetailUiState {
    data object Loading : EventDetailUiState
    data class Error(val message: String) : EventDetailUiState
    data class Content(val event: Event) : EventDetailUiState
}

/** Detail event untuk User: informasi event, lineup, kategori tiket, dan rating (FR-14). */
class EventDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val eventRepository: EventRepository,
) : ViewModel() {

    private val idEvent: Long = checkNotNull(savedStateHandle.get<Long>(ARG_ID_EVENT)) {
        "Argumen $ARG_ID_EVENT wajib ada pada rute detail event."
    }

    private val _uiState = MutableStateFlow<EventDetailUiState>(EventDetailUiState.Loading)
    val uiState: StateFlow<EventDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.value = EventDetailUiState.Loading
        viewModelScope.launch {
            _uiState.value = when (val result = eventRepository.getEvent(idEvent)) {
                is Resource.Success -> EventDetailUiState.Content(result.data.sortedForDisplay())
                is Resource.Error -> EventDetailUiState.Error(result.message)
            }
        }
    }

    /** Muat ulang diam-diam saat kembali ke layar ini; data lama tetap tampil bila gagal. */
    fun refresh() {
        if (_uiState.value !is EventDetailUiState.Content) return
        viewModelScope.launch {
            val result = eventRepository.getEvent(idEvent)
            if (result is Resource.Success) {
                _uiState.value = EventDetailUiState.Content(result.data.sortedForDisplay())
            }
        }
    }

    /** Lineup diurutkan sesuai rundown, kategori tiket dari yang termurah. */
    private fun Event.sortedForDisplay(): Event = copy(
        lineups = lineups.sortedWith(compareBy({ it.waktuMulai }, { it.urutanTampil })),
        ticketCategories = ticketCategories.sortedBy { it.harga },
    )

    companion object {
        /** Sama dengan nama properti pada Route.EventDetail. */
        const val ARG_ID_EVENT = "idEvent"
    }
}
