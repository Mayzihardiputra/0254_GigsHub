package com.example.gigshub.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.OrderSummary
import com.example.gigshub.domain.model.OrganizerSummary
import com.example.gigshub.feature.order.components.StatTile

/**
 * Dashboard untuk peran ORGANIZER (penyelenggara).
 * Menampilkan ringkasan penjualan seluruh event dan menu kelola event.
 */
@Composable
fun OrganizerDashboardScreen(
    nama: String,
    onOpenProfile: () -> Unit,
    onOpenManageEvents: () -> Unit,
    viewModel: OrganizerDashboardViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val summary by viewModel.summary.collectAsStateWithLifecycle()

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    OrganizerDashboardContent(nama, summary, onOpenProfile, onOpenManageEvents, onRetrySummary = viewModel::refresh)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrganizerDashboardContent(
    nama: String,
    summary: LoadState<OrganizerSummary>,
    onOpenProfile: () -> Unit,
    onOpenManageEvents: () -> Unit,
    onRetrySummary: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dashboard Organizer") },
                actions = { TextButton(onClick = onOpenProfile) { Text("Profil") } },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GreetingCard(
                nama = nama,
                roleLabel = "Penyelenggara",
                subtitle = "Kelola event konser dan pantau penjualan tiket.",
            )
            SummarySection(summary, onRetrySummary)
            FeatureCard(
                "Kelola Event",
                "Buat, ubah, publikasikan, dan hapus event konser.",
                onClick = onOpenManageEvents,
            )
            FeatureCard(
                "Lineup Artis",
                "Atur daftar artis dan jadwal tampil: pilih event di Kelola Event, lalu buka tab Lineup.",
                onClick = onOpenManageEvents,
            )
            FeatureCard(
                "Kategori Tiket",
                "Atur harga, kuota, dan periode penjualan: pilih event di Kelola Event, lalu buka tab Tiket.",
                onClick = onOpenManageEvents,
            )
            FeatureCard(
                "Pesanan & Check-in",
                "Lihat pesanan masuk dan validasi E-Ticket: pilih event di Kelola Event, lalu buka tab Pesanan.",
                onClick = onOpenManageEvents,
            )
            FeatureCard(
                "Ulasan Penonton",
                "Baca rating dan komentar penonton: pilih event di Kelola Event, lalu buka tab Ulasan.",
                onClick = onOpenManageEvents,
            )
        }
    }
}

/** Ringkasan seluruh event milik Organizer; bila gagal dimuat, menu di bawahnya tetap bisa dipakai. */
@Composable
private fun SummarySection(summary: LoadState<OrganizerSummary>, onRetry: () -> Unit) {
    if (summary is LoadState.Error) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(summary.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = onRetry, modifier = Modifier.align(Alignment.End)) { Text("Coba Lagi") }
            }
        }
        return
    }

    // Selama memuat, kotak sudah tampil dengan "…" agar menu di bawahnya tidak bergeser.
    val data = (summary as? LoadState.Ready)?.data
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Jumlah Event", data?.jumlahEvent?.toString() ?: "…", Modifier.weight(1f))
            StatTile("Tiket Terjual", data?.orders?.tiketTerjual?.toString() ?: "…", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Pendapatan", data?.let { Formatters.rupiah(it.orders.pendapatan) } ?: "…", Modifier.weight(1f))
            StatTile(
                "Sudah Check-in",
                data?.let { "${it.orders.tiketCheckIn} dari ${it.orders.tiketTerjual}" } ?: "…",
                Modifier.weight(1f),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OrganizerDashboardPreview() {
    GigsHubTheme {
        OrganizerDashboardContent(
            nama = "Organizer GigsHub",
            summary = LoadState.Ready(OrganizerSummary(jumlahEvent = 5, orders = OrderSummary(12, 6_250_000.0, 4))),
            onOpenProfile = {}, onOpenManageEvents = {}, onRetrySummary = {},
        )
    }
}
