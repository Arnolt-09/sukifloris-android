package com.smk.sukifloris

import android.animation.ValueAnimator
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.BounceInterpolator
import android.view.animation.DecelerateInterpolator
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.smk.sukifloris.databinding.ActivityTrackOrderBinding
import com.smk.sukifloris.model.OrderStatusHelper
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TrackOrderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTrackOrderBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private var orderId       = ""
    private var paidAt        = 0L
    private var currentStatus = "pending"

    private val refreshHandler = Handler(Looper.getMainLooper())

    private val reviewLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) checkReviewStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTrackOrderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db      = FirebaseFirestore.getInstance()
        auth    = FirebaseAuth.getInstance()
        orderId = intent.getStringExtra("order_id") ?: ""

        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }
        binding.btnReview.setOnClickListener {
            reviewLauncher.launch(
                Intent(this, ReviewActivity::class.java)
                    .putExtra("order_id", orderId)
            )
        }

        if (orderId.isNotEmpty()) {
            binding.tvOrderId.text = "#$orderId"
            loadOrder()
        }
    }

    // ──────────────────────────── Load Data ──────────────────────────────────

    private fun loadOrder() {
        db.collection("orders").document(orderId).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) { renderStatus("pending"); return@addOnSuccessListener }

                paidAt = doc.getLong("paidAt") ?: 0L

                // Status dihitung otomatis dari paidAt jika tersedia,
                // fallback ke field "status" di Firestore
                val storedStatus = doc.getString("status") ?: "pending"
                currentStatus = if (paidAt > 0L) OrderStatusHelper.calculate(paidAt)
                                else storedStatus

                // Sync Firestore jika status sudah naik
                if (paidAt > 0L && currentStatus != storedStatus) {
                    db.collection("orders").document(orderId)
                        .update("status", currentStatus)
                }

                // Info pesanan
                val name    = doc.getString("customerName") ?: "—"
                val address = doc.getString("address")      ?: "—"
                val city    = doc.getString("city")         ?: ""
                val postal  = doc.getString("postalCode")   ?: ""
                val payment = doc.getString("paymentMethod") ?: "—"
                val total   = doc.getLong("totalAmount")    ?: 0L
                val created = doc.getLong("createdAt")      ?: 0L

                binding.tvCustomerName.text = name
                binding.tvAddress.text = buildString {
                    append(address)
                    if (city.isNotEmpty())   append(", $city")
                    if (postal.isNotEmpty()) append(" $postal")
                }
                binding.tvPayment.text = payment
                binding.tvTotal.text   = formatPrice(total)
                binding.tvEta.text     = estimateDelivery(created, currentStatus)

                renderStatus(currentStatus, animate = true)

                if (currentStatus == "delivered") checkReviewStatus()

                // Mulai auto-refresh jika pesanan masih dalam proses
                if (OrderStatusHelper.needsRefresh(paidAt)) startAutoRefresh()
            }
            .addOnFailureListener { renderStatus("pending", animate = true) }
    }

    // ──────────────────────── Auto-refresh tiap 5 detik ──────────────────────

    private fun startAutoRefresh() {
        val runnable = object : Runnable {
            override fun run() {
                if (isDestroyed || paidAt == 0L) return

                val newStatus   = OrderStatusHelper.calculate(paidAt)
                val msToNext    = OrderStatusHelper.millisToNextStatus(paidAt)

                // Update countdown label
                updateCountdownLabel(newStatus, msToNext)

                // Status naik → update UI + Firestore
                if (newStatus != currentStatus) {
                    currentStatus = newStatus
                    db.collection("orders").document(orderId)
                        .update("status", newStatus)
                    renderStatus(newStatus, animate = true)
                }

                // Lanjut refresh sampai delivered
                if (newStatus != "delivered") {
                    refreshHandler.postDelayed(this, 5_000)
                } else {
                    binding.tvCountdown.visibility = View.GONE
                    checkReviewStatus()
                }
            }
        }
        refreshHandler.post(runnable)
    }

    private fun updateCountdownLabel(status: String, msLeft: Long) {
        if (status == "delivered" || msLeft <= 0L) {
            binding.tvCountdown.visibility = View.GONE
            return
        }
        val label = when (status) {
            "pending"    -> "📦 Akan mulai dikemas dalam"
            "processing" -> "🚚 Akan dikirim dalam"
            "shipping"   -> "🏠 Estimasi tiba dalam"
            else         -> "⏱ Update dalam"
        }
        binding.tvCountdown.text       = "$label ${OrderStatusHelper.formatCountdown(msLeft)}"
        binding.tvCountdown.visibility = View.VISIBLE
    }

    // ──────────────────────── Render UI ──────────────────────────────────────

    private fun renderStatus(status: String, animate: Boolean = false) {
        updateStatusChip(status)
        updateRouteDescription(status)
        updateStepper(status)

        binding.flRoad.post {
            animateTruck(stepToPercent(statusToStep(status)), animate)
        }
    }

    // ──────────────────────── Truck Animation ────────────────────────────────

    private fun animateTruck(positionPercent: Float, animate: Boolean) {
        val storeLeft        = binding.flStore.left.toFloat()
        val storeRight       = binding.flStore.right.toFloat()
        val houseLeft        = binding.flHouse.left.toFloat()
        val truckWidth       = binding.flTruck.width.toFloat()
        val truckInitialLeft = binding.flTruck.left.toFloat()

        val trackStart = storeRight
        val trackEnd   = houseLeft - truckWidth

        val targetLeft       = trackStart + (trackEnd - trackStart) * positionPercent
        val targetTranslateX = targetLeft - truckInitialLeft
        val progressTarget   = (targetLeft + truckWidth / 2f).toInt()

        val duration = if (animate) 900L else 0L

        binding.flTruck.animate()
            .translationX(targetTranslateX)
            .setDuration(duration)
            .setInterpolator(DecelerateInterpolator())
            .withEndAction {
                if (positionPercent >= 1f) {
                    // Delivered → spin
                    binding.flTruck.animate().rotation(360f).setDuration(600)
                        .withEndAction { binding.flTruck.rotation = 0f }.start()
                } else if (animate) {
                    // Bounce setelah tiba
                    binding.flTruck.animate().translationY(-10f).setDuration(200)
                        .withEndAction {
                            binding.flTruck.animate().translationY(0f).setDuration(300)
                                .setInterpolator(BounceInterpolator()).start()
                        }.start()
                }
            }.start()

        // Progress fill line
        val currentWidth = binding.vProgress.layoutParams.width
        ValueAnimator.ofInt(currentWidth, progressTarget).apply {
            this.duration = duration
            interpolator  = DecelerateInterpolator()
            addUpdateListener {
                binding.vProgress.layoutParams.width = it.animatedValue as Int
                binding.vProgress.requestLayout()
            }
            start()
        }
    }

    // ──────────────────────── Stepper ────────────────────────────────────────

    private fun updateStepper(status: String) {
        val currentStep = statusToStep(status)

        val frames  = listOf(binding.flStep0, binding.flStep1, binding.flStep2, binding.flStep3)
        val texts   = listOf(binding.tvStep0, binding.tvStep1, binding.tvStep2, binding.tvStep3)
        val titles  = listOf(binding.tvStepTitle0, binding.tvStepTitle1, binding.tvStepTitle2, binding.tvStepTitle3)
        val descs   = listOf(binding.tvStepDesc0, binding.tvStepDesc1, binding.tvStepDesc2, binding.tvStepDesc3)
        val lines   = listOf(binding.vLine0, binding.vLine1, binding.vLine2)

        for (i in 0..3) {
            when {
                i < currentStep -> {
                    frames[i].background = getDrawable(R.drawable.bg_circle_primary)
                    texts[i].text = "✓"; texts[i].textSize = 16f
                    texts[i].setTextColor(getColor(R.color.white))
                    titles[i].setTextColor(getColor(R.color.primary))
                    descs[i].setTextColor(getColor(R.color.text_secondary))
                    if (i < 3) lines[i].setBackgroundColor(getColor(R.color.primary))
                }
                i == currentStep -> {
                    frames[i].background = getDrawable(R.drawable.bg_circle_accent)
                    texts[i].text = (i + 1).toString(); texts[i].textSize = 14f
                    texts[i].setTextColor(getColor(R.color.white))
                    titles[i].setTextColor(getColor(R.color.accent))
                    descs[i].setTextColor(getColor(R.color.text_secondary))
                    if (i < 3) lines[i].setBackgroundColor(getColor(R.color.divider))
                    pulseStep(frames[i])
                }
                else -> {
                    frames[i].background = getDrawable(R.drawable.bg_circle_gray)
                    texts[i].text = (i + 1).toString(); texts[i].textSize = 14f
                    texts[i].setTextColor(getColor(R.color.text_hint))
                    titles[i].setTextColor(getColor(R.color.text_hint))
                    descs[i].setTextColor(getColor(R.color.text_hint))
                    if (i < 3) lines[i].setBackgroundColor(getColor(R.color.divider))
                }
            }
        }
    }

    private fun pulseStep(view: View) {
        view.animate().scaleX(1.15f).scaleY(1.15f).setDuration(500)
            .withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(500)
                    .withEndAction {
                        if (!isDestroyed) {
                            refreshHandler.postDelayed({ pulseStep(view) }, 1500)
                        }
                    }.start()
            }.start()
    }

    // ──────────────────────── Label helpers ──────────────────────────────────

    private fun updateStatusChip(status: String) {
        binding.tvStatusChip.text = when (status) {
            "pending"    -> "⏳ Menunggu"
            "processing" -> "📦 Dikemas"
            "shipping"   -> "🚚 Dikirim"
            "delivered"  -> "✅ Terkirim"
            "cancelled"  -> "❌ Dibatalkan"
            else         -> "⏳ Menunggu"
        }
    }

    private fun updateRouteDescription(status: String) {
        binding.tvRouteDesc.text = when (status) {
            "pending"    -> "Pesananmu sudah masuk, menunggu konfirmasi toko 🏪"
            "processing" -> "Toko sedang mengemas produkmu dengan penuh cinta 💚"
            "shipping"   -> "Paketmu sedang melaju menuju rumahmu 🚚💨"
            "delivered"  -> "Paket sudah sampai! Selamat menikmati 🌸🎉"
            "cancelled"  -> "Pesanan ini telah dibatalkan"
            else         -> "Memuat status pengiriman..."
        }
    }

    // ──────────────────────── Mapping ────────────────────────────────────────

    private fun statusToStep(status: String) = when (status) {
        "pending"    -> 0
        "processing" -> 1
        "shipping"   -> 2
        "delivered"  -> 3
        else         -> 0
    }

    private fun stepToPercent(step: Int) = when (step) {
        0 -> 0.0f; 1 -> 0.35f; 2 -> 0.68f; 3 -> 1.0f; else -> 0.0f
    }

    private fun estimateDelivery(createdAt: Long, status: String): String {
        if (status == "delivered") return "Sudah tiba ✅"
        if (createdAt == 0L)       return "2 – 4 hari kerja"
        val day = 86_400_000L
        val fmt = SimpleDateFormat("d MMM", Locale("id", "ID"))
        return "${fmt.format(Date(createdAt + 2 * day))} – ${fmt.format(Date(createdAt + 4 * day))}"
    }

    private fun formatPrice(price: Long): String {
        val fmt = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        return fmt.format(price).replace(",00", "")
    }

    // ──────────────────────── Review ─────────────────────────────────────────

    private fun checkReviewStatus() {
        db.collection("reviews").document(orderId).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    binding.btnReview.text = "✅  Sudah Diulas"
                    binding.btnReview.alpha = 0.65f
                    binding.btnReview.isEnabled = false
                } else {
                    binding.btnReview.text = "⭐  Beri Ulasan"
                    binding.btnReview.alpha = 1f
                    binding.btnReview.isEnabled = true
                }
                binding.btnReview.visibility = View.VISIBLE
            }
    }

    // ──────────────────────── Lifecycle ──────────────────────────────────────

    override fun onDestroy() {
        super.onDestroy()
        refreshHandler.removeCallbacksAndMessages(null)
    }
}
