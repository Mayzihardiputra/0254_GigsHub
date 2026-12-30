package com.example.gigshub.feature.event.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gigshub.core.common.Formatters
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.TicketCategory

/**
 * Kartu kategori tiket dengan label status penjualan (FR-31).
 * [forOrganizer] menampilkan data pengelolaan (progress bar terjual/kuota, periode jual, aktif/nonaktif);
 * Penonton melihat keterangan singkat sesuai status.
 * Bila [onBuy] diisi, tombol Beli tampil dan hanya aktif jika [buyEnabled] dan kategori sedang dijual.
 */
@Composable
fun TicketCategoryCard(
    category: TicketCategory,
    modifier: Modifier = Modifier,
    forOrganizer: Boolean = false,
    onClick: (() -> Unit)? = null,
    onBuy: (() -> Unit)? = null,
    buyEnabled: Boolean = true,
) {
    val content: @Composable () -> Unit = {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    category.namaKategori,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                SalesStatusBadge(category.statusPenjualan)
            }
            Text(
                Formatters.rupiah(category.harga),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            category.deskripsi?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
            if (forOrganizer) {
                Text(
                    "Terjual ${category.terjual} dari ${category.kuota} · maks. ${category.maksPerPesanan} per pesanan",
                    style = MaterialTheme.typography.bodySmall,
                )
                LinearProgressIndicator(
                    progress = { category.soldFraction },
                    drawStopIndicator = {}, // titik di ujung terlihat seperti penjualan saat masih 0
                    // Tidak dibacakan TalkBack karena angkanya sudah ada pada teks di atas.
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clearAndSetSemantics { },
                )
                Text(
                    "Dijual ${Formatters.eventDateTime(category.mulaiJual)} – ${Formatters.eventDateTime(category.akhirJual)}",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (!category.isActive) {
                    Text(
                        "Nonaktif · tidak tampil untuk penonton",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            } else {
                Text(category.salesInfo(), style = MaterialTheme.typography.bodySmall)
            }
            if (onBuy != null) {
                Button(
                    onClick = onBuy,
                    enabled = buyEnabled && category.statusPenjualan.canBuy,
                    modifier = Modifier
                        .align(Alignment.End)
                        .semantics { contentDescription = "Beli tiket ${category.namaKategori}" },
                ) { Text("Beli") }
            }
        }
    }

    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth()) { content() }
    } else {
        Card(modifier = modifier.fillMaxWidth()) { content() }
    }
}

/** Keterangan singkat untuk Penonton sesuai status penjualan. */
private fun TicketCategory.salesInfo(): String = when (statusPenjualan) {
    SalesStatus.DIJUAL ->
        "Sisa $sisaKuota tiket · maks. $maksPerPesanan per pesanan · dijual hingga ${Formatters.eventDateTime(akhirJual)}"
    SalesStatus.BELUM_DIJUAL -> "Penjualan dibuka ${Formatters.eventDateTime(mulaiJual)}"
    SalesStatus.HABIS -> "Kuota tiket sudah habis terjual."
    SalesStatus.DITUTUP -> "Penjualan tiket kategori ini sudah ditutup."
}
