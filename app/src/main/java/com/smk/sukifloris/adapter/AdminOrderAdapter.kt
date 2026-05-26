package com.smk.sukifloris.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.smk.sukifloris.databinding.ItemAdminOrderCardBinding
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AdminOrderItem(
    val orderId: String = "",
    val customerName: String = "",
    val userId: String = "",
    val totalAmount: Long = 0L,
    val status: String = "pending",
    val paymentMethod: String = "",
    val itemsCount: Int = 0,
    val createdAt: Long = 0L
)

class AdminOrderAdapter(
    private var orders: List<AdminOrderItem>,
    private val onStatusClick: (AdminOrderItem) -> Unit
) : RecyclerView.Adapter<AdminOrderAdapter.VH>() {

    inner class VH(private val b: ItemAdminOrderCardBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(o: AdminOrderItem) {
            b.tvOrderId.text       = "#${o.orderId}"
            b.tvCustomerName.text  = o.customerName.ifEmpty { "Pengguna" }
            b.tvTotal.text         = formatPrice(o.totalAmount)
            b.tvItemsCount.text    = "${o.itemsCount} produk"
            b.tvPayment.text       = o.paymentMethod
            b.tvDate.text          = formatDate(o.createdAt)
            b.tvStatus.text        = statusLabel(o.status)
            b.tvStatus.setBackgroundColor(statusColor(o.status, b.root.context))
            b.btnUpdateStatus.setOnClickListener { onStatusClick(o) }
        }

        private fun statusLabel(s: String) = when(s) {
            "pending"    -> "⏳ Menunggu"
            "processing" -> "📦 Dikemas"
            "shipping"   -> "🚚 Dikirim"
            "delivered"  -> "✅ Selesai"
            "cancelled"  -> "❌ Dibatal"
            else         -> "⏳ Menunggu"
        }

        private fun statusColor(s: String, ctx: android.content.Context): Int {
            return when(s) {
                "pending"    -> ctx.getColor(android.R.color.darker_gray)
                "processing" -> android.graphics.Color.parseColor("#FF9800")
                "shipping"   -> android.graphics.Color.parseColor("#2196F3")
                "delivered"  -> android.graphics.Color.parseColor("#4CAF50")
                "cancelled"  -> android.graphics.Color.parseColor("#F44336")
                else         -> ctx.getColor(android.R.color.darker_gray)
            }
        }

        private fun formatPrice(p: Long): String {
            val fmt = NumberFormat.getCurrencyInstance(Locale("id","ID"))
            return fmt.format(p).replace(",00","")
        }

        private fun formatDate(ts: Long): String {
            if (ts == 0L) return "—"
            return SimpleDateFormat("d MMM yyyy · HH:mm", Locale("id","ID")).format(Date(ts))
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemAdminOrderCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(orders[position])
    override fun getItemCount() = orders.size

    fun updateData(list: List<AdminOrderItem>) {
        orders = list
        notifyDataSetChanged()
    }
}
