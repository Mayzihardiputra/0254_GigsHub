package com.example.gigshub.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.gigshub.core.ui.theme.GigsHubTheme

/**
 * Dashboard untuk peran ORGANIZER (penyelenggara).
 * Menu CRUD event, lineup, kategori tiket, dan check-in ditambahkan pada Week 6–7.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrganizerDashboardScreen(nama: String, onOpenProfile: () -> Unit, onOpenManageEvents: () -> Unit) {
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
            FeatureCard("Pesanan & Check-in", "Lihat pesanan masuk dan validasi E-Ticket di pintu masuk.")
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OrganizerDashboardPreview() {
    GigsHubTheme { OrganizerDashboardScreen(nama = "Organizer GigsHub", onOpenProfile = {}, onOpenManageEvents = {}) }
}
