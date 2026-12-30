package com.example.gigshub.feature.ticket.form

import androidx.lifecycle.SavedStateHandle
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.CatalogFilterOptions
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.TicketCategory
import com.example.gigshub.domain.model.TicketCategoryForm
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.domain.repository.TicketCategoryRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class TicketCategoryFormViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val now = LocalDateTime.of(2026, 12, 18, 16, 25)
    private val start = LocalDateTime.of(2027, 1, 8, 18, 0)
    private lateinit var categories: FakeTicketCategoryRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        categories = FakeTicketCategoryRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(idKategori: Long? = null): TicketCategoryFormViewModel {
        val args = buildMap<String, Any> {
            put(TicketCategoryFormViewModel.ARG_ID_EVENT, 1L)
            idKategori?.let { put(TicketCategoryFormViewModel.ARG_ID_KATEGORI_TIKET, it) }
        }
        return TicketCategoryFormViewModel(SavedStateHandle(args), FakeEventRepository(event()), categories, now = { now })
    }

    @Test
    fun create_prefillsSalesPeriodFromNowUntilEventStarts() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val input = viewModel.uiState.value.input
        assertEquals(LocalDateTime.of(2026, 12, 18, 16, 0), input.mulaiJual)
        assertEquals(start, input.akhirJual)
        assertEquals("5", input.maksPerPesanan)
        assertTrue(input.isActive)
    }

    @Test
    fun create_numericFieldsAcceptDigitsOnly_andValidFormIsSent() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onTextChange(TicketCategoryField.NAMA_KATEGORI, "Regular")
        viewModel.onTextChange(TicketCategoryField.HARGA, "400.000")
        viewModel.onTextChange(TicketCategoryField.KUOTA, "1000")

        assertEquals("400000", viewModel.uiState.value.input.harga)

        viewModel.save()
        advanceUntilIdle()

        val sent = categories.created!!
        assertEquals(400_000L, sent.harga)
        assertEquals(1000, sent.kuota)
        assertEquals("Kategori tiket berhasil ditambahkan.", viewModel.uiState.value.finishedMessage)
    }

    @Test
    fun typingSymbolsInNameOrDescription_removesThemAndExplainsWhy() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onTextChange(TicketCategoryField.NAMA_KATEGORI, "VIP #1")
        viewModel.onTextChange(TicketCategoryField.DESKRIPSI, "Baris 3 (depan)")

        val state = viewModel.uiState.value
        assertEquals("VIP 1", state.input.namaKategori)
        assertEquals("Baris 3 depan", state.input.deskripsi)
        assertEquals(
            "Nama kategori tidak boleh memakai simbol !@#\$%^&*().",
            state.errors[TicketCategoryField.NAMA_KATEGORI],
        )
        assertTrue(TicketCategoryField.DESKRIPSI in state.errors)
    }

    @Test
    fun create_duplicateNameIsCaughtBeforeCallingServer() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onTextChange(TicketCategoryField.NAMA_KATEGORI, "presale")
        viewModel.onTextChange(TicketCategoryField.HARGA, "100000")
        viewModel.onTextChange(TicketCategoryField.KUOTA, "10")

        viewModel.save()
        advanceUntilIdle()

        assertEquals("Nama kategori sudah dipakai pada event ini.", viewModel.uiState.value.errors[TicketCategoryField.NAMA_KATEGORI])
        assertNull(categories.created)
    }

    @Test
    fun edit_soldCategoryLocksPrice_andCanBeDeactivated() = runTest(dispatcher) {
        val viewModel = createViewModel(idKategori = 2)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("VIP", state.input.namaKategori)
        assertEquals("750000", state.input.harga)
        assertTrue(state.isHargaLocked)

        viewModel.onActiveChange(false)
        viewModel.save()
        advanceUntilIdle()

        assertEquals(2L, categories.updatedId)
        assertFalse(categories.updated!!.isActive)
        assertEquals("Kategori tiket berhasil diperbarui.", viewModel.uiState.value.finishedMessage)
    }

    @Test
    fun edit_serverRuleErrorIsShownOnField() = runTest(dispatcher) {
        categories.saveError = Resource.Error(
            message = "Data yang dikirim tidak valid.",
            code = 422,
            fieldErrors = mapOf("harga" to "Harga tidak dapat diubah karena kategori ini sudah memiliki pesanan."),
        )
        val viewModel = createViewModel(idKategori = 1)
        advanceUntilIdle()
        viewModel.onTextChange(TicketCategoryField.HARGA, "300000")

        viewModel.save()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Harga tidak dapat diubah karena kategori ini sudah memiliki pesanan.", state.errors[TicketCategoryField.HARGA])
        assertEquals("300000", state.input.harga)
        assertNull(state.finishedMessage)
    }

    @Test
    fun delete_conflictKeepsFormOpenWithMessage() = runTest(dispatcher) {
        categories.deleteResult = Resource.Error(
            "Kategori tiket sudah memiliki pesanan sehingga tidak dapat dihapus. Nonaktifkan penjualannya saja.", 409,
        )
        val viewModel = createViewModel(idKategori = 2)
        advanceUntilIdle()

        viewModel.delete()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals((categories.deleteResult as Resource.Error).message, state.message)
        assertNull(state.finishedMessage)
        assertFalse(state.isDeleting)
    }

    // ===== Data & Fake =====

    private fun category(id: Long, nama: String, harga: Double, terjual: Int) = TicketCategory(
        idKategoriTiket = id, idEvent = 1, namaKategori = nama, harga = harga, kuota = 200, terjual = terjual,
        sisaKuota = 200 - terjual, maksPerPesanan = 4, mulaiJual = now.minusDays(7), akhirJual = start.minusDays(1),
        deskripsi = null, isActive = true, statusPenjualan = SalesStatus.DIJUAL,
    )

    private fun event() = Event(
        idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night", deskripsi = "", genre = "Rock",
        namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "", tanggalMulai = start,
        tanggalSelesai = start.withHour(23), posterUrl = null, status = EventStatus.PUBLISHED,
        hargaMulai = 250000.0, ratingRataRata = null, jumlahUlasan = 0,
        ticketCategories = listOf(category(1, "Presale", 250000.0, 0), category(2, "VIP", 750000.0, 2)),
    )

    private class FakeTicketCategoryRepository : TicketCategoryRepository {
        var created: TicketCategoryForm? = null
        var updated: TicketCategoryForm? = null
        var updatedId: Long? = null
        var saveError: Resource.Error? = null
        var deleteResult: Resource<String> = Resource.Success("Kategori tiket berhasil dihapus.")

        override suspend fun getCategories(idEvent: Long, query: String?, status: SalesStatus?): Resource<List<TicketCategory>> =
            throw UnsupportedOperationException()

        override suspend fun createCategory(idEvent: Long, form: TicketCategoryForm): Resource<TicketCategory> {
            saveError?.let { return it }
            created = form
            return Resource.Success(form.toCategory(9))
        }

        override suspend fun updateCategory(idKategoriTiket: Long, form: TicketCategoryForm): Resource<TicketCategory> {
            saveError?.let { return it }
            updatedId = idKategoriTiket
            updated = form
            return Resource.Success(form.toCategory(idKategoriTiket))
        }

        override suspend fun deleteCategory(idKategoriTiket: Long): Resource<String> = deleteResult

        private fun TicketCategoryForm.toCategory(id: Long) = TicketCategory(
            idKategoriTiket = id, idEvent = 1, namaKategori = namaKategori, harga = harga.toDouble(), kuota = kuota,
            terjual = 0, sisaKuota = kuota, maksPerPesanan = maksPerPesanan, mulaiJual = mulaiJual, akhirJual = akhirJual,
            deskripsi = deskripsi, isActive = isActive, statusPenjualan = SalesStatus.DIJUAL,
        )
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
