package com.example.gigshub.feature.eticket.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.toLoadState
import com.example.gigshub.domain.model.SavedETicket
import com.example.gigshub.domain.repository.ETicketRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ETicketListUiState(
    val tickets: LoadState<List<SavedETicket>> = LoadState.Loading,
    val isDeleting: Boolean = false,
    /** Pesan hasil hapus, sekali tampil (Snackbar). */
    val message: String? = null,
)

/** E-Ticket Offline: daftar berkas di perangkat, tanpa memanggil server (FR-49, FR-51). */
class ETicketListViewModel(
    private val eTicketRepository: ETicketRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ETicketListUiState())
    val uiState: StateFlow<ETicketListUiState> = _uiState.asStateFlow()

    /** Dipanggil setiap tab E-Ticket tampil; daftar lama tetap terlihat sampai berkas selesai dibaca. */
    fun refresh() {
        viewModelScope.launch { reloadList() }
    }

    /** Coba Lagi. */
    fun load() {
        _uiState.update { it.copy(tickets = LoadState.Loading) }
        refresh()
    }

    fun delete(kodeETicket: String) {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            val message = when (val result = eTicketRepository.delete(kodeETicket)) {
                is Resource.Success -> result.data
                is Resource.Error -> result.message
            }
            reloadList()
            _uiState.update { it.copy(isDeleting = false, message = message) }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    private suspend fun reloadList() {
        val tickets = eTicketRepository.getAll().toLoadState()
        _uiState.update { it.copy(tickets = tickets) }
    }
}
