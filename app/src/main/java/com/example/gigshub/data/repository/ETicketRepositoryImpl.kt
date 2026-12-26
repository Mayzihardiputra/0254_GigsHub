package com.example.gigshub.data.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.storage.UserSession
import com.example.gigshub.data.local.ETicketFileStorage
import com.example.gigshub.domain.model.ETicket
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.OrderStatus
import com.example.gigshub.domain.model.SavedETicket
import com.example.gigshub.domain.repository.ETicketRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.time.LocalDateTime

class ETicketRepositoryImpl(
    private val storage: ETicketFileStorage,
    private val session: Flow<UserSession?>,
    private val now: () -> LocalDateTime = LocalDateTime::now,
) : ETicketRepository {

    override suspend fun save(order: Order): Resource<ETicket> {
        val user = session.first() ?: return notLoggedIn()
        val ticket = order.toETicket(user.nama)
        if (ticket == null || !ticket.isComplete) return Resource.Error("Data E-Ticket tidak valid.")
        return fileOperation("Gagal menyimpan E-Ticket. Pastikan ruang penyimpanan perangkat masih cukup.") {
            storage.write(user.idUser, ticket)
            ticket
        }
    }

    override suspend fun isSaved(kodeETicket: String): Boolean {
        val user = session.first() ?: return false
        return runCatchingIo { storage.exists(user.idUser, kodeETicket) } ?: false
    }

    override suspend fun getAll(): Resource<List<SavedETicket>> {
        val user = session.first() ?: return notLoggedIn()
        return fileOperation("Gagal membaca E-Ticket di perangkat.") {
            storage.listCodes(user.idUser)
                .map { kode -> SavedETicket(kode, storage.read(user.idUser, kode)) }
                .sortedWith(compareBy(nullsLast()) { it.ticket?.tanggalMulai })
        }
    }

    override suspend fun get(kodeETicket: String): Resource<ETicket> {
        val user = session.first() ?: return notLoggedIn()
        return storage.read(user.idUser, kodeETicket)
            ?.let { Resource.Success(it) }
            ?: Resource.Error("Berkas E-Ticket rusak. Simpan ulang dari detail pesanan saat ada internet.")
    }

    override suspend fun delete(kodeETicket: String): Resource<String> {
        val user = session.first() ?: return notLoggedIn()
        return fileOperation("Gagal menghapus E-Ticket dari perangkat.") {
            storage.delete(user.idUser, kodeETicket)
            "E-Ticket dihapus dari perangkat, pesanan di server tetap ada."
        }
    }

    private fun Order.toETicket(namaPemesan: String): ETicket? {
        val kode = kodeETicket
        if (status != OrderStatus.LUNAS || kode.isNullOrBlank()) return null
        return ETicket(
            kodeETicket = kode,
            kodeOrder = kodeOrder,
            namaPemesan = namaPemesan,
            namaKategori = namaKategori,
            jumlahTiket = jumlahTiket,
            judulEvent = event.judul,
            namaVenue = event.namaVenue,
            kota = event.kota,
            alamatVenue = event.alamatVenue,
            tanggalMulai = event.tanggalMulai,
            tanggalSelesai = event.tanggalSelesai,
            disimpanPada = now(),
        )
    }

    /** Galat berkas menjadi [Resource.Error] dengan pesan [errorMessage] sehingga aplikasi tidak crash (FR-50). */
    private suspend fun <T> fileOperation(errorMessage: String, block: suspend () -> T): Resource<T> =
        try {
            Resource.Success(block())
        } catch (e: IOException) {
            Resource.Error(errorMessage)
        } catch (e: SecurityException) {
            Resource.Error(errorMessage)
        }

    private suspend fun <T> runCatchingIo(block: suspend () -> T): T? =
        (fileOperation("") { block() } as? Resource.Success)?.data

    private fun notLoggedIn() = Resource.Error("Sesi berakhir, silakan login kembali.")
}
