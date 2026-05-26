package com.smk.sukifloris.network.model

import com.google.gson.annotations.SerializedName

/**
 * Model data untuk response endpoint GET /api/me dari Laravel.
 *
 * Sesuaikan nama field dengan kolom di tabel users Laravel.
 * @SerializedName("nama_kolom_di_json") → nama variabel di Kotlin boleh berbeda.
 */
data class UserProfileApi(
    @SerializedName("id")
    val id: Int = 0,

    @SerializedName("name")
    val name: String = "",

    @SerializedName("email")
    val email: String = "",

    @SerializedName("phone")
    val phone: String = "",

    @SerializedName("address")
    val address: String = "",

    @SerializedName("created_at")
    val createdAt: String = ""
)
