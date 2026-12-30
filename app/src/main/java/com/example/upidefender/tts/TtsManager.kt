package com.example.upidefender.tts

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.upidefender.i18n.Language
import java.util.Locale

/**
 * Current state of [TtsManager], delivered on the main thread.
 */
sealed interface TtsStatus {
    data object Initializing : TtsStatus
    data class Ready(val language: Language) : TtsStatus
    data class Speaking(val utteranceId: String, val language: Language) : TtsStatus
    data class LanguageMissing(val language: Language) : TtsStatus
    data class LanguageNotSupported(val language: Language) : TtsStatus
    data object EngineError : TtsStatus
}

/**
 * Lightweight wrapper around Android's native [TextToSpeech] supporting
 * Indian English (`en-IN`), Hindi (`hi-IN`), and Bengali (`bn-IN`).
 */
class TtsManager(
    context: Context,
    private val initialLanguage: Language = Language.EN,
    private val onStatusChanged: (TtsStatus) -> Unit = {},
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var isShutdown = false
    private var activeLanguage: Language = initialLanguage
    private var pendingSpeech: PendingSpeech? = null

    var status: TtsStatus = TtsStatus.Initializing
        private set

    init {
        emitStatus(TtsStatus.Initializing)
        tts = TextToSpeech(appContext) { initStatus ->
            mainHandler.post {
                if (isShutdown) return@post
                if (initStatus != TextToSpeech.SUCCESS) {
                    isInitialized = false
                    pendingSpeech = null
                    emitStatus(TtsStatus.EngineError)
                    return@post
                }

                isInitialized = true
                configureEngine()
                val available = applyLanguage(activeLanguage)
                val queued = pendingSpeech
                pendingSpeech = null
                if (queued != null && available) {
                    speakNow(queued.text, queued.language, queued.utteranceId)
                }
            }
        }
    }

    /**
     * Checks availability of [language] and switches the TTS engine to it.
     * Returns `true` if the voice is ready to use immediately.
     */
    fun setLanguage(language: Language): Boolean {
        if (isShutdown) return false
        activeLanguage = language
        if (!isInitialized) {
            emitStatus(TtsStatus.Initializing)
            return false
        }
        return applyLanguage(language)
    }

    /**
     * Speaks [text] in [language]. Stops any previous utterance first.
     * If the voice data is missing or unsupported, triggers [onStatusChanged]
     * with [TtsStatus.LanguageMissing] or [TtsStatus.LanguageNotSupported].
     */
    fun speak(
        text: String,
        language: Language = activeLanguage,
        utteranceId: String = DEFAULT_UTTERANCE_ID,
    ) {
        if (isShutdown || text.isBlank()) return
        activeLanguage = language

        if (!isInitialized) {
            pendingSpeech = PendingSpeech(text, language, utteranceId)
            emitStatus(TtsStatus.Initializing)
            return
        }

        if (!applyLanguage(language)) {
            return
        }
        speakNow(text, language, utteranceId)
    }

    /**
     * Stops any ongoing speech and resets status to Ready if the current language is usable.
     */
    fun stop() {
        pendingSpeech = null
        if (isShutdown || !isInitialized) return
        tts?.stop()
        if (status is TtsStatus.Speaking) {
            emitStatus(TtsStatus.Ready(activeLanguage))
        }
    }

    /**
     * Opens the device's TTS voice download screen so the user can install missing voices.
     * Returns `true` if a settings screen was opened.
     */
    fun openVoiceInstallSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
            Intent("com.android.settings.TTS_SETTINGS"),
        )
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Try next fallback intent
            }
        }
        return false
    }

    /**
     * Releases native TTS resources. Call when the owning Activity or screen is destroyed.
     */
    fun shutdown() {
        if (isShutdown) return
        isShutdown = true
        pendingSpeech = null
        mainHandler.removeCallbacksAndMessages(null)
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun configureEngine() {
        val engine = tts ?: return
        // Slightly slower cadence improves clarity in noisy shop environments.
        engine.setSpeechRate(0.92f)
        engine.setPitch(1.0f)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val id = utteranceId ?: DEFAULT_UTTERANCE_ID
                mainHandler.post {
                    if (!isShutdown) {
                        emitStatus(TtsStatus.Speaking(id, activeLanguage))
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    if (!isShutdown && status is TtsStatus.Speaking) {
                        emitStatus(TtsStatus.Ready(activeLanguage))
                    }
                }
            }

            @Deprecated("Deprecated in Android API, kept for older devices.")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    if (!isShutdown) {
                        emitStatus(TtsStatus.EngineError)
                    }
                }
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                mainHandler.post {
                    if (!isShutdown) {
                        emitStatus(TtsStatus.EngineError)
                    }
                }
            }
        })
    }

    private fun applyLanguage(language: Language): Boolean {
        val engine = tts ?: run {
            emitStatus(TtsStatus.EngineError)
            return false
        }

        val primaryResult = evaluateAndSet(engine, language.locale)
        if (primaryResult == CheckResult.AVAILABLE) {
            emitStatus(TtsStatus.Ready(language))
            return true
        }

        // Fall back to base language (e.g., "hi" or "bn") only if the exact -IN tag isn't present.
        val baseLocale = Locale.forLanguageTag(language.code)
        val fallbackResult = if (baseLocale != language.locale) {
            evaluateAndSet(engine, baseLocale)
        } else {
            primaryResult
        }

        if (fallbackResult == CheckResult.AVAILABLE) {
            emitStatus(TtsStatus.Ready(language))
            return true
        }

        when {
            primaryResult == CheckResult.MISSING_DATA || fallbackResult == CheckResult.MISSING_DATA ->
                emitStatus(TtsStatus.LanguageMissing(language))
            else ->
                emitStatus(TtsStatus.LanguageNotSupported(language))
        }
        return false
    }

    private fun evaluateAndSet(engine: TextToSpeech, locale: Locale): CheckResult {
        val availability = engine.isLanguageAvailable(locale)
        if (availability == TextToSpeech.LANG_MISSING_DATA) {
            return CheckResult.MISSING_DATA
        }
        if (availability == TextToSpeech.LANG_NOT_SUPPORTED) {
            return CheckResult.NOT_SUPPORTED
        }
        return when (engine.setLanguage(locale)) {
            TextToSpeech.LANG_MISSING_DATA -> CheckResult.MISSING_DATA
            TextToSpeech.LANG_NOT_SUPPORTED -> CheckResult.NOT_SUPPORTED
            else -> CheckResult.AVAILABLE
        }
    }

    private fun speakNow(text: String, language: Language, utteranceId: String) {
        val engine = tts ?: run {
            emitStatus(TtsStatus.EngineError)
            return
        }
        val speakResult = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (speakResult != TextToSpeech.SUCCESS) {
            emitStatus(TtsStatus.EngineError)
        } else {
            emitStatus(TtsStatus.Speaking(utteranceId, language))
        }
    }

    private fun emitStatus(newStatus: TtsStatus) {
        status = newStatus
        onStatusChanged(newStatus)
    }

    private data class PendingSpeech(
        val text: String,
        val language: Language,
        val utteranceId: String,
    )

    private enum class CheckResult {
        AVAILABLE,
        MISSING_DATA,
        NOT_SUPPORTED,
    }

    companion object {
        const val DEFAULT_UTTERANCE_ID = "upidefender_tts"
        const val UTTERANCE_SAFETY = "upidefender_safety"
        const val UTTERANCE_FRAUD_SHEET = "upidefender_fraud_sheet"
        const val UTTERANCE_EMERGENCY = "upidefender_emergency"
        const val UTTERANCE_SAFETY_LIMITS = "upidefender_safety_limits"
        const val UTTERANCE_ANALYZER = "upidefender_analyzer"
        const val UTTERANCE_SCREENSHOT = "upidefender_screenshot"
        const val UTTERANCE_PAYMENTS = "upidefender_payments"
    }
}
