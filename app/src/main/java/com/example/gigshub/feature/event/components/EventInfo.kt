package com.example.gigshub.feature.event.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.ui.theme.CoffeeBrown
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Lineup

/**
 * Bagian informasi event yang dipakai detail User dan detail Organizer:
 * poster, judul, genre, rating, jadwal, lokasi, penyelenggara, dan deskripsi.
 *
 * [alwaysShowStatus] true untuk Organizer (status selalu terlihat); User hanya melihat status
 * bila bukan PUBLISHED, mis. Dibatalkan.
 */
@Composable
fun EventInfoSection(event: Event, alwaysShowStatus: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        EventPoster(event)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(event.judul, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(event.genre, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                if (alwaysShowStatus || event.status != EventStatus.PUBLISHED) EventStatusBadge(event.status)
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

        DetailSection("Tentang Event") {
            Text(event.deskripsi, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Judul bagian pada halaman detail (ditandai heading untuk TalkBack). */
@Composable
fun DetailSection(title: String, content: @Composable () -> Unit) {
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

/** Satu baris rundown: jam tampil, nama artis, genre, dan panggung. */
@Composable
fun LineupRow(lineup: Lineup, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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

/** Poster event; bila URL kosong atau gagal dimuat, yang terlihat adalah latar cokelat bertuliskan genre. */
@Composable
private fun EventPoster(event: Event) {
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
