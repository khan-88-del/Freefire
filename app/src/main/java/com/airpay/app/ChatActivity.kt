package com.airpay.app

import android.graphics.Color
import android.graphics.Typeface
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
            setBackgroundColor(Color.parseColor("#0B0E14"))
            fitsSystemWindows = true
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Top Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#161D2B"))
            setPadding(36, 36, 36, 36)
        }
        val btnBack = TextView(this).apply {
            text = "← Back"
            setTextColor(Color.parseColor("#00E5FF"))
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setPadding(0, 0, 32, 0)
            setOnClickListener { finish() }
        }
        val tvTitle = TextView(this).apply {
            text = "🤖 Live Customer Care"
            setTextColor(Color.WHITE)
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
        }
        header.addView(btnBack)
        header.addView(tvTitle)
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

        // Bottom Input Bar
        val inputBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#161D2B"))
            setPadding(24, 20, 24, 24)
        }
        etMessage = EditText(this).apply {
            hint = "Type your message..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(32, 26, 32, 26)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnSend = Button(this).apply {
            text = "SEND"
            setTextColor(Color.parseColor("#0B0E14"))
            setBackgroundColor(Color.parseColor("#FFD600"))
            setTypeface(null, Typeface.BOLD)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.marginStart = 18
            layoutParams = lp
            setOnClickListener { sendMessage() }
        }
        inputBar.addView(etMessage)
        inputBar.addView(btnSend)
        root.addView(inputBar)

        setContentView(root)

        // Load cached chat from User's Phone Storage immediately
        loadLocalChat()

        pollRunnable = object : Runnable {
            override fun run() {
                pollServerMessages()
                pollHandler.postDelayed(this, 300L) // 300ms fast refresh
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

    private fun loadLocalChat() {
        val chatPrefs = getSharedPreferences("airpay_chat_storage", MODE_PRIVATE)
        val raw = chatPrefs.getString("chat_$userUid", "[]") ?: "[]"
        try {
            renderMessages(JSONArray(raw))
        } catch (_: Exception) {}
    }

    private fun saveLocalChat(arr: JSONArray) {
        getSharedPreferences("airpay_chat_storage", MODE_PRIVATE)
            .edit()
            .putString("chat_$userUid", arr.toString())
            .apply()
    }

    private fun renderMessages(arr: JSONArray) {
        val hash = arr.toString()
        if (hash == lastRenderedHash) return
        lastRenderedHash = hash

        chatContainer.removeAllViews()
        if (arr.length() == 0) {
            val emptyTv = TextView(this).apply {
                text = "Hello! How can we help you today?"
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(20, 80, 20, 20)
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
                lp.bottomMargin = 18
                layoutParams = lp
            }

            val bubble = TextView(this).apply {
                this.text = text
                textSize = 15f
                setPadding(32, 22, 32, 22)
                maxWidth = (resources.displayMetrics.widthPixels * 0.76).toInt()
                if (isUser) {
                    setBackgroundColor(Color.parseColor("#FFD600"))
                    setTextColor(Color.parseColor("#0B0E14"))
                    setTypeface(null, Typeface.BOLD)
                } else {
                    setBackgroundColor(Color.parseColor("#1E293B"))
                    setTextColor(Color.WHITE)
                }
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

        // Optimistically append to local phone storage
        val chatPrefs = getSharedPreferences("airpay_chat_storage", MODE_PRIVATE)
        val arr = try {
            JSONArray(chatPrefs.getString("chat_$userUid", "[]") ?: "[]")
        } catch (_: Exception) { JSONArray() }

        arr.put(JSONObject().apply {
            put("sender", "user")
            put("text", msg)
            put("ts", System.currentTimeMillis())
        })
        saveLocalChat(arr)
        renderMessages(arr)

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
                        saveLocalChat(serverMsgs)
                        runOnUiThread { renderMessages(serverMsgs) }
                    }
                }
            } catch (_: Exception) {
            } finally {
                isPolling = false
            }
        }
    }
}
