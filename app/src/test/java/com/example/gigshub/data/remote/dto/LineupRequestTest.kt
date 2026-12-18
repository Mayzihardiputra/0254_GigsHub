package com.example.gigshub.data.remote.dto

import com.example.gigshub.core.network.NetworkModule
import com.example.gigshub.domain.model.LineupForm
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class LineupRequestTest {

    @Test
    fun lineupForm_isEncodedWithBackendFieldNames_andBlankDescriptionAsEmptyString() {
        val form = LineupForm(
            namaArtis = "  Seringai ", genre = "Metal", panggung = "Main Stage",
            waktuMulai = LocalDateTime.of(2027, 1, 8, 21, 0), waktuSelesai = LocalDateTime.of(2027, 1, 8, 22, 0),
            urutanTampil = 3, deskripsi = "   ",
        )

        val encoded = NetworkModule.json.encodeToString(LineupRequest.serializer(), form.toRequest())

        assertTrue(encoded.contains("\"nama_artis\":\"Seringai\""))
        assertTrue(encoded.contains("\"waktu_mulai\":\"2027-01-08 21:00:00\""))
        assertTrue(encoded.contains("\"urutan_tampil\":3"))
        // Dikirim "" (bukan dihilangkan) agar deskripsi lama terhapus saat Ubah.
        assertTrue(encoded.contains("\"deskripsi\":\"\""))
    }
}
