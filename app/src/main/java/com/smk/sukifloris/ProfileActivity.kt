package com.smk.sukifloris

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.signature.ObjectKey
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.smk.sukifloris.databinding.ActivityProfileBinding
import java.io.File

class ProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private val PREF_PHOTO = "profile_photo_uri"
    private val PREF_PHOTO_TS = "profile_photo_ts"
    private val prefs by lazy { getSharedPreferences("sukifloris_prefs", MODE_PRIVATE) }

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) saveProfilePhoto(uri)
    }

    private val requestPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pickImage.launch("image/*")
        else Toast.makeText(this, "Izin akses galeri diperlukan", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        loadProfile()

        binding.ivCamera.setOnClickListener { openGallery() }
        binding.ivAvatar.setOnClickListener { openGallery() }
        binding.btnEdit.setOnClickListener { toggleEditMode(true) }
        binding.btnCancel.setOnClickListener { toggleEditMode(false); loadProfile() }
        binding.btnSave.setOnClickListener { saveProfile() }

        binding.menuMyOrders.setOnClickListener {
            startActivity(Intent(this, MyOrdersActivity::class.java))
        }
        binding.menuTrack.setOnClickListener {
            startActivity(
                Intent(this, MyOrdersActivity::class.java).putExtra("mode", "lacak")
            )
        }
        binding.menuSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        binding.menuLogout.setOnClickListener { showLogoutDialog() }
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    private fun loadProfile() {
        val user = auth.currentUser ?: run { finish(); return }

        // Load foto: prioritas lokal → Firebase Auth → placeholder
        val localUri = prefs.getString(PREF_PHOTO, null)
        val localTs = prefs.getLong(PREF_PHOTO_TS, 0L)
        val localFile = if (localUri != null) File(Uri.parse(localUri).path ?: "") else null
        when {
            localFile != null && localFile.exists() -> {
                Glide.with(this).load(localFile)
                    .signature(ObjectKey(localTs))
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .circleCrop()
                    .placeholder(R.drawable.ic_person).into(binding.ivAvatar)
            }
            user.photoUrl != null -> {
                Glide.with(this).load(user.photoUrl).circleCrop()
                    .placeholder(R.drawable.ic_person).into(binding.ivAvatar)
            }
            else -> binding.ivAvatar.setImageResource(R.drawable.ic_person)
        }

        binding.tvEmail.text = user.email ?: ""

        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { doc ->
                val name = doc.getString("name") ?: user.displayName ?: "Pengguna"
                val phone = doc.getString("phone") ?: ""
                binding.tvName.text = name
                binding.tvPhone.text = phone.ifEmpty { "Belum diisi" }
                binding.etName.setText(name)
                binding.etPhone.setText(phone)
            }
            .addOnFailureListener {
                val name = user.displayName ?: "Pengguna"
                binding.tvName.text = name
                binding.tvPhone.text = "Belum diisi"
                binding.etName.setText(name)
            }
    }

    private fun toggleEditMode(editing: Boolean) {
        binding.layoutView.visibility = if (editing) View.GONE else View.VISIBLE
        binding.layoutEdit.visibility = if (editing) View.VISIBLE else View.GONE
    }

    private fun saveProfile() {
        val newName = binding.etName.text.toString().trim()
        if (newName.isEmpty()) {
            binding.tilName.error = "Nama tidak boleh kosong"
            return
        }
        binding.tilName.error = null
        val newPhone = binding.etPhone.text.toString().trim()

        val user = auth.currentUser ?: return
        val profileUpdates = UserProfileChangeRequest.Builder()
            .setDisplayName(newName)
            .build()

        user.updateProfile(profileUpdates).addOnSuccessListener {
            val data = mapOf("name" to newName, "phone" to newPhone)
            db.collection("users").document(user.uid).update(data)
                .addOnCompleteListener {
                    Toast.makeText(this, "Profil berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                    toggleEditMode(false)
                    loadProfile()
                }
        }.addOnFailureListener {
            Toast.makeText(this, "Gagal memperbarui profil", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openGallery() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            Manifest.permission.READ_MEDIA_IMAGES
        else
            Manifest.permission.READ_EXTERNAL_STORAGE

        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            pickImage.launch("image/*")
        } else {
            requestPermission.launch(permission)
        }
    }

    private fun saveProfilePhoto(uri: Uri) {
        try {
            val input = contentResolver.openInputStream(uri) ?: return
            // Simpan per user — pakai UID sebagai nama file agar tidak bocor ke akun lain
            val uid  = auth.currentUser?.uid ?: "default"
            val file = File(filesDir, "profile_photo_${uid}.jpg")
            file.outputStream().use { input.copyTo(it) }
            val localUri = Uri.fromFile(file).toString()
            val ts = System.currentTimeMillis()

            prefs.edit()
                .putString(PREF_PHOTO, localUri)
                .putLong(PREF_PHOTO_TS, ts)
                .putString("profile_photo_uid", uid)   // simpan UID pemilik foto
                .apply()

            Glide.with(this).load(file)
                .signature(ObjectKey(ts))
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .circleCrop()
                .placeholder(R.drawable.ic_person).into(binding.ivAvatar)

            Toast.makeText(this, "Foto profil diperbarui!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal menyimpan foto", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Keluar")
            .setMessage("Apakah kamu yakin ingin keluar dari akun ini?")
            .setPositiveButton("Keluar") { _, _ ->
                auth.signOut()
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
