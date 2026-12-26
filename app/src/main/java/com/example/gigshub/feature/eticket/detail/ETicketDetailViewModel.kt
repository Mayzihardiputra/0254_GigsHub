package com.example.gigshub.feature.eticket.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.toLoadState
import com.example.gigshub.domain.model.ETicket
import com.example.gigshub.domain.repository.ETicketRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Membaca satu berkas E-Ticket dari perangkat, tanpa memanggil server (FR-49, FR-50). */
class ETicketDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val eTicketRepository: ETicketRepository,
) : ViewModel() {

    private val kodeETicket: String = checkNotNull(savedStateHandle.get<String>(ARG_KODE)) {
        "Argumen $ARG_KODE wajib ada pada rute E-Ticket."
    }

    private val _ticket = MutableStateFlow<LoadState<ETicket>>(LoadState.Loading)
    val ticket: StateFlow<LoadState<ETicket>> = _ticket.asStateFlow()

    init {
        load()
    }

    fun load() {
        _ticket.value = LoadState.Loading
        viewModelScope.launch { _ticket.value = eTicketRepository.get(kodeETicket).toLoadState() }
    }

    companion object {
        /** Sama dengan nama properti pada Route.ETicketDetail. */
        const val ARG_KODE = "kodeETicket"
    }
}
