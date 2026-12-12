package com.example.gigshub.data.remote.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Format respons seragam dari GigsHub API:
 * - sukses: { "success": true,  "message": "...", "data": {...} }
 * - gagal : { "success": false, "message": "...", "errors": {...} }
 */
@Serializable
data class ApiResponse<T>(
    val success: Boolean,
    val message: String = "",
    val data: T? = null,
    val errors: JsonElement? = null,
)
