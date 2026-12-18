package com.example.gigshub.domain.model

import java.time.LocalDateTime

/** Penampil pada rundown event (entitas LINEUPS pada SRS). */
data class Lineup(
    val idLineup: Long,
    val idEvent: Long,
    val namaArtis: String,
    val genre: String,
    val panggung: String,
    val waktuMulai: LocalDateTime,
    val waktuSelesai: LocalDateTime,
    val urutanTampil: Int,
    val deskripsi: String?,
)

/** Data formulir Tambah/Ubah Lineup yang dikirim ke backend (FR-19, FR-22). */
data class LineupForm(
    val namaArtis: String,
    val genre: String,
    val panggung: String,
    val waktuMulai: LocalDateTime,
    val waktuSelesai: LocalDateTime,
    val urutanTampil: Int,
    val deskripsi: String?,
)
