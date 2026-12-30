package com.example.gigshub.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.repository.EventRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Isi Beranda: [banners] tampil sebagai iklan bergeser, [others] sebagai daftar di bawahnya. */
data class HomeEvents(val banners: List<Event>, val others: List<Event>)

/**
 * Beranda User: iklan festival yang tersedia. Sumbernya katalog, yaitu event PUBLISHED yang belum selesai,
 * diurutkan dari yang paling dekat.
 */
class UserHomeViewModel(private val eventRepository: EventRepository) : ViewModel() {

    private val _events = MutableStateFlow<LoadState<HomeEvents>>(LoadState.Loading)
    val events: StateFlow<LoadState<HomeEvents>> = _events.asStateFlow()

    private var job: Job? = null

    /** Dipanggil setiap Beranda tampil dan dari Coba Lagi; iklan lama tetap tampil bila muat ulang gagal. */
    fun refresh() {
        job?.cancel()
        if (_events.value is LoadState.Error) _events.value = LoadState.Loading
        job = viewModelScope.launch {
            when (val result = eventRepository.getCatalog()) {
                is Resource.Success -> _events.value = LoadState.Ready(
                    HomeEvents(
                        banners = result.data.items.take(MAX_BANNERS),
                        others = result.data.items.drop(MAX_BANNERS),
                    ),
                )
                is Resource.Error ->
                    if (_events.value !is LoadState.Ready) _events.value = LoadState.Error(result.message)
            }
        }
    }

    companion object {
        const val MAX_BANNERS = 3
    }
}
