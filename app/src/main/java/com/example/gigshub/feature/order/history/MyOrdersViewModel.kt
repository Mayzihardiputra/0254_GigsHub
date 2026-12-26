package com.example.gigshub.feature.order.history

import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.ui.list.PagedListUiState
import com.example.gigshub.core.ui.list.PagedListViewModel
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.domain.repository.OrderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Filter Pesanan Saya berupa status pesanan; null berarti semua status. */
typealias MyOrdersUiState = PagedListUiState<Order, OrderStatus?>

/** Pesanan Saya (User): riwayat dengan pencarian kode order/judul event, filter status, dan hapus riwayat (FR-34, FR-38, FR-39). */
class MyOrdersViewModel(
    private val orderRepository: OrderRepository,
) : PagedListViewModel<Order, OrderStatus?>(
    defaultFilter = null,
    itemId = { it.idOrder },
    fetchPage = { query, status, page -> orderRepository.getMyOrders(query, status, page) },
) {

    private val _message = MutableStateFlow<String?>(null)
    /** Pesan hasil hapus, sekali tampil (Snackbar). */
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _deletingId = MutableStateFlow<Long?>(null)
    /** Pesanan yang sedang dihapus; tombol hapus lain dinonaktifkan sementara. */
    val deletingId: StateFlow<Long?> = _deletingId.asStateFlow()

    fun onStatusFilterChange(status: OrderStatus?) = onFilterChange(status)

    fun deleteFromHistory(idOrder: Long) {
        if (_deletingId.value != null) return
        _deletingId.value = idOrder
        viewModelScope.launch {
            _message.value = when (val result = orderRepository.deleteOrder(idOrder)) {
                is Resource.Success -> result.data
                is Resource.Error -> result.message
            }
            // Juga saat gagal: status pesanan di server bisa berbeda dari yang tampil.
            refresh()
            _deletingId.value = null
        }
    }

    fun onMessageShown() {
        _message.value = null
    }
}
