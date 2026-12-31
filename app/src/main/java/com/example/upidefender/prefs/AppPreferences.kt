package com.example.upidefender.prefs

import android.content.Context
import com.example.upidefender.i18n.Language
import com.example.upidefender.payments.PaymentLogRepository
import java.io.File

object AppPreferences {
    private const val PREFS_NAME = "upidefender_prefs"
    private const val KEY_LANGUAGE_CODE = "selected_language_code"
    private const val KEY_SOUNDBOX_ENABLED = "soundbox_enabled"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getLanguage(context: Context): Language =
        Language.fromCode(prefs(context).getString(KEY_LANGUAGE_CODE, Language.EN.code))

    fun setLanguage(context: Context, language: Language) {
        prefs(context).edit().putString(KEY_LANGUAGE_CODE, language.code).apply()
    }

    fun isSoundboxEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SOUNDBOX_ENABLED, false)

    fun setSoundboxEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SOUNDBOX_ENABLED, enabled).apply()
    }

    /** Clears locally stored payment history and cached screenshot capture files. */
    fun clearCacheAndHistory(context: Context) {
        PaymentLogRepository.clearHistory(context)
        val capturesDir = File(context.applicationContext.cacheDir, "payment-captures")
        if (capturesDir.exists()) {
            capturesDir.listFiles()?.forEach { file ->
                runCatching { file.delete() }
            }
        }
    }
}
