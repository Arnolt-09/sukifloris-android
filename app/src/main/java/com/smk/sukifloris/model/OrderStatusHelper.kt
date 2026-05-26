package com.smk.sukifloris.model

/**
 * Menghitung status pesanan secara otomatis berdasarkan waktu sejak pembayaran (paidAt).
 *
 * Timeline:
 *  T + 0  min  → "pending"    (Pesanan masuk)
 *  T + 1  min  → "processing" (Sedang dikemas)
 *  T + 2  min  → "shipping"   (Dalam pengiriman)
 *  T + 3+ min  → "delivered"  (Pesanan tiba)
 */
object OrderStatusHelper {

    private const val ONE_MIN = 60_000L   // 1 menit dalam ms

    /** Status saat ini berdasarkan elapsed time sejak pembayaran */
    fun calculate(paidAt: Long): String {
        if (paidAt == 0L) return "pending"
        val elapsed = System.currentTimeMillis() - paidAt
        return when {
            elapsed < ONE_MIN       -> "pending"
            elapsed < 2 * ONE_MIN   -> "processing"
            elapsed < 3 * ONE_MIN   -> "shipping"
            else                    -> "delivered"
        }
    }

    /** Sisa waktu (ms) hingga status berikutnya. 0 jika sudah delivered. */
    fun millisToNextStatus(paidAt: Long): Long {
        if (paidAt == 0L) return Long.MAX_VALUE
        val elapsed = System.currentTimeMillis() - paidAt
        return when {
            elapsed < ONE_MIN       -> ONE_MIN - elapsed
            elapsed < 2 * ONE_MIN   -> 2 * ONE_MIN - elapsed
            elapsed < 3 * ONE_MIN   -> 3 * ONE_MIN - elapsed
            else                    -> 0L
        }
    }

    /** Apakah perlu auto-refresh (belum delivered dan sudah dibayar) */
    fun needsRefresh(paidAt: Long) =
        paidAt > 0L && calculate(paidAt) != "delivered"

    /** Format countdown "1m 23s" atau "45s" */
    fun formatCountdown(millisLeft: Long): String {
        val total = (millisLeft / 1000).coerceAtLeast(0)
        val m = total / 60
        val s = total % 60
        return if (m > 0) "${m}m ${s}s" else "${s}s"
    }
}
