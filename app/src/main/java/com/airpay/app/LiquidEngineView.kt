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
    var slot1Title: String = "AIRPAY SLOT 1"
    var unreadSmsCount: Int = 0

    var userTsnuid: String = ""
    var userName: String = ""
    var userEmail: String = ""
    var userPhone: String = ""

    private var currentPage = 0 // 0 = Game Slots, 1 = My Profile
    private var pageOffsetX = 0f
    private var downX = 0f
    private var downY = 0f
    private var isSwiping = false

    private val density = resources.displayMetrics.density
    private fun dp(v: Float): Float = v * density
    private val sqR = dp(4f) // Sharp square corners

    private var planeBmp: Bitmap? = null

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        try {
            context.assets.open("plane1.png").use { stream ->
                planeBmp = BitmapFactory.decodeStream(stream)
            }
        } catch (_: Exception) {}
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1.2f)
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(0.8f)
        color = Color.parseColor("#1E293B")
    }
    private val curvePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(3f)
        color = Color.parseColor("#FF2E4C")
        setShadowLayer(dp(8f), 0f, 0f, Color.parseColor("#FF2E4C"))
    }
    private val curveFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val tabSlotRect = RectF()
    private val tabProfRect = RectF()
    private val heroCardRect = RectF()
    private val playBtnRect = RectF()
    private val addCoinRect = RectF()
    private val withdrawRect = RectF()
    private val helpRect = RectF()
    private val tempRect = RectF()
    private val graphPath = Path()
    private val areaPath = Path()

    private fun switchToPage(target: Int) {
        currentPage = target.coerceIn(0, 1)
        val targetOffset = if (currentPage == 0) 0f else -width.toFloat()
        ValueAnimator.ofFloat(pageOffsetX, targetOffset).apply {
            duration = 230L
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
        val pad = dp(16f)

        // ================= TOP SQUARE TABS (Game Slots | My Profile) =================
        val tabTop = dp(10f)
        val tabH = dp(40f)
        tempRect.set(pad, tabTop, w - pad, tabTop + tabH)
        fillPaint.shader = null
        fillPaint.color = Color.parseColor("#131926")
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#243044")
        canvas.drawRoundRect(tempRect, sqR, sqR, strokePaint)

        val halfW = (tempRect.width() - dp(6f)) / 2f
        tabSlotRect.set(tempRect.left + dp(3f), tabTop + dp(3f), tempRect.left + dp(3f) + halfW, tabTop + tabH - dp(3f))
        tabProfRect.set(tabSlotRect.right, tabTop + dp(3f), tempRect.right - dp(3f), tabTop + tabH - dp(3f))

        val activeProg = (-pageOffsetX / w).coerceIn(0f, 1f)
        val actL = tabSlotRect.left + (tabProfRect.left - tabSlotRect.left) * activeProg
        tempRect.set(actL, tabSlotRect.top, actL + halfW, tabSlotRect.bottom)
        fillPaint.color = Color.parseColor("#1E293B")
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#38BDF8")
        canvas.drawRoundRect(tempRect, sqR, sqR, strokePaint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(13.5f)
        textPaint.color = if (activeProg < 0.5f) Color.WHITE else Color.parseColor("#94A3B8")
        canvas.drawText("Game Slots", tabSlotRect.centerX(), tabSlotRect.centerY() + dp(4.5f), textPaint)

        textPaint.color = if (activeProg >= 0.5f) Color.WHITE else Color.parseColor("#94A3B8")
        canvas.drawText("My Profile", tabProfRect.centerX(), tabProfRect.centerY() + dp(4.5f), textPaint)

        val contentTop = tabTop + tabH + dp(14f)

        // ================= PAGE 0: GAMING LOBBY (SQUARE TILES, NO LIVE WINNERS) =================
        canvas.save()
        canvas.translate(pageOffsetX, 0f)

        // 1. HERO CARD: AIRPAY SLOT 1
        val heroH = dp(285f)
        heroCardRect.set(pad, contentTop, w - pad, contentTop + heroH)
        fillPaint.shader = LinearGradient(
            heroCardRect.left, heroCardRect.top, heroCardRect.left, heroCardRect.bottom,
            Color.parseColor("#161E2E"), Color.parseColor("#0F1522"), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(heroCardRect, sqR, sqR, fillPaint)
        fillPaint.shader = null
        strokePaint.color = Color.parseColor("#2A364F")
        canvas.drawRoundRect(heroCardRect, sqR, sqR, strokePaint)

        // Title & Subtitle
        val inL = heroCardRect.left + dp(16f)
        val inR = heroCardRect.right - dp(16f)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = dp(20f)
        textPaint.color = Color.WHITE
        canvas.drawText(slot1Title.uppercase(), inL, heroCardRect.top + dp(32f), textPaint)

        subPaint.textAlign = Paint.Align.LEFT
        subPaint.textSize = dp(12.5f)
        subPaint.color = Color.parseColor("#94A3B8")
        canvas.drawText("Aviator Crash Game • High Multiplier", inL, heroCardRect.top + dp(52f), subPaint)

        // Top-right LIVE badge (Square)
        val badgeW = dp(126f)
        val badgeH = dp(24f)
        tempRect.set(inR - badgeW, heroCardRect.top + dp(15f), inR, heroCardRect.top + dp(15f) + badgeH)
        fillPaint.color = Color.parseColor("#0F2922")
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#10B981")
        canvas.drawRoundRect(tempRect, sqR, sqR, strokePaint)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(10.5f)
        textPaint.color = Color.parseColor("#34D399")
        canvas.drawText("● LIVE • 1,428 PLAYING", tempRect.centerX(), tempRect.centerY() + dp(3.5f), textPaint)

        // Mini Aviator Graph Preview Area
        val gTop = heroCardRect.top + dp(68f)
        val gBot = heroCardRect.top + dp(168f)
        val gSpan = gBot - gTop
        for (i in 0..4) {
            val gy = gTop + (gSpan / 4f) * i
            canvas.drawLine(inL, gy, inR, gy, gridPaint)
        }

        val endX = inR - dp(46f)
        val endY = gTop + dp(20f)
        val cpX = inL + (endX - inL) * 0.58f
        val cpY = gBot - dp(10f)

        areaPath.reset()
        areaPath.moveTo(inL, gBot)
        areaPath.quadTo(cpX, cpY, endX, endY)
        areaPath.lineTo(endX, gBot)
        areaPath.close()
        curveFillPaint.shader = LinearGradient(
            0f, endY, 0f, gBot,
            Color.parseColor("#66FF2E4C"), Color.parseColor("#05FF2E4C"), Shader.TileMode.CLAMP
        )
        canvas.drawPath(areaPath, curveFillPaint)

        graphPath.reset()
        graphPath.moveTo(inL, gBot)
        graphPath.quadTo(cpX, cpY, endX, endY)
        canvas.drawPath(graphPath, curvePaint)

        // Draw Red Plane at tip
        planeBmp?.let { bmp ->
            canvas.save()
            canvas.translate(endX, endY)
            canvas.rotate(-15f)
            val pw = dp(64f)
            val ph = dp(64f)
            tempRect.set(-pw * 0.35f, -ph * 0.58f, pw * 0.65f, ph * 0.42f)
            canvas.drawBitmap(bmp, null, tempRect, null)
            canvas.restore()
        }

        // Multiplier Chips Row (Square-cornered)
        val sampleMults = listOf("1.42x", "3.50x", "12.80x", "48.20x", "2.10x")
        val chipColors = listOf("#38BDF8", "#C084FC", "#34D399", "#FB7185", "#38BDF8")
        val chipW = dp(52f)
        val chipH = dp(22f)
        val chipTop = gBot + dp(10f)
        var cx = inL
        for (i in sampleMults.indices) {
            tempRect.set(cx, chipTop, cx + chipW, chipTop + chipH)
            fillPaint.color = Color.parseColor("#1E293B")
            canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = dp(10.5f)
            textPaint.color = Color.parseColor(chipColors[i])
            canvas.drawText(sampleMults[i], tempRect.centerX(), tempRect.centerY() + dp(3.5f), textPaint)
            cx += chipW + dp(6f)
        }

        // Golden PLAY NOW > Square Button
        val btnTop = chipTop + chipH + dp(12f)
        val btnH = dp(48f)
        playBtnRect.set(inL, btnTop, inR, btnTop + btnH)
        fillPaint.shader = LinearGradient(
            playBtnRect.left, playBtnRect.top, playBtnRect.left, playBtnRect.bottom,
            Color.parseColor("#FACC15"), Color.parseColor("#CA8A04"), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(playBtnRect, sqR, sqR, fillPaint)
        fillPaint.shader = null
        strokePaint.color = Color.parseColor("#FEF08A")
        canvas.drawRoundRect(playBtnRect, sqR, sqR, strokePaint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(16f)
        textPaint.color = Color.parseColor("#0B0E14")
        canvas.drawText("PLAY NOW  >", playBtnRect.centerX(), playBtnRect.centerY() + dp(5.5f), textPaint)

        // 2. TWO SQUARE ACTION TILES: Add Coins & Withdraw
        val row2Top = heroCardRect.bottom + dp(14f)
        val row2H = dp(68f)
        val midGap = dp(12f)
        val colW = (w - pad * 2 - midGap) / 2f

        // Left: Add Coins (+ Deposit)
        addCoinRect.set(pad, row2Top, pad + colW, row2Top + row2H)
        fillPaint.color = Color.parseColor("#112622")
        canvas.drawRoundRect(addCoinRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#1F4E43")
        canvas.drawRoundRect(addCoinRect, sqR, sqR, strokePaint)

        tempRect.set(addCoinRect.left + dp(12f), addCoinRect.centerY() - dp(18f), addCoinRect.left + dp(48f), addCoinRect.centerY() + dp(18f))
        fillPaint.color = Color.parseColor("#163832")
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(17f)
        textPaint.color = Color.parseColor("#FACC15")
        canvas.drawText("₹", tempRect.centerX(), tempRect.centerY() + dp(6f), textPaint)

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = dp(14.5f)
        textPaint.color = Color.WHITE
        canvas.drawText("Add Coins", tempRect.right + dp(10f), addCoinRect.centerY() - dp(3f), textPaint)
        subPaint.textAlign = Paint.Align.LEFT
        subPaint.textSize = dp(11.5f)
        subPaint.color = Color.parseColor("#34D399")
        canvas.drawText("+ Deposit", tempRect.right + dp(10f), addCoinRect.centerY() + dp(14f), subPaint)

        // Right: Withdraw (Instant Cashout)
        withdrawRect.set(addCoinRect.right + midGap, row2Top, w - pad, row2Top + row2H)
        fillPaint.color = Color.parseColor("#1B182E")
        canvas.drawRoundRect(withdrawRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#37306B")
        canvas.drawRoundRect(withdrawRect, sqR, sqR, strokePaint)

        tempRect.set(withdrawRect.left + dp(12f), withdrawRect.centerY() - dp(18f), withdrawRect.left + dp(48f), withdrawRect.centerY() + dp(18f))
        fillPaint.color = Color.parseColor("#272244")
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(16f)
        textPaint.color = Color.parseColor("#A78BFA")
        canvas.drawText("↑", tempRect.centerX(), tempRect.centerY() + dp(5.5f), textPaint)

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = dp(14.5f)
        textPaint.color = Color.WHITE
        canvas.drawText("Withdraw", tempRect.right + dp(10f), withdrawRect.centerY() - dp(3f), textPaint)
        subPaint.textAlign = Paint.Align.LEFT
        subPaint.textSize = dp(11f)
        subPaint.color = Color.parseColor("#A78BFA")
        canvas.drawText("Instant Cashout", tempRect.right + dp(10f), withdrawRect.centerY() + dp(14f), subPaint)

        // 3. HELP & SUPPORT SQUARE TILE (Live Winners Removed)
        val helpTop = row2Top + row2H + dp(14f)
        val helpH = dp(68f)
        helpRect.set(pad, helpTop, w - pad, helpTop + helpH)
        fillPaint.color = Color.parseColor(if (unreadSmsCount > 0) "#2A1418" else "#141B29")
        canvas.drawRoundRect(helpRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor(if (unreadSmsCount > 0) "#EF4444" else "#28354D")
        canvas.drawRoundRect(helpRect, sqR, sqR, strokePaint)

        tempRect.set(helpRect.left + dp(14f), helpRect.centerY() - dp(19f), helpRect.left + dp(52f), helpRect.centerY() + dp(19f))
        fillPaint.color = Color.parseColor("#1E293B")
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(17f)
        textPaint.color = Color.parseColor("#38BDF8")
        canvas.drawText("?", tempRect.centerX(), tempRect.centerY() + dp(6f), textPaint)

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = dp(15f)
        textPaint.color = Color.WHITE
        canvas.drawText("Help & Support", tempRect.right + dp(12f), helpRect.centerY() - dp(3f), textPaint)
        subPaint.textAlign = Paint.Align.LEFT
        subPaint.textSize = dp(12f)
        subPaint.color = Color.parseColor(if (unreadSmsCount > 0) "#FCA5A5" else "#94A3B8")
        canvas.drawText(
            if (unreadSmsCount > 0) "New message from support" else "24x7 Chat Support",
            tempRect.right + dp(12f), helpRect.centerY() + dp(14f), subPaint
        )

        if (unreadSmsCount > 0) {
            val bSize = dp(24f)
            tempRect.set(helpRect.right - dp(16f) - bSize, helpRect.centerY() - bSize / 2f, helpRect.right - dp(16f), helpRect.centerY() + bSize / 2f)
            fillPaint.color = Color.parseColor("#EF4444")
            canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = dp(11.5f)
            textPaint.color = Color.WHITE
            canvas.drawText("$unreadSmsCount", tempRect.centerX(), tempRect.centerY() + dp(4f), textPaint)
        } else {
            textPaint.textAlign = Paint.Align.RIGHT
            textPaint.textSize = dp(18f)
            textPaint.color = Color.parseColor("#94A3B8")
            canvas.drawText("›", helpRect.right - dp(18f), helpRect.centerY() + dp(6f), textPaint)
        }

        canvas.restore()

        // ================= PAGE 1: MY PROFILE (SQUARE CARD) =================
        canvas.save()
        canvas.translate(w + pageOffsetX, 0f)

        val profH = dp(310f)
        tempRect.set(pad, contentTop, w - pad, contentTop + profH)
        fillPaint.color = Color.parseColor("#161E2E")
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#2A364F")
        canvas.drawRoundRect(tempRect, sqR, sqR, strokePaint)

        val pInL = tempRect.left + dp(18f)
        val pInR = tempRect.right - dp(18f)
        var curY = tempRect.top + dp(32f)

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = dp(18f)
        textPaint.color = Color.WHITE
        canvas.drawText("Account Details", pInL, curY, textPaint)
        curY += dp(32f)

        subPaint.textAlign = Paint.Align.LEFT
        subPaint.textSize = dp(12f)
        subPaint.color = Color.parseColor("#94A3B8")

        // 1. TSNUID
        canvas.drawText("TSNUID (8-Digit User ID)", pInL, curY, subPaint)
        curY += dp(22f)
        textPaint.textSize = dp(18f)
        textPaint.color = Color.parseColor("#38BDF8")
        canvas.drawText(userTsnuid.ifEmpty { "Generating..." }, pInL, curY, textPaint)
        curY += dp(14f)
        canvas.drawLine(pInL, curY, pInR, curY, gridPaint)
        curY += dp(24f)

        // 2. Full Name
        canvas.drawText("Full Name", pInL, curY, subPaint)
        curY += dp(21f)
        textPaint.textSize = dp(15.5f)
        textPaint.color = Color.WHITE
        canvas.drawText(userName.ifEmpty { "-" }, pInL, curY, textPaint)
        curY += dp(14f)
        canvas.drawLine(pInL, curY, pInR, curY, gridPaint)
        curY += dp(24f)

        // 3. Email
        canvas.drawText("Email Address", pInL, curY, subPaint)
        curY += dp(21f)
        canvas.drawText(userEmail.ifEmpty { "-" }, pInL, curY, textPaint)
        curY += dp(14f)
        canvas.drawLine(pInL, curY, pInR, curY, gridPaint)
        curY += dp(24f)

        // 4. Mobile Number
        canvas.drawText("Mobile Number", pInL, curY, subPaint)
        curY += dp(21f)
        canvas.drawText(userPhone.ifEmpty { "-" }, pInL, curY, textPaint)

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

                if (tabSlotRect.contains(event.x, event.y)) {
                    switchToPage(0)
                } else if (tabProfRect.contains(event.x, event.y)) {
                    switchToPage(1)
                } else if (currentPage == 0) {
                    if (heroCardRect.contains(event.x, event.y) || playBtnRect.contains(event.x, event.y)) {
                        onSlotSelected?.invoke(1)
                    } else if (addCoinRect.contains(event.x, event.y) || withdrawRect.contains(event.x, event.y) || helpRect.contains(event.x, event.y)) {
                        onHelpClicked?.invoke()
                    }
                }
                return true
            }
        }
        return true
    }
}
