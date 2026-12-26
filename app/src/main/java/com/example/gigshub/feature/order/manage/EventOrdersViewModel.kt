package com.example.gigshub.feature.order.manage

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.mapData
import com.example.gigshub.core.ui.list.PagedListContent
import com.example.gigshub.core.ui.list.PagedListUiState
import com.example.gigshub.core.ui.list.PagedListViewModel
import com.example.gigshub.domain.model.CheckInStatus
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.domain.model.OrderSummary
import com.example.gigshub.domain.repository.OrderRepository
import com.example.gigshub.feature.event.manage.ManageEventDetailViewModel.Companion.ARG_ID_EVENT
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Filter tab Pesanan (FR-41). Status check-in hanya berlaku untuk pesanan LUNAS, jadi status pesanan
 * dan status check-in cukup dipilih lewat satu baris chip.
 */
enum class EventOrderFilter(val label: String, val status: OrderStatus?, val checkIn: CheckInStatus?) {
    LUNAS("Lunas", OrderStatus.LUNAS, null),
    BELUM_CHECKIN("Belum Check-in", null, CheckInStatus.BELUM),
    SUDAH_CHECKIN("Sudah Check-in", null, CheckInStatus.SUDAH),
    MENUNGGU("Menunggu Pembayaran", OrderStatus.MENUNGGU_PEMBAYARAN, null),
    DIBATALKAN("Dibatalkan", OrderStatus.DIBATALKAN, null),
    KEDALUWARSA("Kedaluwarsa", OrderStatus.KEDALUWARSA, null),
}

typealias EventOrdersUiState = PagedListUiState<Order, EventOrderFilter?>

/** Isi dialog Check-in; [checkedIn] berisi pesanan yang baru saja berhasil check-in. */
data class CheckInUiState(
    val kode: String = "",
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val checkedIn: Order? = null,
)

/** Tab Pesanan pada detail event Organizer: daftar, ringkasan, dan check-in (FR-34, FR-40, FR-41). */
class EventOrdersViewModel private constructor(
    private val idEvent: Long,
    private val orderRepository: OrderRepository,
    // Dibuat sebelum induknya: halaman pertama sudah dimuat dari blok init milik PagedListViewModel.
    private val summaryState: MutableStateFlow<OrderSummary?>,
) : PagedListViewModel<Order, EventOrderFilter?>(
    defaultFilter = null,
    itemId = { it.idOrder },
    fetchPage = { query, filter, page ->
        orderRepository.getEventOrders(idEvent, query, filter?.status, filter?.checkIn, page).mapData {
            summaryState.value = it.summary
            it.page
        }
    },
) {
    constructor(savedStateHandle: SavedStateHandle, orderRepository: OrderRepository) : this(
        checkNotNull(savedStateHandle.get<Long>(ARG_ID_EVENT)) { "Argumen $ARG_ID_EVENT wajib ada pada tab Pesanan." },
        orderRepository,
        MutableStateFlow(null),
    )

    /** Ringkasan seluruh pesanan LUNAS; null sampai data pertama diterima. */
    val summary: StateFlow<OrderSummary?> = summaryState.asStateFlow()

    private val _checkIn = MutableStateFlow(CheckInUiState())
    val checkIn: StateFlow<CheckInUiState> = _checkIn.asStateFlow()

    fun onFilterSelected(filter: EventOrderFilter?) = onFilterChange(filter)

    /** Ketikan selama kode sebelumnya masih diperiksa diabaikan. */
    fun onKodeChange(value: String) = _checkIn.update {
        if (it.isSubmitting) it else it.copy(kode = value, error = null)
    }

    /** Setelah berhasil, kolom kode dikosongkan agar bisa langsung melanjutkan ke penonton berikutnya. */
    fun submitCheckIn() {
        val state = _checkIn.value
        if (state.isSubmitting) return
        if (state.kode.isBlank()) {
            _checkIn.value = CheckInUiState(error = "Kode E-Ticket wajib diisi.")
            return
        }

        _checkIn.update { it.copy(isSubmitting = true, error = null, checkedIn = null) }
        viewModelScope.launch {
            when (val result = orderRepository.checkIn(idEvent, state.kode)) {
                is Resource.Success -> {
                    _checkIn.value = CheckInUiState(checkedIn = result.data)
                    // Daftar yang gagal atau masih dimuat diulang dari awal supaya check-in ini pasti terlihat.
                    if (uiState.value.content is PagedListContent.Content) refresh() else reload()
                }
                is Resource.Error -> _checkIn.update { it.copy(isSubmitting = false, error = result.message) }
            }
        }
    }

    /** Dialog dibuka kembali dalam keadaan bersih; diabaikan bila check-in masih diproses. */
    fun resetCheckIn() {
        if (!_checkIn.value.isSubmitting) _checkIn.value = CheckInUiState()
    }
}
