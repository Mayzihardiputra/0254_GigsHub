package com.example.gigshub.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class LineupTest {

    private val start = LocalDateTime.of(2027, 1, 8, 18, 0)
    private val lineups = listOf(
        lineup(1, "The Upstairs", "New Wave", "Main Stage"),
        lineup(2, "Burgerkill", "Metal", "Side Stage"),
        lineup(3, "Seringai", "Metal", "main stage"),
    )

    private fun lineup(id: Long, artis: String, genre: String, panggung: String) =
        Lineup(id, 1, artis, genre, panggung, start.plusHours(id), start.plusHours(id + 1), id.toInt(), null)

    @Test
    fun stages_areUniqueIgnoringCase_inRundownOrder() {
        assertEquals(listOf("Main Stage", "Side Stage"), lineups.stages())
    }

    @Test
    fun onStage_ignoresCase_andNullMeansAll() {
        assertEquals(listOf(1L, 3L), lineups.onStage("Main Stage").map { it.idLineup })
        assertEquals(lineups, lineups.onStage(null))
    }

    @Test
    fun matching_searchesArtistAndGenre_andCombinesWithStage() {
        assertEquals(listOf(2L, 3L), lineups.matching(" metal ").map { it.idLineup })
        assertEquals(listOf(1L), lineups.matching("upstairs").map { it.idLineup })
        assertEquals(listOf(3L), lineups.matching("metal").onStage("Main Stage").map { it.idLineup })
        assertEquals(lineups, lineups.matching("  "))
        assertTrue(lineups.matching("dangdut").isEmpty())
    }
}
