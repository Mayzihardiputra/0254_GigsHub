package com.example.gigshub.feature.order.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.ui.components.ConfirmDeleteDialog
import com.example.gigshub.core.ui.components.EmptyView
import com.example.gigshub.core.ui.list.FilterChipRow
import com.example.gigshub.core.ui.list.PagedListBody
import com.example.gigshub.core.ui.list.PagedListContent
import com.example.gigshub.core.ui.list.SearchField
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.CheckInStatus
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderEvent
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.feature.order.components.OrderStatusBadge
import java.time.LocalDateTime

/** Layar Pesanan Saya (User): riwayat, pencarian, filter status, dan hapus dari riwayat (FR-34, FR-38, FR-39). */
@Composable
fun MyOrdersScreen(
    onBack: () -> Unit,
    onOpenOrder: (idOrder: Long) -> Unit,
    viewModel: MyOrdersViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val deletingId by viewModel.deletingId.collectAsStateWithLifecycle()

    // Status bisa berubah di detail pesanan (dibayar/dibatalkan) atau karena batas waktu lewat.
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    MyOrdersContent(
        uiState = uiState,
        message = message,
        isDeleting = deletingId != null,
        onBack = onBack,
        onOpenOrder = onOpenOrder,
        onQueryChange = viewModel::onQueryChange,
        onStatusFilterChange = viewModel::onStatusFilterChange,
        onRetry = viewModel::reload,
        onLoadMore = viewModel::loadMore,
        onDelete = viewModel::deleteFromHistory,
        onMessageShown = viewModel::onMessageShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyOrdersContent(
    uiState: MyOrdersUiState,
    message: String?,
    isDeleting: Boolean,
    onBack: () -> Unit,
    onOpenOrder: (Long) -> Unit,
    onQueryChange: (String) -> Unit,
    onStatusFilterChange: (OrderStatus?) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onDelete: (Long) -> Unit,
    onMessageShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            onMessageShown()
        }
    }
    var confirming by remember { mutableStateOf<Order?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pesanan Saya") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).fillMaxSize()) {
            SearchField(uiState.query, onQueryChange, placeholder = "Cari kode order atau judul event", modifier = Modifier.padding(top = 12.dp))
            FilterChipRow(
                allLabel = "Semua",
                options = OrderStatus.entries,
                selected = uiState.filter,
                onSelect = onStatusFilterChange,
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
                emptyView = {
                    if (uiState.isFiltering) {
                        EmptyView("Pesanan tidak ditemukan", "Coba kata kunci atau filter status lain.")
                    } else {
                        EmptyView("Belum ada pesanan", "Tiket yang kamu pesan akan tampil di sini.")
                    }
                },
            ) { order ->
                OrderCard(
                    order = order,
                    onClick = { onOpenOrder(order.idOrder) },
                    deleteEnabled = !isDeleting,
                    onDelete = { confirming = order },
                )
            }
        }
    }

    confirming?.let { order ->
        ConfirmDeleteDialog(
            title = "Hapus dari riwayat?",
            message = "Pesanan ${order.kodeOrder} tidak akan tampil lagi di Pesanan Saya.",
            onConfirm = {
                confirming = null
                onDelete(order.idOrder)
            },
            onDismiss = { confirming = null },
        )
    }
}

/** Kartu pesanan; tombol hapus hanya ada pada pesanan yang dibatalkan atau kedaluwarsa (FR-38). */
@Composable
private fun OrderCard(order: Order, onClick: () -> Unit, deleteEnabled: Boolean, onDelete: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(order.kodeOrder, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                OrderStatusBadge(order.status)
            }
            Text(order.event.judul, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(Formatters.eventDateTime(order.event.tanggalMulai), style = MaterialTheme.typography.bodyMedium)
            Text(
                "${order.jumlahTiket} tiket ${order.namaKategori} · ${Formatters.rupiah(order.totalHarga)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (order.status.isAwaitingPayment) {
                Text(
                    "Bayar sebelum ${Formatters.eventDateTime(order.batasPembayaran)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            if (order.status.canBeRemovedFromHistory) {
                TextButton(
                    onClick = onDelete,
                    enabled = deleteEnabled,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.align(Alignment.End),
                ) { Text("Hapus dari Riwayat") }
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 760)
@Composable
private fun MyOrdersPreview() {
    val start = LocalDateTime.of(2027, 1, 16, 18, 0)
    val order = Order(
        idOrder = 15, kodeOrder = "GH-20261226-0015", jumlahTiket = 2, hargaSatuan = 750000.0, totalHarga = 1500000.0,
        status = OrderStatus.LUNAS, batasPembayaran = start.minusWeeks(3), sisaDetikPembayaran = 0, tanggalBayar = null,
        kodeETicket = "ETK-55C22E85", statusCheckIn = CheckInStatus.BELUM, waktuCheckIn = null, tanggalPesan = null,
        idKategoriTiket = 2, namaKategori = "VIP",
        event = OrderEvent(
            1, "Jakarta Rock Night 2026", "Istora Senayan", "Jakarta", "", start, start.withHour(23), null, EventStatus.PUBLISHED,
        ),
    )
    GigsHubTheme {
        MyOrdersContent(
            uiState = MyOrdersUiState(
                filter = null,
                content = PagedListContent.Content(
                    items = listOf(
                        order,
                        order.copy(idOrder = 16, status = OrderStatus.MENUNGGU_PEMBAYARAN),
                        order.copy(idOrder = 17, status = OrderStatus.KEDALUWARSA),
                    ),
                    total = 3,
                    canLoadMore = false,
                ),
            ),
            message = null, isDeleting = false, onBack = {}, onOpenOrder = {}, onQueryChange = {},
            onStatusFilterChange = {}, onRetry = {}, onLoadMore = {}, onDelete = {}, onMessageShown = {},
        )
    }
}
