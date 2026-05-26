package com.smk.sukifloris

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.appcompat.app.AppCompatActivity
import com.smk.sukifloris.databinding.ActivityOrderSuccessBinding
import java.text.NumberFormat
import java.util.Locale

class OrderSuccessActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOrderSuccessBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderSuccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val orderId       = intent.getStringExtra("order_id")       ?: "#SKF-??????"
        val paymentMethod = intent.getStringExtra("payment_method") ?: "Transfer Bank"
        val totalAmount   = intent.getLongExtra("total_amount", 0)
        val isTransfer    = intent.getBooleanExtra("is_transfer", false)
        val isCod         = intent.getBooleanExtra("is_cod", false)

        binding.tvOrderId.text       = "#$orderId"
        binding.tvPaymentMethod.text = paymentMethod
        binding.tvTotalAmount.text   = formatPrice(totalAmount)

        when {
            isTransfer -> binding.cardPaymentInfo.visibility = View.VISIBLE
            isCod      -> binding.cardCodInfo.visibility     = View.VISIBLE
        }

        playSuccessAnimation()

        binding.btnHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finishAffinity()
        }

        binding.btnTrack.setOnClickListener {
            startActivity(
                Intent(this, TrackOrderActivity::class.java)
                    .putExtra("order_id", orderId)
            )
        }
    }

    private fun playSuccessAnimation() {
        // Animasi checkmark muncul dengan bounce
        binding.ivSuccess.animate()
            .scaleX(1f).scaleY(1f)
            .setDuration(600)
            .setInterpolator(OvershootInterpolator(2.0f))
            .withEndAction {
                // Fade in teks setelah icon muncul
                binding.tvTitle.animate()
                    .alpha(1f).translationY(0f)
                    .setDuration(400)
                    .start()

                binding.tvSubtitle.animate()
                    .alpha(1f)
                    .setDuration(400)
                    .setStartDelay(100)
                    .start()

                binding.cardOrderInfo.animate()
                    .alpha(1f).translationY(0f)
                    .setDuration(400)
                    .setStartDelay(200)
                    .start()
            }
            .start()

        // Setup initial translate offset for teks
        binding.tvTitle.translationY    = 20f
        binding.cardOrderInfo.translationY = 30f
    }

    override fun onBackPressed() {
        startActivity(Intent(this, HomeActivity::class.java))
        finishAffinity()
    }

    private fun formatPrice(price: Long): String {
        val fmt = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
        return fmt.format(price).replace(",00", "")
    }
}
