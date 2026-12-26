package com.example.gigshub.data.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.data.remote.api.OrderApi
import com.example.gigshub.domain.model.CheckInStatus
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.domain.model.OrderSummary
import com.example.gigshub.domain.model.OrganizerSummary
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class OrderRepositoryImplTest {

    private val backend = FakeBackend()
    private val repository = OrderRepositoryImpl(backend.create(OrderApi::class.java))

    /** Disalin dari respons GigsHub API (POST /api/orders), dengan status dan field tambahan yang bisa diganti. */
    private fun orderJson(status: String = "MENUNGGU_PEMBAYARAN", extra: String = "") = """
        {"id_order":15,"kode_order":"GH-20261226-0015","jumlah_tiket":2,"harga_satuan":750000,"total_harga":1500000,
        "status_order":"$status","batas_pembayaran":"2026-12-26 16:10:04","sisa_detik_pembayaran":1799,
        "tanggal_bayar":null,"kode_eticket":null,"status_checkin":"BELUM","waktu_checkin":null,
        "tanggal_pesan":"2026-12-26 15:40:04",$extra"kategori_tiket":{"id_kategori_tiket":2,"nama_kategori":"VIP"},
        "event":{"id_event":1,"judul":"Jakarta Rock Night 2026","nama_venue":"Istora Senayan","kota":"Jakarta",
        "alamat_venue":"Jl. Pintu Satu","tanggal_mulai":"2027-01-16 18:00:00","tanggal_selesai":"2027-01-16 23:00:00",
        "poster_url":null,"status":"PUBLISHED"}}
    """.trimIndent()

    private fun success(data: String) = """{"success":true,"message":"OK","data":$data}"""

    private fun <T> Resource<T>.data(): T = (this as Resource.Success).data

    @Test
    fun createOrder_sendsCategoryAndQuantity_andParsesOrder() = runTest {
        backend.code = 201
        backend.body = success(orderJson())

        val order: Order = repository.createOrder(idKategoriTiket = 2, jumlahTiket = 2).data()

        assertEquals("POST /api/orders", backend.lastCall)
        assertEquals("""{"id_kategori_tiket":2,"jumlah_tiket":2}""", backend.lastBody)
        assertEquals(OrderStatus.MENUNGGU_PEMBAYARAN, order.status)
        assertTrue(order.status.isAwaitingPayment)
        assertEquals(1_500_000.0, order.totalHarga, 0.0)
        assertEquals(1799, order.sisaDetikPembayaran)
        assertEquals(LocalDateTime.of(2026, 12, 26, 16, 10, 4), order.batasPembayaran)
        assertEquals("VIP", order.namaKategori)
        assertEquals("Istora Senayan", order.event.namaVenue)
        assertEquals(EventStatus.PUBLISHED, order.event.status)
        assertNull(order.kodeETicket)
        assertNull(order.namaPemesan)
    }

    @Test
    fun quotaConflict_keepsServerMessageAndCode() = runTest {
        backend.code = 409
        backend.body = """{"success":false,"message":"Kuota tiket tidak mencukupi. Sisa 1 tiket."}"""

        assertEquals(
            Resource.Error("Kuota tiket tidak mencukupi. Sisa 1 tiket.", 409),
            repository.createOrder(2, 2),
        )
    }

    @Test
    fun myOrders_sendsSearchAndStatus_andSkipsBlankQuery() = runTest {
        backend.body = success("""{"items":[${orderJson("LUNAS")}],"current_page":1,"last_page":2,"per_page":10,"total":11}""")

        val page = repository.getMyOrders(" jazz ", OrderStatus.LUNAS, page = 1).data()
        assertEquals("GET /api/orders?q=jazz&status=LUNAS&page=1", backend.lastCall)
        assertTrue(page.hasNextPage)
        assertEquals(OrderStatus.LUNAS, page.items.single().status)

        repository.getMyOrders("  ", null, page = 2)
        assertEquals("GET /api/orders?page=2", backend.lastCall)
    }

    @Test
    fun payCancelAndDelete_callTheRightEndpoints() = runTest {
        backend.body = success(orderJson("LUNAS").replace("\"kode_eticket\":null", "\"kode_eticket\":\"ETK-55C22E85\""))
        assertEquals("ETK-55C22E85", repository.payOrder(15).data().kodeETicket)
        assertEquals("PATCH /api/orders/15/pay", backend.lastCall)

        backend.body = success(orderJson("DIBATALKAN"))
        val cancelled = repository.cancelOrder(15).data()
        assertEquals("PATCH /api/orders/15/cancel", backend.lastCall)
        assertTrue(cancelled.status.canBeRemovedFromHistory)
        assertFalse(cancelled.status.isAwaitingPayment)

        backend.body = success("null")
        assertEquals("Pesanan dihapus dari riwayat.", repository.deleteOrder(15).data())
        assertEquals("DELETE /api/orders/15", backend.lastCall)
    }

    @Test
    fun eventOrders_includeSummaryAndBuyerName() = runTest {
        val order = orderJson("LUNAS", extra = "\"nama_pemesan\":\"Budi Santoso\",")
        backend.body = success(
            """{"items":[$order],"current_page":1,"last_page":1,"per_page":10,"total":1,
            "ringkasan":{"tiket_terjual":5,"pendapatan":3750000,"tiket_checkin":2}}""",
        )

        val result = repository.getEventOrders(1, "budi", OrderStatus.LUNAS, CheckInStatus.BELUM).data()

        assertEquals("GET /api/organizer/events/1/orders?q=budi&status=LUNAS&status_checkin=BELUM&page=1", backend.lastCall)
        assertEquals("Budi Santoso", result.page.items.single().namaPemesan)
        assertEquals(OrderSummary(tiketTerjual = 5, pendapatan = 3_750_000.0, tiketCheckIn = 2), result.summary)
    }

    @Test
    fun organizerSummary_isParsed() = runTest {
        backend.body = success("{\"jumlah_event\":2,\"tiket_terjual\":5,\"pendapatan\":500000,\"tiket_checkin\":2}")

        val summary = repository.getOrganizerSummary().data()

        assertEquals("GET /api/organizer/summary", backend.lastCall)
        assertEquals(OrganizerSummary(jumlahEvent = 2, orders = OrderSummary(5, 500_000.0, 2)), summary)
    }

    @Test
    fun checkIn_sendsCodeWithEvent() = runTest {
        backend.body = success(
            orderJson("LUNAS").replace(
                "\"status_checkin\":\"BELUM\",\"waktu_checkin\":null",
                "\"status_checkin\":\"SUDAH\",\"waktu_checkin\":\"2027-01-16 17:30:00\"",
            ),
        )

        val order = repository.checkIn(idEvent = 1, kodeETicket = " ETK-55C22E85 ").data()

        assertEquals("PATCH /api/organizer/orders/check-in", backend.lastCall)
        assertEquals("""{"kode_eticket":"ETK-55C22E85","id_event":1}""", backend.lastBody)
        assertEquals(CheckInStatus.SUDAH, order.statusCheckIn)
        assertEquals(LocalDateTime.of(2027, 1, 16, 17, 30), order.waktuCheckIn)
    }

    @Test
    fun unknownOrderStatus_becomesErrorInsteadOfWrongStatus() = runTest {
        backend.body = success(orderJson("DIKEMBALIKAN"))

        assertEquals(Resource.Error("Format data dari server tidak sesuai."), repository.getOrder(15))
    }
}
