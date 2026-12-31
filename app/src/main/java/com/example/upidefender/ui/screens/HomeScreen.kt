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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.upidefender.R
import com.example.upidefender.i18n.Language
import com.example.upidefender.i18n.LocalizedStrings
import com.example.upidefender.tts.TtsManager
import com.example.upidefender.tts.TtsStatus
import com.example.upidefender.ui.components.AppLogoBadge
import com.example.upidefender.ui.components.LanguageSwitcherBar
import com.example.upidefender.ui.components.ListenToggleButton
import com.example.upidefender.ui.components.SoundboxToggleCard
import com.example.upidefender.ui.components.TtsStatusBanner
import com.example.upidefender.ui.components.dial1930
import com.example.upidefender.ui.components.openCybercrimePortal
import com.example.upidefender.ui.theme.AppTheme

@Composable
fun HomeScreen(
    selectedLanguage: Language,
    strings: LocalizedStrings,
    ttsStatus: TtsStatus,
    soundboxEnabled: Boolean,
    onSoundboxToggle: (Boolean) -> Unit,
    onLanguageSelected: (Language) -> Unit,
    onOpenDestination: (AppDestination) -> Unit,
    onToggleSafetySpeech: () -> Unit,
    onToggleEmergencySpeech: () -> Unit,
    onInstallVoice: () -> Unit,
    onOpenReportFraud: () -> Unit,
    onOpenSafetyLimits: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safetyColors = AppTheme.safetyColors
    val isSpeakingSafety = ttsStatus is TtsStatus.Speaking &&
        ttsStatus.utteranceId == TtsManager.UTTERANCE_SAFETY
    val isSpeakingEmergency = ttsStatus is TtsStatus.Speaking &&
        ttsStatus.utteranceId == TtsManager.UTTERANCE_EMERGENCY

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
                AppLogoBadge(contentDescription = strings.appName)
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

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = strings.settings.buttonDescription,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp),
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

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

        // Single Soundbox toggle: read incoming real credit payments aloud
        SoundboxToggleCard(
            checked = soundboxEnabled,
            onCheckedChange = onSoundboxToggle,
            strings = strings,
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

        // Interactive 3-step safe-action checklist + Listen (TTS) button
        SafetyGuideCard(
            strings = strings,
            isSpeaking = isSpeakingSafety,
            onToggleSpeech = onToggleSafetySpeech,
        )

        // Direct Emergency Fraud Reporting card (1-tap 1930 dialer + cybercrime.gov.in + Listen)
        EmergencyReportingCard(
            strings = strings,
            isSpeaking = isSpeakingEmergency,
            onToggleSpeech = onToggleEmergencySpeech,
            onOpenDetails = onOpenReportFraud,
        )

        // Privacy banner & About / Safety Limits button
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onOpenSafetyLimits),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_shield_warning),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.safetyLimits.buttonLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = strings.privacyFooterNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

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
    var checked0 by rememberSaveable { mutableStateOf(false) }
    var checked1 by rememberSaveable { mutableStateOf(false) }
    var checked2 by rememberSaveable { mutableStateOf(false) }
    val checkedStates = listOf(checked0, checked1, checked2)
    val allChecked = checked0 && checked1 && checked2

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = safetyColors.warningContainer,
        border = BorderStroke(1.5.dp, safetyColors.warningBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.safeChecklistTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = safetyColors.onWarningContainer,
                    )
                    Text(
                        text = strings.safeChecklistHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = safetyColors.onWarningContainer.copy(alpha = 0.85f),
                    )
                }
                if (checkedStates.any { it }) {
                    TextButton(
                        onClick = {
                            checked0 = false
                            checked1 = false
                            checked2 = false
                        },
                    ) {
                        Text(
                            text = strings.checklistResetButton,
                            style = MaterialTheme.typography.labelLarge,
                            color = safetyColors.warning,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                strings.safeChecklistItems.forEachIndexed { index, text ->
                    val isChecked = checkedStates.getOrElse(index) { false }
                    val onToggle = {
                        when (index) {
                            0 -> checked0 = !checked0
                            1 -> checked1 = !checked1
                            2 -> checked2 = !checked2
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Checkbox, onClick = onToggle),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isChecked) {
                            safetyColors.safeContainer
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isChecked) safetyColors.safe else safetyColors.warningBorder.copy(alpha = 0.6f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { onToggle() },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = safetyColors.safe,
                                    checkmarkColor = Color.White,
                                    uncheckedColor = safetyColors.warning,
                                ),
                            )
                            Text(
                                text = "${index + 1}. $text",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                ),
                                color = if (isChecked) safetyColors.onSafeContainer else safetyColors.onWarningContainer,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp),
                            )
                        }
                    }
                }
            }

            if (allChecked) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = safetyColors.safeContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check_circle),
                            contentDescription = null,
                            tint = safetyColors.safe,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = strings.checklistAllDone,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = safetyColors.onSafeContainer,
                        )
                    }
                }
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
private fun EmergencyReportingCard(
    strings: LocalizedStrings,
    isSpeaking: Boolean,
    onToggleSpeech: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    val context = LocalContext.current
    val safetyColors = AppTheme.safetyColors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = safetyColors.dangerContainer,
        border = BorderStroke(1.5.dp, safetyColors.danger),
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
                        painter = painterResource(R.drawable.ic_call),
                        contentDescription = null,
                        tint = safetyColors.danger,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = strings.emergencyCardTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = safetyColors.onDangerContainer,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                ListenToggleButton(
                    isSpeaking = isSpeaking,
                    listenLabel = strings.listenButton,
                    stopLabel = strings.stopButton,
                    onClick = onToggleSpeech,
                    containerColor = safetyColors.danger,
                    contentColor = Color.White,
                )
            }

            Text(
                text = strings.emergencyCardSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = safetyColors.onDangerContainer,
            )

            Button(
                onClick = { dial1930(context, strings.dialerUnavailableToast) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = safetyColors.danger,
                    contentColor = Color.White,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_call),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.call1930Button,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            OutlinedButton(
                onClick = { openCybercrimePortal(context, strings.browserUnavailableToast) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, safetyColors.danger),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = safetyColors.onDangerContainer,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_open_in_new),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.openCybercrimeButton,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }

            Text(
                text = strings.reportFraudButton,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = safetyColors.onDangerContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onOpenDetails)
                    .padding(vertical = 4.dp),
            )
        }
    }
}
