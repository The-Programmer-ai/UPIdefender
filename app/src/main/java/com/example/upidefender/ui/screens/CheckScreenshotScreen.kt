package com.example.upidefender.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import com.example.upidefender.R
import com.example.upidefender.analyzer.PaymentScreenshotStatus
import com.example.upidefender.analyzer.RiskLevel
import com.example.upidefender.analyzer.ScreenshotValidationResult
import com.example.upidefender.analyzer.ScreenshotValidator
import com.example.upidefender.i18n.Language
import com.example.upidefender.i18n.LocalizedStrings
import com.example.upidefender.payments.PaymentLogRepository
import com.example.upidefender.payments.PaymentCredit
import com.example.upidefender.tts.TtsManager
import com.example.upidefender.tts.TtsStatus
import com.example.upidefender.ui.components.LanguageSwitcherBar
import com.example.upidefender.ui.components.ListenToggleButton
import com.example.upidefender.ui.components.TtsStatusBanner
import com.example.upidefender.ui.theme.AppTheme
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

private enum class ScreenshotNotice { NONE, UNREADABLE, CAMERA_ERROR, OCR_ERROR }

@Composable
fun CheckScreenshotScreen(
    selectedLanguage: Language,
    strings: LocalizedStrings,
    ttsStatus: TtsStatus,
    onLanguageSelected: (Language) -> Unit,
    onBack: () -> Unit,
    onSpeakText: (String) -> Unit,
    onInstallVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val copy = strings.screenshot
    var imageUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ScreenshotValidationResult?>(null) }
    var notice by remember { mutableStateOf(ScreenshotNotice.NONE) }
    var showExtractedText by rememberSaveable { mutableStateOf(false) }
    var notificationAccessEnabled by remember { mutableStateOf(PaymentLogRepository.hasNotificationAccess(context)) }
    var matchingCredit by remember { mutableStateOf<PaymentCredit?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            imageUri = uri
            result = null
            notice = ScreenshotNotice.NONE
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingCameraUri
        if (saved && uri != null) {
            imageUri = uri
            result = null
            notice = ScreenshotNotice.NONE
        } else {
            notice = ScreenshotNotice.CAMERA_ERROR
        }
    }

    LaunchedEffect(imageUri) {
        val uri = imageUri ?: return@LaunchedEffect
        loading = true
        result = null
        notice = ScreenshotNotice.NONE
        try {
            val image = InputImage.fromFilePath(context, uri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                val text = kotlinx.coroutines.suspendCancellableCoroutine<String> { continuation ->
                    recognizer.process(image)
                        .addOnSuccessListener { if (continuation.isActive) continuation.resume(it.text) {} }
                        .addOnFailureListener { error -> if (continuation.isActive) continuation.resumeWith(Result.failure(error)) }
                }
                if (text.isBlank()) notice = ScreenshotNotice.UNREADABLE
                else result = ScreenshotValidator.validate(text)
            } finally {
                recognizer.close()
            }
        } catch (_: Exception) {
            notice = ScreenshotNotice.OCR_ERROR
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            notificationAccessEnabled = PaymentLogRepository.hasNotificationAccess(context)
            matchingCredit = result?.amountRupees?.takeIf { notificationAccessEnabled }
                ?.let { PaymentLogRepository.matchingCredit(context, it) }
            delay(1500)
        }
    }

    val preview by produceState<ImageBitmap?>(initialValue = null, imageUri) {
        value = withContext(Dispatchers.IO) {
            imageUri?.let { uri -> runCatching {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull() }
        }
    }
    val isSpeaking = ttsStatus is TtsStatus.Speaking && ttsStatus.utteranceId == TtsManager.UTTERANCE_SCREENSHOT
    val palette = when (result?.riskLevel) {
        RiskLevel.SAFE -> Triple(AppTheme.safetyColors.safeContainer, AppTheme.safetyColors.onSafeContainer, AppTheme.safetyColors.safe)
        RiskLevel.CAUTION -> Triple(AppTheme.safetyColors.warningContainer, AppTheme.safetyColors.onWarningContainer, AppTheme.safetyColors.warningBorder)
        RiskLevel.HIGH_RISK -> Triple(AppTheme.safetyColors.dangerContainer, AppTheme.safetyColors.onDangerContainer, AppTheme.safetyColors.danger)
        null -> Triple(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.primary)
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(painterResource(R.drawable.ic_arrow_back), strings.backButton, tint = MaterialTheme.colorScheme.onBackground)
            }
            Column(Modifier.weight(1f)) {
                Text(copy.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text(copy.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LanguageSwitcherBar(selectedLanguage, onLanguageSelected)
        TtsStatusBanner(ttsStatus, strings, onInstallVoice)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f).heightIn(min = 54.dp)) {
                Text(copy.pickImage)
            }
            OutlinedButton(onClick = {
                runCatching {
                    val directory = File(context.cacheDir, "payment-captures").apply { mkdirs() }
                    val file = File.createTempFile("payment_", ".jpg", directory)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }.onSuccess { uri -> pendingCameraUri = uri; camera.launch(uri) }
                    .onFailure { notice = ScreenshotNotice.CAMERA_ERROR }
            }, modifier = Modifier.weight(1f).heightIn(min = 54.dp)) { Text(copy.takePhoto) }
        }

        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (preview != null) Image(preview!!, contentDescription = copy.title, modifier = Modifier.fillMaxWidth().heightIn(max = 250.dp))
                else Text(copy.noImage, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(18.dp))
                if (loading) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text(copy.analyzing)
                }
            }
        }

        Surface(shape = RoundedCornerShape(12.dp), color = AppTheme.safetyColors.warningContainer, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(copy.disclaimer, color = AppTheme.safetyColors.onWarningContainer, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                ListenToggleButton(
                    isSpeaking = isSpeaking,
                    listenLabel = strings.listenButton,
                    stopLabel = strings.stopButton,
                    onClick = { onSpeakText(copy.listenText) },
                    containerColor = AppTheme.safetyColors.warning,
                    contentColor = Color.White,
                )
            }
        }

        when (notice) {
            ScreenshotNotice.UNREADABLE -> NoticeCard(copy.unreadableTitle, copy.unreadableBody)
            ScreenshotNotice.CAMERA_ERROR -> NoticeCard(copy.captureFailed, "")
            ScreenshotNotice.OCR_ERROR -> NoticeCard(copy.modelError, "")
            ScreenshotNotice.NONE -> Unit
        }

        result?.let { checked ->
            Surface(shape = RoundedCornerShape(18.dp), color = palette.first, border = androidx.compose.foundation.BorderStroke(2.dp, palette.third), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(when (checked.riskLevel) {
                            RiskLevel.SAFE -> copy.riskSafe
                            RiskLevel.CAUTION -> copy.riskCaution
                            RiskLevel.HIGH_RISK -> copy.riskHigh
                        }, color = palette.second, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                    }
                    FieldLine(copy.amountLabel, checked.amountRupees?.let { "₹${String.format(java.util.Locale.ROOT, "%.2f", it)}" } ?: copy.notFound)
                    FieldLine(copy.statusLabel, statusLabel(checked.status, strings))
                    FieldLine(copy.referenceLabel, checked.referenceId ?: copy.notFound)
                    FieldLine(copy.dateLabel, checked.timestamp ?: copy.notFound)
                    HorizontalDivider(color = palette.third.copy(alpha = 0.4f))
                    Text(when (checked.riskLevel) {
                        RiskLevel.SAFE -> copy.completedExplanation
                        RiskLevel.CAUTION -> copy.cautionExplanation
                        RiskLevel.HIGH_RISK -> copy.highRiskExplanation
                    }, color = palette.second, style = MaterialTheme.typography.bodyLarge)
                    if (checked.reasons.any { it.name == "INCOMPLETE_STATUS" }) Text(copy.pendingWarning, color = palette.second, fontWeight = FontWeight.Bold)
                    if (checked.timestamp == null) Text(copy.timestampMissing, color = palette.second)
                    OutlinedButton(onClick = { showExtractedText = !showExtractedText }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (showExtractedText) copy.hideText else copy.viewText)
                    }
                    if (showExtractedText) Text(checked.extractedText.ifBlank { copy.notFound }, style = MaterialTheme.typography.bodyMedium)
                }
            }

            checked.amountRupees?.let { amount ->
                when {
                    !notificationAccessEnabled -> Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AppTheme.safetyColors.warningContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(copyPaymentsAccess(strings), Modifier.padding(14.dp), color = AppTheme.safetyColors.onWarningContainer)
                    }
                    matchingCredit != null -> Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AppTheme.safetyColors.safeContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val age = relativePaymentAge(matchingCredit!!.timestampMillis, strings)
                        Text(
                            strings.payments.matchFound.format(String.format(java.util.Locale.ROOT, "%.2f", amount), age),
                            Modifier.padding(14.dp),
                            color = AppTheme.safetyColors.onSafeContainer,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    else -> {
                        val warning = strings.payments.matchMissing.format(String.format(java.util.Locale.ROOT, "%.2f", amount))
                        LaunchedEffect(checked.amountRupees, notificationAccessEnabled) {
                            delay(1800)
                            if (PaymentLogRepository.matchingCredit(context, checked.amountRupees) == null) {
                                onSpeakText(warning)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AppTheme.safetyColors.dangerContainer,
                            border = androidx.compose.foundation.BorderStroke(2.dp, AppTheme.safetyColors.danger),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(warning, Modifier.padding(14.dp), color = AppTheme.safetyColors.onDangerContainer, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.heightIn(min = 2.dp))
    }
}

private fun copyPaymentsAccess(strings: LocalizedStrings): String = strings.payments.accessUnavailable

private fun relativePaymentAge(timestamp: Long, strings: LocalizedStrings): String {
    val minutes = ((System.currentTimeMillis() - timestamp).coerceAtLeast(0L) / 60_000L)
    return when {
        minutes == 0L -> strings.payments.justNow
        minutes < 60L -> strings.payments.minutesAgo.format(minutes)
        else -> strings.payments.hoursAgo.format(minutes / 60L)
    }
}

@Composable
private fun FieldLine(label: String, value: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun NoticeCard(title: String, body: String) {
    Surface(shape = RoundedCornerShape(14.dp), color = AppTheme.safetyColors.warningContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = AppTheme.safetyColors.onWarningContainer)
            if (body.isNotBlank()) Text(body, color = AppTheme.safetyColors.onWarningContainer)
        }
    }
}

private fun statusLabel(status: PaymentScreenshotStatus, strings: LocalizedStrings): String = when (status) {
    PaymentScreenshotStatus.COMPLETED -> strings.screenshot.completedStatus
    PaymentScreenshotStatus.PENDING -> strings.screenshot.pendingStatus
    PaymentScreenshotStatus.PROCESSING -> strings.screenshot.processingStatus
    PaymentScreenshotStatus.FAILED -> strings.screenshot.failedStatus
    PaymentScreenshotStatus.INITIATED -> strings.screenshot.initiatedStatus
    PaymentScreenshotStatus.WAITING -> strings.screenshot.waitingStatus
    PaymentScreenshotStatus.UNKNOWN -> strings.screenshot.unknownStatus
}
