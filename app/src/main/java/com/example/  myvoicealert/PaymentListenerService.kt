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

    // শুধুমাত্র সাধারণ PhonePe অ্যাপ (PhonePe Business বাদ দেওয়া হয়েছে)
    private val phonePePackage = "com.phonepe.app"

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            setupIndianBengaliMaleVoice(tts)
            isTtsReady = true
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val packageName = sbn?.packageName ?: return
        if (packageName != phonePePackage) return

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

            val prefs = getSharedPreferences("VoiceAlertPrefs", Context.MODE_PRIVATE)
            val speakSenderName = prefs.getBoolean("speak_sender_name", true)
            val voiceStyle = prefs.getString("voice_style", "normal") ?: "normal"

            val senderName = if (speakSenderName) extractSenderName(fullMessage) else null
            speakWithStyle(tts, voiceStyle, amount, senderName)
        }
    }

    private fun extractAmount(message: String): String? {
        val pattern = Pattern.compile("(?:₹|Rs\\.?|INR)\\s*([0-9,]+(?:\\.[0-9]{1,2})?)", Pattern.CASE_INSENSITIVE)
        val matcher = pattern.matcher(message)
        return if (matcher.find()) matcher.group(1)?.replace(",", "") else null
    }

    private fun extractSenderName(message: String): String? {
        val fromPattern = Pattern.compile(
            "from\\s+([A-Za-z][A-Za-z\\s\\.]{1,30}?)(?:\\s+(?:via|on|in|to|using|UPI|at|for)|\\.|,|$)",
            Pattern.CASE_INSENSITIVE
        )
        val fromMatcher = fromPattern.matcher(message)
        if (fromMatcher.find()) return fromMatcher.group(1)?.trim()

        val paidPattern = Pattern.compile(
            "^([A-Za-z][A-Za-z\\s\\.]{1,30}?)\\s+(?:has\\s+)?paid\\s+you",
            Pattern.CASE_INSENSITIVE
        )
        val paidMatcher = paidPattern.matcher(message.trim())
        if (paidMatcher.find()) return paidMatcher.group(1)?.trim()

        return null
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    companion object {
        // পিওর ইন্ডিয়ান বাংলা (bn-IN) পুরুষ কণ্ঠ সেট করার ফাংশন
        fun setupIndianBengaliMaleVoice(tts: TextToSpeech?) {
            val bnIn = Locale("bn", "IN")
            tts?.language = bnIn

            val voices = tts?.voices ?: return
            val bnInVoices = voices.filter {
                it.locale.language.equals("bn", ignoreCase = true) &&
                it.locale.country.equals("IN", ignoreCase = true)
            }

            // Google TTS-এ সাধারণত পুরুষ ভয়েসের নামে 'bnm', 'bnf', 'bng' বা 'male' থাকে
            val maleVoice = bnInVoices.firstOrNull {
                val n = it.name.lowercase()
                n.contains("male") || n.contains("bnm") || n.contains("bng")
            } ?: bnInVoices.firstOrNull()

            if (maleVoice != null) {
                tts.voice = maleVoice
            }
        }

        // ভয়েস স্টাইল অনুযায়ী পিচ, স্পিড ও বাংলা ডায়ালগ সেট করা
        fun speakWithStyle(tts: TextToSpeech?, style: String, amount: String, senderName: String?) {
            val speechText = when (style) {
                "jeet" -> {
                    tts?.setPitch(0.85f)
                    tts?.setSpeechRate(1.02f)
                    if (!senderName.isNullOrBlank()) {
                        "বস! ফোনপে-তে $senderName $amount টাকা পাঠিয়েছেন।"
                    } else {
                        "বস! ফোনপে-তে $amount টাকা ঢুকেছে।"
                    }
                }
                "amitabh" -> {
                    tts?.setPitch(0.65f)
                    tts?.setSpeechRate(0.82f)
                    if (!senderName.isNullOrBlank()) {
                        "নমস্কার! আপনার ফোনপে-তে $senderName $amount টাকা জমা করেছেন।"
                    } else {
                        "নমস্কার! আপনার ফোনপে-তে $amount টাকা জমা হয়েছে।"
                    }
                }
                else -> {
                    tts?.setPitch(0.95f)
                    tts?.setSpeechRate(0.95f)
                    if (!senderName.isNullOrBlank()) {
                        "ফোনপে-তে $senderName $amount টাকা দিয়েছেন।"
                    } else {
                        "ফোনপে-তে $amount টাকা জমা হয়েছে।"
                    }
                }
            }

            tts?.speak(speechText, TextToSpeech.QUEUE_ADD, null, "PAYMENT_ALERT")
        }
    }
}
