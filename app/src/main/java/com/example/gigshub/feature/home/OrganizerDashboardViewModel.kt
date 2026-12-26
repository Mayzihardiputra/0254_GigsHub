package com.example.gigshub.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.toLoadState
import com.example.gigshub.domain.model.OrganizerSummary
import com.example.gigshub.domain.repository.OrderRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Ringkasan penjualan pada Dasbor Organizer. */
class OrganizerDashboardViewModel(private val orderRepository: OrderRepository) : ViewModel() {

    private val _summary = MutableStateFlow<LoadState<OrganizerSummary>>(LoadState.Loading)
    val summary: StateFlow<LoadState<OrganizerSummary>> = _summary.asStateFlow()

    private var job: Job? = null

    /** Dipanggil setiap Dasbor tampil dan dari Coba Lagi; angka lama tetap tampil bila muat ulang gagal. */
    fun refresh() {
        job?.cancel()
        if (_summary.value is LoadState.Error) _summary.value = LoadState.Loading
        job = viewModelScope.launch {
            val result = orderRepository.getOrganizerSummary().toLoadState()
            if (result is LoadState.Ready || _summary.value !is LoadState.Ready) _summary.value = result
        }
    }
}
