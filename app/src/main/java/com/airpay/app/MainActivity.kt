package com.airpay.app

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private val BASE_URL = "https://grow-fly.onrender.com"
    private var slot1Url = ""
    private var slot2Url = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("airpay_prefs", MODE_PRIVATE)
        val userName = prefs.getString("user_name", "User") ?: "User"
        val userBal = prefs.getInt("user_balance", 0)

        val tvUserBadge = findViewById<TextView>(R.id.tvUserBadge)
        val btnLogout = findViewById<TextView>(R.id.btnLogout)
        val liquidView = findViewById<LiquidEngineView>(R.id.liquidView)

        tvUserBadge.text = "$userName • ₹$userBal"

        btnLogout.setOnClickListener {
            prefs.edit().clear().apply()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        fetchLiveConfig(liquidView)

        liquidView.onSlotSelected = { slot ->
            val targetUrl = if (slot == 1) slot1Url else slot2Url
            if (targetUrl.startsWith("http")) {
                val intent = Intent(this, WebGameActivity::class.java)
                intent.putExtra("GAME_URL", targetUrl)
                startActivity(intent)
            } else {
                Toast.makeText(
                    this,
                    "Slot $slot ka URL Admin Panel (/admin) se set karein",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun fetchLiveConfig(liquidView: LiquidEngineView) {
        thread {
            try {
                val conn = (URL("$BASE_URL/api/config").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 15000
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(text)
                if (json.optBoolean("success", false)) {
                    val cfg = json.getJSONObject("config")
                    slot1Url = cfg.optString("slot1_url", "")
                    slot2Url = cfg.optString("slot2_url", "")
                    val s1Name = cfg.optString("slot1_name", "airpay slot 1")
                    val s2Name = cfg.optString("slot2_name", "airpay slot 2")

                    runOnUiThread {
                        liquidView.slot1Title = s1Name
                        liquidView.slot2Title = s2Name
                        liquidView.invalidate()
                    }
                }
            } catch (_: Exception) {
            }
        }
    }
}
