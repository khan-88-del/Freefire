package com.airpay.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class LoginActivity : AppCompatActivity() {

    private val BASE_URL = "https://grow-fly.onrender.com"
    private var isRegisterMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val titleText = findViewById<TextView>(R.id.titleText)
        val subTitleText = findViewById<TextView>(R.id.subTitleText)
        val loginContainer = findViewById<LinearLayout>(R.id.loginContainer)
        val registerContainer = findViewById<LinearLayout>(R.id.registerContainer)
        val tvToggleMode = findViewById<TextView>(R.id.tvToggleMode)
        val authLoader = findViewById<ProgressBar>(R.id.authLoader)

        val etLoginIdentifier = findViewById<EditText>(R.id.etLoginIdentifier)
        val etLoginPassword = findViewById<EditText>(R.id.etLoginPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        val etRegName = findViewById<EditText>(R.id.etRegName)
        val etRegEmail = findViewById<EditText>(R.id.etRegEmail)
        val etRegPhone = findViewById<EditText>(R.id.etRegPhone)
        val etRegPassword = findViewById<EditText>(R.id.etRegPassword)
        val btnRegister = findViewById<Button>(R.id.btnRegister)

        tvToggleMode.setOnClickListener {
            isRegisterMode = !isRegisterMode
            if (isRegisterMode) {
                loginContainer.visibility = View.GONE
                registerContainer.visibility = View.VISIBLE
                titleText.text = "Create Account"
                subTitleText.text = "Enter your details to register"
                tvToggleMode.text = "Already registered? Login"
            } else {
                registerContainer.visibility = View.GONE
                loginContainer.visibility = View.VISIBLE
                titleText.text = "Welcome to airpay"
                subTitleText.text = "Login with Email or Mobile Number"
                tvToggleMode.text = "Not registered? Register"
            }
        }

        btnLogin.setOnClickListener {
            val idVal = etLoginIdentifier.text.toString().trim()
            val passVal = etLoginPassword.text.toString().trim()
            if (idVal.isEmpty() || passVal.length != 6) {
                Toast.makeText(this, "Enter Email or Mobile Number and 6-digit password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val payload = JSONObject().apply {
                put("identifier", idVal)
                put("password", passVal)
            }
            sendAuthRequest("/api/login", payload, authLoader, btnLogin)
        }

        btnRegister.setOnClickListener {
            val nameVal = etRegName.text.toString().trim()
            val emailVal = etRegEmail.text.toString().trim()
            val phoneVal = etRegPhone.text.toString().trim()
            val passVal = etRegPassword.text.toString().trim()

            if (nameVal.isEmpty() || emailVal.isEmpty() || phoneVal.length != 10 || passVal.length != 6) {
                Toast.makeText(this, "Please enter all details and a 6-digit password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val payload = JSONObject().apply {
                put("name", nameVal)
                put("email", emailVal)
                put("phone", phoneVal)
                put("password", passVal)
            }
            sendAuthRequest("/api/register", payload, authLoader, btnRegister)
        }
    }

    private fun sendAuthRequest(endpoint: String, payload: JSONObject, loader: ProgressBar, btn: Button) {
        loader.visibility = View.VISIBLE
        btn.isEnabled = false

        thread {
            try {
                val url = URL("$BASE_URL$endpoint")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    connectTimeout = 25000
                    readTimeout = 25000
                    doOutput = true
                }
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val responseText = stream.bufferedReader().use { it.readText() }
                val json = JSONObject(responseText)

                runOnUiThread {
                    loader.visibility = View.GONE
                    btn.isEnabled = true
                    if (json.optBoolean("success", false)) {
                        val userObj = json.optJSONObject("user")
                        getSharedPreferences("airpay_prefs", MODE_PRIVATE).edit()
                            .putBoolean("is_logged_in", true)
                            .putString("user_name", userObj?.optString("name", ""))
                            .putString("user_uid", userObj?.optString("uid", ""))
                            .putString("user_tsnuid", userObj?.optString("tsnuid", ""))
                            .putString("user_email", userObj?.optString("email", ""))
                            .putString("user_phone", userObj?.optString("phone", ""))
                            .putInt("user_balance", userObj?.optInt("balance", 0) ?: 0)
                            .apply()

                        Toast.makeText(this, json.optString("message", "Success"), Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this, MainActivity::class.java))
                        finish()
                    } else {
                        val msg = json.optString("message", "Error")
                        if (json.optBoolean("suspended", false) || msg.contains("suspended", true)) {
                            AlertDialog.Builder(this)
                                .setTitle("Account Suspended")
                                .setMessage("Your account has been suspended")
                                .setPositiveButton("OK", null)
                                .show()
                        } else {
                            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    loader.visibility = View.GONE
                    btn.isEnabled = true
                    Toast.makeText(this, "Connecting to server, please try again in a few seconds", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
