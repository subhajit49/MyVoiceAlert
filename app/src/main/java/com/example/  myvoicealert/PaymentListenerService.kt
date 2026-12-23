package com.example.myvoicealert

import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import java.util.Locale
import java.util.regex.Pattern

class PaymentListenerService : NotificationListenerService(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    // যে অ্যাপগুলোর নোটিফিকেশন শোনা হবে
    private val targetPackages = mapOf(
        "com.phonepe.app" to "ফোনপে",
        "com.phonepe.app.business" to "ফোনপে",
        "com.hdfcbank.smarthubvyapar" to "স্মার্টহাব" // HDFC SmartHub Vyapar-এর সাধারণ প্যাকেজ নাম
    )

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("bn", "IN"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale("en", "IN"))
            }
            tts?.setSpeechRate(0.95f)
            isTtsReady = true
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val packageName = sbn?.packageName ?: return
        val appName = targetPackages[packageName] ?: return

        val extras = sbn.notification.extras
        val title = extras.getString("android.title") ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        val fullMessage = "$title $text"

        // শুধু টাকা রিসিভ হলেই অ্যালার্ট দেবে
        if (fullMessage.contains("received", ignoreCase = true) ||
            fullMessage.contains("credited", ignoreCase = true) ||
            fullMessage.contains("paid you", ignoreCase = true)) {

            val amount = extractAmount(fullMessage) ?: return
            if (!isTtsReady) return

            // ইউজার সেটিংস থেকে নাম বলার অপশন অন রেখেছেন কি না চেক করা
            val prefs = getSharedPreferences("VoiceAlertPrefs", Context.MODE_PRIVATE)
            val speakSenderName = prefs.getBoolean("speak_sender_name", true)

            val senderName = if (speakSenderName) extractSenderName(fullMessage) else null

            val speechText = if (!senderName.isNullOrBlank()) {
                "$appName-এ $senderName $amount টাকা দিয়েছেন"
            } else {
                "$appName-এ $amount টাকা জমা হয়েছে"
            }

            tts?.speak(speechText, TextToSpeech.QUEUE_ADD, null, "PAYMENT_ALERT")
        }
    }

    // মেসেজ থেকে টাকার পরিমাণ (Amount) আলাদা করার ফাংশন
    private fun extractAmount(message: String): String? {
        val pattern = Pattern.compile("(?:₹|Rs\\.?|INR)\\s*([0-9,]+(?:\\.[0-9]{1,2})?)", Pattern.CASE_INSENSITIVE)
        val matcher = pattern.matcher(message)
        return if (matcher.find()) {
            matcher.group(1)?.replace(",", "")
        } else {
            null
        }
    }

    // মেসেজ থেকে প্রেরকের নাম (Sender Name) আলাদা করার ফাংশন
    private fun extractSenderName(message: String): String? {
        // ফরম্যাট ১: "Received ₹500 from Rahul Das via UPI"
        val fromPattern = Pattern.compile(
            "from\\s+([A-Za-z][A-Za-z\\s\\.]{1,30}?)(?:\\s+(?:via|on|in|to|using|UPI|at|for)|\\.|,|$)",
            Pattern.CASE_INSENSITIVE
        )
        val fromMatcher = fromPattern.matcher(message)
        if (fromMatcher.find()) {
            return fromMatcher.group(1)?.trim()
        }

        // ফরম্যাট ২: "Rahul Das paid you ₹500"
        val paidPattern = Pattern.compile(
            "^([A-Za-z][A-Za-z\\s\\.]{1,30}?)\\s+(?:has\\s+)?paid\\s+you",
            Pattern.CASE_INSENSITIVE
        )
        val paidMatcher = paidPattern.matcher(message.trim())
        if (paidMatcher.find()) {
            return paidMatcher.group(1)?.trim()
        }

        return null
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
