package com.example.gigshub.domain.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.ETicket
import com.example.gigshub.domain.model.Order
import com.example.gigshub.domain.model.SavedETicket

/** Kontrak penyimpanan E-Ticket di perangkat (FR-48 s.d. FR-53); selalu untuk User yang sedang login. */
interface ETicketRepository {

    /** Menyimpan E-Ticket dari pesanan LUNAS; berkas dengan kode yang sama ditimpa. */
    suspend fun save(order: Order): Resource<ETicket>

    suspend fun isSaved(kodeETicket: String): Boolean

    /** Semua E-Ticket tersimpan, diurutkan dari jadwal event terdekat; berkas rusak di urutan terakhir. */
    suspend fun getAll(): Resource<List<SavedETicket>>

    suspend fun get(kodeETicket: String): Resource<ETicket>

    /** Menghapus berkas dari perangkat; data pesanan di server tidak berubah. Sukses membawa pesan untuk Snackbar. */
    suspend fun delete(kodeETicket: String): Resource<String>
}
