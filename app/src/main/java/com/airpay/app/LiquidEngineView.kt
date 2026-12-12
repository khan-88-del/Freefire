package com.airpay.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.abs

class LiquidEngineView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var onSlotSelected: ((Int) -> Unit)? = null
    var onHelpClicked: (() -> Unit)? = null
    var slot1Title: String = "airpay slot 1"
    var unreadSmsCount: Int = 0

    var userTsnuid: String = ""
    var userName: String = ""
    var userEmail: String = ""
    var userPhone: String = ""

    private var currentPage = 0 // 0 = Home (Support + Slot One), 1 = My Profile (tsnuid, Name, Email, Phone)
    private var pageOffsetX = 0f
    private var downX = 0f
    private var downY = 0f
    private var isSwiping = false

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
    private val tabPillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#E2E8F0")
    }
    private val tabActiveBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }
    private val tabTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = dp(13f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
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
    private val profHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textAlign = Paint.Align.LEFT
        textSize = dp(18f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val profLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#64748B")
        textAlign = Paint.Align.LEFT
        textSize = dp(12f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val profValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F172A")
        textAlign = Paint.Align.LEFT
        textSize = dp(16f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val tsnValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2563EB")
        textAlign = Paint.Align.LEFT
        textSize = dp(19f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F1F5F9")
        strokeWidth = dp(1.2f)
    }

    private val tabHomeRect = RectF()
    private val tabProfRect = RectF()
    private val helpRect = RectF()
    private val slotRect = RectF()
    private val tempRect = RectF()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }

    private fun switchToPage(target: Int) {
        currentPage = target.coerceIn(0, 1)
        val targetOffset = if (currentPage == 0) 0f else -width.toFloat()
        ValueAnimator.ofFloat(pageOffsetX, targetOffset).apply {
            duration = 240L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                pageOffsetX = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        pageOffsetX = if (currentPage == 0) 0f else -w.toFloat()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val pad = dp(20f)

        // Top Page Indicator Switcher (Home | My Profile — also swipeable)
        val pillTop = dp(14f)
        val pillH = dp(40f)
        tempRect.set(pad, pillTop, w - pad, pillTop + pillH)
        canvas.drawRoundRect(tempRect, pillH / 2f, pillH / 2f, tabPillBg)

        val halfW = (tempRect.width() - dp(6f)) / 2f
        tabHomeRect.set(tempRect.left + dp(3f), pillTop + dp(3f), tempRect.left + dp(3f) + halfW, pillTop + pillH - dp(3f))
        tabProfRect.set(tabHomeRect.right, pillTop + dp(3f), tempRect.right - dp(3f), pillTop + pillH - dp(3f))

        val activeProgress = (-pageOffsetX / w).coerceIn(0f, 1f)
        val activeLeft = tabHomeRect.left + (tabProfRect.left - tabHomeRect.left) * activeProgress
        tempRect.set(activeLeft, tabHomeRect.top, activeLeft + halfW, tabHomeRect.bottom)
        canvas.drawRoundRect(tempRect, tempRect.height() / 2f, tempRect.height() / 2f, tabActiveBg)

        tabTextPaint.color = if (activeProgress < 0.5f) Color.parseColor("#0F172A") else Color.parseColor("#64748B")
        canvas.drawText("Game Slot", tabHomeRect.centerX(), tabHomeRect.centerY() + dp(4.5f), tabTextPaint)

        tabTextPaint.color = if (activeProgress >= 0.5f) Color.parseColor("#0F172A") else Color.parseColor("#64748B")
        canvas.drawText("My Profile", tabProfRect.centerX(), tabProfRect.centerY() + dp(4.5f), tabTextPaint)

        val contentTop = pillTop + pillH + dp(18f)

        // ================= PAGE 0: HELP & SLOT ONE =================
        canvas.save()
        canvas.translate(pageOffsetX, 0f)

        val helpH = dp(72f)
        helpRect.set(pad, contentTop, w - pad, contentTop + helpH)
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
            if (unreadSmsCount > 0) "New reply received" else "Chat with support team",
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
        canvas.drawText("Tap to open Slot One  •  Swipe left for Profile", sTextX, slotRect.centerY() + dp(17f), slotSubPaint)
        canvas.drawText("›", slotRect.right - dp(20f), slotRect.centerY() + dp(6f), arrowPaint)

        canvas.restore()

        // ================= PAGE 1: USER PROFILE DETAILS =================
        canvas.save()
        canvas.translate(w + pageOffsetX, 0f)

        val profH = dp(310f)
        tempRect.set(pad, contentTop, w - pad, contentTop + profH)
        canvas.drawRoundRect(tempRect, dp(20f), dp(20f), cardFill)
        cardStroke.color = Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(tempRect, dp(20f), dp(20f), cardStroke)

        val innerL = tempRect.left + dp(20f)
        val innerR = tempRect.right - dp(20f)
        var curY = tempRect.top + dp(32f)

        canvas.drawText("Account Details", innerL, curY, profHeaderPaint)
        curY += dp(32f)

        // 1. TSNUID
        canvas.drawText("TSNUID (8-Digit User ID)", innerL, curY, profLabelPaint)
        curY += dp(22f)
        canvas.drawText(if (userTsnuid.isNotEmpty()) userTsnuid else "Generating...", innerL, curY, tsnValuePaint)
        curY += dp(14f)
        canvas.drawLine(innerL, curY, innerR, curY, dividerPaint)
        curY += dp(24f)

        // 2. Name
        canvas.drawText("Full Name", innerL, curY, profLabelPaint)
        curY += dp(21f)
        canvas.drawText(userName.ifEmpty { "-" }, innerL, curY, profValuePaint)
        curY += dp(14f)
        canvas.drawLine(innerL, curY, innerR, curY, dividerPaint)
        curY += dp(24f)

        // 3. Email
        canvas.drawText("Email Address", innerL, curY, profLabelPaint)
        curY += dp(21f)
        canvas.drawText(userEmail.ifEmpty { "-" }, innerL, curY, profValuePaint)
        curY += dp(14f)
        canvas.drawLine(innerL, curY, innerR, curY, dividerPaint)
        curY += dp(24f)

        // 4. Phone Number
        canvas.drawText("Mobile Number", innerL, curY, profLabelPaint)
        curY += dp(21f)
        canvas.drawText(userPhone.ifEmpty { "-" }, innerL, curY, profValuePaint)

        canvas.restore()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val w = width.toFloat()
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                isSwiping = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - downX
                val dy = event.y - downY
                if (!isSwiping && abs(dx) > dp(12f) && abs(dx) > abs(dy)) {
                    isSwiping = true
                }
                if (isSwiping) {
                    val base = if (currentPage == 0) 0f else -w
                    pageOffsetX = (base + dx).coerceIn(-w, 0f)
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isSwiping) {
                    isSwiping = false
                    val target = if (pageOffsetX < -w * 0.35f) 1 else 0
                    switchToPage(target)
                    return true
                }

                // Handle Taps
                if (tabHomeRect.contains(event.x, event.y)) {
                    switchToPage(0)
                } else if (tabProfRect.contains(event.x, event.y)) {
                    switchToPage(1)
                } else if (currentPage == 0) {
                    if (helpRect.contains(event.x, event.y)) {
                        onHelpClicked?.invoke()
                    } else if (slotRect.contains(event.x, event.y)) {
                        onSlotSelected?.invoke(1)
                    }
                }
                return true
            }
        }
        return true
    }
}
