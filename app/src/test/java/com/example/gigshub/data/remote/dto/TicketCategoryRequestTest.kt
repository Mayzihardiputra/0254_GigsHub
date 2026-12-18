package com.example.gigshub.data.remote.dto

import com.example.gigshub.core.network.NetworkModule
import com.example.gigshub.domain.model.TicketCategoryForm
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class TicketCategoryRequestTest {

    @Test
    fun ticketCategoryForm_isEncodedWithBackendFieldNames() {
        val form = TicketCategoryForm(
            namaKategori = " Regular ", harga = 400_000, kuota = 1000, maksPerPesanan = 5,
            mulaiJual = LocalDateTime.of(2026, 12, 18, 16, 0), akhirJual = LocalDateTime.of(2027, 1, 7, 23, 59),
            deskripsi = null, isActive = false,
        )

        val encoded = NetworkModule.json.encodeToString(TicketCategoryRequest.serializer(), form.toRequest())

        assertTrue(encoded.contains("\"nama_kategori\":\"Regular\""))
        assertTrue(encoded.contains("\"harga\":400000"))
        assertTrue(encoded.contains("\"maks_per_pesanan\":5"))
        assertTrue(encoded.contains("\"akhir_jual\":\"2027-01-07 23:59:00\""))
        assertTrue(encoded.contains("\"is_active\":false"))
        // Dikirim "" (bukan dihilangkan) agar deskripsi lama terhapus saat Ubah.
        assertTrue(encoded.contains("\"deskripsi\":\"\""))
    }
}
