package com.airpay.app

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class WalletHistoryActivity : AppCompatActivity() {

    private val BASE_URL = "https://grow-fly.onrender.com"
    private lateinit var listContainer: LinearLayout
    private lateinit var tvWalletBal: TextView
    private var userUid = ""
    private var isFetching = false

    private val pollHandler = Handler(Looper.getMainLooper())
    private lateinit var pollRunnable: Runnable

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("airpay_prefs", MODE_PRIVATE)
        userUid = prefs.getString("user_uid", "") ?: ""
        val bal = prefs.getInt("user_balance", 0)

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
        val tvTitle = TextView(this).apply {
            text = "Wallet & Requests"
            setTextColor(Color.WHITE)
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnAdd = TextView(this).apply {
            text = "+ Add Coins"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setOnClickListener {
                startActivity(Intent(this@WalletHistoryActivity, AddCoinsActivity::class.java))
            }
        }
        header.addView(btnBack)
        header.addView(tvTitle)
        header.addView(btnAdd)
        root.addView(header)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        val bodyCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(26, 22, 26, 32)
        }

        // Gradient Balance Summary Card
        val balCardBg = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.parseColor("#1E293B"), Color.parseColor("#161E31"))
        ).apply {
            cornerRadius = 16f
            setStroke(2, Color.parseColor("#38BDF8"))
        }
        val balCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = balCardBg
            setPadding(30, 26, 30, 26)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.bottomMargin = 18
            layoutParams = lp
        }
        val lbl = TextView(this).apply {
            text = "AVAILABLE WALLET COINS"
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
        }
        tvWalletBal = TextView(this).apply {
            text = "● $bal Coins"
            setTextColor(Color.parseColor("#FACC15"))
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 6, 0, 8)
        }
        val notice24 = TextView(this).apply {
            text = "⏳ All pending requests approve in 24hr"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
        }
        balCard.addView(lbl)
        balCard.addView(tvWalletBal)
        balCard.addView(notice24)
        bodyCol.addView(balCard)

        listContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        bodyCol.addView(listContainer)
        scroll.addView(bodyCol)
        root.addView(scroll)

        setContentView(root)

        pollRunnable = object : Runnable {
            override fun run() {
                fetchRequests()
                pollHandler.postDelayed(this, 2500L)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        pollHandler.post(pollRunnable)
    }

    override fun onPause() {
        super.onPause()
        pollHandler.removeCallbacks(pollRunnable)
    }

    private fun fetchRequests() {
        if (isFetching || userUid.isEmpty()) return
        isFetching = true

        thread {
            try {
                val conn = (URL("$BASE_URL/api/payment/user/$userUid").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(text)
                if (json.optBoolean("success", false)) {
                    val arr = json.optJSONArray("requests") ?: JSONArray()
                    runOnUiThread { renderRequests(arr) }
                }
            } catch (_: Exception) {
            } finally {
                isFetching = false
            }
        }
    }

    private fun renderRequests(arr: JSONArray) {
        val prefs = getSharedPreferences("airpay_prefs", MODE_PRIVATE)
        tvWalletBal.text = "● ${prefs.getInt("user_balance", 0)} Coins"

        listContainer.removeAllViews()
        if (arr.length() == 0) {
            val empty = TextView(this).apply {
                text = "No payment requests yet."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(20, 60, 20, 20)
            }
            listContainer.addView(empty)
            return
        }

        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            val reqId = item.optString("request_id", "-")
            val exactAmt = item.optString("exact_pay_amount", "0.00")
            val coins = item.optInt("coins", 0)
            val status = item.optString("status", "PENDING")
            val timeStr = item.optString("time_str", "")
            val ssUrl = item.optString("screenshot_url", "")

            val borderColor = when (status) {
                "APPROVED" -> Color.parseColor("#16A34A")
                "REJECTED" -> Color.parseColor("#DC2626")
                else -> Color.parseColor("#F59E0B")
            }

            val cardBg = GradientDrawable().apply {
                setColor(Color.parseColor("#161E31"))
                cornerRadius = 14f
                setStroke(2, borderColor)
            }
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBg
                setPadding(26, 22, 26, 22)
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.bottomMargin = 16
                layoutParams = lp
            }

            val topRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val tvId = TextView(this).apply {
                text = reqId
                setTextColor(Color.parseColor("#38BDF8"))
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }

            val badgeBg = GradientDrawable().apply {
                cornerRadius = 10f
                setColor(
                    when (status) {
                        "APPROVED" -> Color.parseColor("#0E2A22")
                        "REJECTED" -> Color.parseColor("#2A1418")
                        else -> Color.parseColor("#292111")
                    }
                )
            }
            val tvStatus = TextView(this).apply {
                text = if (status == "PENDING") "PENDING • Approve in 24hr" else status
                textSize = 11.5f
                background = badgeBg
                setPadding(16, 8, 16, 8)
                setTypeface(null, Typeface.BOLD)
                setTextColor(
                    when (status) {
                        "APPROVED" -> Color.parseColor("#34D399")
                        "REJECTED" -> Color.parseColor("#F87171")
                        else -> Color.parseColor("#FACC15")
                    }
                )
            }
            topRow.addView(tvId)
            topRow.addView(tvStatus)

            val tvMid = TextView(this).apply {
                text = "● $coins Coins   •   Paid ₹$exactAmt"
                setTextColor(Color.WHITE)
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setPadding(0, 12, 0, 4)
            }
            val tvBottom = TextView(this).apply {
                text = timeStr
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 12f
            }

            card.addView(topRow)
            card.addView(tvMid)
            card.addView(tvBottom)

            if (ssUrl.startsWith("http")) {
                val ivThumb = ImageView(this).apply {
                    adjustViewBounds = true
                    maxHeight = 240
                    val lp = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    lp.topMargin = 12
                    layoutParams = lp
                }
                card.addView(ivThumb)
                thread {
                    try {
                        val s = URL(ssUrl).openStream()
                        val b = BitmapFactory.decodeStream(s)
                        s.close()
                        if (b != null) runOnUiThread { ivThumb.setImageBitmap(b) }
                    } catch (_: Exception) {}
                }
            }

            listContainer.addView(card)
        }
    }
}
