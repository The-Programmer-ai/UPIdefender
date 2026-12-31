package com.example.upidefender.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.upidefender.R
import com.example.upidefender.analyzer.AnalysisResult
import com.example.upidefender.analyzer.ExtractedFieldKey
import com.example.upidefender.analyzer.RiskLevel
import com.example.upidefender.analyzer.ScamAnalyzer
import com.example.upidefender.i18n.Language
import com.example.upidefender.i18n.LocalizedStrings
import com.example.upidefender.tts.TtsManager
import com.example.upidefender.tts.TtsStatus
import com.example.upidefender.ui.components.LanguageSwitcherBar
import com.example.upidefender.ui.components.ListenToggleButton
import com.example.upidefender.ui.components.TtsStatusBanner
import com.example.upidefender.ui.theme.AppTheme
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

private enum class ScannerNotice {
    NONE,
    UNAVAILABLE,
    ERROR,
    CANCELLED,
    CLIPBOARD_EMPTY,
    SHARED_LOADED,
}

@Composable
fun CheckLinkOrQrScreen(
    selectedLanguage: Language,
    strings: LocalizedStrings,
    ttsStatus: TtsStatus,
    sharedText: String?,
    onSharedTextConsumed: () -> Unit,
    onLanguageSelected: (Language) -> Unit,
    onBack: () -> Unit,
    onSpeakResult: (String) -> Unit,
    onInstallVoice: () -> Unit,
    onOpenReportFraud: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val safetyColors = AppTheme.safetyColors
    val analyzerStrings = strings.analyzer

    var inputText by rememberSaveable { mutableStateOf("") }
    var analyzedInput by rememberSaveable { mutableStateOf<String?>(null) }
    var notice by rememberSaveable { mutableStateOf(ScannerNotice.NONE) }

    val analysisResult = remember(analyzedInput) {
        analyzedInput?.let { ScamAnalyzer.analyze(it) }
    }

    LaunchedEffect(sharedText) {
        if (!sharedText.isNullOrBlank()) {
            val trimmed = sharedText.trim()
            inputText = trimmed
            analyzedInput = trimmed
            notice = ScannerNotice.SHARED_LOADED
            onSharedTextConsumed()
        }
    }

    val isSpeakingResult = ttsStatus is TtsStatus.Speaking &&
        ttsStatus.utteranceId == TtsManager.UTTERANCE_ANALYZER

    val scrollState = rememberScrollState()

    fun runAnalysis(text: String, sourceNotice: ScannerNotice = ScannerNotice.NONE) {
        keyboardController?.hide()
        val trimmed = text.trim()
        inputText = trimmed
        analyzedInput = trimmed
        notice = sourceNotice
    }

    fun launchQrScanner() {
        keyboardController?.hide()
        val playServicesStatus = GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(context)
        if (playServicesStatus != ConnectionResult.SUCCESS) {
            notice = ScannerNotice.UNAVAILABLE
            return
        }

        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()

        runCatching {
            val scanner = GmsBarcodeScanning.getClient(context, options)
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    val rawValue = barcode.rawValue?.trim().orEmpty()
                    if (rawValue.isNotEmpty()) {
                        runAnalysis(rawValue, ScannerNotice.NONE)
                    } else {
                        notice = ScannerNotice.ERROR
                    }
                }
                .addOnCanceledListener {
                    notice = ScannerNotice.CANCELLED
                }
                .addOnFailureListener { error ->
                    val apiCode = (error as? ApiException)?.statusCode
                    notice = when (apiCode) {
                        CommonStatusCodes.DEVELOPER_ERROR,
                        CommonStatusCodes.API_NOT_CONNECTED,
                        ConnectionResult.SERVICE_MISSING,
                        ConnectionResult.SERVICE_DISABLED,
                        ConnectionResult.SERVICE_INVALID,
                        -> ScannerNotice.UNAVAILABLE
                        else -> ScannerNotice.ERROR
                    }
                }
        }.onFailure {
            notice = ScannerNotice.UNAVAILABLE
        }
    }

    fun pasteFromClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clipText = clipboard?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(context)
            ?.toString()
            ?.trim()
            .orEmpty()

        if (clipText.isEmpty()) {
            notice = ScannerNotice.CLIPBOARD_EMPTY
        } else {
            runAnalysis(clipText, ScannerNotice.NONE)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = strings.backButton,
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = analyzerStrings.screenTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = analyzerStrings.screenSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Language switcher keeps EN/HI/BN 1-tap reachable
        LanguageSwitcherBar(
            selectedLanguage = selectedLanguage,
            onLanguageSelected = onLanguageSelected,
        )

        TtsStatusBanner(
            ttsStatus = ttsStatus,
            strings = strings,
            onInstallVoice = onInstallVoice,
        )

        // Primary Scan QR Code button card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = ::launchQrScanner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_qr_scan),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = analyzerStrings.scanQrButton,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Text(
                    text = analyzerStrings.scanQrHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Paste / Type Message or Link section
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = analyzerStrings.inputSectionLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                OutlinedTextField(
                    value = inputText,
                    onValueChange = {
                        inputText = it
                        if (notice == ScannerNotice.CLIPBOARD_EMPTY) {
                            notice = ScannerNotice.NONE
                        }
                    },
                    placeholder = {
                        Text(
                            text = analyzerStrings.inputPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 112.dp),
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = ::pasteFromClipboard,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_content_paste),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = analyzerStrings.pasteButton,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }

                    if (inputText.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                inputText = ""
                                analyzedInput = null
                                notice = ScannerNotice.NONE
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = analyzerStrings.clearButton,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Button(
                    onClick = { runAnalysis(inputText, ScannerNotice.NONE) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = safetyColors.teal,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = analyzerStrings.analyzeButton,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }

        // Inline scanner/clipboard/share notice
        if (notice != ScannerNotice.NONE) {
            val (noticeText, noticeBg, noticeFg, noticeBorder) = when (notice) {
                ScannerNotice.UNAVAILABLE -> NoticeStyle(
                    analyzerStrings.scannerUnavailableMessage,
                    safetyColors.warningContainer,
                    safetyColors.onWarningContainer,
                    safetyColors.warningBorder,
                )
                ScannerNotice.ERROR -> NoticeStyle(
                    analyzerStrings.scannerErrorMessage,
                    safetyColors.dangerContainer,
                    safetyColors.onDangerContainer,
                    safetyColors.danger,
                )
                ScannerNotice.CANCELLED -> NoticeStyle(
                    analyzerStrings.scannerCancelledMessage,
                    MaterialTheme.colorScheme.surfaceVariant,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                    MaterialTheme.colorScheme.outline,
                )
                ScannerNotice.CLIPBOARD_EMPTY -> NoticeStyle(
                    analyzerStrings.clipboardEmptyMessage,
                    safetyColors.warningContainer,
                    safetyColors.onWarningContainer,
                    safetyColors.warningBorder,
                )
                ScannerNotice.SHARED_LOADED -> NoticeStyle(
                    analyzerStrings.sharedMessageLoadedHint,
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    MaterialTheme.colorScheme.primary,
                )
                ScannerNotice.NONE -> NoticeStyle("", Color.Transparent, Color.Transparent, Color.Transparent)
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = noticeBg,
                border = BorderStroke(1.dp, noticeBorder),
            ) {
                Text(
                    text = noticeText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = noticeFg,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }

        // Color-coded analysis result card (or concise neutral prompt when input is empty)
        if (analysisResult != null) {
            if (analysisResult.nextStepKey == com.example.upidefender.analyzer.NextStepKey.EMPTY_INPUT) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = safetyColors.warningContainer,
                    border = BorderStroke(1.dp, safetyColors.warningBorder),
                ) {
                    Text(
                        text = analyzerStrings.nextStepText(analysisResult.nextStepKey),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = safetyColors.onWarningContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            } else {
                AnalysisResultCard(
                    result = analysisResult,
                    strings = strings,
                    isSpeaking = isSpeakingResult,
                    onToggleSpeech = {
                        val spoken = analyzerStrings.spokenSummary(
                            level = analysisResult.riskLevel,
                            reasons = analysisResult.reasons,
                            nextStepKey = analysisResult.nextStepKey,
                        )
                        onSpeakResult(spoken)
                    },
                    onOpenReportFraud = onOpenReportFraud,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

private data class NoticeStyle(
    val text: String,
    val background: Color,
    val foreground: Color,
    val border: Color,
)

@Composable
private fun AnalysisResultCard(
    result: AnalysisResult,
    strings: LocalizedStrings,
    isSpeaking: Boolean,
    onToggleSpeech: () -> Unit,
    onOpenReportFraud: () -> Unit,
) {
    val safetyColors = AppTheme.safetyColors
    val analyzerStrings = strings.analyzer

    val (containerColor, contentColor, accentColor, borderColor, iconRes) = when (result.riskLevel) {
        RiskLevel.SAFE -> ResultPalette(
            container = safetyColors.safeContainer,
            content = safetyColors.onSafeContainer,
            accent = safetyColors.safe,
            border = safetyColors.safe,
            iconRes = R.drawable.ic_check_circle,
        )
        RiskLevel.CAUTION -> ResultPalette(
            container = safetyColors.warningContainer,
            content = safetyColors.onWarningContainer,
            accent = safetyColors.warning,
            border = safetyColors.warningBorder,
            iconRes = R.drawable.ic_shield_warning,
        )
        RiskLevel.HIGH_RISK -> ResultPalette(
            container = safetyColors.dangerContainer,
            content = safetyColors.onDangerContainer,
            accent = safetyColors.danger,
            border = safetyColors.danger,
            iconRes = R.drawable.ic_shield_warning,
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(2.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Verdict header + Listen button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = analyzerStrings.resultHeading,
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColor.copy(alpha = 0.85f),
                        )
                        Text(
                            text = analyzerStrings.verdictTitle(result.riskLevel),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = contentColor,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                ListenToggleButton(
                    isSpeaking = isSpeaking,
                    listenLabel = strings.listenButton,
                    stopLabel = strings.stopButton,
                    onClick = onToggleSpeech,
                    containerColor = accentColor,
                    contentColor = Color.White,
                )
            }

            // Detected type badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.14f),
            ) {
                Text(
                    text = analyzerStrings.detectedTypeLabel(result.detectedType),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }

            // Extracted fields (Payee Name, UPI ID, Amount, Host, etc.)
            if (result.extractedFields.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = analyzerStrings.detailsHeading,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        result.extractedFields.forEach { field ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = analyzerStrings.fieldLabel(field.key),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val formattedValue = if (field.key == ExtractedFieldKey.AMOUNT && !field.value.startsWith("₹")) {
                                    "₹${field.value}"
                                } else {
                                    field.value
                                }
                                Text(
                                    text = formattedValue,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Bullet-point reasons
            if (result.reasons.isNotEmpty()) {
                HorizontalDivider(color = borderColor.copy(alpha = 0.35f))
                Text(
                    text = analyzerStrings.reasonsHeading,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    result.reasons.forEach { reasonKey ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = accentColor,
                            )
                            Text(
                                text = analyzerStrings.reasonText(reasonKey),
                                style = MaterialTheme.typography.bodyLarge,
                                color = contentColor,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Recommended next step box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = analyzerStrings.nextStepHeading,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = contentColor,
                    )
                    Text(
                        text = analyzerStrings.nextStepText(result.nextStepKey),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = contentColor,
                    )
                }
            }

            // Always show "still verify in own UPI app" reminder on SAFE results
            if (result.riskLevel == RiskLevel.SAFE) {
                Text(
                    text = analyzerStrings.safeReminder,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = contentColor,
                )
            }

            // Quick Report Fraud (1930) button for HIGH_RISK results
            if (result.riskLevel == RiskLevel.HIGH_RISK) {
                Button(
                    onClick = onOpenReportFraud,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = safetyColors.danger,
                        contentColor = Color.White,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_call),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = analyzerStrings.reportFraudAction,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

private data class ResultPalette(
    val container: Color,
    val content: Color,
    val accent: Color,
    val border: Color,
    val iconRes: Int,
)
