package com.mohammed.smartstudents.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.mohammed.smartstudents.R
import java.util.Locale

/**
 * Custom lightweight horizontal bar chart rendering student distribution per major.
 * Adapts automatically to Light & Dark Mode with zero external dependencies.
 */
class MajorDistributionChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var entries: List<Pair<String, Int>> = emptyList()
    private var totalStudents: Int = 0

    private val density = resources.displayMetrics.density
    private val rowHeight = 46f * density
    private val barHeight = 12f * density
    private val cornerRadius = 6f * density

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 13f * resources.displayMetrics.scaledDensity
        color = ContextCompat.getColor(context, R.color.text_primary)
    }

    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 12f * resources.displayMetrics.scaledDensity
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = ContextCompat.getColor(context, R.color.primary_green)
        textAlign = Paint.Align.RIGHT
    }

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.chart_track)
    }

    private val barColors = intArrayOf(
        ContextCompat.getColor(context, R.color.primary_green),
        ContextCompat.getColor(context, R.color.avatar_green),
        ContextCompat.getColor(context, R.color.accent_blue),
        ContextCompat.getColor(context, R.color.gold_accent)
    )

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val rect = RectF()

    fun setData(majorCounts: List<Pair<String, Int>>, total: Int) {
        entries = majorCounts
        totalStudents = total
        requestLayout()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val desiredHeight = (entries.size * rowHeight + 8f * density).toInt().coerceAtLeast(0)
        setMeasuredDimension(width, desiredHeight)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (entries.isEmpty() || totalStudents <= 0) return

        val maxCount = entries.maxOf { it.second }.coerceAtLeast(1)
        val barWidthMax = width.toFloat()

        entries.forEachIndexed { index, (major, count) ->
            val top = index * rowHeight
            val textY = top + 16f * density
            val percentage = (count * 100f) / totalStudents

            canvas.drawText(major, 0f, textY, labelPaint)
            val countText = String.format(Locale.US, "%d (%.0f%%)", count, percentage)
            canvas.drawText(countText, barWidthMax, textY, valuePaint)

            val barTop = top + 24f * density
            val barBottom = barTop + barHeight

            // Track
            rect.set(0f, barTop, barWidthMax, barBottom)
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, trackPaint)

            // Filled bar
            val fillWidth = (barWidthMax * (count.toFloat() / maxCount)).coerceAtLeast(barHeight)
            barPaint.color = barColors[index % barColors.size]
            rect.set(0f, barTop, fillWidth, barBottom)
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, barPaint)
        }
    }
}
