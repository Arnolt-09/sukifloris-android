package com.smk.sukifloris

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.smk.sukifloris.databinding.ActivityAdminDashboardBinding
import com.smk.sukifloris.network.RetrofitClient
import com.smk.sukifloris.network.model.ProductListResponse
import com.smk.sukifloris.ui.SalesChartView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDashboardBinding
    private val db   = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val dayLabels = listOf("Min","Sen","Sel","Rab","Kam","Jum","Sab")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.tvAdminName.text = auth.currentUser?.email ?: "Admin"

        binding.btnLogout.setOnClickListener { confirmLogout() }

        // Navigasi menu
        binding.cardProducts.setOnClickListener {
            startActivity(Intent(this, AdminProductActivity::class.java))
        }
        binding.cardOrders.setOnClickListener {
            startActivity(Intent(this, AdminOrdersActivity::class.java))
        }
        binding.cardUsers.setOnClickListener {
            startActivity(Intent(this, AdminUsersActivity::class.java))
        }

        loadStats()
        loadSalesChart()
    }

    override fun onResume() {
        super.onResume()
        loadStats()
        loadSalesChart()
    }

    // ──────────────────── Stats ────────────────────────────────────────────────

    private fun loadStats() {
        // Produk dari Laravel API
        RetrofitClient.instance.getProducts().enqueue(object : Callback<ProductListResponse> {
            override fun onResponse(call: Call<ProductListResponse>, response: Response<ProductListResponse>) {
                if (response.isSuccessful) {
                    binding.tvTotalProducts.text = (response.body()?.total ?: 0).toString()
                }
            }
            override fun onFailure(call: Call<ProductListResponse>, t: Throwable) {
                binding.tvTotalProducts.text = "?"
            }
        })

        // Pesanan & revenue dari Firestore
        db.collection("orders").get()
            .addOnSuccessListener { snap ->
                val totalOrders = snap.size()
                var totalRevenue = 0L
                for (doc in snap.documents) {
                    totalRevenue += doc.getLong("totalAmount") ?: 0L
                }
                binding.tvTotalOrders.text  = totalOrders.toString()
                binding.tvTotalRevenue.text = formatPriceShort(totalRevenue)
            }
            .addOnFailureListener {
                binding.tvTotalOrders.text  = "?"
                binding.tvTotalRevenue.text = "?"
            }
    }

    // ──────────────────── Grafik 7 Hari ────────────────────────────────────────

    private fun loadSalesChart() {
        binding.progressChart.visibility = View.VISIBLE
        binding.salesChart.visibility    = View.GONE
        binding.tvNoData.visibility      = View.GONE

        val now          = System.currentTimeMillis()
        val sevenDaysAgo = now - 7L * 24 * 60 * 60 * 1000

        db.collection("orders")
            .whereGreaterThan("createdAt", sevenDaysAgo)
            .get()
            .addOnSuccessListener { snap ->
                binding.progressChart.visibility = View.GONE

                // Group by TANGGAL AKTUAL (bukan hari dalam seminggu)
                // Key: "2025-05-25" → total penjualan hari itu
                val salesMap = mutableMapOf<String, Float>()
                for (doc in snap.documents) {
                    val ts    = doc.getLong("createdAt") ?: continue
                    val total = (doc.getLong("totalAmount") ?: 0L).toFloat()
                    val cal   = Calendar.getInstance().apply { timeInMillis = ts }
                    val key   = "%04d-%02d-%02d".format(
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH) + 1,
                        cal.get(Calendar.DAY_OF_MONTH)
                    )
                    salesMap[key] = (salesMap[key] ?: 0f) + total
                }

                // Buat entries 7 hari ke belakang dari hari ini (urut dari yg terlama)
                val entries = mutableListOf<SalesChartView.BarEntry>()
                for (offset in 6 downTo 0) {
                    val dayCal = Calendar.getInstance().apply {
                        timeInMillis = now - offset.toLong() * 24 * 60 * 60 * 1000
                    }
                    val key     = "%04d-%02d-%02d".format(
                        dayCal.get(Calendar.YEAR),
                        dayCal.get(Calendar.MONTH) + 1,
                        dayCal.get(Calendar.DAY_OF_MONTH)
                    )
                    val dow     = dayCal.get(Calendar.DAY_OF_WEEK)
                    val isToday = offset == 0
                    val label   = if (isToday) "Hari ini" else dayLabels[dow - 1]
                    val value   = salesMap[key] ?: 0f
                    entries.add(SalesChartView.BarEntry(label, value, isToday))
                }

                val hasData = entries.any { it.value > 0 }
                if (hasData) {
                    binding.salesChart.visibility = View.VISIBLE
                    binding.salesChart.setData(entries)
                } else {
                    binding.tvNoData.visibility = View.VISIBLE
                }
            }
            .addOnFailureListener {
                binding.progressChart.visibility = View.GONE
                binding.tvNoData.visibility      = View.VISIBLE
            }
    }

    // ──────────────────── Logout ───────────────────────────────────────────────

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Yakin mau logout dari akun admin?")
            .setPositiveButton("Logout") { _, _ ->
                auth.signOut()
                startActivity(Intent(this, LoginActivity::class.java))
                finishAffinity()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ──────────────────── Helper ───────────────────────────────────────────────

    private fun formatPriceShort(value: Long): String {
        return when {
            value >= 1_000_000_000 -> "Rp${value / 1_000_000_000}M"
            value >= 1_000_000     -> "Rp${value / 1_000_000}jt"
            value >= 1_000         -> "Rp${value / 1_000}rb"
            else                   -> "Rp$value"
        }
    }
}
