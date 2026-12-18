package com.example.gigshub.feature.event.manage

import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.feature.event.list.EventListContent
import com.example.gigshub.feature.event.list.PagedEventListViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class ManageEventsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeEventRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeEventRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun firstPage_isLoadedOnStart() = runTest(dispatcher) {
        repository.events = List(3) { event(it + 1L) }

        val viewModel = ManageEventsViewModel(repository)
        advanceUntilIdle()

        val content = viewModel.uiState.value.content as EventListContent.Content
        assertEquals(3, content.events.size)
        assertFalse(content.canLoadMore)
        assertEquals(listOf(Call(null, null, 1)), repository.calls)
    }

    @Test
    fun search_waitsForDebounceBeforeCallingServer() = runTest(dispatcher) {
        val viewModel = ManageEventsViewModel(repository)
        advanceUntilIdle()
        repository.calls.clear()

        viewModel.onQueryChange("j")
        viewModel.onQueryChange("ja")
        viewModel.onQueryChange("jakarta")
        advanceTimeBy(PagedEventListViewModel.SEARCH_DEBOUNCE_MS - 100)
        runCurrent()
        assertTrue("belum boleh memanggil server sebelum 500 ms", repository.calls.isEmpty())

        advanceUntilIdle()
        assertEquals(listOf(Call("jakarta", null, 1)), repository.calls)
        assertEquals("jakarta", viewModel.uiState.value.query)
    }

    @Test
    fun statusFilter_reloadsImmediately() = runTest(dispatcher) {
        val viewModel = ManageEventsViewModel(repository)
        advanceUntilIdle()
        repository.calls.clear()

        viewModel.onStatusFilterChange(EventStatus.DRAFT)
        advanceUntilIdle()

        assertEquals(listOf(Call(null, EventStatus.DRAFT, 1)), repository.calls)
        assertTrue(viewModel.uiState.value.isFiltering)
    }

    @Test
    fun loadMore_appendsNextPage() = runTest(dispatcher) {
        repository.events = List(15) { event(it + 1L) }
        val viewModel = ManageEventsViewModel(repository)
        advanceUntilIdle()

        var content = viewModel.uiState.value.content as EventListContent.Content
        assertEquals(10, content.events.size)
        assertTrue(content.canLoadMore)

        viewModel.loadMore()
        advanceUntilIdle()

        content = viewModel.uiState.value.content as EventListContent.Content
        assertEquals(15, content.events.size)
        assertFalse(content.canLoadMore)
        assertEquals(2, repository.calls.last().page)
    }

    @Test
    fun error_isShownAndRetryReloads() = runTest(dispatcher) {
        repository.error = "Tidak dapat terhubung ke server. Periksa koneksi internet Anda."
        val viewModel = ManageEventsViewModel(repository)
        advanceUntilIdle()

        assertEquals(EventListContent.Error(repository.error!!), viewModel.uiState.value.content)

        repository.error = null
        viewModel.reload()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.content is EventListContent.Content)
    }

    // ===== Fake =====

    private data class Call(val query: String?, val status: EventStatus?, val page: Int)

    private class FakeEventRepository : EventRepository {
        var events: List<Event> = emptyList()
        var error: String? = null
        val calls = mutableListOf<Call>()

        override suspend fun getMyEvents(query: String?, status: EventStatus?, page: Int): Resource<PagedResult<Event>> {
            calls += Call(query?.ifBlank { null }, status, page)
            error?.let { return Resource.Error(it) }
            val lastPage = maxOf(1, (events.size + 9) / 10)
            return Resource.Success(
                PagedResult(events.drop((page - 1) * 10).take(10), currentPage = page, lastPage = lastPage, total = events.size)
            )
        }

        override suspend fun getCatalog(query: String?, genre: String?, kota: String?, page: Int) = unused()
        override suspend fun getCatalogFilters() = unused()
        override suspend fun getEvent(idEvent: Long) = unused()
        override suspend fun createEvent(form: EventForm) = unused()
        override suspend fun updateEvent(idEvent: Long, form: EventForm) = unused()
        override suspend fun deleteEvent(idEvent: Long) = unused()

        private fun unused(): Nothing = throw UnsupportedOperationException()
    }

    private fun event(id: Long) = Event(
        idEvent = id, idOrganizer = 1, judul = "Event $id", deskripsi = "", genre = "Rock",
        namaVenue = "Venue", kota = "Jakarta", alamatVenue = "",
        tanggalMulai = LocalDateTime.of(2027, 1, 1, 19, 0), tanggalSelesai = LocalDateTime.of(2027, 1, 1, 22, 0),
        posterUrl = null, status = EventStatus.PUBLISHED, hargaMulai = null, ratingRataRata = null, jumlahUlasan = 0,
    )
}
