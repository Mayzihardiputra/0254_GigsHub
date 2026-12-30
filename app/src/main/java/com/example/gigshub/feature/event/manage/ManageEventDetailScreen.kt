package com.example.gigshub.feature.event.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.ui.components.EmptyView
import com.example.gigshub.core.ui.components.ErrorView
import com.example.gigshub.core.ui.components.LoadingView
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Lineup
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.feature.event.components.EventInfoSection
import com.example.gigshub.feature.event.components.LineupFilters
import com.example.gigshub.feature.event.components.LineupRow
import com.example.gigshub.feature.event.components.TicketCategoryCard
import com.example.gigshub.feature.order.manage.EventOrdersTab
import com.example.gigshub.feature.review.event.OrganizerEventReviewsTab
import com.example.gigshub.core.ui.list.SearchField
import com.example.gigshub.core.ui.list.FilterChipRow
import kotlinx.coroutines.launch
import java.time.LocalDateTime

private enum class DetailTab(val title: String) { INFO("Info"), LINEUP("Lineup"), TIKET("Tiket"), PESANAN("Pesanan"), ULASAN("Ulasan") }

/**
 * Detail event milik Organizer: tab Info (tombol Ubah membuka formulir event), tab Lineup
 * (FR-19 s.d. FR-24), tab Tiket (kategori tiket, FR-25 s.d. FR-31), tab Pesanan ([EventOrdersTab]),
 * dan tab Ulasan ([OrganizerEventReviewsTab]).
 */
@Composable
fun ManageEventDetailScreen(
    onBack: () -> Unit,
    onEditEvent: (idEvent: Long) -> Unit,
    onAddLineup: (idEvent: Long) -> Unit,
    onEditLineup: (idEvent: Long, idLineup: Long) -> Unit,
    onAddTicket: (idEvent: Long) -> Unit,
    onEditTicket: (idEvent: Long, idKategoriTiket: Long) -> Unit,
    /** Pesan dari formulir event/lineup; data dimuat ulang lalu pesan ditampilkan. */
    resultMessage: String?,
    onResultMessageShown: () -> Unit,
    viewModel: ManageEventDetailViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(resultMessage) {
        if (resultMessage != null) {
            viewModel.reload()
            // Snackbar di scope terpisah: menghapus pesan memicu ulang efek ini dan akan membatalkannya.
            scope.launch { snackbarHostState.showSnackbar(resultMessage) }
            onResultMessageShown()
        }
    }

    ManageEventDetailContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onEditEvent = { onEditEvent(viewModel.idEvent) },
        onAddLineup = { onAddLineup(viewModel.idEvent) },
        onLineupClick = { idLineup -> onEditLineup(viewModel.idEvent, idLineup) },
        onLineupQueryChange = viewModel::onLineupQueryChange,
        onLineupStageChange = viewModel::onLineupStageChange,
        onAddTicket = { onAddTicket(viewModel.idEvent) },
        onTicketClick = { idKategori -> onEditTicket(viewModel.idEvent, idKategori) },
        onTicketQueryChange = viewModel::onTicketQueryChange,
        onTicketStatusChange = viewModel::onTicketStatusChange,
        onRetryEvent = viewModel::loadEvent,
        onRetryLineups = viewModel::reloadLineups,
        onRetryTickets = viewModel::reloadTickets,
        ordersTab = { EventOrdersTab() },
        reviewsTab = { OrganizerEventReviewsTab() },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageEventDetailContent(
    uiState: ManageEventDetailUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onEditEvent: () -> Unit,
    onAddLineup: () -> Unit,
    onLineupClick: (Long) -> Unit,
    onLineupQueryChange: (String) -> Unit,
    onLineupStageChange: (String?) -> Unit,
    onAddTicket: () -> Unit,
    onTicketClick: (Long) -> Unit,
    onTicketQueryChange: (String) -> Unit,
    onTicketStatusChange: (SalesStatus?) -> Unit,
    onRetryEvent: () -> Unit,
    onRetryLineups: () -> Unit,
    onRetryTickets: () -> Unit,
    /** Tab Pesanan dan Ulasan punya ViewModel sendiri, sehingga datanya baru dimuat saat tab dibuka. */
    ordersTab: @Composable () -> Unit,
    reviewsTab: @Composable () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(DetailTab.INFO.ordinal) }
    val tab = DetailTab.entries[selectedTab]

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Event") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
                actions = {
                    TextButton(onClick = onEditEvent, enabled = uiState.event is LoadState.Ready) { Text("Ubah") }
                },
            )
        },
        floatingActionButton = {
            when (tab) {
                DetailTab.LINEUP -> ExtendedFloatingActionButton(onClick = onAddLineup) { Text("+ Tambah Lineup") }
                DetailTab.TIKET -> ExtendedFloatingActionButton(onClick = onAddTicket) { Text("+ Tambah Tiket") }
                DetailTab.INFO, DetailTab.PESANAN, DetailTab.ULASAN -> Unit
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).fillMaxSize()) {
            PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
                DetailTab.entries.forEach { item ->
                    Tab(
                        selected = tab == item,
                        onClick = { selectedTab = item.ordinal },
                        text = { Text(item.tabLabel(uiState)) },
                    )
                }
            }
            Box(Modifier.weight(1f)) {
                when (tab) {
                    DetailTab.INFO -> InfoTab(uiState.event, onRetryEvent)
                    DetailTab.LINEUP ->
                        LineupTab(uiState, onLineupQueryChange, onLineupStageChange, onLineupClick, onRetryLineups)
                    DetailTab.TIKET -> TicketTab(uiState, onTicketQueryChange, onTicketStatusChange, onTicketClick, onRetryTickets)
                    DetailTab.PESANAN -> ordersTab()
                    DetailTab.ULASAN -> reviewsTab()
                }
            }
        }
    }
}

/** Label tab menampilkan jumlah data bila sudah dimuat tanpa kata kunci/filter, mis. "Lineup (3)". */
private fun DetailTab.tabLabel(uiState: ManageEventDetailUiState): String {
    val count = when (this) {
        DetailTab.INFO, DetailTab.PESANAN -> null
        DetailTab.ULASAN -> (uiState.event as? LoadState.Ready)?.data?.jumlahUlasan
        DetailTab.LINEUP -> (uiState.lineups as? LoadState.Ready)?.data?.size?.takeIf { uiState.lineupQuery.isBlank() }
        DetailTab.TIKET -> (uiState.tickets as? LoadState.Ready)?.data?.size
            ?.takeIf { uiState.ticketQuery.isBlank() && uiState.ticketStatus == null }
    }
    return if (count != null) "$title ($count)" else title
}

@Composable
private fun InfoTab(event: LoadState<Event>, onRetry: () -> Unit) {
    when (event) {
        LoadState.Loading -> LoadingView()
        is LoadState.Error -> ErrorView(event.message, onRetry)
        is LoadState.Ready -> Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            EventInfoSection(event.data, alwaysShowStatus = true)
        }
    }
}

@Composable
private fun LineupTab(
    uiState: ManageEventDetailUiState,
    onQueryChange: (String) -> Unit,
    onStageChange: (String?) -> Unit,
    onLineupClick: (Long) -> Unit,
    onRetry: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
        LineupFilters(
            query = uiState.lineupQuery,
            onQueryChange = onQueryChange,
            stages = uiState.lineupStages,
            selectedStage = uiState.lineupStage,
            onStageChange = onStageChange,
        )
        Box(Modifier.weight(1f)) {
            when (val lineups = uiState.lineups) {
                LoadState.Loading -> LoadingView()
                is LoadState.Error -> ErrorView(lineups.message, onRetry)
                is LoadState.Ready ->
                    if (uiState.visibleLineups.isEmpty()) {
                        if (uiState.lineupQuery.isNotBlank() || uiState.lineupStage != null) {
                            EmptyView("Lineup tidak ditemukan", "Coba nama artis, genre, atau panggung lain.")
                        } else {
                            EmptyView("Belum ada lineup", "Tekan \"Tambah Lineup\" untuk menambahkan artis.")
                        }
                    } else {
                        LineupList(uiState.visibleLineups, onLineupClick)
                    }
            }
        }
    }
}

@Composable
private fun TicketTab(
    uiState: ManageEventDetailUiState,
    onQueryChange: (String) -> Unit,
    onStatusChange: (SalesStatus?) -> Unit,
    onTicketClick: (Long) -> Unit,
    onRetry: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
        SearchField(
            query = uiState.ticketQuery,
            onQueryChange = onQueryChange,
            placeholder = "Cari nama kategori",
        )
        FilterChipRow(
            allLabel = "Semua",
            options = SalesStatus.entries,
            selected = uiState.ticketStatus,
            onSelect = onStatusChange,
            label = { it.label },
            modifier = Modifier.padding(top = 4.dp),
        )
        Box(Modifier.weight(1f)) {
            when (val tickets = uiState.tickets) {
                LoadState.Loading -> LoadingView()
                is LoadState.Error -> ErrorView(tickets.message, onRetry)
                is LoadState.Ready ->
                    if (tickets.data.isEmpty()) {
                        if (uiState.ticketQuery.isNotBlank() || uiState.ticketStatus != null) {
                            EmptyView("Kategori tidak ditemukan", "Coba kata kunci atau status penjualan lain.")
                        } else {
                            EmptyView("Belum ada kategori tiket", "Tekan \"Tambah Tiket\" agar penonton dapat membeli tiket.")
                        }
                    } else {
                        LazyColumn(
                            // Ruang bawah ekstra agar kartu terakhir tidak tertutup tombol Tambah Tiket.
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(tickets.data, key = { it.idKategoriTiket }) { category ->
                                TicketCategoryCard(
                                    category = category,
                                    forOrganizer = true,
                                    onClick = { onTicketClick(category.idKategoriTiket) },
                                )
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun LineupList(lineups: List<Lineup>, onLineupClick: (Long) -> Unit) {
    LazyColumn(
        // Ruang bawah ekstra agar kartu terakhir tidak tertutup tombol Tambah Lineup.
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(lineups, key = { it.idLineup }) { lineup ->
            Card(onClick = { onLineupClick(lineup.idLineup) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    LineupRow(lineup)
                    Text(
                        "Urutan ${lineup.urutanTampil} · ${Formatters.date(lineup.waktuMulai)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ManageEventDetailPreview() {
    val start = LocalDateTime.of(2027, 1, 8, 18, 0)
    val lineups = listOf(
        Lineup(1, 1, "The Upstairs", "New Wave", "Main Stage", start.withMinute(30), start.withHour(19).withMinute(30), 1, null),
        Lineup(2, 1, "Burgerkill", "Metal", "Main Stage", start.withHour(19).withMinute(45), start.withHour(20).withMinute(45), 2, null),
    )
    val event = Event(
        idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night 2026", deskripsi = "Konser rock tahunan.", genre = "Rock",
        namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "Jl. Pintu Satu", tanggalMulai = start,
        tanggalSelesai = start.withHour(23), posterUrl = null, status = EventStatus.PUBLISHED, hargaMulai = 250000.0,
        ratingRataRata = 5.0, jumlahUlasan = 1,
    )
    GigsHubTheme {
        ManageEventDetailContent(
            uiState = ManageEventDetailUiState(event = LoadState.Ready(event), lineups = LoadState.Ready(lineups)),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {}, onEditEvent = {}, onAddLineup = {}, onLineupClick = {}, onLineupQueryChange = {},
            onLineupStageChange = {},
            onAddTicket = {}, onTicketClick = {}, onTicketQueryChange = {}, onTicketStatusChange = {},
            onRetryEvent = {}, onRetryLineups = {}, onRetryTickets = {}, ordersTab = {}, reviewsTab = {},
        )
    }
}
