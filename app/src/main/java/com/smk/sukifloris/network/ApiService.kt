package com.smk.sukifloris.network

import com.smk.sukifloris.network.model.AuthRequest
import com.smk.sukifloris.network.model.AuthResponse
import com.smk.sukifloris.network.model.ProductApi
import com.smk.sukifloris.network.model.ProductListResponse
import com.smk.sukifloris.network.model.ProductRequest
import com.smk.sukifloris.network.model.ProductSingleResponse
import com.smk.sukifloris.network.model.SimpleResponse
import com.smk.sukifloris.network.model.UserProfileApi
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    // ──────────────────── Auth ────────────────────────────────────────────────
    @POST("api/login")
    fun login(@Body request: AuthRequest): Call<AuthResponse>

    @POST("api/register")
    fun register(@Body request: AuthRequest): Call<AuthResponse>

    @POST("api/logout")
    fun logout(@Header("Authorization") token: String): Call<AuthResponse>

    // ──────────────────── Profil ──────────────────────────────────────────────
    @GET("api/me")
    fun getProfile(@Header("Authorization") token: String): Call<UserProfileApi>

    // ──────────────────── Produk — READ ───────────────────────────────────────
    @GET("api/products")
    fun getProducts(
        @Query("category") category: String? = null,
        @Query("name")     name: String?     = null
    ): Call<ProductListResponse>

    @GET("api/products/{id}")
    fun getProductDetail(@Path("id") id: Int): Call<ProductSingleResponse>

    // ──────────────────── Produk — CRUD (Admin) ───────────────────────────────
    @POST("api/products")
    fun createProduct(@Body product: ProductRequest): Call<ProductSingleResponse>

    @PUT("api/products/{id}")
    fun updateProduct(@Path("id") id: Int, @Body product: ProductRequest): Call<ProductSingleResponse>

    @DELETE("api/products/{id}")
    fun deleteProduct(@Path("id") id: Int): Call<SimpleResponse>
}
