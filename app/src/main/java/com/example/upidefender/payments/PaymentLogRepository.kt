package com.example.upidefender.payments

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject

data class PaymentCredit(
    val amountRupees: Double,
    val senderOrApp: String,
    val timestampMillis: Long,
    val isDemo: Boolean = false,
)

/** Stores only notifications classified as incoming credits. Unrelated text is never persisted. */
object PaymentLogRepository {
    private const val PREFS = "verified_payment_log"
    private const val KEY_CREDITS = "credits_json"
    private const val MAX_CREDITS = 25
    const val GENERIC_APP_SENTINEL = "__generic_payment_app__"
    const val DEMO_APP_SENTINEL = "__demo_sample__"

    private var cachedCredits: List<PaymentCredit>? = null

    @Synchronized
    fun recent(context: Context): List<PaymentCredit> {
        cachedCredits?.let { return it }
        val decoded = decode(
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_CREDITS, null),
        )
        cachedCredits = decoded
        return decoded
    }

    @Synchronized
    fun addCredit(context: Context, credit: PaymentCredit) {
        val credits = (recent(context).filterNot { it.isDemo } + credit.copy(isDemo = false))
            .sortedByDescending { it.timestampMillis }
            .take(MAX_CREDITS)
        persist(context, credits)
    }

    @Synchronized
    fun addDemoCredit(context: Context, now: Long = System.currentTimeMillis()) {
        val credits = (recent(context) + PaymentCredit(250.0, DEMO_APP_SENTINEL, now, isDemo = true))
            .sortedByDescending { it.timestampMillis }
            .take(MAX_CREDITS)
        persist(context, credits)
    }

    @Synchronized
    fun clearHistory(context: Context) {
        cachedCredits = emptyList()
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY_CREDITS).apply()
    }

    fun matchingCredit(
        context: Context,
        amountRupees: Double,
        now: Long = System.currentTimeMillis(),
        windowMillis: Long = 15 * 60 * 1000L,
    ): PaymentCredit? = recent(context).firstOrNull { credit ->
        !credit.isDemo && kotlin.math.abs(credit.amountRupees - amountRupees) < 0.01 &&
            credit.timestampMillis in (now - windowMillis)..now
    }

    fun hasNotificationAccess(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners",
        ).orEmpty()
        val component = ComponentName(context, PaymentNotificationService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(component, ignoreCase = true) }
    }

    private fun persist(context: Context, credits: List<PaymentCredit>) {
        cachedCredits = credits
        val array = JSONArray()
        credits.forEach { credit ->
            array.put(JSONObject()
                .put("amount", credit.amountRupees)
                .put("app", credit.senderOrApp)
                .put("time", credit.timestampMillis)
                .put("demo", credit.isDemo))
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_CREDITS, array.toString()).apply()
    }

    private fun decode(raw: String?): List<PaymentCredit> = runCatching {
        val array = JSONArray(raw ?: "[]")
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val amount = item.optDouble("amount", Double.NaN)
            if (!amount.isFinite() || amount <= 0.0) return@mapNotNull null
            PaymentCredit(
                amountRupees = amount,
                senderOrApp = item.optString("app", GENERIC_APP_SENTINEL),
                timestampMillis = item.optLong("time", 0L),
                isDemo = item.optBoolean("demo", false),
            )
        }.sortedByDescending { it.timestampMillis }.take(MAX_CREDITS)
    }.getOrDefault(emptyList())
}
