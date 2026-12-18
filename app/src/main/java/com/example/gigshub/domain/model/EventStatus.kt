package com.example.gigshub.domain.model

/**
 * Status event (ENUM `events.status` pada backend) beserta label berbahasa Indonesia untuk UI.
 */
enum class EventStatus(val label: String) {
    DRAFT("Draf"),
    PUBLISHED("Dipublikasikan"),
    SELESAI("Selesai"),
    DIBATALKAN("Dibatalkan");

    /**
     * Status yang boleh dipilih saat mengubah event (FR-15), sama dengan aturan backend:
     * DRAFT → PUBLISHED → SELESAI, atau PUBLISHED → DIBATALKAN.
     */
    fun allowedNextStatuses(): List<EventStatus> = when (this) {
        DRAFT -> listOf(DRAFT, PUBLISHED)
        PUBLISHED -> listOf(PUBLISHED, SELESAI, DIBATALKAN)
        SELESAI -> listOf(SELESAI)
        DIBATALKAN -> listOf(DIBATALKAN)
    }

    companion object {
        /** Status yang boleh dipilih saat membuat event baru (FR-11). */
        val forNewEvent = listOf(DRAFT, PUBLISHED)

        /** Nilai tidak dikenal dianggap DRAFT agar event tidak tampil sebagai PUBLISHED secara keliru. */
        fun from(value: String?): EventStatus = entries.firstOrNull { it.name == value } ?: DRAFT
    }
}
