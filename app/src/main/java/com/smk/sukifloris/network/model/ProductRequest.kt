package com.smk.sukifloris.network.model

import com.google.gson.annotations.SerializedName

/** Body untuk POST /api/products dan PUT /api/products/{id} */
data class ProductRequest(
    @SerializedName("name")        val name: String        = "",
    @SerializedName("price")       val price: Long         = 0,
    @SerializedName("stock")       val stock: Int          = 0,
    @SerializedName("category")    val category: String    = "",
    @SerializedName("description") val description: String = "",
    @SerializedName("image_url")   val imageUrl: String    = ""
)
