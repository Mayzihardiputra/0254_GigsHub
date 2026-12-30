package com.example.gigshub.domain.model

import java.time.LocalDateTime

/** Kategori tiket suatu event, mis. Presale/Regular/VIP (entitas TICKET_CATEGORIES pada SRS). */
data class TicketCategory(
    val idKategoriTiket: Long,
    val idEvent: Long,
    val namaKategori: String,
    val harga: Double,
    val kuota: Int,
    val terjual: Int,
    val sisaKuota: Int,
    val maksPerPesanan: Int,
    val mulaiJual: LocalDateTime,
    val akhirJual: LocalDateTime,
    val deskripsi: String?,
    val isActive: Boolean,
    val statusPenjualan: SalesStatus,
) {
    /** Bagian kuota yang sudah terjual (0..1) untuk progress bar penjualan. */
    val soldFraction: Float get() = if (kuota > 0) (terjual.toFloat() / kuota).coerceIn(0f, 1f) else 0f
}

/** Label status penjualan dari backend; tombol Beli hanya aktif pada [DIJUAL] (FR-31). */
enum class SalesStatus(val label: String) {
    BELUM_DIJUAL("Belum Dijual"),
    DIJUAL("Dijual"),
    HABIS("Habis"),
    DITUTUP("Ditutup");

    val canBuy: Boolean get() = this == DIJUAL

    companion object {
        /** Nilai tidak dikenal dianggap DITUTUP supaya tombol Beli tidak aktif secara keliru. */
        fun from(value: String?): SalesStatus = entries.firstOrNull { it.name == value } ?: DITUTUP
    }
}

/** Data formulir Tambah/Ubah Kategori Tiket yang dikirim ke backend (FR-25, FR-28). */
data class TicketCategoryForm(
    val namaKategori: String,
    val harga: Long,
    val kuota: Int,
    val maksPerPesanan: Int,
    val mulaiJual: LocalDateTime,
    val akhirJual: LocalDateTime,
    val deskripsi: String?,
    val isActive: Boolean,
)
