package com.example.gigshub.data.remote.dto

import com.example.gigshub.core.common.ApiDateTime
import com.example.gigshub.domain.model.CatalogFilterOptions
import com.example.gigshub.domain.model.Event
import com.example.gigshub.domain.model.EventForm
import com.example.gigshub.domain.model.EventStatus
import com.example.gigshub.domain.model.Lineup
import com.example.gigshub.domain.model.SalesStatus
import com.example.gigshub.domain.model.TicketCategory
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Data event dari backend; "lineups", "ticket_categories", dan "organizer" hanya ada pada detail. */
@Serializable
data class EventDto(
    @SerialName("id_event") val idEvent: Long,
    @SerialName("id_organizer") val idOrganizer: Long,
    val judul: String,
    val deskripsi: String = "",
    val genre: String,
    @SerialName("nama_venue") val namaVenue: String,
    val kota: String,
    @SerialName("alamat_venue") val alamatVenue: String = "",
    @SerialName("tanggal_mulai") val tanggalMulai: String,
    @SerialName("tanggal_selesai") val tanggalSelesai: String,
    @SerialName("poster_url") val posterUrl: String? = null,
    val status: String,
    @SerialName("harga_mulai") val hargaMulai: Double? = null,
    @SerialName("rating_rata_rata") val ratingRataRata: Double? = null,
    @SerialName("jumlah_ulasan") val jumlahUlasan: Int = 0,
    val organizer: OrganizerDto? = null,
    val lineups: List<LineupDto> = emptyList(),
    @SerialName("ticket_categories") val ticketCategories: List<TicketCategoryDto> = emptyList(),
)

/** Pilihan filter katalog dari GET /api/events/filters. */
@Serializable
data class CatalogFiltersDto(
    val genres: List<String> = emptyList(),
    val kota: List<String> = emptyList(),
)

@Serializable
data class OrganizerDto(
    @SerialName("id_user") val idUser: Long,
    val nama: String,
)

@Serializable
data class LineupDto(
    @SerialName("id_lineup") val idLineup: Long,
    @SerialName("id_event") val idEvent: Long,
    @SerialName("nama_artis") val namaArtis: String,
    val genre: String,
    val panggung: String,
    @SerialName("waktu_mulai") val waktuMulai: String,
    @SerialName("waktu_selesai") val waktuSelesai: String,
    @SerialName("urutan_tampil") val urutanTampil: Int,
    val deskripsi: String? = null,
)

@Serializable
data class TicketCategoryDto(
    @SerialName("id_kategori_tiket") val idKategoriTiket: Long,
    @SerialName("id_event") val idEvent: Long,
    @SerialName("nama_kategori") val namaKategori: String,
    val harga: Double,
    val kuota: Int,
    val terjual: Int = 0,
    @SerialName("sisa_kuota") val sisaKuota: Int = 0,
    @SerialName("maks_per_pesanan") val maksPerPesanan: Int,
    @SerialName("mulai_jual") val mulaiJual: String,
    @SerialName("akhir_jual") val akhirJual: String,
    val deskripsi: String? = null,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("status_penjualan") val statusPenjualan: String? = null,
)

/** Body untuk POST /api/events dan PUT /api/events/{id} (FR-11, FR-15). */
@Serializable
data class EventRequest(
    val judul: String,
    val deskripsi: String,
    val genre: String,
    @SerialName("nama_venue") val namaVenue: String,
    val kota: String,
    @SerialName("alamat_venue") val alamatVenue: String,
    @SerialName("tanggal_mulai") val tanggalMulai: String,
    @SerialName("tanggal_selesai") val tanggalSelesai: String,
    /**
     * Poster kosong dikirim sebagai "" (bukan null): null tidak ikut terkirim karena explicitNulls = false,
     * sehingga poster lama tidak terhapus saat Ubah. Laravel mengubah "" menjadi null.
     */
    @SerialName("poster_url") val posterUrl: String,
    val status: String,
)

// ===== Mapper DTO -> model domain =====

fun CatalogFiltersDto.toDomain(): CatalogFilterOptions = CatalogFilterOptions(genres = genres, kota = kota)

fun EventDto.toDomain(): Event = Event(
    idEvent = idEvent,
    idOrganizer = idOrganizer,
    judul = judul,
    deskripsi = deskripsi,
    genre = genre,
    namaVenue = namaVenue,
    kota = kota,
    alamatVenue = alamatVenue,
    tanggalMulai = ApiDateTime.parse(tanggalMulai),
    tanggalSelesai = ApiDateTime.parse(tanggalSelesai),
    posterUrl = posterUrl,
    status = EventStatus.from(status),
    hargaMulai = hargaMulai,
    ratingRataRata = ratingRataRata,
    jumlahUlasan = jumlahUlasan,
    namaOrganizer = organizer?.nama,
    lineups = lineups.map { it.toDomain() },
    ticketCategories = ticketCategories.map { it.toDomain() },
)

fun LineupDto.toDomain(): Lineup = Lineup(
    idLineup = idLineup,
    idEvent = idEvent,
    namaArtis = namaArtis,
    genre = genre,
    panggung = panggung,
    waktuMulai = ApiDateTime.parse(waktuMulai),
    waktuSelesai = ApiDateTime.parse(waktuSelesai),
    urutanTampil = urutanTampil,
    deskripsi = deskripsi,
)

fun TicketCategoryDto.toDomain(): TicketCategory = TicketCategory(
    idKategoriTiket = idKategoriTiket,
    idEvent = idEvent,
    namaKategori = namaKategori,
    harga = harga,
    kuota = kuota,
    terjual = terjual,
    sisaKuota = sisaKuota,
    maksPerPesanan = maksPerPesanan,
    mulaiJual = ApiDateTime.parse(mulaiJual),
    akhirJual = ApiDateTime.parse(akhirJual),
    deskripsi = deskripsi,
    isActive = isActive,
    statusPenjualan = SalesStatus.from(statusPenjualan),
)

// ===== Mapper model domain -> body request =====

fun EventForm.toRequest(): EventRequest = EventRequest(
    judul = judul.trim(),
    deskripsi = deskripsi.trim(),
    genre = genre.trim(),
    namaVenue = namaVenue.trim(),
    kota = kota.trim(),
    alamatVenue = alamatVenue.trim(),
    tanggalMulai = ApiDateTime.format(tanggalMulai),
    tanggalSelesai = ApiDateTime.format(tanggalSelesai),
    posterUrl = posterUrl?.trim().orEmpty(),
    status = status.name,
)
