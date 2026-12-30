package com.example.gigshub.feature.home

import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.repository.EventRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class UserHomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeCatalogRepository()
    private val viewModel by lazy { UserHomeViewModel(repository) }
    private val offline = Resource.Error("Tidak dapat terhubung ke server.")

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun nearestEventsBecomeBanners_andTheRestAreListed() = runTest(dispatcher) {
        repository.catalog = catalogOf(1, 2, 3, 4, 5)
        viewModel.refresh()
        advanceUntilIdle()

        val events = (viewModel.events.value as LoadState.Ready).data
        assertEquals(listOf(1L, 2L, 3L), events.banners.map { it.idEvent })
        assertEquals(listOf(4L, 5L), events.others.map { it.idEvent })
    }

    @Test
    fun emptyCatalog_isReadyWithoutBanners() = runTest(dispatcher) {
        repository.catalog = catalogOf()
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(LoadState.Ready(HomeEvents(emptyList(), emptyList())), viewModel.events.value)
    }

    @Test
    fun failedRefresh_keepsOldBanners() = runTest(dispatcher) {
        repository.catalog = catalogOf(1)
        viewModel.refresh()
        advanceUntilIdle()
        val shown = viewModel.events.value

        repository.catalog = offline
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(shown, viewModel.events.value)
    }

    @Test
    fun firstLoadFails_showsError_andRetryWorks() = runTest(dispatcher) {
        repository.catalog = offline
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(LoadState.Error(offline.message), viewModel.events.value)

        repository.catalog = catalogOf(1)
        viewModel.refresh()
        assertEquals(LoadState.Loading, viewModel.events.value)
        advanceUntilIdle()
        assertEquals(1, (viewModel.events.value as LoadState.Ready).data.banners.size)
    }

    private fun catalogOf(vararg ids: Long) = Resource.Success(
        PagedResult(items = ids.map(::event), currentPage = 1, lastPage = 1, total = ids.size),
    )

    private fun event(id: Long) = Event(
        idEvent = id, idOrganizer = 1, judul = "Festival $id", deskripsi = "", genre = "Rock",
        namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "",
        tanggalMulai = LocalDateTime.of(2027, 1, 8, 18, 0), tanggalSelesai = LocalDateTime.of(2027, 1, 8, 23, 0),
        posterUrl = null, status = EventStatus.PUBLISHED, hargaMulai = 250000.0, ratingRataRata = null, jumlahUlasan = 0,
    )

    private class FakeCatalogRepository : EventRepository {
        lateinit var catalog: Resource<PagedResult<Event>>

        override suspend fun getCatalog(query: String?, genre: String?, kota: String?, page: Int) = catalog

        override suspend fun getCatalogFilters() = unused()
        override suspend fun getMyEvents(query: String?, status: EventStatus?, page: Int) = unused()
        override suspend fun getEvent(idEvent: Long) = unused()
        override suspend fun createEvent(form: EventForm) = unused()
        override suspend fun updateEvent(idEvent: Long, form: EventForm) = unused()
        override suspend fun deleteEvent(idEvent: Long) = unused()

        private fun unused(): Nothing = throw UnsupportedOperationException()
    }
}
