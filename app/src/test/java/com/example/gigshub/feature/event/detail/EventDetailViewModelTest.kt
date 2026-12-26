package com.example.gigshub.feature.event.detail

import androidx.lifecycle.SavedStateHandle
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.CatalogFilterOptions
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Lineup
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.TicketCategory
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class EventDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val start = LocalDateTime.of(2027, 1, 8, 18, 0)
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

    private fun createViewModel() = EventDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf(EventDetailViewModel.ARG_ID_EVENT to 1L)),
        eventRepository = repository,
    )

    @Test
    fun load_sortsLineupByScheduleAndTicketsByPrice() = runTest(dispatcher) {
        repository.result = Resource.Success(
            event().copy(
                lineups = listOf(lineup(2, "Seringai", hour = 21), lineup(1, "The Upstairs", hour = 18)),
                ticketCategories = listOf(category(2, "VIP", 750000.0), category(1, "Presale", 250000.0)),
            )
        )
        val viewModel = createViewModel()
        advanceUntilIdle()

        val event = (viewModel.uiState.value as EventDetailUiState.Content).event
        assertEquals(listOf("The Upstairs", "Seringai"), event.lineups.map { it.namaArtis })
        assertEquals(listOf("Presale", "VIP"), event.ticketCategories.map { it.namaKategori })
        assertEquals(listOf(1L), repository.requestedIds)
    }

    @Test
    fun error_isShownAndRetryLoadsAgain() = runTest(dispatcher) {
        repository.result = Resource.Error("Data tidak ditemukan.", 404)
        val viewModel = createViewModel()
        advanceUntilIdle()

        assertEquals(EventDetailUiState.Error("Data tidak ditemukan."), viewModel.uiState.value)

        repository.result = Resource.Success(event())
        viewModel.load()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value is EventDetailUiState.Content)
        assertEquals(2, repository.requestedIds.size)
    }

    @Test
    fun refresh_updatesRemainingQuota_andKeepsDataWhenOffline() = runTest(dispatcher) {
        repository.result = Resource.Success(event().copy(ticketCategories = listOf(category(1, "VIP", 750000.0))))
        val viewModel = createViewModel()
        viewModel.refresh() // masih Loading: tidak memuat dua kali
        advanceUntilIdle()
        assertEquals(1, repository.requestedIds.size)

        val latest = category(1, "VIP", 750000.0).copy(sisaKuota = 98)
        repository.result = Resource.Success(event().copy(ticketCategories = listOf(latest)))
        viewModel.refresh()
        advanceUntilIdle()
        repository.result = Resource.Error("Tidak dapat terhubung ke server.")
        viewModel.refresh()
        advanceUntilIdle()

        val event = (viewModel.uiState.value as EventDetailUiState.Content).event
        assertEquals(98, event.ticketCategories.single().sisaKuota)
    }

    private fun event() = Event(
        idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night", deskripsi = "Konser rock.", genre = "Rock",
        namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "Jl. Pintu Satu",
        tanggalMulai = start, tanggalSelesai = start.withHour(23), posterUrl = null, status = EventStatus.PUBLISHED,
        hargaMulai = 250000.0, ratingRataRata = 5.0, jumlahUlasan = 1,
    )

    private fun lineup(id: Long, artis: String, hour: Int) = Lineup(
        idLineup = id, idEvent = 1, namaArtis = artis, genre = "Rock", panggung = "Main Stage",
        waktuMulai = start.withHour(hour), waktuSelesai = start.withHour(hour + 1), urutanTampil = id.toInt(), deskripsi = null,
    )

    private fun category(id: Long, nama: String, harga: Double) = TicketCategory(
        idKategoriTiket = id, idEvent = 1, namaKategori = nama, harga = harga, kuota = 100, terjual = 0, sisaKuota = 100,
        maksPerPesanan = 5, mulaiJual = start.minusWeeks(2), akhirJual = start.minusDays(1), deskripsi = null,
        isActive = true, statusPenjualan = SalesStatus.DIJUAL,
    )

    // ===== Fake =====

    private class FakeEventRepository : EventRepository {
        var result: Resource<Event> = Resource.Error("belum diatur")
        val requestedIds = mutableListOf<Long>()

        override suspend fun getEvent(idEvent: Long): Resource<Event> {
            requestedIds += idEvent
            return result
        }

        override suspend fun getCatalog(query: String?, genre: String?, kota: String?, page: Int): Resource<PagedResult<Event>> = unused()
        override suspend fun getCatalogFilters(): Resource<CatalogFilterOptions> = unused()
        override suspend fun getMyEvents(query: String?, status: EventStatus?, page: Int): Resource<PagedResult<Event>> = unused()
        override suspend fun createEvent(form: EventForm): Resource<Event> = unused()
        override suspend fun updateEvent(idEvent: Long, form: EventForm): Resource<Event> = unused()
        override suspend fun deleteEvent(idEvent: Long): Resource<String> = unused()

        private fun unused(): Nothing = throw UnsupportedOperationException()
    }
}
