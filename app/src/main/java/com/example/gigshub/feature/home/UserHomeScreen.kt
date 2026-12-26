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
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserHomeScreen(
    nama: String,
    onOpenProfile: () -> Unit,
    onOpenCatalog: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenETickets: () -> Unit,
    onOpenReviews: () -> Unit,
) {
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
            FeatureCard(
                "Pesanan Saya",
                "Bayar, batalkan, dan pantau tiket yang sudah kamu pesan.",
                onClick = onOpenOrders,
            )
            FeatureCard(
                "E-Ticket Offline",
                "Tunjukkan E-Ticket yang tersimpan di perangkat saat masuk venue, bahkan tanpa internet.",
                onClick = onOpenETickets,
            )
            FeatureCard(
                "Ulasan Saya",
                "Lihat, ubah, atau hapus ulasan untuk konser yang sudah kamu tonton.",
                onClick = onOpenReviews,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun UserHomePreview() {
    GigsHubTheme {
        UserHomeScreen(
            nama = "Budi Santoso", onOpenProfile = {}, onOpenCatalog = {}, onOpenOrders = {}, onOpenETickets = {},
            onOpenReviews = {},
        )
    }
}
