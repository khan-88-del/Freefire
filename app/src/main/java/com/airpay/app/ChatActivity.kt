package com.airpay.app

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread

class ChatActivity : AppCompatActivity() {

    private val BASE_URL = "https://grow-fly.onrender.com"
    private val PICK_IMAGE_REQ = 101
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

        // Clean White Header + Solved / Not Solved Buttons
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            elevation = 6f
            setPadding(28, 26, 24, 26)
        }
        val btnBack = TextView(this).apply {
            text = "←"
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setPadding(4, 0, 22, 0)
            setOnClickListener { finish() }
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val tvTitle = TextView(this).apply {
            text = "Help & Support"
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
        }
        val tvSub = TextView(this).apply {
            text = "Support team • Online"
            setTextColor(Color.parseColor("#16A34A"))
            textSize = 11.5f
        }
        titleCol.addView(tvTitle)
        titleCol.addView(tvSub)

        val solvedBg = GradientDrawable().apply {
            setColor(Color.parseColor("#DCFCE7"))
            cornerRadius = 24f
        }
        val btnSolved = TextView(this).apply {
            text = "Solved"
            setTextColor(Color.parseColor("#15803D"))
            background = solvedBg
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setPadding(24, 14, 24, 14)
            setOnClickListener { handleSolved() }
        }

        val notSolvedBg = GradientDrawable().apply {
            setColor(Color.parseColor("#FEF3C7"))
            cornerRadius = 24f
        }
        val btnNotSolved = TextView(this).apply {
            text = "Not Solved"
            setTextColor(Color.parseColor("#B45309"))
            background = notSolvedBg
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setPadding(24, 14, 24, 14)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.marginStart = 12
            layoutParams = lp
            setOnClickListener {
                Toast.makeText(this@ChatActivity, "Chat kept open for further support", Toast.LENGTH_SHORT).show()
            }
        }

        header.addView(btnBack)
        header.addView(titleCol)
        header.addView(btnSolved)
        header.addView(btnNotSolved)
        root.addView(header)

        // Messages ScrollView
        chatScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        chatContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(26, 22, 26, 22)
        }
        chatScroll.addView(chatContainer)
        root.addView(chatScroll)

        // Bottom White Input Bar with Photo Picker
        val inputBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.WHITE)
            elevation = 8f
            setPadding(20, 16, 20, 18)
        }

        val photoBtnBg = GradientDrawable().apply {
            setColor(Color.parseColor("#EFF6FF"))
            cornerRadius = 40f
        }
        val btnPhoto = TextView(this).apply {
            text = "📷"
            textSize = 18f
            background = photoBtnBg
            setPadding(26, 18, 26, 18)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.marginEnd = 12
            layoutParams = lp
            setOnClickListener {
                val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
                startActivityForResult(Intent.createChooser(intent, "Select Photo"), PICK_IMAGE_REQ)
            }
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
            setPadding(32, 20, 32, 20)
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
            setPadding(36, 20, 36, 20)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.marginStart = 12
            layoutParams = lp
            setOnClickListener { sendMessage("", "") }
        }

        inputBar.addView(btnPhoto)
        inputBar.addView(etMessage)
        inputBar.addView(btnSend)
        root.addView(inputBar)

        setContentView(root)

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

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQ && resultCode == Activity.RESULT_OK && data?.data != null) {
            val uri: Uri = data.data!!
            try {
                val inputStream = contentResolver.openInputStream(uri)
                val orig = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()
                if (orig != null) {
                    val maxW = 540
                    val scale = if (orig.width > maxW) maxW.toFloat() / orig.width else 1f
                    val scaled = Bitmap.createScaledBitmap(
                        orig,
                        (orig.width * scale).toInt(),
                        (orig.height * scale).toInt(),
                        true
                    )
                    val baos = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 65, baos)
                    val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    sendMessage("", b64)
                }
            } catch (_: Exception) {
                Toast.makeText(this, "Unable to attach image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun currentFormattedTime(): String {
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())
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

    private fun handleSolved() {
        // Delete all saved chat from User Phone Storage AND Server
        saveLocalChat(JSONArray())
        lastRenderedHash = ""
        renderMessages(JSONArray())
        Toast.makeText(this, "Issue marked Solved. Chat cleared.", Toast.LENGTH_SHORT).show()

        if (userUid.isNotEmpty()) {
            thread {
                try {
                    val conn = (URL("$BASE_URL/api/support/solve/$userUid").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 4000
                        readTimeout = 4000
                    }
                    conn.responseCode
                } catch (_: Exception) {}
            }
        }
    }

    private fun renderMessages(arr: JSONArray) {
        val hash = "${arr.length()}_${if (arr.length() > 0) arr.getJSONObject(arr.length() - 1).optLong("ts") else 0}"
        if (hash == lastRenderedHash) return
        lastRenderedHash = hash

        chatContainer.removeAllViews()
        if (arr.length() == 0) {
            val emptyTv = TextView(this).apply {
                text = "Send a message or photo to start chatting with support."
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
            val imgB64 = item.optString("image", "")
            val timeStr = item.optString("time_str", "")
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
                cornerRadius = 32f
                if (isUser) {
                    setColor(Color.parseColor("#2563EB"))
                } else {
                    setColor(Color.WHITE)
                    setStroke(2, Color.parseColor("#E2E8F0"))
                }
            }

            val bubbleBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = bubbleBg
                setPadding(28, 18, 28, 16)
            }

            if (imgB64.isNotEmpty()) {
                try {
                    val bytes = Base64.decode(imgB64, Base64.DEFAULT)
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bmp != null) {
                        val iv = ImageView(this).apply {
                            setImageBitmap(bmp)
                            adjustViewBounds = true
                            maxWidth = (resources.displayMetrics.widthPixels * 0.65).toInt()
                            maxHeight = 520
                        }
                        bubbleBox.addView(iv)
                    }
                } catch (_: Exception) {}
            }

            if (text.isNotEmpty()) {
                val tvMsg = TextView(this).apply {
                    this.text = text
                    textSize = 14.5f
                    maxWidth = (resources.displayMetrics.widthPixels * 0.72).toInt()
                    setTextColor(if (isUser) Color.WHITE else Color.parseColor("#0F172A"))
                }
                bubbleBox.addView(tvMsg)
            }

            if (timeStr.isNotEmpty()) {
                val tvTime = TextView(this).apply {
                    this.text = timeStr
                    textSize = 10f
                    setPadding(0, 6, 0, 0)
                    setTextColor(if (isUser) Color.parseColor("#DBEAFE") else Color.parseColor("#64748B"))
                }
                bubbleBox.addView(tvTime)
            }

            row.addView(bubbleBox)
            chatContainer.addView(row)
        }

        chatScroll.post { chatScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun sendMessage(overrideText: String, imageB64: String) {
        val msg = if (imageB64.isNotEmpty()) overrideText else etMessage.text.toString().trim()
        if ((msg.isEmpty() && imageB64.isEmpty()) || userUid.isEmpty()) return
        if (imageB64.isEmpty()) etMessage.setText("")

        val nowTs = System.currentTimeMillis()
        val timeStr = currentFormattedTime()

        val localArr = getLocalArray()
        localArr.put(JSONObject().apply {
            put("id", "u_$nowTs")
            put("sender", "user")
            put("text", msg)
            put("image", imageB64)
            put("time_str", timeStr)
            put("ts", nowTs)
        })
        saveLocalChat(localArr)
        renderMessages(localArr)

        // Send full local phone history along with new message so Admin sees all past messages again
        val historySnapshot = localArr.toString()

        thread {
            try {
                val conn = (URL("$BASE_URL/api/support/send").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    connectTimeout = 8000
                    readTimeout = 8000
                    doOutput = true
                }
                val payload = JSONObject().apply {
                    put("uid", userUid)
                    put("sender", "user")
                    put("text", msg)
                    put("image", imageB64)
                    put("time_str", timeStr)
                    put("phone_history", JSONArray(historySnapshot))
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
