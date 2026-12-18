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
 * Halaman utama untuk peran USER (penonton).
 * Pesanan, E-Ticket, dan Ulasan ditambahkan pada Week 7.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserHomeScreen(nama: String, onOpenProfile: () -> Unit, onOpenCatalog: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("GigsHub") },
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
                roleLabel = "Penonton",
                subtitle = "Temukan konser seru dan amankan tiketmu.",
            )
            FeatureCard(
                "Jelajahi Event",
                "Lihat konser yang akan datang beserta lineup artisnya.",
                onClick = onOpenCatalog,
            )
            FeatureCard("Pesanan Saya", "Pantau status pembelian tiket yang sudah kamu pesan.")
            FeatureCard("E-Ticket", "Simpan dan tunjukkan E-Ticket saat masuk venue, bahkan tanpa internet.")
            FeatureCard("Ulasan", "Beri rating dan ulasan untuk konser yang sudah kamu tonton.")
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun UserHomePreview() {
    GigsHubTheme { UserHomeScreen(nama = "Budi Santoso", onOpenProfile = {}, onOpenCatalog = {}) }
}
