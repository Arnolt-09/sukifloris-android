package com.smk.sukifloris

import android.os.Bundle
import android.widget.RatingBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.smk.sukifloris.databinding.ActivityReviewBinding

class ReviewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReviewBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    private var orderId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db   = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        orderId = intent.getStringExtra("order_id") ?: ""
        binding.tvOrderId.text = "#$orderId"

        binding.toolbar.setNavigationOnClickListener { finish() }

        updateRatingLabel(binding.ratingBar.rating.toInt())

        binding.ratingBar.setOnRatingBarChangeListener { _: RatingBar, rating: Float, _: Boolean ->
            updateRatingLabel(rating.toInt())
        }

        binding.btnSubmit.setOnClickListener { submitReview() }
    }

    private fun updateRatingLabel(rating: Int) {
        binding.tvRatingLabel.text = when (rating) {
            1    -> "Sangat Buruk 😞"
            2    -> "Kurang Memuaskan 😕"
            3    -> "Cukup 😐"
            4    -> "Memuaskan 😊"
            else -> "Sangat Puas 😍"
        }
    }

    private fun submitReview() {
        val rating  = binding.ratingBar.rating.toInt()
        val comment = binding.etComment.text.toString().trim()
        val uid     = auth.currentUser?.uid ?: "guest"

        if (orderId.isEmpty()) {
            Toast.makeText(this, "ID pesanan tidak valid", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSubmit.isEnabled = false

        val review = hashMapOf(
            "orderId"   to orderId,
            "userId"    to uid,
            "rating"    to rating,
            "comment"   to comment,
            "createdAt" to System.currentTimeMillis()
        )

        db.collection("reviews").document(orderId)
            .set(review)
            .addOnSuccessListener {
                Toast.makeText(this, "Ulasan berhasil dikirim! Terima kasih 🌸", Toast.LENGTH_SHORT).show()
                setResult(RESULT_OK)
                finish()
            }
            .addOnFailureListener {
                binding.btnSubmit.isEnabled = true
                Toast.makeText(this, "Gagal mengirim ulasan, coba lagi", Toast.LENGTH_SHORT).show()
            }
    }
}
