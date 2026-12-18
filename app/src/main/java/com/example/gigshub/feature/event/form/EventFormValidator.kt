package com.example.gigshub.feature.event.form

import java.time.LocalDateTime

/** Kolom formulir event; [apiKey] = nama field pada error validasi backend (HTTP 422). */
enum class EventField(val apiKey: String) {
    JUDUL("judul"),
    DESKRIPSI("deskripsi"),
    GENRE("genre"),
    NAMA_VENUE("nama_venue"),
    KOTA("kota"),
    ALAMAT_VENUE("alamat_venue"),
    TANGGAL_MULAI("tanggal_mulai"),
    TANGGAL_SELESAI("tanggal_selesai"),
    POSTER_URL("poster_url"),
    STATUS("status");

    companion object {
        fun fromApiKey(key: String): EventField? = entries.firstOrNull { it.apiKey == key }
    }
}

/** Isi formulir yang divalidasi; terpisah dari UiState agar mudah diuji. */
data class EventFormInput(
    val judul: String = "",
    val deskripsi: String = "",
    val genre: String = "",
    val namaVenue: String = "",
    val kota: String = "",
    val alamatVenue: String = "",
    val tanggalMulai: LocalDateTime? = null,
    val tanggalSelesai: LocalDateTime? = null,
    val posterUrl: String = "",
)

/**
 * Validasi formulir event di sisi aplikasi (FR-12, NFR-08).
 * Aturan dan pesannya sama dengan EventRequest di backend, sehingga hasil validasi konsisten.
 */
object EventFormValidator {

    fun validate(input: EventFormInput, now: LocalDateTime, isEdit: Boolean): Map<EventField, String> = buildMap {
        required(EventField.JUDUL, "Judul", input.judul, 150)
        required(EventField.DESKRIPSI, "Deskripsi", input.deskripsi, 5000)
        required(EventField.GENRE, "Genre", input.genre, 50)
        required(EventField.NAMA_VENUE, "Nama venue", input.namaVenue, 150)
        required(EventField.KOTA, "Kota", input.kota, 100)
        required(EventField.ALAMAT_VENUE, "Alamat venue", input.alamatVenue, 255)

        val mulai = input.tanggalMulai
        val selesai = input.tanggalSelesai
        when {
            mulai == null -> put(EventField.TANGGAL_MULAI, "Tanggal mulai wajib diisi.")
            // Event baru harus di masa depan; saat mengubah, tanggal lama boleh dipertahankan.
            !isEdit && !mulai.isAfter(now) -> put(EventField.TANGGAL_MULAI, "Tanggal mulai harus setelah waktu sekarang.")
        }
        when {
            selesai == null -> put(EventField.TANGGAL_SELESAI, "Tanggal selesai wajib diisi.")
            mulai != null && selesai.isBefore(mulai) ->
                put(EventField.TANGGAL_SELESAI, "Tanggal selesai tidak boleh lebih awal dari tanggal mulai.")
        }

        val poster = input.posterUrl.trim()
        when {
            poster.isEmpty() -> Unit // opsional
            poster.length > 255 -> put(EventField.POSTER_URL, "URL poster maksimal 255 karakter.")
            !URL_REGEX.matches(poster) ->
                put(EventField.POSTER_URL, "URL poster harus berupa URL yang diawali http:// atau https://.")
        }
    }

    private fun MutableMap<EventField, String>.required(field: EventField, label: String, value: String, max: Int) {
        val text = value.trim()
        when {
            text.isEmpty() -> put(field, "$label wajib diisi.")
            text.length > max -> put(field, "$label maksimal $max karakter.")
        }
    }

    private val URL_REGEX = Regex("^https?://[^\\s/$.?#].[^\\s]*$", RegexOption.IGNORE_CASE)
}
