package com.example.gigshub.feature.eticket.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.ui.components.ErrorView
import com.example.gigshub.core.ui.components.LoadingView
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.ETicket
import com.example.gigshub.feature.eticket.components.ETicketCode
import com.example.gigshub.feature.order.components.AmountRow
import com.example.gigshub.feature.order.components.OrderEventInfo
import java.time.LocalDateTime

/** Layar E-Ticket dari berkas lokal: QR, data event, dan data pemesan; bisa dibuka tanpa internet (FR-49). */
@Composable
fun ETicketDetailScreen(
    onBack: () -> Unit,
    viewModel: ETicketDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val ticket by viewModel.ticket.collectAsStateWithLifecycle()
    ETicketDetailContent(ticket = ticket, onBack = onBack, onRetry = viewModel::load)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ETicketDetailContent(ticket: LoadState<ETicket>, onBack: () -> Unit, onRetry: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("E-Ticket") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
            )
        },
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding).fillMaxSize()
        when (ticket) {
            LoadState.Loading -> LoadingView(modifier)
            is LoadState.Error -> ErrorView(ticket.message, onRetry, modifier)
            is LoadState.Ready -> ETicketBody(ticket.data, modifier)
        }
    }
}

@Composable
private fun ETicketBody(ticket: ETicket, modifier: Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Card(Modifier.fillMaxWidth()) {
            ETicketCode(ticket.kodeETicket, Modifier.padding(16.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OrderEventInfo(ticket.judulEvent, ticket.tanggalMulai, ticket.tanggalSelesai, ticket.namaVenue, ticket.kota)
            if (ticket.alamatVenue.isNotBlank()) {
                Text(ticket.alamatVenue, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AmountRow("Nama pemesan", ticket.namaPemesan)
            AmountRow("Kategori tiket", ticket.namaKategori)
            AmountRow("Jumlah", "${ticket.jumlahTiket} tiket")
            AmountRow("Kode order", ticket.kodeOrder)
        }
        Text(
            "Tersimpan di perangkat ini sejak ${Formatters.eventDateTime(ticket.disimpanPada)}. " +
                "Perubahan jadwal setelah itu hanya terlihat di Pesanan Saya.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Preview(showBackground = true, heightDp = 760)
@Composable
private fun ETicketDetailPreview() {
    val start = LocalDateTime.of(2027, 1, 16, 18, 0)
    val ticket = ETicket(
        "ETK-7F3A9C21", "GH-20261226-0015", "Budi Santoso", "VIP", 2, "Jakarta Rock Night 2026",
        "Istora Senayan", "Jakarta", "Jl. Pintu Satu Senayan", start, start.withHour(23), start.minusWeeks(3),
    )
    GigsHubTheme { ETicketDetailContent(LoadState.Ready(ticket), onBack = {}, onRetry = {}) }
}
