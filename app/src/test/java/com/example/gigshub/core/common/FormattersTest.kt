package com.example.gigshub.core.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class FormattersTest {

    @Test
    fun rupiah_usesDotAsThousandSeparator() {
        assertEquals("Rp250.000", Formatters.rupiah(250000.0))
        assertEquals("Rp1.250.000", Formatters.rupiah(1250000.0))
        assertEquals("Rp0", Formatters.rupiah(0.0))
    }

    @Test
    fun eventDateTime_isWrittenInIndonesian() {
        // 20 Desember 2026 jatuh pada hari Minggu.
        assertEquals("Min, 20 Des 2026 · 18:00", Formatters.eventDateTime(LocalDateTime.of(2026, 12, 20, 18, 0)))
        assertEquals("Jum, 15 Jan 2027 · 09:05", Formatters.eventDateTime(LocalDateTime.of(2027, 1, 15, 9, 5)))
    }
}
