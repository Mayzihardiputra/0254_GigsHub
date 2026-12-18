package com.example.gigshub.core.common

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Format tanggal-waktu yang dipakai GigsHub API: "yyyy-MM-dd HH:mm:ss" (zona waktu server Asia/Jakarta).
 */
object ApiDateTime {

    private val FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    /** Juga menerima format ISO ("2026-12-20T18:00:00...") agar tidak crash bila format backend berubah. */
    fun parse(value: String): LocalDateTime =
        LocalDateTime.parse(value.replace('T', ' ').take(19), FORMATTER)

    fun format(value: LocalDateTime): String = value.withNano(0).format(FORMATTER)
}
