package com.example.gigshub.feature.lineup.form

import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.common.SymbolFilter
import com.example.gigshub.domain.model.Lineup
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Kolom formulir lineup; [apiKey] = nama field pada error validasi backend (HTTP 422). */
enum class LineupField(val apiKey: String) {
    NAMA_ARTIS("nama_artis"),
    GENRE("genre"),
    PANGGUNG("panggung"),
    WAKTU_MULAI("waktu_mulai"),
    WAKTU_SELESAI("waktu_selesai"),
    URUTAN_TAMPIL("urutan_tampil"),
    DESKRIPSI("deskripsi");

    companion object {
        fun fromApiKey(key: String): LineupField? = entries.firstOrNull { it.apiKey == key }
    }
}

/** Isi formulir lineup; urutan tampil berupa teks karena diketik pada kolom angka. */
data class LineupFormInput(
    val namaArtis: String = "",
    val genre: String = "",
    val panggung: String = "",
    val waktuMulai: LocalDateTime? = null,
    val waktuSelesai: LocalDateTime? = null,
    val urutanTampil: String = "",
    val deskripsi: String = "",
)

/** Jadwal event dan lineup lain pada event yang sama, untuk aturan jadwal FR-20. */
data class LineupScheduleContext(
    val eventMulai: LocalDateTime,
    val eventSelesai: LocalDateTime,
    val otherLineups: List<Lineup>,
) {
    /** Tanggal yang dapat dipilih pada kalender: hanya selama event berlangsung. */
    val dates: ClosedRange<LocalDate> get() = eventMulai.toLocalDate()..eventSelesai.toLocalDate()
}

/**
 * Validasi formulir lineup di sisi aplikasi (FR-20, NFR-08).
 * Aturan dan pesannya sama dengan LineupRequest di backend; backend tetap memeriksa ulang
 * karena daftar lineup di aplikasi bisa saja sudah berubah.
 */
object LineupFormValidator {

    private val BACKEND_DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")

    fun validate(input: LineupFormInput, context: LineupScheduleContext): Map<LineupField, String> = buildMap {
        required(LineupField.NAMA_ARTIS, "Nama artis", input.namaArtis, 100)
        required(LineupField.GENRE, "Genre", input.genre, 50)
        required(LineupField.PANGGUNG, "Panggung", input.panggung, 50)

        val urutan = input.urutanTampil.trim()
        val urutanAngka = urutan.toIntOrNull()
        when {
            urutan.isEmpty() -> put(LineupField.URUTAN_TAMPIL, "Urutan tampil wajib diisi.")
            urutanAngka == null -> put(LineupField.URUTAN_TAMPIL, "Urutan tampil harus berupa angka bulat.")
            urutanAngka < 1 -> put(LineupField.URUTAN_TAMPIL, "Urutan tampil minimal 1.")
            urutanAngka > 999 -> put(LineupField.URUTAN_TAMPIL, "Urutan tampil maksimal 999.")
        }

        if (input.deskripsi.trim().length > 2000) put(LineupField.DESKRIPSI, "Deskripsi maksimal 2000 karakter.")
        listOf(
            LineupField.NAMA_ARTIS to input.namaArtis,
            LineupField.GENRE to input.genre,
            LineupField.PANGGUNG to input.panggung,
            LineupField.DESKRIPSI to input.deskripsi,
        ).forEach { (field, value) -> symbolError(field, value)?.let { putIfAbsent(field, it) } }

        val mulai = input.waktuMulai
        val selesai = input.waktuSelesai
        if (mulai == null) put(LineupField.WAKTU_MULAI, "Waktu mulai wajib diisi.")
        if (selesai == null) put(LineupField.WAKTU_SELESAI, "Waktu selesai wajib diisi.")
        val scheduleErrors = scheduleErrors(mulai, selesai, context)
        putAll(scheduleErrors)

        // Sama seperti backend: bentrok dicek setelah waktu dan panggung valid.
        if (mulai == null || selesai == null || scheduleErrors.isNotEmpty() || containsKey(LineupField.PANGGUNG)) return@buildMap

        val panggung = input.panggung.trim()
        context.otherLineups
            .filter { it.panggung.trim().equals(panggung, ignoreCase = true) }
            .filter { it.waktuMulai.isBefore(selesai) && it.waktuSelesai.isAfter(mulai) }
            .minByOrNull { it.waktuMulai }
            ?.let { bentrok ->
                put(
                    LineupField.WAKTU_MULAI,
                    "Jadwal bentrok dengan ${bentrok.namaArtis} di panggung ${bentrok.panggung} " +
                        "(${Formatters.timeRange(bentrok.waktuMulai, bentrok.waktuSelesai)}).",
                )
            }
    }

    /** Kolom teks lineup tidak boleh memakai simbol; waktu dan urutan tampil tidak diperiksa. */
    fun symbolError(field: LineupField, value: String): String? = when (field) {
        LineupField.NAMA_ARTIS -> SymbolFilter.error("Nama artis", value)
        LineupField.GENRE -> SymbolFilter.error("Genre", value)
        LineupField.PANGGUNG -> SymbolFilter.error("Panggung", value)
        LineupField.DESKRIPSI -> SymbolFilter.error("Deskripsi", value)
        else -> null
    }

    /**
     * Kesalahan waktu tampil dari waktu yang sudah dipilih: harus berurutan dan berada dalam jadwal event.
     * Dipakai saat memilih waktu dan saat menyimpan.
     */
    fun scheduleErrors(
        mulai: LocalDateTime?,
        selesai: LocalDateTime?,
        context: LineupScheduleContext,
    ): Map<LineupField, String> = buildMap {
        val eventMulai = context.eventMulai
        val eventSelesai = context.eventSelesai
        when {
            mulai == null -> Unit
            mulai.isBefore(eventMulai) -> put(
                LineupField.WAKTU_MULAI,
                "Waktu mulai tidak boleh lebih awal dari mulainya event (${eventMulai.format(BACKEND_DATE)}).",
            )
            !mulai.isBefore(eventSelesai) -> put(
                LineupField.WAKTU_MULAI,
                "Waktu mulai harus sebelum event berakhir (${eventSelesai.format(BACKEND_DATE)}).",
            )
        }
        when {
            selesai == null -> Unit
            mulai != null && !selesai.isAfter(mulai) ->
                put(LineupField.WAKTU_SELESAI, "Waktu selesai harus lebih besar dari waktu mulai.")
            selesai.isAfter(eventSelesai) -> put(
                LineupField.WAKTU_SELESAI,
                "Waktu selesai tidak boleh melewati akhir event (${eventSelesai.format(BACKEND_DATE)}).",
            )
        }
    }

    private fun MutableMap<LineupField, String>.required(field: LineupField, label: String, value: String, max: Int) {
        val text = value.trim()
        when {
            text.isEmpty() -> put(field, "$label wajib diisi.")
            text.length > max -> put(field, "$label maksimal $max karakter.")
        }
    }
}
