package com.example.upidefender

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.example.upidefender.i18n.AppStrings
import com.example.upidefender.i18n.Language
import com.example.upidefender.tts.TtsManager
import com.example.upidefender.tts.TtsStatus
import com.example.upidefender.ui.components.AboutSafetyLimitsDialog
import com.example.upidefender.ui.screens.AppDestination
import com.example.upidefender.ui.screens.CheckLinkOrQrScreen
import com.example.upidefender.ui.screens.CheckScreenshotScreen
import com.example.upidefender.ui.screens.HomeScreen
import com.example.upidefender.ui.screens.RecentPaymentsScreen
import com.example.upidefender.ui.screens.ReportFraudSheet
import com.example.upidefender.ui.theme.UPIdefenderTheme

private const val PREFS_NAME = "upidefender_prefs"
private const val KEY_LANGUAGE_CODE = "selected_language_code"

class MainActivity : ComponentActivity() {
    private var incomingSharedText by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        incomingSharedText = extractSharedText(intent)
        enableEdgeToEdge()
        setContent {
            UPIdefenderTheme {
                UPIdefenderApp(
                    sharedText = incomingSharedText,
                    onSharedTextConsumed = { incomingSharedText = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val shared = extractSharedText(intent)
        if (!shared.isNullOrBlank()) {
            incomingSharedText = shared
        }
    }

    private fun extractSharedText(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        if (intent.type?.startsWith("text/plain") != true) return null
        return intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.takeIf { it.isNotEmpty() }
    }
}

@Composable
fun UPIdefenderApp(
    sharedText: String? = null,
    onSharedTextConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    var selectedLanguage by rememberSaveable {
        mutableStateOf(Language.fromCode(prefs.getString(KEY_LANGUAGE_CODE, Language.EN.code)))
    }
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.HOME) }
    var showFraudSheet by rememberSaveable { mutableStateOf(false) }
    var showSafetyLimitsDialog by rememberSaveable { mutableStateOf(false) }
    var ttsStatus by remember { mutableStateOf<TtsStatus>(TtsStatus.Initializing) }

    val ttsManager = remember(context) {
        TtsManager(
            context = context,
            initialLanguage = selectedLanguage,
            onStatusChanged = { newStatus -> ttsStatus = newStatus },
        )
    }

    DisposableEffect(ttsManager) {
        onDispose { ttsManager.shutdown() }
    }

    LaunchedEffect(sharedText) {
        if (!sharedText.isNullOrBlank()) {
            ttsManager.stop()
            showFraudSheet = false
            showSafetyLimitsDialog = false
            currentDestination = AppDestination.SCAN_QR
        }
    }

    val strings = AppStrings.of(selectedLanguage)

    fun switchLanguage(language: Language) {
        if (language == selectedLanguage) return
        ttsManager.stop()
        selectedLanguage = language
        prefs.edit().putString(KEY_LANGUAGE_CODE, language.code).apply()
        ttsManager.setLanguage(language)
    }

    fun toggleSpeech(utteranceId: String, text: String) {
        val isThisSpeaking = ttsStatus is TtsStatus.Speaking &&
            (ttsStatus as TtsStatus.Speaking).utteranceId == utteranceId
        if (isThisSpeaking) {
            ttsManager.stop()
        } else {
            ttsManager.speak(
                text = text,
                language = selectedLanguage,
                utteranceId = utteranceId,
            )
        }
    }

    BackHandler(enabled = currentDestination != AppDestination.HOME && !showFraudSheet && !showSafetyLimitsDialog) {
        ttsManager.stop()
        currentDestination = AppDestination.HOME
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)

        when (currentDestination) {
            AppDestination.HOME -> HomeScreen(
                selectedLanguage = selectedLanguage,
                strings = strings,
                ttsStatus = ttsStatus,
                onLanguageSelected = ::switchLanguage,
                onOpenDestination = { destination ->
                    ttsManager.stop()
                    currentDestination = destination
                },
                onToggleSafetySpeech = {
                    toggleSpeech(TtsManager.UTTERANCE_SAFETY, strings.safetySpeechText)
                },
                onToggleEmergencySpeech = {
                    toggleSpeech(TtsManager.UTTERANCE_EMERGENCY, strings.emergencySpeechText)
                },
                onInstallVoice = { ttsManager.openVoiceInstallSettings(context) },
                onOpenReportFraud = {
                    ttsManager.stop()
                    showFraudSheet = true
                },
                onOpenSafetyLimits = {
                    ttsManager.stop()
                    showSafetyLimitsDialog = true
                },
                modifier = contentModifier,
            )

            AppDestination.SCAN_QR -> CheckLinkOrQrScreen(
                selectedLanguage = selectedLanguage,
                strings = strings,
                ttsStatus = ttsStatus,
                sharedText = sharedText,
                onSharedTextConsumed = onSharedTextConsumed,
                onLanguageSelected = ::switchLanguage,
                onBack = {
                    ttsManager.stop()
                    currentDestination = AppDestination.HOME
                },
                onSpeakResult = { text ->
                    toggleSpeech(TtsManager.UTTERANCE_ANALYZER, text)
                },
                onInstallVoice = { ttsManager.openVoiceInstallSettings(context) },
                onOpenReportFraud = {
                    ttsManager.stop()
                    showFraudSheet = true
                },
                modifier = contentModifier,
            )

            AppDestination.CHECK_SCREENSHOT -> CheckScreenshotScreen(
                selectedLanguage = selectedLanguage,
                strings = strings,
                ttsStatus = ttsStatus,
                onLanguageSelected = ::switchLanguage,
                onBack = {
                    ttsManager.stop()
                    currentDestination = AppDestination.HOME
                },
                onSpeakText = { text ->
                    toggleSpeech(TtsManager.UTTERANCE_SCREENSHOT, text)
                },
                onInstallVoice = { ttsManager.openVoiceInstallSettings(context) },
                modifier = contentModifier,
            )

            AppDestination.RECENT_PAYMENTS -> RecentPaymentsScreen(
                selectedLanguage = selectedLanguage,
                strings = strings,
                ttsStatus = ttsStatus,
                onLanguageSelected = ::switchLanguage,
                onBack = {
                    ttsManager.stop()
                    currentDestination = AppDestination.HOME
                },
                onSpeakText = { text ->
                    toggleSpeech(TtsManager.UTTERANCE_PAYMENTS, text)
                },
                onInstallVoice = { ttsManager.openVoiceInstallSettings(context) },
                modifier = contentModifier,
            )
        }

        if (showFraudSheet) {
            ReportFraudSheet(
                strings = strings,
                ttsStatus = ttsStatus,
                onToggleSpeech = {
                    toggleSpeech(TtsManager.UTTERANCE_FRAUD_SHEET, strings.fraudSheetSpeechText)
                },
                onInstallVoice = { ttsManager.openVoiceInstallSettings(context) },
                onDismiss = {
                    ttsManager.stop()
                    showFraudSheet = false
                },
            )
        }

        if (showSafetyLimitsDialog) {
            val isSpeakingLimits = ttsStatus is TtsStatus.Speaking &&
                (ttsStatus as TtsStatus.Speaking).utteranceId == TtsManager.UTTERANCE_SAFETY_LIMITS
            AboutSafetyLimitsDialog(
                strings = strings,
                isSpeaking = isSpeakingLimits,
                onToggleSpeech = {
                    toggleSpeech(TtsManager.UTTERANCE_SAFETY_LIMITS, strings.safetyLimits.speechText)
                },
                onDismiss = {
                    ttsManager.stop()
                    showSafetyLimitsDialog = false
                },
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreviewEn() {
    UPIdefenderTheme {
        HomeScreen(
            selectedLanguage = Language.EN,
            strings = AppStrings.of(Language.EN),
            ttsStatus = TtsStatus.Ready(Language.EN),
            onLanguageSelected = {},
            onOpenDestination = {},
            onToggleSafetySpeech = {},
            onToggleEmergencySpeech = {},
            onInstallVoice = {},
            onOpenReportFraud = {},
            onOpenSafetyLimits = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreviewHi() {
    UPIdefenderTheme {
        HomeScreen(
            selectedLanguage = Language.HI,
            strings = AppStrings.of(Language.HI),
            ttsStatus = TtsStatus.LanguageMissing(Language.HI),
            onLanguageSelected = {},
            onOpenDestination = {},
            onToggleSafetySpeech = {},
            onToggleEmergencySpeech = {},
            onInstallVoice = {},
            onOpenReportFraud = {},
            onOpenSafetyLimits = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreviewBn() {
    UPIdefenderTheme {
        HomeScreen(
            selectedLanguage = Language.BN,
            strings = AppStrings.of(Language.BN),
            ttsStatus = TtsStatus.Ready(Language.BN),
            onLanguageSelected = {},
            onOpenDestination = {},
            onToggleSafetySpeech = {},
            onToggleEmergencySpeech = {},
            onInstallVoice = {},
            onOpenReportFraud = {},
            onOpenSafetyLimits = {},
        )
    }
}
