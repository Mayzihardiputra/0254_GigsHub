package com.example.gigshub.feature.ticket.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.SymbolFilter
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.TicketCategoryForm
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.domain.repository.TicketCategoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

data class TicketCategoryFormUiState(
    val isEdit: Boolean = false,
    /** Data event (tanggal mulai + kategori lain) sedang diambil; dibutuhkan untuk aturan FR-26/FR-28. */
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val eventTitle: String = "",
    val rules: TicketCategoryRules? = null,
    val input: TicketCategoryFormInput = TicketCategoryFormInput(),
    val errors: Map<TicketCategoryField, String> = emptyMap(),
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    /** Pesan Snackbar sekali tampil (mis. 409 saat hapus, atau gagal jaringan). */
    val message: String? = null,
    /** Terisi setelah simpan/hapus berhasil; layar kembali ke detail event dengan pesan ini. */
    val finishedMessage: String? = null,
) {
    val isBusy: Boolean get() = isSaving || isDeleting

    /** Tiket yang sudah terjual mengunci harga (FR-28); backend tetap memeriksa pesanan yang belum dibayar. */
    val isHargaLocked: Boolean get() = isEdit && (rules?.terjual ?: 0) > 0
}

/**
 * Formulir Tambah/Ubah Kategori Tiket dan Hapus Kategori Tiket (FR-25, FR-26, FR-28, FR-29).
 * Mode ubah bila argumen "idKategoriTiket" ada (rute EditTicketCategory).
 */
class TicketCategoryFormViewModel(
    savedStateHandle: SavedStateHandle,
    private val eventRepository: EventRepository,
    private val ticketCategoryRepository: TicketCategoryRepository,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : ViewModel() {

    private val idEvent: Long = checkNotNull(savedStateHandle.get<Long>(ARG_ID_EVENT)) {
        "Argumen $ARG_ID_EVENT wajib ada pada rute formulir kategori tiket."
    }
    private val idKategoriTiket: Long? = savedStateHandle.get<Long>(ARG_ID_KATEGORI_TIKET)

    private val _uiState = MutableStateFlow(TicketCategoryFormUiState(isEdit = idKategoriTiket != null))
    val uiState: StateFlow<TicketCategoryFormUiState> = _uiState.asStateFlow()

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

    /** Simbol pada nama dan deskripsi dibuang saat diketik atau ditempel, disertai pesan penjelasan. */
    fun onTextChange(field: TicketCategoryField, value: String) = _uiState.update { state ->
        val input = state.input
        val updated = when (field) {
            TicketCategoryField.NAMA_KATEGORI -> input.copy(namaKategori = SymbolFilter.clean(value))
            // Kolom angka hanya menerima digit; panjang dibatasi sesuai nilai maksimal backend.
            TicketCategoryField.HARGA -> input.copy(harga = value.digitsOnly(10))
            TicketCategoryField.KUOTA -> input.copy(kuota = value.digitsOnly(7))
            TicketCategoryField.MAKS_PER_PESANAN -> input.copy(maksPerPesanan = value.digitsOnly(2))
            TicketCategoryField.DESKRIPSI -> input.copy(deskripsi = SymbolFilter.clean(value))
            else -> input
        }
        // Setelah simbol dibuang, TextField bisa mengirim ulang teks yang sama; pesan dipertahankan sampai isinya berubah.
        val error = TicketCategoryFormValidator.symbolError(field, value) ?: state.errors[field].takeIf { updated == input }
        state.copy(input = updated, errors = if (error == null) state.errors - field else state.errors + (field to error))
    }

    fun onMulaiJualChange(value: LocalDateTime) = _uiState.update { state ->
        state.copy(
            input = state.input.copy(mulaiJual = value),
            errors = state.errors - TicketCategoryField.MULAI_JUAL - TicketCategoryField.AKHIR_JUAL,
        )
    }

    fun onAkhirJualChange(value: LocalDateTime) = _uiState.update { state ->
        state.copy(
            input = state.input.copy(akhirJual = value),
            errors = state.errors - TicketCategoryField.MULAI_JUAL - TicketCategoryField.AKHIR_JUAL,
        )
    }

    fun onActiveChange(value: Boolean) = _uiState.update { it.copy(input = it.input.copy(isActive = value)) }

    fun save() {
        val state = _uiState.value
        val rules = state.rules
        if (state.isBusy || rules == null) return

        val errors = TicketCategoryFormValidator.validate(state.input, rules, now().toLocalDate())
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(errors = errors, message = "Periksa kembali data yang belum sesuai.") }
            return
        }

        val form = state.input.toForm()
        _uiState.update { it.copy(isSaving = true, message = null) }
        viewModelScope.launch {
            val result = if (idKategoriTiket == null) {
                ticketCategoryRepository.createCategory(idEvent, form)
            } else {
                ticketCategoryRepository.updateCategory(idKategoriTiket, form)
            }
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(
                        isSaving = false,
                        finishedMessage = if (idKategoriTiket == null) {
                            "Kategori tiket berhasil ditambahkan."
                        } else {
                            "Kategori tiket berhasil diperbarui."
                        },
                    )
                    // Error 422 (mis. harga terkunci karena pesanan) ditampilkan pada kolomnya; isian tetap utuh (NFR-10).
                    is Resource.Error -> it.copy(
                        isSaving = false,
                        errors = result.fieldErrors
                            .mapNotNull { (key, msg) -> TicketCategoryField.fromApiKey(key)?.let { f -> f to msg } }
                            .toMap(),
                        message = result.message,
                    )
                }
            }
        }
    }

    /** Dipanggil setelah Organizer menyetujui dialog konfirmasi (NFR-06). */
    fun delete() {
        val id = idKategoriTiket ?: return
        if (_uiState.value.isBusy) return

        _uiState.update { it.copy(isDeleting = true, message = null) }
        viewModelScope.launch {
            _uiState.update {
                when (val result = ticketCategoryRepository.deleteCategory(id)) {
                    is Resource.Success -> it.copy(isDeleting = false, finishedMessage = result.data)
                    // 409: kategori sudah memiliki pesanan; pesan backend menyarankan menonaktifkan penjualan.
                    is Resource.Error -> it.copy(isDeleting = false, message = result.message)
                }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }

    private fun TicketCategoryFormUiState.fillFrom(event: Event): TicketCategoryFormUiState {
        val others = event.ticketCategories.filter { it.idKategoriTiket != idKategoriTiket }
        val base = copy(isLoading = false, loadError = null, eventTitle = event.judul)

        if (idKategoriTiket == null) {
            // Tambah: penjualan dibuka sekarang dan ditutup saat event dimulai (masih bisa diubah).
            return base.copy(
                rules = TicketCategoryRules(event.tanggalMulai, others.map { it.namaKategori }),
                input = TicketCategoryFormInput(
                    mulaiJual = now().truncatedTo(ChronoUnit.HOURS),
                    akhirJual = event.tanggalMulai,
                ),
            )
        }

        val category = event.ticketCategories.firstOrNull { it.idKategoriTiket == idKategoriTiket }
            ?: return base.copy(loadError = "Kategori tiket tidak ditemukan. Mungkin sudah dihapus.")
        return base.copy(
            rules = TicketCategoryRules(
                eventMulai = event.tanggalMulai,
                otherNames = others.map { it.namaKategori },
                terjual = category.terjual,
                savedMulaiJual = category.mulaiJual,
            ),
            input = TicketCategoryFormInput(
                namaKategori = category.namaKategori,
                harga = category.harga.toLong().toString(),
                kuota = category.kuota.toString(),
                maksPerPesanan = category.maksPerPesanan.toString(),
                mulaiJual = category.mulaiJual,
                akhirJual = category.akhirJual,
                deskripsi = category.deskripsi.orEmpty(),
                isActive = category.isActive,
            ),
        )
    }

    private fun TicketCategoryFormInput.toForm() = TicketCategoryForm(
        namaKategori = namaKategori,
        harga = harga.trim().toLong(),
        kuota = kuota.trim().toInt(),
        maksPerPesanan = maksPerPesanan.trim().toInt(),
        mulaiJual = requireNotNull(mulaiJual),
        akhirJual = requireNotNull(akhirJual),
        deskripsi = deskripsi,
        isActive = isActive,
    )

    private fun String.digitsOnly(maxLength: Int) = filter(Char::isDigit).take(maxLength)

    companion object {
        /** Nama argumen pada Route.CreateTicketCategory / Route.EditTicketCategory (type-safe navigation). */
        const val ARG_ID_EVENT = "idEvent"
        const val ARG_ID_KATEGORI_TIKET = "idKategoriTiket"
    }
}
