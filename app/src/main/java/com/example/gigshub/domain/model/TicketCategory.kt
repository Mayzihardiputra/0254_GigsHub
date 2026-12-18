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
)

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
