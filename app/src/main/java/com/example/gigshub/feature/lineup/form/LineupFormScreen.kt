package com.example.gigshub.feature.lineup.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.ui.components.ConfirmDeleteDialog
import com.example.gigshub.core.ui.components.DateTimeField
import com.example.gigshub.core.ui.components.DeleteButton
import com.example.gigshub.core.ui.components.ErrorView
import com.example.gigshub.core.ui.components.FormSectionTitle
import com.example.gigshub.core.ui.components.GigsHubTextField
import com.example.gigshub.core.ui.components.LoadingButton
import com.example.gigshub.core.ui.components.LoadingView
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import java.time.LocalDateTime

/** Formulir Tambah/Ubah Lineup + Hapus Lineup (FR-19, FR-20, FR-22, FR-23). */
@Composable
fun LineupFormScreen(
    onBack: () -> Unit,
    /** Simpan/hapus berhasil: kembali ke detail event sambil membawa pesan untuk Snackbar. */
    onFinished: (message: String) -> Unit,
    viewModel: LineupFormViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.finishedMessage) {
        uiState.finishedMessage?.let(onFinished)
    }

    LineupFormContent(
        uiState = uiState,
        onBack = onBack,
        onTextChange = viewModel::onTextChange,
        onWaktuMulaiChange = viewModel::onWaktuMulaiChange,
        onWaktuSelesaiChange = viewModel::onWaktuSelesaiChange,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onRetryLoad = viewModel::load,
        onMessageShown = viewModel::onMessageShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LineupFormContent(
    uiState: LineupFormUiState,
    onBack: () -> Unit,
    onTextChange: (LineupField, String) -> Unit,
    onWaktuMulaiChange: (LocalDateTime) -> Unit,
    onWaktuSelesaiChange: (LocalDateTime) -> Unit,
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
                title = { Text(if (uiState.isEdit) "Ubah Lineup" else "Tambah Lineup") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding).fillMaxSize()
        when {
            uiState.isLoading -> LoadingView(contentModifier)
            uiState.loadError != null -> ErrorView(uiState.loadError, onRetry = onRetryLoad, modifier = contentModifier)
            else -> FormFields(
                uiState = uiState,
                modifier = contentModifier,
                onTextChange = onTextChange,
                onWaktuMulaiChange = onWaktuMulaiChange,
                onWaktuSelesaiChange = onWaktuSelesaiChange,
                onSave = onSave,
                onDeleteClick = { showDeleteDialog = true },
            )
        }
    }

    if (showDeleteDialog) {
        ConfirmDeleteDialog(
            title = "Hapus lineup ini?",
            message = "${uiState.input.namaArtis} akan dihapus dari rundown \"${uiState.eventTitle}\".",
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@Composable
private fun FormFields(
    uiState: LineupFormUiState,
    modifier: Modifier,
    onTextChange: (LineupField, String) -> Unit,
    onWaktuMulaiChange: (LocalDateTime) -> Unit,
    onWaktuSelesaiChange: (LocalDateTime) -> Unit,
    onSave: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val input = uiState.input
    val errors = uiState.errors
    val enabled = !uiState.isBusy

    @Composable
    fun TextInput(field: LineupField, label: String, value: String, placeholder: String? = null,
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
        Text(uiState.eventTitle, style = MaterialTheme.typography.titleMedium)
        uiState.schedule?.let {
            Text(
                "Jadwal event: ${Formatters.eventSchedule(it.eventMulai, it.eventSelesai)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FormSectionTitle("Artis")
        TextInput(LineupField.NAMA_ARTIS, "Nama artis", input.namaArtis, "Contoh: Seringai")
        TextInput(LineupField.GENRE, "Genre", input.genre, "Contoh: Metal")
        OutlinedTextField(
            value = input.deskripsi,
            onValueChange = { onTextChange(LineupField.DESKRIPSI, it) },
            label = { Text("Deskripsi (opsional)") },
            isError = errors[LineupField.DESKRIPSI] != null,
            supportingText = errors[LineupField.DESKRIPSI]?.let { { Text(it) } },
            minLines = 2,
            maxLines = 5,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )

        FormSectionTitle("Jadwal Tampil")
        TextInput(LineupField.PANGGUNG, "Panggung", input.panggung, "Contoh: Main Stage")
        DateTimeField(
            label = "Waktu mulai",
            value = input.waktuMulai,
            onValueChange = onWaktuMulaiChange,
            error = errors[LineupField.WAKTU_MULAI],
            enabled = enabled,
            defaultDateTime = uiState.suggestedStart,
            selectableDates = uiState.schedule?.dates,
        )
        DateTimeField(
            label = "Waktu selesai",
            value = input.waktuSelesai,
            onValueChange = onWaktuSelesaiChange,
            error = errors[LineupField.WAKTU_SELESAI],
            enabled = enabled,
            defaultDateTime = input.waktuMulai ?: uiState.suggestedStart,
            selectableDates = uiState.schedule?.dates,
        )
        TextInput(LineupField.URUTAN_TAMPIL, "Urutan tampil", input.urutanTampil, "1–999", KeyboardType.Number)

        Spacer(Modifier.height(8.dp))
        LoadingButton(text = "Simpan", isLoading = uiState.isSaving, onClick = onSave)

        if (uiState.isEdit) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            DeleteButton("Hapus Lineup", isDeleting = uiState.isDeleting, enabled = enabled, onClick = onDeleteClick)
        }
    }
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun LineupFormPreview() {
    val start = LocalDateTime.of(2027, 1, 8, 18, 0)
    GigsHubTheme {
        LineupFormContent(
            uiState = LineupFormUiState(
                isEdit = true,
                isLoading = false,
                eventTitle = "Jakarta Rock Night 2026",
                schedule = LineupScheduleContext(start, start.withHour(23), emptyList()),
                input = LineupFormInput(namaArtis = "Seringai", genre = "Metal", panggung = "Main Stage", urutanTampil = "3"),
                errors = mapOf(LineupField.WAKTU_MULAI to "Waktu mulai wajib diisi."),
            ),
            onBack = {}, onTextChange = { _, _ -> }, onWaktuMulaiChange = {}, onWaktuSelesaiChange = {},
            onSave = {}, onDelete = {}, onRetryLoad = {}, onMessageShown = {},
        )
    }
}
