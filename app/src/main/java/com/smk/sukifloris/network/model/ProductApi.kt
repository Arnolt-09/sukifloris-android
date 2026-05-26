package com.smk.sukifloris.network.model

import com.google.gson.annotations.SerializedName
import com.smk.sukifloris.model.Product

/**
 * Model data untuk response GET /api/products dari Laravel.
 * Kolom sesuai tabel 'products' di db_toko_online.
 */
data class ProductApi(
    @SerializedName("id")          val id: Int     = 0,
    @SerializedName("category_id") val categoryId: Int = 0,
    @SerializedName("category")    val category: String = "",
    @SerializedName("name")        val name: String = "",
    @SerializedName("price")       val price: Long  = 0,
    @SerializedName("stock")       val stock: Int   = 0,
    @SerializedName("description") val description: String = "",
    @SerializedName("image_url")   val imageUrl: String = "",
    @SerializedName("created_at")  val createdAt: String = ""
) {
    /** Konversi dari Laravel API model ke Product model yang dipakai app */
    fun toProduct() = Product(
        id          = id.toString(),
        name        = name,
        price       = price,
        description = description,
        imageUrl    = imageUrl,
        category    = category,
        stock       = stock
    )
}
