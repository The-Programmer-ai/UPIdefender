package com.example.upidefender

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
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
import com.example.upidefender.prefs.AppPreferences
import com.example.upidefender.tts.TtsManager
import com.example.upidefender.tts.TtsStatus
import com.example.upidefender.ui.components.AboutSafetyLimitsDialog
import com.example.upidefender.ui.components.SettingsDialog
import com.example.upidefender.ui.screens.AppDestination
import com.example.upidefender.ui.screens.CheckLinkOrQrScreen
import com.example.upidefender.ui.screens.CheckScreenshotScreen
import com.example.upidefender.ui.screens.HomeScreen
import com.example.upidefender.ui.screens.RecentPaymentsScreen
import com.example.upidefender.ui.screens.ReportFraudSheet
import com.example.upidefender.ui.theme.UPIdefenderTheme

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

    var selectedLanguage by rememberSaveable {
        mutableStateOf(AppPreferences.getLanguage(context))
    }
    var soundboxEnabled by rememberSaveable {
        mutableStateOf(AppPreferences.isSoundboxEnabled(context))
    }
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.HOME) }
    var showFraudSheet by rememberSaveable { mutableStateOf(false) }
    var showSafetyLimitsDialog by rememberSaveable { mutableStateOf(false) }
    var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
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
        AppPreferences.setLanguage(context, language)
        ttsManager.setLanguage(language)
    }

    fun toggleSoundbox(enabled: Boolean) {
        soundboxEnabled = enabled
        AppPreferences.setSoundboxEnabled(context, enabled)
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

    BackHandler(enabled = currentDestination != AppDestination.HOME && !showFraudSheet && !showSafetyLimitsDialog && !showSettingsDialog) {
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
                soundboxEnabled = soundboxEnabled,
                onSoundboxToggle = ::toggleSoundbox,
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
                onOpenSettings = {
                    ttsManager.stop()
                    showSettingsDialog = true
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
                soundboxEnabled = soundboxEnabled,
                onSoundboxToggle = ::toggleSoundbox,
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

        if (showSettingsDialog) {
            SettingsDialog(
                selectedLanguage = selectedLanguage,
                strings = strings,
                onLanguageSelected = ::switchLanguage,
                onClearCacheAndHistory = {
                    AppPreferences.clearCacheAndHistory(context)
                    Toast.makeText(context, strings.settings.clearedToast, Toast.LENGTH_SHORT).show()
                },
                onDismiss = {
                    showSettingsDialog = false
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
            soundboxEnabled = true,
            onSoundboxToggle = {},
            onLanguageSelected = {},
            onOpenDestination = {},
            onToggleSafetySpeech = {},
            onToggleEmergencySpeech = {},
            onInstallVoice = {},
            onOpenReportFraud = {},
            onOpenSafetyLimits = {},
            onOpenSettings = {},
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
            soundboxEnabled = false,
            onSoundboxToggle = {},
            onLanguageSelected = {},
            onOpenDestination = {},
            onToggleSafetySpeech = {},
            onToggleEmergencySpeech = {},
            onInstallVoice = {},
            onOpenReportFraud = {},
            onOpenSafetyLimits = {},
            onOpenSettings = {},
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
            soundboxEnabled = true,
            onSoundboxToggle = {},
            onLanguageSelected = {},
            onOpenDestination = {},
            onToggleSafetySpeech = {},
            onToggleEmergencySpeech = {},
            onInstallVoice = {},
            onOpenReportFraud = {},
            onOpenSafetyLimits = {},
            onOpenSettings = {},
        )
    }
}
