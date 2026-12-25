package com.example.myvoicealert

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)
        val prefs = getSharedPreferences("VoiceAlertPrefs", Context.MODE_PRIVATE)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 70, 50, 50)
        }

        val title = TextView(this).apply {
            text = "PhonePe ভয়েস ও স্ক্রিন অ্যালার্ট"
            textSize = 22f
            setPadding(0, 0, 0, 30)
        }

        val permissionBtn = Button(this).apply {
            text = "১. Notification Access পারমিশন অন করুন"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        }

        val overlayBtn = Button(this).apply {
            text = "২. লক স্ক্রিন পপ-আপ পারমিশন অন করুন"
            setOnClickListener {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }

        val nameSwitch = Switch(this).apply {
            text = "ভয়েসে প্রেরকের নাম বলবে (Sender Name)"
            textSize = 16f
            setPadding(0, 40, 0, 30)
            isChecked = prefs.getBoolean("speak_sender_name", true)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("speak_sender_name", isChecked).apply()
            }
        }

        val voiceLabel = TextView(this).apply {
            text = "ভয়েস স্টাইল বেছে নিন (Indian Bangla):"
            textSize = 16f
            setPadding(0, 20, 0, 15)
        }

        val radioGroup = RadioGroup(this)

        val rbNormal = RadioButton(this).apply {
            id = 101
            text = "নরমাল বাংলা পুরুষ কণ্ঠ"
            textSize = 15f
        }
        val rbJeet = RadioButton(this).apply {
            id = 102
            text = "জিত স্টাইল (এনার্জেটিক)"
            textSize = 15f
        }
        val rbAmitabh = RadioButton(this).apply {
            id = 103
            text = "অমিতাভ বচ্চন স্টাইল (ভারী গম্ভীর)"
            textSize = 15f
        }

        radioGroup.addView(rbNormal)
        radioGroup.addView(rbJeet)
        radioGroup.addView(rbAmitabh)

        when (prefs.getString("voice_style", "normal")) {
            "jeet" -> radioGroup.check(102)
            "amitabh" -> radioGroup.check(103)
            else -> radioGroup.check(101)
        }

        radioGroup.setOnCheckedChangeListener { _, checkedId ->
            val selected = when (checkedId) {
                102 -> "jeet"
                103 -> "amitabh"
                else -> "normal"
            }
            prefs.edit().putString("voice_style", selected).apply()
        }

        val testBtn = Button(this).apply {
            text = "৩. ভয়েস ও কমলা স্ক্রিন টেস্ট করুন"
            setOnClickListener {
                val speakName = prefs.getBoolean("speak_sender_name", true)
                val style = prefs.getString("voice_style", "normal") ?: "normal"
                val sampleSender = "RAJESH MAINAN"

                tts?.stop()
                PaymentListenerService.speakWithStyle(
                    tts,
                    style,
                    "510",
                    if (speakName) sampleSender else null
                )

                val popupIntent = Intent(this@MainActivity, PaymentPopupActivity::class.java).apply {
                    putExtra("amount", "510")
                    putExtra("sender", sampleSender)
                }
                startActivity(popupIntent)
            }
        }

        layout.addView(title)
        layout.addView(permissionBtn)
        layout.addView(overlayBtn)
        layout.addView(nameSwitch)
        layout.addView(voiceLabel)
        layout.addView(radioGroup)
        layout.addView(testBtn)

        setContentView(layout)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            PaymentListenerService.setupIndianBengaliMaleVoice(tts)
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
