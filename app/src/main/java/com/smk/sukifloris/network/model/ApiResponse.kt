package com.smk.sukifloris.network.model

import com.google.gson.annotations.SerializedName

/**
 * Wrapper umum untuk response JSON dari Laravel.
 *
 * Cocok jika Laravel membungkus data dalam format:
 * {
 *   "success": true,
 *   "message": "Data berhasil diambil",
 *   "data": { ... } atau [ ... ]
 * }
 */
data class ApiResponse<T>(
    @SerializedName("success")
    val success: Boolean = false,

    @SerializedName("message")
    val message: String = "",

    @SerializedName("data")
    val data: T? = null
)
