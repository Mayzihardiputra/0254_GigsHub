package com.example.gigshub.feature.ticket.form

import com.example.gigshub.core.common.SymbolFilter
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Kolom formulir kategori tiket; [apiKey] = nama field pada error validasi backend (HTTP 422). */
enum class TicketCategoryField(val apiKey: String) {
    NAMA_KATEGORI("nama_kategori"),
    HARGA("harga"),
    KUOTA("kuota"),
    MAKS_PER_PESANAN("maks_per_pesanan"),
    MULAI_JUAL("mulai_jual"),
    AKHIR_JUAL("akhir_jual"),
    DESKRIPSI("deskripsi");

    companion object {
        fun fromApiKey(key: String): TicketCategoryField? = entries.firstOrNull { it.apiKey == key }
    }
}

/** Isi formulir kategori tiket; angka berupa teks karena diketik pada kolom angka. */
data class TicketCategoryFormInput(
    val namaKategori: String = "",
    val harga: String = "",
    val kuota: String = "",
    val maksPerPesanan: String = "5",
    val mulaiJual: LocalDateTime? = null,
    val akhirJual: LocalDateTime? = null,
    val deskripsi: String = "",
    val isActive: Boolean = true,
)

/** Data tersimpan yang dibutuhkan aturan bisnis FR-26 dan FR-28. */
data class TicketCategoryRules(
    val eventMulai: LocalDateTime,
    /** Nama kategori lain pada event yang sama (untuk aturan nama unik). */
    val otherNames: List<String>,
    /** Jumlah tiket terjual pada kategori yang diubah; 0 saat menambah. */
    val terjual: Int = 0,
    /** Mulai penjualan yang tersimpan di server; null saat menambah. */
    val savedMulaiJual: LocalDateTime? = null,
)

/**
 * Validasi formulir kategori tiket di sisi aplikasi (FR-26, FR-28, NFR-08).
 * Aturan dan pesannya sama dengan TicketCategoryRequest di backend. Aturan "harga tidak dapat diubah
 * bila sudah ada pesanan" hanya diperiksa backend karena aplikasi tidak mengetahui pesanan yang belum dibayar.
 */
object TicketCategoryFormValidator {

    const val MAX_HARGA = 9_999_999_999L
    private val BACKEND_DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")

    /** Nama dan deskripsi kategori tidak boleh memakai simbol; kolom lain tidak diperiksa. */
    fun symbolError(field: TicketCategoryField, value: String): String? = when (field) {
        TicketCategoryField.NAMA_KATEGORI -> SymbolFilter.error("Nama kategori", value)
        TicketCategoryField.DESKRIPSI -> SymbolFilter.error("Deskripsi", value)
        else -> null
    }

    /** Tanggal yang dapat dipilih pada kalender mulai penjualan: dari hari ini sampai hari event dimulai. */
    fun salesStartDates(eventMulai: LocalDateTime, today: LocalDate): ClosedRange<LocalDate> =
        today..maxOf(today, eventMulai.toLocalDate())

    fun validate(
        input: TicketCategoryFormInput,
        rules: TicketCategoryRules,
        today: LocalDate,
    ): Map<TicketCategoryField, String> = buildMap {
        val nama = input.namaKategori.trim()
        val simbolNama = symbolError(TicketCategoryField.NAMA_KATEGORI, nama)
        when {
            nama.isEmpty() -> put(TicketCategoryField.NAMA_KATEGORI, "Nama kategori wajib diisi.")
            nama.length > 50 -> put(TicketCategoryField.NAMA_KATEGORI, "Nama kategori maksimal 50 karakter.")
            simbolNama != null -> put(TicketCategoryField.NAMA_KATEGORI, simbolNama)
            rules.otherNames.any { it.trim().equals(nama, ignoreCase = true) } ->
                put(TicketCategoryField.NAMA_KATEGORI, "Nama kategori sudah dipakai pada event ini.")
        }

        val harga = input.harga.trim()
        val hargaAngka = harga.toLongOrNull()
        when {
            harga.isEmpty() -> put(TicketCategoryField.HARGA, "Harga wajib diisi.")
            hargaAngka == null -> put(TicketCategoryField.HARGA, "Harga harus berupa angka.")
            hargaAngka < 0 -> put(TicketCategoryField.HARGA, "Harga tidak boleh negatif.")
            hargaAngka > MAX_HARGA -> put(TicketCategoryField.HARGA, "Harga terlalu besar.")
        }

        val kuota = input.kuota.trim()
        val kuotaAngka = kuota.toIntOrNull()
        when {
            kuota.isEmpty() -> put(TicketCategoryField.KUOTA, "Kuota wajib diisi.")
            kuotaAngka == null -> put(TicketCategoryField.KUOTA, "Kuota harus berupa angka bulat.")
            kuotaAngka < 1 -> put(TicketCategoryField.KUOTA, "Kuota minimal 1 tiket.")
            kuotaAngka > 1_000_000 -> put(TicketCategoryField.KUOTA, "Kuota maksimal 1000000 tiket.")
            kuotaAngka < rules.terjual ->
                put(TicketCategoryField.KUOTA, "Kuota tidak boleh lebih kecil dari jumlah tiket terjual (${rules.terjual}).")
        }

        val maks = input.maksPerPesanan.trim()
        val maksAngka = maks.toIntOrNull()
        when {
            maks.isEmpty() -> put(TicketCategoryField.MAKS_PER_PESANAN, "Maksimal tiket per pesanan wajib diisi.")
            maksAngka == null || maksAngka !in 1..10 ->
                put(TicketCategoryField.MAKS_PER_PESANAN, "Maksimal tiket per pesanan harus antara 1 dan 10.")
        }

        symbolError(TicketCategoryField.DESKRIPSI, input.deskripsi)?.let { put(TicketCategoryField.DESKRIPSI, it) }
        if (input.deskripsi.trim().length > 1000) put(TicketCategoryField.DESKRIPSI, "Deskripsi maksimal 1000 karakter.")

        val mulai = input.mulaiJual
        val akhir = input.akhirJual
        when {
            mulai == null -> put(TicketCategoryField.MULAI_JUAL, "Mulai penjualan wajib diisi.")
            // Waktu yang tidak diubah tetap diterima agar kategori yang sudah dijual masih bisa diperbarui.
            mulai != rules.savedMulaiJual && mulai.toLocalDate() < today ->
                put(TicketCategoryField.MULAI_JUAL, "Mulai penjualan tidak boleh sebelum hari ini.")
        }
        when {
            akhir == null -> put(TicketCategoryField.AKHIR_JUAL, "Akhir penjualan wajib diisi.")
            mulai != null && !akhir.isAfter(mulai) ->
                put(TicketCategoryField.AKHIR_JUAL, "Akhir penjualan harus setelah mulai penjualan.")
            akhir.isAfter(rules.eventMulai) -> put(
                TicketCategoryField.AKHIR_JUAL,
                "Akhir penjualan tidak boleh melewati tanggal mulai event (${rules.eventMulai.format(BACKEND_DATE)}).",
            )
        }
    }
}
