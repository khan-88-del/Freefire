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
    var onAddCoinsClicked: (() -> Unit)? = null
    var onWalletClicked: (() -> Unit)? = null
    var onHelpClicked: (() -> Unit)? = null
    var onEditNameClicked: (() -> Unit)? = null
    var onLogoutClicked: (() -> Unit)? = null

    var slot1Title: String = "AIRPAY SLOT 1"
    var unreadSmsCount: Int = 0

    var userTsnuid: String = ""
    var userName: String = ""
    var userEmail: String = ""
    var userPhone: String = ""
    var userCoins: Int = 0

    private var currentPage = 0 // 0 = Game Slots, 1 = My Profile
    private var pageOffsetX = 0f
    private var downX = 0f
    private var downY = 0f
    private var isSwiping = false

    private val density = resources.displayMetrics.density
    private fun dp(v: Float): Float = v * density
    private val sqR = dp(6f)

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
        strokeWidth = dp(1.1f)
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(0.8f)
        color = Color.parseColor("#E2E8F0")
    }
    private val curvePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2.8f)
        color = Color.parseColor("#E11D48")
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
    private val walletRect = RectF()
    private val withdrawRect = RectF()
    private val helpRect = RectF()

    private val editNameBtnRect = RectF()
    private val profSupportRect = RectF()
    private val logoutBtnRect = RectF()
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

        // Clean Crisp Off-White Surface (#F8FAFC)
        canvas.drawColor(Color.parseColor("#F8FAFC"))

        // ================= TOP SQUARE TABS (Game Slots | My Profile) =================
        val tabTop = dp(8f)
        val tabH = dp(40f)
        tempRect.set(pad, tabTop, w - pad, tabTop + tabH)
        fillPaint.shader = null
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#CBD5E1")
        canvas.drawRoundRect(tempRect, sqR, sqR, strokePaint)

        val halfW = (tempRect.width() - dp(6f)) / 2f
        tabSlotRect.set(tempRect.left + dp(3f), tabTop + dp(3f), tempRect.left + dp(3f) + halfW, tabTop + tabH - dp(3f))
        tabProfRect.set(tabSlotRect.right, tabTop + dp(3f), tempRect.right - dp(3f), tabTop + tabH - dp(3f))

        val activeProg = (-pageOffsetX / w).coerceIn(0f, 1f)
        val actL = tabSlotRect.left + (tabProfRect.left - tabSlotRect.left) * activeProg
        tempRect.set(actL, tabSlotRect.top, actL + halfW, tabSlotRect.bottom)
        fillPaint.color = Color.parseColor("#0F172A") // Deep Slate Fintech Tab
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(13.5f)
        textPaint.color = if (activeProg < 0.5f) Color.WHITE else Color.parseColor("#475569")
        canvas.drawText("Game Slots", tabSlotRect.centerX(), tabSlotRect.centerY() + dp(4.5f), textPaint)

        textPaint.color = if (activeProg >= 0.5f) Color.WHITE else Color.parseColor("#475569")
        canvas.drawText("My Profile", tabProfRect.centerX(), tabProfRect.centerY() + dp(4.5f), textPaint)

        val contentTop = tabTop + tabH + dp(12f)

        // ================= PAGE 0: CLEAN FINTECH WHITE LOBBY =================
        canvas.save()
        canvas.translate(pageOffsetX, 0f)

        // 1. HERO CARD: AIRPAY SLOT 1 (Crisp White Card + Subtle Shadow)
        val heroH = dp(276f)
        heroCardRect.set(pad, contentTop, w - pad, contentTop + heroH)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(heroCardRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(heroCardRect, sqR, sqR, strokePaint)

        val inL = heroCardRect.left + dp(16f)
        val inR = heroCardRect.right - dp(16f)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = dp(19f)
        textPaint.color = Color.parseColor("#0F172A")
        canvas.drawText(slot1Title.uppercase(), inL, heroCardRect.top + dp(30f), textPaint)

        subPaint.textAlign = Paint.Align.LEFT
        subPaint.textSize = dp(12f)
        subPaint.color = Color.parseColor("#64748B")
        canvas.drawText("Aviator Crash Game • High Multiplier", inL, heroCardRect.top + dp(49f), subPaint)

        // LIVE badge
        val badgeW = dp(122f)
        val badgeH = dp(23f)
        tempRect.set(inR - badgeW, heroCardRect.top + dp(14f), inR, heroCardRect.top + dp(14f) + badgeH)
        fillPaint.color = Color.parseColor("#F1F5F9")
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#CBD5E1")
        canvas.drawRoundRect(tempRect, sqR, sqR, strokePaint)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(10f)
        textPaint.color = Color.parseColor("#16A34A")
        canvas.drawText("● LIVE • 1,428 PLAYING", tempRect.centerX(), tempRect.centerY() + dp(3.5f), textPaint)

        // Mini Graph Preview
        val gTop = heroCardRect.top + dp(64f)
        val gBot = heroCardRect.top + dp(160f)
        val gSpan = gBot - gTop
        for (i in 0..4) {
            val gy = gTop + (gSpan / 4f) * i
            canvas.drawLine(inL, gy, inR, gy, gridPaint)
        }

        val endX = inR - dp(46f)
        val endY = gTop + dp(18f)
        val cpX = inL + (endX - inL) * 0.58f
        val cpY = gBot - dp(10f)

        areaPath.reset()
        areaPath.moveTo(inL, gBot)
        areaPath.quadTo(cpX, cpY, endX, endY)
        areaPath.lineTo(endX, gBot)
        areaPath.close()
        curveFillPaint.shader = LinearGradient(
            0f, endY, 0f, gBot,
            Color.parseColor("#33E11D48"), Color.parseColor("#04E11D48"), Shader.TileMode.CLAMP
        )
        canvas.drawPath(areaPath, curveFillPaint)

        graphPath.reset()
        graphPath.moveTo(inL, gBot)
        graphPath.quadTo(cpX, cpY, endX, endY)
        canvas.drawPath(graphPath, curvePaint)

        planeBmp?.let { bmp ->
            canvas.save()
            canvas.translate(endX, endY)
            canvas.rotate(-15f)
            val pw = dp(62f)
            val ph = dp(62f)
            tempRect.set(-pw * 0.35f, -ph * 0.58f, pw * 0.65f, ph * 0.42f)
            canvas.drawBitmap(bmp, null, tempRect, null)
            canvas.restore()
        }

        // Clean Neutral Multiplier Chips
        val sampleMults = listOf("1.42x", "3.50x", "12.80x", "48.20x", "2.10x")
        val chipW = dp(52f)
        val chipH = dp(22f)
        val chipTop = gBot + dp(10f)
        var cx = inL
        for (i in sampleMults.indices) {
            tempRect.set(cx, chipTop, cx + chipW, chipTop + chipH)
            fillPaint.color = Color.parseColor("#F1F5F9")
            canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = dp(10.5f)
            textPaint.color = Color.parseColor("#334155")
            canvas.drawText(sampleMults[i], tempRect.centerX(), tempRect.centerY() + dp(3.5f), textPaint)
            cx += chipW + dp(6f)
        }

        // Primary Electric Blue PLAY NOW > Button
        val btnTop = chipTop + chipH + dp(12f)
        val btnH = dp(48f)
        playBtnRect.set(inL, btnTop, inR, btnTop + btnH)
        fillPaint.color = Color.parseColor("#2563EB")
        canvas.drawRoundRect(playBtnRect, sqR, sqR, fillPaint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(15.5f)
        textPaint.color = Color.WHITE
        canvas.drawText("PLAY NOW  >", playBtnRect.centerX(), playBtnRect.centerY() + dp(5.5f), textPaint)

        // 2. THREE CLEAN WHITE ACTION TILES: Add Coins | Wallet | Withdraw
        val row2Top = heroCardRect.bottom + dp(12f)
        val row2H = dp(74f)
        val gap3 = dp(8f)
        val col3W = (w - pad * 2 - gap3 * 2) / 3f

        // Tile A: Add Coins
        addCoinRect.set(pad, row2Top, pad + col3W, row2Top + row2H)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(addCoinRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(addCoinRect, sqR, sqR, strokePaint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(17f)
        textPaint.color = Color.parseColor("#16A34A")
        canvas.drawText("+ ₹", addCoinRect.centerX(), addCoinRect.top + dp(28f), textPaint)
        textPaint.textSize = dp(13f)
        textPaint.color = Color.parseColor("#0F172A")
        canvas.drawText("Add Coins", addCoinRect.centerX(), addCoinRect.top + dp(48f), textPaint)
        subPaint.textAlign = Paint.Align.CENTER
        subPaint.textSize = dp(10.5f)
        subPaint.color = Color.parseColor("#64748B")
        canvas.drawText("Buy Pack", addCoinRect.centerX(), addCoinRect.top + dp(63f), subPaint)

        // Tile B: Wallet (Pending Requests & 24hr Approval Status)
        walletRect.set(addCoinRect.right + gap3, row2Top, addCoinRect.right + gap3 + col3W, row2Top + row2H)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(walletRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(walletRect, sqR, sqR, strokePaint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(16f)
        textPaint.color = Color.parseColor("#2563EB")
        canvas.drawText("▤", walletRect.centerX(), walletRect.top + dp(28f), textPaint)
        textPaint.textSize = dp(13f)
        textPaint.color = Color.parseColor("#0F172A")
        canvas.drawText("Wallet", walletRect.centerX(), walletRect.top + dp(48f), textPaint)
        subPaint.textAlign = Paint.Align.CENTER
        subPaint.textSize = dp(10.5f)
        subPaint.color = Color.parseColor("#64748B")
        canvas.drawText("Requests", walletRect.centerX(), walletRect.top + dp(63f), subPaint)

        // Tile C: Withdraw
        withdrawRect.set(walletRect.right + gap3, row2Top, w - pad, row2Top + row2H)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(withdrawRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(withdrawRect, sqR, sqR, strokePaint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(16f)
        textPaint.color = Color.parseColor("#0F172A")
        canvas.drawText("↑", withdrawRect.centerX(), withdrawRect.top + dp(28f), textPaint)
        textPaint.textSize = dp(13f)
        textPaint.color = Color.parseColor("#0F172A")
        canvas.drawText("Withdraw", withdrawRect.centerX(), withdrawRect.top + dp(48f), textPaint)
        subPaint.textAlign = Paint.Align.CENTER
        subPaint.textSize = dp(10.5f)
        subPaint.color = Color.parseColor("#64748B")
        canvas.drawText("Cashout", withdrawRect.centerX(), withdrawRect.top + dp(63f), subPaint)

        // 3. HELP & SUPPORT CLEAN WHITE TILE
        val helpTop = row2Top + row2H + dp(12f)
        val helpH = dp(66f)
        helpRect.set(pad, helpTop, w - pad, helpTop + helpH)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(helpRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor(if (unreadSmsCount > 0) "#EF4444" else "#E2E8F0")
        canvas.drawRoundRect(helpRect, sqR, sqR, strokePaint)

        tempRect.set(helpRect.left + dp(14f), helpRect.centerY() - dp(18f), helpRect.left + dp(50f), helpRect.centerY() + dp(18f))
        fillPaint.color = Color.parseColor("#F1F5F9")
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(16f)
        textPaint.color = Color.parseColor("#0F172A")
        canvas.drawText("?", tempRect.centerX(), tempRect.centerY() + dp(5.5f), textPaint)

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = dp(14.5f)
        textPaint.color = Color.parseColor("#0F172A")
        canvas.drawText("Help & Support", tempRect.right + dp(12f), helpRect.centerY() - dp(3f), textPaint)
        subPaint.textAlign = Paint.Align.LEFT
        subPaint.textSize = dp(11.5f)
        subPaint.color = Color.parseColor(if (unreadSmsCount > 0) "#DC2626" else "#64748B")
        canvas.drawText(
            if (unreadSmsCount > 0) "New message from support" else "24x7 Customer Support",
            tempRect.right + dp(12f), helpRect.centerY() + dp(14f), subPaint
        )

        if (unreadSmsCount > 0) {
            val bSize = dp(24f)
            tempRect.set(helpRect.right - dp(16f) - bSize, helpRect.centerY() - bSize / 2f, helpRect.right - dp(16f), helpRect.centerY() + bSize / 2f)
            fillPaint.color = Color.parseColor("#DC2626")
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

        // ================= PAGE 1: CLEAN WHITE MY PROFILE + EDIT NAME + RED LOGOUT =================
        canvas.save()
        canvas.translate(w + pageOffsetX, 0f)

        // 1. Profile Identity Card
        val bannerTop = contentTop
        val bannerH = dp(84f)
        tempRect.set(pad, bannerTop, w - pad, bannerTop + bannerH)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(tempRect, sqR, sqR, strokePaint)

        val avSize = dp(50f)
        val avL = tempRect.left + dp(14f)
        val avT = tempRect.centerY() - avSize / 2f
        val avRect = RectF(avL, avT, avL + avSize, avT + avSize)
        fillPaint.color = Color.parseColor("#0F172A")
        canvas.drawRoundRect(avRect, sqR, sqR, fillPaint)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(21f)
        textPaint.color = Color.WHITE
        val firstChar = (userName.firstOrNull() ?: 'U').uppercaseChar().toString()
        canvas.drawText(firstChar, avRect.centerX(), avRect.centerY() + dp(7.5f), textPaint)

        val infoX = avRect.right + dp(14f)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = dp(16.5f)
        textPaint.color = Color.parseColor("#0F172A")
        canvas.drawText(userName.ifEmpty { "User" }, infoX, tempRect.centerY() - dp(4f), textPaint)

        subPaint.textAlign = Paint.Align.LEFT
        subPaint.textSize = dp(12f)
        subPaint.color = Color.parseColor("#2563EB")
        canvas.drawText("TSNUID: ${userTsnuid.ifEmpty { "Pending" }}", infoX, tempRect.centerY() + dp(15f), subPaint)

        val edW = dp(74f)
        val edH = dp(32f)
        editNameBtnRect.set(tempRect.right - dp(14f) - edW, tempRect.centerY() - edH / 2f, tempRect.right - dp(14f), tempRect.centerY() + edH / 2f)
        fillPaint.color = Color.parseColor("#F8FAFC")
        canvas.drawRoundRect(editNameBtnRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#CBD5E1")
        canvas.drawRoundRect(editNameBtnRect, sqR, sqR, strokePaint)
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(12f)
        textPaint.color = Color.parseColor("#0F172A")
        canvas.drawText("✎ Edit", editNameBtnRect.centerX(), editNameBtnRect.centerY() + dp(4f), textPaint)

        // 2. 3-Column Summary Cards
        val statTop = bannerTop + bannerH + dp(10f)
        val statH = dp(62f)
        val sGap = dp(8f)
        val sColW = (w - pad * 2 - sGap * 2) / 3f

        val statTitles = listOf("Coins", "Status", "TSNUID")
        val statVals = listOf("$userCoins", "Active", userTsnuid.ifEmpty { "-" })

        for (i in 0..2) {
            val sl = pad + i * (sColW + sGap)
            tempRect.set(sl, statTop, sl + sColW, statTop + statH)
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
            strokePaint.color = Color.parseColor("#E2E8F0")
            canvas.drawRoundRect(tempRect, sqR, sqR, strokePaint)

            subPaint.textAlign = Paint.Align.CENTER
            subPaint.textSize = dp(11f)
            subPaint.color = Color.parseColor("#64748B")
            canvas.drawText(statTitles[i], tempRect.centerX(), tempRect.top + dp(22f), subPaint)

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.textSize = dp(13.5f)
            textPaint.color = if (i == 1) Color.parseColor("#16A34A") else Color.parseColor("#0F172A")
            canvas.drawText(statVals[i], tempRect.centerX(), tempRect.top + dp(44f), textPaint)
        }

        // 3. Detailed Account Card
        val detTop = statTop + statH + dp(10f)
        val detH = dp(192f)
        tempRect.set(pad, detTop, w - pad, detTop + detH)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(tempRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(tempRect, sqR, sqR, strokePaint)

        val dL = tempRect.left + dp(16f)
        val dR = tempRect.right - dp(16f)
        var dy = tempRect.top + dp(25f)

        subPaint.textAlign = Paint.Align.LEFT
        subPaint.textSize = dp(11.5f)
        subPaint.color = Color.parseColor("#64748B")
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = dp(14.5f)
        textPaint.color = Color.parseColor("#0F172A")

        canvas.drawText("Full Name", dL, dy, subPaint)
        dy += dp(19f)
        canvas.drawText(userName.ifEmpty { "-" }, dL, dy, textPaint)
        dy += dp(12f)
        canvas.drawLine(dL, dy, dR, dy, gridPaint)
        dy += dp(22f)

        canvas.drawText("Email Address", dL, dy, subPaint)
        dy += dp(19f)
        canvas.drawText(userEmail.ifEmpty { "-" }, dL, dy, textPaint)
        dy += dp(12f)
        canvas.drawLine(dL, dy, dR, dy, gridPaint)
        dy += dp(22f)

        canvas.drawText("Mobile Number", dL, dy, subPaint)
        dy += dp(19f)
        canvas.drawText(userPhone.ifEmpty { "-" }, dL, dy, textPaint)

        // 4. Support Row
        val pSupTop = detTop + detH + dp(10f)
        val pSupH = dp(50f)
        profSupportRect.set(pad, pSupTop, w - pad, pSupTop + pSupH)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(profSupportRect, sqR, sqR, fillPaint)
        strokePaint.color = Color.parseColor("#E2E8F0")
        canvas.drawRoundRect(profSupportRect, sqR, sqR, strokePaint)

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = dp(14f)
        textPaint.color = Color.parseColor("#0F172A")
        canvas.drawText("Help & Support Desk", profSupportRect.left + dp(16f), profSupportRect.centerY() + dp(5f), textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.color = Color.parseColor("#2563EB")
        canvas.drawText("Open Chat ›", profSupportRect.right - dp(16f), profSupportRect.centerY() + dp(5f), textPaint)

        // 5. RED LOGOUT BUTTON AT BOTTOM OF PROFILE
        val logTop = pSupTop + pSupH + dp(12f)
        val logH = dp(48f)
        logoutBtnRect.set(pad, logTop, w - pad, logTop + logH)
        fillPaint.color = Color.parseColor("#DC2626")
        canvas.drawRoundRect(logoutBtnRect, sqR, sqR, fillPaint)

        textPaint.textAlign = Paint.Align.CENTER
        textPaint.textSize = dp(15f)
        textPaint.color = Color.WHITE
        canvas.drawText("LOGOUT", logoutBtnRect.centerX(), logoutBtnRect.centerY() + dp(5.5f), textPaint)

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
                    } else if (addCoinRect.contains(event.x, event.y)) {
                        onAddCoinsClicked?.invoke()
                    } else if (walletRect.contains(event.x, event.y)) {
                        onWalletClicked?.invoke()
                    } else if (withdrawRect.contains(event.x, event.y) || helpRect.contains(event.x, event.y)) {
                        onHelpClicked?.invoke()
                    }
                } else if (currentPage == 1) {
                    if (editNameBtnRect.contains(event.x, event.y)) {
                        onEditNameClicked?.invoke()
                    } else if (profSupportRect.contains(event.x, event.y)) {
                        onHelpClicked?.invoke()
                    } else if (logoutBtnRect.contains(event.x, event.y)) {
                        onLogoutClicked?.invoke()
                    }
                }
                return true
            }
        }
        return true
    }
}
