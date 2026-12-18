package com.example.gigshub.data.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.core.common.mapData
import com.example.gigshub.core.common.safeApiCall
import com.example.gigshub.data.remote.api.LineupApi
import com.example.gigshub.data.remote.dto.LineupDto
import com.example.gigshub.data.remote.dto.toDomain
import com.example.gigshub.data.remote.dto.toRequest
import com.example.gigshub.domain.model.Lineup
import com.example.gigshub.domain.model.LineupForm
import com.example.gigshub.domain.repository.LineupRepository

class LineupRepositoryImpl(
    private val api: LineupApi,
) : LineupRepository {

    override suspend fun getLineups(idEvent: Long, query: String?): Resource<List<Lineup>> =
        safeApiCall { api.getLineups(idEvent, query?.trim()?.ifBlank { null }) }
            .mapData { list -> list.map(LineupDto::toDomain) }

    override suspend fun createLineup(idEvent: Long, form: LineupForm): Resource<Lineup> =
        safeApiCall { api.createLineup(idEvent, form.toRequest()) }.mapData(LineupDto::toDomain)

    override suspend fun updateLineup(idLineup: Long, form: LineupForm): Resource<Lineup> =
        safeApiCall { api.updateLineup(idLineup, form.toRequest()) }.mapData(LineupDto::toDomain)

    override suspend fun deleteLineup(idLineup: Long): Resource<String> =
        when (val result = safeApiCall { api.deleteLineup(idLineup) }) {
            // "data" bernilai null pada respons hapus, jadi cukup dianggap berhasil.
            is Resource.Success -> Resource.Success("Lineup berhasil dihapus.")
            is Resource.Error -> result
        }
}
