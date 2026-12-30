package com.example.gigshub.feature.event.catalog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.ui.components.EmptyView
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.domain.model.CatalogFilterOptions
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.feature.event.list.EVENT_SEARCH_PLACEHOLDER
import com.example.gigshub.feature.event.list.EventListBody
import com.example.gigshub.core.ui.list.PagedListContent
import com.example.gigshub.core.ui.list.SearchField
import com.example.gigshub.core.ui.list.FilterChipRow
import java.time.LocalDateTime

/** Layar Jelajahi Event (User): katalog event PUBLISHED dengan pencarian dan filter genre/kota (FR-13, FR-17). */
@Composable
fun CatalogScreen(
    onOpenEvent: (idEvent: Long) -> Unit,
    viewModel: CatalogViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filterOptions by viewModel.filterOptions.collectAsStateWithLifecycle()

    // Isi tab disimpan saat berpindah tab, jadi katalog diperbarui setiap kali tampil lagi.
    LifecycleResumeEffect(viewModel) {
        viewModel.onShown()
        onPauseOrDispose { }
    }

    CatalogContent(
        uiState = uiState,
        filterOptions = filterOptions,
        onEventClick = onOpenEvent,
        onQueryChange = viewModel::onQueryChange,
        onGenreChange = viewModel::onGenreChange,
        onKotaChange = viewModel::onKotaChange,
        onRetry = viewModel::reload,
        onLoadMore = viewModel::loadMore,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogContent(
    uiState: CatalogUiState,
    filterOptions: CatalogFilterOptions,
    onEventClick: (Long) -> Unit,
    onQueryChange: (String) -> Unit,
    onGenreChange: (String?) -> Unit,
    onKotaChange: (String?) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Jelajahi Event") })
        },
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).fillMaxSize()) {
            SearchField(uiState.query, onQueryChange, placeholder = EVENT_SEARCH_PLACEHOLDER, modifier = Modifier.padding(top = 12.dp))

            if (filterOptions.genres.isNotEmpty()) {
                FilterChipRow(
                    allLabel = "Semua genre",
                    options = filterOptions.genres,
                    selected = uiState.filter.genre,
                    onSelect = onGenreChange,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            if (filterOptions.kota.isNotEmpty()) {
                FilterChipRow(
                    allLabel = "Semua kota",
                    options = filterOptions.kota,
                    selected = uiState.filter.kota,
                    onSelect = onKotaChange,
                )
            }

            EventListBody(
                content = uiState.content,
                onEventClick = onEventClick,
                onRetry = onRetry,
                onLoadMore = onLoadMore,
                // Katalog hanya berisi event PUBLISHED, jadi label status tidak perlu ditampilkan.
                showStatus = false,
                modifier = Modifier.weight(1f),
                emptyView = {
                    if (uiState.isFiltering) {
                        EmptyView("Event tidak ditemukan", "Coba kata kunci, genre, atau kota lain.")
                    } else {
                        EmptyView("Belum ada event", "Konser yang akan datang akan tampil di sini.")
                    }
                },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CatalogPreview() {
    val sample = Event(
        idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night 2026", deskripsi = "", genre = "Rock",
        namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "",
        tanggalMulai = LocalDateTime.of(2027, 1, 8, 18, 0), tanggalSelesai = LocalDateTime.of(2027, 1, 8, 23, 0),
        posterUrl = null, status = EventStatus.PUBLISHED, hargaMulai = 250000.0, ratingRataRata = 5.0, jumlahUlasan = 1,
    )
    GigsHubTheme {
        CatalogContent(
            uiState = CatalogUiState(
                filter = CatalogFilter(genre = "Rock"),
                content = PagedListContent.Content(items = listOf(sample), total = 1, canLoadMore = false),
            ),
            filterOptions = CatalogFilterOptions(genres = listOf("EDM", "Pop", "Rock"), kota = listOf("Bali", "Jakarta")),
            onEventClick = {}, onQueryChange = {}, onGenreChange = {}, onKotaChange = {},
            onRetry = {}, onLoadMore = {},
        )
    }
}
