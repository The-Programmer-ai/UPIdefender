package com.example.upidefender.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
fun HomeScreen(
    selectedLanguage: Language,
    strings: LocalizedStrings,
    ttsStatus: TtsStatus,
    onLanguageSelected: (Language) -> Unit,
    onOpenDestination: (AppDestination) -> Unit,
    onToggleSafetySpeech: () -> Unit,
    onInstallVoice: () -> Unit,
    onOpenReportFraud: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safetyColors = AppTheme.safetyColors
    val isSpeakingSafety = ttsStatus is TtsStatus.Speaking &&
        ttsStatus.utteranceId == TtsManager.UTTERANCE_SAFETY

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Brand header + quick 1930 emergency pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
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
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_shield_warning),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = strings.appTagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onOpenReportFraud,
                modifier = Modifier.heightIn(min = 44.dp),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = safetyColors.danger,
                    contentColor = Color.White,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_call),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = strings.reportFraudShort,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
        }

        // Top language switcher: English | हिन्दी | বাংলা
        LanguageSwitcherBar(
            selectedLanguage = selectedLanguage,
            onLanguageSelected = onLanguageSelected,
        )

        // Show voice missing / error status only when relevant (not when Ready/Speaking)
        TtsStatusBanner(
            ttsStatus = ttsStatus,
            strings = strings,
            onInstallVoice = onInstallVoice,
        )

        // 3 large shopkeeper action cards
        Text(
            text = strings.actionsSectionTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 2.dp),
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LargeActionCard(
                title = strings.scanQrTitle,
                subtitle = strings.scanQrSubtitle,
                iconRes = R.drawable.ic_qr_scan,
                accentColor = MaterialTheme.colorScheme.primary,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = { onOpenDestination(AppDestination.SCAN_QR) },
            )
            LargeActionCard(
                title = strings.checkScreenshotTitle,
                subtitle = strings.checkScreenshotSubtitle,
                iconRes = R.drawable.ic_screenshot_check,
                accentColor = safetyColors.teal,
                iconContainerColor = safetyColors.tealContainer,
                iconTint = safetyColors.onTealContainer,
                onClick = { onOpenDestination(AppDestination.CHECK_SCREENSHOT) },
            )
            LargeActionCard(
                title = strings.recentPaymentsTitle,
                subtitle = strings.recentPaymentsSubtitle,
                iconRes = R.drawable.ic_payments_history,
                accentColor = safetyColors.safe,
                iconContainerColor = safetyColors.safeContainer,
                iconTint = safetyColors.onSafeContainer,
                onClick = { onOpenDestination(AppDestination.RECENT_PAYMENTS) },
            )
        }

        // Scam warning + 3 golden rules checklist + Listen (TTS) button
        SafetyGuideCard(
            strings = strings,
            isSpeaking = isSpeakingSafety,
            onToggleSpeech = onToggleSafetySpeech,
        )

        // Full-width Report Fraud (1930) button
        Button(
            onClick = onOpenReportFraud,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = safetyColors.danger,
                contentColor = Color.White,
            ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_shield_warning),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = strings.reportFraudButton,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }

        Text(
            text = strings.previewModeNote,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun LargeActionCard(
    title: String,
    subtitle: String,
    iconRes: Int,
    accentColor: Color,
    iconContainerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(32.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun SafetyGuideCard(
    strings: LocalizedStrings,
    isSpeaking: Boolean,
    onToggleSpeech: () -> Unit,
) {
    val safetyColors = AppTheme.safetyColors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = safetyColors.warningContainer,
        border = BorderStroke(1.5.dp, safetyColors.warningBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_shield_warning),
                        contentDescription = null,
                        tint = safetyColors.onWarningContainer,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = strings.warningTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = safetyColors.onWarningContainer,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                ListenToggleButton(
                    isSpeaking = isSpeaking,
                    listenLabel = strings.listenButton,
                    stopLabel = strings.stopButton,
                    onClick = onToggleSpeech,
                    containerColor = safetyColors.warning,
                    contentColor = Color.White,
                )
            }

            Text(
                text = strings.warningBody,
                style = MaterialTheme.typography.bodyLarge,
                color = safetyColors.onWarningContainer,
            )

            HorizontalDivider(color = safetyColors.warningBorder.copy(alpha = 0.5f))

            Text(
                text = strings.safeChecklistTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = safetyColors.onWarningContainer,
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ChecklistRow(
                    text = strings.checklistCheckOwnApp,
                    textColor = safetyColors.onWarningContainer,
                    iconTint = safetyColors.safe,
                )
                ChecklistRow(
                    text = strings.checklistNeverEnterPin,
                    textColor = safetyColors.onWarningContainer,
                    iconTint = safetyColors.safe,
                )
                ChecklistRow(
                    text = strings.checklistCall1930,
                    textColor = safetyColors.onWarningContainer,
                    iconTint = safetyColors.danger,
                )
            }

            Text(
                text = strings.ttsHintTapListen,
                style = MaterialTheme.typography.labelMedium,
                color = safetyColors.onWarningContainer.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
private fun ChecklistRow(
    text: String,
    textColor: Color,
    iconTint: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check_circle),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = textColor,
        )
    }
}
