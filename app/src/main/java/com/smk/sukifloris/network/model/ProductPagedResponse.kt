package com.smk.sukifloris.network.model

import com.google.gson.annotations.SerializedName

/**
 * Response paginated dari GET /api/products
 * Laravel mengembalikan format:
 * {
 *   "current_page": 1,
 *   "data": [ { ... }, { ... } ],
 *   "total": 20,
 *   "per_page": 5,
 *   "last_page": 4,
 *   "next_page_url": "...",
 *   "prev_page_url": null
 * }
 */
data class ProductPagedResponse(
    @SerializedName("current_page")   val currentPage: Int            = 1,
    @SerializedName("data")           val data: List<ProductApi>      = emptyList(),
    @SerializedName("total")          val total: Int                  = 0,
    @SerializedName("per_page")       val perPage: Int                = 5,
    @SerializedName("last_page")      val lastPage: Int               = 1,
    @SerializedName("next_page_url")  val nextPageUrl: String?        = null,
    @SerializedName("prev_page_url")  val prevPageUrl: String?        = null
)
