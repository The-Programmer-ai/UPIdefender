package com.example.upidefender.payments

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class PaymentNotificationService : NotificationListenerService() {
    private val appLabelCache = ConcurrentHashMap<String, String>()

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
