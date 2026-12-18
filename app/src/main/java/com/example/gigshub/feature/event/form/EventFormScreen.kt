package com.example.gigshub.feature.event.form

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.ui.components.DateTimeField
import com.example.gigshub.core.ui.components.ErrorView
import com.example.gigshub.core.ui.components.GigsHubTextField
import com.example.gigshub.core.ui.components.LoadingButton
import com.example.gigshub.core.ui.components.LoadingView
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.EventStatus
import java.time.LocalDateTime

/** Formulir Tambah/Ubah Event + Hapus Event (FR-11, FR-12, FR-15, FR-16). */
@Composable
fun EventFormScreen(
    onBack: () -> Unit,
    /** Simpan/hapus berhasil: kembali ke Kelola Event sambil membawa pesan untuk Snackbar. */
    onFinished: (message: String) -> Unit,
    viewModel: EventFormViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.finishedMessage) {
        uiState.finishedMessage?.let(onFinished)
    }

    EventFormContent(
        uiState = uiState,
        onBack = onBack,
        onTextChange = viewModel::onTextChange,
        onTanggalMulaiChange = viewModel::onTanggalMulaiChange,
        onTanggalSelesaiChange = viewModel::onTanggalSelesaiChange,
        onStatusChange = viewModel::onStatusChange,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onRetryLoad = viewModel::loadEvent,
        onMessageShown = viewModel::onMessageShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventFormContent(
    uiState: EventFormUiState,
    onBack: () -> Unit,
    onTextChange: (EventField, String) -> Unit,
    onTanggalMulaiChange: (LocalDateTime) -> Unit,
    onTanggalSelesaiChange: (LocalDateTime) -> Unit,
    onStatusChange: (EventStatus) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onRetryLoad: () -> Unit,
    onMessageShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            onMessageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (uiState.isEdit) "Ubah Event" else "Tambah Event") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when {
            uiState.isLoadingEvent -> LoadingView(contentModifier)
            uiState.loadError != null -> ErrorView(uiState.loadError, onRetry = onRetryLoad, modifier = contentModifier)
            else -> FormFields(
                uiState = uiState,
                modifier = contentModifier,
                onTextChange = onTextChange,
                onTanggalMulaiChange = onTanggalMulaiChange,
                onTanggalSelesaiChange = onTanggalSelesaiChange,
                onStatusChange = onStatusChange,
                onSave = onSave,
                onDeleteClick = { showDeleteDialog = true },
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Hapus event ini?") },
            text = {
                Text(
                    "Event \"${uiState.input.judul}\" akan dihapus dari daftar dan katalog. " +
                        "Event yang masih memiliki pesanan aktif tidak dapat dihapus."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Batal") } },
        )
    }
}

@Composable
private fun FormFields(
    uiState: EventFormUiState,
    modifier: Modifier,
    onTextChange: (EventField, String) -> Unit,
    onTanggalMulaiChange: (LocalDateTime) -> Unit,
    onTanggalSelesaiChange: (LocalDateTime) -> Unit,
    onStatusChange: (EventStatus) -> Unit,
    onSave: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val input = uiState.input
    val errors = uiState.errors
    val enabled = !uiState.isBusy

    @Composable
    fun TextInput(field: EventField, label: String, value: String, placeholder: String? = null,
                  keyboardType: KeyboardType = KeyboardType.Text) {
        GigsHubTextField(
            value = value,
            onValueChange = { onTextChange(field, it) },
            label = label,
            error = errors[field],
            placeholder = placeholder,
            keyboardType = keyboardType,
            enabled = enabled,
        )
    }

    Column(
        modifier = modifier
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SectionTitle("Informasi Event")
        TextInput(EventField.JUDUL, "Judul event", input.judul, "Contoh: Jakarta Rock Night 2027")
        OutlinedTextField(
            value = input.deskripsi,
            onValueChange = { onTextChange(EventField.DESKRIPSI, it) },
            label = { Text("Deskripsi") },
            isError = errors[EventField.DESKRIPSI] != null,
            supportingText = errors[EventField.DESKRIPSI]?.let { { Text(it) } },
            minLines = 3,
            maxLines = 6,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Default),
            modifier = Modifier.fillMaxWidth(),
        )
        TextInput(EventField.GENRE, "Genre", input.genre, "Contoh: Rock, Pop, Jazz")
        TextInput(EventField.POSTER_URL, "URL poster (opsional)", input.posterUrl, "https://...", KeyboardType.Uri)

        SectionTitle("Lokasi")
        TextInput(EventField.NAMA_VENUE, "Nama venue", input.namaVenue, "Contoh: Istora Senayan")
        TextInput(EventField.KOTA, "Kota", input.kota, "Contoh: Jakarta")
        TextInput(EventField.ALAMAT_VENUE, "Alamat venue", input.alamatVenue)

        SectionTitle("Jadwal")
        DateTimeField(
            label = "Tanggal & jam mulai",
            value = input.tanggalMulai,
            onValueChange = onTanggalMulaiChange,
            error = errors[EventField.TANGGAL_MULAI],
            enabled = enabled,
        )
        DateTimeField(
            label = "Tanggal & jam selesai",
            value = input.tanggalSelesai,
            onValueChange = onTanggalSelesaiChange,
            error = errors[EventField.TANGGAL_SELESAI],
            enabled = enabled,
        )

        SectionTitle("Status")
        StatusSelector(uiState, onStatusChange, enabled)

        Spacer(Modifier.height(8.dp))
        LoadingButton(text = "Simpan", isLoading = uiState.isSaving, onClick = onSave)

        if (uiState.isEdit) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            OutlinedButton(
                onClick = onDeleteClick,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                if (uiState.isDeleting) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Text("Hapus Event")
                }
            }
        }
    }
}

@Composable
private fun StatusSelector(uiState: EventFormUiState, onStatusChange: (EventStatus) -> Unit, enabled: Boolean) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        uiState.statusOptions.forEach { status ->
            FilterChip(
                selected = uiState.status == status,
                onClick = { onStatusChange(status) },
                label = { Text(status.label) },
                enabled = enabled,
            )
        }
    }
    val hint = when {
        uiState.statusOptions.size == 1 -> "Event yang sudah ${uiState.status.label.lowercase()} tidak dapat diubah statusnya."
        uiState.status == EventStatus.DRAFT -> "Draf belum tampil di katalog penonton."
        uiState.status == EventStatus.PUBLISHED -> "Event tampil di katalog dan tiketnya dapat dibeli."
        uiState.status == EventStatus.SELESAI -> "Event telah berlangsung; penonton dapat menulis ulasan."
        else -> "Event dibatalkan; tiket tidak dapat dibeli lagi."
    }
    Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    uiState.errors[EventField.STATUS]?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun EventFormPreview() {
    GigsHubTheme {
        EventFormContent(
            uiState = EventFormUiState(
                isEdit = true,
                input = EventFormInput(judul = "Jakarta Rock Night", tanggalMulai = LocalDateTime.of(2027, 1, 10, 18, 0)),
                status = EventStatus.PUBLISHED,
                statusOptions = EventStatus.PUBLISHED.allowedNextStatuses(),
                errors = mapOf(EventField.GENRE to "Genre wajib diisi."),
            ),
            onBack = {}, onTextChange = { _, _ -> }, onTanggalMulaiChange = {}, onTanggalSelesaiChange = {},
            onStatusChange = {}, onSave = {}, onDelete = {}, onRetryLoad = {}, onMessageShown = {},
        )
    }
}
