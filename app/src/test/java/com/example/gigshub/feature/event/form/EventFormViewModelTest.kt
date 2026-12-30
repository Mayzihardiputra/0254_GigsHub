package com.example.gigshub.feature.event.form

import androidx.lifecycle.SavedStateHandle
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.CatalogFilterOptions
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class EventFormViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val now = LocalDateTime.of(2026, 12, 18, 12, 0)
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

    private fun createViewModel(idEvent: Long? = null) = EventFormViewModel(
        savedStateHandle = SavedStateHandle(idEvent?.let { mapOf(EventFormViewModel.ARG_ID_EVENT to it) }.orEmpty()),
        eventRepository = repository,
        now = { now },
    )

    private fun EventFormViewModel.fillValidForm() {
        onTextChange(EventField.JUDUL, "Jakarta Rock Night")
        onTextChange(EventField.DESKRIPSI, "Konser rock tahunan.")
        onTextChange(EventField.GENRE, "Rock")
        onTextChange(EventField.NAMA_VENUE, "Istora Senayan")
        onTextChange(EventField.KOTA, "Jakarta")
        onTextChange(EventField.ALAMAT_VENUE, "Jl. Pintu Satu")
        onTanggalMulaiChange(LocalDateTime.of(2027, 1, 10, 18, 0))
    }

    @Test
    fun create_invalidForm_showsErrorsWithoutCallingServer() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.save()
        advanceUntilIdle()

        assertEquals("Judul wajib diisi.", viewModel.uiState.value.errors[EventField.JUDUL])
        assertNull(repository.created)
    }

    @Test
    fun create_validForm_sendsDraftAndFinishes() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.fillValidForm()

        // Tanggal selesai terisi otomatis 3 jam setelah tanggal mulai.
        assertEquals(LocalDateTime.of(2027, 1, 10, 21, 0), viewModel.uiState.value.input.tanggalSelesai)

        viewModel.save()
        advanceUntilIdle()

        assertEquals(EventStatus.DRAFT, repository.created!!.status)
        assertEquals("Event berhasil ditambahkan.", viewModel.uiState.value.finishedMessage)
    }

    @Test
    fun typingSymbols_removesThemAndExplainsWhy() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.onTextChange(EventField.JUDUL, "Rock 2027!")
        assertEquals("Rock 2027", viewModel.uiState.value.input.judul)
        assertEquals("Judul tidak boleh memakai simbol !@#\$%^&*().", viewModel.uiState.value.errors[EventField.JUDUL])

        // TextField mengirim ulang teks yang sama: pesan tetap ada, lalu hilang setelah isinya berubah.
        viewModel.onTextChange(EventField.JUDUL, "Rock 2027")
        assertTrue(EventField.JUDUL in viewModel.uiState.value.errors)
        viewModel.onTextChange(EventField.JUDUL, "Rock 2027 A")
        assertFalse(EventField.JUDUL in viewModel.uiState.value.errors)

        viewModel.onTextChange(EventField.NAMA_VENUE, "Hall (3)")
        viewModel.onTextChange(EventField.KOTA, "Jakarta*")
        viewModel.onTextChange(EventField.ALAMAT_VENUE, "Jl. Satu #1, RT 01/RW 02")
        with(viewModel.uiState.value) {
            assertEquals("Hall 3", input.namaVenue)
            assertEquals("Jakarta", input.kota)
            assertEquals("Jl. Satu 1, RT 01/RW 02", input.alamatVenue)
            assertEquals(setOf(EventField.NAMA_VENUE, EventField.KOTA, EventField.ALAMAT_VENUE), errors.keys)
        }

        // URL poster boleh memuat simbol seperti & dan %.
        viewModel.onTextChange(EventField.POSTER_URL, "https://a.id/p.jpg?x=1&y=%20")
        assertEquals("https://a.id/p.jpg?x=1&y=%20", viewModel.uiState.value.input.posterUrl)
    }

    @Test
    fun pickingInvalidDates_showsErrorsImmediately() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.onTanggalMulaiChange(now.minusHours(1))
        assertEquals(
            "Tanggal mulai harus setelah waktu sekarang.",
            viewModel.uiState.value.errors[EventField.TANGGAL_MULAI],
        )

        viewModel.onTanggalMulaiChange(now.plusDays(1))
        assertTrue(viewModel.uiState.value.errors.isEmpty())
        assertEquals(now.plusDays(1).plusHours(3), viewModel.uiState.value.input.tanggalSelesai)

        viewModel.onTanggalSelesaiChange(now.plusDays(16))
        assertEquals(
            "Tanggal selesai maksimal 14 hari setelah tanggal mulai.",
            viewModel.uiState.value.errors[EventField.TANGGAL_SELESAI],
        )

        // Tanggal selesai pilihan sendiri tidak ikut bergeser; pesannya hilang setelah jaraknya sesuai.
        viewModel.onTanggalMulaiChange(now.plusDays(3))
        assertEquals(now.plusDays(16), viewModel.uiState.value.input.tanggalSelesai)
        assertTrue(viewModel.uiState.value.errors.isEmpty())
    }

    @Test
    fun create_serverValidationErrorIsShownOnField() = runTest(dispatcher) {
        repository.saveError = Resource.Error(
            message = "Data yang dikirim tidak valid.",
            code = 422,
            fieldErrors = mapOf("tanggal_mulai" to "Tanggal mulai harus setelah waktu sekarang."),
        )
        val viewModel = createViewModel()
        viewModel.fillValidForm()

        viewModel.save()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Tanggal mulai harus setelah waktu sekarang.", state.errors[EventField.TANGGAL_MULAI])
        assertEquals("Data yang dikirim tidak valid.", state.message)
        assertEquals("Jakarta Rock Night", state.input.judul) // isian formulir tetap utuh
        assertNull(state.finishedMessage)
    }

    @Test
    fun edit_loadsEventAndLimitsStatusOptions() = runTest(dispatcher) {
        val viewModel = createViewModel(idEvent = 1)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isEdit)
        assertEquals("Jakarta Rock Night 2026", state.input.judul)
        assertEquals(EventStatus.PUBLISHED, state.status)
        assertEquals(listOf(EventStatus.PUBLISHED, EventStatus.SELESAI, EventStatus.DIBATALKAN), state.statusOptions)

        viewModel.onStatusChange(EventStatus.DRAFT) // tidak diizinkan dari PUBLISHED
        assertEquals(EventStatus.PUBLISHED, viewModel.uiState.value.status)

        viewModel.onStatusChange(EventStatus.DIBATALKAN)
        viewModel.save()
        advanceUntilIdle()

        assertEquals(1L, repository.updatedId)
        assertEquals(EventStatus.DIBATALKAN, repository.updated!!.status)
        assertEquals("Event berhasil diperbarui.", viewModel.uiState.value.finishedMessage)
    }

    @Test
    fun delete_conflictShowsMessageAndStaysOnForm() = runTest(dispatcher) {
        repository.deleteError = Resource.Error(
            "Event memiliki pesanan aktif sehingga tidak dapat dihapus. Ubah status event menjadi DIBATALKAN.", 409,
        )
        val viewModel = createViewModel(idEvent = 1)
        advanceUntilIdle()

        viewModel.delete()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(repository.deleteError!!.message, state.message)
        assertNull(state.finishedMessage)
        assertFalse(state.isDeleting)
    }

    @Test
    fun delete_successFinishes() = runTest(dispatcher) {
        val viewModel = createViewModel(idEvent = 1)
        advanceUntilIdle()

        viewModel.delete()
        advanceUntilIdle()

        assertEquals("Event berhasil dihapus.", viewModel.uiState.value.finishedMessage)
        assertTrue(viewModel.uiState.value.wasDeleted)
    }

    // ===== Fake =====

    private class FakeEventRepository : EventRepository {
        var created: EventForm? = null
        var updated: EventForm? = null
        var updatedId: Long? = null
        var saveError: Resource.Error? = null
        var deleteError: Resource.Error? = null

        private val existing = Event(
            idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night 2026", deskripsi = "Konser rock.", genre = "Rock",
            namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "Jl. Pintu Satu",
            tanggalMulai = LocalDateTime.of(2026, 12, 20, 18, 0), tanggalSelesai = LocalDateTime.of(2026, 12, 20, 23, 0),
            posterUrl = null, status = EventStatus.PUBLISHED, hargaMulai = null, ratingRataRata = null, jumlahUlasan = 0,
        )

        override suspend fun getEvent(idEvent: Long): Resource<Event> = Resource.Success(existing)

        override suspend fun createEvent(form: EventForm): Resource<Event> {
            saveError?.let { return it }
            created = form
            return Resource.Success(existing.copy(idEvent = 2, judul = form.judul, status = form.status))
        }

        override suspend fun updateEvent(idEvent: Long, form: EventForm): Resource<Event> {
            saveError?.let { return it }
            updatedId = idEvent
            updated = form
            return Resource.Success(existing.copy(status = form.status))
        }

        override suspend fun deleteEvent(idEvent: Long): Resource<String> =
            deleteError ?: Resource.Success("Event berhasil dihapus.")

        override suspend fun getCatalog(query: String?, genre: String?, kota: String?, page: Int): Resource<PagedResult<Event>> =
            throw UnsupportedOperationException()

        override suspend fun getCatalogFilters(): Resource<CatalogFilterOptions> =
            throw UnsupportedOperationException()

        override suspend fun getMyEvents(query: String?, status: EventStatus?, page: Int): Resource<PagedResult<Event>> =
            throw UnsupportedOperationException()
    }
}
