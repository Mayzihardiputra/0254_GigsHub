package com.example.gigshub.feature.order.checkout

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.TicketCategory
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.domain.repository.OrderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Event dan kategori tiket yang sedang dipesan. */
data class CheckoutItem(val event: Event, val category: TicketCategory) {

    /** Jumlah terbanyak yang bisa dipesan: batas per pesanan atau sisa kuota, mana yang lebih kecil. */
    val maxQuantity: Int
        get() = if (canBuy) minOf(category.maksPerPesanan, category.sisaKuota).coerceAtLeast(0) else 0

    private val canBuy: Boolean
        get() = event.status == EventStatus.PUBLISHED && category.statusPenjualan.canBuy
}

data class CheckoutUiState(
    val item: LoadState<CheckoutItem> = LoadState.Loading,
    val quantity: Int = 1,
    val isSubmitting: Boolean = false,
    /** Pesan galat sekali tampil (Snackbar). */
    val message: String? = null,
    /** Terisi setelah pesanan berhasil dibuat; layar berpindah ke detail pesanan. */
    val createdOrderId: Long? = null,
) {
    private val ready: CheckoutItem? get() = (item as? LoadState.Ready)?.data

    val maxQuantity: Int get() = ready?.maxQuantity ?: 0
    val canDecrease: Boolean get() = !isSubmitting && quantity > 1
    val canIncrease: Boolean get() = !isSubmitting && quantity < maxQuantity
    val canSubmit: Boolean get() = !isSubmitting && createdOrderId == null && quantity in 1..maxQuantity

    /** Perkiraan untuk ditampilkan; total yang berlaku tetap dihitung backend. */
    val totalHarga: Double get() = (ready?.category?.harga ?: 0.0) * quantity
}

/** Checkout: memilih jumlah tiket, melihat total harga, lalu mengirim pesanan (FR-32). */
class CheckoutViewModel(
    savedStateHandle: SavedStateHandle,
    private val eventRepository: EventRepository,
    private val orderRepository: OrderRepository,
) : ViewModel() {

    private val idEvent: Long = checkNotNull(savedStateHandle.get<Long>(ARG_ID_EVENT)) {
        "Argumen $ARG_ID_EVENT wajib ada pada rute checkout."
    }
    private val idKategoriTiket: Long = checkNotNull(savedStateHandle.get<Long>(ARG_ID_KATEGORI)) {
        "Argumen $ARG_ID_KATEGORI wajib ada pada rute checkout."
    }

    private val _uiState = MutableStateFlow(CheckoutUiState())
    val uiState: StateFlow<CheckoutUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(item = LoadState.Loading) }
        viewModelScope.launch { showItem(fetchItem()) }
    }

    fun increase() = _uiState.update { if (it.canIncrease) it.copy(quantity = it.quantity + 1) else it }

    fun decrease() = _uiState.update { if (it.canDecrease) it.copy(quantity = it.quantity - 1) else it }

    fun submit() {
        val state = _uiState.value
        if (!state.canSubmit) return
        _uiState.update { it.copy(isSubmitting = true, message = null) }

        viewModelScope.launch {
            when (val result = orderRepository.createOrder(idKategoriTiket, state.quantity)) {
                is Resource.Success ->
                    _uiState.update { it.copy(isSubmitting = false, createdOrderId = result.data.idOrder) }

                is Resource.Error -> {
                    // Kuota atau status penjualan berubah sejak layar dibuka: ambil sisa tiket terbaru.
                    if (result.code in STALE_DATA_CODES) {
                        val latest = fetchItem()
                        if (latest is LoadState.Ready) showItem(latest)
                    }
                    val message = result.fieldErrors.values.firstOrNull() ?: result.message
                    _uiState.update { it.copy(isSubmitting = false, message = message) }
                }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    private suspend fun fetchItem(): LoadState<CheckoutItem> =
        when (val result = eventRepository.getEvent(idEvent)) {
            is Resource.Error -> LoadState.Error(result.message)
            is Resource.Success -> {
                val category = result.data.ticketCategories.firstOrNull { it.idKategoriTiket == idKategoriTiket }
                if (category == null) {
                    LoadState.Error("Kategori tiket ini sudah tidak tersedia.")
                } else {
                    LoadState.Ready(CheckoutItem(result.data, category))
                }
            }
        }

    /** Jumlah yang sudah dipilih dipertahankan selama masih dalam batas terbaru. */
    private fun showItem(item: LoadState<CheckoutItem>) = _uiState.update {
        val max = (item as? LoadState.Ready)?.data?.maxQuantity ?: it.quantity
        it.copy(item = item, quantity = it.quantity.coerceIn(1, max.coerceAtLeast(1)))
    }

    companion object {
        /** Sama dengan nama properti pada Route.Checkout. */
        const val ARG_ID_EVENT = "idEvent"
        const val ARG_ID_KATEGORI = "idKategoriTiket"

        private val STALE_DATA_CODES = setOf(404, 409, 422)
    }
}
