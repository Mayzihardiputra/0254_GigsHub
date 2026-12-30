package com.example.gigshub.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class TicketCategoryTest {

    private val start = LocalDateTime.of(2027, 1, 8, 18, 0)

    private fun category(terjual: Int, kuota: Int) = TicketCategory(
        1, 1, "VIP", 750000.0, kuota, terjual, kuota - terjual, 4, start, start, null, true, SalesStatus.DIJUAL,
    )

    @Test
    fun soldFraction_staysBetweenZeroAndOne() {
        assertEquals(0f, category(0, 200).soldFraction)
        assertEquals(0.25f, category(50, 200).soldFraction)
        assertEquals(1f, category(100, 100).soldFraction)
        assertEquals(0f, category(0, 0).soldFraction)
    }
}
