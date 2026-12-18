package com.example.gigshub.feature.event.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.ui.components.ErrorView
import com.example.gigshub.core.ui.components.LoadingView
import com.example.gigshub.core.ui.theme.CoffeeBrown
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Lineup
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.TicketCategory
import com.example.gigshub.feature.event.components.EventStatusBadge
import com.example.gigshub.feature.event.components.SalesStatusBadge
import java.time.LocalDateTime

/** Layar Detail Event (User): info event, lineup, kategori tiket beserta status penjualan, dan rating (FR-14). */
@Composable
fun EventDetailScreen(
    onBack: () -> Unit,
    viewModel: EventDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    EventDetailContent(uiState = uiState, onBack = onBack, onRetry = viewModel::load)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventDetailContent(uiState: EventDetailUiState, onBack: () -> Unit, onRetry: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Event") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
            )
        },
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding).fillMaxSize()
        when (uiState) {
            EventDetailUiState.Loading -> LoadingView(modifier)
            is EventDetailUiState.Error -> ErrorView(uiState.message, onRetry, modifier)
            is EventDetailUiState.Content -> EventDetailBody(uiState.event, modifier)
        }
    }
}

@Composable
private fun EventDetailBody(event: Event, modifier: Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Poster(event)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(event.judul, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(event.genre, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                // Katalog hanya berisi event PUBLISHED; status lain (mis. Dibatalkan) perlu terlihat jelas.
                if (event.status != EventStatus.PUBLISHED) EventStatusBadge(event.status)
            }
            Text(
                event.ratingRataRata?.let { "★ ${Formatters.rating(it)} · ${event.jumlahUlasan} ulasan" }
                    ?: "Belum ada ulasan",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        InfoRow("Jadwal", Formatters.eventSchedule(event.tanggalMulai, event.tanggalSelesai))
        InfoRow("Lokasi", "${event.namaVenue}, ${event.kota}\n${event.alamatVenue}")
        event.namaOrganizer?.let { InfoRow("Penyelenggara", it) }

        Section("Tentang Event") {
            Text(event.deskripsi, style = MaterialTheme.typography.bodyMedium)
        }

        Section("Lineup") {
            if (event.lineups.isEmpty()) {
                Text("Lineup belum diumumkan.", style = MaterialTheme.typography.bodyMedium)
            } else {
                event.lineups.forEachIndexed { index, lineup ->
                    if (index > 0) HorizontalDivider()
                    LineupRow(lineup)
                }
            }
        }

        Section("Tiket") {
            if (event.ticketCategories.isEmpty()) {
                Text("Tiket belum tersedia.", style = MaterialTheme.typography.bodyMedium)
            } else {
                event.ticketCategories.forEach { TicketCategoryCard(it) }
            }
        }
    }
}

/** Poster event; bila URL kosong atau gagal dimuat, yang terlihat adalah latar cokelat bertuliskan genre. */
@Composable
private fun Poster(event: Event) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CoffeeBrown),
        contentAlignment = Alignment.Center,
    ) {
        Text(event.genre, style = MaterialTheme.typography.headlineMedium, color = Color.White.copy(alpha = 0.6f))
        if (!event.posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = event.posterUrl,
                contentDescription = "Poster ${event.judul}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Composable
private fun LineupRow(lineup: Lineup) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            Formatters.timeRange(lineup.waktuMulai, lineup.waktuSelesai),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(96.dp),
        )
        Column {
            Text(lineup.namaArtis, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            Text("${lineup.genre} · ${lineup.panggung}", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Kartu kategori tiket. Tombol Beli ditambahkan bersama fitur pemesanan tiket. */
@Composable
private fun TicketCategoryCard(category: TicketCategory) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    category.namaKategori,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                SalesStatusBadge(category.statusPenjualan)
            }
            Text(
                Formatters.rupiah(category.harga),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            category.deskripsi?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
            Text(category.salesInfo(), style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Keterangan singkat sesuai status penjualan. */
private fun TicketCategory.salesInfo(): String = when (statusPenjualan) {
    SalesStatus.DIJUAL ->
        "Sisa $sisaKuota tiket · maks. $maksPerPesanan per pesanan · dijual hingga ${Formatters.eventDateTime(akhirJual)}"
    SalesStatus.BELUM_DIJUAL -> "Penjualan dibuka ${Formatters.eventDateTime(mulaiJual)}"
    SalesStatus.HABIS -> "Kuota tiket sudah habis terjual."
    SalesStatus.DITUTUP -> "Penjualan tiket kategori ini sudah ditutup."
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun EventDetailPreview() {
    val start = LocalDateTime.of(2027, 1, 8, 18, 0)
    val event = Event(
        idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night 2026",
        deskripsi = "Konser rock tahunan dengan band lokal terbaik.", genre = "Rock",
        namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "Jl. Pintu Satu Senayan, Jakarta Pusat",
        tanggalMulai = start, tanggalSelesai = start.withHour(23), posterUrl = null, status = EventStatus.PUBLISHED,
        hargaMulai = 250000.0, ratingRataRata = 5.0, jumlahUlasan = 1, namaOrganizer = "GigsHub Organizer",
        lineups = listOf(
            Lineup(1, 1, "The Upstairs", "New Wave", "Main Stage", start.withMinute(30), start.withHour(19).withMinute(30), 1, null),
        ),
        ticketCategories = listOf(
            TicketCategory(
                1, 1, "Presale", 250000.0, 300, 0, 300, 5, start.minusWeeks(3), start.minusDays(1),
                "Harga khusus pembelian awal.", true, SalesStatus.DIJUAL,
            ),
            TicketCategory(
                2, 1, "Early Bird", 200000.0, 100, 100, 0, 5, start.minusWeeks(3), start.minusDays(1),
                null, true, SalesStatus.HABIS,
            ),
        ),
    )
    GigsHubTheme { EventDetailContent(EventDetailUiState.Content(event), onBack = {}, onRetry = {}) }
}
