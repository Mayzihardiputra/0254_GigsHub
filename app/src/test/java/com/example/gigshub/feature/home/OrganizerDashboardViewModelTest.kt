package com.example.gigshub.feature.home

import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.OrderSummary
import com.example.gigshub.domain.model.OrganizerSummary
import com.example.gigshub.feature.order.FakeOrderRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrganizerDashboardViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeOrderRepository()
    private val offline = Resource.Error("Tidak dapat terhubung ke server.")

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun failedRefresh_keepsOldNumbers_andNextRefreshUpdatesThem() = runTest(dispatcher) {
        val viewModel = OrganizerDashboardViewModel(repository)
        viewModel.refresh()
        advanceUntilIdle()
        val first = LoadState.Ready(OrganizerSummary(2, OrderSummary(5, 500_000.0, 2)))
        assertEquals(first, viewModel.summary.value)

        repository.organizerSummary = offline
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(first, viewModel.summary.value)

        val updated = OrganizerSummary(3, OrderSummary(6, 600_000.0, 2))
        repository.organizerSummary = Resource.Success(updated)
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(LoadState.Ready(updated), viewModel.summary.value)
    }

    @Test
    fun firstLoadFails_showsError_andRetryWorks() = runTest(dispatcher) {
        repository.organizerSummary = offline
        val viewModel = OrganizerDashboardViewModel(repository)
        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(LoadState.Error(offline.message), viewModel.summary.value)

        repository.organizerSummary = Resource.Success(OrganizerSummary(0, OrderSummary(0, 0.0, 0)))
        viewModel.refresh()
        assertEquals(LoadState.Loading, viewModel.summary.value)
        advanceUntilIdle()
        assertEquals(0, (viewModel.summary.value as LoadState.Ready).data.jumlahEvent)
    }
}
