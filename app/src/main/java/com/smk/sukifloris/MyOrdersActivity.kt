package com.smk.sukifloris

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.smk.sukifloris.adapter.OrderAdapter
import com.smk.sukifloris.adapter.OrderSummary
import com.smk.sukifloris.databinding.ActivityMyOrdersBinding
import com.smk.sukifloris.model.OrderStatusHelper

class MyOrdersActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyOrdersBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var adapter: OrderAdapter

    private var allOrders    = listOf<OrderSummary>()
    private var reviewedIds  = setOf<String>()
    private var activeFilter = "semua"
    private var isLacakMode  = false   // true = dari shortcut "Lacak Kiriman"

    private val reviewLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) loadOrders()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyOrdersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        isLacakMode = intent.getStringExtra("mode") == "lacak"

        // Judul toolbar berbeda tergantung mode
        binding.toolbar.title = if (isLacakMode) "Lacak Kiriman" else "Pesanan Saya"

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnShop.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }

        setupRecyclerView()
        setupFilterTabs()
        setupSwipeRefresh()
        loadOrders()
    }

    // Reload setiap kembali ke halaman ini agar status selalu fresh
    override fun onResume() {
        super.onResume()
        if (::adapter.isInitialized) loadOrders()
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeResources(
            R.color.primary,
            android.R.color.holo_green_light
        )
        binding.swipeRefresh.setOnRefreshListener {
            loadOrders()
        }
    }

    // ─────────────────────────── RecyclerView ────────────────────────────────

    private fun setupRecyclerView() {
        adapter = OrderAdapter(
            orders = emptyList(),
            onTrackClick = { order ->
                startActivity(
                    Intent(this, TrackOrderActivity::class.java)
                        .putExtra("order_id", order.orderId)
                )
            },
            onReviewClick = { order ->
                reviewLauncher.launch(
                    Intent(this, ReviewActivity::class.java)
                        .putExtra("order_id", order.orderId)
                )
            }
        )
        binding.rvOrders.layoutManager = LinearLayoutManager(this)
        binding.rvOrders.adapter = adapter
    }

    // ─────────────────────────── Filter Tabs ─────────────────────────────────

    private fun setupFilterTabs() {
        if (isLacakMode) {
            // Mode lacak: sembunyikan tab navbar, tampilkan semua pesanan
            binding.llFilters.visibility = android.view.View.GONE
            activeFilter = "semua"
            return
        }

        val tabs = mapOf(
            binding.tabSemua      to "semua",
            binding.tabProcessing to "processing",
            binding.tabShipping   to "shipping",
            binding.tabDelivered  to "delivered",
            binding.tabCancelled  to "cancelled"
        )
        tabs.forEach { (view, filter) ->
            view.setOnClickListener {
                activeFilter = filter
                tabs.forEach { (v, _) -> setTabInactive(v) }
                setTabActive(view)
                applyFilter()
            }
        }
    }

    private fun setTabActive(view: android.widget.TextView) {
        view.background = getDrawable(R.drawable.bg_category_chip_selected)
        view.setTextColor(getColor(R.color.white))
        view.setTypeface(null, android.graphics.Typeface.BOLD)
    }

    private fun setTabInactive(view: android.widget.TextView) {
        view.background = getDrawable(R.drawable.bg_category_chip)
        view.setTextColor(getColor(R.color.primary))
        view.setTypeface(null, android.graphics.Typeface.NORMAL)
    }

    private fun applyFilter() {
        val activeStatuses = setOf("pending", "processing", "shipping")
        val filtered = when (activeFilter) {
            "semua" -> allOrders
            "aktif" -> allOrders.filter { order ->
                // Mode lacak: tampilkan hanya pesanan yang masih dalam proses
                val live = if (order.paidAt > 0L) OrderStatusHelper.calculate(order.paidAt)
                           else order.status
                live in activeStatuses
            }
            else -> allOrders.filter { order ->
                val live = if (order.paidAt > 0L) OrderStatusHelper.calculate(order.paidAt)
                           else order.status
                live == activeFilter
            }
        }
        showOrders(filtered)
    }

    // ─────────────────────── Load + auto-update Firestore ────────────────────

    private fun loadOrders() {
        val uid = auth.currentUser?.uid
        setLoading(true)

        // Load review IDs dulu, lalu load pesanan
        val reviewQuery = if (uid != null)
            db.collection("reviews").whereEqualTo("userId", uid)
        else
            db.collection("reviews").whereEqualTo("userId", "guest")

        reviewQuery.get()
            .addOnCompleteListener { reviewTask ->
                reviewedIds = if (reviewTask.isSuccessful) {
                    reviewTask.result?.documents
                        ?.mapNotNull { it.getString("orderId") }
                        ?.toSet() ?: emptySet()
                } else emptySet()

                fetchOrders(uid)
            }
    }

    private fun fetchOrders(uid: String?) {
        val query = if (uid != null) {
            db.collection("orders").whereIn("userId", listOf(uid, "guest"))
        } else {
            db.collection("orders").whereEqualTo("userId", "guest")
        }

        query.get()
            .addOnSuccessListener { snapshot ->
                setLoading(false)

                allOrders = snapshot.documents
                    .mapNotNull { doc ->
                        val orderId      = doc.getString("orderId")       ?: return@mapNotNull null
                        val storedStatus = doc.getString("status")        ?: "pending"
                        val total        = doc.getLong("totalAmount")     ?: 0L
                        val payment      = doc.getString("paymentMethod") ?: "—"
                        val created      = doc.getLong("createdAt")       ?: 0L
                        val paidAt       = doc.getLong("paidAt")          ?: 0L

                        @Suppress("UNCHECKED_CAST")
                        val items = doc.get("items") as? List<*>
                        val count = items?.size ?: 0

                        val liveStatus = if (paidAt > 0L) OrderStatusHelper.calculate(paidAt)
                                         else storedStatus

                        if (paidAt > 0L && liveStatus != storedStatus) {
                            doc.reference.update("status", liveStatus)
                        }

                        OrderSummary(
                            orderId       = orderId,
                            status        = liveStatus,
                            totalAmount   = total,
                            itemsCount    = count,
                            paymentMethod = payment,
                            createdAt     = created,
                            paidAt        = paidAt,
                            hasReview     = orderId in reviewedIds
                        )
                    }
                    .sortedByDescending { it.createdAt }

                applyFilter()
            }
            .addOnFailureListener { e ->
                setLoading(false)
                android.util.Log.e("MyOrders", "Query failed: ${e.message}", e)
                showEmpty("Gagal memuat pesanan.\nPesan: ${e.message}")
            }
    }

    // ─────────────────────────── Display ─────────────────────────────────────

    private fun showOrders(orders: List<OrderSummary>) {
        if (orders.isEmpty()) {
            val msg = when (activeFilter) {
                "processing" -> "Tidak ada pesanan yang sedang dikemas."
                "shipping"   -> "Tidak ada pesanan yang sedang dikirim."
                "delivered"  -> "Belum ada pesanan yang selesai."
                "cancelled"  -> "Tidak ada pesanan yang dibatalkan."
                else         -> "Kamu belum punya pesanan.\nYuk mulai belanja!"
            }
            showEmpty(msg)
        } else {
            binding.layoutEmpty.visibility = View.GONE
            binding.rvOrders.visibility    = View.VISIBLE
            adapter.updateData(orders)
        }
    }

    private fun showEmpty(message: String) {
        binding.rvOrders.visibility    = View.GONE
        binding.layoutEmpty.visibility = View.VISIBLE
        binding.tvEmptyDesc.text       = message
        binding.btnShop.visibility     = if (activeFilter == "semua") View.VISIBLE else View.GONE
    }

    private fun setLoading(loading: Boolean) {
        // Kalau swipe-refresh sedang aktif, jangan tampilkan spinner ganda
        if (!binding.swipeRefresh.isRefreshing) {
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }
        if (!loading) binding.swipeRefresh.isRefreshing = false
        if (loading) {
            binding.rvOrders.visibility    = View.GONE
            binding.layoutEmpty.visibility = View.GONE
        }
    }
}
