package com.example.gigshub.feature.event.manage

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.ui.components.EmptyView
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.feature.event.list.EVENT_SEARCH_PLACEHOLDER
import com.example.gigshub.feature.event.list.EventListBody
import com.example.gigshub.core.ui.list.PagedListContent
import com.example.gigshub.core.ui.list.SearchField
import com.example.gigshub.core.ui.list.FilterChipRow
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** Layar Kelola Event (Organizer): Read + Search + filter status (FR-13, FR-17, FR-18). */
@Composable
fun ManageEventsScreen(
    onCreateEvent: () -> Unit,
    onOpenEvent: (idEvent: Long) -> Unit,
    /** Pesan dari formulir (mis. "Event berhasil dihapus."); daftar dimuat ulang lalu pesan ditampilkan. */
    resultMessage: String?,
    onResultMessageShown: () -> Unit,
    /** true bila ada event yang diubah dari layar lain; daftar dimuat ulang tanpa Snackbar. */
    reloadRequested: Boolean = false,
    onReloadHandled: () -> Unit = {},
    viewModel: ManageEventsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Isi tab disimpan saat berpindah tab, jadi daftar diperbarui setiap kali tampil lagi.
    LifecycleResumeEffect(viewModel) {
        viewModel.onShown()
        onPauseOrDispose { }
    }

    LaunchedEffect(reloadRequested) {
        if (reloadRequested) {
            viewModel.reload()
            onReloadHandled()
        }
    }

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
        onCreateEvent = onCreateEvent,
        onEventClick = onOpenEvent,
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
    onCreateEvent: () -> Unit,
    onEventClick: (Long) -> Unit,
    onQueryChange: (String) -> Unit,
    onStatusFilterChange: (EventStatus?) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Kelola Event") })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onCreateEvent) { Text("+ Tambah Event") }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).fillMaxSize()) {
            SearchField(uiState.query, onQueryChange, placeholder = EVENT_SEARCH_PLACEHOLDER, modifier = Modifier.padding(top = 12.dp))

            FilterChipRow(
                allLabel = "Semua",
                options = EventStatus.entries,
                selected = uiState.filter,
                onSelect = onStatusFilterChange,
                label = { it.label },
                modifier = Modifier.padding(top = 4.dp),
            )

            EventListBody(
                content = uiState.content,
                onEventClick = onEventClick,
                onRetry = onRetry,
                onLoadMore = onLoadMore,
                // Ruang bawah ekstra agar kartu terakhir tidak tertutup tombol Tambah Event.
                bottomPadding = 96.dp,
                modifier = Modifier.weight(1f),
                emptyView = {
                    if (uiState.isFiltering) {
                        EmptyView("Event tidak ditemukan", "Coba kata kunci atau filter status lain.")
                    } else {
                        EmptyView("Belum ada event", "Tekan \"Tambah Event\" untuk membuat event pertamamu.")
                    }
                },
            )
        }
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
                filter = null,
                content = PagedListContent.Content(
                    items = listOf(sample, sample.copy(idEvent = 2, judul = "Bandung Jazz Evening", status = EventStatus.DRAFT, hargaMulai = null)),
                    total = 2,
                    canLoadMore = false,
                ),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onCreateEvent = {}, onEventClick = {},
            onQueryChange = {}, onStatusFilterChange = {}, onRetry = {}, onLoadMore = {},
        )
    }
}
