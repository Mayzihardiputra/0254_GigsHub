package com.example.gigshub.domain.model

import java.time.LocalDateTime

/** Pesanan tiket (entitas ORDERS pada SRS); menjadi E-Ticket setelah [status] LUNAS. */
data class Order(
    val idOrder: Long,
    val kodeOrder: String,
    val jumlahTiket: Int,
    val hargaSatuan: Double,
    val totalHarga: Double,
    val status: OrderStatus,
    val batasPembayaran: LocalDateTime,
    /** Sisa waktu bayar menurut server saat data diambil, sehingga hitung mundur tidak bergantung pada jam HP. */
    val sisaDetikPembayaran: Int,
    val tanggalBayar: LocalDateTime?,
    val kodeETicket: String?,
    val statusCheckIn: CheckInStatus,
    val waktuCheckIn: LocalDateTime?,
    val tanggalPesan: LocalDateTime?,
    val idKategoriTiket: Long,
    val namaKategori: String,
    val event: OrderEvent,
    /** Hanya terisi pada data untuk Organizer (daftar pesanan event dan hasil check-in). */
    val namaPemesan: String? = null,
)

/** Ringkasan event yang ikut dikirim bersama pesanan. */
data class OrderEvent(
    val idEvent: Long,
    val judul: String,
    val namaVenue: String,
    val kota: String,
    val alamatVenue: String,
    val tanggalMulai: LocalDateTime,
    val tanggalSelesai: LocalDateTime,
    val posterUrl: String?,
    val status: EventStatus,
)

/** Status pesanan; menentukan aksi yang tersedia bagi User (FR-35, FR-36, FR-38). */
enum class OrderStatus(val label: String) {
    MENUNGGU_PEMBAYARAN("Menunggu Pembayaran"),
    LUNAS("Lunas"),
    DIBATALKAN("Dibatalkan"),
    KEDALUWARSA("Kedaluwarsa");

    /** Bayar dan Batalkan hanya tersedia selama pesanan belum dibayar. */
    val isAwaitingPayment: Boolean get() = this == MENUNGGU_PEMBAYARAN

    val canBeRemovedFromHistory: Boolean get() = this == DIBATALKAN || this == KEDALUWARSA

    companion object {
        /** Nilai tidak dikenal menjadi galat mapping, supaya pesanan tidak tampil dengan status yang keliru. */
        fun from(value: String): OrderStatus =
            requireNotNull(entries.firstOrNull { it.name == value }) { "Status pesanan tidak dikenal: $value" }
    }
}

enum class CheckInStatus(val label: String) {
    BELUM("Belum Check-in"),
    SUDAH("Sudah Check-in");

    companion object {
        fun from(value: String?): CheckInStatus = entries.firstOrNull { it.name == value } ?: BELUM
    }
}

/** Ringkasan pesanan LUNAS suatu event; tidak terpengaruh pencarian atau filter (FR-34). */
data class OrderSummary(
    val tiketTerjual: Int,
    val pendapatan: Double,
    val tiketCheckIn: Int,
)

/** Ringkasan seluruh event milik Organizer untuk Dasbor. */
data class OrganizerSummary(
    val jumlahEvent: Int,
    val orders: OrderSummary,
)

/** Satu halaman pesanan event beserta ringkasannya, untuk Organizer. */
data class EventOrders(
    val page: PagedResult<Order>,
    val summary: OrderSummary,
)
