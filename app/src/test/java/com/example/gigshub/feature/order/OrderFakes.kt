package com.example.gigshub.feature.order

import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.CatalogFilterOptions
import com.example.gigshub.domain.model.CheckInStatus
import com.example.gigshub.domain.model.ETicket
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventOrders
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderEvent
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.domain.model.OrderSummary
import com.example.gigshub.domain.model.OrganizerSummary
import com.example.gigshub.domain.model.PagedResult
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.SavedETicket
import com.example.gigshub.domain.model.TicketCategory
import com.example.gigshub.domain.repository.ETicketRepository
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

    /** Riwayat di "server": difilter dan dibagi 10 per halaman seperti backend. */
    var history: List<Order> = emptyList()
    var historyError: Resource.Error? = null
    var deleteError: Resource.Error? = null
    val historyRequests = mutableListOf<Triple<String?, OrderStatus?, Int>>()

    override suspend fun getMyOrders(query: String?, status: OrderStatus?, page: Int): Resource<PagedResult<Order>> {
        historyRequests += Triple(query, status, page)
        delay(100)
        historyError?.let { return it }
        val matches = history.filter { status == null || it.status == status }
        val pages = matches.chunked(10)
        return Resource.Success(
            PagedResult(pages.getOrElse(page - 1) { emptyList() }, page, pages.size.coerceAtLeast(1), matches.size),
        )
    }

    override suspend fun deleteOrder(idOrder: Long): Resource<String> {
        delay(100)
        deleteError?.let { return it }
        history = history.filterNot { it.idOrder == idOrder }
        return Resource.Success("Pesanan dihapus dari riwayat.")
    }

    override suspend fun getEventOrders(
        idEvent: Long, query: String?, status: OrderStatus?, statusCheckIn: CheckInStatus?, page: Int,
    ): Resource<EventOrders> {
        eventOrderRequests += listOf(idEvent, query, status, statusCheckIn, page)
        delay(100)
        eventOrdersError?.let { return it }
        val matches = eventOrders.filter {
            (status == null || it.status == status) && (statusCheckIn == null || it.statusCheckIn == statusCheckIn)
        }
        val summary = OrderSummary(
            tiketTerjual = eventOrders.sumOf { it.jumlahTiket },
            pendapatan = eventOrders.sumOf { it.totalHarga },
            tiketCheckIn = eventOrders.filter { it.statusCheckIn == CheckInStatus.SUDAH }.sumOf { it.jumlahTiket },
        )
        return Resource.Success(EventOrders(PagedResult(matches, 1, 1, matches.size), summary))
    }

    /** Pesanan pada event di "server"; check-in mengubah pesanan dengan kode yang sama. */
    var eventOrders: List<Order> = emptyList()
    var eventOrdersError: Resource.Error? = null
    var checkInError: Resource.Error? = null
    val eventOrderRequests = mutableListOf<List<Any?>>()
    val checkIns = mutableListOf<Pair<Long, String>>()

    override suspend fun checkIn(idEvent: Long, kodeETicket: String): Resource<Order> {
        checkIns += idEvent to kodeETicket
        delay(100)
        checkInError?.let { return it }
        eventOrders = eventOrders.map { if (it.kodeETicket == kodeETicket) it.copy(statusCheckIn = CheckInStatus.SUDAH) else it }
        return Resource.Success(eventOrders.first { it.kodeETicket == kodeETicket })
    }

    var organizerSummary: Resource<OrganizerSummary> = Resource.Success(OrganizerSummary(2, OrderSummary(5, 500_000.0, 2)))

    override suspend fun getOrganizerSummary(): Resource<OrganizerSummary> {
        delay(100)
        return organizerSummary
    }
}

/** Penyimpanan E-Ticket di memori. */
class FakeETicketRepository : ETicketRepository {
    val saved = mutableMapOf<String, ETicket?>()
    var error: Resource.Error? = null

    override suspend fun save(order: Order): Resource<ETicket> {
        error?.let { return it }
        val ticket = testTicket(order.kodeETicket!!)
        saved[ticket.kodeETicket] = ticket
        return Resource.Success(ticket)
    }

    override suspend fun isSaved(kodeETicket: String): Boolean = kodeETicket in saved

    override suspend fun getAll(): Resource<List<SavedETicket>> =
        error ?: Resource.Success(saved.map { (kode, ticket) -> SavedETicket(kode, ticket) })

    override suspend fun get(kodeETicket: String): Resource<ETicket> =
        saved[kodeETicket]?.let { Resource.Success(it) } ?: Resource.Error("Berkas E-Ticket rusak.")

    override suspend fun delete(kodeETicket: String): Resource<String> {
        error?.let { return it }
        saved.remove(kodeETicket)
        return Resource.Success("E-Ticket dihapus dari perangkat, pesanan di server tetap ada.")
    }
}

fun testTicket(kode: String = "ETK-55C22E85") = ETicket(
    kodeETicket = kode, kodeOrder = "GH-20261226-0015", namaPemesan = "Budi Santoso", namaKategori = "VIP",
    jumlahTiket = 2, judulEvent = "Jakarta Rock Night", namaVenue = "Istora", kota = "Jakarta", alamatVenue = "",
    tanggalMulai = start, tanggalSelesai = start.withHour(23), disimpanPada = start.minusWeeks(3),
)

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
