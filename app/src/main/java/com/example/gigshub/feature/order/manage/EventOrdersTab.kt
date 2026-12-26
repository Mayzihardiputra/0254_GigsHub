package com.example.gigshub.feature.order.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.ui.components.EmptyView
import com.example.gigshub.core.ui.list.FilterChipRow
import com.example.gigshub.core.ui.list.PagedListBody
import com.example.gigshub.core.ui.list.PagedListContent
import com.example.gigshub.core.ui.list.SearchField
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.core.ui.theme.Success
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.CheckInStatus
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderEvent
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.domain.model.OrderSummary
import com.example.gigshub.feature.order.components.OrderStatusBadge
import com.example.gigshub.feature.order.components.StatTile
import java.time.LocalDateTime

/** Tab Pesanan pada detail event Organizer: ringkasan, daftar pesanan, dan check-in E-Ticket (FR-34, FR-40, FR-41). */
@Composable
fun EventOrdersTab(viewModel: EventOrdersViewModel = viewModel(factory = AppViewModelProvider.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val checkIn by viewModel.checkIn.collectAsStateWithLifecycle()
    var showCheckIn by rememberSaveable { mutableStateOf(false) }

    // Pesanan baru bisa masuk kapan saja, jadi daftar disegarkan setiap tab dibuka kembali.
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    EventOrdersContent(
        uiState = uiState,
        summary = summary,
        onQueryChange = viewModel::onQueryChange,
        onFilterSelected = viewModel::onFilterSelected,
        onRetry = viewModel::reload,
        onLoadMore = viewModel::loadMore,
        onCheckInClick = {
            viewModel.resetCheckIn()
            showCheckIn = true
        },
    )

    if (showCheckIn) {
        CheckInDialog(
            state = checkIn,
            onKodeChange = viewModel::onKodeChange,
            onSubmit = viewModel::submitCheckIn,
            onDismiss = { showCheckIn = false },
        )
    }
}

@Composable
private fun EventOrdersContent(
    uiState: EventOrdersUiState,
    summary: OrderSummary?,
    onQueryChange: (String) -> Unit,
    onFilterSelected: (EventOrderFilter?) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onCheckInClick: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
            summary?.let { SummaryRow(it, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) }
            SearchField(uiState.query, onQueryChange, placeholder = "Cari kode order atau nama pemesan")
            FilterChipRow(
                allLabel = "Semua",
                options = EventOrderFilter.entries,
                selected = uiState.filter,
                onSelect = onFilterSelected,
                label = { it.label },
                modifier = Modifier.padding(top = 4.dp),
            )
            PagedListBody(
                content = uiState.content,
                itemKey = { it.idOrder },
                countLabel = { "$it pesanan" },
                onRetry = onRetry,
                onLoadMore = onLoadMore,
                modifier = Modifier.weight(1f),
                // Ruang bawah ekstra agar kartu terakhir tidak tertutup tombol Check-in.
                bottomPadding = 96.dp,
                emptyView = {
                    if (uiState.isFiltering) {
                        EmptyView("Pesanan tidak ditemukan", "Coba kata kunci atau filter lain.")
                    } else {
                        EmptyView("Belum ada pesanan untuk event ini", "Pesanan penonton akan tampil di sini.")
                    }
                },
            ) { order -> EventOrderCard(order) }
        }
        ExtendedFloatingActionButton(
            onClick = onCheckInClick,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) { Text("Check-in E-Ticket") }
    }
}

@Composable
private fun SummaryRow(summary: OrderSummary, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatTile("Terjual", "${summary.tiketTerjual}", Modifier.weight(1f))
        StatTile("Pendapatan", Formatters.rupiah(summary.pendapatan), Modifier.weight(1.8f))
        StatTile("Check-in", "${summary.tiketCheckIn}/${summary.tiketTerjual}", Modifier.weight(1f))
    }
}

@Composable
private fun EventOrderCard(order: Order) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(order.kodeOrder, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                OrderStatusBadge(order.status)
            }
            Text(order.namaPemesan.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "${order.jumlahTiket} tiket ${order.namaKategori} · ${Formatters.rupiah(order.totalHarga)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (order.status == OrderStatus.LUNAS) CheckInLabel(order)
        }
    }
}

@Composable
private fun CheckInLabel(order: Order) {
    val isCheckedIn = order.statusCheckIn == CheckInStatus.SUDAH
    val time = order.waktuCheckIn?.let { " · ${Formatters.eventDateTime(it)}" }.orEmpty()
    Text(
        if (isCheckedIn) "✓ ${order.statusCheckIn.label}$time" else order.statusCheckIn.label,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Bold,
        color = if (isCheckedIn) Success else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Dialog check-in; tetap terbuka setelah berhasil supaya Organizer bisa memproses penonton berikutnya. */
@Composable
private fun CheckInDialog(
    state: CheckInUiState,
    onKodeChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Kolom kode langsung aktif dan tidak dinonaktifkan saat memeriksa, supaya keyboard tetap terbuka
    // dan kode penonton berikutnya bisa langsung diketik.
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Check-in E-Ticket") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.checkedIn?.let { CheckInResult(it) }
                OutlinedTextField(
                    value = state.kode,
                    onValueChange = onKodeChange,
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    label = { Text("Kode E-Ticket") },
                    placeholder = { Text("ETK-XXXXXXXX") },
                    singleLine = true,
                    isError = state.error != null,
                    supportingText = { Text(state.error ?: "Kode ada di bawah QR pada E-Ticket penonton.") },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSubmit, enabled = !state.isSubmitting) {
                Text(if (state.isSubmitting) "Memeriksa…" else "Check-in")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } },
    )
}

@Composable
private fun CheckInResult(order: Order) {
    Column(
        // Pembaca layar mengumumkan hasilnya tanpa harus dicari.
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text("✓ Check-in berhasil", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Success)
        Text(order.namaPemesan.orEmpty(), style = MaterialTheme.typography.titleMedium)
        Text("${order.jumlahTiket} tiket ${order.namaKategori} · ${order.kodeOrder}", style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview(showBackground = true, heightDp = 700)
@Composable
private fun EventOrdersPreview() {
    val start = LocalDateTime.of(2027, 1, 16, 18, 0)
    val order = Order(
        idOrder = 15, kodeOrder = "GH-20261226-0015", jumlahTiket = 2, hargaSatuan = 750000.0, totalHarga = 1500000.0,
        status = OrderStatus.LUNAS, batasPembayaran = start, sisaDetikPembayaran = 0, tanggalBayar = null,
        kodeETicket = "ETK-55C22E85", statusCheckIn = CheckInStatus.SUDAH, waktuCheckIn = start, tanggalPesan = null,
        idKategoriTiket = 2, namaKategori = "VIP",
        event = OrderEvent(1, "Jakarta Rock Night 2026", "Istora", "Jakarta", "", start, start, null, EventStatus.PUBLISHED),
        namaPemesan = "Budi Santoso",
    )
    GigsHubTheme {
        EventOrdersContent(
            uiState = EventOrdersUiState(
                filter = null,
                content = PagedListContent.Content(
                    items = listOf(order, order.copy(idOrder = 16, status = OrderStatus.MENUNGGU_PEMBAYARAN)),
                    total = 2,
                    canLoadMore = false,
                ),
            ),
            summary = OrderSummary(5, 3_750_000.0, 2),
            onQueryChange = {}, onFilterSelected = {}, onRetry = {}, onLoadMore = {}, onCheckInClick = {},
        )
    }
}

@Preview
@Composable
private fun CheckInDialogPreview() {
    GigsHubTheme {
        CheckInDialog(
            CheckInUiState(kode = "ETK-0000", error = "Kode E-Ticket tidak ditemukan pada event milik Anda."),
            onKodeChange = {}, onSubmit = {}, onDismiss = {},
        )
    }
}
