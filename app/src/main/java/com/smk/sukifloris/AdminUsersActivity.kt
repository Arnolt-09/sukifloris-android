package com.smk.sukifloris

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.FirebaseFirestore
import com.smk.sukifloris.adapter.AdminUserAdapter
import com.smk.sukifloris.adapter.AdminUserItem
import com.smk.sukifloris.databinding.ActivityAdminUsersBinding

class AdminUsersActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminUsersBinding
    private val db = FirebaseFirestore.getInstance()
    private lateinit var adapter: AdminUserAdapter
    private var userList: MutableList<AdminUserItem> = mutableListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminUsersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.setNavigationOnClickListener { finish() }

        adapter = AdminUserAdapter(emptyList()) { user -> showBanDialog(user) }
        binding.rvUsers.layoutManager = LinearLayoutManager(this)
        binding.rvUsers.adapter = adapter

        loadUsers()
    }

    private fun loadUsers() {
        binding.progressBar.visibility  = View.VISIBLE
        binding.tvEmpty.visibility      = View.GONE
        binding.tvUserCount.text        = "Memuat pengguna..."

        // 1. Ambil daftar user yang sudah di-ban
        db.collection("banned_users").get()
            .addOnSuccessListener { bannedSnap ->
                val bannedEmails = bannedSnap.documents.map { it.id.replace(",", ".") }.toSet()

                // 2. Ambil semua pesanan untuk dapat data unik user
                db.collection("orders").get()
                    .addOnSuccessListener { orderSnap ->
                        // Kumpulkan user unik berdasarkan userId
                        val userMap = mutableMapOf<String, AdminUserItem>()

                        for (doc in orderSnap.documents) {
                            val userId = doc.getString("userId") ?: continue
                            val email  = if (userId.contains("@")) userId
                                         else doc.getString("email") ?: ""
                            val name   = doc.getString("customerName") ?: ""
                            val total  = doc.getLong("totalAmount") ?: 0L

                            val existing = userMap[userId]
                            if (existing == null) {
                                userMap[userId] = AdminUserItem(
                                    uid        = userId,
                                    name       = name,
                                    email      = email,
                                    orderCount = 1,
                                    totalSpent = total,
                                    isBanned   = bannedEmails.contains(email)
                                )
                            } else {
                                userMap[userId] = existing.copy(
                                    orderCount = existing.orderCount + 1,
                                    totalSpent = existing.totalSpent + total
                                )
                            }
                        }

                        // 3. Juga ambil dari koleksi 'users' (Google sign-in)
                        db.collection("users").get()
                            .addOnSuccessListener { userSnap ->
                                for (doc in userSnap.documents) {
                                    val uid   = doc.getString("uid") ?: doc.id
                                    val email = doc.getString("email") ?: ""
                                    val name  = doc.getString("name") ?: ""
                                    if (!userMap.containsKey(uid) && email.isNotEmpty()) {
                                        userMap[uid] = AdminUserItem(
                                            uid      = uid,
                                            name     = name,
                                            email    = email,
                                            isBanned = bannedEmails.contains(email)
                                        )
                                    }
                                }
                                showUsers(userMap.values.toList(), bannedEmails.size)
                            }
                            .addOnFailureListener {
                                showUsers(userMap.values.toList(), bannedEmails.size)
                            }
                    }
                    .addOnFailureListener { e ->
                        binding.progressBar.visibility = View.GONE
                        Toast.makeText(this, "Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showUsers(users: List<AdminUserItem>, bannedCount: Int) {
        binding.progressBar.visibility = View.GONE
        userList = users.sortedByDescending { it.orderCount }.toMutableList()
        adapter.updateData(userList)
        binding.tvUserCount.text  = "${userList.size} pengguna terdaftar"
        binding.tvBannedCount.text = "$bannedCount dibanned"
        binding.tvEmpty.visibility = if (userList.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showBanDialog(user: AdminUserItem) {
        val action = if (user.isBanned) "Unban" else "Ban"
        val msg    = if (user.isBanned)
            "Pulihkan akses untuk ${user.name.ifEmpty { user.email }}?"
        else
            "Ban ${user.name.ifEmpty { user.email }}?\nAkun tidak bisa login sampai di-unban."

        AlertDialog.Builder(this)
            .setTitle("$action Pengguna")
            .setMessage(msg)
            .setPositiveButton(action) { _, _ ->
                if (user.isBanned) unbanUser(user) else banUser(user)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun banUser(user: AdminUserItem) {
        // Simpan email sebagai doc ID (ganti "." dengan "," karena Firestore tidak allow ".")
        val docId = user.email.replace(".", ",")
        db.collection("banned_users").document(docId)
            .set(mapOf(
                "email"    to user.email,
                "name"     to user.name,
                "bannedAt" to System.currentTimeMillis()
            ))
            .addOnSuccessListener {
                Toast.makeText(this, "🚫 ${user.name.ifEmpty{user.email}} dibanned", Toast.LENGTH_SHORT).show()
                loadUsers()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal ban: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun unbanUser(user: AdminUserItem) {
        val docId = user.email.replace(".", ",")
        db.collection("banned_users").document(docId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "✅ ${user.name.ifEmpty{user.email}} di-unban", Toast.LENGTH_SHORT).show()
                loadUsers()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Gagal unban: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
