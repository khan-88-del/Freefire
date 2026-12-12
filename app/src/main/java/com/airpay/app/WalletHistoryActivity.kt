package com.airpay.app

import android.content.Intent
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
        val tvTitle = TextView(this).apply {
            text = "Wallet & Requests"
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnAdd = TextView(this).apply {
            text = "+ Add Coins"
            setTextColor(Color.parseColor("#2563EB"))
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
            setPadding(28, 24, 28, 32)
        }

        // Balance Summary Card
        val balCardBg = GradientDrawable().apply {
            setColor(Color.parseColor("#0F172A"))
            cornerRadius = 14f
        }
        val balCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = balCardBg
            setPadding(32, 28, 32, 28)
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
            textSize = 11.5f
            setTypeface(null, Typeface.BOLD)
        }
        tvWalletBal = TextView(this).apply {
            text = "$bal Coins"
            setTextColor(Color.WHITE)
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 6, 0, 6)
        }
        val notice24 = TextView(this).apply {
            text = "All pending coin deposit requests approve in 24hr."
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
                pollHandler.postDelayed(this, 2000L)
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
        tvWalletBal.text = "${prefs.getInt("user_balance", 0)} Coins"

        listContainer.removeAllViews()
        if (arr.length() == 0) {
            val empty = TextView(this).apply {
                text = "No payment requests yet. Tap '+ Add Coins' to buy coins."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 13.5f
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

            val cardBg = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = 12f
                setStroke(2, Color.parseColor("#E2E8F0"))
            }
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBg
                setPadding(28, 24, 28, 24)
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
                text = "ID: $reqId"
                setTextColor(Color.parseColor("#2563EB"))
                textSize = 13f
                setTypeface(null, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvStatus = TextView(this).apply {
                text = if (status == "PENDING") "PENDING • Approve in 24hr" else status
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(
                    when (status) {
                        "APPROVED" -> Color.parseColor("#16A34A")
                        "REJECTED" -> Color.parseColor("#DC2626")
                        else -> Color.parseColor("#D97706")
                    }
                )
            }
            topRow.addView(tvId)
            topRow.addView(tvStatus)

            val tvMid = TextView(this).apply {
                text = "$coins Coins  •  Paid ₹$exactAmt"
                setTextColor(Color.parseColor("#0F172A"))
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setPadding(0, 8, 0, 4)
            }
            val tvBottom = TextView(this).apply {
                text = timeStr
                setTextColor(Color.parseColor("#64748B"))
                textSize = 12f
            }

            card.addView(topRow)
            card.addView(tvMid)
            card.addView(tvBottom)
            listContainer.addView(card)
        }
    }
}
