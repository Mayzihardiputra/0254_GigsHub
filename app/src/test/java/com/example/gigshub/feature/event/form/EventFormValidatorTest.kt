package com.example.gigshub.feature.event.form

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class EventFormValidatorTest {

    private val now = LocalDateTime.of(2026, 12, 18, 12, 0)

    private val valid = EventFormInput(
        judul = "Jakarta Rock Night",
        deskripsi = "Konser rock tahunan.",
        genre = "Rock",
        namaVenue = "Istora Senayan",
        kota = "Jakarta",
        alamatVenue = "Jl. Pintu Satu Senayan",
        tanggalMulai = LocalDateTime.of(2027, 1, 10, 18, 0),
        tanggalSelesai = LocalDateTime.of(2027, 1, 10, 23, 0),
        posterUrl = "https://img.gigshub.id/poster/1.jpg",
    )

    @Test
    fun validInput_hasNoErrors() {
        assertTrue(EventFormValidator.validate(valid, now).isEmpty())
        assertTrue(EventFormValidator.validate(valid.copy(posterUrl = ""), now).isEmpty())
    }

    @Test
    fun emptyForm_reportsEveryRequiredField() {
        val errors = EventFormValidator.validate(EventFormInput(), now)

        assertEquals("Judul wajib diisi.", errors[EventField.JUDUL])
        assertEquals("Alamat venue wajib diisi.", errors[EventField.ALAMAT_VENUE])
        assertEquals("Tanggal mulai wajib diisi.", errors[EventField.TANGGAL_MULAI])
        assertEquals("Tanggal selesai wajib diisi.", errors[EventField.TANGGAL_SELESAI])
        assertEquals(8, errors.size)
    }

    @Test
    fun endBeforeStart_isRejected() {
        val errors = EventFormValidator.validate(
            valid.copy(tanggalSelesai = LocalDateTime.of(2027, 1, 10, 17, 0)), now,
        )
        assertEquals("Tanggal selesai tidak boleh lebih awal dari tanggal mulai.", errors[EventField.TANGGAL_SELESAI])
    }

    @Test
    fun pastStart_isRejected_unlessItIsTheSavedSchedule() {
        val past = valid.copy(
            tanggalMulai = LocalDateTime.of(2026, 12, 1, 18, 0),
            tanggalSelesai = LocalDateTime.of(2026, 12, 1, 23, 0),
        )
        assertEquals(
            "Tanggal mulai harus setelah waktu sekarang.",
            EventFormValidator.validate(past, now)[EventField.TANGGAL_MULAI],
        )
        val saved = EventSchedule(past.tanggalMulai!!, past.tanggalSelesai!!)
        assertTrue(EventFormValidator.validate(past, now, saved).isEmpty())

        // Saat mengubah event, tanggal mulai tidak bisa dipindah ke tanggal lampau lain.
        val moved = past.copy(tanggalMulai = LocalDateTime.of(1990, 1, 1, 18, 0))
        assertEquals(
            "Tanggal mulai harus setelah waktu sekarang.",
            EventFormValidator.validate(moved, now, saved)[EventField.TANGGAL_MULAI],
        )
    }

    @Test
    fun startTooFarAhead_isRejected() {
        fun errorFor(mulai: LocalDateTime) = EventFormValidator
            .validate(valid.copy(tanggalMulai = mulai, tanggalSelesai = mulai.plusHours(3)), now)[EventField.TANGGAL_MULAI]

        assertNull(errorFor(LocalDateTime.of(2028, 12, 18, 20, 0)))
        assertEquals("Tanggal mulai maksimal 2 tahun dari hari ini.", errorFor(LocalDateTime.of(2028, 12, 19, 0, 0)))
        assertEquals("Tanggal mulai maksimal 2 tahun dari hari ini.", errorFor(LocalDateTime.of(2599, 1, 1, 18, 0)))
    }

    @Test
    fun endTooLongAfterStart_isRejected() {
        fun errorFor(selesai: LocalDateTime) =
            EventFormValidator.validate(valid.copy(tanggalSelesai = selesai), now)[EventField.TANGGAL_SELESAI]

        assertNull(errorFor(LocalDateTime.of(2027, 1, 24, 23, 59)))
        assertEquals("Tanggal selesai maksimal 14 hari setelah tanggal mulai.", errorFor(LocalDateTime.of(2027, 1, 25, 0, 0)))
        assertEquals("Tanggal selesai maksimal 14 hari setelah tanggal mulai.", errorFor(LocalDateTime.of(2599, 1, 1, 0, 0)))
    }

    @Test
    fun calendarOnlyOffersAllowedDates() {
        val today = now.toLocalDate()
        assertEquals(today..LocalDate.of(2028, 12, 18), EventFormValidator.startDates(today))
        assertEquals(
            LocalDate.of(2027, 1, 10)..LocalDate.of(2027, 1, 24),
            EventFormValidator.endDates(valid.tanggalMulai, today),
        )
        assertEquals(today..LocalDate.of(2029, 1, 1), EventFormValidator.endDates(null, today))
    }

    @Test
    fun informationAndLocation_rejectSymbolsButAcceptNumbers() {
        "!@#\$%^&*()".forEach { symbol ->
            val errors = EventFormValidator.validate(
                valid.copy(
                    judul = "Rock${symbol}Night", deskripsi = "Seru$symbol", genre = "${symbol}Rock",
                    namaVenue = "Istora$symbol", kota = "Jakarta$symbol", alamatVenue = "Jl. Satu $symbol",
                ),
                now,
            )
            assertEquals("Judul tidak boleh memakai simbol !@#\$%^&*().", errors[EventField.JUDUL])
            assertEquals("Nama venue tidak boleh memakai simbol !@#\$%^&*().", errors[EventField.NAMA_VENUE])
            assertEquals(
                setOf(
                    EventField.JUDUL, EventField.DESKRIPSI, EventField.GENRE,
                    EventField.NAMA_VENUE, EventField.KOTA, EventField.ALAMAT_VENUE,
                ),
                errors.keys,
            )
        }
        val numbers = valid.copy(
            judul = "Rock Night 2027: Hari ke-2", genre = "Pop 90-an",
            namaVenue = "Hall 3", alamatVenue = "Jl. Tamansari No. 73, RT 01/RW 02",
        )
        assertTrue(EventFormValidator.validate(numbers, now).isEmpty())
    }

    @Test
    fun posterUrl_mustBeHttpUrl_andTextMustFitBackendLimits() {
        val errors = EventFormValidator.validate(
            valid.copy(posterUrl = "img.gigshub.id/poster.jpg", judul = "x".repeat(151)), now,
        )
        assertEquals("URL poster harus berupa URL yang diawali http:// atau https://.", errors[EventField.POSTER_URL])
        assertEquals("Judul maksimal 150 karakter.", errors[EventField.JUDUL])
    }
}
