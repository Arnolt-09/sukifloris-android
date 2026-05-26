package com.smk.sukifloris

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore
import com.smk.sukifloris.databinding.ActivityQrisPaymentBinding
import java.text.NumberFormat
import java.util.Locale

class QrisPaymentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQrisPaymentBinding
    private lateinit var db: FirebaseFirestore

    private var orderId = ""
    private var totalAmount = 0L

    // Countdown timer (30 menit = 1800 detik)
    private val timerHandler = Handler(Looper.getMainLooper())
    private var timeLeftSeconds = 30 * 60

    // Handler untuk auto-refresh (mode simulasi: tidak dipakai aktif)
    private val autoRefreshHandler = Handler(Looper.getMainLooper())

    // Flag agar onPaymentSuccess tidak dipanggil dua kali
    private var isPaid = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQrisPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        orderId     = intent.getStringExtra("order_id")     ?: ""
        totalAmount = intent.getLongExtra("total_amount", 0L)

        binding.toolbar.setNavigationOnClickListener { showCancelDialog() }

        setupStaticUI()
        loadQrCode()
        startFirestoreListener()
        startCountdownTimer()
        startAutoRefresh()

        binding.btnCheck.setOnClickListener  { checkPaymentManually() }
        binding.btnCancel.setOnClickListener { showCancelDialog() }
    }

    // ───────────────────────────── UI Setup ─────────────────────────────

    private fun setupStaticUI() {
        binding.tvOrderId.text = orderId
        binding.tvAmount.text  = formatPrice(totalAmount)
    }

    /**
     * QR code di-generate menggunakan qrserver.com API (gratis, no key).
     * Data encode: "SUKIFLORIS\nOrder: SKF-XXXX\nRp 100.000"
     */
    private fun loadQrCode() {
        val qrData    = "SUKIFLORIS QRIS\nOrder: $orderId\nTotal: ${formatPrice(totalAmount)}"
        val encoded   = Uri.encode(qrData)
        val qrUrl     = "https://api.qrserver.com/v1/create-qr-code/" +
                        "?size=260x260&data=$encoded&color=1B5E20&bgcolor=FFFFFF&margin=2"

        Glide.with(this)
            .load(qrUrl)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_delete)
            .listener(object : com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable> {
                override fun onLoadFailed(
                    e: com.bumptech.glide.load.engine.GlideException?,
                    model: Any?, target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                    isFirstResource: Boolean
                ): Boolean {
                    binding.pbQrLoading.visibility = View.GONE
                    return false
                }
                override fun onResourceReady(
                    resource: android.graphics.drawable.Drawable,
                    model: Any, target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                    dataSource: com.bumptech.glide.load.DataSource, isFirstResource: Boolean
                ): Boolean {
                    binding.pbQrLoading.visibility = View.GONE
                    return false
                }
            })
            .into(binding.ivQrCode)
    }

    // ─────────── Listener Firestore (tidak aktif, mode simulasi) ──────────
    // Untuk sementara pembayaran disimulasikan — cukup tap "Cek Status"
    // setelah scan QRIS di GoPay / OVO / Dana / dll.
    private fun startFirestoreListener() { /* mode simulasi: tidak perlu listener */ }
    private fun startAutoRefresh()       { /* mode simulasi: tidak perlu polling  */ }

    // ────────────────────── Manual Check → langsung SUKSES ───────────────

    /**
     * Simulasi: setelah user scan QRIS dan tap tombol ini,
     * tampilkan loading sebentar lalu langsung anggap pembayaran berhasil.
     */
    private fun checkPaymentManually() {
        if (isPaid) return
        setCheckingState(true)

        // Simulasi delay "mengecek ke server" selama 2 detik
        Handler(Looper.getMainLooper()).postDelayed({
            if (!isPaid) {
                setCheckingState(false)
                onPaymentSuccess()
            }
        }, 2000)
    }

    // ────────────────────── Countdown Timer ──────────────────────────────

    private fun startCountdownTimer() {
        val timerRunnable = object : Runnable {
            override fun run() {
                if (isPaid) return
                if (timeLeftSeconds <= 0) {
                    binding.tvTimer.text = "⏰ Waktu pembayaran habis"
                    binding.tvTimer.setTextColor(getColor(R.color.error))
                    binding.tvStatus.text = "Waktu habis — pesanan akan dibatalkan"
                    binding.btnCheck.isEnabled = false
                    return
                }
                val minutes = timeLeftSeconds / 60
                val seconds = timeLeftSeconds % 60
                binding.tvTimer.text = "Berlaku: %02d:%02d".format(minutes, seconds)

                // Warnai merah saat < 5 menit
                if (timeLeftSeconds <= 300) {
                    binding.tvTimer.setTextColor(getColor(R.color.error))
                }
                timeLeftSeconds--
                timerHandler.postDelayed(this, 1000)
            }
        }
        timerHandler.post(timerRunnable)
    }

    // ────────────────────── Payment Success ──────────────────────────────

    private fun onPaymentSuccess() {
        if (isPaid) return
        isPaid = true

        // Hentikan semua background tasks
        timerHandler.removeCallbacksAndMessages(null)
        autoRefreshHandler.removeCallbacksAndMessages(null)

        // Update UI status
        binding.tvStatus.text = "✅  Pembayaran berhasil diterima!"
        binding.pbStatus.visibility = View.GONE
        binding.cardStatus.setCardBackgroundColor(getColor(R.color.primary_container))

        // Update Firestore: paymentStatus=paid, status=pending, paidAt=now
        // paidAt dipakai oleh TrackOrderActivity untuk auto-progress status tiap 1 menit
        db.collection("orders").document(orderId)
            .update(mapOf(
                "paymentStatus" to "paid",
                "status"        to "pending",
                "paidAt"        to System.currentTimeMillis()
            ))

        // Sedikit delay agar user bisa lihat status berhasil
        Handler(Looper.getMainLooper()).postDelayed({
            val intent = Intent(this, OrderSuccessActivity::class.java).apply {
                putExtra("order_id",       orderId)
                putExtra("payment_method", "E-Wallet / QRIS ✅")
                putExtra("total_amount",   totalAmount)
                putExtra("is_transfer",    false)
            }
            startActivity(intent)
            finishAffinity()
        }, 1200)
    }

    // ────────────────────── Cancel Dialog ────────────────────────────────

    private fun showCancelDialog() {
        AlertDialog.Builder(this)
            .setTitle("Batalkan Pembayaran?")
            .setMessage("Pesanan ini akan dibatalkan.\nApakah kamu yakin ingin kembali?")
            .setPositiveButton("Ya, Batalkan") { _, _ -> cancelOrder() }
            .setNegativeButton("Kembali ke QR", null)
            .show()
    }

    private fun cancelOrder() {
        db.collection("orders").document(orderId)
            .update(mapOf("status" to "cancelled", "paymentStatus" to "cancelled"))
            .addOnCompleteListener {
                startActivity(Intent(this, HomeActivity::class.java))
                finishAffinity()
            }
    }

    // ────────────────────── Helpers ──────────────────────────────────────

    private fun setCheckingState(isChecking: Boolean) {
        binding.btnCheck.isEnabled  = !isChecking
        binding.pbStatus.visibility = View.VISIBLE // selalu tampil saat status masih pending
        binding.tvStatus.text       = if (isChecking) "Memeriksa status pembayaran..." else "Menunggu pembayaran..."
        binding.btnCheck.text       = if (isChecking) "Memeriksa..." else "🔄  Cek Status Pembayaran"
    }

    private fun showToast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

    private fun formatPrice(price: Long): String {
        val fmt = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        return fmt.format(price).replace(",00", "")
    }

    // ────────────────────── Lifecycle ────────────────────────────────────

    @Deprecated("Use onBackPressedDispatcher")
    override fun onBackPressed() {
        showCancelDialog()
    }

    override fun onDestroy() {
        super.onDestroy()
        timerHandler.removeCallbacksAndMessages(null)
        autoRefreshHandler.removeCallbacksAndMessages(null)
    }
}
