package com.example.gigshub.data.local

import com.example.gigshub.core.common.ApiDateTime
import com.example.gigshub.core.network.NetworkModule
import com.example.gigshub.domain.model.ETicket
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.io.File
import java.io.IOException

/** Isi berkas JSON E-Ticket. Semua field wajib: berkas yang tidak lengkap dianggap rusak. */
@Serializable
data class ETicketFile(
    @SerialName("kode_eticket") val kodeETicket: String,
    @SerialName("kode_order") val kodeOrder: String,
    @SerialName("nama_pemesan") val namaPemesan: String,
    @SerialName("nama_kategori") val namaKategori: String,
    @SerialName("jumlah_tiket") val jumlahTiket: Int,
    @SerialName("judul_event") val judulEvent: String,
    @SerialName("nama_venue") val namaVenue: String,
    val kota: String,
    @SerialName("alamat_venue") val alamatVenue: String,
    @SerialName("tanggal_mulai") val tanggalMulai: String,
    @SerialName("tanggal_selesai") val tanggalSelesai: String,
    @SerialName("disimpan_pada") val disimpanPada: String,
)

/**
 * Baca/tulis berkas E-Ticket dengan java.io.File pada penyimpanan privat aplikasi (FR-53, tanpa Room):
 * `filesDir/etickets/{id_user}/{kode_eticket}.json`, mis. `etickets/2/ETK-7F3A9C21.json`.
 *
 * Folder dipisah per pengguna supaya akun lain di perangkat yang sama tidak melihatnya (FR-52).
 * Fungsi tulis dan hapus melempar [IOException] bila gagal; pesan untuk pengguna diatur repository.
 */
class ETicketFileStorage(
    private val filesDir: File,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    /** Berkas ditulis ke nama sementara lalu diganti namanya, sehingga berkas lama tidak rusak bila penulisan terputus. */
    suspend fun write(idUser: Long, ticket: ETicket): Unit = withContext(dispatcher) {
        val target = fileOf(idUser, ticket.kodeETicket)
        val folder = userDir(idUser)
        if (!folder.isDirectory && !folder.mkdirs()) throw IOException("Folder E-Ticket tidak dapat dibuat.")

        val temp = File(folder, "${target.name}.tmp")
        try {
            temp.writeText(NetworkModule.json.encodeToString(ETicketFile.serializer(), ticket.toFile()))
            if (!temp.renameTo(target)) {
                // Sebagian sistem berkas menolak mengganti nama ke berkas yang sudah ada.
                temp.copyTo(target, overwrite = true)
            }
        } finally {
            temp.delete()
        }
    }

    suspend fun exists(idUser: Long, kodeETicket: String): Boolean = withContext(dispatcher) {
        fileOf(idUser, kodeETicket).isFile
    }

    /** Kode semua E-Ticket milik pengguna, diambil dari nama berkas. */
    suspend fun listCodes(idUser: Long): List<String> = withContext(dispatcher) {
        userDir(idUser).listFiles { file -> file.isFile && file.extension == EXTENSION }
            .orEmpty()
            .map { it.nameWithoutExtension }
            .filter(CODE_PATTERN::matches)
    }

    /** Null bila berkas tidak ada, tidak bisa dibaca, atau isinya rusak. */
    suspend fun read(idUser: Long, kodeETicket: String): ETicket? = withContext(dispatcher) {
        runCatching {
            NetworkModule.json.decodeFromString(ETicketFile.serializer(), fileOf(idUser, kodeETicket).readText()).toDomain()
        }.getOrNull()?.takeIf { it.isComplete && it.kodeETicket == kodeETicket }
    }

    suspend fun delete(idUser: Long, kodeETicket: String): Unit = withContext(dispatcher) {
        val file = fileOf(idUser, kodeETicket)
        if (file.exists() && !file.delete()) throw IOException("Berkas E-Ticket tidak dapat dihapus.")
    }

    private fun userDir(idUser: Long) = File(filesDir, "$FOLDER/$idUser")

    private fun fileOf(idUser: Long, kodeETicket: String): File {
        // Kode menjadi nama berkas, jadi karakter seperti "/" atau ".." tidak boleh lolos.
        if (!CODE_PATTERN.matches(kodeETicket)) throw IOException("Kode E-Ticket tidak valid.")
        return File(userDir(idUser), "$kodeETicket.$EXTENSION")
    }

    private companion object {
        const val FOLDER = "etickets"
        const val EXTENSION = "json"
        val CODE_PATTERN = Regex("[A-Za-z0-9-]{1,40}")
    }
}

private fun ETicket.toFile() = ETicketFile(
    kodeETicket = kodeETicket,
    kodeOrder = kodeOrder,
    namaPemesan = namaPemesan,
    namaKategori = namaKategori,
    jumlahTiket = jumlahTiket,
    judulEvent = judulEvent,
    namaVenue = namaVenue,
    kota = kota,
    alamatVenue = alamatVenue,
    tanggalMulai = ApiDateTime.format(tanggalMulai),
    tanggalSelesai = ApiDateTime.format(tanggalSelesai),
    disimpanPada = ApiDateTime.format(disimpanPada),
)

private fun ETicketFile.toDomain() = ETicket(
    kodeETicket = kodeETicket,
    kodeOrder = kodeOrder,
    namaPemesan = namaPemesan,
    namaKategori = namaKategori,
    jumlahTiket = jumlahTiket,
    judulEvent = judulEvent,
    namaVenue = namaVenue,
    kota = kota,
    alamatVenue = alamatVenue,
    tanggalMulai = ApiDateTime.parse(tanggalMulai),
    tanggalSelesai = ApiDateTime.parse(tanggalSelesai),
    disimpanPada = ApiDateTime.parse(disimpanPada),
)
