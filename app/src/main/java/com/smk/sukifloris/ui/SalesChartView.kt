package com.smk.sukifloris.ui

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import com.smk.sukifloris.R

/**
 * Custom bar chart — tanpa library eksternal.
 * Bar HARI INI = hijau terang (primary).
 * Bar hari lalu = hijau muda/abu.
 * Bar kosong = hanya background abu tipis.
 */
class SalesChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class BarEntry(
        val label: String,
        val value: Float,
        val isToday: Boolean = false
    )

    private var entries: List<BarEntry> = emptyList()
    private var maxValue: Float = 1f

    // Warna bar hari ini (hijau solid)
    private val barTodayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.primary)
        style = Paint.Style.FILL
    }
    // Warna bar hari lalu (hijau muda)
    private val barPastPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#A5D6A7")  // hijau muda
        style = Paint.Style.FILL
    }
    // Warna background bar kosong (abu sangat tipis)
    private val barEmptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#EEEEEE")
        style = Paint.Style.FILL
    }
    // Label hari biasa
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#888888")
        textSize = 26f
        textAlign = Paint.Align.CENTER
    }
    // Label hari ini (bold hijau)
    private val labelTodayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.primary)
        textSize = 26f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    // Nilai di atas bar hari ini
    private val valueTodayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.primary)
        textSize = 22f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    // Nilai di atas bar hari lalu
    private val valuePastPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#757575")
        textSize = 20f
        textAlign = Paint.Align.CENTER
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E0E0E0")
        strokeWidth = 2f
    }
    // Titik bulat di atas bar hari ini
    private val dotTodayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.primary)
        style = Paint.Style.FILL
    }

    fun setData(data: List<BarEntry>) {
        entries = data
        maxValue = data.maxOfOrNull { it.value }?.coerceAtLeast(1f) ?: 1f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (entries.isEmpty()) return

        val w = width.toFloat()
        val h = height.toFloat()
        val paddingBottom = 52f
        val paddingTop    = 40f
        val paddingH      = 16f

        val chartH    = h - paddingBottom - paddingTop
        val totalBars = entries.size
        val barSection = (w - paddingH * 2) / totalBars
        val barW       = barSection * 0.52f

        // Garis baseline
        val baselineY = h - paddingBottom
        canvas.drawLine(paddingH, baselineY, w - paddingH, baselineY, linePaint)

        entries.forEachIndexed { i, entry ->
            val centerX = paddingH + barSection * i + barSection / 2f
            val barH    = if (entry.value > 0) (entry.value / maxValue) * chartH else 0f
            val top     = h - paddingBottom - barH
            val bottom  = h - paddingBottom

            // Background bar kosong (selalu tampil)
            canvas.drawRoundRect(
                centerX - barW / 2, h - paddingBottom - chartH,
                centerX + barW / 2, bottom,
                10f, 10f, barEmptyPaint
            )

            // Bar nilai aktual
            if (barH > 0) {
                val paint = if (entry.isToday) barTodayPaint else barPastPaint
                canvas.drawRoundRect(
                    centerX - barW / 2, top,
                    centerX + barW / 2, bottom,
                    10f, 10f, paint
                )

                // Nilai di atas bar (hanya kalau ada nilai)
                val valStr = formatShort(entry.value)
                val vPaint = if (entry.isToday) valueTodayPaint else valuePastPaint
                canvas.drawText(valStr, centerX, top - 6f, vPaint)

                // Titik bulat kecil di atas bar hari ini
                if (entry.isToday) {
                    canvas.drawCircle(centerX, top - 28f, 5f, dotTodayPaint)
                }
            }

            // Label hari
            val lPaint = if (entry.isToday) labelTodayPaint else labelPaint
            canvas.drawText(entry.label, centerX, h - 8f, lPaint)
        }
    }

    private fun formatShort(value: Float): String = when {
        value >= 1_000_000 -> "${(value / 1_000_000).toInt()}jt"
        value >= 1_000     -> "${(value / 1_000).toInt()}rb"
        else               -> value.toInt().toString()
    }
}
