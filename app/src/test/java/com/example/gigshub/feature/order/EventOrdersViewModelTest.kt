package com.example.gigshub.feature.order

import androidx.lifecycle.SavedStateHandle
import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.ui.list.PagedListContent
import com.example.gigshub.domain.model.CheckInStatus
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.domain.model.OrderSummary
import com.example.gigshub.feature.event.manage.ManageEventDetailViewModel
import com.example.gigshub.feature.order.manage.CheckInUiState
import com.example.gigshub.feature.order.manage.EventOrderFilter
import com.example.gigshub.feature.order.manage.EventOrdersViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EventOrdersViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeOrderRepository().apply {
        eventOrders = listOf(
            testOrder(OrderStatus.LUNAS, 0, "ETK-AAAAAAAA").copy(idOrder = 1, namaPemesan = "Budi Santoso"),
            testOrder(OrderStatus.LUNAS, 0, "ETK-BBBBBBBB").copy(idOrder = 2, namaPemesan = "Sari Dewi"),
        )
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun createViewModel() =
        EventOrdersViewModel(SavedStateHandle(mapOf(ManageEventDetailViewModel.ARG_ID_EVENT to 7L)), repository)

    private val EventOrdersViewModel.items
        get() = (uiState.value.content as PagedListContent.Content<Order>).items

    @Test
    fun start_loadsOrdersAndSummary() = runTest(dispatcher) {
        val viewModel = createViewModel()
        assertNull(viewModel.summary.value)
        advanceUntilIdle()

        assertEquals(listOf<Any?>(7L, "", null, null, 1), repository.eventOrderRequests.single())
        assertEquals(2, viewModel.items.size)
        assertEquals(OrderSummary(4, 3_000_000.0, 0), viewModel.summary.value)
    }

    /** Di HP, init induk langsung berjalan (Main.immediate) sebelum subclass selesai dibuat. */
    @Test
    fun loadingDuringConstruction_doesNotCrash() = runTest(dispatcher) {
        Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(4, viewModel.summary.value?.tiketTerjual)
    }

    @Test
    fun filters_areSentAsOrderOrCheckInStatus() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onFilterSelected(EventOrderFilter.BELUM_CHECKIN)
        advanceUntilIdle()
        assertEquals(listOf<Any?>(7L, "", null, CheckInStatus.BELUM, 1), repository.eventOrderRequests.last())

        viewModel.onFilterSelected(EventOrderFilter.MENUNGGU)
        advanceUntilIdle()
        assertEquals(listOf<Any?>(7L, "", OrderStatus.MENUNGGU_PEMBAYARAN, null, 1), repository.eventOrderRequests.last())
        assertTrue(viewModel.items.isEmpty())
        assertEquals("ringkasan tidak ikut terfilter", 4, viewModel.summary.value?.tiketTerjual)
    }

    @Test
    fun checkIn_showsBuyer_clearsCode_andUpdatesListAndSummary() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onKodeChange("ETK-AAAAAAAA")
        viewModel.submitCheckIn()
        viewModel.submitCheckIn() // tekan dua kali: hanya satu permintaan
        viewModel.onKodeChange("ETK-LAIN") // diabaikan selama memeriksa
        assertTrue(viewModel.checkIn.value.isSubmitting)
        assertEquals("ETK-AAAAAAAA", viewModel.checkIn.value.kode)
        advanceUntilIdle()

        assertEquals(listOf(7L to "ETK-AAAAAAAA"), repository.checkIns)
        val state = viewModel.checkIn.value
        assertEquals("Budi Santoso", state.checkedIn?.namaPemesan)
        assertEquals("", state.kode)
        assertEquals(CheckInStatus.SUDAH, viewModel.items.single { it.idOrder == 1L }.statusCheckIn)
        assertEquals(2, viewModel.summary.value?.tiketCheckIn)
    }

    @Test
    fun rejectedCheckIn_keepsCode_andHidesPreviousResult() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onKodeChange("ETK-AAAAAAAA")
        viewModel.submitCheckIn()
        advanceUntilIdle()

        repository.checkInError = Resource.Error("E-Ticket sudah dipakai check-in pada 16-01-2027 17:30.", 409)
        viewModel.onKodeChange("ETK-AAAAAAAA")
        viewModel.submitCheckIn()
        advanceUntilIdle()

        assertEquals(
            CheckInUiState("ETK-AAAAAAAA", error = "E-Ticket sudah dipakai check-in pada 16-01-2027 17:30."),
            viewModel.checkIn.value,
        )
        viewModel.onKodeChange("ETK-BBBBBBBB")
        assertNull(viewModel.checkIn.value.error)
    }

    @Test
    fun emptyCode_isRejectedWithoutCallingServer() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.onKodeChange("   ")
        viewModel.submitCheckIn()
        advanceUntilIdle()

        assertEquals("Kode E-Ticket wajib diisi.", viewModel.checkIn.value.error)
        assertTrue(repository.checkIns.isEmpty())
        viewModel.resetCheckIn()
        assertEquals(CheckInUiState(), viewModel.checkIn.value)
    }

    @Test
    fun checkInAfterFailedList_reloadsList() = runTest(dispatcher) {
        repository.eventOrdersError = Resource.Error("Tidak dapat terhubung ke server.")
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.content is PagedListContent.Error)

        repository.eventOrdersError = null
        viewModel.onKodeChange("ETK-BBBBBBBB")
        viewModel.submitCheckIn()
        advanceUntilIdle()

        assertEquals(2, viewModel.items.size)
    }
}
