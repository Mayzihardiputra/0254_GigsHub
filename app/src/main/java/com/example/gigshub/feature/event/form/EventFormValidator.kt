package com.example.gigshub.feature.event.form

import com.example.gigshub.core.common.SymbolFilter
import java.time.LocalDate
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

/** Jadwal event yang tersimpan di server (mode ubah). */
data class EventSchedule(val mulai: LocalDateTime, val selesai: LocalDateTime)

/**
 * Validasi formulir event di sisi aplikasi (FR-12, NFR-08).
 * Aturan dan pesannya sama dengan EventRequest di backend, sehingga hasil validasi konsisten.
 */
object EventFormValidator {

    /** Batas jadwal: event paling jauh 2 tahun dari hari ini dan berlangsung paling lama 14 hari. */
    const val MAX_YEARS_AHEAD = 2L
    const val MAX_DURATION_DAYS = 14L

    /** Kolom "Informasi Event" dan "Lokasi" beserta labelnya; tidak boleh memakai simbol. URL poster dikecualikan. */
    private val symbolFreeFields = mapOf(
        EventField.JUDUL to "Judul",
        EventField.DESKRIPSI to "Deskripsi",
        EventField.GENRE to "Genre",
        EventField.NAMA_VENUE to "Nama venue",
        EventField.KOTA to "Kota",
        EventField.ALAMAT_VENUE to "Alamat venue",
    )

    /** [saved] = jadwal yang tersimpan saat mengubah event; null untuk event baru. */
    fun validate(input: EventFormInput, now: LocalDateTime, saved: EventSchedule? = null): Map<EventField, String> = buildMap {
        required(EventField.JUDUL, "Judul", input.judul, 150)
        required(EventField.DESKRIPSI, "Deskripsi", input.deskripsi, 5000)
        required(EventField.GENRE, "Genre", input.genre, 50)
        required(EventField.NAMA_VENUE, "Nama venue", input.namaVenue, 150)
        required(EventField.KOTA, "Kota", input.kota, 100)
        required(EventField.ALAMAT_VENUE, "Alamat venue", input.alamatVenue, 255)
        listOf(
            EventField.JUDUL to input.judul,
            EventField.DESKRIPSI to input.deskripsi,
            EventField.GENRE to input.genre,
            EventField.NAMA_VENUE to input.namaVenue,
            EventField.KOTA to input.kota,
            EventField.ALAMAT_VENUE to input.alamatVenue,
        ).forEach { (field, value) -> symbolError(field, value)?.let { putIfAbsent(field, it) } }

        val mulai = input.tanggalMulai
        val selesai = input.tanggalSelesai
        if (mulai == null) put(EventField.TANGGAL_MULAI, "Tanggal mulai wajib diisi.")
        if (selesai == null) put(EventField.TANGGAL_SELESAI, "Tanggal selesai wajib diisi.")
        putAll(scheduleErrors(mulai, selesai, now, saved))

        val poster = input.posterUrl.trim()
        when {
            poster.isEmpty() -> Unit // opsional
            poster.length > 255 -> put(EventField.POSTER_URL, "URL poster maksimal 255 karakter.")
            !URL_REGEX.matches(poster) ->
                put(EventField.POSTER_URL, "URL poster harus berupa URL yang diawali http:// atau https://.")
        }
    }

    /** Kolom yang simbolnya dibuang saat diketik. */
    fun isSymbolFree(field: EventField): Boolean = field in symbolFreeFields

    fun symbolError(field: EventField, value: String): String? =
        symbolFreeFields[field]?.let { label -> SymbolFilter.error(label, value) }

    /**
     * Kesalahan jadwal dari tanggal yang sudah dipilih; dipakai saat memilih tanggal dan saat menyimpan.
     * Tanggal yang sama dengan [saved] tetap diterima agar event lama masih bisa diperbarui.
     */
    fun scheduleErrors(
        mulai: LocalDateTime?,
        selesai: LocalDateTime?,
        now: LocalDateTime,
        saved: EventSchedule?,
    ): Map<EventField, String> = buildMap {
        if (mulai == null) return@buildMap
        val startChanged = mulai != saved?.mulai
        when {
            startChanged && !mulai.isAfter(now) ->
                put(EventField.TANGGAL_MULAI, "Tanggal mulai harus setelah waktu sekarang.")
            startChanged && mulai.toLocalDate() > lastStartDate(now.toLocalDate()) ->
                put(EventField.TANGGAL_MULAI, "Tanggal mulai maksimal $MAX_YEARS_AHEAD tahun dari hari ini.")
        }

        if (selesai == null) return@buildMap
        when {
            selesai.isBefore(mulai) ->
                put(EventField.TANGGAL_SELESAI, "Tanggal selesai tidak boleh lebih awal dari tanggal mulai.")
            // Dihitung per hari (bukan per jam) agar sama dengan tanggal yang dapat dipilih pada kalender.
            (startChanged || selesai != saved?.selesai) &&
                selesai.toLocalDate() > mulai.toLocalDate().plusDays(MAX_DURATION_DAYS) ->
                put(EventField.TANGGAL_SELESAI, "Tanggal selesai maksimal $MAX_DURATION_DAYS hari setelah tanggal mulai.")
        }
    }

    /** Tanggal yang dapat dipilih pada kalender tanggal mulai. */
    fun startDates(today: LocalDate): ClosedRange<LocalDate> = today..lastStartDate(today)

    /** Tanggal yang dapat dipilih pada kalender tanggal selesai: dari tanggal mulai sampai batas lama event. */
    fun endDates(mulai: LocalDateTime?, today: LocalDate): ClosedRange<LocalDate> {
        val first = mulai?.toLocalDate() ?: today
        return first..(mulai?.toLocalDate() ?: lastStartDate(today)).plusDays(MAX_DURATION_DAYS)
    }

    private fun lastStartDate(today: LocalDate): LocalDate = today.plusYears(MAX_YEARS_AHEAD)

    private fun MutableMap<EventField, String>.required(field: EventField, label: String, value: String, max: Int) {
        val text = value.trim()
        when {
            text.isEmpty() -> put(field, "$label wajib diisi.")
            text.length > max -> put(field, "$label maksimal $max karakter.")
        }
    }

    private val URL_REGEX = Regex("^https?://[^\\s/$.?#].[^\\s]*$", RegexOption.IGNORE_CASE)
}
