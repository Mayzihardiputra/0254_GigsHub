package com.example.gigshub.data.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.storage.UserSession
import com.example.gigshub.data.local.ETicketFileStorage
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.domain.model.UserRole
import com.example.gigshub.feature.order.testOrder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDateTime

/** Memakai berkas sungguhan pada folder sementara, bukan tiruan. */
class ETicketRepositoryImplTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val savedAt = LocalDateTime.of(2026, 12, 26, 17, 0)
    private val session = MutableStateFlow<UserSession?>(user(2, "Budi Santoso"))
    private val repository by lazy { ETicketRepositoryImpl(ETicketFileStorage(folder.root), session) { savedAt } }

    private fun user(id: Long, nama: String) = UserSession("a", "r", id, nama, "$id@gigshub.test", UserRole.USER)
    private fun paidOrder(kode: String = "ETK-55C22E85") = testOrder(OrderStatus.LUNAS, 0, kode)
    private fun fileOf(kode: String, idUser: Long = 2) = File(folder.root, "etickets/$idUser/$kode.json")
    private fun <T> Resource<T>.data(): T = (this as Resource.Success).data
    private fun Resource<*>.message(): String = (this as Resource.Error).message

    @Test
    fun savedTicket_canBeReadBackFromJsonFile() = runTest {
        repository.save(paidOrder()).data()

        assertTrue(fileOf("ETK-55C22E85").readText().contains("\"kode_eticket\":\"ETK-55C22E85\""))
        assertTrue(repository.isSaved("ETK-55C22E85"))
        val ticket = repository.get("ETK-55C22E85").data()
        assertEquals("Budi Santoso", ticket.namaPemesan)
        assertEquals("Jakarta Rock Night", ticket.judulEvent)
        assertEquals("VIP", ticket.namaKategori)
        assertEquals(2, ticket.jumlahTiket)
        assertEquals(LocalDateTime.of(2027, 1, 16, 18, 0), ticket.tanggalMulai)
        assertEquals(savedAt, ticket.disimpanPada)
    }

    @Test
    fun savingAgain_overwritesInsteadOfDuplicating() = runTest {
        repository.save(paidOrder())
        val rescheduled = paidOrder().let { it.copy(event = it.event.copy(namaVenue = "GBK")) }
        repository.save(rescheduled)

        assertEquals("GBK", repository.getAll().data().single().ticket?.namaVenue)
        assertEquals(listOf("ETK-55C22E85.json"), fileOf("x").parentFile!!.list()!!.toList())
    }

    @Test
    fun unpaidOrIncompleteOrder_isNotSaved() = runTest {
        val unpaid = testOrder()
        val withoutCode = testOrder(OrderStatus.LUNAS, 0, null)
        val withoutTitle = paidOrder().let { it.copy(event = it.event.copy(judul = " ")) }

        listOf(unpaid, withoutCode, withoutTitle).forEach {
            assertEquals("Data E-Ticket tidak valid.", repository.save(it).message())
        }
        assertTrue(repository.getAll().data().isEmpty())
    }

    @Test
    fun eachUser_onlySeesOwnTickets() = runTest {
        repository.save(paidOrder())

        session.value = user(7, "Nate")
        assertTrue(repository.getAll().data().isEmpty())
        assertFalse(repository.isSaved("ETK-55C22E85"))
        repository.delete("ETK-55C22E85")

        session.value = user(2, "Budi Santoso")
        assertTrue(repository.isSaved("ETK-55C22E85"))

        session.value = null
        assertTrue(repository.getAll() is Resource.Error)
    }

    @Test
    fun damagedFiles_areListedAsDamaged_andCanBeDeleted() = runTest {
        repository.save(paidOrder())
        fileOf("ETK-RUSAK001").writeText("{\"kode_eticket\":\"ETK-RU")
        fileOf("ETK-RUSAK002").writeText("{\"kode_eticket\":\"ETK-RUSAK002\"}") // field wajib hilang
        fileOf("ETK-RUSAK003").writeText(fileOf("ETK-55C22E85").readText()) // isi milik kode lain
        File(fileOf("x").parentFile, "ETK-55C22E85.json.tmp").writeText("sisa penulisan")

        val all = repository.getAll().data()
        assertEquals("ETK-55C22E85", all.first().kodeETicket)
        assertEquals(setOf("ETK-RUSAK001", "ETK-RUSAK002", "ETK-RUSAK003"), all.drop(1).map { it.kodeETicket }.toSet())
        assertTrue(all.drop(1).all { it.ticket == null })
        assertTrue(repository.get("ETK-RUSAK001").message().startsWith("Berkas E-Ticket rusak."))

        repository.delete("ETK-RUSAK001").data()
        assertEquals(3, repository.getAll().data().size)
    }

    @Test
    fun delete_removesOnlyThatFile() = runTest {
        repository.save(paidOrder("ETK-AAAAAAAA"))
        repository.save(paidOrder("ETK-BBBBBBBB"))

        assertEquals(
            "E-Ticket dihapus dari perangkat, pesanan di server tetap ada.",
            repository.delete("ETK-AAAAAAAA").data(),
        )
        assertEquals(listOf("ETK-BBBBBBBB"), repository.getAll().data().map { it.kodeETicket })
    }

    @Test
    fun writeFailure_becomesMessageInsteadOfCrash() = runTest {
        // "etickets" berupa berkas, sehingga folder pengguna tidak bisa dibuat.
        File(folder.root, "etickets").writeText("x")

        assertTrue(repository.save(paidOrder()).message().startsWith("Gagal menyimpan E-Ticket."))
        assertFalse(repository.isSaved("ETK-55C22E85"))
    }

    @Test
    fun codeWithPathCharacters_cannotLeaveUserFolder() = runTest {
        assertTrue(repository.save(paidOrder("../../rahasia")) is Resource.Error)
        assertTrue(repository.get("../7/ETK-55C22E85") is Resource.Error)
        assertTrue(repository.delete("..\\ETK") is Resource.Error)
        assertNull(folder.root.listFiles()!!.firstOrNull { it.name.contains("rahasia") })
    }
}
