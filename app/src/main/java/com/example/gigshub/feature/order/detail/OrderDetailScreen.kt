package com.example.gigshub.feature.order.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.ui.components.ConfirmDialog
import com.example.gigshub.core.ui.components.ErrorView
import com.example.gigshub.core.ui.components.LoadingView
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.CheckInStatus
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderEvent
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.feature.eticket.components.ETicketCode
import com.example.gigshub.feature.event.components.DetailSection
import com.example.gigshub.feature.order.components.AmountRow
import com.example.gigshub.feature.order.components.OrderEventInfo
import com.example.gigshub.feature.order.components.OrderStatusBadge
import java.time.LocalDateTime

/** Layar Detail Pesanan (User): status, hitung mundur, bayar simulasi, dan batalkan (FR-34 s.d. FR-37). */
@Composable
fun OrderDetailScreen(
    onBack: () -> Unit,
    onOpenEvent: (idEvent: Long, openReviews: Boolean) -> Unit,
    viewModel: OrderDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Kembali dari aplikasi lain: status pesanan bisa sudah berubah di server.
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    OrderDetailContent(
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::load,
        onRefresh = viewModel::refresh,
        onPay = viewModel::pay,
        onCancel = viewModel::cancel,
        onSaveTicket = viewModel::saveTicket,
        onOpenEvent = onOpenEvent,
        onMessageShown = viewModel::onMessageShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderDetailContent(
    uiState: OrderDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onPay: () -> Unit,
    onCancel: () -> Unit,
    onSaveTicket: () -> Unit,
    onOpenEvent: (idEvent: Long, openReviews: Boolean) -> Unit,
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
                title = { Text("Detail Pesanan") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding).fillMaxSize()
        when (val order = uiState.order) {
            LoadState.Loading -> LoadingView(modifier)
            is LoadState.Error -> ErrorView(order.message, onRetry, modifier)
            is LoadState.Ready ->
                OrderDetailBody(uiState, order.data, onRefresh, onPay, onCancel, onSaveTicket, onOpenEvent, modifier)
        }
    }
}

@Composable
private fun OrderDetailBody(
    uiState: OrderDetailUiState,
    order: Order,
    onRefresh: () -> Unit,
    onPay: () -> Unit,
    onCancel: () -> Unit,
    onSaveTicket: () -> Unit,
    onOpenEvent: (idEvent: Long, openReviews: Boolean) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                order.kodeOrder,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            OrderStatusBadge(order.status)
        }

        StatusCard(order, uiState.remainingSeconds, onRefresh)
        if (order.status == OrderStatus.LUNAS) SaveTicketSection(uiState, onSaveTicket)
        if (order.event.status == EventStatus.DIBATALKAN) {
            Text(
                "Event ini dibatalkan oleh penyelenggara.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error,
            )
        }

        OrderEventInfo(
            order.event.judul, order.event.tanggalMulai, order.event.tanggalSelesai, order.event.namaVenue, order.event.kota,
        )
        OpenEventButton(order, onOpenEvent)

        DetailSection("Rincian Pesanan") {
            AmountRow("Kategori tiket", order.namaKategori)
            AmountRow("Jumlah", "${order.jumlahTiket} tiket")
            AmountRow("Harga satuan", Formatters.rupiah(order.hargaSatuan))
            order.tanggalPesan?.let { AmountRow("Dipesan", Formatters.eventDateTime(it)) }
            order.tanggalBayar?.let { AmountRow("Dibayar", Formatters.eventDateTime(it)) }
            HorizontalDivider()
            AmountRow("Total", Formatters.rupiah(order.totalHarga), emphasized = true)
        }

        if (order.status.isAwaitingPayment) PaymentActions(uiState, order, onPay, onCancel)
    }
}

/**
 * Konser yang sudah lewat tidak tampil di katalog, jadi dari sinilah pemilik tiket menulis ulasan (FR-42).
 * Boleh tidaknya mengulas tetap ditentukan server pada tab Ulasan.
 */
@Composable
private fun OpenEventButton(order: Order, onOpenEvent: (idEvent: Long, openReviews: Boolean) -> Unit) {
    val canReview = order.status == OrderStatus.LUNAS && !LocalDateTime.now().isBefore(order.event.tanggalMulai)
    OutlinedButton(
        onClick = { onOpenEvent(order.event.idEvent, canReview) },
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) { Text(if (canReview) "Buka Ulasan Event" else "Lihat Detail Event") }
}

/** Keterangan utama sesuai status: hitung mundur, kode E-Ticket, atau alasan pesanan berakhir. */
@Composable
private fun StatusCard(order: Order, remainingSeconds: Int, onRefresh: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when (order.status) {
                OrderStatus.MENUNGGU_PEMBAYARAN -> if (remainingSeconds > 0) {
                    Text("Selesaikan pembayaran dalam", style = MaterialTheme.typography.bodyMedium)
                    BigText(Formatters.countdown(remainingSeconds))
                    Text(
                        "Batas pembayaran ${Formatters.eventDateTime(order.batasPembayaran)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Text("Waktu pembayaran sudah habis.", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onRefresh) { Text("Perbarui Status") }
                }

                OrderStatus.LUNAS -> {
                    ETicketCode(order.kodeETicket.orEmpty())
                    val checkIn = order.waktuCheckIn
                    Text(
                        if (order.statusCheckIn == CheckInStatus.SUDAH && checkIn != null) {
                            "Sudah check-in pada ${Formatters.eventDateTime(checkIn)}"
                        } else {
                            "Tunjukkan kode ini saat masuk venue."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }

                OrderStatus.DIBATALKAN -> Text(
                    "Pesanan ini sudah dibatalkan. Kamu bisa memesan lagi selama tiket masih dijual.",
                    style = MaterialTheme.typography.bodyMedium,
                )

                OrderStatus.KEDALUWARSA -> Text(
                    "Batas pembayaran sudah lewat, sehingga pesanan ini tidak bisa dibayar. " +
                        "Kamu bisa memesan lagi selama tiket masih dijual.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** Simpan E-Ticket sebagai berkas di perangkat; bila sudah tersimpan, tombol dipakai untuk memperbarui berkasnya (FR-48). */
@Composable
private fun SaveTicketSection(uiState: OrderDetailUiState, onSaveTicket: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (uiState.isTicketSaved) {
            Text(
                "✓ Tersimpan di perangkat. Buka tanpa internet lewat menu E-Ticket Offline.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(
                onClick = onSaveTicket,
                enabled = !uiState.isSavingTicket,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { ActionLabel("Simpan Ulang E-Ticket", uiState.isSavingTicket) }
        } else {
            Button(
                onClick = onSaveTicket,
                enabled = !uiState.isSavingTicket,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { ActionLabel("Simpan E-Ticket ke Perangkat", uiState.isSavingTicket) }
        }
    }
}

@Composable
private fun BigText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun PaymentActions(uiState: OrderDetailUiState, order: Order, onPay: () -> Unit, onCancel: () -> Unit) {
    var confirming by rememberSaveable { mutableStateOf<OrderAction?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { confirming = OrderAction.PAY },
            enabled = uiState.canAct,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { ActionLabel("Bayar Sekarang (Simulasi)", uiState.runningAction == OrderAction.PAY) }
        OutlinedButton(
            onClick = { confirming = OrderAction.CANCEL },
            enabled = uiState.canAct,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { ActionLabel("Batalkan Pesanan", uiState.runningAction == OrderAction.CANCEL) }
    }

    when (confirming) {
        OrderAction.PAY -> ConfirmDialog(
            title = "Bayar pesanan?",
            message = "Ini pembayaran simulasi sebesar ${Formatters.rupiah(order.totalHarga)}. " +
                "Tidak ada uang sungguhan yang dipotong.",
            confirmText = "Bayar",
            dismissText = "Nanti",
            onConfirm = { confirming = null; onPay() },
            onDismiss = { confirming = null },
        )
        OrderAction.CANCEL -> ConfirmDialog(
            title = "Batalkan pesanan?",
            message = "${order.jumlahTiket} tiket ${order.namaKategori} akan dilepas dan bisa dibeli orang lain.",
            confirmText = "Ya, Batalkan",
            dismissText = "Tidak",
            destructive = true,
            onConfirm = { confirming = null; onCancel() },
            onDismiss = { confirming = null },
        )
        null -> Unit
    }
}

@Composable
private fun ActionLabel(text: String, isRunning: Boolean) {
    if (isRunning) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp) else Text(text)
}

@Preview(showBackground = true, heightDp = 760)
@Composable
private fun OrderDetailPreview() {
    val start = LocalDateTime.of(2027, 1, 16, 18, 0)
    val order = Order(
        idOrder = 15, kodeOrder = "GH-20261226-0015", jumlahTiket = 2, hargaSatuan = 750000.0, totalHarga = 1500000.0,
        status = OrderStatus.MENUNGGU_PEMBAYARAN, batasPembayaran = LocalDateTime.of(2026, 12, 26, 16, 10),
        sisaDetikPembayaran = 1799, tanggalBayar = null, kodeETicket = null, statusCheckIn = CheckInStatus.BELUM,
        waktuCheckIn = null, tanggalPesan = LocalDateTime.of(2026, 12, 26, 15, 40), idKategoriTiket = 2, namaKategori = "VIP",
        event = OrderEvent(
            1, "Jakarta Rock Night 2026", "Istora Senayan", "Jakarta", "", start, start.withHour(23), null, EventStatus.PUBLISHED,
        ),
    )
    GigsHubTheme {
        OrderDetailContent(
            uiState = OrderDetailUiState(order = LoadState.Ready(order), remainingSeconds = 1799),
            onBack = {}, onRetry = {}, onRefresh = {}, onPay = {}, onCancel = {}, onSaveTicket = {},
            onOpenEvent = { _, _ -> }, onMessageShown = {},
        )
    }
}
