package com.example.gigshub.feature.event.manage

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.ui.components.EmptyView
import com.example.gigshub.core.ui.components.ErrorView
import com.example.gigshub.core.ui.components.LoadingView
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.feature.event.components.EventCard
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** Layar Kelola Event (Organizer): Read + Search + filter status (FR-13, FR-17, FR-18). */
@Composable
fun ManageEventsScreen(
    onBack: () -> Unit,
    onCreateEvent: () -> Unit,
    onEditEvent: (idEvent: Long) -> Unit,
    /** Pesan dari formulir (mis. "Event berhasil dihapus."); daftar dimuat ulang lalu pesan ditampilkan. */
    resultMessage: String?,
    onResultMessageShown: () -> Unit,
    viewModel: ManageEventsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(resultMessage) {
        if (resultMessage != null) {
            viewModel.reload()
            // Snackbar dijalankan di scope terpisah: menghapus pesan memicu ulang efek ini dan akan membatalkannya.
            scope.launch { snackbarHostState.showSnackbar(resultMessage) }
            onResultMessageShown()
        }
    }

    ManageEventsContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onCreateEvent = onCreateEvent,
        onEventClick = onEditEvent,
        onQueryChange = viewModel::onQueryChange,
        onStatusFilterChange = viewModel::onStatusFilterChange,
        onRetry = viewModel::reload,
        onLoadMore = viewModel::loadMore,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageEventsContent(
    uiState: ManageEventsUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onCreateEvent: () -> Unit,
    onEventClick: (Long) -> Unit,
    onQueryChange: (String) -> Unit,
    onStatusFilterChange: (EventStatus?) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val focusManager = LocalFocusManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kelola Event") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onCreateEvent) { Text("+ Tambah Event") }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).fillMaxSize()) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Cari judul, venue, kota, atau artis") },
                singleLine = true,
                trailingIcon = if (uiState.query.isNotEmpty()) {
                    { TextButton(onClick = { onQueryChange("") }) { Text("Hapus") } }
                } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            )

            StatusFilterRow(selected = uiState.statusFilter, onSelect = onStatusFilterChange)

            Box(Modifier.weight(1f)) {
                when (val content = uiState.content) {
                    EventListContent.Loading -> LoadingView()
                    is EventListContent.Error -> ErrorView(message = content.message, onRetry = onRetry)
                    is EventListContent.Content ->
                        if (content.events.isEmpty()) {
                            if (uiState.isFiltering) {
                                EmptyView("Event tidak ditemukan", "Coba kata kunci atau filter status lain.")
                            } else {
                                EmptyView("Belum ada event", "Tekan \"Tambah Event\" untuk membuat event pertamamu.")
                            }
                        } else {
                            EventList(content = content, onEventClick = onEventClick, onLoadMore = onLoadMore)
                        }
                }
            }
        }
    }
}

/** Chip filter status: Semua, Draf, Dipublikasikan, Selesai, Dibatalkan. */
@Composable
private fun StatusFilterRow(selected: EventStatus?, onSelect: (EventStatus?) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text("Semua") })
        EventStatus.entries.forEach { status ->
            FilterChip(selected = selected == status, onClick = { onSelect(status) }, label = { Text(status.label) })
        }
    }
}

@Composable
private fun EventList(content: EventListContent.Content, onEventClick: (Long) -> Unit, onLoadMore: () -> Unit) {
    val listState = rememberLazyListState()
    LoadMoreWhenAtEnd(listState, enabled = content.canLoadMore && content.loadMoreError == null, onLoadMore)

    LazyColumn(
        state = listState,
        // Ruang bawah ekstra agar kartu terakhir tidak tertutup tombol Tambah Event.
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                "${content.total} event",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        items(content.events, key = { it.idEvent }) { event ->
            EventCard(event = event, onClick = { onEventClick(event.idEvent) })
        }

        if (content.isLoadingMore) {
            item {
                Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                }
            }
        }
        content.loadMoreError?.let { message ->
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onLoadMore) { Text("Coba Lagi") }
                }
            }
        }
    }
}

/** Memuat halaman berikutnya ketika item terakhir sudah terlihat (paginasi, NFR-05). */
@Composable
private fun LoadMoreWhenAtEnd(listState: LazyListState, enabled: Boolean, onLoadMore: () -> Unit) {
    val reachedEnd by remember(listState) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            lastVisible >= listState.layoutInfo.totalItemsCount - 2
        }
    }
    LaunchedEffect(reachedEnd, enabled) {
        if (reachedEnd && enabled) onLoadMore()
    }
}

@Preview(showBackground = true)
@Composable
private fun ManageEventsPreview() {
    val sample = Event(
        idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night 2026", deskripsi = "", genre = "Rock",
        namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "",
        tanggalMulai = LocalDateTime.of(2026, 12, 20, 18, 0), tanggalSelesai = LocalDateTime.of(2026, 12, 20, 23, 0),
        posterUrl = null, status = EventStatus.PUBLISHED, hargaMulai = 250000.0, ratingRataRata = null, jumlahUlasan = 0,
    )
    GigsHubTheme {
        ManageEventsContent(
            uiState = ManageEventsUiState(
                content = EventListContent.Content(
                    events = listOf(sample, sample.copy(idEvent = 2, judul = "Bandung Jazz Evening", status = EventStatus.DRAFT, hargaMulai = null)),
                    total = 2,
                    canLoadMore = false,
                ),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {}, onCreateEvent = {}, onEventClick = {},
            onQueryChange = {}, onStatusFilterChange = {}, onRetry = {}, onLoadMore = {},
        )
    }
}
