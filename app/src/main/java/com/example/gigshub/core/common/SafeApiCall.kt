package com.example.gigshub.core.common

import com.example.gigshub.core.network.NetworkModule
import com.example.gigshub.data.remote.dto.ApiResponse
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Membungkus pemanggilan Retrofit menjadi [Resource] sehingga ViewModel tidak perlu
 * menangani exception, kode HTTP, maupun parsing body error sendiri.
 */
suspend fun <T> safeApiCall(call: suspend () -> Response<ApiResponse<T>>): Resource<T?> =
    try {
        val response = call()
        val body = response.body()
        if (response.isSuccessful && body != null && body.success) {
            Resource.Success(body.data)
        } else {
            parseError(response)
        }
    } catch (e: CancellationException) {
        throw e // jangan menelan pembatalan coroutine
    } catch (e: IOException) {
        Resource.Error("Tidak dapat terhubung ke server. Periksa koneksi internet Anda.")
    } catch (e: Exception) {
        Resource.Error("Terjadi kesalahan: ${e.message ?: "tidak diketahui"}")
    }

/** Mengambil "message" dan "errors" dari body error JSON backend. */
private fun parseError(response: Response<*>): Resource.Error {
    val code = response.code()
    val raw = runCatching { response.errorBody()?.string() }.getOrNull()
    val json = raw?.let { runCatching { NetworkModule.json.parseToJsonElement(it).jsonObject }.getOrNull() }

    val message = json?.get("message")?.jsonPrimitive?.contentOrNull
        ?: defaultMessage(code)

    // Laravel: "errors": { "email": ["Pesan 1", "Pesan 2"], ... } -> ambil pesan pertama per field.
    val fieldErrors = (json?.get("errors") as? JsonObject)?.mapNotNull { (field, value) ->
        val first = when (value) {
            is JsonArray -> (value.firstOrNull() as? JsonPrimitive)?.contentOrNull
            is JsonPrimitive -> value.contentOrNull
            else -> null
        }
        first?.let { field to it }
    }?.toMap().orEmpty()

    return Resource.Error(message = message, code = code, fieldErrors = fieldErrors)
}

private fun defaultMessage(code: Int): String = when (code) {
    401 -> "Sesi berakhir, silakan login kembali."
    403 -> "Anda tidak memiliki akses ke fitur ini."
    404 -> "Data tidak ditemukan."
    in 500..599 -> "Server sedang bermasalah, coba lagi nanti."
    else -> "Permintaan gagal (kode $code)."
}
