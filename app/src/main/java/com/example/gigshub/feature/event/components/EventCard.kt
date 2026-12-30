package com.example.gigshub.feature.event.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.ui.theme.CoffeeBrown
import com.example.gigshub.core.ui.theme.Error
import com.example.gigshub.core.ui.theme.Espresso
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.example.gigshub.core.ui.theme.Latte
import com.example.gigshub.core.ui.theme.Success
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.SalesStatus
import java.time.LocalDateTime

/**
 * Kartu ringkas event untuk daftar (Kelola Event dan katalog).
 * [showStatus] menampilkan label status; katalog User tidak memerlukannya karena selalu PUBLISHED.
 */
@Composable
fun EventCard(
    event: Event,
    modifier: Modifier = Modifier,
    showStatus: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    event.judul,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showStatus) EventStatusBadge(event.status)
            }
            Text(Formatters.eventDateTime(event.tanggalMulai), style = MaterialTheme.typography.bodyMedium)
            Text(
                "${event.namaVenue}, ${event.kota}",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    event.hargaMulai?.let { "Mulai ${Formatters.rupiah(it)}" } ?: "Belum ada tiket",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text("· ${event.genre}", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth()) { content() }
    } else {
        Card(modifier = modifier.fillMaxWidth()) { content() }
    }
}

/** Label status event berwarna: Draf (latte), Dipublikasikan (hijau), Selesai (cokelat), Dibatalkan (merah). */
@Composable
fun EventStatusBadge(status: EventStatus, modifier: Modifier = Modifier) {
    val color = when (status) {
        EventStatus.DRAFT -> Latte
        EventStatus.PUBLISHED -> Success
        EventStatus.SELESAI -> CoffeeBrown
        EventStatus.DIBATALKAN -> Error
    }
    StatusBadge(status.label, color, modifier)
}

/** Label status penjualan tiket (FR-31): Dijual (hijau), Belum Dijual (latte), Habis (merah), Ditutup (cokelat). */
@Composable
fun SalesStatusBadge(status: SalesStatus, modifier: Modifier = Modifier) {
    val color = when (status) {
        SalesStatus.DIJUAL -> Success
        SalesStatus.BELUM_DIJUAL -> Latte
        SalesStatus.HABIS -> Error
        SalesStatus.DITUTUP -> CoffeeBrown
    }
    StatusBadge(status.label, color, modifier)
}

/** Label status berbentuk pil, dipakai bersama oleh status event, penjualan, dan pesanan. */
@Composable
internal fun StatusBadge(text: String, color: Color, modifier: Modifier) {
    // Teks putih sulit dibaca di atas warna muda.
    val contentColor = if (color == Latte) Espresso else Color.White
    Surface(modifier = modifier, shape = CircleShape, color = color, contentColor = contentColor) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EventCardPreview() {
    GigsHubTheme {
        EventCard(
            event = Event(
                idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night 2026", deskripsi = "", genre = "Rock",
                namaVenue = "Istora Senayan", kota = "Jakarta", alamatVenue = "",
                tanggalMulai = LocalDateTime.of(2026, 12, 20, 18, 0),
                tanggalSelesai = LocalDateTime.of(2026, 12, 20, 23, 0),
                posterUrl = null, status = EventStatus.PUBLISHED, hargaMulai = 250000.0,
                ratingRataRata = 5.0, jumlahUlasan = 1,
            ),
        )
    }
}
