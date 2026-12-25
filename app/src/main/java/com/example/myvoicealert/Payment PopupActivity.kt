package com.example.myvoicealert

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class PaymentPopupActivity : AppCompatActivity() {

    private lateinit var amountTextView: TextView
    private lateinit var senderTextView: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val autoCloseRunnable = Runnable { finish() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ফোন লক থাকলেও স্ক্রিন অন করে ওপরে দেখানোর সেটিংস
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.statusBarColor = Color.parseColor("#E65100")

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#FF6F00")) // কমলা (Orange) ব্যাকগ্রাউন্ড
            setPadding(60, 80, 60, 80)
        }

        val headerText = TextView(this).apply {
            text = "PhonePe পেমেন্ট রিসিভড"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 30)
        }

        amountTextView = TextView(this).apply {
            textSize = 72f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 20)
        }

        senderTextView = TextView(this).apply {
            textSize = 30f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 20)
        }

        val subText = TextView(this).apply {
            text = "টাকা জমা হয়েছে"
            textSize = 20f
            setTextColor(Color.parseColor("#FFF3E0"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 80)
        }

        val closeBtnBg = GradientDrawable().apply {
            setColor(Color.parseColor("#33FFFFFF"))
            setStroke(3, Color.WHITE)
            cornerRadius = 60f
        }

        val closeBtn = Button(this).apply {
            text = "বন্ধ করুন"
            textSize = 18f
            setTextColor(Color.WHITE)
            background = closeBtnBg
            setPadding(90, 30, 90, 30)
            setOnClickListener { finish() }
        }

        layout.addView(headerText)
        layout.addView(amountTextView)
        layout.addView(senderTextView)
        layout.addView(subText)
        layout.addView(closeBtn)

        setContentView(layout)
        updateDisplay(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        updateDisplay(intent)
    }

    private fun updateDisplay(intent: Intent?) {
        val amount = intent?.getStringExtra("amount") ?: "0"
        val sender = intent?.getStringExtra("sender")

        amountTextView.text = "₹$amount"
        if (!sender.isNullOrBlank()) {
            senderTextView.text = sender
            senderTextView.visibility = View.VISIBLE
        } else {
            senderTextView.visibility = View.GONE
        }

        // ১২ সেকেন্ড পর অটোমেটিক বন্ধ হয়ে যাবে
        handler.removeCallbacks(autoCloseRunnable)
        handler.postDelayed(autoCloseRunnable, 12000)
    }

    override fun onDestroy() {
        handler.removeCallbacks(autoCloseRunnable)
        super.onDestroy()
    }
}
