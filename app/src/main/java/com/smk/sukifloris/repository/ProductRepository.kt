package com.smk.sukifloris.repository

import com.smk.sukifloris.model.Product
import com.smk.sukifloris.network.model.ProductListResponse
import com.smk.sukifloris.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/**
 * ProductRepository — data produk diambil dari Laravel API via Cloudflare Tunnel.
 * Auth (login/register) tetap menggunakan Firebase Auth seperti biasa.
 */
class ProductRepository {

    private val api = RetrofitClient.instance

    // ─────────────────────── Semua Produk ────────────────────────────────────

    suspend fun getAllProducts(): List<Product> = suspendCoroutine { cont ->
        api.getProducts().enqueue(object : Callback<ProductListResponse> {
            override fun onResponse(call: Call<ProductListResponse>, response: Response<ProductListResponse>) {
                if (response.isSuccessful) {
                    val products = response.body()?.data?.map { it.toProduct() } ?: emptyList()
                    cont.resume(products)
                } else {
                    cont.resume(emptyList())
                }
            }
            override fun onFailure(call: Call<ProductListResponse>, t: Throwable) {
                cont.resume(emptyList())
            }
        })
    }

    // ─────────────────────── Filter by Category ──────────────────────────────

    suspend fun getProductsByCategory(category: String): List<Product> = suspendCoroutine { cont ->
        val categoryParam = if (category == "semua") null else category
        api.getProducts(category = categoryParam).enqueue(object : Callback<ProductListResponse> {
            override fun onResponse(call: Call<ProductListResponse>, response: Response<ProductListResponse>) {
                if (response.isSuccessful) {
                    cont.resume(response.body()?.data?.map { it.toProduct() } ?: emptyList())
                } else {
                    cont.resume(emptyList())
                }
            }
            override fun onFailure(call: Call<ProductListResponse>, t: Throwable) {
                cont.resume(emptyList())
            }
        })
    }

    // ─────────────────────── Search ──────────────────────────────────────────

    suspend fun searchProducts(query: String): List<Product> = suspendCoroutine { cont ->
        api.getProducts(name = query).enqueue(object : Callback<ProductListResponse> {
            override fun onResponse(call: Call<ProductListResponse>, response: Response<ProductListResponse>) {
                if (response.isSuccessful) {
                    cont.resume(response.body()?.data?.map { it.toProduct() } ?: emptyList())
                } else {
                    cont.resume(emptyList())
                }
            }
            override fun onFailure(call: Call<ProductListResponse>, t: Throwable) {
                cont.resume(emptyList())
            }
        })
    }
}
