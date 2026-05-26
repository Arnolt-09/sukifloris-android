package com.smk.sukifloris.network.model

import com.google.gson.annotations.SerializedName

/** Response dari POST /api/login → { message, access_token, token_type } */
data class AuthResponse(
    @SerializedName("message")      val message: String     = "",
    @SerializedName("access_token") val accessToken: String = "",
    @SerializedName("token_type")   val tokenType: String   = "Bearer"
)
