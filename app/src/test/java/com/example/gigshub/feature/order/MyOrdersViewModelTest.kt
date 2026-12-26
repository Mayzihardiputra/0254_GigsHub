package com.example.gigshub.feature.order

import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.ui.list.PagedListContent
import com.example.gigshub.core.ui.list.PagedListViewModel
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.feature.order.history.MyOrdersViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
class MyOrdersViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeOrderRepository()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun orders(count: Int, status: OrderStatus = OrderStatus.LUNAS) =
        List(count) { testOrder(status, 0).copy(idOrder = it + 1L) }

    private val MyOrdersViewModel.content
        get() = uiState.value.content as PagedListContent.Content<Order>

    @Test
    fun searchAndStatusFilter_areSentToServer() = runTest(dispatcher) {
        repository.history = orders(2) + testOrder(OrderStatus.DIBATALKAN).copy(idOrder = 9)
        val viewModel = MyOrdersViewModel(repository)
        advanceUntilIdle()
        assertEquals(3, viewModel.content.total)

        viewModel.onStatusFilterChange(OrderStatus.DIBATALKAN)
        viewModel.onQueryChange("rock")
        advanceTimeBy(PagedListViewModel.SEARCH_DEBOUNCE_MS + 200)
        advanceUntilIdle()

        assertEquals(Triple("rock", OrderStatus.DIBATALKAN, 1), repository.historyRequests.last())
        assertEquals(listOf(9L), viewModel.content.items.map { it.idOrder })
        assertTrue(viewModel.uiState.value.isFiltering)
    }

    @Test
    fun refresh_keepsLoadedPages_andShowsNewStatusWithoutLoading() = runTest(dispatcher) {
        repository.history = orders(25)
        val viewModel = MyOrdersViewModel(repository)
        advanceUntilIdle()
        viewModel.loadMore()
        advanceUntilIdle()
        assertEquals(20, viewModel.content.items.size)

        repository.history = repository.history.map { if (it.idOrder == 15L) it.copy(status = OrderStatus.DIBATALKAN) else it }
        viewModel.refresh()
        runCurrent()
        assertEquals("daftar lama tetap tampil", 20, viewModel.content.items.size)
        viewModel.loadMore() // diabaikan selama refresh
        advanceUntilIdle()

        assertEquals(20, viewModel.content.items.size)
        assertEquals(OrderStatus.DIBATALKAN, viewModel.content.items.single { it.idOrder == 15L }.status)
        assertFalse(viewModel.content.isRefreshing)

        viewModel.loadMore()
        advanceUntilIdle()
        assertEquals((1L..25L).toList(), viewModel.content.items.map { it.idOrder })
        assertFalse(viewModel.content.canLoadMore)
    }

    @Test
    fun refresh_whileLoadingMore_canContinueAfterwards() = runTest(dispatcher) {
        repository.history = orders(15)
        val viewModel = MyOrdersViewModel(repository)
        advanceUntilIdle()

        viewModel.loadMore()
        runCurrent()
        viewModel.refresh()
        advanceUntilIdle()
        assertFalse(viewModel.content.isLoadingMore)
        assertEquals(10, viewModel.content.items.size)

        viewModel.loadMore()
        advanceUntilIdle()
        assertEquals(15, viewModel.content.items.size)
    }

    @Test
    fun refreshOffline_keepsOldList() = runTest(dispatcher) {
        repository.history = orders(3)
        val viewModel = MyOrdersViewModel(repository)
        advanceUntilIdle()

        repository.historyError = Resource.Error("Tidak dapat terhubung ke server.")
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(3, viewModel.content.items.size)
        assertFalse(viewModel.content.isRefreshing)
    }

    @Test
    fun delete_removesOrder_andShowsMessage() = runTest(dispatcher) {
        repository.history = orders(3, OrderStatus.KEDALUWARSA)
        val viewModel = MyOrdersViewModel(repository)
        advanceUntilIdle()

        viewModel.deleteFromHistory(2)
        assertEquals(2L, viewModel.deletingId.value)
        advanceUntilIdle()

        assertEquals(listOf(1L, 3L), viewModel.content.items.map { it.idOrder })
        assertEquals("Pesanan dihapus dari riwayat.", viewModel.message.value)
        assertNull(viewModel.deletingId.value)
    }

    @Test
    fun deleteRejected_keepsOrder_andShowsServerMessage() = runTest(dispatcher) {
        repository.history = orders(1)
        repository.deleteError = Resource.Error("Pesanan aktif atau lunas tidak dapat dihapus.", 409)
        val viewModel = MyOrdersViewModel(repository)
        advanceUntilIdle()

        viewModel.deleteFromHistory(1)
        advanceUntilIdle()

        assertEquals(1, viewModel.content.items.size)
        assertEquals("Pesanan aktif atau lunas tidak dapat dihapus.", viewModel.message.value)
    }
}
