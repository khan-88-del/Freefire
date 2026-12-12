package com.airpay.app

import android.app.Activity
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
import android.text.InputType
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

class AddCoinsActivity : AppCompatActivity() {

    private val BASE_URL = "https://grow-fly.onrender.com"
    private val PICK_SS_REQ = 202
    private var userUid = ""

    private lateinit var packagesScroll: ScrollView
    private lateinit var processingBox: LinearLayout
    private lateinit var qrScroll: ScrollView

    private lateinit var tvQrAmount: TextView
    private lateinit var tvQrCoins: TextView
    private lateinit var ivQrCode: ImageView
    private lateinit var qrProgress: ProgressBar
    private lateinit var etUtr: EditText
    private lateinit var ivSelectedSs: ImageView
    private lateinit var tvPickSsLabel: TextView
    private lateinit var btnSubmitProof: TextView

    private var currentUpiUri = ""
    private var currentReqId = ""
    private var selectedScreenshotB64 = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("airpay_prefs", MODE_PRIVATE)
        userUid = prefs.getString("user_uid", "") ?: ""

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B0F1A"))
            fitsSystemWindows = true
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Top Dark Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0E1320"))
            setPadding(32, 30, 32, 30)
        }
        val btnBack = TextView(this).apply {
            text = "←"
            setTextColor(Color.WHITE)
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setPadding(4, 0, 26, 0)
            setOnClickListener { finish() }
        }
        val tvHeaderTitle = TextView(this).apply {
            text = "Add Coins"
            setTextColor(Color.WHITE)
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnOpenWallet = TextView(this).apply {
            text = "Wallet ›"
            setTextColor(Color.parseColor("#38BDF8"))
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

        // ================= VIEW 1: COIN PACKAGES LIST (MATCHING 337265.JPG DARK STYLE) =================
        packagesScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val pkgContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 32)
        }

        val packages = listOf(100, 200, 500, 1000, 10000)
        for (amt in packages) {
            val cardBg = GradientDrawable().apply {
                setColor(Color.parseColor("#161E31"))
                cornerRadius = 14f
                setStroke(2, Color.parseColor("#2A3752"))
            }
            val rowCard = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = cardBg
                setPadding(30, 26, 26, 26)
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.bottomMargin = 18
                layoutParams = lp
            }

            val leftCol = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvCoins = TextView(this).apply {
                text = "● $amt Coins"
                setTextColor(Color.parseColor("#FACC15"))
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
            }
            val tvPrice = TextView(this).apply {
                text = "₹$amt"
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 14f
                setPadding(0, 4, 0, 0)
            }
            leftCol.addView(tvCoins)
            leftCol.addView(tvPrice)

            val buyBg = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#2563EB"), Color.parseColor("#9333EA"))
            ).apply {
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
            setBackgroundColor(Color.parseColor("#0B0F1A"))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            setPadding(40, 40, 40, 40)
        }
        val spinner = ProgressBar(this).apply {
            val lp = LinearLayout.LayoutParams(110, 110)
            lp.bottomMargin = 24
            layoutParams = lp
        }
        val tvProcTitle = TextView(this).apply {
            text = "Payment Processing..."
            setTextColor(Color.WHITE)
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        processingBox.addView(spinner)
        processingBox.addView(tvProcTitle)
        root.addView(processingBox)

        // ================= VIEW 3: CLEAN QR + UTR INPUT + MANDATORY SCREENSHOT UPLOAD =================
        qrScroll = ScrollView(this).apply {
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val qrBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(26, 20, 26, 36)
        }

        val qrCardBg = GradientDrawable().apply {
            setColor(Color.parseColor("#161E31"))
            cornerRadius = 16f
            setStroke(2, Color.parseColor("#2A3752"))
        }
        val qrCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = qrCardBg
            setPadding(28, 28, 28, 28)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        tvQrAmount = TextView(this).apply {
            text = "₹0.00"
            setTextColor(Color.parseColor("#FACC15"))
            textSize = 28f
            setTypeface(null, Typeface.BOLD)
        }
        tvQrCoins = TextView(this).apply {
            text = "0 Coins"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 2, 0, 18)
        }

        // Crisp White QR Frame so scanner reads cleanly on any phone
        val whiteQrWrapBg = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = 14f
        }
        val whiteQrWrap = FrameLayout(this).apply {
            background = whiteQrWrapBg
            setPadding(22, 22, 22, 22)
            layoutParams = LinearLayout.LayoutParams(520, 520)
        }
        qrProgress = ProgressBar(this).apply {
            layoutParams = FrameLayout.LayoutParams(90, 90, Gravity.CENTER)
        }
        ivQrCode = ImageView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        whiteQrWrap.addView(ivQrCode)
        whiteQrWrap.addView(qrProgress)

        val openUpiBg = GradientDrawable().apply {
            setColor(Color.parseColor("#1E293B"))
            cornerRadius = 12f
            setStroke(2, Color.parseColor("#38BDF8"))
        }
        val btnOpenUpiApp = TextView(this).apply {
            text = "Pay via UPI App (No Google Pay)"
            setTextColor(Color.parseColor("#38BDF8"))
            background = openUpiBg
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(20, 20, 20, 20)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = 18
            lp.bottomMargin = 18
            layoutParams = lp
            setOnClickListener { launchNonGpayUpiChooser() }
        }

        // UTR Number Input Box
        val utrInputBg = GradientDrawable().apply {
            setColor(Color.parseColor("#0B0F1A"))
            cornerRadius = 12f
            setStroke(2, Color.parseColor("#334155"))
        }
        etUtr = EditText(this).apply {
            hint = "Enter 12-Digit UTR Number"
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            background = utrInputBg
            inputType = InputType.TYPE_CLASS_NUMBER
            setPadding(30, 24, 30, 24)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = 14
            layoutParams = lp
        }

        // Mandatory Screenshot Upload Box
        val uploadBoxBg = GradientDrawable().apply {
            setColor(Color.parseColor("#0B0F1A"))
            cornerRadius = 12f
            setStroke(2, Color.parseColor("#38BDF8"))
        }
        val uploadBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = uploadBoxBg
            setPadding(24, 24, 24, 24)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = 16
            layoutParams = lp
            setOnClickListener {
                val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
                startActivityForResult(Intent.createChooser(intent, "Upload Payment Screenshot"), PICK_SS_REQ)
            }
        }
        tvPickSsLabel = TextView(this).apply {
            text = "📷 Upload Payment Screenshot (Required)"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        ivSelectedSs = ImageView(this).apply {
            visibility = View.GONE
            adjustViewBounds = true
            maxHeight = 320
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = 12
            layoutParams = lp
        }
        uploadBox.addView(tvPickSsLabel)
        uploadBox.addView(ivSelectedSs)

        // Submit UTR + Screenshot Button
        val submitBg = GradientDrawable().apply {
            setColor(Color.parseColor("#16A34A"))
            cornerRadius = 12f
        }
        btnSubmitProof = TextView(this).apply {
            text = "Submit Payment"
            setTextColor(Color.WHITE)
            background = submitBg
            textSize = 15.5f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { submitPaymentProof() }
        }

        qrCard.addView(tvQrAmount)
        qrCard.addView(tvQrCoins)
        qrCard.addView(whiteQrWrap)
        qrCard.addView(btnOpenUpiApp)
        qrCard.addView(etUtr)
        qrCard.addView(uploadBox)
        qrCard.addView(btnSubmitProof)

        qrBox.addView(qrCard)
        qrScroll.addView(qrBox)
        root.addView(qrScroll)

        setContentView(root)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_SS_REQ && resultCode == Activity.RESULT_OK && data?.data != null) {
            val uri: Uri = data.data!!
            try {
                val inputStream = contentResolver.openInputStream(uri)
                val orig = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (orig != null) {
                    val maxW = 720
                    val scale = if (orig.width > maxW) maxW.toFloat() / orig.width else 1f
                    val scaled = Bitmap.createScaledBitmap(
                        orig,
                        (orig.width * scale).toInt(),
                        (orig.height * scale).toInt(),
                        true
                    )
                    val baos = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 75, baos)
                    selectedScreenshotB64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)

                    ivSelectedSs.setImageBitmap(scaled)
                    ivSelectedSs.visibility = View.VISIBLE
                    tvPickSsLabel.text = "✓ Screenshot Selected (Tap to Change)"
                    tvPickSsLabel.setTextColor(Color.parseColor("#34D399"))
                }
            } catch (_: Exception) {
                Toast.makeText(this, "Failed to load screenshot", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startPaymentFlow(packageAmount: Int) {
        if (userUid.isEmpty()) {
            Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show()
            return
        }

        selectedScreenshotB64 = ""
        etUtr.setText("")
        ivSelectedSs.visibility = View.GONE
        tvPickSsLabel.text = "📷 Upload Payment Screenshot (Required)"
        tvPickSsLabel.setTextColor(Color.parseColor("#38BDF8"))

        packagesScroll.visibility = View.GONE
        qrScroll.visibility = View.GONE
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
                        qrScroll.visibility = View.VISIBLE

                        tvQrAmount.text = "₹$exactAmt"
                        tvQrCoins.text = "$coins Coins"

                        loadQrBitmap(currentUpiUri)
                    } else {
                        processingBox.visibility = View.GONE
                        packagesScroll.visibility = View.VISIBLE
                        Toast.makeText(this, json.optString("message", "Error"), Toast.LENGTH_LONG).show()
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

    private fun submitPaymentProof() {
        val utrVal = etUtr.text.toString().trim()
        if (utrVal.length < 10) {
            Toast.makeText(this, "Please enter valid 12-digit UTR number", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedScreenshotB64.isEmpty()) {
            Toast.makeText(this, "Please upload payment screenshot", Toast.LENGTH_SHORT).show()
            return
        }

        btnSubmitProof.isEnabled = false
        btnSubmitProof.text = "Uploading Screenshot..."

        thread {
            try {
                val conn = (URL("$BASE_URL/api/payment/submit-proof").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    connectTimeout = 20000
                    readTimeout = 20000
                    doOutput = true
                }
                val payload = JSONObject().apply {
                    put("request_id", currentReqId)
                    put("utr", utrVal)
                    put("screenshot", selectedScreenshotB64)
                }
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val respText = stream.bufferedReader().use { it.readText() }
                val json = JSONObject(respText)

                runOnUiThread {
                    btnSubmitProof.isEnabled = true
                    btnSubmitProof.text = "Submit Payment"
                    if (json.optBoolean("success", false)) {
                        Toast.makeText(this, "Submitted! Coins will be approved in 24hr.", Toast.LENGTH_LONG).show()
                        startActivity(Intent(this, WalletHistoryActivity::class.java))
                        finish()
                    } else {
                        Toast.makeText(this, json.optString("message", "Upload failed"), Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    btnSubmitProof.isEnabled = true
                    btnSubmitProof.text = "Submit Payment"
                    Toast.makeText(this, "Upload timeout, please retry", Toast.LENGTH_SHORT).show()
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
                val qrUrl = "https://api.qrserver.com/v1/create-qr-code/?size=480x480&margin=10&data=$encoded"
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
            Toast.makeText(this, "Scan QR using PhonePe, Paytm, or BHIM", Toast.LENGTH_LONG).show()
            return
        }

        val chooser = Intent.createChooser(nonGpayIntents.removeAt(0), "Pay with UPI")
        if (nonGpayIntents.isNotEmpty()) {
            chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, nonGpayIntents.toTypedArray())
        }
        startActivity(chooser)
    }
}
