package com.example.gigshub.feature.order

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.feature.order.detail.OrderAction
import com.example.gigshub.feature.order.detail.OrderDetailViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Hitung mundur berjalan terus, jadi waktu virtual dimajukan bertahap (bukan advanceUntilIdle). */
@OptIn(ExperimentalCoroutinesApi::class)
class OrderDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeOrderRepository()
    private val tickets = FakeETicketRepository()

    /** Selisih tambahan pada jam: meniru waktu yang tetap berjalan saat aplikasi dibekukan sistem. */
    private var frozenMillis = 0L

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val viewModels = mutableListOf<OrderDetailViewModel>()

    /**
     * runTest menghabiskan semua timer yang tersisa saat selesai, sedangkan repository palsu selalu menjawab
     * "masih menunggu"; tanpa menutup ViewModel, hitung mundur akan dimulai lagi terus-menerus.
     */
    private fun countdownTest(body: suspend () -> Unit) = runTest(dispatcher) {
        try {
            body()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun createViewModel() = OrderDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf(OrderDetailViewModel.ARG_ID_ORDER to 15L)),
        orderRepository = repository,
        eTicketRepository = tickets,
        elapsedMillis = { dispatcher.scheduler.currentTime + frozenMillis },
    ).also { viewModels += it }

    private fun advance(millis: Long) {
        dispatcher.scheduler.advanceTimeBy(millis)
        dispatcher.scheduler.runCurrent()
    }

    private val OrderDetailViewModel.state get() = uiState.value
    private val OrderDetailViewModel.shownOrder: Order get() = (state.order as LoadState.Ready).data

    @Test
    fun countdown_usesServerSeconds_andTicksEverySecond() = countdownTest {
        val viewModel = createViewModel()
        advance(100)
        assertEquals(1800, viewModel.state.remainingSeconds)
        assertTrue(viewModel.state.canAct)

        advance(1000)
        assertEquals(1799, viewModel.state.remainingSeconds)
        advance(59_000)
        assertEquals(1740, viewModel.state.remainingSeconds)
        assertEquals("server tidak ditanya setiap detik", 1, repository.getCount)
    }

    @Test
    fun countdown_catchesUpAfterAppWasFrozen() = countdownTest {
        val viewModel = createViewModel()
        advance(100)

        frozenMillis = 600_000
        advance(1000)

        assertEquals(1199, viewModel.state.remainingSeconds)
    }

    @Test
    fun countdownFinished_reloadsAndShowsExpired() = countdownTest {
        repository.getResult = Resource.Success(testOrder(sisaDetik = 3))
        val viewModel = createViewModel()
        advance(100)

        repository.getResult = Resource.Success(testOrder(OrderStatus.KEDALUWARSA, 0))
        advance(3000)
        assertFalse("tidak bisa dibayar saat waktu habis", viewModel.state.canAct)
        advance(100)

        assertEquals(OrderStatus.KEDALUWARSA, viewModel.shownOrder.status)
        assertEquals(2, repository.getCount)
        advance(60_000)
        assertEquals("tidak memuat ulang lagi setelah berakhir", 2, repository.getCount)
    }

    @Test
    fun countdownFinished_whileOffline_blocksPayment_untilRefreshed() = countdownTest {
        repository.getResult = Resource.Success(testOrder(sisaDetik = 1))
        val viewModel = createViewModel()
        advance(100)

        repository.getResult = Resource.Error("Tidak dapat terhubung ke server.")
        advance(1100)
        assertEquals(0, viewModel.state.remainingSeconds)
        viewModel.pay()
        advance(100)
        assertEquals(0, repository.payCount)

        repository.getResult = Resource.Success(testOrder(OrderStatus.KEDALUWARSA, 0))
        viewModel.refresh()
        advance(100)
        assertEquals(OrderStatus.KEDALUWARSA, viewModel.shownOrder.status)
    }

    @Test
    fun pay_showsETicket_andStopsCountdown() = countdownTest {
        val viewModel = createViewModel()
        advance(100)

        viewModel.pay()
        viewModel.pay()
        viewModel.cancel()
        assertEquals(OrderAction.PAY, viewModel.state.runningAction)
        advance(100)

        assertEquals(1, repository.payCount)
        assertEquals(0, repository.cancelCount)
        assertEquals("ETK-55C22E85", viewModel.shownOrder.kodeETicket)
        assertEquals("Pembayaran berhasil. E-Ticket sudah terbit.", viewModel.state.message)
        assertNull(viewModel.state.runningAction)
        advance(5000)
        assertEquals(0, viewModel.state.remainingSeconds)
    }

    @Test
    fun saveTicket_marksOrderAsSaved_alsoWhenReopened() = countdownTest {
        repository.getResult = repository.payResult
        val viewModel = createViewModel()
        advance(100)
        assertFalse(viewModel.state.isTicketSaved)

        viewModel.saveTicket()
        advance(100)
        assertTrue(viewModel.state.isTicketSaved)
        assertEquals("E-Ticket tersimpan dan dapat dibuka offline.", viewModel.state.message)

        val reopened = createViewModel()
        advance(100)
        assertTrue(reopened.state.isTicketSaved)
    }

    @Test
    fun saveTicketFailed_showsMessage_andCanBeRetried() = countdownTest {
        repository.getResult = repository.payResult
        tickets.error = Resource.Error("Gagal menyimpan E-Ticket.")
        val viewModel = createViewModel()
        advance(100)

        viewModel.saveTicket()
        advance(100)
        assertEquals("Gagal menyimpan E-Ticket.", viewModel.state.message)
        assertFalse(viewModel.state.isTicketSaved)
        assertFalse(viewModel.state.isSavingTicket)

        tickets.error = null
        viewModel.saveTicket()
        advance(100)
        assertTrue(viewModel.state.isTicketSaved)
    }

    @Test
    fun cancel_showsCancelledOrder() = countdownTest {
        val viewModel = createViewModel()
        advance(100)

        viewModel.cancel()
        advance(100)

        assertEquals(OrderStatus.DIBATALKAN, viewModel.shownOrder.status)
        assertEquals("Pesanan berhasil dibatalkan.", viewModel.state.message)
        assertFalse(viewModel.state.canAct)
    }

    @Test
    fun payRejected_showsServerMessage_andLatestStatus() = countdownTest {
        val viewModel = createViewModel()
        advance(100)

        repository.payResult = Resource.Error("Pesanan kedaluwarsa karena batas pembayaran sudah lewat.", 409)
        repository.getResult = Resource.Success(testOrder(OrderStatus.KEDALUWARSA, 0))
        viewModel.pay()
        advance(200)

        assertEquals("Pesanan kedaluwarsa karena batas pembayaran sudah lewat.", viewModel.state.message)
        assertEquals(OrderStatus.KEDALUWARSA, viewModel.shownOrder.status)
    }

    @Test
    fun slowRefresh_doesNotOverwritePaidOrder() = countdownTest {
        val viewModel = createViewModel()
        advance(100)

        viewModel.refresh() // jawaban lama (masih menunggu pembayaran) datang setelah tombol Bayar ditekan
        advance(50)
        viewModel.pay()
        advance(300)

        assertEquals(OrderStatus.LUNAS, viewModel.shownOrder.status)
    }

    @Test
    fun loadError_canBeRetried() = countdownTest {
        repository.getResult = Resource.Error("Anda tidak memiliki akses ke pesanan ini.", 403)
        val viewModel = createViewModel()
        advance(100)
        assertEquals(LoadState.Error("Anda tidak memiliki akses ke pesanan ini."), viewModel.state.order)

        repository.getResult = Resource.Success(testOrder())
        viewModel.load()
        advance(100)
        assertEquals(OrderStatus.MENUNGGU_PEMBAYARAN, viewModel.shownOrder.status)
    }
}
