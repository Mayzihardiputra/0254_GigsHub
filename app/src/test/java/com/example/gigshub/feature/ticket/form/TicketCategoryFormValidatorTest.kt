package com.example.gigshub.feature.ticket.form

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class TicketCategoryFormValidatorTest {

    private val eventMulai = LocalDateTime.of(2027, 1, 8, 18, 0)
    private val rules = TicketCategoryRules(eventMulai, otherNames = listOf("Presale", "VIP"))

    private fun valid() = TicketCategoryFormInput(
        namaKategori = "Regular", harga = "400000", kuota = "1000", maksPerPesanan = "5",
        mulaiJual = eventMulai.minusWeeks(3), akhirJual = eventMulai.minusDays(1),
    )

    private val today: LocalDate = eventMulai.minusWeeks(3).toLocalDate()

    private fun validate(input: TicketCategoryFormInput, rules: TicketCategoryRules) =
        TicketCategoryFormValidator.validate(input, rules, today)

    @Test
    fun validInput_hasNoErrors() {
        assertTrue(validate(valid(), rules).isEmpty())
    }

    @Test
    fun freeTicket_priceZero_isAllowed() {
        assertTrue(validate(valid().copy(harga = "0"), rules).isEmpty())
    }

    @Test
    fun emptyForm_reportsRequiredFields() {
        val errors = validate(TicketCategoryFormInput(maksPerPesanan = ""), rules)

        assertEquals("Nama kategori wajib diisi.", errors[TicketCategoryField.NAMA_KATEGORI])
        assertEquals("Harga wajib diisi.", errors[TicketCategoryField.HARGA])
        assertEquals("Kuota wajib diisi.", errors[TicketCategoryField.KUOTA])
        assertEquals("Maksimal tiket per pesanan wajib diisi.", errors[TicketCategoryField.MAKS_PER_PESANAN])
        assertEquals("Mulai penjualan wajib diisi.", errors[TicketCategoryField.MULAI_JUAL])
        assertEquals("Akhir penjualan wajib diisi.", errors[TicketCategoryField.AKHIR_JUAL])
    }

    @Test
    fun nameMustBeUniqueInEvent_ignoringCase() {
        val errors = validate(valid().copy(namaKategori = " vip "), rules)
        assertEquals("Nama kategori sudah dipakai pada event ini.", errors[TicketCategoryField.NAMA_KATEGORI])
    }

    @Test
    fun quotaAndOrderLimitRanges() {
        val errors = validate(valid().copy(kuota = "0", maksPerPesanan = "11"), rules)

        assertEquals("Kuota minimal 1 tiket.", errors[TicketCategoryField.KUOTA])
        assertEquals("Maksimal tiket per pesanan harus antara 1 dan 10.", errors[TicketCategoryField.MAKS_PER_PESANAN])
    }

    @Test
    fun editing_quotaCannotDropBelowTicketsSold() {
        val errors = validate(valid().copy(kuota = "1"), rules.copy(terjual = 2))
        assertEquals("Kuota tidak boleh lebih kecil dari jumlah tiket terjual (2).", errors[TicketCategoryField.KUOTA])
    }

    @Test
    fun salesPeriod_mustBeOrdered_andEndBeforeEventStarts() {
        val reversed = validate(
            valid().copy(akhirJual = eventMulai.minusWeeks(4)),
            rules,
        )
        assertEquals("Akhir penjualan harus setelah mulai penjualan.", reversed[TicketCategoryField.AKHIR_JUAL])

        val tooLate = validate(valid().copy(akhirJual = eventMulai.plusHours(1)), rules)
        assertEquals(
            "Akhir penjualan tidak boleh melewati tanggal mulai event (08-01-2027 18:00).",
            tooLate[TicketCategoryField.AKHIR_JUAL],
        )

        // Tepat saat event dimulai masih diperbolehkan, sama seperti backend.
        assertTrue(validate(valid().copy(akhirJual = eventMulai), rules).isEmpty())
    }

    @Test
    fun salesStart_cannotBeBeforeToday() {
        val message = "Mulai penjualan tidak boleh sebelum hari ini."
        listOf(LocalDateTime.of(1990, 1, 1, 10, 0), today.minusDays(1).atTime(23, 59)).forEach { mulai ->
            assertEquals(message, validate(valid().copy(mulaiJual = mulai), rules)[TicketCategoryField.MULAI_JUAL])
        }

        // Hari ini boleh, walaupun jamnya sudah lewat, agar tiket bisa langsung dijual.
        assertTrue(validate(valid().copy(mulaiJual = today.atStartOfDay()), rules).isEmpty())
    }

    @Test
    fun editing_savedSalesStartInThePastIsKept_butCannotMoveToAnotherPastDate() {
        val saved = today.minusDays(10).atTime(10, 0)
        val editRules = rules.copy(savedMulaiJual = saved)

        assertTrue(validate(valid().copy(mulaiJual = saved), editRules).isEmpty())
        assertTrue(TicketCategoryField.MULAI_JUAL in validate(valid().copy(mulaiJual = saved.plusDays(1)), editRules))
    }

    @Test
    fun salesStartCalendar_runsFromTodayToEventDay_evenWhenEventHasPassed() {
        assertEquals(today..eventMulai.toLocalDate(), TicketCategoryFormValidator.salesStartDates(eventMulai, today))

        val afterEvent = eventMulai.toLocalDate().plusDays(5)
        assertEquals(afterEvent..afterEvent, TicketCategoryFormValidator.salesStartDates(eventMulai, afterEvent))
    }
}
