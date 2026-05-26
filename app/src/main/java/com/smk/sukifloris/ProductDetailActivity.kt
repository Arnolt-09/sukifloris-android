package com.smk.sukifloris

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.smk.sukifloris.databinding.ActivityProductDetailBinding
import com.smk.sukifloris.model.CartManager
import com.smk.sukifloris.model.Product
import com.smk.sukifloris.network.RetrofitClient
import com.smk.sukifloris.network.model.SimpleResponse
import com.smk.sukifloris.util.AdminUtils
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.util.Locale

class ProductDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductDetailBinding
    private var currentProduct: Product? = null

    private val editLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            // Produk diupdate → kembali ke Home agar list refresh
            setResult(RESULT_OK)
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val name        = intent.getStringExtra("product_name")        ?: "Produk"
        val price       = intent.getLongExtra("product_price", 0)
        val description = intent.getStringExtra("product_description") ?: ""
        val imageUrl    = intent.getStringExtra("product_image")        ?: ""
        val category    = intent.getStringExtra("product_category")    ?: ""
        val productId   = intent.getStringExtra("product_id")          ?: ""
        val stock       = intent.getIntExtra("product_stock", 0)

        currentProduct = Product(
            id = productId, name = name, price = price,
            description = description, imageUrl = imageUrl,
            category = category, stock = stock
        )

        setupUI(name, price, description, imageUrl, category, stock)
        setupButtons()
        setupAdminButtons(productId, name, price, description, imageUrl, category, stock)
    }

    private fun setupUI(name: String, price: Long, description: String,
                        imageUrl: String, category: String, stock: Int) {
        binding.tvProductName.text        = name
        binding.tvProductPrice.text       = formatPrice(price)
        binding.tvProductDescription.text = description.ifEmpty { "Tidak ada deskripsi untuk produk ini." }
        binding.tvCategory.text           = getCategoryLabel(category)

        when {
            stock > 20     -> { binding.tvStock.text = "Tersedia ($stock)";    binding.tvStock.setTextColor(getColor(R.color.success)) }
            stock in 1..20 -> { binding.tvStock.text = "Hampir habis ($stock)"; binding.tvStock.setTextColor(getColor(R.color.warning)) }
            else           -> { binding.tvStock.text = "Habis";                binding.tvStock.setTextColor(getColor(R.color.error)) }
        }

        if (imageUrl.isNotEmpty()) {
            Glide.with(this).load(imageUrl)
                .placeholder(R.drawable.ic_plant_placeholder)
                .error(R.drawable.ic_plant_placeholder)
                .centerCrop().into(binding.ivProduct)
        } else {
            binding.ivProduct.setImageResource(R.drawable.ic_plant_placeholder)
        }

        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val outOfStock = stock == 0
        binding.btnAddToCart.isEnabled = !outOfStock
        binding.btnBuyNow.isEnabled    = !outOfStock
        if (outOfStock) { binding.btnAddToCart.alpha = 0.5f; binding.btnBuyNow.alpha = 0.5f }
    }

    private fun setupButtons() {
        binding.btnAddToCart.setOnClickListener {
            val product = currentProduct ?: return@setOnClickListener
            CartManager.addItem(product)
            Toast.makeText(this, "${product.name} ditambahkan ke keranjang 🛒", Toast.LENGTH_SHORT).show()
        }
        binding.btnBuyNow.setOnClickListener {
            if (FirebaseAuth.getInstance().currentUser == null) {
                Toast.makeText(this, "Silakan login terlebih dahulu", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, LoginActivity::class.java))
                return@setOnClickListener
            }
            val product = currentProduct ?: return@setOnClickListener
            CartManager.addItem(product)
            startActivity(Intent(this, CartActivity::class.java))
        }
    }

    private fun setupAdminButtons(productId: String, name: String, price: Long,
                                   description: String, imageUrl: String,
                                   category: String, stock: Int) {
        if (!AdminUtils.isAdmin()) {
            binding.layoutAdminActions.visibility = View.GONE
            return
        }

        binding.layoutAdminActions.visibility = View.VISIBLE

        // Tombol Edit
        binding.btnEditProduct.setOnClickListener {
            val intent = Intent(this, AdminProductActivity::class.java).apply {
                putExtra("product_id",          productId.toIntOrNull() ?: 0)
                putExtra("product_name",        name)
                putExtra("product_price",       price)
                putExtra("product_description", description)
                putExtra("product_image",       imageUrl)
                putExtra("product_category",    category)
                putExtra("product_stock",       stock)
            }
            editLauncher.launch(intent)
        }

        // Tombol Hapus
        binding.btnDeleteProduct.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Hapus Produk")
                .setMessage("Yakin ingin menghapus \"$name\"?")
                .setPositiveButton("Hapus") { _, _ -> deleteProduct(productId) }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    private fun deleteProduct(productId: String) {
        val id = productId.toIntOrNull() ?: return
        RetrofitClient.instance.deleteProduct(id).enqueue(object : Callback<SimpleResponse> {
            override fun onResponse(call: Call<SimpleResponse>, response: Response<SimpleResponse>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    Toast.makeText(this@ProductDetailActivity, "Produk berhasil dihapus 🗑️", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK)
                    finish()
                } else {
                    Toast.makeText(this@ProductDetailActivity, "Gagal menghapus produk", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<SimpleResponse>, t: Throwable) {
                Toast.makeText(this@ProductDetailActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun formatPrice(price: Long): String =
        NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(price).replace(",00", "")

    private fun getCategoryLabel(category: String): String = when (category) {
        "bunga"         -> "🌸 Bunga"
        "alat_berkebun" -> "🌿 Alat Berkebun"
        "pupuk"         -> "🌱 Pupuk"
        "bibit"         -> "🌾 Bibit"
        else            -> category.replaceFirstChar { it.uppercase() }
    }
}
