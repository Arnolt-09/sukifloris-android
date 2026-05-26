package com.smk.sukifloris.network.model

import com.google.gson.annotations.SerializedName

data class SimpleResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String  = ""
)
