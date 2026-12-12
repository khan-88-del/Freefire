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
    var onHelpClicked: (() -> Unit)? = null
    var slot1Title: String = "Grow Fly Aviator"
    var unreadSmsCount: Int = 0

    private val density = resources.displayMetrics.density
    private fun dp(v: Float): Float = v * density

    private val glassFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = dp(1.5f) }
    private val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.parseColor("#EF4444") }
    private val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = dp(11f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val helpTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = dp(15.5f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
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

    private val helpRect = RectF()
    private val slotRect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val pad = dp(24f)

        val helpH = dp(62f)
        val slotH = dp(115f)
        val gap = dp(18f)
        val totalBlockH = helpH + gap + slotH
        val startTop = (h - totalBlockH) / 2f

        // 1. Robot Help & Mail Button (Above Slot One)
        helpRect.set(pad, startTop, w - pad, startTop + helpH)
        glassFill.shader = LinearGradient(
            helpRect.left, helpRect.top, helpRect.left, helpRect.bottom,
            Color.parseColor(if (unreadSmsCount > 0) "#31151B" else "#1B2436"),
            Color.parseColor("#0F172A"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(helpRect, dp(18f), dp(18f), glassFill)

        rimPaint.shader = LinearGradient(
            helpRect.left, helpRect.top, helpRect.right, helpRect.bottom,
            Color.parseColor(if (unreadSmsCount > 0) "#EF4444" else "#00E5FF"),
            Color.parseColor("#33FFFFFF"),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(helpRect, dp(18f), dp(18f), rimPaint)

        canvas.drawText("🤖  Customer Care • Mail Box", w / 2f, helpRect.centerY() + dp(5f), helpTitlePaint)

        // Red Indicator + Unread SMS Count when message arrives
        if (unreadSmsCount > 0) {
            val dotR = dp(13f)
            val dotCx = helpRect.right - dp(24f)
            val dotCy = helpRect.centerY()
            canvas.drawCircle(dotCx, dotCy, dotR, badgeFill)
            canvas.drawText("$unreadSmsCount", dotCx, dotCy + dp(4f), badgeText)
        }

        // 2. Slot One Card
        val slotTop = helpRect.bottom + gap
        slotRect.set(pad, slotTop, w - pad, slotTop + slotH)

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
            if (helpRect.contains(event.x, event.y)) {
                onHelpClicked?.invoke()
            } else if (slotRect.contains(event.x, event.y)) {
                onSlotSelected?.invoke(1)
            }
        }
        return true
    }
}
