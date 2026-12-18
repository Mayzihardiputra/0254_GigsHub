package com.example.gigshub.domain.repository

import com.example.gigshub.core.common.Resource
import com.example.gigshub.domain.model.Lineup
import com.example.gigshub.domain.model.LineupForm

/** Kontrak fitur Lineup Management (CRUDS); ViewModel hanya mengenal interface ini. */
interface LineupRepository {

    /** Lineup suatu event; [query] mencari nama artis atau genre. */
    suspend fun getLineups(idEvent: Long, query: String? = null): Resource<List<Lineup>>

    suspend fun createLineup(idEvent: Long, form: LineupForm): Resource<Lineup>

    suspend fun updateLineup(idLineup: Long, form: LineupForm): Resource<Lineup>

    /** Hasil sukses membawa pesan untuk Snackbar, mis. "Lineup berhasil dihapus." */
    suspend fun deleteLineup(idLineup: Long): Resource<String>
}
