package com.airpay.app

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

class ChatActivity : AppCompatActivity() {

    private val BASE_URL = "https://grow-fly.onrender.com"
    private lateinit var chatContainer: LinearLayout
    private lateinit var chatScroll: ScrollView
    private lateinit var etMessage: EditText
    private var userUid = ""
    private var lastRenderedHash = ""
    private var isPolling = false

    private val pollHandler = Handler(Looper.getMainLooper())
    private lateinit var pollRunnable: Runnable

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("airpay_prefs", MODE_PRIVATE)
        userUid = prefs.getString("user_uid", "") ?: ""

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F1F5F9"))
            fitsSystemWindows = true
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Clean White Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            elevation = 6f
            setPadding(32, 32, 32, 32)
        }
        val btnBack = TextView(this).apply {
            text = "←"
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setPadding(4, 0, 28, 0)
            setOnClickListener { finish() }
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val tvTitle = TextView(this).apply {
            text = "Help & Support"
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
        }
        val tvSub = TextView(this).apply {
            text = "Support team • Online"
            setTextColor(Color.parseColor("#16A34A"))
            textSize = 12f
        }
        titleCol.addView(tvTitle)
        titleCol.addView(tvSub)
        header.addView(btnBack)
        header.addView(titleCol)
        root.addView(header)

        // Messages ScrollView
        chatScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        chatContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 24, 28, 24)
        }
        chatScroll.addView(chatContainer)
        root.addView(chatScroll)

        // Bottom White Input Bar
        val inputBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            elevation = 8f
            setPadding(24, 18, 24, 20)
        }
        val inputBg = GradientDrawable().apply {
            setColor(Color.parseColor("#F1F5F9"))
            cornerRadius = 48f
        }
        etMessage = EditText(this).apply {
            hint = "Write a message..."
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.parseColor("#0F172A"))
            background = inputBg
            setPadding(36, 22, 36, 22)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val sendBg = GradientDrawable().apply {
            setColor(Color.parseColor("#2563EB"))
            cornerRadius = 48f
        }
        val btnSend = TextView(this).apply {
            text = "Send"
            setTextColor(Color.WHITE)
            background = sendBg
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setPadding(40, 22, 40, 22)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.marginStart = 16
            layoutParams = lp
            setOnClickListener { sendMessage() }
        }
        inputBar.addView(etMessage)
        inputBar.addView(btnSend)
        root.addView(inputBar)

        setContentView(root)

        // Load permanently saved messages from User Phone Storage
        loadLocalChat()

        pollRunnable = object : Runnable {
            override fun run() {
                pollServerMessages()
                pollHandler.postDelayed(this, 300L)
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

    private fun getLocalArray(): JSONArray {
        val chatPrefs = getSharedPreferences("airpay_chat_storage", MODE_PRIVATE)
        val raw = chatPrefs.getString("chat_$userUid", "[]") ?: "[]"
        return try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
    }

    private fun saveLocalChat(arr: JSONArray) {
        getSharedPreferences("airpay_chat_storage", MODE_PRIVATE)
            .edit()
            .putString("chat_$userUid", arr.toString())
            .apply()
    }

    private fun loadLocalChat() {
        renderMessages(getLocalArray())
    }

    private fun renderMessages(arr: JSONArray) {
        val hash = arr.toString()
        if (hash == lastRenderedHash) return
        lastRenderedHash = hash

        chatContainer.removeAllViews()
        if (arr.length() == 0) {
            val emptyTv = TextView(this).apply {
                text = "Send a message to start chatting with support."
                setTextColor(Color.parseColor("#64748B"))
                textSize = 13.5f
                gravity = Gravity.CENTER
                setPadding(24, 90, 24, 24)
            }
            chatContainer.addView(emptyTv)
            return
        }

        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            val sender = item.optString("sender", "user")
            val text = item.optString("text", "")
            val isUser = sender == "user"

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = if (isUser) Gravity.END else Gravity.START
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.bottomMargin = 16
                layoutParams = lp
            }

            val bubbleBg = GradientDrawable().apply {
                cornerRadius = 34f
                if (isUser) {
                    setColor(Color.parseColor("#2563EB"))
                } else {
                    setColor(Color.WHITE)
                    setStroke(2, Color.parseColor("#E2E8F0"))
                }
            }

            val bubble = TextView(this).apply {
                this.text = text
                textSize = 14.5f
                background = bubbleBg
                setPadding(32, 20, 32, 20)
                maxWidth = (resources.displayMetrics.widthPixels * 0.76).toInt()
                setTextColor(if (isUser) Color.WHITE else Color.parseColor("#0F172A"))
            }
            row.addView(bubble)
            chatContainer.addView(row)
        }

        chatScroll.post { chatScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun sendMessage() {
        val msg = etMessage.text.toString().trim()
        if (msg.isEmpty() || userUid.isEmpty()) return
        etMessage.setText("")

        val localArr = getLocalArray()
        localArr.put(JSONObject().apply {
            put("id", "local_${System.currentTimeMillis()}")
            put("sender", "user")
            put("text", msg)
            put("ts", System.currentTimeMillis())
        })
        saveLocalChat(localArr)
        renderMessages(localArr)

        thread {
            try {
                val conn = (URL("$BASE_URL/api/support/send").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    connectTimeout = 5000
                    readTimeout = 5000
                    doOutput = true
                }
                val payload = JSONObject().apply {
                    put("uid", userUid)
                    put("sender", "user")
                    put("text", msg)
                }
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                conn.responseCode
            } catch (_: Exception) {}
        }
    }

    private fun pollServerMessages() {
        if (isPolling || userUid.isEmpty()) return
        isPolling = true

        thread {
            try {
                val conn = (URL("$BASE_URL/api/support/poll/$userUid?mark_read=1").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 3000
                    readTimeout = 3000
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(text)
                if (json.optBoolean("success", false)) {
                    val serverMsgs = json.optJSONArray("messages") ?: JSONArray()
                    if (serverMsgs.length() > 0) {
                        val localArr = getLocalArray()
                        val seenIds = HashSet<String>()
                        for (j in 0 until localArr.length()) {
                            val id = localArr.getJSONObject(j).optString("id", "")
                            if (id.isNotEmpty()) seenIds.add(id)
                        }
                        var added = false
                        for (i in 0 until serverMsgs.length()) {
                            val sm = serverMsgs.getJSONObject(i)
                            val sid = sm.optString("id", "")
                            // Only append admin replies or unseen server messages to permanent local phone storage
                            if (sm.optString("sender") == "admin" && (sid.isEmpty() || !seenIds.contains(sid))) {
                                localArr.put(sm)
                                if (sid.isNotEmpty()) seenIds.add(sid)
                                added = true
                            }
                        }
                        if (added) {
                            saveLocalChat(localArr)
                            runOnUiThread { renderMessages(localArr) }
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                isPolling = false
            }
        }
    }
}
