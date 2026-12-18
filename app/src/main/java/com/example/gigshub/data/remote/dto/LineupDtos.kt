package com.example.gigshub.data.remote.dto

import com.example.gigshub.core.common.ApiDateTime
import com.example.gigshub.domain.model.LineupForm
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Body POST /api/events/{id}/lineups dan PUT /api/lineups/{id}. */
@Serializable
data class LineupRequest(
    @SerialName("nama_artis") val namaArtis: String,
    val genre: String,
    val panggung: String,
    @SerialName("waktu_mulai") val waktuMulai: String,
    @SerialName("waktu_selesai") val waktuSelesai: String,
    @SerialName("urutan_tampil") val urutanTampil: Int,
    /** Deskripsi kosong dikirim "" (bukan null) agar deskripsi lama terhapus saat Ubah; Laravel mengubahnya menjadi null. */
    val deskripsi: String,
)

/** Teks dirapikan (trim). */
fun LineupForm.toRequest(): LineupRequest = LineupRequest(
    namaArtis = namaArtis.trim(),
    genre = genre.trim(),
    panggung = panggung.trim(),
    waktuMulai = ApiDateTime.format(waktuMulai),
    waktuSelesai = ApiDateTime.format(waktuSelesai),
    urutanTampil = urutanTampil,
    deskripsi = deskripsi?.trim().orEmpty(),
)
