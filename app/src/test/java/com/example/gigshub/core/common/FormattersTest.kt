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

    @Test
    fun eventSchedule_joinsTimesOnTheSameDay() {
        val start = LocalDateTime.of(2026, 12, 20, 18, 0)
        assertEquals("Min, 20 Des 2026 · 18:00–23:00", Formatters.eventSchedule(start, start.withHour(23)))
        assertEquals(
            "Min, 20 Des 2026 · 18:00 – Sen, 21 Des 2026 · 02:00",
            Formatters.eventSchedule(start, LocalDateTime.of(2026, 12, 21, 2, 0)),
        )
    }

    @Test
    fun rating_usesDecimalComma() {
        assertEquals("4,5", Formatters.rating(4.5))
        assertEquals("5,0", Formatters.rating(5.0))
    }

    @Test
    fun countdown_showsMinutesAndSeconds() {
        assertEquals("30:00", Formatters.countdown(1800))
        assertEquals("01:05", Formatters.countdown(65))
        assertEquals("00:00", Formatters.countdown(0))
    }
}
