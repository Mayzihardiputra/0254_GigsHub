package com.example.gigshub.feature.eticket

import androidx.lifecycle.SavedStateHandle
import com.example.gigshub.core.common.LoadState
import com.example.gigshub.core.common.Resource
import com.example.gigshub.feature.eticket.components.qrMatrix
import com.example.gigshub.feature.eticket.detail.ETicketDetailViewModel
import com.example.gigshub.feature.eticket.list.ETicketListViewModel
import com.example.gigshub.feature.order.FakeETicketRepository
import com.example.gigshub.feature.order.testTicket
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ETicketTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeETicketRepository()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun qrCode_canBeScannedBackToTicketCode() {
        val matrix = qrMatrix("ETK-7F3A9C21")
        val scale = 6
        val size = matrix.width * scale
        val pixels = IntArray(size * size) { i ->
            if (matrix.get(i % size / scale, i / size / scale)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }

        val result = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(size, size, pixels))))

        assertEquals("ETK-7F3A9C21", result.text)
    }

    @Test
    fun list_deletesTicket_andShowsMessage() = runTest(dispatcher) {
        repository.saved["ETK-A"] = testTicket("ETK-A")
        repository.saved["ETK-B"] = null // berkas rusak
        val viewModel = ETicketListViewModel(repository)
        viewModel.refresh()
        advanceUntilIdle()

        viewModel.delete("ETK-B")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(listOf("ETK-A"), (state.tickets as LoadState.Ready).data.map { it.kodeETicket })
        assertEquals("E-Ticket dihapus dari perangkat, pesanan di server tetap ada.", state.message)
        assertFalse(state.isDeleting)
    }

    @Test
    fun list_showsErrorWhenFilesCannotBeRead() = runTest(dispatcher) {
        repository.error = Resource.Error("Gagal membaca E-Ticket di perangkat.")
        val viewModel = ETicketListViewModel(repository)
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(LoadState.Error("Gagal membaca E-Ticket di perangkat."), viewModel.uiState.value.tickets)
    }

    @Test
    fun list_showsTicketSavedAfterTabWasOpened() = runTest(dispatcher) {
        val viewModel = ETicketListViewModel(repository)
        viewModel.refresh()
        advanceUntilIdle()

        repository.saved["ETK-A"] = testTicket("ETK-A")
        viewModel.refresh() // tab dibuka lagi
        advanceUntilIdle()

        assertEquals(1, (viewModel.uiState.value.tickets as LoadState.Ready).data.size)
    }

    @Test
    fun detail_showsTicket_orDamagedFileMessage() = runTest(dispatcher) {
        repository.saved["ETK-A"] = testTicket("ETK-A")
        fun open(kode: String) =
            ETicketDetailViewModel(SavedStateHandle(mapOf(ETicketDetailViewModel.ARG_KODE to kode)), repository)
        val good = open("ETK-A")
        val damaged = open("ETK-B")
        advanceUntilIdle()

        assertEquals(LoadState.Ready(testTicket("ETK-A")), good.ticket.value)
        assertEquals(LoadState.Error("Berkas E-Ticket rusak."), damaged.ticket.value)
    }
}
