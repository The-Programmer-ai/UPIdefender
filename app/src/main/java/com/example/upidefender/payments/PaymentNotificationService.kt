package com.example.upidefender.payments

import android.app.Notification
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import com.example.upidefender.i18n.AppStrings
import com.example.upidefender.i18n.Language
import com.example.upidefender.prefs.AppPreferences
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class PaymentNotificationService : NotificationListenerService() {
    private val appLabelCache = ConcurrentHashMap<String, String>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var soundboxTts: TextToSpeech? = null
    private var isTtsReady = false
    private var pendingAnnouncement: PendingAnnouncement? = null

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.joinToString(" ") { it.toString() }.orEmpty()
        if (title.isBlank() && text.isBlank() && bigText.isBlank() && lines.isBlank()) return

        val transientText = buildString {
            if (title.isNotBlank()) append(title).append(' ')
            if (text.isNotBlank()) append(text).append(' ')
            if (bigText.isNotBlank()) append(bigText).append(' ')
            if (lines.isNotBlank()) append(lines)
        }

        val lower = transientText.lowercase(Locale.ROOT)
        if (excludedTextRegex.containsMatchIn(lower) || !incomingCreditRegex.containsMatchIn(lower)) return
        val amount = amountRegex.find(transientText)?.let { match ->
            (match.groups[1]?.value ?: match.groups[2]?.value)
                ?.replace(",", "")?.toDoubleOrNull()?.takeIf { it > 0.0 }
        } ?: return

        val packageName = sbn.packageName.orEmpty()
        val appName = resolveAppLabel(packageName)
        PaymentLogRepository.addCredit(
            this,
            PaymentCredit(amount, appName, sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()),
        )

        if (AppPreferences.isSoundboxEnabled(this)) {
            announceRealCredit(amount)
        }
    }

    private fun announceRealCredit(amount: Double) {
        val language = AppPreferences.getLanguage(this)
        val formattedAmount = formatSpokenAmount(amount)
        val message = AppStrings.of(language).payments.soundboxAnnouncement.format(formattedAmount)
        mainHandler.post {
            speakSoundbox(message, language)
        }
    }

    private fun speakSoundbox(message: String, language: Language) {
        val existing = soundboxTts
        if (existing == null) {
            pendingAnnouncement = PendingAnnouncement(message, language)
            soundboxTts = TextToSpeech(applicationContext) { status ->
                mainHandler.post {
                    if (status == TextToSpeech.SUCCESS) {
                        isTtsReady = true
                        soundboxTts?.setSpeechRate(0.92f)
                        val pending = pendingAnnouncement
                        pendingAnnouncement = null
                        if (pending != null) {
                            performSpeak(pending.text, pending.language)
                        }
                    } else {
                        isTtsReady = false
                        pendingAnnouncement = null
                        releaseTts()
                    }
                }
            }
            return
        }
        if (!isTtsReady) {
            pendingAnnouncement = PendingAnnouncement(message, language)
            return
        }
        performSpeak(message, language)
    }

    private fun performSpeak(text: String, language: Language) {
        val engine = soundboxTts ?: return
        val primary = engine.setLanguage(language.locale)
        if (primary == TextToSpeech.LANG_MISSING_DATA || primary == TextToSpeech.LANG_NOT_SUPPORTED) {
            val baseLocale = Locale.forLanguageTag(language.code)
            if (baseLocale != language.locale) {
                engine.setLanguage(baseLocale)
            }
        }
        engine.speak(text, TextToSpeech.QUEUE_ADD, null, "soundbox_${System.currentTimeMillis()}")
    }

    private fun formatSpokenAmount(amount: Double): String {
        val rounded = kotlin.math.round(amount)
        return if (kotlin.math.abs(amount - rounded) < 0.005) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.ROOT, "%.2f", amount)
        }
    }

    private fun releaseTts() {
        isTtsReady = false
        pendingAnnouncement = null
        soundboxTts?.stop()
        soundboxTts?.shutdown()
        soundboxTts = null
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        releaseTts()
        super.onDestroy()
    }

    private fun resolveAppLabel(packageName: String): String {
        if (packageName.isBlank()) return PaymentLogRepository.GENERIC_APP_SENTINEL
        return appLabelCache.getOrPut(packageName) {
            runCatching {
                packageManager.getApplicationLabel(
                    packageManager.getApplicationInfo(packageName, 0),
                ).toString()
            }.getOrDefault(PaymentLogRepository.GENERIC_APP_SENTINEL)
        }
    }

    private data class PendingAnnouncement(
        val text: String,
        val language: Language,
    )

    companion object {
        private val amountRegex = Regex(
            "(?i)(?:₹|rs\\.?|inr)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)|([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*(?:₹|rs\\.?|inr)",
        )
        private val incomingCreditRegex = Regex(
            "(?i)\\b(?:credited(?:\\s+to)?|received(?:\\s+from)?|paid\\s+you|sent\\s+you|deposited(?:\\s+to)?|money\\s+received|credit\\s+alert|has\\s+credited)\\b",
        )
        private val excludedTextRegex = Regex(
            "(?i)\\b(?:requested|requesting|collect|debit(?:ed)?|failed|failure|otp|one[- ]time password)\\b",
        )
    }
}
