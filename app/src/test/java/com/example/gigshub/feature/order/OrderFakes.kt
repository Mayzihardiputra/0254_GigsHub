package com.example.gigshub.feature.order

import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.CatalogFilterOptions
import com.example.gigshub.domain.model.CheckInStatus
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventOrders
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderEvent
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.TicketCategory
import com.example.gigshub.domain.repository.EventRepository
import com.example.gigshub.domain.repository.OrderRepository
import kotlinx.coroutines.delay
import java.time.LocalDateTime

private val start: LocalDateTime = LocalDateTime.of(2027, 1, 16, 18, 0)

fun testOrder(
    status: OrderStatus = OrderStatus.MENUNGGU_PEMBAYARAN,
    sisaDetik: Int = 1800,
    kodeETicket: String? = null,
) = Order(
    idOrder = 15, kodeOrder = "GH-20261226-0015", jumlahTiket = 2, hargaSatuan = 750000.0, totalHarga = 1500000.0,
    status = status, batasPembayaran = LocalDateTime.of(2026, 12, 26, 16, 10), sisaDetikPembayaran = sisaDetik,
    tanggalBayar = null, kodeETicket = kodeETicket, statusCheckIn = CheckInStatus.BELUM, waktuCheckIn = null,
    tanggalPesan = LocalDateTime.of(2026, 12, 26, 15, 40), idKategoriTiket = 2, namaKategori = "VIP",
    event = OrderEvent(1, "Jakarta Rock Night", "Istora", "Jakarta", "", start, start.withHour(23), null, EventStatus.PUBLISHED),
)

fun testCategory(sisa: Int = 100, maks: Int = 4, status: SalesStatus = SalesStatus.DIJUAL) = TicketCategory(
    idKategoriTiket = 2, idEvent = 1, namaKategori = "VIP", harga = 750000.0, kuota = 100, terjual = 100 - sisa,
    sisaKuota = sisa, maksPerPesanan = maks, mulaiJual = start.minusWeeks(3), akhirJual = start.minusDays(1),
    deskripsi = null, isActive = true, statusPenjualan = status,
)

fun testEvent(category: TicketCategory = testCategory(), status: EventStatus = EventStatus.PUBLISHED) = Event(
    idEvent = 1, idOrganizer = 1, judul = "Jakarta Rock Night", deskripsi = "", genre = "Rock", namaVenue = "Istora",
    kota = "Jakarta", alamatVenue = "", tanggalMulai = start, tanggalSelesai = start.withHour(23), posterUrl = null,
    status = status, hargaMulai = 750000.0, ratingRataRata = null, jumlahUlasan = 0, ticketCategories = listOf(category),
)

/** Setiap panggilan memakan 100 ms waktu virtual supaya keadaan "sedang diproses" bisa diperiksa. */
class FakeOrderRepository : OrderRepository {
    var getResult: Resource<Order> = Resource.Success(testOrder())
    var createResult: Resource<Order> = Resource.Success(testOrder())
    var payResult: Resource<Order> = Resource.Success(testOrder(OrderStatus.LUNAS, 0, "ETK-55C22E85"))
    var cancelResult: Resource<Order> = Resource.Success(testOrder(OrderStatus.DIBATALKAN, 0))

    val created = mutableListOf<Pair<Long, Int>>()
    var getCount = 0
    var payCount = 0
    var cancelCount = 0

    override suspend fun getOrder(idOrder: Long): Resource<Order> {
        getCount++
        val result = getResult
        delay(100)
        return result
    }

    override suspend fun createOrder(idKategoriTiket: Long, jumlahTiket: Int): Resource<Order> {
        created += idKategoriTiket to jumlahTiket
        delay(100)
        return createResult
    }

    override suspend fun payOrder(idOrder: Long): Resource<Order> {
        payCount++
        delay(100)
        return payResult
    }

    override suspend fun cancelOrder(idOrder: Long): Resource<Order> {
        cancelCount++
        delay(100)
        return cancelResult
    }

    override suspend fun getMyOrders(query: String?, status: OrderStatus?, page: Int): Resource<PagedResult<Order>> = unused()
    override suspend fun deleteOrder(idOrder: Long): Resource<String> = unused()
    override suspend fun getEventOrders(
        idEvent: Long, query: String?, status: OrderStatus?, statusCheckIn: CheckInStatus?, page: Int,
    ): Resource<EventOrders> = unused()
    override suspend fun checkIn(idEvent: Long, kodeETicket: String): Resource<Order> = unused()
}

class FakeEventDetailRepository(var result: Resource<Event>) : EventRepository {
    override suspend fun getEvent(idEvent: Long): Resource<Event> = result

    override suspend fun getCatalog(query: String?, genre: String?, kota: String?, page: Int): Resource<PagedResult<Event>> = unused()
    override suspend fun getCatalogFilters(): Resource<CatalogFilterOptions> = unused()
    override suspend fun getMyEvents(query: String?, status: EventStatus?, page: Int): Resource<PagedResult<Event>> = unused()
    override suspend fun createEvent(form: EventForm): Resource<Event> = unused()
    override suspend fun updateEvent(idEvent: Long, form: EventForm): Resource<Event> = unused()
    override suspend fun deleteEvent(idEvent: Long): Resource<String> = unused()
}

private fun unused(): Nothing = throw UnsupportedOperationException()
