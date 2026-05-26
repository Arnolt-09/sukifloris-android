package com.smk.sukifloris.network.model

import com.google.gson.annotations.SerializedName

/** Body untuk POST /api/login dan /api/register */
data class AuthRequest(
    @SerializedName("name")     val name: String?  = null,   // hanya untuk register
    @SerializedName("email")    val email: String  = "",
    @SerializedName("password") val password: String = ""
)
