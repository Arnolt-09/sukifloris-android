package com.smk.sukifloris

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.smk.sukifloris.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient
    private lateinit var db: FirebaseFirestore

    private val googleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            firebaseAuthWithGoogle(account.idToken!!)
        } catch (e: ApiException) {
            showToast("Google sign-in gagal: ${e.message}")
            setLoading(false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        setupGoogleSignIn()
        setupClickListeners()
    }

    private fun setupGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            if (validateInput(email, password)) loginWithEmail(email, password)
        }

        binding.btnGoogleSignIn.setOnClickListener {
            setLoading(true)
            googleLauncher.launch(googleSignInClient.signInIntent)
        }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        binding.tvForgotPassword.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            if (email.isNotEmpty()) {
                auth.sendPasswordResetEmail(email)
                    .addOnSuccessListener { showToast("Link reset dikirim ke $email") }
                    .addOnFailureListener { showToast("Gagal mengirim email reset") }
            } else {
                binding.tilEmail.error = "Masukkan email Anda terlebih dahulu"
            }
        }
    }

    private fun validateInput(email: String, password: String): Boolean {
        binding.tilEmail.error = null
        binding.tilPassword.error = null
        if (email.isEmpty()) { binding.tilEmail.error = "Email tidak boleh kosong"; return false }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Format email tidak valid"; return false
        }
        if (password.isEmpty()) { binding.tilPassword.error = "Password tidak boleh kosong"; return false }
        if (password.length < 6) { binding.tilPassword.error = "Password minimal 6 karakter"; return false }
        return true
    }

    private fun loginWithEmail(email: String, password: String) {
        setLoading(true)
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { checkBannedThenGo(email) }
            .addOnFailureListener { e ->
                showToast("Login gagal: Email atau password salah")
                setLoading(false)
            }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnSuccessListener { result ->
                val user = result.user ?: return@addOnSuccessListener
                if (result.additionalUserInfo?.isNewUser == true) {
                    val userData = hashMapOf(
                        "uid" to user.uid,
                        "name" to (user.displayName ?: ""),
                        "email" to (user.email ?: ""),
                        "photoUrl" to (user.photoUrl?.toString() ?: ""),
                        "createdAt" to System.currentTimeMillis()
                    )
                    db.collection("users").document(user.uid).set(userData)
                }
                checkBannedThenGo(user.email ?: "")
            }
            .addOnFailureListener { e ->
                showToast("Autentikasi gagal: ${e.message}")
                setLoading(false)
            }
    }

    /** Cek apakah email ada di koleksi banned_users sebelum masuk ke Home */
    private fun checkBannedThenGo(email: String) {
        if (email.isEmpty()) { goToHome(); return }
        val docId = email.replace(".", ",")
        db.collection("banned_users").document(docId).get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    // Akun dibanned — paksa logout
                    auth.signOut()
                    setLoading(false)
                    androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("⛔ Akun Dibanned")
                        .setMessage("Akun Anda telah dibanned oleh admin.\nHubungi admin untuk informasi lebih lanjut.")
                        .setPositiveButton("OK", null)
                        .show()
                } else {
                    goToHome()
                }
            }
            .addOnFailureListener {
                // Jika gagal cek, tetap izinkan masuk
                goToHome()
            }
    }

    private fun goToHome() {
        startActivity(Intent(this, HomeActivity::class.java))
        finishAffinity()
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !loading
        binding.btnGoogleSignIn.isEnabled = !loading
    }

    private fun showToast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}
