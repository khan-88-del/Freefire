package com.airpay.app

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

class AddCoinsActivity : AppCompatActivity() {

    private val BASE_URL = "https://grow-fly.onrender.com"
    private var userUid = ""

    private lateinit var packagesScroll: ScrollView
    private lateinit var processingBox: LinearLayout
    private lateinit var qrBox: LinearLayout

    private lateinit var tvQrAmount: TextView
    private lateinit var tvQrCoins: TextView
    private lateinit var tvQrReqId: TextView
    private lateinit var ivQrCode: ImageView
    private lateinit var qrProgress: ProgressBar

    private var currentUpiUri = ""
    private var currentReqId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("airpay_prefs", MODE_PRIVATE)
        userUid = prefs.getString("user_uid", "") ?: ""

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F8FAFC"))
            fitsSystemWindows = true
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Top White Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            elevation = 4f
            setPadding(32, 32, 32, 32)
        }
        val btnBack = TextView(this).apply {
            text = "←"
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setPadding(4, 0, 26, 0)
            setOnClickListener { finish() }
        }
        val tvHeaderTitle = TextView(this).apply {
            text = "Add Coins"
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnOpenWallet = TextView(this).apply {
            text = "Wallet ›"
            setTextColor(Color.parseColor("#2563EB"))
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setOnClickListener {
                startActivity(Intent(this@AddCoinsActivity, WalletHistoryActivity::class.java))
            }
        }
        header.addView(btnBack)
        header.addView(tvHeaderTitle)
        header.addView(btnOpenWallet)
        root.addView(header)

        // ================= VIEW 1: COIN PACKAGES LIST =================
        packagesScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val pkgContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 28, 32, 32)
        }

        val infoNote = TextView(this).apply {
            text = "Select a coin package below. Coins are credited within 24 hours after payment verification."
            setTextColor(Color.parseColor("#475569"))
            textSize = 13f
            setPadding(0, 0, 0, 24)
        }
        pkgContainer.addView(infoNote)

        val packages = listOf(100, 200, 500, 1000, 10000)
        for (amt in packages) {
            val cardBg = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 14f
                setStroke(2, Color.parseColor("#E2E8F0"))
            }
            val rowCard = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = cardBg
                setPadding(32, 28, 28, 28)
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.bottomMargin = 22
                layoutParams = lp
            }

            val leftCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvCoins = TextView(this).apply {
                text = "$amt Coins"
                setTextColor(Color.parseColor("#0F172A"))
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
            }
            val tvPrice = TextView(this).apply {
                text = "Price: ₹$amt"
                setTextColor(Color.parseColor("#64748B"))
                textSize = 13.5f
                setPadding(0, 4, 0, 0)
            }
            leftCol.addView(tvCoins)
            leftCol.addView(tvPrice)

            val buyBg = GradientDrawable().apply {
                setColor(Color.parseColor("#2563EB"))
                cornerRadius = 12f
            }
            val btnBuy = TextView(this).apply {
                text = "Buy Now"
                setTextColor(Color.WHITE)
                background = buyBg
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setPadding(36, 20, 36, 20)
                setOnClickListener { startPaymentFlow(amt) }
            }

            rowCard.addView(leftCol)
            rowCard.addView(btnBuy)
            pkgContainer.addView(rowCard)
        }
        packagesScroll.addView(pkgContainer)
        root.addView(packagesScroll)

        // ================= VIEW 2: 7-SECOND PAYMENT PROCESSING SCREEN =================
        processingBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setBackgroundColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            setPadding(40, 40, 40, 40)
        }
        val spinner = ProgressBar(this).apply {
            val lp = LinearLayout.LayoutParams(120, 120)
            lp.bottomMargin = 28
            layoutParams = lp
        }
        val tvProcTitle = TextView(this).apply {
            text = "Payment Processing..."
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        val tvProcSub = TextView(this).apply {
            text = "Generating unique fixed-amount QR code, please wait 7 seconds..."
            setTextColor(Color.parseColor("#64748B"))
            textSize = 13.5f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 0)
        }
        processingBox.addView(spinner)
        processingBox.addView(tvProcTitle)
        processingBox.addView(tvProcSub)
        root.addView(processingBox)

        // ================= VIEW 3: FIXED-RATE QR CODE PAGE (NO UPI ID DISPLAYED, NO GOOGLE PAY) =================
        val qrScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        qrBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.GONE
            setPadding(32, 24, 32, 36)
        }

        val qrCardBg = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = 16f
            setStroke(2, Color.parseColor("#CBD5E1"))
        }
        val qrCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = qrCardBg
            setPadding(32, 32, 32, 32)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        tvQrReqId = TextView(this).apply {
            text = "Request ID: -"
            setTextColor(Color.parseColor("#2563EB"))
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
        }
        tvQrAmount = TextView(this).apply {
            text = "Pay Exact: ₹0.00"
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 10, 0, 4)
        }
        tvQrCoins = TextView(this).apply {
            text = "You will receive: 0 Coins"
            setTextColor(Color.parseColor("#16A34A"))
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 0, 20)
        }

        qrProgress = ProgressBar(this)
        ivQrCode = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(540, 540)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        val tvPayRule = TextView(this).apply {
            text = "Pay exact paise amount shown above.\nSupported: PhonePe, Paytm, BHIM & all UPI apps.\n(Google Pay is NOT supported)"
            setTextColor(Color.parseColor("#DC2626"))
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(12, 20, 12, 20)
        }

        val openUpiBg = GradientDrawable().apply {
            setColor(Color.parseColor("#0F172A"))
            cornerRadius = 12f
        }
        val btnOpenUpiApp = TextView(this).apply {
            text = "Pay via UPI App (Exclude Google Pay)"
            setTextColor(Color.WHITE)
            background = openUpiBg
            textSize = 14.5f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { launchNonGpayUpiChooser() }
        }

        val doneBg = GradientDrawable().apply {
            setColor(Color.parseColor("#16A34A"))
            cornerRadius = 12f
        }
        val btnSubmitted = TextView(this).apply {
            text = "I Have Paid • View in Wallet"
            setTextColor(Color.WHITE)
            background = doneBg
            textSize = 14.5f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = 16
            layoutParams = lp
            setOnClickListener {
                Toast.makeText(this@AddCoinsActivity, "Request $currentReqId saved. Approval within 24 hours.", Toast.LENGTH_LONG).show()
                startActivity(Intent(this@AddCoinsActivity, WalletHistoryActivity::class.java))
                finish()
            }
        }

        qrCard.addView(tvQrReqId)
        qrCard.addView(tvQrAmount)
        qrCard.addView(tvQrCoins)
        qrCard.addView(qrProgress)
        qrCard.addView(ivQrCode)
        qrCard.addView(tvPayRule)
        qrCard.addView(btnOpenUpiApp)
        qrCard.addView(btnSubmitted)

        qrBox.addView(qrCard)
        qrScroll.addView(qrBox)
        root.addView(qrScroll)

        setContentView(root)
    }

    private fun startPaymentFlow(packageAmount: Int) {
        if (userUid.isEmpty()) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show()
            return
        }

        packagesScroll.visibility = View.GONE
        qrBox.visibility = View.GONE
        processingBox.visibility = View.VISIBLE

        val startTime = System.currentTimeMillis()

        thread {
            try {
                val conn = (URL("$BASE_URL/api/payment/create").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    connectTimeout = 10000
                    readTimeout = 10000
                    doOutput = true
                }
                val payload = JSONObject().apply {
                    put("uid", userUid)
                    put("package_amount", packageAmount)
                }
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(text)

                val elapsed = System.currentTimeMillis() - startTime
                val waitMore = (7000L - elapsed).coerceAtLeast(0L)

                Handler(Looper.getMainLooper()).postDelayed({
                    if (isFinishing) return@postDelayed
                    if (json.optBoolean("success", false)) {
                        currentReqId = json.optString("request_id", "")
                        val exactAmt = json.optString("exact_pay_amount", "$packageAmount.00")
                        val coins = json.optInt("coins", packageAmount)
                        currentUpiUri = json.optString("upi_uri", "")

                        processingBox.visibility = View.GONE
                        qrBox.visibility = View.VISIBLE

                        tvQrReqId.text = "Request ID: $currentReqId"
                        tvQrAmount.text = "Pay Exact: ₹$exactAmt"
                        tvQrCoins.text = "Package: $coins Coins (Approve in 24hr)"

                        loadQrBitmap(currentUpiUri)
                    } else {
                        processingBox.visibility = View.GONE
                        packagesScroll.visibility = View.VISIBLE
                        Toast.makeText(this, json.optString("message", "Error creating payment"), Toast.LENGTH_LONG).show()
                    }
                }, waitMore)

            } catch (e: Exception) {
                runOnUiThread {
                    processingBox.visibility = View.GONE
                    packagesScroll.visibility = View.VISIBLE
                    Toast.makeText(this, "Network error, please try again", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun loadQrBitmap(upiData: String) {
        qrProgress.visibility = View.VISIBLE
        ivQrCode.setImageBitmap(null)
        thread {
            try {
                val encoded = URLEncoder.encode(upiData, "UTF-8")
                val qrUrl = "https://api.qrserver.com/v1/create-qr-code/?size=450x450&data=$encoded"
                val stream = URL(qrUrl).openStream()
                val bmp: Bitmap? = BitmapFactory.decodeStream(stream)
                stream.close()
                runOnUiThread {
                    qrProgress.visibility = View.GONE
                    if (bmp != null) ivQrCode.setImageBitmap(bmp)
                }
            } catch (_: Exception) {
                runOnUiThread { qrProgress.visibility = View.GONE }
            }
        }
    }

    private fun launchNonGpayUpiChooser() {
        if (currentUpiUri.isEmpty()) return
        val baseIntent = Intent(Intent.ACTION_VIEW, Uri.parse(currentUpiUri))
        val pm = packageManager
        val handlers = pm.queryIntentActivities(baseIntent, PackageManager.MATCH_DEFAULT_ONLY)

        // Exclude Google Pay (com.google.android.apps.nbu.paisa.user)
        val nonGpayIntents = ArrayList<Intent>()
        for (ri in handlers) {
            val pkg = ri.activityInfo.packageName
            if (pkg != "com.google.android.apps.nbu.paisa.user") {
                val targeted = Intent(Intent.ACTION_VIEW, Uri.parse(currentUpiUri)).apply {
                    setPackage(pkg)
                }
                nonGpayIntents.add(targeted)
            }
        }

        if (nonGpayIntents.isEmpty()) {
            Toast.makeText(this, "Scan QR using PhonePe, Paytm, or BHIM (No Google Pay)", Toast.LENGTH_LONG).show()
            return
        }

        val chooser = Intent.createChooser(nonGpayIntents.removeAt(0), "Pay with UPI (Google Pay Excluded)")
        if (nonGpayIntents.isNotEmpty()) {
            chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, nonGpayIntents.toTypedArray())
        }
        startActivity(chooser)
    }
}
