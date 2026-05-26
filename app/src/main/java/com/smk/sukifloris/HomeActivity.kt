package com.smk.sukifloris

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.signature.ObjectKey
import com.google.firebase.auth.FirebaseAuth
import com.smk.sukifloris.adapter.CategoryAdapter
import com.smk.sukifloris.adapter.ProductAdapter
import com.smk.sukifloris.databinding.ActivityHomeBinding
import com.smk.sukifloris.model.CartManager
import com.smk.sukifloris.model.Product
import com.smk.sukifloris.repository.ProductRepository
import com.smk.sukifloris.util.AdminUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding
    private lateinit var auth: FirebaseAuth
    private val productRepository = ProductRepository()
    private lateinit var productAdapter: ProductAdapter
    private lateinit var categoryAdapter: CategoryAdapter
    private var searchJob: Job? = null
    private var currentCategory = "semua"

    private val cartListener: () -> Unit = { updateCartBadge() }

    private val adminLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) loadProducts() // refresh setelah CRUD
    }

    private val categories = listOf(
        Pair("semua", "Semua"),
        Pair("bunga", "🌸 Bunga"),
        Pair("alat_berkebun", "🌿 Alat Berkebun"),
        Pair("pupuk", "🌱 Pupuk"),
        Pair("bibit", "🌾 Bibit")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        setupProfile()
        setupCategoryRecyclerView()
        setupProductRecyclerView()
        setupSearch()
        setupClickListeners()
        setupSwipeRefresh()
        loadProducts()

        CartManager.addListener(cartListener)
        updateCartBadge()
        setupAdminFab()
    }

    private fun setupAdminFab() {
        if (AdminUtils.isAdmin()) {
            binding.fabAddProduct.visibility = View.VISIBLE
            binding.fabAddProduct.setOnClickListener {
                startActivity(Intent(this, AdminDashboardActivity::class.java))
            }
        } else {
            binding.fabAddProduct.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        setupProfile()
        updateCartBadge()
    }

    override fun onDestroy() {
        super.onDestroy()
        CartManager.removeListener(cartListener)
    }

    private fun setupProfile() {
        val user = auth.currentUser
        val displayName = user?.displayName
            ?: user?.email?.substringBefore("@")
            ?: "Tamu"
        binding.tvGreeting.text = "Halo, $displayName!"

        val prefs        = getSharedPreferences("sukifloris_prefs", MODE_PRIVATE)
        val storedUid    = prefs.getString("profile_photo_uid", null)
        val currentUid   = user?.uid

        // Hanya pakai foto lokal kalau UID cocok (cegah foto bocor ke akun lain)
        val localUri  = if (storedUid != null && storedUid == currentUid)
                            prefs.getString("profile_photo_uri", null)
                        else null
        val localTs   = prefs.getLong("profile_photo_ts", 0L)
        val localFile = if (localUri != null)
                            java.io.File(android.net.Uri.parse(localUri).path ?: "")
                        else null

        when {
            localFile != null && localFile.exists() -> {
                Glide.with(this).load(localFile)
                    .signature(ObjectKey(localTs))
                    .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.NONE)
                    .circleCrop()
                    .placeholder(R.drawable.ic_person).into(binding.ivProfile)
            }
            user?.photoUrl != null -> {
                // Foto dari Google/Firebase — paksa reload supaya tidak stale
                Glide.with(this)
                    .load(user.photoUrl)
                    .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.NONE)
                    .circleCrop()
                    .placeholder(R.drawable.ic_person).into(binding.ivProfile)
            }
            else -> {
                // Tidak ada foto — tampilkan avatar default
                binding.ivProfile.setImageResource(R.drawable.ic_person)
            }
        }
    }

    private fun setupCategoryRecyclerView() {
        categoryAdapter = CategoryAdapter(categories) { categoryId ->
            currentCategory = categoryId
            val query = binding.etSearch.text.toString().trim()
            if (query.isNotEmpty()) searchProducts(query) else loadProducts()
        }
        binding.rvCategories.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvCategories.adapter = categoryAdapter
    }

    private fun setupProductRecyclerView() {
        productAdapter = ProductAdapter(emptyList()) { product ->
            val intent = Intent(this, ProductDetailActivity::class.java).apply {
                putExtra("product_id", product.id)
                putExtra("product_name", product.name)
                putExtra("product_price", product.price)
                putExtra("product_description", product.description)
                putExtra("product_image", product.imageUrl)
                putExtra("product_category", product.category)
                putExtra("product_stock", product.stock)
            }
            adminLauncher.launch(intent) // pakai launcher agar refresh setelah edit/hapus
        }
        binding.rvProducts.layoutManager = GridLayoutManager(this, 2)
        binding.rvProducts.adapter = productAdapter
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchJob?.cancel()
                searchJob = lifecycleScope.launch {
                    delay(350)
                    val query = s?.toString()?.trim() ?: ""
                    if (query.isEmpty()) loadProducts() else searchProducts(query)
                }
            }
        })
    }

    private fun setupClickListeners() {
        binding.ivSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        binding.ivProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        binding.ivCart.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
        binding.cardMyOrders.setOnClickListener {
            startActivity(Intent(this, MyOrdersActivity::class.java))
        }
        // "Lacak Kiriman" → langsung buka tracking pesanan aktif terbaru
        binding.cardTrackShortcut.setOnClickListener { openLatestActiveOrder() }
    }

    private fun updateCartBadge() {
        val count = CartManager.getTotalCount()
        if (count > 0) {
            binding.tvCartBadge.visibility = View.VISIBLE
            binding.tvCartBadge.text = if (count > 99) "99+" else count.toString()
        } else {
            binding.tvCartBadge.visibility = View.GONE
        }
    }

    private fun loadProducts() {
        setLoading(true)
        lifecycleScope.launch {
            val products = productRepository.getProductsByCategory(currentCategory)
            productAdapter.updateData(products)
            binding.tvEmptyState.visibility = if (products.isEmpty()) View.VISIBLE else View.GONE
            setLoading(false)
        }
    }

    private fun searchProducts(query: String) {
        setLoading(true)
        lifecycleScope.launch {
            val all = productRepository.searchProducts(query)
            val filtered = if (currentCategory == "semua") all
                           else all.filter { it.category == currentCategory }
            productAdapter.updateData(filtered)
            binding.tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
            setLoading(false)
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeResources(
            R.color.primary,
            android.R.color.holo_green_light,
            android.R.color.holo_orange_light
        )
        binding.swipeRefresh.setOnRefreshListener {
            // Reset pencarian & kategori saat refresh manual
            val query = binding.etSearch.text.toString().trim()
            if (query.isNotEmpty()) searchProducts(query) else loadProducts()
        }
    }

    private fun setLoading(loading: Boolean) {
        // Kalau sedang swipe-refresh, jangan tampilkan spinner ganda
        if (!binding.swipeRefresh.isRefreshing) {
            binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }
        if (!loading) {
            binding.swipeRefresh.isRefreshing = false
        }
    }

    // ──── Lacak Kiriman: cari pesanan aktif terbaru, langsung buka tracking ────

    private fun openLatestActiveOrder() {
        // Buka MyOrdersActivity dengan mode "lacak" → tampilkan semua pesanan aktif,
        // tanpa filter tab navbar (cukup list pesanan yg masih pending/processing/shipping)
        startActivity(
            Intent(this, MyOrdersActivity::class.java)
                .putExtra("mode", "lacak")
        )
    }
}
