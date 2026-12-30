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

/** Pilihan filter panggung (FR-24), sesuai urutan rundown; beda huruf besar/kecil dianggap panggung yang sama. */
fun List<Lineup>.stages(): List<String> = map { it.panggung }.distinctBy { it.lowercase() }

/** Lineup pada [stage]; null berarti semua panggung. */
fun List<Lineup>.onStage(stage: String?): List<Lineup> =
    if (stage == null) this else filter { it.panggung.equals(stage, ignoreCase = true) }

/** Lineup yang nama artis atau genrenya memuat [query]; kata kunci kosong berarti semua. */
fun List<Lineup>.matching(query: String): List<Lineup> {
    val keyword = query.trim()
    return filter { it.namaArtis.contains(keyword, ignoreCase = true) || it.genre.contains(keyword, ignoreCase = true) }
}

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
