package com.example.upidefender.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.upidefender.R
import com.example.upidefender.i18n.Language
import com.example.upidefender.i18n.LocalizedStrings
import com.example.upidefender.tts.TtsManager
import com.example.upidefender.tts.TtsStatus
import com.example.upidefender.ui.components.LanguageSwitcherBar
import com.example.upidefender.ui.components.ListenToggleButton
import com.example.upidefender.ui.components.TtsStatusBanner
import com.example.upidefender.ui.theme.AppTheme

@Composable
fun PlaceholderScreen(
    destination: AppDestination,
    selectedLanguage: Language,
    strings: LocalizedStrings,
    ttsStatus: TtsStatus,
    onLanguageSelected: (Language) -> Unit,
    onBack: () -> Unit,
    onSpeakText: (String) -> Unit,
    onInstallVoice: () -> Unit,
    onOpenReportFraud: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safetyColors = AppTheme.safetyColors
    val placeholder = when (destination) {
        AppDestination.SCAN_QR -> strings.qrPlaceholder
        AppDestination.CHECK_SCREENSHOT -> strings.screenshotPlaceholder
        AppDestination.RECENT_PAYMENTS -> strings.paymentsPlaceholder
        AppDestination.HOME -> strings.qrPlaceholder
    }
    val iconRes = when (destination) {
        AppDestination.SCAN_QR -> R.drawable.ic_qr_scan
        AppDestination.CHECK_SCREENSHOT -> R.drawable.ic_screenshot_check
        AppDestination.RECENT_PAYMENTS -> R.drawable.ic_payments_history
        AppDestination.HOME -> R.drawable.ic_shield_warning
    }
    val accentColor = when (destination) {
        AppDestination.SCAN_QR -> MaterialTheme.colorScheme.primary
        AppDestination.CHECK_SCREENSHOT -> safetyColors.teal
        AppDestination.RECENT_PAYMENTS -> safetyColors.safe
        AppDestination.HOME -> MaterialTheme.colorScheme.primary
    }
    val containerColor = when (destination) {
        AppDestination.SCAN_QR -> MaterialTheme.colorScheme.primaryContainer
        AppDestination.CHECK_SCREENSHOT -> safetyColors.tealContainer
        AppDestination.RECENT_PAYMENTS -> safetyColors.safeContainer
        AppDestination.HOME -> MaterialTheme.colorScheme.primaryContainer
    }
    val onContainerColor = when (destination) {
        AppDestination.SCAN_QR -> MaterialTheme.colorScheme.onPrimaryContainer
        AppDestination.CHECK_SCREENSHOT -> safetyColors.onTealContainer
        AppDestination.RECENT_PAYMENTS -> safetyColors.onSafeContainer
        AppDestination.HOME -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    val isSpeaking = ttsStatus is TtsStatus.Speaking &&
        ttsStatus.utteranceId == TtsManager.UTTERANCE_PLACEHOLDER
    val spokenText = buildString {
        append(placeholder.title)
        append(". ")
        append(placeholder.summary)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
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
            Text(
                text = placeholder.subtitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            ListenToggleButton(
                isSpeaking = isSpeaking,
                listenLabel = strings.listenButton,
                stopLabel = strings.stopButton,
                onClick = { onSpeakText(spokenText) },
                containerColor = accentColor,
                contentColor = Color.White,
            )
        }

        LanguageSwitcherBar(
            selectedLanguage = selectedLanguage,
            onLanguageSelected = onLanguageSelected,
        )

        TtsStatusBanner(
            ttsStatus = ttsStatus,
            strings = strings,
            onInstallVoice = onInstallVoice,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(containerColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = onContainerColor,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = containerColor,
                        ) {
                            Text(
                                text = placeholder.statusBadge,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = onContainerColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Text(
                            text = placeholder.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Text(
                    text = placeholder.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = placeholder.plannedHeading,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                placeholder.plannedPoints.forEach { point ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check_circle),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp),
                        )
                        Text(
                            text = point,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text(
                text = strings.backToHomeButton,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }

        OutlinedButton(
            onClick = onOpenReportFraud,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, safetyColors.danger),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = safetyColors.danger),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_call),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = strings.reportFraudButton,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}
