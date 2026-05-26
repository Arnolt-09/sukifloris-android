package com.smk.sukifloris

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.smk.sukifloris.adapter.AdminOrderAdapter
import com.smk.sukifloris.adapter.AdminOrderItem
import com.smk.sukifloris.databinding.ActivityAdminOrdersBinding

class AdminOrdersActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminOrdersBinding
    private val db = FirebaseFirestore.getInstance()
    private lateinit var adapter: AdminOrderAdapter

    private var allOrders: List<AdminOrderItem> = emptyList()
    private var activeFilter = "semua"

    private val statusList = listOf(
        "semua", "pending", "processing", "shipping", "delivered", "cancelled"
    )
    private val statusLabels = listOf(
        "Semua", "⏳ Menunggu", "📦 Dikemas", "🚚 Dikirim", "✅ Selesai", "❌ Dibatal"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminOrdersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        setupFilterTabs()
        setupRecyclerView()
        loadOrders()
    }

    private fun setupFilterTabs() {
        binding.filterRow.removeAllViews()
        statusList.forEachIndexed { i, status ->
            val chip = TextView(this).apply {
                text = statusLabels[i]
                textSize = 12f
                setPadding(28, 0, 28, 0)
                setTextColor(if (status == activeFilter) Color.WHITE else Color.parseColor("#555555"))
                background = if (status == activeFilter)
                    context.getDrawable(R.drawable.bg_category_chip_selected)
                else
                    context.getDrawable(R.drawable.bg_category_chip)
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
                val lp = android.widget.LinearLayout.LayoutParams(
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
                lp.setMargins(6, 8, 6, 8)
                layoutParams = lp
                setOnClickListener {
                    activeFilter = status
                    setupFilterTabs()
                    applyFilter()
                }
            }
            binding.filterRow.addView(chip)
        }
    }

    private fun setupRecyclerView() {
        adapter = AdminOrderAdapter(emptyList()) { order -> showStatusDialog(order) }
        binding.rvOrders.layoutManager = LinearLayoutManager(this)
        binding.rvOrders.adapter = adapter
    }

    private fun loadOrders() {
        binding.progressBar.visibility = View.VISIBLE
        binding.tvEmpty.visibility     = View.GONE

        db.collection("orders")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snap ->
                binding.progressBar.visibility = View.GONE
                allOrders = snap.documents.mapNotNull { doc ->
                    val items = doc.get("items") as? List<*>
                    AdminOrderItem(
                        orderId       = doc.getString("orderId") ?: doc.id,
                        customerName  = doc.getString("customerName") ?: "",
                        userId        = doc.getString("userId") ?: "",
                        totalAmount   = doc.getLong("totalAmount") ?: 0L,
                        status        = doc.getString("status") ?: "pending",
                        paymentMethod = doc.getString("paymentMethod") ?: "",
                        itemsCount    = items?.size ?: 0,
                        createdAt     = doc.getLong("createdAt") ?: 0L
                    )
                }
                applyFilter()
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Gagal memuat pesanan: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun applyFilter() {
        val filtered = if (activeFilter == "semua") allOrders
                       else allOrders.filter { it.status == activeFilter }

        adapter.updateData(filtered)
        binding.tvEmpty.visibility =
            if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showStatusDialog(order: AdminOrderItem) {
        val statuses = arrayOf("pending", "processing", "shipping", "delivered", "cancelled")
        val labels   = arrayOf("⏳ Menunggu", "📦 Dikemas", "🚚 Dikirim", "✅ Selesai", "❌ Dibatalkan")
        val current  = statuses.indexOf(order.status)

        AlertDialog.Builder(this)
            .setTitle("Update Status Pesanan\n#${order.orderId}")
            .setSingleChoiceItems(labels, current) { dialog, which ->
                val newStatus = statuses[which]
                updateOrderStatus(order.orderId, newStatus)
                dialog.dismiss()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun updateOrderStatus(orderId: String, newStatus: String) {
        db.collection("orders").document(orderId)
            .update("status", newStatus)
            .addOnSuccessListener {
                Toast.makeText(this, "✅ Status diperbarui", Toast.LENGTH_SHORT).show()
                loadOrders()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal update: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
