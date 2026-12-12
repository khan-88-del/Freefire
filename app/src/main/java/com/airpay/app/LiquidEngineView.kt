package com.airpay.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import kotlin.math.*

class LiquidEngineView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var onSlotSelected: ((Int) -> Unit)? = null
    var slot1Title: String = "airpay slot 1"
    var slot2Title: String = "airpay slot 2"

    private val glassFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#94A3B8")
        textAlign = Paint.Align.CENTER
        textSize = 32f
    }

    // 1. Liquid Tabs State (Hold & Drag enabled)
    private val tabs = listOf("Feed", "Explore", "airpay", "Slots")
    private var selectedTab = 2
    private var tabBlobX = 0f
    private var tabStretch = 0f
    private var isDraggingTab = false
    private var tabAnimator: ValueAnimator? = null

    // 2. OTP / Slot Fusion State
    private var fusionProgress = 0f
    private var activeSlot = 1

    // 3. Split Confirm State
    private var splitProgress = 0f
    private var deployed = false

    // 4. Live Download Droplet State
    private var downloadProgress = 0f
    private var isDownloading = false
    private var isSaved = false

    private val trackRect = RectF()
    private val itemRect = RectF()
    private val fusionRect = RectF()
    private val splitLeftRect = RectF()
    private val splitRightRect = RectF()
    private val dlRect = RectF()
    private val arcRect = RectF()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val pad = w * 0.07f
        val tabW = (w - pad * 2) / tabs.size
        tabBlobX = pad + tabW * selectedTab + tabW / 2f
    }

    private fun drawGlassShape(
        canvas: Canvas, rect: RectF, radius: Float,
        tintTop: Int, tintBottom: Int, rimColor: Int
    ) {
        glassFill.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            tintTop, tintBottom, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, glassFill)

        rimPaint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            rimColor, Color.parseColor("#1AFFFFFF"), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, rimPaint)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val pad = w * 0.07f
        val cx = w / 2f

        // Header
        textPaint.textSize = 54f
        textPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("airpay", pad, h * 0.07f, textPaint)
        textPaint.textAlign = Paint.Align.CENTER

        // ==========================================
        // 1. LIQUID TABS (Hold & Slide like iOS)
        // ==========================================
        val tabTop = h * 0.11f
        val tabH = 128f
        trackRect.set(pad, tabTop, w - pad, tabTop + tabH)
        drawGlassShape(
            canvas, trackRect, tabH / 2f,
            Color.parseColor("#161D2B"), Color.parseColor("#0D121B"),
            Color.parseColor("#44FFFFFF")
        )

        val tabW = trackRect.width() / tabs.size
        val activeScale = if (isDraggingTab) 1.12f else 1.0f
        val blobHalfW = ((tabW * 0.44f) + tabStretch * 32f) * activeScale
        val blobHalfH = ((tabH * 0.38f) - tabStretch * 6f) * activeScale
        itemRect.set(
            tabBlobX - blobHalfW,
            trackRect.centerY() - blobHalfH,
            tabBlobX + blobHalfW,
            trackRect.centerY() + blobHalfH
        )
        drawGlassShape(
            canvas, itemRect, blobHalfH,
            Color.parseColor(if (isDraggingTab) "#475569" else "#334155"),
            Color.parseColor("#1E293B"),
            Color.parseColor(if (isDraggingTab) "#FF00E5FF" else "#9900E5FF")
        )

        textPaint.textSize = 34f
        val liveIdx = ((tabBlobX - pad) / tabW).toInt().coerceIn(0, tabs.lastIndex)
        for (i in tabs.indices) {
            val tx = pad + tabW * i + tabW / 2f
            textPaint.color = if (i == liveIdx) Color.WHITE else Color.parseColor("#94A3B8")
            canvas.drawText(tabs[i], tx, trackRect.centerY() + 12f, textPaint)
        }

        // ==========================================
        // 2. OTP FUSION (4 Glass Tiles -> 1 Capsule)
        // ==========================================
        val fusTop = h * 0.25f
        val fusH = 155f
        subTextPaint.textSize = 30f
        canvas.drawText(
            if (fusionProgress > 0.85f) "Slot $activeSlot Ready" else "Tap tiles to fuse airpay slot",
            cx, fusTop - 22f, subTextPaint
        )

        val tileCount = 4
        val gap = 24f * (1f - fusionProgress)
        val totalW = w - pad * 2
        val singleW = (totalW - gap * (tileCount - 1)) / tileCount

        if (fusionProgress < 0.85f) {
            for (i in 0 until tileCount) {
                val left = pad + i * (singleW + gap)
                itemRect.set(left, fusTop, left + singleW, fusTop + fusH)
                val r = 28f + fusionProgress * (fusH / 2f - 28f)
                drawGlassShape(
                    canvas, itemRect, r,
                    Color.parseColor("#1E293B"), Color.parseColor("#0F172A"),
                    Color.parseColor("#55FFFFFF")
                )
                if (fusionProgress < 0.3f) {
                    textPaint.color = Color.WHITE
                    textPaint.textSize = 42f
                    canvas.drawText("${i + 1}", itemRect.centerX(), itemRect.centerY() + 14f, textPaint)
                }
            }
        } else {
            fusionRect.set(pad, fusTop, w - pad, fusTop + fusH)
            drawGlassShape(
                canvas, fusionRect, fusH / 2f,
                Color.parseColor("#059669"), Color.parseColor("#064E3B"),
                Color.parseColor("#AA34D399")
            )
            textPaint.color = Color.WHITE
            textPaint.textSize = 42f
            canvas.drawText("✓ ${if (activeSlot == 1) slot1Title else slot2Title}", cx, fusionRect.centerY() + 14f, textPaint)
        }

        // ==========================================
        // 3. SPLIT CONFIRM (1 Pill -> Cancel / Confirm)
        // ==========================================
        val splitTop = h * 0.45f
        val splitH = 145f
        subTextPaint.textSize = 30f
        canvas.drawText(
            when {
                deployed -> "airpay slot 2 launched"
                splitProgress > 0.5f -> "Confirm launch?"
                else -> "Tap to split launch control"
            },
            cx, splitTop - 22f, subTextPaint
        )

        if (deployed || splitProgress <= 0.05f) {
            itemRect.set(pad, splitTop, w - pad, splitTop + splitH)
            val topC = if (deployed) Color.parseColor("#059669") else Color.parseColor("#1E293B")
            val botC = if (deployed) Color.parseColor("#064E3B") else Color.parseColor("#0F172A")
            val rimC = if (deployed) Color.parseColor("#AA34D399") else Color.parseColor("#66FFAB00")
            drawGlassShape(canvas, itemRect, splitH / 2f, topC, botC, rimC)
            textPaint.color = if (deployed) Color.WHITE else Color.parseColor("#FFAB00")
            textPaint.textSize = 40f
            canvas.drawText(
                if (deployed) "✓ $slot2Title" else "⚡ Launch $slot2Title",
                cx, itemRect.centerY() + 14f, textPaint
            )
        } else {
            val midGap = 24f * splitProgress
            val halfW = (totalW - midGap) / 2f
            splitLeftRect.set(pad, splitTop, pad + halfW, splitTop + splitH)
            splitRightRect.set(w - pad - halfW, splitTop, w - pad, splitTop + splitH)

            drawGlassShape(
                canvas, splitLeftRect, splitH / 2f,
                Color.parseColor("#1E293B"), Color.parseColor("#0F172A"),
                Color.parseColor("#44FFFFFF")
            )
            drawGlassShape(
                canvas, splitRightRect, splitH / 2f,
                Color.parseColor("#059669"), Color.parseColor("#064E3B"),
                Color.parseColor("#AA34D399")
            )
            textPaint.color = Color.WHITE
            textPaint.textSize = 38f
            canvas.drawText("Cancel", splitLeftRect.centerX(), splitLeftRect.centerY() + 13f, textPaint)
            canvas.drawText("Confirm", splitRightRect.centerX(), splitRightRect.centerY() + 13f, textPaint)
        }

        // ==========================================
        // 4. LIVE DOWNLOAD (Droplet Condensation Ring)
        // ==========================================
        val dlTop = h * 0.66f
        val dlH = 150f
        subTextPaint.textSize = 30f
        canvas.drawText(
            when {
                isSaved -> "Package cached"
                isDownloading -> "Downloading assets..."
                else -> "Tap to download slot pack"
            },
            cx, dlTop - 22f, subTextPaint
        )

        if (!isDownloading) {
            dlRect.set(pad, dlTop, w - pad, dlTop + dlH)
            val topC = if (isSaved) Color.parseColor("#059669") else Color.parseColor("#1E293B")
            val botC = if (isSaved) Color.parseColor("#064E3B") else Color.parseColor("#0F172A")
            val rimC = if (isSaved) Color.parseColor("#AA34D399") else Color.parseColor("#6600E5FF")
            drawGlassShape(canvas, dlRect, dlH / 2f, topC, botC, rimC)
            textPaint.color = Color.WHITE
            textPaint.textSize = 40f
            canvas.drawText(
                if (isSaved) "✓ Saved · 48 MB" else "Download · 48 MB",
                cx, dlRect.centerY() + 14f, textPaint
            )
        } else {
            val r = dlH * 0.62f
            dlRect.set(cx - r, dlTop + dlH / 2f - r, cx + r, dlTop + dlH / 2f + r)
            drawGlassShape(
                canvas, dlRect, r,
                Color.parseColor("#1E293B"), Color.parseColor("#0B0E14"),
                Color.parseColor("#44FFFFFF")
            )
            val dropOffset = sin(downloadProgress * PI.toFloat() * 6f) * 10f
            canvas.drawCircle(cx, dlRect.bottom + 14f + dropOffset, 12f, rimPaint)

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 10f
                strokeCap = Paint.Cap.ROUND
                color = Color.parseColor("#00E5FF")
            }
            arcRect.set(dlRect.left + 16f, dlRect.top + 16f, dlRect.right - 16f, dlRect.bottom - 16f)
            canvas.drawArc(arcRect, -90f, 360f * downloadProgress, false, ringPaint)

            textPaint.color = Color.WHITE
            textPaint.textSize = 36f
            canvas.drawText("${(downloadProgress * 100).toInt()}%", cx, dlRect.centerY() + 12f, textPaint)
        }
    }

    private fun animateTabTo(idx: Int) {
        val w = width.toFloat()
        val pad = w * 0.07f
        val tabW = (w - pad * 2) / tabs.size
        selectedTab = idx.coerceIn(0, tabs.lastIndex)
        val targetX = pad + tabW * selectedTab + tabW / 2f

        tabAnimator?.cancel()
        tabAnimator = ValueAnimator.ofFloat(tabBlobX, targetX).apply {
            duration = 320L
            interpolator = OvershootInterpolator(1.25f)
            addUpdateListener {
                tabBlobX = it.animatedValue as Float
                tabStretch = sin(it.animatedFraction * PI).toFloat()
                invalidate()
            }
            start()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        val w = width.toFloat()
        val h = height.toFloat()
        val pad = w * 0.07f
        val tabW = (w - pad * 2) / tabs.size
        val minTabX = pad + tabW / 2f
        val maxTabX = w - pad - tabW / 2f

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                // 1. Liquid Tabs Start Drag
                if (y in (h * 0.09f)..(h * 0.11f + 148f)) {
                    tabAnimator?.cancel()
                    isDraggingTab = true
                    val clampedX = x.coerceIn(minTabX, maxTabX)
                    tabStretch = (abs(clampedX - tabBlobX) / 140f).coerceIn(0f, 1f)
                    tabBlobX = clampedX
                    invalidate()
                    return true
                }

                // 2. OTP Fusion Touch
                if (y in (h * 0.25f)..(h * 0.25f + 155f)) {
                    if (fusionProgress > 0.85f) {
                        onSlotSelected?.invoke(activeSlot)
                        activeSlot = if (activeSlot == 1) 2 else 1
                        ValueAnimator.ofFloat(1f, 0f).apply {
                            duration = 350L
                            addUpdateListener { fusionProgress = it.animatedValue as Float; invalidate() }
                            start()
                        }
                    } else {
                        ValueAnimator.ofFloat(fusionProgress, 1f).apply {
                            duration = 450L
                            interpolator = DecelerateInterpolator()
                            addUpdateListener { fusionProgress = it.animatedValue as Float; invalidate() }
                            start()
                        }
                    }
                    return true
                }

                // 3. Split Confirm Touch
                if (y in (h * 0.45f)..(h * 0.45f + 145f)) {
                    if (deployed) {
                        deployed = false
                        splitProgress = 0f
                        invalidate()
                    } else if (splitProgress < 0.5f) {
                        ValueAnimator.ofFloat(0f, 1f).apply {
                            duration = 380L
                            interpolator = OvershootInterpolator(1.1f)
                            addUpdateListener { splitProgress = it.animatedValue as Float; invalidate() }
                            start()
                        }
                    } else {
                        if (x < w / 2f) {
                            ValueAnimator.ofFloat(1f, 0f).apply {
                                duration = 300L
                                addUpdateListener { splitProgress = it.animatedValue as Float; invalidate() }
                                start()
                            }
                        } else {
                            deployed = true
                            onSlotSelected?.invoke(2)
                            invalidate()
                        }
                    }
                    return true
                }

                // 4. Live Download Touch
                if (y in (h * 0.66f)..(h * 0.66f + 150f)) {
                    if (isSaved) {
                        isSaved = false
                        downloadProgress = 0f
                        invalidate()
                    } else if (!isDownloading) {
                        isDownloading = true
                        ValueAnimator.ofFloat(0f, 1f).apply {
                            duration = 2200L
                            addUpdateListener {
                                downloadProgress = it.animatedValue as Float
                                if (downloadProgress >= 1f) {
                                    isDownloading = false
                                    isSaved = true
                                }
                                invalidate()
                            }
                            start()
                        }
                    }
                    return true
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (isDraggingTab) {
                    val clampedX = x.coerceIn(minTabX, maxTabX)
                    val delta = abs(clampedX - tabBlobX)
                    tabStretch = (delta / 45f).coerceIn(0f, 1f)
                    tabBlobX = clampedX
                    invalidate()
                    return true
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isDraggingTab) {
                    isDraggingTab = false
                    tabStretch = 0f
                    val targetIdx = ((tabBlobX - pad) / tabW).toInt().coerceIn(0, tabs.lastIndex)
                    animateTabTo(targetIdx)
                    return true
                }
            }
        }
        return true
    }
}
