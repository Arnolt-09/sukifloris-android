package com.smk.sukifloris.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.smk.sukifloris.R
import com.smk.sukifloris.databinding.ItemOrderCardBinding
import com.smk.sukifloris.model.OrderStatusHelper
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class OrderSummary(
    val orderId: String,
    val status: String,         // status dari Firestore (bisa outdated)
    val totalAmount: Long,
    val itemsCount: Int,
    val paymentMethod: String,
    val createdAt: Long,
    val paidAt: Long = 0L,      // jika > 0 → hitung status otomatis dari waktu
    val hasReview: Boolean = false
)

class OrderAdapter(
    private var orders: List<OrderSummary>,
    private val onTrackClick: (OrderSummary) -> Unit,
    private val onReviewClick: (OrderSummary) -> Unit = {}
) : RecyclerView.Adapter<OrderAdapter.ViewHolder>() {

    inner class ViewHolder(private val binding: ItemOrderCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(order: OrderSummary) {
            val ctx = binding.root.context

            // Gunakan status live (dari paidAt) jika tersedia
            val liveStatus = if (order.paidAt > 0L) OrderStatusHelper.calculate(order.paidAt)
                             else order.status

            binding.tvOrderId.text       = "#${order.orderId}"
            binding.tvOrderDate.text     = formatDate(order.createdAt)
            binding.tvItemsSummary.text  = "${order.itemsCount} produk"
            binding.tvPaymentMethod.text = order.paymentMethod
            binding.tvTotal.text         = formatPrice(order.totalAmount)

            // Status badge (gunakan liveStatus)
            val (label, bgRes, textColor) = statusStyle(liveStatus, ctx)
            binding.tvStatus.text = label
            binding.tvStatus.background = ctx.getDrawable(bgRes)
            binding.tvStatus.setTextColor(textColor)

            // Tombol aksi berdasarkan liveStatus
            binding.btnTrack.alpha = 1f
            when {
                liveStatus == "delivered" && !order.hasReview -> {
                    binding.btnTrack.text = "⭐  Beri Ulasan"
                    binding.btnTrack.setBackgroundColor(ctx.getColor(R.color.accent_light))
                    binding.btnTrack.setOnClickListener { onReviewClick(order) }
                }
                liveStatus == "delivered" && order.hasReview -> {
                    binding.btnTrack.text = "✅  Diulas"
                    binding.btnTrack.alpha = 0.65f
                    binding.btnTrack.setBackgroundColor(ctx.getColor(R.color.success))
                    binding.btnTrack.setOnClickListener { onTrackClick(order) }
                }
                liveStatus == "cancelled" -> {
                    binding.btnTrack.text = "❌  Dibatalkan"
                    binding.btnTrack.alpha = 0.6f
                    binding.btnTrack.setOnClickListener { onTrackClick(order) }
                }
                else -> {
                    binding.btnTrack.text = "📦  Lacak"
                    binding.btnTrack.setBackgroundColor(ctx.getColor(R.color.primary))
                    binding.btnTrack.setOnClickListener { onTrackClick(order) }
                }
            }

            binding.root.setOnClickListener { onTrackClick(order) }
        }

        /**
         * Kembalikan (label, backgroundDrawableRes, textColorInt)
         */
        private fun statusStyle(status: String, ctx: Context): Triple<String, Int, Int> {
            return when (status) {
                "pending"    -> Triple(
                    "⏳ Menunggu",
                    R.drawable.bg_status_pending,
                    ctx.getColor(R.color.text_secondary)
                )
                "processing" -> Triple(
                    "📦 Dikemas",
                    R.drawable.bg_status_processing,
                    ctx.getColor(R.color.white)
                )
                "shipping"   -> Triple(
                    "🚚 Dikirim",
                    R.drawable.bg_status_shipping,
                    ctx.getColor(R.color.white)
                )
                "delivered"  -> Triple(
                    "✅ Selesai",
                    R.drawable.bg_status_delivered,
                    ctx.getColor(R.color.white)
                )
                "cancelled"  -> Triple(
                    "❌ Dibatal",
                    R.drawable.bg_status_cancelled,
                    ctx.getColor(R.color.white)
                )
                else         -> Triple(
                    "⏳ Menunggu",
                    R.drawable.bg_status_pending,
                    ctx.getColor(R.color.text_secondary)
                )
            }
        }

        private fun formatDate(ts: Long): String {
            if (ts == 0L) return "—"
            val sdf = SimpleDateFormat("d MMM yyyy · HH:mm", Locale("id", "ID"))
            return sdf.format(Date(ts))
        }

        private fun formatPrice(price: Long): String {
            val fmt = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
            return fmt.format(price).replace(",00", "")
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemOrderCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(orders[position])
    }

    override fun getItemCount() = orders.size

    fun updateData(newOrders: List<OrderSummary>) {
        orders = newOrders
        notifyDataSetChanged()
    }
}
