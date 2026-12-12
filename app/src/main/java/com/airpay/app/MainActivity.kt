package com.airpay.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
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
        val liquidView = findViewById<LiquidEngineView>(R.id.liquidView)

        liquidView.userTsnuid = prefs.getString("user_tsnuid", "") ?: ""
        liquidView.userName = userName
        liquidView.userEmail = prefs.getString("user_email", "") ?: ""
        liquidView.userPhone = prefs.getString("user_phone", "") ?: ""
        liquidView.userCoins = userBal

        tvUserBadge.text = "$userName • $userBal Coins"

        liquidView.onLogoutClicked = {
            prefs.edit().clear().apply()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        liquidView.onEditNameClicked = {
            showEditNameDialog(userUid, tvUserBadge, liquidView)
        }

        syncRunnable = object : Runnable {
            override fun run() {
                fetchLiveState(userUid, tvUserBadge, liquidView)
                syncHandler.postDelayed(this, 300L)
            }
        }

        liquidView.onAddCoinsClicked = {
            startActivity(Intent(this, AddCoinsActivity::class.java))
        }

        liquidView.onWalletClicked = {
            startActivity(Intent(this, WalletHistoryActivity::class.java))
        }

        liquidView.onHelpClicked = {
            startActivity(Intent(this, ChatActivity::class.java))
        }

        liquidView.onSlotSelected = {
            startActivity(Intent(this, WebGameActivity::class.java))
        }
    }

    private fun showEditNameDialog(uid: String, badge: TextView, liquidView: LiquidEngineView) {
        val input = EditText(this).apply {
            setText(liquidView.userName)
            hint = "Enter new name"
            setPadding(40, 30, 40, 30)
        }
        AlertDialog.Builder(this)
            .setTitle("Edit Full Name")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val updated = input.text.toString().trim()
                if (updated.length < 2) {
                    Toast.makeText(this, "Enter a valid name", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                liquidView.userName = updated
                liquidView.invalidate()
                badge.text = "$updated • ${liquidView.userCoins} Coins"
                getSharedPreferences("airpay_prefs", MODE_PRIVATE).edit()
                    .putString("user_name", updated)
                    .apply()

                if (uid.isNotEmpty()) {
                    thread {
                        try {
                            val conn = (URL("$BASE_URL/api/user/update-name").openConnection() as HttpURLConnection).apply {
                                requestMethod = "POST"
                                setRequestProperty("Content-Type", "application/json")
                                connectTimeout = 5000
                                readTimeout = 5000
                                doOutput = true
                            }
                            val payload = JSONObject().apply {
                                put("uid", uid)
                                put("name", updated)
                            }
                            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                            conn.responseCode
                        } catch (_: Exception) {}
                    }
                }
            }
            .show()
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
                    val s1Name = cfg.optString("slot1_name", "AIRPAY SLOT 1")

                    val userObj = json.optJSONObject("user")
                    runOnUiThread {
                        if (userObj != null) {
                            if (userObj.optBoolean("blocked", false)) {
                                showSuspendDialog()
                                return@runOnUiThread
                            }
                            val liveName = userObj.optString("name", "User")
                            val liveBal = userObj.optInt("balance", 0)
                            val liveTsn = userObj.optString("tsnuid", "")
                            val liveEmail = userObj.optString("email", "")
                            val livePhone = userObj.optString("phone", "")
                            val unreadSms = userObj.optInt("unread_sms", 0)

                            getSharedPreferences("airpay_prefs", MODE_PRIVATE).edit()
                                .putString("user_name", liveName)
                                .putInt("user_balance", liveBal)
                                .putString("user_tsnuid", liveTsn)
                                .putString("user_email", liveEmail)
                                .putString("user_phone", livePhone)
                                .apply()
                            badge.text = "$liveName • $liveBal Coins"

                            liquidView.userTsnuid = liveTsn
                            liquidView.userName = liveName
                            liquidView.userEmail = liveEmail
                            liquidView.userPhone = livePhone
                            liquidView.userCoins = liveBal

                            if (liquidView.unreadSmsCount != unreadSms) {
                                liquidView.unreadSmsCount = unreadSms
                            }
                            liquidView.invalidate()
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
