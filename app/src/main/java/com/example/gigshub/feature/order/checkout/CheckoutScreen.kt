package com.example.gigshub.feature.order.checkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.ui.components.ErrorView
import com.example.gigshub.core.ui.components.LoadingButton
import com.example.gigshub.core.ui.components.LoadingView
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.TicketCategory
import com.example.gigshub.feature.event.components.DetailSection
import com.example.gigshub.feature.order.components.AmountRow
import com.example.gigshub.feature.order.components.OrderEventInfo
import java.time.LocalDateTime

/** Layar Checkout (User): jumlah tiket, ringkasan total harga, dan Konfirmasi Pesanan (FR-32). */
@Composable
fun CheckoutScreen(
    onBack: () -> Unit,
    /** Pesanan berhasil dibuat: buka detail pesanan untuk membayar. */
    onOrderCreated: (idOrder: Long) -> Unit,
    viewModel: CheckoutViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.createdOrderId) {
        uiState.createdOrderId?.let(onOrderCreated)
    }

    CheckoutContent(
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::load,
        onIncrease = viewModel::increase,
        onDecrease = viewModel::decrease,
        onSubmit = viewModel::submit,
        onMessageShown = viewModel::onMessageShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutContent(
    uiState: CheckoutUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onSubmit: () -> Unit,
    onMessageShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            onMessageShown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Checkout") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding).fillMaxSize()
        when (val item = uiState.item) {
            LoadState.Loading -> LoadingView(modifier)
            is LoadState.Error -> ErrorView(item.message, onRetry, modifier)
            is LoadState.Ready -> CheckoutBody(uiState, item.data, onIncrease, onDecrease, onSubmit, modifier)
        }
    }
}

@Composable
private fun CheckoutBody(
    uiState: CheckoutUiState,
    item: CheckoutItem,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier,
) {
    val event = item.event
    val category = item.category
    val available = item.maxQuantity > 0

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OrderEventInfo(event.judul, event.tanggalMulai, event.tanggalSelesai, event.namaVenue, event.kota)

        DetailSection("Jumlah Tiket") {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(category.namaKategori, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${Formatters.rupiah(category.harga)} per tiket", style = MaterialTheme.typography.bodyMedium)
                    if (available) {
                        QuantityPicker(uiState, onIncrease, onDecrease)
                        Text(
                            "Sisa ${category.sisaKuota} tiket · maks. ${category.maksPerPesanan} per pesanan",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        Text(
                            "Tiket kategori ini sedang tidak dapat dibeli.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }

        if (available) {
            DetailSection("Ringkasan") {
                AmountRow("${uiState.quantity} × ${Formatters.rupiah(category.harga)}", Formatters.rupiah(uiState.totalHarga))
                HorizontalDivider()
                AmountRow("Total", Formatters.rupiah(uiState.totalHarga), emphasized = true)
                Text(
                    "Setelah dikonfirmasi, kamu punya waktu 30 menit untuk membayar.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            LoadingButton("Konfirmasi Pesanan", isLoading = uiState.isSubmitting, onClick = onSubmit)
        }
    }
}

@Composable
private fun QuantityPicker(uiState: CheckoutUiState, onIncrease: () -> Unit, onDecrease: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(
            onClick = onDecrease,
            enabled = uiState.canDecrease,
            modifier = Modifier.semantics { contentDescription = "Kurangi jumlah tiket" },
        ) { Text("−", style = MaterialTheme.typography.titleLarge) }
        Text(
            uiState.quantity.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .widthIn(min = 40.dp)
                .semantics { contentDescription = "${uiState.quantity} tiket" },
        )
        Button(
            onClick = onIncrease,
            enabled = uiState.canIncrease,
            modifier = Modifier.semantics { contentDescription = "Tambah jumlah tiket" },
        ) { Text("+", style = MaterialTheme.typography.titleLarge) }
    }
}

@Preview(showBackground = true, heightDp = 760)
@Composable
private fun CheckoutPreview() {
    val start = LocalDateTime.of(2027, 1, 8, 18, 0)
    val category = TicketCategory(
        2, 1, "VIP", 750000.0, 200, 10, 190, 4, start.minusWeeks(3), start.minusDays(1), null, true, SalesStatus.DIJUAL,
    )
    val event = Event(
        idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night 2026", deskripsi = "", genre = "Rock",
        namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "", tanggalMulai = start,
        tanggalSelesai = start.withHour(23), posterUrl = null, status = EventStatus.PUBLISHED, hargaMulai = 750000.0,
        ratingRataRata = null, jumlahUlasan = 0, ticketCategories = listOf(category),
    )
    GigsHubTheme {
        CheckoutContent(
            uiState = CheckoutUiState(item = LoadState.Ready(CheckoutItem(event, category)), quantity = 2),
            onBack = {}, onRetry = {}, onIncrease = {}, onDecrease = {}, onSubmit = {}, onMessageShown = {},
        )
    }
}
