package com.example.gigshub.feature.event.catalog

import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.CatalogFilterOptions
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.core.ui.list.PagedListContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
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
class CatalogViewModelTest {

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
    fun start_loadsCatalogAndFilterOptions() = runTest(dispatcher) {
        val viewModel = CatalogViewModel(repository)
        advanceUntilIdle()

        val content = viewModel.uiState.value.content as PagedListContent.Content
        assertEquals(1, content.items.size)
        assertEquals(listOf(Call(null, null, null, 1)), repository.calls)
        assertEquals(listOf("Pop", "Rock"), viewModel.filterOptions.value.genres)
        assertFalse(viewModel.uiState.value.isFiltering)
    }

    @Test
    fun genreAndKotaFilters_areCombinedInOneRequest() = runTest(dispatcher) {
        val viewModel = CatalogViewModel(repository)
        advanceUntilIdle()
        repository.calls.clear()

        viewModel.onGenreChange("Rock")
        advanceUntilIdle()
        viewModel.onKotaChange("Jakarta")
        advanceUntilIdle()

        assertEquals(listOf(Call(null, "Rock", null, 1), Call(null, "Rock", "Jakarta", 1)), repository.calls)
        assertEquals(CatalogFilter(genre = "Rock", kota = "Jakarta"), viewModel.uiState.value.filter)
        assertTrue(viewModel.uiState.value.isFiltering)

        viewModel.onGenreChange(null)
        viewModel.onKotaChange(null)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isFiltering)
    }

    @Test
    fun retry_alsoReloadsFilterOptionsThatFailedBefore() = runTest(dispatcher) {
        repository.offline = true
        val viewModel = CatalogViewModel(repository)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.content is PagedListContent.Error)
        assertEquals(CatalogFilterOptions(), viewModel.filterOptions.value)

        repository.offline = false
        viewModel.reload()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.content is PagedListContent.Content)
        assertEquals(listOf("Jakarta"), viewModel.filterOptions.value.kota)
    }

    // ===== Fake =====

    @Test
    fun onShown_retriesAfterError_andOnlyRefreshesQuietlyWhenLoaded() = runTest(dispatcher) {
        repository.offline = true
        val viewModel = CatalogViewModel(repository)
        advanceUntilIdle()
        viewModel.onShown() // tampil pertama kali: tidak ada permintaan ganda
        advanceUntilIdle()
        assertEquals(1, repository.calls.size)
        assertTrue(viewModel.uiState.value.content is PagedListContent.Error)

        repository.offline = false
        viewModel.onShown()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.content is PagedListContent.Content)

        repository.offline = true
        viewModel.onShown()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.content is PagedListContent.Content)
    }

    private data class Call(val query: String?, val genre: String?, val kota: String?, val page: Int)

    private class FakeEventRepository : EventRepository {
        val calls = mutableListOf<Call>()
        var offline = false
        private val offlineError = Resource.Error("Tidak dapat terhubung ke server.")

        override suspend fun getCatalog(query: String?, genre: String?, kota: String?, page: Int): Resource<PagedResult<Event>> {
            calls += Call(query?.ifBlank { null }, genre, kota, page)
            if (offline) return offlineError
            return Resource.Success(PagedResult(items = listOf(event()), currentPage = 1, lastPage = 1, total = 1))
        }

        override suspend fun getCatalogFilters(): Resource<CatalogFilterOptions> =
            if (offline) offlineError else Resource.Success(CatalogFilterOptions(listOf("Pop", "Rock"), listOf("Jakarta")))

        override suspend fun getMyEvents(query: String?, status: EventStatus?, page: Int) = unused()
        override suspend fun getEvent(idEvent: Long) = unused()
        override suspend fun createEvent(form: EventForm) = unused()
        override suspend fun updateEvent(idEvent: Long, form: EventForm) = unused()
        override suspend fun deleteEvent(idEvent: Long) = unused()

        private fun unused(): Nothing = throw UnsupportedOperationException()

        private fun event() = Event(
            idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night", deskripsi = "", genre = "Rock",
            namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "",
            tanggalMulai = LocalDateTime.of(2027, 1, 8, 18, 0), tanggalSelesai = LocalDateTime.of(2027, 1, 8, 23, 0),
            posterUrl = null, status = EventStatus.PUBLISHED, hargaMulai = 250000.0, ratingRataRata = null, jumlahUlasan = 0,
        )
    }
}
