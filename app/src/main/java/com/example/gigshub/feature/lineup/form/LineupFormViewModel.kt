package com.example.gigshub.feature.lineup.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.SymbolFilter
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.LineupForm
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.domain.repository.LineupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime

data class LineupFormUiState(
    val isEdit: Boolean = false,
    /** Data event (jadwal + lineup lain) sedang diambil; dibutuhkan untuk aturan jadwal FR-20. */
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val eventTitle: String = "",
    val schedule: LineupScheduleContext? = null,
    /** Tanggal awal pemilih waktu: akhir lineup terakhir, atau awal event bila belum ada lineup. */
    val suggestedStart: LocalDateTime? = null,
    val input: LineupFormInput = LineupFormInput(),
    val errors: Map<LineupField, String> = emptyMap(),
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    /** Pesan Snackbar sekali tampil (mis. 409 saat hapus, atau gagal jaringan). */
    val message: String? = null,
    /** Terisi setelah simpan/hapus berhasil; layar kembali ke detail event dengan pesan ini. */
    val finishedMessage: String? = null,
) {
    val isBusy: Boolean get() = isSaving || isDeleting
}

/**
 * Formulir Tambah/Ubah Lineup dan Hapus Lineup (FR-19, FR-20, FR-22, FR-23).
 * Mode ubah bila argumen "idLineup" ada (rute EditLineup).
 */
class LineupFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val eventRepository: EventRepository,
    private val lineupRepository: LineupRepository,
) : ViewModel() {

    private val idEvent: Long = checkNotNull(savedStateHandle.get<Long>(ARG_ID_EVENT)) {
        "Argumen $ARG_ID_EVENT wajib ada pada rute formulir lineup."
    }
    private val idLineup: Long? = savedStateHandle.get<Long>(ARG_ID_LINEUP)

    private val _uiState = MutableStateFlow(LineupFormUiState(isEdit = idLineup != null))
    val uiState: StateFlow<LineupFormUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            when (val result = eventRepository.getEvent(idEvent)) {
                is Resource.Success -> _uiState.update { it.fillFrom(result.data) }
                is Resource.Error -> _uiState.update { it.copy(isLoading = false, loadError = result.message) }
            }
        }
    }

    /** Simbol pada nama artis, genre, panggung, dan deskripsi dibuang saat diketik atau ditempel, disertai pesan penjelasan. */
    fun onTextChange(field: LineupField, value: String) = _uiState.update { state ->
        val input = state.input
        val updated = when (field) {
            LineupField.NAMA_ARTIS -> input.copy(namaArtis = SymbolFilter.clean(value))
            LineupField.GENRE -> input.copy(genre = SymbolFilter.clean(value))
            LineupField.PANGGUNG -> input.copy(panggung = SymbolFilter.clean(value))
            // Hanya angka yang diterima pada kolom urutan tampil.
            LineupField.URUTAN_TAMPIL -> input.copy(urutanTampil = value.filter(Char::isDigit).take(3))
            LineupField.DESKRIPSI -> input.copy(deskripsi = SymbolFilter.clean(value))
            else -> input
        }
        // Setelah simbol dibuang, TextField bisa mengirim ulang teks yang sama; pesan dipertahankan sampai isinya berubah.
        val error = LineupFormValidator.symbolError(field, value) ?: state.errors[field].takeIf { updated == input }
        state.copy(input = updated, errors = if (error == null) state.errors - field else state.errors + (field to error))
    }

    /**
     * Mengubah waktu mulai; waktu selesai yang masih kosong diisi otomatis 1 jam setelahnya (paling lama sampai
     * event berakhir). Selama masih memakai isian otomatis itu, waktu selesai ikut bergeser.
     */
    fun onWaktuMulaiChange(value: LocalDateTime) = _uiState.update { state ->
        val lama = state.input
        val isAutomatic = lama.waktuSelesai == null ||
            lama.waktuSelesai == lama.waktuMulai?.let { automaticEnd(it, state.schedule) }
        val selesai = if (isAutomatic) automaticEnd(value, state.schedule) else lama.waktuSelesai
        state.copy(input = lama.copy(waktuMulai = value, waktuSelesai = selesai)).withScheduleErrors()
    }

    fun onWaktuSelesaiChange(value: LocalDateTime) = _uiState.update { state ->
        state.copy(input = state.input.copy(waktuSelesai = value)).withScheduleErrors()
    }

    private fun automaticEnd(mulai: LocalDateTime, schedule: LineupScheduleContext?): LocalDateTime {
        val satuJam = mulai.plusHours(1)
        val akhirEvent = schedule?.eventSelesai ?: return satuJam
        return if (akhirEvent.isAfter(mulai)) minOf(satuJam, akhirEvent) else satuJam
    }

    /** Waktu di luar jadwal event langsung diberi pesan setelah dipilih, tanpa menunggu tombol Simpan. */
    private fun LineupFormUiState.withScheduleErrors() = copy(
        errors = errors - LineupField.WAKTU_MULAI - LineupField.WAKTU_SELESAI +
            schedule?.let { LineupFormValidator.scheduleErrors(input.waktuMulai, input.waktuSelesai, it) }.orEmpty(),
    )

    fun save() {
        val state = _uiState.value
        val schedule = state.schedule
        if (state.isBusy || schedule == null) return

        val errors = LineupFormValidator.validate(state.input, schedule)
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(errors = errors, message = "Periksa kembali data yang belum sesuai.") }
            return
        }

        val form = state.input.toLineupForm()
        _uiState.update { it.copy(isSaving = true, message = null) }
        viewModelScope.launch {
            val result = if (idLineup == null) {
                lineupRepository.createLineup(idEvent, form)
            } else {
                lineupRepository.updateLineup(idLineup, form)
            }
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(
                        isSaving = false,
                        finishedMessage = if (idLineup == null) "Lineup berhasil ditambahkan." else "Lineup berhasil diperbarui.",
                    )
                    // Error 422 (mis. jadwal bentrok) ditampilkan pada kolomnya; isian tetap utuh (NFR-10).
                    is Resource.Error -> it.copy(
                        isSaving = false,
                        errors = result.fieldErrors.mapNotNull { (key, msg) -> LineupField.fromApiKey(key)?.let { f -> f to msg } }.toMap(),
                        message = result.message,
                    )
                }
            }
        }
    }

    /** Dipanggil setelah Organizer menyetujui dialog konfirmasi (NFR-06). */
    fun delete() {
        val id = idLineup ?: return
        if (_uiState.value.isBusy) return

        _uiState.update { it.copy(isDeleting = true, message = null) }
        viewModelScope.launch {
            _uiState.update {
                when (val result = lineupRepository.deleteLineup(id)) {
                    is Resource.Success -> it.copy(isDeleting = false, finishedMessage = result.data)
                    // 409: lineup pada event yang sudah SELESAI tidak dapat dihapus.
                    is Resource.Error -> it.copy(isDeleting = false, message = result.message)
                }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    private fun LineupFormUiState.fillFrom(event: Event): LineupFormUiState {
        val others = event.lineups.filter { it.idLineup != idLineup }
        val loaded = copy(
            isLoading = false,
            loadError = null,
            eventTitle = event.judul,
            schedule = LineupScheduleContext(event.tanggalMulai, event.tanggalSelesai, others),
            suggestedStart = others.maxOfOrNull { it.waktuSelesai } ?: event.tanggalMulai,
        )

        if (idLineup == null) {
            // Tambah: urutan berikutnya dan panggung lineup terakhir sebagai isian awal.
            return loaded.copy(
                input = LineupFormInput(
                    panggung = others.maxByOrNull { it.waktuSelesai }?.panggung.orEmpty(),
                    urutanTampil = ((others.maxOfOrNull { it.urutanTampil } ?: 0) + 1).toString(),
                ),
            )
        }

        val lineup = event.lineups.firstOrNull { it.idLineup == idLineup }
            ?: return loaded.copy(loadError = "Lineup tidak ditemukan. Mungkin sudah dihapus.")
        return loaded.copy(
            input = LineupFormInput(
                namaArtis = lineup.namaArtis,
                genre = lineup.genre,
                panggung = lineup.panggung,
                waktuMulai = lineup.waktuMulai,
                waktuSelesai = lineup.waktuSelesai,
                urutanTampil = lineup.urutanTampil.toString(),
                deskripsi = lineup.deskripsi.orEmpty(),
            ),
        )
    }

    private fun LineupFormInput.toLineupForm() = LineupForm(
        namaArtis = namaArtis,
        genre = genre,
        panggung = panggung,
        waktuMulai = requireNotNull(waktuMulai),
        waktuSelesai = requireNotNull(waktuSelesai),
        urutanTampil = urutanTampil.trim().toInt(),
        deskripsi = deskripsi,
    )

    companion object {
        /** Nama argumen pada Route.CreateLineup / Route.EditLineup (type-safe navigation). */
        const val ARG_ID_EVENT = "idEvent"
        const val ARG_ID_LINEUP = "idLineup"
    }
}
