package com.example.gigshub.feature.ticket.form

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class TicketCategoryFormValidatorTest {

    private val eventMulai = LocalDateTime.of(2027, 1, 8, 18, 0)
    private val rules = TicketCategoryRules(eventMulai, otherNames = listOf("Presale", "VIP"))

    private fun valid() = TicketCategoryFormInput(
        namaKategori = "Regular", harga = "400000", kuota = "1000", maksPerPesanan = "5",
        mulaiJual = eventMulai.minusWeeks(3), akhirJual = eventMulai.minusDays(1),
    )

    @Test
    fun validInput_hasNoErrors() {
        assertTrue(TicketCategoryFormValidator.validate(valid(), rules).isEmpty())
    }

    @Test
    fun freeTicket_priceZero_isAllowed() {
        assertTrue(TicketCategoryFormValidator.validate(valid().copy(harga = "0"), rules).isEmpty())
    }

    @Test
    fun emptyForm_reportsRequiredFields() {
        val errors = TicketCategoryFormValidator.validate(TicketCategoryFormInput(maksPerPesanan = ""), rules)

        assertEquals("Nama kategori wajib diisi.", errors[TicketCategoryField.NAMA_KATEGORI])
        assertEquals("Harga wajib diisi.", errors[TicketCategoryField.HARGA])
        assertEquals("Kuota wajib diisi.", errors[TicketCategoryField.KUOTA])
        assertEquals("Maksimal tiket per pesanan wajib diisi.", errors[TicketCategoryField.MAKS_PER_PESANAN])
        assertEquals("Mulai penjualan wajib diisi.", errors[TicketCategoryField.MULAI_JUAL])
        assertEquals("Akhir penjualan wajib diisi.", errors[TicketCategoryField.AKHIR_JUAL])
    }

    @Test
    fun nameMustBeUniqueInEvent_ignoringCase() {
        val errors = TicketCategoryFormValidator.validate(valid().copy(namaKategori = " vip "), rules)
        assertEquals("Nama kategori sudah dipakai pada event ini.", errors[TicketCategoryField.NAMA_KATEGORI])
    }

    @Test
    fun quotaAndOrderLimitRanges() {
        val errors = TicketCategoryFormValidator.validate(valid().copy(kuota = "0", maksPerPesanan = "11"), rules)

        assertEquals("Kuota minimal 1 tiket.", errors[TicketCategoryField.KUOTA])
        assertEquals("Maksimal tiket per pesanan harus antara 1 dan 10.", errors[TicketCategoryField.MAKS_PER_PESANAN])
    }

    @Test
    fun editing_quotaCannotDropBelowTicketsSold() {
        val errors = TicketCategoryFormValidator.validate(valid().copy(kuota = "1"), rules.copy(terjual = 2))
        assertEquals("Kuota tidak boleh lebih kecil dari jumlah tiket terjual (2).", errors[TicketCategoryField.KUOTA])
    }

    @Test
    fun salesPeriod_mustBeOrdered_andEndBeforeEventStarts() {
        val reversed = TicketCategoryFormValidator.validate(
            valid().copy(akhirJual = eventMulai.minusWeeks(4)),
            rules,
        )
        assertEquals("Akhir penjualan harus setelah mulai penjualan.", reversed[TicketCategoryField.AKHIR_JUAL])

        val tooLate = TicketCategoryFormValidator.validate(valid().copy(akhirJual = eventMulai.plusHours(1)), rules)
        assertEquals(
            "Akhir penjualan tidak boleh melewati tanggal mulai event (08-01-2027 18:00).",
            tooLate[TicketCategoryField.AKHIR_JUAL],
        )

        // Tepat saat event dimulai masih diperbolehkan, sama seperti backend.
        assertTrue(TicketCategoryFormValidator.validate(valid().copy(akhirJual = eventMulai), rules).isEmpty())
    }
}
