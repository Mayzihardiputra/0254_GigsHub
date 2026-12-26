package com.example.gigshub.data.remote.dto

import com.example.gigshub.core.common.ApiDateTime
import com.example.gigshub.domain.model.CheckInStatus
import com.example.gigshub.domain.model.EventOrders
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderEvent
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.domain.model.OrderSummary
import com.example.gigshub.domain.model.OrganizerSummary
import com.example.gigshub.domain.model.PagedResult
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OrderDto(
    @SerialName("id_order") val idOrder: Long,
    @SerialName("kode_order") val kodeOrder: String,
    @SerialName("jumlah_tiket") val jumlahTiket: Int,
    @SerialName("harga_satuan") val hargaSatuan: Double,
    @SerialName("total_harga") val totalHarga: Double,
    @SerialName("status_order") val statusOrder: String,
    @SerialName("batas_pembayaran") val batasPembayaran: String,
    @SerialName("sisa_detik_pembayaran") val sisaDetikPembayaran: Int = 0,
    @SerialName("tanggal_bayar") val tanggalBayar: String? = null,
    @SerialName("kode_eticket") val kodeETicket: String? = null,
    @SerialName("status_checkin") val statusCheckIn: String? = null,
    @SerialName("waktu_checkin") val waktuCheckIn: String? = null,
    @SerialName("tanggal_pesan") val tanggalPesan: String? = null,
    /** Hanya dikirim pada endpoint Organizer. */
    @SerialName("nama_pemesan") val namaPemesan: String? = null,
    @SerialName("kategori_tiket") val kategoriTiket: OrderCategoryDto,
    val event: OrderEventDto,
)

@Serializable
data class OrderCategoryDto(
    @SerialName("id_kategori_tiket") val idKategoriTiket: Long,
    @SerialName("nama_kategori") val namaKategori: String,
)

@Serializable
data class OrderEventDto(
    @SerialName("id_event") val idEvent: Long,
    val judul: String,
    @SerialName("nama_venue") val namaVenue: String,
    val kota: String,
    @SerialName("alamat_venue") val alamatVenue: String = "",
    @SerialName("tanggal_mulai") val tanggalMulai: String,
    @SerialName("tanggal_selesai") val tanggalSelesai: String,
    @SerialName("poster_url") val posterUrl: String? = null,
    val status: String,
)

/** Daftar berhalaman seperti [PagedDto], ditambah "ringkasan" (GET /api/organizer/events/{id}/orders). */
@Serializable
data class EventOrdersDto(
    val items: List<OrderDto> = emptyList(),
    @SerialName("current_page") val currentPage: Int,
    @SerialName("last_page") val lastPage: Int,
    val total: Int,
    val ringkasan: OrderSummaryDto,
)

@Serializable
data class OrderSummaryDto(
    @SerialName("tiket_terjual") val tiketTerjual: Int,
    val pendapatan: Double,
    @SerialName("tiket_checkin") val tiketCheckIn: Int,
)

/** Data GET /api/organizer/summary untuk Dasbor Organizer. */
@Serializable
data class OrganizerSummaryDto(
    @SerialName("jumlah_event") val jumlahEvent: Int,
    @SerialName("tiket_terjual") val tiketTerjual: Int,
    val pendapatan: Double,
    @SerialName("tiket_checkin") val tiketCheckIn: Int,
)

/** Body POST /api/orders (FR-32). */
@Serializable
data class CreateOrderRequest(
    @SerialName("id_kategori_tiket") val idKategoriTiket: Long,
    @SerialName("jumlah_tiket") val jumlahTiket: Int,
)

/** Body PATCH /api/organizer/orders/check-in (FR-40). */
@Serializable
data class CheckInRequest(
    @SerialName("kode_eticket") val kodeETicket: String,
    /** Event yang sedang dibuka, sehingga E-Ticket untuk event lain ditolak. */
    @SerialName("id_event") val idEvent: Long,
)

// ===== Mapper DTO -> model domain =====

fun OrderDto.toDomain(): Order = Order(
    idOrder = idOrder,
    kodeOrder = kodeOrder,
    jumlahTiket = jumlahTiket,
    hargaSatuan = hargaSatuan,
    totalHarga = totalHarga,
    status = OrderStatus.from(statusOrder),
    batasPembayaran = ApiDateTime.parse(batasPembayaran),
    sisaDetikPembayaran = sisaDetikPembayaran,
    tanggalBayar = tanggalBayar?.let(ApiDateTime::parse),
    kodeETicket = kodeETicket,
    statusCheckIn = CheckInStatus.from(statusCheckIn),
    waktuCheckIn = waktuCheckIn?.let(ApiDateTime::parse),
    tanggalPesan = tanggalPesan?.let(ApiDateTime::parse),
    idKategoriTiket = kategoriTiket.idKategoriTiket,
    namaKategori = kategoriTiket.namaKategori,
    event = event.toDomain(),
    namaPemesan = namaPemesan,
)

fun OrderEventDto.toDomain(): OrderEvent = OrderEvent(
    idEvent = idEvent,
    judul = judul,
    namaVenue = namaVenue,
    kota = kota,
    alamatVenue = alamatVenue,
    tanggalMulai = ApiDateTime.parse(tanggalMulai),
    tanggalSelesai = ApiDateTime.parse(tanggalSelesai),
    posterUrl = posterUrl,
    status = EventStatus.from(status),
)

fun OrganizerSummaryDto.toDomain(): OrganizerSummary =
    OrganizerSummary(jumlahEvent, OrderSummary(tiketTerjual, pendapatan, tiketCheckIn))

fun EventOrdersDto.toDomain(): EventOrders = EventOrders(
    page = PagedResult(items.map(OrderDto::toDomain), currentPage, lastPage, total),
    summary = OrderSummary(ringkasan.tiketTerjual, ringkasan.pendapatan, ringkasan.tiketCheckIn),
)
