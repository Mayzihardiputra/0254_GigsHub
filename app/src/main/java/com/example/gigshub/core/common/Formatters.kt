package com.example.gigshub.core.common

import java.time.LocalDateTime
import java.util.Locale

/**
 * Format tampilan berbahasa Indonesia. Nama hari/bulan ditulis manual supaya hasilnya
 * sama di semua perangkat (tidak bergantung pada data locale bawaan Android).
 */
object Formatters {

    private val HARI = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    private val BULAN = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

    /** 250000.0 -> "Rp250.000" */
    fun rupiah(value: Double): String =
        "Rp" + String.format(Locale.US, "%,d", Math.round(value)).replace(',', '.')

    /** 2026-12-20T18:00 -> "Min, 20 Des 2026 · 18:00" */
    fun eventDateTime(value: LocalDateTime): String =
        "${HARI[value.dayOfWeek.value - 1]}, ${date(value)} · ${time(value)}"

    /** 2026-12-20T18:00 -> "20 Des 2026" */
    fun date(value: LocalDateTime): String = "${value.dayOfMonth} ${BULAN[value.monthValue - 1]} ${value.year}"

    /** 2026-12-20T18:05 -> "18:05" */
    fun time(value: LocalDateTime): String = "%02d:%02d".format(value.hour, value.minute)

    /** 18:30 s.d. 19:30 -> "18:30–19:30" */
    fun timeRange(start: LocalDateTime, end: LocalDateTime): String = "${time(start)}–${time(end)}"

    /**
     * Jadwal event. Hari yang sama -> "Min, 20 Des 2026 · 18:00–23:00";
     * beda hari -> "Min, 20 Des 2026 · 18:00 – Sen, 21 Des 2026 · 02:00".
     */
    fun eventSchedule(start: LocalDateTime, end: LocalDateTime): String =
        if (start.toLocalDate() == end.toLocalDate()) {
            "${eventDateTime(start)}–${time(end)}"
        } else {
            "${eventDateTime(start)} – ${eventDateTime(end)}"
        }

    /** 1799 -> "29:59" (menit:detik) */
    fun countdown(seconds: Int): String = "%02d:%02d".format(Locale.US, seconds / 60, seconds % 60)

    /** 4.5 -> "4,5" (desimal memakai koma) */
    fun rating(value: Double): String = String.format(Locale.US, "%.1f", value).replace('.', ',')
}
