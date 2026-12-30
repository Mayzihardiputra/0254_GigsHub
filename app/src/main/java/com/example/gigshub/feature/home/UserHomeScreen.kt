package com.example.gigshub.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.ui.components.GigsHubLogo
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.di.AppViewModelProvider
import com.example.gigshub.feature.event.components.EventCard

/** Beranda peran USER (penonton): iklan festival yang tersedia. Menu lain ada di menu bawah. */
@Composable
fun UserHomeScreen(
    nama: String,
    onOpenEvent: (idEvent: Long) -> Unit,
    onOpenCatalog: () -> Unit,
    viewModel: UserHomeViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val events by viewModel.events.collectAsStateWithLifecycle()

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    UserHomeContent(nama, events, onOpenEvent, onOpenCatalog, onRetry = viewModel::refresh)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserHomeContent(
    nama: String,
    events: LoadState<HomeEvents>,
    onOpenEvent: (Long) -> Unit,
    onOpenCatalog: () -> Unit,
    onRetry: () -> Unit,
) {
    val sidePadding = Modifier.padding(horizontal = 16.dp)
    Scaffold(
        topBar = { TopAppBar(title = { GigsHubLogo(width = 140.dp) }) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.padding(innerPadding).fillMaxSize(),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(sidePadding, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Halo, $nama!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Temukan konser seru dan amankan tiketmu.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            item {
                SectionHeader("Festival Terdekat", sidePadding) {
                    TextButton(onClick = onOpenCatalog) { Text("Lihat Semua") }
                }
            }
            when (events) {
                LoadState.Loading -> item {
                    Box(Modifier.fillMaxWidth().height(220.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is LoadState.Error -> item {
                    MessageCard(sidePadding) {
                        Text(events.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        Text(
                            "E-Ticket yang sudah tersimpan tetap bisa dibuka dari menu E-Ticket.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Button(onClick = onRetry) { Text("Coba Lagi") }
                    }
                }

                is LoadState.Ready -> {
                    if (events.data.banners.isEmpty()) {
                        item {
                            MessageCard(sidePadding) {
                                Text("Belum ada festival", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Konser yang akan datang akan tampil di sini.",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    } else {
                        item { EventBannerCarousel(events.data.banners, onOpenEvent) }
                    }
                    if (events.data.others.isNotEmpty()) {
                        item { SectionHeader("Festival Lainnya", sidePadding) }
                        items(events.data.others, key = { it.idEvent }) { event ->
                            EventCard(event, sidePadding, showStatus = false, onClick = { onOpenEvent(event.idEvent) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        action()
    }
}

@Composable
private fun MessageCard(modifier: Modifier, content: @Composable () -> Unit) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Preview(showBackground = true)
@Composable
private fun UserHomePreview() {
    GigsHubTheme {
        UserHomeContent(
            nama = "Budi Santoso",
            events = LoadState.Ready(
                HomeEvents(
                    banners = listOf(previewEvent, previewEvent.copy(idEvent = 2)),
                    others = listOf(previewEvent.copy(idEvent = 3)),
                ),
            ),
            onOpenEvent = {}, onOpenCatalog = {}, onRetry = {},
        )
    }
}
