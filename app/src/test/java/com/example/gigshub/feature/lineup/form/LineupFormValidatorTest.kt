package com.example.gigshub.feature.lineup.form

import com.example.gigshub.domain.model.Lineup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class LineupFormValidatorTest {

    private val eventMulai = LocalDateTime.of(2027, 1, 8, 18, 0)
    private val eventSelesai = LocalDateTime.of(2027, 1, 8, 23, 0)
    private val seringai = Lineup(
        idLineup = 3, idEvent = 1, namaArtis = "Seringai", genre = "Metal", panggung = "Main Stage",
        waktuMulai = eventMulai.withHour(21), waktuSelesai = eventMulai.withHour(22), urutanTampil = 3, deskripsi = null,
    )
    private val context = LineupScheduleContext(eventMulai, eventSelesai, listOf(seringai))

    private fun valid(
        mulai: LocalDateTime = eventMulai.withHour(19),
        selesai: LocalDateTime = eventMulai.withHour(20),
        panggung: String = "Main Stage",
    ) = LineupFormInput(
        namaArtis = "Burgerkill", genre = "Metal", panggung = panggung,
        waktuMulai = mulai, waktuSelesai = selesai, urutanTampil = "2",
    )

    @Test
    fun validInput_hasNoErrors() {
        assertTrue(LineupFormValidator.validate(valid(), context).isEmpty())
    }

    @Test
    fun emptyForm_reportsEveryRequiredField() {
        val errors = LineupFormValidator.validate(LineupFormInput(), context)

        assertEquals("Nama artis wajib diisi.", errors[LineupField.NAMA_ARTIS])
        assertEquals("Panggung wajib diisi.", errors[LineupField.PANGGUNG])
        assertEquals("Waktu mulai wajib diisi.", errors[LineupField.WAKTU_MULAI])
        assertEquals("Urutan tampil wajib diisi.", errors[LineupField.URUTAN_TAMPIL])
        assertEquals(6, errors.size)
    }

    @Test
    fun endMustBeAfterStart_andOrderBetween1And999() {
        val errors = LineupFormValidator.validate(
            valid(selesai = eventMulai.withHour(19)).copy(urutanTampil = "0"),
            context,
        )

        assertEquals("Waktu selesai harus lebih besar dari waktu mulai.", errors[LineupField.WAKTU_SELESAI])
        assertEquals("Urutan tampil minimal 1.", errors[LineupField.URUTAN_TAMPIL])
    }

    @Test
    fun timeOutsideEventSchedule_isRejectedWithBackendMessage() {
        val errors = LineupFormValidator.validate(valid(mulai = eventMulai.minusHours(1)), context)

        assertEquals(
            "Waktu tampil harus berada dalam jadwal event (08-01-2027 18:00 s.d. 08-01-2027 23:00).",
            errors[LineupField.WAKTU_MULAI],
        )
    }

    @Test
    fun overlapOnSameStage_isRejected_butOtherStageIsAllowed() {
        val overlap = valid(mulai = eventMulai.withHour(21).withMinute(30), selesai = eventMulai.withHour(22).withMinute(30))

        assertEquals(
            "Jadwal bentrok dengan Seringai di panggung Main Stage (21:00–22:00).",
            LineupFormValidator.validate(overlap.copy(panggung = "main stage "), context)[LineupField.WAKTU_MULAI],
        )
        assertTrue(LineupFormValidator.validate(overlap.copy(panggung = "Second Stage"), context).isEmpty())
    }

    @Test
    fun touchingSlots_doNotOverlap() {
        // 20:00–21:00 tepat sebelum Seringai (21:00) tidak dianggap bentrok, sama seperti backend.
        val input = valid(mulai = eventMulai.withHour(20), selesai = eventMulai.withHour(21))
        assertTrue(LineupFormValidator.validate(input, context).isEmpty())
    }
}
