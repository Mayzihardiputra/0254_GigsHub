package com.example.gigshub.feature.event.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.SymbolFilter
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.repository.EventRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime

data class EventFormUiState(
    val isEdit: Boolean = false,
    /** Edit: data event sedang diambil dari server. */
    val isLoadingEvent: Boolean = false,
    val loadError: String? = null,
    val input: EventFormInput = EventFormInput(),
    /** Jadwal tersimpan di server (mode ubah); tanggal yang tidak diubah tetap diterima. */
    val savedSchedule: EventSchedule? = null,
    val status: EventStatus = EventStatus.DRAFT,
    /** Status yang boleh dipilih: DRAFT/PUBLISHED saat tambah, transisi FR-15 saat ubah. */
    val statusOptions: List<EventStatus> = EventStatus.forNewEvent,
    val errors: Map<EventField, String> = emptyMap(),
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    /** Pesan Snackbar sekali tampil (mis. 409 saat hapus, atau gagal jaringan). */
    val message: String? = null,
    /** Terisi setelah simpan/hapus berhasil; layar kembali ke Kelola Event dengan pesan ini. */
    val finishedMessage: String? = null,
    /** true bila selesai karena event dihapus: layar detail event tidak lagi bisa dibuka. */
    val wasDeleted: Boolean = false,
) {
    val isBusy: Boolean get() = isSaving || isDeleting
}

/**
 * Formulir Tambah/Ubah Event dan Hapus Event (FR-11, FR-12, FR-15, FR-16).
 * Mode ubah bila argumen navigasi "idEvent" ada (rute EditEvent); tanpa argumen = mode tambah.
 */
class EventFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val eventRepository: EventRepository,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : ViewModel() {

    private val idEvent: Long? = savedStateHandle.get<Long>(ARG_ID_EVENT)

    private val _uiState = MutableStateFlow(EventFormUiState(isEdit = idEvent != null))
    val uiState: StateFlow<EventFormUiState> = _uiState.asStateFlow()

    init {
        if (idEvent != null) loadEvent()
    }

    fun loadEvent() {
        val id = idEvent ?: return
        _uiState.update { it.copy(isLoadingEvent = true, loadError = null) }
        viewModelScope.launch {
            when (val result = eventRepository.getEvent(id)) {
                is Resource.Success -> _uiState.update { it.fillFrom(result.data) }
                is Resource.Error -> _uiState.update { it.copy(isLoadingEvent = false, loadError = result.message) }
            }
        }
    }

    /** Simbol pada informasi dan lokasi event dibuang saat diketik atau ditempel, disertai pesan penjelasan. */
    fun onTextChange(field: EventField, typed: String) = _uiState.update { state ->
        val input = state.input
        val value = if (EventFormValidator.isSymbolFree(field)) SymbolFilter.clean(typed) else typed
        val updated = when (field) {
            EventField.JUDUL -> input.copy(judul = value)
            EventField.DESKRIPSI -> input.copy(deskripsi = value)
            EventField.GENRE -> input.copy(genre = value)
            EventField.NAMA_VENUE -> input.copy(namaVenue = value)
            EventField.KOTA -> input.copy(kota = value)
            EventField.ALAMAT_VENUE -> input.copy(alamatVenue = value)
            EventField.POSTER_URL -> input.copy(posterUrl = value)
            else -> input
        }
        // Setelah simbol dibuang, TextField bisa mengirim ulang teks yang sama; pesan dipertahankan sampai isinya berubah.
        val error = EventFormValidator.symbolError(field, typed) ?: state.errors[field].takeIf { updated == input }
        state.copy(input = updated, errors = if (error == null) state.errors - field else state.errors + (field to error))
    }

    /**
     * Mengubah tanggal mulai; tanggal selesai yang masih kosong diisi otomatis 3 jam setelahnya.
     * Selama masih memakai jarak otomatis itu, tanggal selesai ikut bergeser; pilihan Organizer sendiri tidak diubah.
     */
    fun onTanggalMulaiChange(value: LocalDateTime) = _uiState.update { state ->
        val lama = state.input
        val isAutomatic = lama.tanggalSelesai == null || lama.tanggalSelesai == lama.tanggalMulai?.plusHours(3)
        val selesai = if (isAutomatic) value.plusHours(3) else lama.tanggalSelesai
        state.copy(input = state.input.copy(tanggalMulai = value, tanggalSelesai = selesai)).withScheduleErrors()
    }

    fun onTanggalSelesaiChange(value: LocalDateTime) = _uiState.update { state ->
        state.copy(input = state.input.copy(tanggalSelesai = value)).withScheduleErrors()
    }

    /** Jadwal yang salah langsung diberi pesan setelah dipilih, tanpa menunggu tombol Simpan. */
    private fun EventFormUiState.withScheduleErrors() = copy(
        errors = errors - EventField.TANGGAL_MULAI - EventField.TANGGAL_SELESAI +
            EventFormValidator.scheduleErrors(input.tanggalMulai, input.tanggalSelesai, now(), savedSchedule),
    )

    fun onStatusChange(status: EventStatus) = _uiState.update { state ->
        if (status in state.statusOptions) state.copy(status = status, errors = state.errors - EventField.STATUS) else state
    }

    fun save() {
        val state = _uiState.value
        if (state.isBusy || state.isLoadingEvent) return

        val errors = EventFormValidator.validate(state.input, now(), state.savedSchedule)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(errors = errors, message = "Periksa kembali data yang belum sesuai.") }
            return
        }

        val form = state.toEventForm()
        _uiState.update { it.copy(isSaving = true, message = null) }
        viewModelScope.launch {
            val result = if (idEvent == null) eventRepository.createEvent(form) else eventRepository.updateEvent(idEvent, form)
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(
                        isSaving = false,
                        finishedMessage = if (idEvent == null) "Event berhasil ditambahkan." else "Event berhasil diperbarui.",
                    )
                    // Error 422 dari backend ditampilkan pada kolom yang bersangkutan; data formulir tetap utuh (NFR-10).
                    is Resource.Error -> it.copy(
                        isSaving = false,
                        errors = result.fieldErrors.mapNotNull { (key, msg) -> EventField.fromApiKey(key)?.let { f -> f to msg } }.toMap(),
                        message = result.message,
                    )
                }
            }
        }
    }

    /** Dipanggil setelah Organizer menyetujui dialog konfirmasi (NFR-06). */
    fun delete() {
        val id = idEvent ?: return
        if (_uiState.value.isBusy) return

        _uiState.update { it.copy(isDeleting = true, message = null) }
        viewModelScope.launch {
            _uiState.update {
                when (val result = eventRepository.deleteEvent(id)) {
                    is Resource.Success -> it.copy(isDeleting = false, finishedMessage = result.data, wasDeleted = true)
                    // 409: event memiliki pesanan aktif; pesan backend menyarankan status DIBATALKAN.
                    is Resource.Error -> it.copy(isDeleting = false, message = result.message)
                }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    private fun EventFormUiState.fillFrom(event: Event) = copy(
        isLoadingEvent = false,
        loadError = null,
        input = EventFormInput(
            judul = event.judul,
            deskripsi = event.deskripsi,
            genre = event.genre,
            namaVenue = event.namaVenue,
            kota = event.kota,
            alamatVenue = event.alamatVenue,
            tanggalMulai = event.tanggalMulai,
            tanggalSelesai = event.tanggalSelesai,
            posterUrl = event.posterUrl.orEmpty(),
        ),
        savedSchedule = EventSchedule(event.tanggalMulai, event.tanggalSelesai),
        status = event.status,
        statusOptions = event.status.allowedNextStatuses(),
    )

    private fun EventFormUiState.toEventForm() = EventForm(
        judul = input.judul,
        deskripsi = input.deskripsi,
        genre = input.genre,
        namaVenue = input.namaVenue,
        kota = input.kota,
        alamatVenue = input.alamatVenue,
        tanggalMulai = requireNotNull(input.tanggalMulai),
        tanggalSelesai = requireNotNull(input.tanggalSelesai),
        posterUrl = input.posterUrl,
        status = status,
    )

    companion object {
        /** Nama argumen pada Route.EditEvent; type-safe navigation menyimpannya di SavedStateHandle. */
        const val ARG_ID_EVENT = "idEvent"
    }
}
