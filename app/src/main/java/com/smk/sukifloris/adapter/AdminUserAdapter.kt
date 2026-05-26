package com.smk.sukifloris.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.smk.sukifloris.databinding.ItemAdminUserCardBinding

data class AdminUserItem(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val orderCount: Int = 0,
    val totalSpent: Long = 0L,
    var isBanned: Boolean = false
)

class AdminUserAdapter(
    private var users: List<AdminUserItem>,
    private val onBanClick: (AdminUserItem) -> Unit
) : RecyclerView.Adapter<AdminUserAdapter.VH>() {

    inner class VH(private val b: ItemAdminUserCardBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(u: AdminUserItem) {
            val displayName = u.name.ifEmpty { "Pengguna" }
            b.tvUserName.text    = displayName
            b.tvAvatar.text      = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
            b.tvUserEmail.text   = u.email
            b.tvOrderCount.text  = "${u.orderCount} pesanan"
            b.tvTotalSpent.text  = "Total belanja: ${formatPrice(u.totalSpent)}"

            if (u.isBanned) {
                b.btnBan.text = "🔓 Unban"
                b.btnBan.setBackgroundColor(android.graphics.Color.parseColor("#4CAF50"))
                b.tvBannedBadge.visibility = android.view.View.VISIBLE
            } else {
                b.btnBan.text = "🚫 Ban"
                b.btnBan.setBackgroundColor(android.graphics.Color.parseColor("#F44336"))
                b.tvBannedBadge.visibility = android.view.View.GONE
            }

            b.btnBan.setOnClickListener { onBanClick(u) }

            // Sembunyikan tombol ban untuk akun admin
            if (u.email.contains("admin@sukifloris")) {
                b.btnBan.visibility = android.view.View.INVISIBLE
            } else {
                b.btnBan.visibility = android.view.View.VISIBLE
            }
        }

        private fun formatPrice(p: Long): String {
            val fmt = java.text.NumberFormat.getCurrencyInstance(java.util.Locale("id","ID"))
            return fmt.format(p).replace(",00","")
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemAdminUserCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(users[position])
    override fun getItemCount() = users.size

    fun updateData(list: List<AdminUserItem>) {
        users = list
        notifyDataSetChanged()
    }
}
