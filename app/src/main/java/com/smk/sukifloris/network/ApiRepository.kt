package com.smk.sukifloris.network

import android.util.Log
import com.smk.sukifloris.network.model.AuthRequest
import com.smk.sukifloris.network.model.AuthResponse
import com.smk.sukifloris.network.model.ProductApi
import com.smk.sukifloris.network.model.ProductListResponse
import com.smk.sukifloris.network.model.ProductSingleResponse
import com.smk.sukifloris.network.model.UserProfileApi
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

/**
 * Repository untuk semua panggilan ke Laravel API via Ngrok.
 *
 * ── Cara pakai di Activity ──────────────────────────────────────────────────
 *
 *   private val api = ApiRepository()
 *
 *   // Login
 *   api.login("suki@floris.id", "password123") { token, error ->
 *       if (token != null) {
 *           // Simpan token ke SharedPreferences
 *           prefs.edit().putString("token", token).apply()
 *       }
 *   }
 *
 *   // Ambil profil (butuh token)
 *   val token = prefs.getString("token", "") ?: ""
 *   api.getProfile(token) { profile, error ->
 *       if (profile != null) textView.text = profile.name
 *   }
 *
 *   // Ambil produk
 *   api.getProducts { products, error ->
 *       if (products != null) adapter.updateData(products)
 *   }
 * ────────────────────────────────────────────────────────────────────────────
 */
class ApiRepository {

    private val api = RetrofitClient.instance

    // ──────────────────────────── Auth ───────────────────────────────────────

    fun login(
        email: String,
        password: String,
        onResult: (token: String?, error: String?) -> Unit
    ) {
        api.login(AuthRequest(email = email, password = password))
            .enqueue(object : Callback<AuthResponse> {
                override fun onResponse(call: Call<AuthResponse>, response: Response<AuthResponse>) {
                    if (response.isSuccessful && response.body()?.accessToken?.isNotEmpty() == true) {
                        onResult(response.body()!!.accessToken, null)
                    } else {
                        onResult(null, "HTTP ${response.code()}: ${response.message()}")
                    }
                }
                override fun onFailure(call: Call<AuthResponse>, t: Throwable) {
                    Log.e("ApiRepository", "login gagal: ${t.message}", t)
                    onResult(null, t.message ?: "Koneksi gagal")
                }
            })
    }

    fun register(
        name: String,
        email: String,
        password: String,
        onResult: (success: Boolean, error: String?) -> Unit
    ) {
        api.register(AuthRequest(name = name, email = email, password = password))
            .enqueue(object : Callback<AuthResponse> {
                override fun onResponse(call: Call<AuthResponse>, response: Response<AuthResponse>) {
                    onResult(response.isSuccessful, if (!response.isSuccessful) "HTTP ${response.code()}" else null)
                }
                override fun onFailure(call: Call<AuthResponse>, t: Throwable) {
                    onResult(false, t.message ?: "Koneksi gagal")
                }
            })
    }

    // ──────────────────────────── Profil ─────────────────────────────────────

    fun getProfile(
        token: String,
        onResult: (UserProfileApi?, String?) -> Unit
    ) {
        api.getProfile("Bearer $token").enqueue(object : Callback<UserProfileApi> {
            override fun onResponse(call: Call<UserProfileApi>, response: Response<UserProfileApi>) {
                if (response.isSuccessful) onResult(response.body(), null)
                else onResult(null, "HTTP ${response.code()}: ${response.message()}")
            }
            override fun onFailure(call: Call<UserProfileApi>, t: Throwable) {
                Log.e("ApiRepository", "getProfile gagal: ${t.message}", t)
                onResult(null, t.message ?: "Koneksi gagal")
            }
        })
    }

    // ──────────────────────────── Produk ─────────────────────────────────────

    fun getProducts(
        category: String? = null,
        searchName: String? = null,
        onResult: (List<ProductApi>?, String?) -> Unit
    ) {
        api.getProducts(category = category, name = searchName).enqueue(object : Callback<ProductListResponse> {
            override fun onResponse(call: Call<ProductListResponse>, response: Response<ProductListResponse>) {
                if (response.isSuccessful) onResult(response.body()?.data, null)
                else onResult(null, "HTTP ${response.code()}: ${response.message()}")
            }
            override fun onFailure(call: Call<ProductListResponse>, t: Throwable) {
                Log.e("ApiRepository", "getProducts gagal: ${t.message}", t)
                onResult(null, t.message ?: "Koneksi gagal")
            }
        })
    }

    fun getProductDetail(
        id: Int,
        onResult: (ProductApi?, String?) -> Unit
    ) {
        api.getProductDetail(id).enqueue(object : Callback<ProductSingleResponse> {
            override fun onResponse(call: Call<ProductSingleResponse>, response: Response<ProductSingleResponse>) {
                if (response.isSuccessful) onResult(response.body()?.data, null)
                else onResult(null, "HTTP ${response.code()}: ${response.message()}")
            }
            override fun onFailure(call: Call<ProductSingleResponse>, t: Throwable) {
                Log.e("ApiRepository", "getProductDetail gagal: ${t.message}", t)
                onResult(null, t.message ?: "Koneksi gagal")
            }
        })
    }
}
