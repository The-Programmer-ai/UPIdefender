package com.example.upidefender.ui.screens

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.upidefender.R
import com.example.upidefender.i18n.Language
import com.example.upidefender.i18n.LocalizedStrings
import com.example.upidefender.payments.PaymentCredit
import com.example.upidefender.payments.PaymentLogRepository
import com.example.upidefender.tts.TtsManager
import com.example.upidefender.tts.TtsStatus
import com.example.upidefender.ui.components.LanguageSwitcherBar
import com.example.upidefender.ui.components.ListenToggleButton
import com.example.upidefender.ui.components.TtsStatusBanner
import com.example.upidefender.ui.theme.AppTheme
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun RecentPaymentsScreen(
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
    val copy = strings.payments
    var accessEnabled by remember { mutableStateOf(PaymentLogRepository.hasNotificationAccess(context)) }
    var credits by remember { mutableStateOf(PaymentLogRepository.recent(context)) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val isSpeaking = ttsStatus is TtsStatus.Speaking && ttsStatus.utteranceId == TtsManager.UTTERANCE_PAYMENTS

    LaunchedEffect(Unit) {
        while (true) {
            accessEnabled = PaymentLogRepository.hasNotificationAccess(context)
            credits = PaymentLogRepository.recent(context)
            now = System.currentTimeMillis()
            delay(1500)
        }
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

        if (!accessEnabled) {
            Surface(shape = RoundedCornerShape(18.dp), color = AppTheme.safetyColors.tealContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(copy.accessTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AppTheme.safetyColors.onTealContainer)
                    Text(copy.accessExplanation, style = MaterialTheme.typography.bodyLarge, color = AppTheme.safetyColors.onTealContainer)
                    Button(onClick = {
                        runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(copy.accessButton) }
                    Text(copy.restrictedSettingsTip, style = MaterialTheme.typography.bodyMedium, color = AppTheme.safetyColors.onTealContainer)
                }
            }
        } else {
            if (credits.isEmpty()) {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(copy.emptyTitle, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(copy.emptyBody, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedButton(onClick = { PaymentLogRepository.addDemoCredit(context); credits = PaymentLogRepository.recent(context) }, modifier = Modifier.fillMaxWidth()) {
                    Text(copy.demoButton)
                }
            } else {
                val latest = credits.first()
                ListenToggleButton(
                    isSpeaking = isSpeaking,
                    listenLabel = copy.readLatest,
                    stopLabel = strings.stopButton,
                    onClick = {
                        val amount = String.format(Locale.ROOT, "%.2f", latest.amountRupees)
                        onSpeakText("${copy.readLatest}. ₹$amount. ${latest.senderOrApp}. ${relativeTime(latest.timestampMillis, now, copy)}.")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                )
                OutlinedButton(onClick = { PaymentLogRepository.addDemoCredit(context); credits = PaymentLogRepository.recent(context) }, modifier = Modifier.fillMaxWidth()) {
                    Text(copy.demoButton)
                }
                credits.forEach { payment -> PaymentRow(payment, now, copy) }
            }
        }
        Spacer(Modifier.padding(bottom = 4.dp))
    }
}

@Composable
private fun PaymentRow(payment: PaymentCredit, now: Long, strings: com.example.upidefender.i18n.PaymentStrings) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (payment.isDemo) AppTheme.safetyColors.warningContainer else MaterialTheme.colorScheme.surface),
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("₹${String.format(Locale.ROOT, "%.2f", payment.amountRupees)}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                Text("${strings.appLabel}: ${payment.senderOrApp}", style = MaterialTheme.typography.bodyMedium)
                Text(relativeTime(payment.timestampMillis, now, strings), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (payment.isDemo) Text(strings.demoLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = AppTheme.safetyColors.onWarningContainer)
            }
        }
    }
}

private fun relativeTime(timestamp: Long, now: Long, strings: com.example.upidefender.i18n.PaymentStrings): String {
    val minutes = ((now - timestamp).coerceAtLeast(0L) / 60_000L)
    return when {
        minutes == 0L -> strings.justNow
        minutes < 60L -> strings.minutesAgo.format(minutes)
        else -> strings.hoursAgo.format(minutes / 60L)
    }
}
