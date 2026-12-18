package com.example.gigshub.data.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.mapData
import com.example.gigshub.core.common.safeApiCall
import com.example.gigshub.data.remote.api.TicketCategoryApi
import com.example.gigshub.data.remote.dto.TicketCategoryDto
import com.example.gigshub.data.remote.dto.toDomain
import com.example.gigshub.data.remote.dto.toRequest
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.TicketCategory
import com.example.gigshub.domain.model.TicketCategoryForm
import com.example.gigshub.domain.repository.TicketCategoryRepository

class TicketCategoryRepositoryImpl(
    private val api: TicketCategoryApi,
) : TicketCategoryRepository {

    override suspend fun getCategories(idEvent: Long, query: String?, status: SalesStatus?): Resource<List<TicketCategory>> =
        safeApiCall { api.getCategories(idEvent, query?.trim()?.ifBlank { null }, status?.name) }
            .mapData { list -> list.map(TicketCategoryDto::toDomain) }

    override suspend fun createCategory(idEvent: Long, form: TicketCategoryForm): Resource<TicketCategory> =
        safeApiCall { api.createCategory(idEvent, form.toRequest()) }.mapData(TicketCategoryDto::toDomain)

    override suspend fun updateCategory(idKategoriTiket: Long, form: TicketCategoryForm): Resource<TicketCategory> =
        safeApiCall { api.updateCategory(idKategoriTiket, form.toRequest()) }.mapData(TicketCategoryDto::toDomain)

    override suspend fun deleteCategory(idKategoriTiket: Long): Resource<String> =
        when (val result = safeApiCall { api.deleteCategory(idKategoriTiket) }) {
            // "data" bernilai null pada respons hapus, jadi cukup dianggap berhasil.
            is Resource.Success -> Resource.Success("Kategori tiket berhasil dihapus.")
            is Resource.Error -> result
        }
}
