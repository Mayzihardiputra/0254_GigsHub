package com.example.gigshub.data.remote.dto

import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.mapData
import com.example.gigshub.core.network.NetworkModule
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.SalesStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/** Memastikan JSON dari GigsHub API (Week 6) ter-parsing dan ter-mapping dengan benar. */
class EventDtoMappingTest {

    private val json = NetworkModule.json

    @Test
    fun catalogPage_isParsedIntoDomain() {
        val body = """
            {"success":true,"message":"OK","data":{"items":[{"id_event":1,"id_organizer":1,
            "judul":"Jakarta Rock Night 2026","deskripsi":"Konser rock.","genre":"Rock","nama_venue":"Istora Senayan",
            "kota":"Jakarta","alamat_venue":"Jl. Pintu Satu","tanggal_mulai":"2026-12-20 18:00:00",
            "tanggal_selesai":"2026-12-20 23:00:00","poster_url":null,"status":"PUBLISHED","harga_mulai":250000,
            "rating_rata_rata":4.5,"jumlah_ulasan":2}],"current_page":1,"last_page":3,"per_page":10,"total":21}}
        """.trimIndent()

        val response = json.decodeFromString<ApiResponse<PagedDto<EventDto>>>(body)
        val page = response.data!!.toDomain(EventDto::toDomain)

        assertEquals(21, page.total)
        assertTrue(page.hasNextPage)
        val event = page.items.single()
        assertEquals(LocalDateTime.of(2026, 12, 20, 18, 0), event.tanggalMulai)
        assertEquals(EventStatus.PUBLISHED, event.status)
        assertEquals(250000.0, event.hargaMulai!!, 0.0)
        assertEquals(4.5, event.ratingRataRata!!, 0.0)
        assertNull(event.posterUrl)
        assertTrue(event.lineups.isEmpty())
    }

    @Test
    fun eventDetail_includesOrganizerLineupsAndTicketCategories() {
        val body = """
            {"success":true,"message":"OK","data":{"id_event":1,"id_organizer":1,"judul":"Jakarta Rock Night 2026",
            "deskripsi":"Konser rock.","genre":"Rock","nama_venue":"Istora Senayan","kota":"Jakarta",
            "alamat_venue":"Jl. Pintu Satu","tanggal_mulai":"2026-12-20 18:00:00","tanggal_selesai":"2026-12-20 23:00:00",
            "poster_url":"https://img.gigshub.id/poster/1.jpg","status":"PUBLISHED","harga_mulai":250000,
            "rating_rata_rata":null,"jumlah_ulasan":0,"organizer":{"id_user":1,"nama":"GigsHub Organizer"},
            "lineups":[{"id_lineup":1,"id_event":1,"nama_artis":"Seringai","genre":"Metal","panggung":"Main Stage",
            "waktu_mulai":"2026-12-20 21:00:00","waktu_selesai":"2026-12-20 22:00:00","urutan_tampil":3,"deskripsi":null}],
            "ticket_categories":[{"id_kategori_tiket":2,"id_event":1,"nama_kategori":"VIP","harga":750000,"kuota":200,
            "terjual":2,"sisa_kuota":198,"maks_per_pesanan":4,"mulai_jual":"2026-11-25 10:00:00",
            "akhir_jual":"2026-12-19 23:59:00","deskripsi":"Area depan.","is_active":true,"status_penjualan":"HABIS"}]}}
        """.trimIndent()

        val event = json.decodeFromString<ApiResponse<EventDto>>(body).data!!.toDomain()

        assertEquals("GigsHub Organizer", event.namaOrganizer)
        assertNull(event.ratingRataRata)
        assertEquals("Seringai", event.lineups.single().namaArtis)
        assertEquals(LocalDateTime.of(2026, 12, 20, 21, 0), event.lineups.single().waktuMulai)
        val vip = event.ticketCategories.single()
        assertEquals(198, vip.sisaKuota)
        assertEquals(SalesStatus.HABIS, vip.statusPenjualan)
        assertFalse(vip.statusPenjualan.canBuy)
    }

    @Test
    fun eventForm_isConvertedToRequestBody() {
        val form = EventForm(
            judul = "  Bandung Jazz  ",
            deskripsi = "Malam jazz.",
            genre = "Jazz",
            namaVenue = "Sabuga",
            kota = "Bandung",
            alamatVenue = "Jl. Tamansari 73",
            tanggalMulai = LocalDateTime.of(2027, 1, 15, 19, 0),
            tanggalSelesai = LocalDateTime.of(2027, 1, 15, 22, 30),
            posterUrl = " ",
            status = EventStatus.DRAFT,
        )

        val encoded = json.encodeToString(EventRequest.serializer(), form.toRequest())

        assertTrue(encoded.contains("\"judul\":\"Bandung Jazz\""))
        assertTrue(encoded.contains("\"tanggal_mulai\":\"2027-01-15 19:00:00\""))
        assertTrue(encoded.contains("\"status\":\"DRAFT\""))
        // Dikirim "" agar poster lama terhapus saat Ubah; backend mengubahnya menjadi null.
        assertTrue("poster kosong dikirim sebagai string kosong", encoded.contains("\"poster_url\":\"\""))
    }

    @Test
    fun unknownEnumValues_fallBackToSafeDefaults() {
        assertEquals(EventStatus.DRAFT, EventStatus.from("ARSIP"))
        assertEquals(SalesStatus.DITUTUP, SalesStatus.from(null))
    }

    @Test
    fun statusTransitions_matchBackendRules() {
        assertEquals(listOf(EventStatus.DRAFT, EventStatus.PUBLISHED), EventStatus.DRAFT.allowedNextStatuses())
        assertTrue(EventStatus.DIBATALKAN in EventStatus.PUBLISHED.allowedNextStatuses())
        assertEquals(listOf(EventStatus.SELESAI), EventStatus.SELESAI.allowedNextStatuses())
    }

    @Test
    fun mapData_turnsBadDateIntoErrorInsteadOfCrash() {
        val dto = EventDto(
            idEvent = 1, idOrganizer = 1, judul = "X", genre = "Pop", namaVenue = "V", kota = "K",
            tanggalMulai = "bukan-tanggal", tanggalSelesai = "2026-12-20 23:00:00", status = "PUBLISHED",
        )

        val result = Resource.Success<EventDto?>(dto).mapData(EventDto::toDomain)

        assertEquals(Resource.Error("Format data dari server tidak sesuai."), result)
    }
}
