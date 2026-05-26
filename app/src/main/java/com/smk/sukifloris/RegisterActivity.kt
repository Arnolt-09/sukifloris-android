package com.smk.sukifloris

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.smk.sukifloris.databinding.ActivityRegisterBinding

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        binding.btnRegister.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val confirm = binding.etConfirmPassword.text.toString().trim()
            if (validate(name, email, password, confirm)) registerUser(name, email, password)
        }

        binding.tvLogin.setOnClickListener { finish() }
    }

    private fun validate(name: String, email: String, password: String, confirm: String): Boolean {
        binding.tilName.error = null
        binding.tilEmail.error = null
        binding.tilPassword.error = null
        binding.tilConfirmPassword.error = null

        if (name.isEmpty()) { binding.tilName.error = "Nama tidak boleh kosong"; return false }
        if (email.isEmpty()) { binding.tilEmail.error = "Email tidak boleh kosong"; return false }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Format email tidak valid"; return false
        }
        if (password.length < 6) { binding.tilPassword.error = "Password minimal 6 karakter"; return false }
        if (password != confirm) { binding.tilConfirmPassword.error = "Password tidak cocok"; return false }
        return true
    }

    private fun registerUser(name: String, email: String, password: String) {
        setLoading(true)
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val user = result.user ?: return@addOnSuccessListener
                val userData = hashMapOf(
                    "uid" to user.uid,
                    "name" to name,
                    "email" to email,
                    "photoUrl" to "",
                    "createdAt" to System.currentTimeMillis()
                )
                db.collection("users").document(user.uid).set(userData)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Akun berhasil dibuat! Selamat datang, $name!", Toast.LENGTH_LONG).show()
                        startActivity(Intent(this, HomeActivity::class.java))
                        finishAffinity()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Akun dibuat, tetapi gagal menyimpan data.", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this, HomeActivity::class.java))
                        finishAffinity()
                    }
            }
            .addOnFailureListener { e ->
                val msg = when {
                    e.message?.contains("email address is already in use") == true -> "Email sudah terdaftar"
                    else -> "Registrasi gagal: ${e.message}"
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                setLoading(false)
            }
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnRegister.isEnabled = !loading
    }
}
