package com.example.gigshub.data.repository

import com.example.gigshub.core.network.NetworkModule
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Backend tiruan: Retrofit asli dengan interceptor yang langsung menjawab [body], tanpa jaringan.
 * Dengan begitu URL, method, body request, dan parsing respons diperiksa sekaligus.
 */
class FakeBackend {
    var code = 200
    var body = ""
    lateinit var lastRequest: Request
        private set

    /** Contoh: "PATCH /api/orders/7/pay" atau "GET /api/orders?q=jazz&page=1". */
    val lastCall: String
        get() = "${lastRequest.method} ${lastRequest.url.encodedPath}" + lastRequest.url.query?.let { "?$it" }.orEmpty()

    val lastBody: String get() = Buffer().also { lastRequest.body?.writeTo(it) }.readUtf8()

    fun <T> create(api: Class<T>): T {
        val json = "application/json".toMediaType()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            lastRequest = chain.request()
            Response.Builder()
                .request(lastRequest)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("")
                .body(body.toResponseBody(json))
                .build()
        }.build()

        return Retrofit.Builder()
            .baseUrl("http://localhost/api/")
            .client(client)
            .addConverterFactory(NetworkModule.json.asConverterFactory(json))
            .build()
            .create(api)
    }
}
