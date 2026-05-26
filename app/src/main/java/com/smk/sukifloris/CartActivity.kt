package com.smk.sukifloris

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.smk.sukifloris.adapter.CartAdapter
import com.smk.sukifloris.databinding.ActivityCartBinding
import com.smk.sukifloris.model.CartItem
import com.smk.sukifloris.model.CartManager
import java.text.NumberFormat
import java.util.Locale

class CartActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCartBinding
    private lateinit var cartAdapter: CartAdapter

    private val cartListener: () -> Unit = { updateUI() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        setupRecyclerView()
        CartManager.addListener(cartListener)
        updateUI()

        binding.btnCheckout.setOnClickListener {
            if (CartManager.getItems().isEmpty()) {
                Toast.makeText(this, "Keranjang Anda masih kosong", Toast.LENGTH_SHORT).show()
            } else {
                startActivity(Intent(this, CheckoutActivity::class.java))
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        CartManager.removeListener(cartListener)
    }

    private fun setupRecyclerView() {
        cartAdapter = CartAdapter(
            onIncrement = { item ->
                CartManager.incrementItem(item)
            },
            onDecrement = { item ->
                CartManager.decrementItem(item)
            },
            onRemove = { item ->
                CartManager.removeItem(item)
                Toast.makeText(this, "${item.name} dihapus dari keranjang", Toast.LENGTH_SHORT).show()
            }
        )
        binding.rvCart.apply {
            layoutManager = LinearLayoutManager(this@CartActivity)
            adapter = cartAdapter
        }
    }

    private fun updateUI() {
        val items = CartManager.getItems()
        cartAdapter.submitList(items.toList())

        if (items.isEmpty()) {
            binding.tvEmptyCart.visibility = View.VISIBLE
            binding.layoutCartContent.visibility = View.GONE
        } else {
            binding.tvEmptyCart.visibility = View.GONE
            binding.layoutCartContent.visibility = View.VISIBLE
            binding.tvTotal.text = formatPrice(CartManager.getTotalPrice())
        }
    }

    private fun formatPrice(price: Long): String {
        val format = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        return format.format(price).replace(",00", "")
    }
}
