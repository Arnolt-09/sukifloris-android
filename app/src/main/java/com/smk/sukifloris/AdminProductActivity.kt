package com.smk.sukifloris

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.smk.sukifloris.databinding.ActivityAdminProductBinding
import com.smk.sukifloris.network.RetrofitClient
import com.smk.sukifloris.network.model.ProductRequest
import com.smk.sukifloris.network.model.ProductSingleResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AdminProductActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminProductBinding

    // Jika edit mode: productId > 0
    private var productId = 0

    private val categories = listOf("bunga", "pupuk", "bibit", "alat_berkebun")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        productId = intent.getIntExtra("product_id", 0)
        val isEdit = productId > 0

        binding.toolbar.title = if (isEdit) "✏️ Edit Produk" else "➕ Tambah Produk"
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnSave.text = if (isEdit) "Simpan Perubahan" else "Tambah Produk"

        // Setup spinner kategori
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, categories.map { it.replace("_", " ").replaceFirstChar { c -> c.uppercase() } })
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerCategory.adapter = adapter

        // Jika edit, isi form dengan data lama
        if (isEdit) prefillForm()

        // Preview gambar saat URL diketik
        binding.btnPreviewImage.setOnClickListener { previewImage() }

        // Simpan
        binding.btnSave.setOnClickListener { saveProduct() }
    }

    private fun prefillForm() {
        binding.etName.setText(intent.getStringExtra("product_name") ?: "")
        binding.etPrice.setText(intent.getLongExtra("product_price", 0).toString())
        binding.etStock.setText(intent.getIntExtra("product_stock", 0).toString())
        binding.etDescription.setText(intent.getStringExtra("product_description") ?: "")
        binding.etImageUrl.setText(intent.getStringExtra("product_image") ?: "")

        val cat = intent.getStringExtra("product_category") ?: "bunga"
        val idx = categories.indexOf(cat).coerceAtLeast(0)
        binding.spinnerCategory.setSelection(idx)

        previewImage()
    }

    private fun previewImage() {
        val url = binding.etImageUrl.text.toString().trim()
        if (url.isNotEmpty()) {
            Glide.with(this).load(url)
                .placeholder(R.drawable.ic_plant_placeholder)
                .error(R.drawable.ic_plant_placeholder)
                .centerCrop()
                .into(binding.ivPreview)
            binding.ivPreview.visibility = View.VISIBLE
        }
    }

    private fun saveProduct() {
        val name  = binding.etName.text.toString().trim()
        val price = binding.etPrice.text.toString().trim().toLongOrNull()
        val stock = binding.etStock.text.toString().trim().toIntOrNull()
        val desc  = binding.etDescription.text.toString().trim()
        val imgUrl = binding.etImageUrl.text.toString().trim()
        val catIdx = binding.spinnerCategory.selectedItemPosition
        val category = categories[catIdx]

        // Validasi
        if (name.isEmpty())  { binding.etName.error  = "Nama wajib diisi"; return }
        if (price == null)   { binding.etPrice.error = "Harga tidak valid"; return }
        if (stock == null)   { binding.etStock.error = "Stok tidak valid";  return }

        val body = ProductRequest(name = name, price = price, stock = stock,
            category = category, description = desc, imageUrl = imgUrl)

        setLoading(true)

        val call = if (productId > 0)
            RetrofitClient.instance.updateProduct(productId, body)
        else
            RetrofitClient.instance.createProduct(body)

        call.enqueue(object : Callback<ProductSingleResponse> {
            override fun onResponse(call: Call<ProductSingleResponse>, response: Response<ProductSingleResponse>) {
                setLoading(false)
                if (response.isSuccessful && response.body()?.success == true) {
                    val msg = if (productId > 0) "Produk berhasil diupdate! ✅" else "Produk berhasil ditambahkan! ✅"
                    Toast.makeText(this@AdminProductActivity, msg, Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK)
                    finish()
                } else {
                    // Coba baca pesan error dari body atau errorBody
                    val errMsg = try {
                        val errJson = response.errorBody()?.string() ?: ""
                        if (errJson.contains("message")) {
                            org.json.JSONObject(errJson).optString("message", "HTTP ${response.code()}")
                        } else {
                            response.body()?.message?.takeIf { it.isNotEmpty() }
                                ?: "HTTP ${response.code()}: ${response.message()}"
                        }
                    } catch (e: Exception) {
                        "HTTP ${response.code()}: ${response.message()}"
                    }
                    Toast.makeText(this@AdminProductActivity, "Gagal: $errMsg", Toast.LENGTH_LONG).show()
                }
            }
            override fun onFailure(call: Call<ProductSingleResponse>, t: Throwable) {
                setLoading(false)
                Toast.makeText(this@AdminProductActivity, "Error koneksi: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSave.isEnabled = !loading
    }
}
