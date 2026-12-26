package com.example.gigshub.domain.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.CheckInStatus
import com.example.gigshub.domain.model.EventOrders
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.domain.model.OrganizerSummary
import com.example.gigshub.domain.model.PagedResult

/** Kontrak fitur Ticket Order Management (CRUDS); ViewModel hanya mengenal interface ini. */
interface OrderRepository {

    // ===== User =====

    /** Riwayat pesanan User login; [query] mencari kode order atau judul event. */
    suspend fun getMyOrders(
        query: String? = null,
        status: OrderStatus? = null,
        page: Int = 1,
    ): Resource<PagedResult<Order>>

    suspend fun getOrder(idOrder: Long): Resource<Order>

    suspend fun createOrder(idKategoriTiket: Long, jumlahTiket: Int): Resource<Order>

    /** Pembayaran simulasi; hasilnya pesanan LUNAS dengan kode E-Ticket. */
    suspend fun payOrder(idOrder: Long): Resource<Order>

    suspend fun cancelOrder(idOrder: Long): Resource<Order>

    /** Hasil sukses membawa pesan untuk Snackbar. */
    suspend fun deleteOrder(idOrder: Long): Resource<String>

    // ===== Organizer =====

    /** Ringkasan seluruh event milik Organizer login untuk Dasbor. */
    suspend fun getOrganizerSummary(): Resource<OrganizerSummary>

    /** Pesanan suatu event; [query] mencari kode order atau nama pemesan. */
    suspend fun getEventOrders(
        idEvent: Long,
        query: String? = null,
        status: OrderStatus? = null,
        statusCheckIn: CheckInStatus? = null,
        page: Int = 1,
    ): Resource<EventOrders>

    /** Check-in E-Ticket pada pintu masuk event [idEvent]. */
    suspend fun checkIn(idEvent: Long, kodeETicket: String): Resource<Order>
}
