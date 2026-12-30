package com.example.gigshub.feature.ticket.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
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
import java.time.LocalDate
import java.time.LocalDateTime

/** Formulir Tambah/Ubah Kategori Tiket + Hapus Kategori Tiket (FR-25, FR-26, FR-28, FR-29). */
@Composable
fun TicketCategoryFormScreen(
    onBack: () -> Unit,
    /** Simpan/hapus berhasil: kembali ke detail event sambil membawa pesan untuk Snackbar. */
    onFinished: (message: String) -> Unit,
    viewModel: TicketCategoryFormViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.finishedMessage) {
        uiState.finishedMessage?.let(onFinished)
    }

    TicketCategoryFormContent(
        uiState = uiState,
        onBack = onBack,
        onTextChange = viewModel::onTextChange,
        onMulaiJualChange = viewModel::onMulaiJualChange,
        onAkhirJualChange = viewModel::onAkhirJualChange,
        onActiveChange = viewModel::onActiveChange,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onRetryLoad = viewModel::load,
        onMessageShown = viewModel::onMessageShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TicketCategoryFormContent(
    uiState: TicketCategoryFormUiState,
    onBack: () -> Unit,
    onTextChange: (TicketCategoryField, String) -> Unit,
    onMulaiJualChange: (LocalDateTime) -> Unit,
    onAkhirJualChange: (LocalDateTime) -> Unit,
    onActiveChange: (Boolean) -> Unit,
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
                title = { Text(if (uiState.isEdit) "Ubah Kategori Tiket" else "Tambah Kategori Tiket") },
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
                onMulaiJualChange = onMulaiJualChange,
                onAkhirJualChange = onAkhirJualChange,
                onActiveChange = onActiveChange,
                onSave = onSave,
                onDeleteClick = { showDeleteDialog = true },
            )
        }
    }

    if (showDeleteDialog) {
        ConfirmDeleteDialog(
            title = "Hapus kategori tiket ini?",
            message = "Kategori \"${uiState.input.namaKategori}\" akan dihapus dari \"${uiState.eventTitle}\". " +
                "Kategori yang sudah memiliki pesanan tidak dapat dihapus; nonaktifkan penjualannya saja.",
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
    uiState: TicketCategoryFormUiState,
    modifier: Modifier,
    onTextChange: (TicketCategoryField, String) -> Unit,
    onMulaiJualChange: (LocalDateTime) -> Unit,
    onAkhirJualChange: (LocalDateTime) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val input = uiState.input
    val errors = uiState.errors
    val enabled = !uiState.isBusy

    @Composable
    fun NumberInput(field: TicketCategoryField, label: String, value: String, placeholder: String) {
        GigsHubTextField(
            value = value,
            onValueChange = { onTextChange(field, it) },
            label = label,
            error = errors[field],
            placeholder = placeholder,
            keyboardType = KeyboardType.Number,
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
        uiState.rules?.let {
            Text(
                "Event dimulai ${Formatters.eventDateTime(it.eventMulai)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FormSectionTitle("Kategori")
        GigsHubTextField(
            value = input.namaKategori,
            onValueChange = { onTextChange(TicketCategoryField.NAMA_KATEGORI, it) },
            label = "Nama kategori",
            error = errors[TicketCategoryField.NAMA_KATEGORI],
            placeholder = "Contoh: Presale, Regular, VIP",
            enabled = enabled,
        )
        HargaField(uiState, enabled, onTextChange)
        OutlinedTextField(
            value = input.deskripsi,
            onValueChange = { onTextChange(TicketCategoryField.DESKRIPSI, it) },
            label = { Text("Deskripsi (opsional)") },
            isError = errors[TicketCategoryField.DESKRIPSI] != null,
            supportingText = errors[TicketCategoryField.DESKRIPSI]?.let { { Text(it) } },
            minLines = 2,
            maxLines = 5,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
        )

        FormSectionTitle("Kuota")
        NumberInput(TicketCategoryField.KUOTA, "Kuota tiket", input.kuota, "Contoh: 300")
        uiState.rules?.takeIf { uiState.isEdit && it.terjual > 0 }?.let {
            Text(
                "${it.terjual} tiket sudah terjual; kuota tidak boleh lebih kecil dari angka ini.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        NumberInput(TicketCategoryField.MAKS_PER_PESANAN, "Maksimal tiket per pesanan", input.maksPerPesanan, "1–10")

        FormSectionTitle("Periode Penjualan")
        DateTimeField(
            label = "Mulai penjualan",
            value = input.mulaiJual,
            onValueChange = onMulaiJualChange,
            error = errors[TicketCategoryField.MULAI_JUAL],
            enabled = enabled,
            selectableDates = uiState.rules?.let {
                TicketCategoryFormValidator.salesStartDates(it.eventMulai, LocalDate.now())
            },
        )
        DateTimeField(
            label = "Akhir penjualan",
            value = input.akhirJual,
            onValueChange = onAkhirJualChange,
            error = errors[TicketCategoryField.AKHIR_JUAL],
            enabled = enabled,
            defaultDateTime = uiState.rules?.eventMulai,
        )

        ActiveSwitch(checked = input.isActive, enabled = enabled, onCheckedChange = onActiveChange)

        Spacer(Modifier.height(8.dp))
        LoadingButton(text = "Simpan", isLoading = uiState.isSaving, onClick = onSave)

        if (uiState.isEdit) {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            DeleteButton("Hapus Kategori", isDeleting = uiState.isDeleting, enabled = enabled, onClick = onDeleteClick)
        }
    }
}

/** Kolom harga dengan pratinjau format Rupiah; terkunci bila tiket kategori ini sudah terjual (FR-28). */
@Composable
private fun HargaField(
    uiState: TicketCategoryFormUiState,
    enabled: Boolean,
    onTextChange: (TicketCategoryField, String) -> Unit,
) {
    val harga = uiState.input.harga
    val error = uiState.errors[TicketCategoryField.HARGA]
    val hint = when {
        error != null -> error
        uiState.isHargaLocked -> "Harga terkunci karena tiket kategori ini sudah terjual."
        harga.isNotEmpty() -> harga.toLongOrNull()?.let { if (it == 0L) "Gratis" else Formatters.rupiah(it.toDouble()) }
        else -> null
    }
    OutlinedTextField(
        value = harga,
        onValueChange = { onTextChange(TicketCategoryField.HARGA, it) },
        label = { Text("Harga (Rp)") },
        placeholder = { Text("Contoh: 250000") },
        isError = error != null,
        supportingText = hint?.let { { Text(it) } },
        singleLine = true,
        enabled = enabled && !uiState.isHargaLocked,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Satu baris yang bisa ditekan seluruhnya untuk mengaktifkan/menonaktifkan penjualan. */
@Composable
private fun ActiveSwitch(checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Penjualan aktif", style = MaterialTheme.typography.bodyLarge)
            Text(
                if (checked) "Kategori tampil untuk penonton." else "Kategori disembunyikan dari penonton.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // onCheckedChange null: perubahan ditangani oleh baris (toggleable) agar tidak terpicu dua kali.
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Preview(showBackground = true, heightDp = 1300)
@Composable
private fun TicketCategoryFormPreview() {
    val start = LocalDateTime.of(2027, 1, 8, 18, 0)
    GigsHubTheme {
        TicketCategoryFormContent(
            uiState = TicketCategoryFormUiState(
                isEdit = true,
                isLoading = false,
                eventTitle = "Jakarta Rock Night 2026",
                rules = TicketCategoryRules(start, listOf("Presale"), terjual = 2),
                input = TicketCategoryFormInput(
                    namaKategori = "VIP", harga = "750000", kuota = "200", maksPerPesanan = "4",
                    mulaiJual = start.minusWeeks(3), akhirJual = start.minusDays(1),
                ),
            ),
            onBack = {}, onTextChange = { _, _ -> }, onMulaiJualChange = {}, onAkhirJualChange = {},
            onActiveChange = {}, onSave = {}, onDelete = {}, onRetryLoad = {}, onMessageShown = {},
        )
    }
}
