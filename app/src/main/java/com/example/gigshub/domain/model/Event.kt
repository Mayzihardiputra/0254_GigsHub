package com.example.gigshub.domain.model

import java.time.LocalDateTime

/**
 * Event konser (entitas EVENTS pada SRS).
 *
 * Pada daftar event, [lineups] dan [ticketCategories] kosong; keduanya hanya terisi pada detail event (FR-14).
 */
data class Event(
    val idEvent: Long,
    val idOrganizer: Long,
    val judul: String,
    val deskripsi: String,
    val genre: String,
    val namaVenue: String,
    val kota: String,
    val alamatVenue: String,
    val tanggalMulai: LocalDateTime,
    val tanggalSelesai: LocalDateTime,
    val posterUrl: String?,
    val status: EventStatus,
    /** Harga tiket termurah dari kategori aktif; null bila belum ada kategori tiket. */
    val hargaMulai: Double?,
    /** Rata-rata rating ulasan (1 desimal); null bila belum ada ulasan. */
    val ratingRataRata: Double?,
    val jumlahUlasan: Int,
    val namaOrganizer: String? = null,
    val lineups: List<Lineup> = emptyList(),
    val ticketCategories: List<TicketCategory> = emptyList(),
)

/** Data formulir Tambah/Ubah Event yang dikirim ke backend (FR-11, FR-15). */
data class EventForm(
    val judul: String,
    val deskripsi: String,
    val genre: String,
    val namaVenue: String,
    val kota: String,
    val alamatVenue: String,
    val tanggalMulai: LocalDateTime,
    val tanggalSelesai: LocalDateTime,
    val posterUrl: String?,
    val status: EventStatus,
)
