package com.example.gigshub.feature.event.manage

import androidx.lifecycle.SavedStateHandle
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.CatalogFilterOptions
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Lineup
import com.example.gigshub.domain.model.LineupForm
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.TicketCategory
import com.example.gigshub.domain.model.TicketCategoryForm
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.domain.repository.LineupRepository
import com.example.gigshub.domain.repository.TicketCategoryRepository
import com.example.gigshub.core.ui.list.PagedListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class ManageEventDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var lineups: FakeLineupRepository
    private lateinit var tickets: FakeTicketCategoryRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        lineups = FakeLineupRepository()
        tickets = FakeTicketCategoryRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = ManageEventDetailViewModel(
        SavedStateHandle(mapOf(ManageEventDetailViewModel.ARG_ID_EVENT to 1L)),
        FakeEventRepository(),
        lineups,
        tickets,
    )

    @Test
    fun start_loadsEventAndLineups() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.event is LoadState.Ready)
        assertEquals(1, (state.lineups as LoadState.Ready).data.size)
        assertEquals(listOf(""), lineups.queries)
    }

    @Test
    fun lineupSearch_isDebounced_andReloadRepeatsLastQuery() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        lineups.queries.clear()

        viewModel.onLineupQueryChange("s")
        viewModel.onLineupQueryChange("seri")
        advanceTimeBy(PagedListViewModel.SEARCH_DEBOUNCE_MS - 100)
        assertTrue("belum boleh memanggil server sebelum 500 ms", lineups.queries.isEmpty())

        advanceUntilIdle()
        assertEquals(listOf("seri"), lineups.queries)

        viewModel.reload()
        advanceUntilIdle()
        assertEquals(listOf("seri", "seri"), lineups.queries)
    }

    @Test
    fun lineupStageFilter_filtersLoadedData_andKeepsOptionsWhileSearching() = runTest(dispatcher) {
        lineups.stageByArtist = mapOf("Seringai" to "Main Stage", "Burgerkill" to "Side Stage")
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(listOf("Main Stage", "Side Stage"), viewModel.uiState.value.lineupStages)
        lineups.queries.clear()

        viewModel.onLineupStageChange("Side Stage")
        advanceUntilIdle()
        assertEquals(listOf("Burgerkill"), viewModel.uiState.value.visibleLineups.map { it.namaArtis })
        assertTrue("filter panggung tidak perlu memanggil server", lineups.queries.isEmpty())

        viewModel.onLineupQueryChange("seringai")
        advanceUntilIdle()
        assertEquals(listOf("Main Stage", "Side Stage"), viewModel.uiState.value.lineupStages)
        assertTrue(viewModel.uiState.value.visibleLineups.isEmpty())
    }

    @Test
    fun removedStage_resetsFilterToAll() = runTest(dispatcher) {
        lineups.stageByArtist = mapOf("Seringai" to "Main Stage", "Burgerkill" to "Side Stage")
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onLineupStageChange("Side Stage")

        lineups.stageByArtist = mapOf("Seringai" to "Main Stage")
        viewModel.reloadLineups()
        advanceUntilIdle()

        assertEquals(null, viewModel.uiState.value.lineupStage)
        assertEquals(listOf("Seringai"), viewModel.uiState.value.visibleLineups.map { it.namaArtis })
    }

    @Test
    fun lineupError_isShownSeparatelyFromEventInfo() = runTest(dispatcher) {
        lineups.error = "Tidak dapat terhubung ke server."
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.event is LoadState.Ready)
        assertEquals(LoadState.Error("Tidak dapat terhubung ke server."), state.lineups)
    }

    @Test
    fun ticketStatusFilter_reloadsImmediately_andSearchIsDebounced() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(listOf<Pair<String?, SalesStatus?>>("" to null), tickets.calls)
        tickets.calls.clear()

        viewModel.onTicketStatusChange(SalesStatus.HABIS)
        advanceUntilIdle()
        assertEquals(listOf<Pair<String?, SalesStatus?>>("" to SalesStatus.HABIS), tickets.calls)

        viewModel.onTicketQueryChange("vip")
        advanceTimeBy(PagedListViewModel.SEARCH_DEBOUNCE_MS - 100)
        assertEquals(1, tickets.calls.size)
        advanceUntilIdle()
        assertEquals("vip" to SalesStatus.HABIS, tickets.calls.last())
        assertEquals(SalesStatus.HABIS, viewModel.uiState.value.ticketStatus)
    }

    // ===== Fake =====

    private class FakeTicketCategoryRepository : TicketCategoryRepository {
        val calls = mutableListOf<Pair<String?, SalesStatus?>>()

        override suspend fun getCategories(idEvent: Long, query: String?, status: SalesStatus?): Resource<List<TicketCategory>> {
            calls += query to status
            return Resource.Success(emptyList())
        }

        override suspend fun createCategory(idEvent: Long, form: TicketCategoryForm): Resource<TicketCategory> = throw UnsupportedOperationException()
        override suspend fun updateCategory(idKategoriTiket: Long, form: TicketCategoryForm): Resource<TicketCategory> = throw UnsupportedOperationException()
        override suspend fun deleteCategory(idKategoriTiket: Long): Resource<String> = throw UnsupportedOperationException()
    }

    private class FakeLineupRepository : LineupRepository {
        val queries = mutableListOf<String?>()
        var stageByArtist = mapOf("Seringai" to "Main Stage")
        var error: String? = null

        override suspend fun getLineups(idEvent: Long, query: String?): Resource<List<Lineup>> {
            queries += query
            error?.let { return Resource.Error(it) }
            val start = LocalDateTime.of(2027, 1, 8, 21, 0)
            val lineups = stageByArtist.entries.mapIndexed { index, (artis, panggung) ->
                Lineup(index + 1L, idEvent, artis, "Metal", panggung, start, start.plusHours(1), index + 1, null)
            }
            return Resource.Success(lineups.filter { it.namaArtis.contains(query.orEmpty(), ignoreCase = true) })
        }

        override suspend fun createLineup(idEvent: Long, form: LineupForm): Resource<Lineup> = throw UnsupportedOperationException()
        override suspend fun updateLineup(idLineup: Long, form: LineupForm): Resource<Lineup> = throw UnsupportedOperationException()
        override suspend fun deleteLineup(idLineup: Long): Resource<String> = throw UnsupportedOperationException()
    }

    private class FakeEventRepository : EventRepository {
        override suspend fun getEvent(idEvent: Long): Resource<Event> = Resource.Success(
            Event(
                idEvent = idEvent, idOrganizer = 1, judul = "Jakarta Rock Night", deskripsi = "", genre = "Rock",
                namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "",
                tanggalMulai = LocalDateTime.of(2027, 1, 8, 18, 0), tanggalSelesai = LocalDateTime.of(2027, 1, 8, 23, 0),
                posterUrl = null, status = EventStatus.PUBLISHED, hargaMulai = null, ratingRataRata = null, jumlahUlasan = 0,
            )
        )

        override suspend fun getCatalog(query: String?, genre: String?, kota: String?, page: Int): Resource<PagedResult<Event>> = unused()
        override suspend fun getCatalogFilters(): Resource<CatalogFilterOptions> = unused()
        override suspend fun getMyEvents(query: String?, status: EventStatus?, page: Int): Resource<PagedResult<Event>> = unused()
        override suspend fun createEvent(form: EventForm): Resource<Event> = unused()
        override suspend fun updateEvent(idEvent: Long, form: EventForm): Resource<Event> = unused()
        override suspend fun deleteEvent(idEvent: Long): Resource<String> = unused()

        private fun unused(): Nothing = throw UnsupportedOperationException()
    }
}
