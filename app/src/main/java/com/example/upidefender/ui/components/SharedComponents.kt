package com.example.upidefender.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.upidefender.R
import com.example.upidefender.i18n.Language
import com.example.upidefender.i18n.LocalizedStrings
import com.example.upidefender.tts.TtsStatus
import com.example.upidefender.ui.theme.AppTheme

@Composable
fun LanguageSwitcherBar(
    selectedLanguage: Language,
    onLanguageSelected: (Language) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Language.entries.forEach { language ->
                val isSelected = language == selectedLanguage
                val containerColor = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.Transparent
                }
                val contentColor = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(containerColor)
                        .semantics { selected = isSelected }
                        .clickable(role = Role.Tab) { onLanguageSelected(language) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = language.displayName,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun ListenToggleButton(
    isSpeaking: Boolean,
    listenLabel: String,
    stopLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    val activeColor = if (isSpeaking) AppTheme.safetyColors.danger else containerColor
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(2.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = activeColor,
            contentColor = contentColor,
        ),
    ) {
        Icon(
            painter = painterResource(if (isSpeaking) R.drawable.ic_stop else R.drawable.ic_volume_up),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isSpeaking) stopLabel else listenLabel,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}

@Composable
fun TtsStatusBanner(
    ttsStatus: TtsStatus,
    strings: LocalizedStrings,
    onInstallVoice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safetyColors = AppTheme.safetyColors
    val message: String
    val showInstallAction: Boolean
    val containerColor: Color
    val contentColor: Color
    val borderColor: Color

    when (ttsStatus) {
        is TtsStatus.LanguageMissing -> {
            message = strings.ttsVoiceMissing.format(ttsStatus.language.displayName)
            showInstallAction = true
            containerColor = safetyColors.warningContainer
            contentColor = safetyColors.onWarningContainer
            borderColor = safetyColors.warningBorder
        }
        is TtsStatus.LanguageNotSupported -> {
            message = strings.ttsVoiceUnsupported.format(ttsStatus.language.displayName)
            showInstallAction = true
            containerColor = safetyColors.warningContainer
            contentColor = safetyColors.onWarningContainer
            borderColor = safetyColors.warningBorder
        }
        TtsStatus.EngineError -> {
            message = strings.ttsEngineError
            showInstallAction = false
            containerColor = safetyColors.dangerContainer
            contentColor = safetyColors.onDangerContainer
            borderColor = safetyColors.danger
        }
        TtsStatus.Initializing -> {
            message = strings.ttsInitializing
            showInstallAction = false
            containerColor = MaterialTheme.colorScheme.surfaceVariant
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            borderColor = MaterialTheme.colorScheme.outline
        }
        is TtsStatus.Ready, is TtsStatus.Speaking -> return
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_volume_up),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor,
                    modifier = Modifier.weight(1f),
                )
            }
            if (showInstallAction) {
                OutlinedButton(
                    onClick = onInstallVoice,
                    modifier = Modifier.heightIn(min = 42.dp),
                    shape = RoundedCornerShape(2.dp),
                    border = BorderStroke(1.dp, contentColor),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
                ) {
                    Text(
                        text = strings.ttsInstallVoiceButton,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

fun dial1930(context: Context, fallbackMessage: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930"))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_LONG).show()
    }
}

fun openCybercrimePortal(context: Context, fallbackMessage: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://cybercrime.gov.in"))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, fallbackMessage, Toast.LENGTH_LONG).show()
    }
}

@Composable
fun AboutSafetyLimitsDialog(
    strings: LocalizedStrings,
    isSpeaking: Boolean,
    onToggleSpeech: () -> Unit,
    onDismiss: () -> Unit,
) {
    val safetyColors = AppTheme.safetyColors
    val limits = strings.safetyLimits

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(4.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_shield_warning),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        },
        title = {
            Text(
                text = limits.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(2.dp),
                    color = safetyColors.safeContainer,
                    border = BorderStroke(1.dp, safetyColors.safe.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = limits.privacyBadge,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = safetyColors.onSafeContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }

                limits.points.forEach { point ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = point,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                ListenToggleButton(
                    isSpeaking = isSpeaking,
                    listenLabel = strings.listenButton,
                    stopLabel = strings.stopButton,
                    onClick = onToggleSpeech,
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = strings.closeButton,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        },
    )
}
