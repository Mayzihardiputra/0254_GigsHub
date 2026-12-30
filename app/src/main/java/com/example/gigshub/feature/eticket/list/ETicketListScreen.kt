package com.example.gigshub.feature.eticket.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.gigshub.core.ui.components.ConfirmDeleteDialog
import com.example.gigshub.core.ui.components.EmptyView
import com.example.gigshub.core.ui.components.ErrorView
import com.example.gigshub.core.ui.components.LoadingView
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.ETicket
import com.example.gigshub.domain.model.SavedETicket
import java.time.LocalDateTime

/** Layar E-Ticket Offline (User): daftar E-Ticket yang tersimpan di perangkat (FR-49, FR-51). */
@Composable
fun ETicketListScreen(
    onOpenTicket: (kodeETicket: String) -> Unit,
    viewModel: ETicketListViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // E-Ticket bisa baru disimpan dari detail pesanan sejak tab ini terakhir dibuka.
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    ETicketListContent(
        uiState = uiState,
        onOpenTicket = onOpenTicket,
        onRetry = viewModel::load,
        onDelete = viewModel::delete,
        onMessageShown = viewModel::onMessageShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ETicketListContent(
    uiState: ETicketListUiState,
    onOpenTicket: (String) -> Unit,
    onRetry: () -> Unit,
    onDelete: (String) -> Unit,
    onMessageShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            onMessageShown()
        }
    }
    var confirmingCode by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("E-Ticket Offline") })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding).fillMaxSize()
        when (val tickets = uiState.tickets) {
            LoadState.Loading -> LoadingView(modifier)
            is LoadState.Error -> ErrorView(tickets.message, onRetry, modifier)
            is LoadState.Ready -> if (tickets.data.isEmpty()) {
                EmptyView(
                    "Belum ada E-Ticket tersimpan",
                    "Buka pesanan yang sudah lunas, lalu tekan \"Simpan E-Ticket ke Perangkat\".",
                    modifier,
                )
            } else {
                LazyColumn(
                    modifier = modifier,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(tickets.data, key = { it.kodeETicket }) { saved ->
                        SavedTicketCard(
                            saved = saved,
                            onClick = { onOpenTicket(saved.kodeETicket) },
                            deleteEnabled = !uiState.isDeleting,
                            onDelete = { confirmingCode = saved.kodeETicket },
                        )
                    }
                }
            }
        }
    }

    confirmingCode?.let { kode ->
        ConfirmDeleteDialog(
            title = "Hapus E-Ticket?",
            message = "Berkas $kode dihapus dari perangkat ini saja. Pesananmu tetap ada dan bisa disimpan lagi.",
            onConfirm = {
                confirmingCode = null
                onDelete(kode)
            },
            onDismiss = { confirmingCode = null },
        )
    }
}

@Composable
private fun SavedTicketCard(saved: SavedETicket, onClick: () -> Unit, deleteEnabled: Boolean, onDelete: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(saved.kodeETicket, style = MaterialTheme.typography.labelLarge)
            val ticket = saved.ticket
            if (ticket == null) {
                Text(
                    "Berkas E-Ticket rusak",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Text(ticket.judulEvent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(Formatters.eventDateTime(ticket.tanggalMulai), style = MaterialTheme.typography.bodyMedium)
                Text("${ticket.jumlahTiket} tiket ${ticket.namaKategori}", style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(
                onClick = onDelete,
                enabled = deleteEnabled,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.align(Alignment.End),
            ) { Text("Hapus dari Perangkat") }
        }
    }
}

@Preview(showBackground = true, heightDp = 600)
@Composable
private fun ETicketListPreview() {
    val start = LocalDateTime.of(2027, 1, 16, 18, 0)
    val ticket = ETicket(
        "ETK-7F3A9C21", "GH-20261226-0015", "Budi Santoso", "VIP", 2, "Jakarta Rock Night 2026",
        "Istora Senayan", "Jakarta", "Jl. Pintu Satu", start, start.withHour(23), start.minusWeeks(3),
    )
    GigsHubTheme {
        ETicketListContent(
            uiState = ETicketListUiState(
                LoadState.Ready(listOf(SavedETicket(ticket.kodeETicket, ticket), SavedETicket("ETK-00000000", null))),
            ),
            onOpenTicket = {}, onRetry = {}, onDelete = {}, onMessageShown = {},
        )
    }
}
