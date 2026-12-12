package com.airpay.app

import android.animation.ValueAnimator
import android.content.Intent
import android.os.Bundle
import android.view.animation.LinearInterpolator
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.animation.doOnEnd

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val percentText = findViewById<TextView>(R.id.percentText)

        val animator = ValueAnimator.ofInt(0, 100).apply {
            duration = 4500L
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                val value = anim.animatedValue as Int
                progressBar.progress = value
                percentText.text = "$value%"
            }
            doOnEnd {
                val prefs = getSharedPreferences("airpay_prefs", MODE_PRIVATE)
                val isLoggedIn = prefs.getBoolean("is_logged_in", false)
                val nextActivity = if (isLoggedIn) MainActivity::class.java else LoginActivity::class.java
                startActivity(Intent(this@SplashActivity, nextActivity))
                finish()
            }
        }
        animator.start()
    }
}
