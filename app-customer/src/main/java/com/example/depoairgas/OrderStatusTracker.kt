package com.example.depoairgas

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.depoairgas.R

class OrderStatusTracker @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val statusList = listOf("Pending", "Processing", "Delivering", "Completed")
    private var currentStatus = "Pending"

    private val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, android.R.color.holo_green_light)
        style = Paint.Style.FILL
    }

    private val inactivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, android.R.color.darker_gray)
        style = Paint.Style.FILL
    }

    private val activeLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, android.R.color.holo_green_light)
        strokeWidth = 8f
        style = Paint.Style.STROKE
    }

    private val inactiveLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, android.R.color.darker_gray)
        strokeWidth = 8f
        style = Paint.Style.STROKE
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 28f
        textAlign = Paint.Align.CENTER
        color = ContextCompat.getColor(context, android.R.color.black)
    }

    private val circleRadius = 24f
    private val lineHeight = 8f

    fun setStatus(status: String) {
        currentStatus = status
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = width.toFloat()
        val height = height.toFloat()

        if (width <= 0 || height <= 0) return

        val currentIndex = statusList.indexOf(currentStatus.lowercase().replaceFirstChar { it.uppercase() })
        val actualCurrentIndex = if (currentIndex == -1) 0 else currentIndex

        // Calculate text widths to determine padding
        val textWidths = statusList.map { textPaint.measureText(it) }
        val maxTextWidth = textWidths.maxOrNull() ?: 0f
        val padding = maxTextWidth / 2 + circleRadius

        val availableWidth = width - (padding * 2)
        val stepWidth = availableWidth / (statusList.size - 1)
        val circleY = height / 2
        val textY = circleY + 60f

        // Draw lines between circles
        for (i in 0 until statusList.size - 1) {
            val startX = padding + (i * stepWidth)
            val endX = padding + ((i + 1) * stepWidth)

            val paint = if (i < actualCurrentIndex) activeLinePaint else inactiveLinePaint
            canvas.drawLine(startX + circleRadius, circleY, endX - circleRadius, circleY, paint)
        }

        // Draw circles and text
        for (i in statusList.indices) {
            val x = padding + (i * stepWidth)
            val paint = if (i <= actualCurrentIndex) activePaint else inactivePaint

            // Draw circle
            canvas.drawCircle(x, circleY, circleRadius, paint)

            // Draw status text
            canvas.drawText(statusList[i], x, textY, textPaint)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredWidth = 800
        val desiredHeight = 100

        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val heightMode = MeasureSpec.getMode(heightMeasureSpec)
        val heightSize = MeasureSpec.getSize(heightMeasureSpec)

        val width = when (widthMode) {
            MeasureSpec.EXACTLY -> widthSize
            MeasureSpec.AT_MOST -> minOf(desiredWidth, widthSize)
            else -> desiredWidth
        }

        val height = when (heightMode) {
            MeasureSpec.EXACTLY -> heightSize
            MeasureSpec.AT_MOST -> minOf(desiredHeight, heightSize)
            else -> desiredHeight
        }

        setMeasuredDimension(width, height)
    }
}