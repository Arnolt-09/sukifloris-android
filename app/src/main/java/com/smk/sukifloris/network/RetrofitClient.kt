package com.smk.sukifloris.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    /**
     * â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
     *  OPSI 2 â€” Ngrok Tunnel (akun gratis, akses remote)
     *
     *  Cara update URL setiap kali praktikum:
     *  1. Pastikan MySQL jalan:
     *       Start-Process "C:\laragon\bin\mysql\mysql-8.0.30-winx64\bin\mysqld.exe" -WindowStyle Hidden
     *  2. Pastikan Laravel jalan:
     *       cd C:\laragon\www\my-api
     *       php artisan serve
     *  3. Buka CMD baru, jalankan:
     *       C:\laragon\bin\ngrok\ngrok.exe http 8000
     *  4. Salin URL "Forwarding" https://xxx.ngrok-free.app
     *  5. Tempel di BASE_URL di bawah, pastikan diakhiri "/"
     *  6. Sync Gradle â†’ Run
     *
     *  Catatan: URL berubah setiap kali ngrok dijalankan ulang.
     * â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
     */
    private const val BASE_URL = "https://trustless-ivy-subway.ngrok-free.dev/"

    // Logging untuk debug di Logcat
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // OkHttp client dengan timeout 30 detik + header bypass tunnel
    private val httpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .addInterceptor { chain ->
            // Header Accept JSON agar server tidak kembalikan HTML
            val request = chain.request().newBuilder()
                .addHeader("Accept", "application/json")
                .addHeader("Content-Type", "application/json")
                .addHeader("ngrok-skip-browser-warning", "true")
                .build()
            chain.proceed(request)
        }
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    // Instance Retrofit (singleton)
    val instance: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}






