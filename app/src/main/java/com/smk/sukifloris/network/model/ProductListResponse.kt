package com.smk.sukifloris.network.model

import com.google.gson.annotations.SerializedName

/** Response dari GET /api/products → { success, total, data: [...] } */
data class ProductListResponse(
    @SerializedName("success") val success: Boolean         = false,
    @SerializedName("total")   val total: Int               = 0,
    @SerializedName("data")    val data: List<ProductApi>   = emptyList()
)
