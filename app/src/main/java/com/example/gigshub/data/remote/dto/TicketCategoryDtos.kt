package com.example.gigshub.data.remote.dto

import com.example.gigshub.core.common.ApiDateTime
import com.example.gigshub.domain.model.TicketCategoryForm
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Body POST /api/events/{id}/ticket-categories dan PUT /api/ticket-categories/{id}. */
@Serializable
data class TicketCategoryRequest(
    @SerialName("nama_kategori") val namaKategori: String,
    val harga: Long,
    val kuota: Int,
    @SerialName("maks_per_pesanan") val maksPerPesanan: Int,
    @SerialName("mulai_jual") val mulaiJual: String,
    @SerialName("akhir_jual") val akhirJual: String,
    /** Deskripsi kosong dikirim "" (bukan null) agar deskripsi lama terhapus saat Ubah; Laravel mengubahnya menjadi null. */
    val deskripsi: String,
    @SerialName("is_active") val isActive: Boolean,
)

fun TicketCategoryForm.toRequest(): TicketCategoryRequest = TicketCategoryRequest(
    namaKategori = namaKategori.trim(),
    harga = harga,
    kuota = kuota,
    maksPerPesanan = maksPerPesanan,
    mulaiJual = ApiDateTime.format(mulaiJual),
    akhirJual = ApiDateTime.format(akhirJual),
    deskripsi = deskripsi?.trim().orEmpty(),
    isActive = isActive,
)
