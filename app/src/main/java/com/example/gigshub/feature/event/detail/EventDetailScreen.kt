package com.example.gigshub.feature.event.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.ui.components.ErrorView
import com.example.gigshub.core.ui.components.LoadingView
import com.example.gigshub.core.ui.components.showLatest
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Lineup
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.TicketCategory
import com.example.gigshub.feature.event.components.DetailSection
import com.example.gigshub.feature.event.components.EventInfoSection
import com.example.gigshub.feature.event.components.LineupRow
import com.example.gigshub.feature.event.components.TicketCategoryCard
import com.example.gigshub.feature.review.event.UserEventReviewsTab
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** Layar Detail Event (User): tab Info (event, lineup, tiket, dan rating; FR-14) dan tab Ulasan ([UserEventReviewsTab]). */
@Composable
fun EventDetailScreen(
    onBack: () -> Unit,
    onBuyTicket: (idEvent: Long, idKategoriTiket: Long) -> Unit,
    openReviews: Boolean = false,
    viewModel: EventDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Sisa kuota dan status penjualan bisa berubah setelah memesan atau membatalkan tiket.
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    EventDetailContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        openReviews = openReviews,
        onBack = onBack,
        onRetry = viewModel::load,
        onBuyTicket = onBuyTicket,
        reviewsTab = {
            UserEventReviewsTab(
                onReviewMessage = { message ->
                    viewModel.refresh() // rata-rata rating dan jumlah ulasan pada tab Info
                    scope.launch { snackbarHostState.showLatest(message) }
                },
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventDetailContent(
    uiState: EventDetailUiState,
    snackbarHostState: SnackbarHostState,
    openReviews: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onBuyTicket: (idEvent: Long, idKategoriTiket: Long) -> Unit,
    /** Tab Ulasan punya ViewModel sendiri, sehingga datanya baru dimuat saat tab dibuka. */
    reviewsTab: @Composable () -> Unit,
) {
    var showReviews by rememberSaveable { mutableStateOf(openReviews) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Event") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding).fillMaxSize()
        when (uiState) {
            EventDetailUiState.Loading -> LoadingView(modifier)
            is EventDetailUiState.Error -> ErrorView(uiState.message, onRetry, modifier)
            is EventDetailUiState.Content -> Column(modifier) {
                PrimaryTabRow(selectedTabIndex = if (showReviews) 1 else 0) {
                    Tab(selected = !showReviews, onClick = { showReviews = false }, text = { Text("Info") })
                    Tab(
                        selected = showReviews,
                        onClick = { showReviews = true },
                        text = { Text("Ulasan (${uiState.event.jumlahUlasan})") },
                    )
                }
                Box(Modifier.weight(1f)) {
                    if (showReviews) reviewsTab() else EventDetailBody(uiState.event, onBuyTicket, Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun EventDetailBody(
    event: Event,
    onBuyTicket: (idEvent: Long, idKategoriTiket: Long) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        EventInfoSection(event)

        DetailSection("Lineup") {
            if (event.lineups.isEmpty()) {
                Text("Lineup belum diumumkan.", style = MaterialTheme.typography.bodyMedium)
            } else {
                event.lineups.forEachIndexed { index, lineup ->
                    if (index > 0) HorizontalDivider()
                    LineupRow(lineup)
                }
            }
        }

        DetailSection("Tiket") {
            if (event.ticketCategories.isEmpty()) {
                Text("Tiket belum tersedia.", style = MaterialTheme.typography.bodyMedium)
            } else {
                event.ticketCategories.forEach { category ->
                    TicketCategoryCard(
                        category = category,
                        onBuy = { onBuyTicket(event.idEvent, category.idKategoriTiket) },
                        buyEnabled = event.status == EventStatus.PUBLISHED,
                    )
                }
            }
        }
    }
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
    GigsHubTheme {
        EventDetailContent(
            EventDetailUiState.Content(event), remember { SnackbarHostState() }, openReviews = false,
            onBack = {}, onRetry = {}, onBuyTicket = { _, _ -> }, reviewsTab = {},
        )
    }
}
