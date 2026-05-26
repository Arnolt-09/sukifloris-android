package com.smk.sukifloris

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.firebase.auth.FirebaseAuth
import com.smk.sukifloris.databinding.ActivitySplashBinding

class SplashActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySplashBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        // HARUS dipanggil SEBELUM super.onCreate() agar sistem splash screen
        // langsung digantikan dengan tampilan sukifloris (hijau + logo tanaman)
        installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        animateViews()

        Handler(Looper.getMainLooper()).postDelayed({
            navigateToNext()
        }, 2200)
    }

    private fun animateViews() {
        binding.ivLogo.alpha = 0f
        binding.tvAppName.alpha = 0f
        binding.tvTagline.alpha = 0f

        binding.ivLogo.scaleX = 0.5f
        binding.ivLogo.scaleY = 0.5f

        binding.ivLogo.animate()
            .alpha(1f).scaleX(1f).scaleY(1f)
            .setDuration(700)
            .start()

        binding.tvAppName.animate()
            .alpha(1f)
            .setStartDelay(400)
            .setDuration(700)
            .start()

        binding.tvTagline.animate()
            .alpha(1f)
            .setStartDelay(700)
            .setDuration(700)
            .start()
    }

    private fun navigateToNext() {
        val destination = if (auth.currentUser != null) {
            Intent(this, HomeActivity::class.java)
        } else {
            Intent(this, LoginActivity::class.java)
        }
        startActivity(destination)
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }
}
