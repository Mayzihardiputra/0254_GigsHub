package com.example.gigshub.feature.order

import androidx.lifecycle.SavedStateHandle
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.feature.order.checkout.CheckoutViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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

@OptIn(ExperimentalCoroutinesApi::class)
class CheckoutViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val orders = FakeOrderRepository()
    private val events = FakeEventDetailRepository(Resource.Success(testEvent()))

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun createViewModel(event: Event = testEvent(), idKategori: Long = 2): CheckoutViewModel {
        events.result = Resource.Success(event)
        return CheckoutViewModel(
            SavedStateHandle(mapOf(CheckoutViewModel.ARG_ID_EVENT to 1L, CheckoutViewModel.ARG_ID_KATEGORI to idKategori)),
            events,
            orders,
        )
    }

    @Test
    fun quantity_isLimitedByMaxPerOrder_andUpdatesTotal() = runTest(dispatcher) {
        val viewModel = createViewModel(testEvent(testCategory(sisa = 100, maks = 4)))
        advanceUntilIdle()

        viewModel.decrease()
        assertEquals(1, viewModel.uiState.value.quantity)

        repeat(10) { viewModel.increase() }
        assertEquals(4, viewModel.uiState.value.quantity)
        assertEquals(3_000_000.0, viewModel.uiState.value.totalHarga, 0.0)
        assertFalse(viewModel.uiState.value.canIncrease)
    }

    @Test
    fun quantity_isLimitedByRemainingQuota() = runTest(dispatcher) {
        val viewModel = createViewModel(testEvent(testCategory(sisa = 2, maks = 4)))
        advanceUntilIdle()

        repeat(10) { viewModel.increase() }
        assertEquals(2, viewModel.uiState.value.quantity)
    }

    @Test
    fun unavailableTicket_cannotBeSubmitted() = runTest(dispatcher) {
        listOf(
            testEvent(testCategory(sisa = 0, status = SalesStatus.HABIS)),
            testEvent(testCategory(status = SalesStatus.DITUTUP)),
            testEvent(status = EventStatus.DIBATALKAN),
        ).forEach { event ->
            val viewModel = createViewModel(event)
            advanceUntilIdle()
            viewModel.submit()
            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.canSubmit)
        }
        assertTrue(orders.created.isEmpty())
    }

    @Test
    fun removedCategory_showsError() = runTest(dispatcher) {
        val viewModel = createViewModel(idKategori = 99)
        advanceUntilIdle()

        assertEquals(LoadState.Error("Kategori tiket ini sudah tidak tersedia."), viewModel.uiState.value.item)
    }

    @Test
    fun submit_twice_createsOnlyOneOrder() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.increase()

        viewModel.submit()
        viewModel.submit()
        assertTrue(viewModel.uiState.value.isSubmitting)
        advanceUntilIdle()
        viewModel.submit()
        advanceUntilIdle()

        assertEquals(listOf(2L to 2), orders.created)
        assertEquals(15L, viewModel.uiState.value.createdOrderId)
    }

    @Test
    fun quotaConflict_showsMessage_andLowersQuantityToLatestQuota() = runTest(dispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()
        repeat(3) { viewModel.increase() }

        orders.createResult = Resource.Error("Sisa kuota tiket tinggal 1.", 409)
        events.result = Resource.Success(testEvent(testCategory(sisa = 1)))
        viewModel.submit()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Sisa kuota tiket tinggal 1.", state.message)
        assertEquals(1, state.quantity)
        assertNull(state.createdOrderId)
        assertTrue(state.canSubmit)
    }
}
