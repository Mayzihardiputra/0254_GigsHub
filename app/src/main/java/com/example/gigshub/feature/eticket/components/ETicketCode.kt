package com.example.gigshub.feature.eticket.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.gigshub.core.ui.theme.GigsHubTheme
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter

/** QR berisi kode E-Ticket beserta kodenya dalam teks, karena petugas check-in mengetik kode tersebut (FR-40, FR-49). */
@Composable
fun ETicketCode(kodeETicket: String, modifier: Modifier = Modifier) {
    val qr = remember(kodeETicket) { qrImage(kodeETicket) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (qr != null) {
            Image(
                bitmap = qr,
                contentDescription = "Kode QR E-Ticket $kodeETicket",
                filterQuality = FilterQuality.None, // tepi kotak QR tetap tajam saat diperbesar
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(8.dp)
                    .size(200.dp),
            )
        }
        Text(
            kodeETicket,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Matriks QR berukuran sekecil mungkin (satu piksel per kotak) dengan tepi kosong agar mudah dipindai. */
internal fun qrMatrix(content: String): BitMatrix =
    QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 2))

private fun qrImage(content: String): ImageBitmap? = runCatching {
    val matrix = qrMatrix(content)
    val pixels = IntArray(matrix.width * matrix.height) { index ->
        val isDark = matrix.get(index % matrix.width, index / matrix.width)
        if (isDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
    }
    Bitmap.createBitmap(pixels, matrix.width, matrix.height, Bitmap.Config.ARGB_8888).asImageBitmap()
}.getOrNull()

@Preview(showBackground = true)
@Composable
private fun ETicketCodePreview() {
    GigsHubTheme { ETicketCode("ETK-7F3A9C21") }
}
