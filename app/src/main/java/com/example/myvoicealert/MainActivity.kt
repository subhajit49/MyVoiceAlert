package com.example.myvoicealert

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)
        val prefs = getSharedPreferences("VoiceAlertPrefs", Context.MODE_PRIVATE)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 80, 50, 50)
        }

        val title = TextView(this).apply {
            text = "PhonePe & SmartHub ভয়েস অ্যালার্ট"
            textSize = 22f
            setPadding(0, 0, 0, 40)
        }

        val permissionBtn = Button(this).apply {
            text = "১. Notification Access পারমিশন অন করুন"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        }

        val nameSwitch = Switch(this).apply {
            text = "প্রেরকের নাম বলবে (Sender Name)"
            textSize = 16f
            setPadding(0, 50, 0, 50)
            isChecked = prefs.getBoolean("speak_sender_name", true)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("speak_sender_name", isChecked).apply()
            }
        }

        val testBtn = Button(this).apply {
            text = "২. ভয়েস টেস্ট করুন"
            setOnClickListener {
                val speakName = prefs.getBoolean("speak_sender_name", true)
                val sampleText = if (speakName) {
                    "ফোনপে-এ রাহুল দাস ৫০০ টাকা দিয়েছেন"
                } else {
                    "ফোনপে-এ ৫০০ টাকা জমা হয়েছে"
                }
                tts?.speak(sampleText, TextToSpeech.QUEUE_FLUSH, null, "TEST_VOICE")
            }
        }

        layout.addView(title)
        layout.addView(permissionBtn)
        layout.addView(nameSwitch)
        layout.addView(testBtn)

        setContentView(layout)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("bn", "IN"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale("en", "IN"))
            }
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
