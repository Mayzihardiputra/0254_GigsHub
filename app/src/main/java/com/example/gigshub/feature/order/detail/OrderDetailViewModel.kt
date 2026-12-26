package com.example.gigshub.feature.order.detail

import android.os.SystemClock
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.toLoadState
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.repository.ETicketRepository
import com.example.gigshub.domain.repository.OrderRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Aksi User yang sedang diproses server. */
enum class OrderAction { PAY, CANCEL }

data class OrderDetailUiState(
    val order: LoadState<Order> = LoadState.Loading,
    /** Sisa waktu bayar; 0 bila sudah habis atau pesanan tidak menunggu pembayaran. */
    val remainingSeconds: Int = 0,
    val runningAction: OrderAction? = null,
    /** true bila berkas E-Ticket pesanan ini sudah ada di perangkat. */
    val isTicketSaved: Boolean = false,
    val isSavingTicket: Boolean = false,
    /** Pesan hasil aksi, sekali tampil (Snackbar). */
    val message: String? = null,
) {
    /** Bayar dan Batalkan hanya aktif selama menunggu pembayaran dan waktunya belum habis (FR-35, FR-36). */
    val canAct: Boolean
        get() = runningAction == null && remainingSeconds > 0 &&
            (order as? LoadState.Ready)?.data?.status?.isAwaitingPayment == true
}

/**
 * Detail pesanan User: hitung mundur batas pembayaran, bayar (simulasi), batalkan (FR-34 s.d. FR-37),
 * dan simpan E-Ticket ke perangkat (FR-48).
 *
 * Hitung mundur memakai sisa detik dari server dan [elapsedMillis] (waktu sejak HP menyala),
 * sehingga tetap benar walaupun jam HP keliru atau aplikasi sempat berada di latar belakang.
 */
class OrderDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val orderRepository: OrderRepository,
    private val eTicketRepository: ETicketRepository,
    private val elapsedMillis: () -> Long = SystemClock::elapsedRealtime,
) : ViewModel() {

    private val idOrder: Long = checkNotNull(savedStateHandle.get<Long>(ARG_ID_ORDER)) {
        "Argumen $ARG_ID_ORDER wajib ada pada rute detail pesanan."
    }

    private val _uiState = MutableStateFlow(OrderDetailUiState())
    val uiState: StateFlow<OrderDetailUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null
    private var countdownJob: Job? = null

    init {
        load()
    }

    /** Muat dengan indikator penuh: saat layar dibuka dan tombol Coba Lagi. */
    fun load() {
        _uiState.update { it.copy(order = LoadState.Loading) }
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            when (val result = orderRepository.getOrder(idOrder)) {
                is Resource.Success -> showOrder(result.data)
                is Resource.Error -> _uiState.update { it.copy(order = result.toLoadState()) }
            }
        }
    }

    /** Muat ulang diam-diam, mis. saat kembali ke aplikasi; data lama tetap tampil bila gagal. */
    fun refresh() {
        val state = _uiState.value
        if (state.order !is LoadState.Ready || state.runningAction != null) return
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch { refreshNow() }
    }

    fun pay() = runAction(OrderAction.PAY, "Pembayaran berhasil. E-Ticket sudah terbit.") {
        orderRepository.payOrder(idOrder)
    }

    fun cancel() = runAction(OrderAction.CANCEL, "Pesanan berhasil dibatalkan.") {
        orderRepository.cancelOrder(idOrder)
    }

    /** Berkas lama dengan kode yang sama ditimpa, sehingga perubahan jadwal event ikut tersimpan (FR-52). */
    fun saveTicket() {
        val order = (_uiState.value.order as? LoadState.Ready)?.data ?: return
        if (_uiState.value.isSavingTicket) return
        _uiState.update { it.copy(isSavingTicket = true, message = null) }
        viewModelScope.launch {
            val result = eTicketRepository.save(order)
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(
                        isSavingTicket = false,
                        isTicketSaved = true,
                        message = "E-Ticket tersimpan dan dapat dibuka offline.",
                    )
                    is Resource.Error -> it.copy(isSavingTicket = false, message = result.message)
                }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    private fun runAction(action: OrderAction, successMessage: String, call: suspend () -> Resource<Order>) {
        if (!_uiState.value.canAct) return
        // Muat ulang yang masih berjalan dibatalkan agar data lama tidak menimpa hasil aksi.
        refreshJob?.cancel()
        _uiState.update { it.copy(runningAction = action, message = null) }

        viewModelScope.launch {
            val message = when (val result = call()) {
                is Resource.Success -> {
                    showOrder(result.data)
                    successMessage
                }
                is Resource.Error -> {
                    // Status di server bisa sudah berubah (kedaluwarsa, atau respons sukses hilang di jaringan).
                    refreshNow()
                    result.message
                }
            }
            _uiState.update { it.copy(runningAction = null, message = message) }
        }
    }

    private suspend fun refreshNow() {
        val result = orderRepository.getOrder(idOrder)
        if (result is Resource.Success) showOrder(result.data)
    }

    private suspend fun showOrder(order: Order) {
        val isTicketSaved = order.kodeETicket?.let { eTicketRepository.isSaved(it) } ?: false
        countdownJob?.cancel()
        val waiting = order.status.isAwaitingPayment
        // Minimal 1 detik supaya pesanan yang tepat di batas waktu tidak dimuat ulang terus-menerus.
        val seconds = if (waiting) order.sisaDetikPembayaran.coerceAtLeast(1) else 0
        _uiState.update { it.copy(order = LoadState.Ready(order), remainingSeconds = seconds, isTicketSaved = isTicketSaved) }
        if (waiting) startCountdown(seconds)
    }

    private fun startCountdown(seconds: Int) {
        val deadline = elapsedMillis() + seconds * 1000L
        countdownJob = viewModelScope.launch {
            while (true) {
                val leftMillis = deadline - elapsedMillis()
                // Dibulatkan ke atas: 00:00 baru tampil saat waktunya benar-benar habis.
                val left = ((leftMillis + 999) / 1000).coerceAtLeast(0).toInt()
                _uiState.update { it.copy(remainingSeconds = left) }
                if (left == 0) break
                delay(leftMillis - (left - 1) * 1000L)
            }
            // Waktu habis: ambil status terbaru (server menandainya KEDALUWARSA dan mengembalikan kuota).
            refresh()
        }
    }

    companion object {
        /** Sama dengan nama properti pada Route.OrderDetail. */
        const val ARG_ID_ORDER = "idOrder"
    }
}
