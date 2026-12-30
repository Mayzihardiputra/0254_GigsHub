package com.example.gigshub.feature.lineup.form

import androidx.lifecycle.SavedStateHandle
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.CatalogFilterOptions
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Lineup
import com.example.gigshub.domain.model.LineupForm
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.domain.repository.LineupRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class LineupFormViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val start = LocalDateTime.of(2027, 1, 8, 18, 0)
    private lateinit var events: FakeEventRepository
    private lateinit var lineups: FakeLineupRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        events = FakeEventRepository(event())
        lineups = FakeLineupRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(idLineup: Long? = null): LineupFormViewModel {
        val args = buildMap<String, Any> {
            put(LineupFormViewModel.ARG_ID_EVENT, 1L)
            idLineup?.let { put(LineupFormViewModel.ARG_ID_LINEUP, it) }
        }
        return LineupFormViewModel(SavedStateHandle(args), events, lineups)
    }

    @Test
    fun create_prefillsNextOrderAndLastStage() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("3", state.input.urutanTampil)
        assertEquals("Main Stage", state.input.panggung)
        // Pemilih waktu dibuka mulai dari akhir lineup terakhir.
        assertEquals(start.withHour(20).withMinute(45), state.suggestedStart)
    }

    @Test
    fun create_clashIsCaughtBeforeCallingServer() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onTextChange(LineupField.NAMA_ARTIS, "Seringai")
        viewModel.onTextChange(LineupField.GENRE, "Metal")
        viewModel.onWaktuMulaiChange(start.withHour(20)) // bentrok dengan Burgerkill 19:45–20:45

        viewModel.save()
        advanceUntilIdle()

        assertEquals(
            "Jadwal bentrok dengan Burgerkill di panggung Main Stage (19:45–20:45).",
            viewModel.uiState.value.errors[LineupField.WAKTU_MULAI],
        )
        assertNull(lineups.created)
    }

    @Test
    fun typingSymbols_removesThemAndExplainsWhy() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onTextChange(LineupField.NAMA_ARTIS, "Band 21#")
        assertEquals("Band 21", viewModel.uiState.value.input.namaArtis)
        assertEquals(
            "Nama artis tidak boleh memakai simbol !@#\$%^&*().",
            viewModel.uiState.value.errors[LineupField.NAMA_ARTIS],
        )

        viewModel.onTextChange(LineupField.NAMA_ARTIS, "Band 21 A")
        assertNull(viewModel.uiState.value.errors[LineupField.NAMA_ARTIS])

        viewModel.onTextChange(LineupField.GENRE, "R&B")
        viewModel.onTextChange(LineupField.PANGGUNG, "Stage #2")
        viewModel.onTextChange(LineupField.DESKRIPSI, "Tampil 100% (akustik)")
        val state = viewModel.uiState.value
        assertEquals("RB", state.input.genre)
        assertEquals("Stage 2", state.input.panggung)
        assertEquals("Tampil 100 akustik", state.input.deskripsi)
        assertEquals(setOf(LineupField.GENRE, LineupField.PANGGUNG, LineupField.DESKRIPSI), state.errors.keys)
    }

    @Test
    fun pickingTimeOutsideEvent_showsErrorsImmediately() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onWaktuMulaiChange(start.minusHours(3))
        assertEquals(
            "Waktu mulai tidak boleh lebih awal dari mulainya event (08-01-2027 18:00).",
            viewModel.uiState.value.errors[LineupField.WAKTU_MULAI],
        )

        // Isian otomatis ikut bergeser dan tidak melewati akhir event.
        viewModel.onWaktuMulaiChange(start.withHour(22).withMinute(30))
        assertEquals(start.withHour(23), viewModel.uiState.value.input.waktuSelesai)
        assertTrue(viewModel.uiState.value.errors.isEmpty())

        viewModel.onWaktuSelesaiChange(start.plusDays(1))
        assertEquals(
            "Waktu selesai tidak boleh melewati akhir event (08-01-2027 23:00).",
            viewModel.uiState.value.errors[LineupField.WAKTU_SELESAI],
        )
    }

    @Test
    fun create_validFormIsSentAndFinishes() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onTextChange(LineupField.NAMA_ARTIS, "Seringai")
        viewModel.onTextChange(LineupField.GENRE, "Metal")
        viewModel.onWaktuMulaiChange(start.withHour(21))

        viewModel.save()
        advanceUntilIdle()

        val sent = lineups.created!!
        assertEquals(start.withHour(22), sent.waktuSelesai) // otomatis 1 jam setelah mulai
        assertEquals(3, sent.urutanTampil)
        assertEquals("Lineup berhasil ditambahkan.", viewModel.uiState.value.finishedMessage)
    }

    @Test
    fun edit_loadsLineupAndIgnoresItsOwnSlot() = runTest(dispatcher) {
        val viewModel = createViewModel(idLineup = 2)
        advanceUntilIdle()

        assertEquals("Burgerkill", viewModel.uiState.value.input.namaArtis)

        // Menggeser sedikit jadwalnya sendiri tidak dianggap bentrok dengan dirinya.
        viewModel.onWaktuMulaiChange(start.withHour(19).withMinute(50))
        viewModel.save()
        advanceUntilIdle()

        assertEquals(2L, lineups.updatedId)
        assertEquals("Lineup berhasil diperbarui.", viewModel.uiState.value.finishedMessage)
    }

    @Test
    fun edit_missingLineupShowsLoadError() = runTest(dispatcher) {
        val viewModel = createViewModel(idLineup = 99)
        advanceUntilIdle()

        assertEquals("Lineup tidak ditemukan. Mungkin sudah dihapus.", viewModel.uiState.value.loadError)
    }

    @Test
    fun delete_conflictKeepsFormOpenWithMessage() = runTest(dispatcher) {
        lineups.deleteResult = Resource.Error("Lineup pada event yang sudah SELESAI tidak dapat dihapus.", 409)
        val viewModel = createViewModel(idLineup = 2)
        advanceUntilIdle()

        viewModel.delete()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Lineup pada event yang sudah SELESAI tidak dapat dihapus.", state.message)
        assertNull(state.finishedMessage)
        assertTrue(!state.isDeleting)
    }

    // ===== Data & Fake =====

    private fun lineup(id: Long, artis: String, mulai: LocalDateTime, selesai: LocalDateTime) = Lineup(
        idLineup = id, idEvent = 1, namaArtis = artis, genre = "Rock", panggung = "Main Stage",
        waktuMulai = mulai, waktuSelesai = selesai, urutanTampil = id.toInt(), deskripsi = null,
    )

    private fun event() = Event(
        idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night", deskripsi = "", genre = "Rock",
        namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "", tanggalMulai = start,
        tanggalSelesai = start.withHour(23), posterUrl = null, status = EventStatus.PUBLISHED,
        hargaMulai = null, ratingRataRata = null, jumlahUlasan = 0,
        lineups = listOf(
            lineup(1, "The Upstairs", start.withMinute(30), start.withHour(19).withMinute(30)),
            lineup(2, "Burgerkill", start.withHour(19).withMinute(45), start.withHour(20).withMinute(45)),
        ),
    )

    private class FakeLineupRepository : LineupRepository {
        var created: LineupForm? = null
        var updatedId: Long? = null
        var deleteResult: Resource<String> = Resource.Success("Lineup berhasil dihapus.")

        override suspend fun getLineups(idEvent: Long, query: String?): Resource<List<Lineup>> =
            throw UnsupportedOperationException()

        override suspend fun createLineup(idEvent: Long, form: LineupForm): Resource<Lineup> {
            created = form
            return Resource.Success(Lineup(9, idEvent, form.namaArtis, form.genre, form.panggung, form.waktuMulai, form.waktuSelesai, form.urutanTampil, null))
        }

        override suspend fun updateLineup(idLineup: Long, form: LineupForm): Resource<Lineup> {
            updatedId = idLineup
            return Resource.Success(Lineup(idLineup, 1, form.namaArtis, form.genre, form.panggung, form.waktuMulai, form.waktuSelesai, form.urutanTampil, null))
        }

        override suspend fun deleteLineup(idLineup: Long): Resource<String> = deleteResult
    }

    private class FakeEventRepository(private val event: Event) : EventRepository {
        override suspend fun getEvent(idEvent: Long): Resource<Event> = Resource.Success(event)

        override suspend fun getCatalog(query: String?, genre: String?, kota: String?, page: Int): Resource<PagedResult<Event>> = unused()
        override suspend fun getCatalogFilters(): Resource<CatalogFilterOptions> = unused()
        override suspend fun getMyEvents(query: String?, status: EventStatus?, page: Int): Resource<PagedResult<Event>> = unused()
        override suspend fun createEvent(form: EventForm): Resource<Event> = unused()
        override suspend fun updateEvent(idEvent: Long, form: EventForm): Resource<Event> = unused()
        override suspend fun deleteEvent(idEvent: Long): Resource<String> = unused()

        private fun unused(): Nothing = throw UnsupportedOperationException()
    }
}
