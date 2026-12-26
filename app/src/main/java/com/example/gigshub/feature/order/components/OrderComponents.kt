package com.example.gigshub.feature.order.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.core.ui.theme.CoffeeBrown
import com.example.gigshub.core.ui.theme.Error
import com.example.gigshub.core.ui.theme.Success
import com.example.gigshub.core.ui.theme.WarmMocha
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.feature.event.components.StatusBadge
import java.time.LocalDateTime

/** Label status pesanan: Menunggu (cokelat), Lunas (hijau), Dibatalkan (merah), Kedaluwarsa (mocha). */
@Composable
fun OrderStatusBadge(status: OrderStatus, modifier: Modifier = Modifier) {
    val color = when (status) {
        OrderStatus.MENUNGGU_PEMBAYARAN -> CoffeeBrown
        OrderStatus.LUNAS -> Success
        OrderStatus.DIBATALKAN -> Error
        OrderStatus.KEDALUWARSA -> WarmMocha
    }
    StatusBadge(status.label, color, modifier)
}

/** Judul, jadwal, dan lokasi event pada checkout dan detail pesanan. */
@Composable
fun OrderEventInfo(judul: String, mulai: LocalDateTime, selesai: LocalDateTime, venue: String, kota: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(judul, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(Formatters.eventSchedule(mulai, selesai), style = MaterialTheme.typography.bodyMedium)
        Text("$venue, $kota", style = MaterialTheme.typography.bodyMedium)
    }
}

/** Satu baris rincian: label di kiri, nilai di kanan. [emphasized] untuk baris total. */
@Composable
fun AmountRow(label: String, value: String, emphasized: Boolean = false) {
    val style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    val weight = if (emphasized) FontWeight.Bold else null
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = style, fontWeight = weight, modifier = Modifier.weight(1f))
        Text(value, style = style, fontWeight = weight)
    }
}

/** Kotak angka ringkasan, mis. "Tiket Terjual" / "5"; dipakai di Dasbor dan tab Pesanan Organizer. */
@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
