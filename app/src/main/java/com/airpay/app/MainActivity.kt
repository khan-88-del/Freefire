package com.airpay.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private val BASE_URL = "https://grow-fly.onrender.com"
    private var isSyncing = false
    private var suspendDialogShown = false

    private val syncHandler = Handler(Looper.getMainLooper())
    private lateinit var syncRunnable: Runnable

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("airpay_prefs", MODE_PRIVATE)
        val userName = prefs.getString("user_name", "User") ?: "User"
        val userBal = prefs.getInt("user_balance", 0)
        val userUid = prefs.getString("user_uid", "") ?: ""

        val tvUserBadge = findViewById<TextView>(R.id.tvUserBadge)
        val btnLogout = findViewById<TextView>(R.id.btnLogout)
        val liquidView = findViewById<LiquidEngineView>(R.id.liquidView)

        tvUserBadge.text = "$userName • $userBal Coins"

        btnLogout.setOnClickListener {
            prefs.edit().clear().apply()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        syncRunnable = object : Runnable {
            override fun run() {
                fetchLiveState(userUid, tvUserBadge, liquidView)
                syncHandler.postDelayed(this, 300L) // 300ms fast live sync
            }
        }

        liquidView.onHelpClicked = {
            startActivity(Intent(this, ChatActivity::class.java))
        }

        liquidView.onSlotSelected = {
            startActivity(Intent(this, WebGameActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        syncHandler.post(syncRunnable)
    }

    override fun onPause() {
        super.onPause()
        syncHandler.removeCallbacks(syncRunnable)
    }

    private fun showSuspendDialog() {
        if (suspendDialogShown || isFinishing) return
        suspendDialogShown = true
        getSharedPreferences("airpay_prefs", MODE_PRIVATE).edit().clear().apply()
        AlertDialog.Builder(this)
            .setTitle("Account Suspended")
            .setMessage("Your account has been suspended")
            .setCancelable(false)
            .setPositiveButton("OK") { _, _ ->
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            .show()
    }

    private fun fetchLiveState(uid: String, badge: TextView, liquidView: LiquidEngineView) {
        if (isSyncing) return
        isSyncing = true

        thread {
            try {
                val endpoint = if (uid.isNotEmpty()) "$BASE_URL/api/user/$uid" else "$BASE_URL/api/config"
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 3000
                    readTimeout = 3000
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(text)

                if (json.optBoolean("success", false)) {
                    val cfg = json.getJSONObject("config")
                    val s1Name = cfg.optString("slot1_name", "Grow Fly Aviator")

                    val userObj = json.optJSONObject("user")
                    runOnUiThread {
                        if (userObj != null) {
                            if (userObj.optBoolean("blocked", false)) {
                                showSuspendDialog()
                                return@runOnUiThread
                            }
                            val liveName = userObj.optString("name", "User")
                            val liveBal = userObj.optInt("balance", 0)
                            val unreadSms = userObj.optInt("unread_sms", 0)

                            getSharedPreferences("airpay_prefs", MODE_PRIVATE).edit()
                                .putString("user_name", liveName)
                                .putInt("user_balance", liveBal)
                                .apply()
                            badge.text = "$liveName • $liveBal Coins"

                            if (liquidView.unreadSmsCount != unreadSms) {
                                liquidView.unreadSmsCount = unreadSms
                                liquidView.invalidate()
                            }
                        }

                        if (liquidView.slot1Title != s1Name) {
                            liquidView.slot1Title = s1Name
                            liquidView.invalidate()
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                isSyncing = false
            }
        }
    }
}
