package com.example.gigshub.domain.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.TicketCategory
import com.example.gigshub.domain.model.TicketCategoryForm

/** Kontrak fitur Ticket Category Management (CRUDS); ViewModel hanya mengenal interface ini. */
interface TicketCategoryRepository {

    /** Kategori tiket suatu event; [query] mencari nama kategori, [status] null berarti semua status penjualan. */
    suspend fun getCategories(
        idEvent: Long,
        query: String? = null,
        status: SalesStatus? = null,
    ): Resource<List<TicketCategory>>

    suspend fun createCategory(idEvent: Long, form: TicketCategoryForm): Resource<TicketCategory>

    suspend fun updateCategory(idKategoriTiket: Long, form: TicketCategoryForm): Resource<TicketCategory>

    /** Hasil sukses membawa pesan untuk Snackbar, mis. "Kategori tiket berhasil dihapus." */
    suspend fun deleteCategory(idKategoriTiket: Long): Resource<String>
}
