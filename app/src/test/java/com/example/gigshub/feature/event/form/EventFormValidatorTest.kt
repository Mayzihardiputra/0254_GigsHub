package com.example.gigshub.feature.event.form

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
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
        assertTrue(EventFormValidator.validate(valid, now, isEdit = false).isEmpty())
        assertTrue(EventFormValidator.validate(valid.copy(posterUrl = ""), now, isEdit = false).isEmpty())
    }

    @Test
    fun emptyForm_reportsEveryRequiredField() {
        val errors = EventFormValidator.validate(EventFormInput(), now, isEdit = false)

        assertEquals("Judul wajib diisi.", errors[EventField.JUDUL])
        assertEquals("Alamat venue wajib diisi.", errors[EventField.ALAMAT_VENUE])
        assertEquals("Tanggal mulai wajib diisi.", errors[EventField.TANGGAL_MULAI])
        assertEquals("Tanggal selesai wajib diisi.", errors[EventField.TANGGAL_SELESAI])
        assertEquals(8, errors.size)
    }

    @Test
    fun endBeforeStart_isRejected() {
        val errors = EventFormValidator.validate(
            valid.copy(tanggalSelesai = LocalDateTime.of(2027, 1, 10, 17, 0)), now, isEdit = false,
        )
        assertEquals("Tanggal selesai tidak boleh lebih awal dari tanggal mulai.", errors[EventField.TANGGAL_SELESAI])
    }

    @Test
    fun pastStart_isRejectedOnlyForNewEvent() {
        val past = valid.copy(
            tanggalMulai = LocalDateTime.of(2026, 12, 1, 18, 0),
            tanggalSelesai = LocalDateTime.of(2026, 12, 1, 23, 0),
        )
        assertEquals(
            "Tanggal mulai harus setelah waktu sekarang.",
            EventFormValidator.validate(past, now, isEdit = false)[EventField.TANGGAL_MULAI],
        )
        assertTrue(EventFormValidator.validate(past, now, isEdit = true).isEmpty())
    }

    @Test
    fun posterUrl_mustBeHttpUrl_andTextMustFitBackendLimits() {
        val errors = EventFormValidator.validate(
            valid.copy(posterUrl = "img.gigshub.id/poster.jpg", judul = "x".repeat(151)), now, isEdit = false,
        )
        assertEquals("URL poster harus berupa URL yang diawali http:// atau https://.", errors[EventField.POSTER_URL])
        assertEquals("Judul maksimal 150 karakter.", errors[EventField.JUDUL])
    }
}
