package com.smk.sukifloris

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.smk.sukifloris.databinding.ActivityCheckoutBinding
import com.smk.sukifloris.model.CartManager
import com.smk.sukifloris.model.OrderItem
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

class CheckoutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCheckoutBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private var selectedPayment = "bank" // default

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        // Pre-fill name from Firebase user
        auth.currentUser?.let { user ->
            if (!user.displayName.isNullOrEmpty())
                binding.etName.setText(user.displayName)
        }

        setupPaymentSelection()
        populateOrderSummary()

        binding.btnPlaceOrder.setOnClickListener { validateAndOrder() }
    }

    private fun setupPaymentSelection() {
        selectPayment("bank")

        binding.cardBank.setOnClickListener    { selectPayment("bank") }
        binding.cardEwallet.setOnClickListener { selectPayment("ewallet") }
        binding.cardCod.setOnClickListener     { selectPayment("cod") }
    }

    private fun selectPayment(method: String) {
        selectedPayment = method

        // Reset semua
        binding.cardBank.background    = getDrawable(R.drawable.bg_payment_normal)
        binding.cardEwallet.background = getDrawable(R.drawable.bg_payment_normal)
        binding.cardCod.background     = getDrawable(R.drawable.bg_payment_normal)

        binding.rbBank.setImageResource(R.drawable.ic_radio_off)
        binding.rbEwallet.setImageResource(R.drawable.ic_radio_off)
        binding.rbCod.setImageResource(R.drawable.ic_radio_off)

        // Aktifkan yang dipilih
        when (method) {
            "bank" -> {
                binding.cardBank.background = getDrawable(R.drawable.bg_payment_selected)
                binding.rbBank.setImageResource(R.drawable.ic_radio_on)
            }
            "ewallet" -> {
                binding.cardEwallet.background = getDrawable(R.drawable.bg_payment_selected)
                binding.rbEwallet.setImageResource(R.drawable.ic_radio_on)
            }
            "cod" -> {
                binding.cardCod.background = getDrawable(R.drawable.bg_payment_selected)
                binding.rbCod.setImageResource(R.drawable.ic_radio_on)
            }
        }
    }

    private fun populateOrderSummary() {
        val items  = CartManager.getItems()
        val layout = binding.layoutOrderItems

        layout.removeAllViews()
        for (item in items) {
            val row = layoutInflater.inflate(R.layout.item_order_row, layout, false)
            row.findViewById<TextView>(R.id.tv_item_name).text  =
                "${item.name} ×${item.quantity}"
            row.findViewById<TextView>(R.id.tv_item_price).text =
                formatPrice(item.totalPrice)
            layout.addView(row)
        }

        val total = CartManager.getTotalPrice()
        binding.tvSubtotal.text = formatPrice(total)
        binding.tvTotal.text    = formatPrice(total)
    }

    private fun validateAndOrder() {
        val name    = binding.etName.text.toString().trim()
        val phone   = binding.etPhone.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()
        val city    = binding.etCity.text.toString().trim()
        val postal  = binding.etPostal.text.toString().trim()

        // Validasi
        if (name.isEmpty())    { binding.tilName.error    = "Nama tidak boleh kosong"; return }
        if (phone.isEmpty())   { binding.tilPhone.error   = "Nomor HP tidak boleh kosong"; return }
        if (phone.length < 10) { binding.tilPhone.error   = "Nomor HP tidak valid"; return }
        if (address.isEmpty()) { binding.tilAddress.error = "Alamat tidak boleh kosong"; return }
        if (city.isEmpty())    { binding.tilCity.error    = "Kota tidak boleh kosong"; return }
        if (postal.isEmpty())  { binding.tilPostal.error  = "Kode pos tidak boleh kosong"; return }

        binding.tilName.error    = null
        binding.tilPhone.error   = null
        binding.tilAddress.error = null
        binding.tilCity.error    = null
        binding.tilPostal.error  = null

        placeOrder(name, phone, address, city, postal)
    }

    private fun placeOrder(name: String, phone: String, address: String, city: String, postal: String) {
        setLoading(true)

        val orderId = "SKF-" + UUID.randomUUID().toString().take(8).uppercase()
        val items   = CartManager.getItems().map {
            OrderItem(it.productId, it.name, it.price, it.quantity, it.imageUrl)
        }
        val total = CartManager.getTotalPrice()

        val paymentLabel = when (selectedPayment) {
            "bank"    -> "Transfer Bank"
            "ewallet" -> "E-Wallet / QRIS"
            "cod"     -> "Bayar di Tempat (COD)"
            else      -> selectedPayment
        }

        val order = hashMapOf(
            "orderId"       to orderId,
            "userId"        to (auth.currentUser?.uid ?: auth.currentUser?.email ?: "guest"),
            "customerName"  to name,
            "phone"         to phone,
            "address"       to address,
            "city"          to city,
            "postalCode"    to postal,
            "paymentMethod" to paymentLabel,
            "totalAmount"   to total,
            "shippingCost"  to 0L,
            "status"        to "pending",
            "paymentStatus" to if (selectedPayment == "ewallet") "pending" else "not_required",
            "createdAt"     to System.currentTimeMillis(),
            "items"         to items.map {
                hashMapOf("productId" to it.productId, "name" to it.name,
                    "price" to it.price, "quantity" to it.quantity)
            }
        )

        db.collection("orders").document(orderId)
            .set(order)
            .addOnSuccessListener {
                CartManager.clear()
                setLoading(false)

                // Jika QRIS/E-Wallet → buka halaman QR untuk konfirmasi pembayaran
                if (selectedPayment == "ewallet") {
                    val intent = Intent(this, QrisPaymentActivity::class.java).apply {
                        putExtra("order_id",     orderId)
                        putExtra("total_amount", total)
                        putExtra("customer_name", name)
                    }
                    startActivity(intent)
                    finish()
                } else {
                    // Transfer Bank / COD → langsung ke halaman sukses
                    val intent = Intent(this, OrderSuccessActivity::class.java).apply {
                        putExtra("order_id",       orderId)
                        putExtra("payment_method", paymentLabel)
                        putExtra("total_amount",   total)
                        putExtra("is_transfer",    selectedPayment == "bank")
                        putExtra("is_cod",         selectedPayment == "cod")
                    }
                    startActivity(intent)
                    finishAffinity()
                }
            }
            .addOnFailureListener { e ->
                setLoading(false)
                Toast.makeText(this, "Gagal membuat pesanan: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility   = if (loading) View.VISIBLE else View.GONE
        binding.btnPlaceOrder.isEnabled  = !loading
        binding.btnPlaceOrder.text       = if (loading) "Memproses…" else "🛍️  Pesan Sekarang"
    }

    private fun formatPrice(price: Long): String {
        val fmt = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        return fmt.format(price).replace(",00", "")
    }
}
