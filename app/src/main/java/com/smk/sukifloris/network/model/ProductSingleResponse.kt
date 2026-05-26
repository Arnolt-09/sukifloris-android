package com.smk.sukifloris.network.model

import com.google.gson.annotations.SerializedName

data class ProductSingleResponse(
    @SerializedName("success") val success: Boolean   = false,
    @SerializedName("message") val message: String    = "",
    @SerializedName("data")    val data: ProductApi?  = null
)
