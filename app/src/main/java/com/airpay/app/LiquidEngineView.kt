package com.airpay.app

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class LiquidEngineView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var onSlotSelected: ((Int) -> Unit)? = null
    var slot1Title: String = "Grow Fly Aviator"

    private val density = resources.displayMetrics.density
    private fun dp(v: Float): Float = v * density

    private val glassFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(1.5f) }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = dp(20f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textAlign = Paint.Align.CENTER
        textSize = dp(13f)
    }
    private val slotRect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val pad = dp(24f)
        val boxH = dp(110f)
        val top = (h - boxH) / 2f

        slotRect.set(pad, top, w - pad, top + boxH)

        glassFill.shader = LinearGradient(
            slotRect.left, slotRect.top, slotRect.left, slotRect.bottom,
            Color.parseColor("#1E293B"), Color.parseColor("#0F172A"), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(slotRect, dp(24f), dp(24f), glassFill)

        rimPaint.shader = LinearGradient(
            slotRect.left, slotRect.top, slotRect.right, slotRect.bottom,
            Color.parseColor("#FFD600"), Color.parseColor("#3300E5FF"), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(slotRect, dp(24f), dp(24f), rimPaint)

        canvas.drawText("▶  $slot1Title", w / 2f, slotRect.centerY() - dp(4f), titlePaint)
        canvas.drawText("Tap to open Slot One", w / 2f, slotRect.centerY() + dp(22f), subPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_UP) {
            if (slotRect.contains(event.x, event.y)) {
                onSlotSelected?.invoke(1)
            }
        }
        return true
    }
}
