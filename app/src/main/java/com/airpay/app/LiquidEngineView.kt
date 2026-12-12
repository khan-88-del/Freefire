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
    var slot1Title: String = "airpay slot 1"
    var unreadSmsCount: Int = 0

    private val density = resources.displayMetrics.density
    private fun dp(v: Float): Float = v * density

    private val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
        setShadowLayer(dp(10f), 0f, dp(4f), Color.parseColor("#140F172A"))
    }
    private val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1f)
        color = Color.parseColor("#E2E8F0")
    }
    private val helpIconCircle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#EFF6FF")
    }
    private val helpIconText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2563EB")
        textAlign = Paint.Align.CENTER
        textSize = dp(18f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val playCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#16A34A")
    }
    private val playIconText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = dp(16f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#DC2626")
    }
    private val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = dp(11f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val helpTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textAlign = Paint.Align.LEFT
        textSize = dp(15.5f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val helpSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textAlign = Paint.Align.LEFT
        textSize = dp(12f)
    }
    private val slotTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textAlign = Paint.Align.LEFT
        textSize = dp(18f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val slotSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textAlign = Paint.Align.LEFT
        textSize = dp(12.5f)
    }
    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textAlign = Paint.Align.RIGHT
        textSize = dp(18f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val helpRect = RectF()
    private val slotRect = RectF()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val pad = dp(20f)

        // 1. Clean White Help & Support Tile (Top)
        val helpTop = dp(24f)
        val helpH = dp(72f)
        helpRect.set(pad, helpTop, w - pad, helpTop + helpH)

        canvas.drawRoundRect(helpRect, dp(16f), dp(16f), cardFill)
        cardStroke.color = if (unreadSmsCount > 0) Color.parseColor("#FCA5A5") else Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(helpRect, dp(16f), dp(16f), cardStroke)

        val iconR = dp(21f)
        val iconCx = helpRect.left + dp(34f)
        val iconCy = helpRect.centerY()
        canvas.drawCircle(iconCx, iconCy, iconR, helpIconCircle)
        canvas.drawText("?", iconCx, iconCy + dp(6.5f), helpIconText)

        val textStartX = iconCx + iconR + dp(14f)
        canvas.drawText("Help & Support", textStartX, helpRect.centerY() - dp(4f), helpTitlePaint)
        canvas.drawText(
            if (unreadSmsCount > 0) "New message from support" else "Chat with support team",
            textStartX, helpRect.centerY() + dp(15f), helpSubPaint
        )

        if (unreadSmsCount > 0) {
            val dotR = dp(12f)
            val dotCx = helpRect.right - dp(24f)
            val dotCy = helpRect.centerY()
            canvas.drawCircle(dotCx, dotCy, dotR, badgeFill)
            canvas.drawText("$unreadSmsCount", dotCx, dotCy + dp(4f), badgeText)
        } else {
            canvas.drawText("›", helpRect.right - dp(20f), helpRect.centerY() + dp(6f), arrowPaint)
        }

        // 2. Clean White Slot One Tile
        val slotTop = helpRect.bottom + dp(16f)
        val slotH = dp(96f)
        slotRect.set(pad, slotTop, w - pad, slotTop + slotH)

        canvas.drawRoundRect(slotRect, dp(18f), dp(18f), cardFill)
        cardStroke.color = Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(slotRect, dp(18f), dp(18f), cardStroke)

        val pR = dp(24f)
        val pCx = slotRect.left + dp(36f)
        val pCy = slotRect.centerY()
        canvas.drawCircle(pCx, pCy, pR, playCirclePaint)
        canvas.drawText("▶", pCx + dp(1.5f), pCy + dp(5.5f), playIconText)

        val sTextX = pCx + pR + dp(16f)
        canvas.drawText(slot1Title, sTextX, slotRect.centerY() - dp(4f), slotTitlePaint)
        canvas.drawText("Tap to play Slot One", sTextX, slotRect.centerY() + dp(17f), slotSubPaint)
        canvas.drawText("›", slotRect.right - dp(20f), slotRect.centerY() + dp(6f), arrowPaint)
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
