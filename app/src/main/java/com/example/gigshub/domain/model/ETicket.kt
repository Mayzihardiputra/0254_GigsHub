package com.example.gigshub.domain.model

import java.time.LocalDateTime

/** E-Ticket yang disimpan sebagai berkas di perangkat; isinya cukup untuk masuk venue tanpa internet (FR-48, FR-49). */
data class ETicket(
    val kodeETicket: String,
    val kodeOrder: String,
    val namaPemesan: String,
    val namaKategori: String,
    val jumlahTiket: Int,
    val judulEvent: String,
    val namaVenue: String,
    val kota: String,
    val alamatVenue: String,
    val tanggalMulai: LocalDateTime,
    val tanggalSelesai: LocalDateTime,
    val disimpanPada: LocalDateTime,
) {
    /** Data wajib sebelum disimpan dan setelah dibaca (FR-50). */
    val isComplete: Boolean
        get() = kodeETicket.isNotBlank() && kodeOrder.isNotBlank() && namaKategori.isNotBlank() &&
            judulEvent.isNotBlank() && namaVenue.isNotBlank() && jumlahTiket > 0
}

/** Satu berkas E-Ticket di perangkat; [ticket] null bila berkasnya rusak (tetap bisa dihapus). */
data class SavedETicket(
    val kodeETicket: String,
    val ticket: ETicket?,
)
