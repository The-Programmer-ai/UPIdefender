package com.example.upidefender.analyzer

enum class PaymentScreenshotStatus {
    COMPLETED,
    PENDING,
    PROCESSING,
    FAILED,
    INITIATED,
    WAITING,
    UNKNOWN,
}

data class ScreenshotValidationResult(
    val amountRupees: Double?,
    val status: PaymentScreenshotStatus,
    val referenceId: String?,
    val timestamp: String?,
    val riskLevel: RiskLevel,
    val reasons: List<ScreenshotReason>,
    val extractedText: String,
) {
    val hasReadableContent: Boolean get() = extractedText.isNotBlank()
}

enum class ScreenshotReason {
    INCOMPLETE_STATUS,
    MISSING_REFERENCE,
    MISSING_TIMESTAMP,
}

/** Checks visible receipt structure only. It cannot establish that money reached an account. */
object ScreenshotValidator {
    private val amountRegex = Regex(
        "(?i)(?:₹|rs\\.?|inr)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)|([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s*(?:₹|rs\\.?|inr)",
    )
    private val referenceRegex = Regex("(?i)\\b(?:UTR|UPI\\s*REF(?:ERENCE)?|TRANSACTION\\s*ID|TXN\\s*ID|REF(?:ERENCE)?\\s*(?:NO|ID)?)\\b\\s*[:#-]?\\s*([A-Z0-9]{8,24})")
    private val standaloneReferenceRegex = Regex("\\b[0-9]{12}\\b")
    private val timestampRegex = Regex(
        "(?i)\\b(?:[0-3]?\\d[/-][01]?\\d[/-](?:20)?\\d{2}|(?:jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*\\s+[0-3]?\\d,?\\s+20\\d{2})(?:\\s+(?:at\\s+)?[0-2]?\\d:[0-5]\\d(?:\\s*(?:am|pm))?)?\\b|\\b[0-2]?\\d:[0-5]\\d\\s*(?:am|pm)\\b",
    )
    private val failedRegex = Regex("(?i)\\b(?:failed|declined|cancelled|canceled)\\b")
    private val pendingRegex = Regex("(?i)\\bpending\\b")
    private val processingRegex = Regex("(?i)\\bprocessing\\b")
    private val initiatedRegex = Regex("(?i)\\binitiated\\b")
    private val waitingRegex = Regex("(?i)\\bwaiting\\b")
    private val completedRegex = Regex("(?i)\\b(?:paid|successful|completed|received)\\b")

    fun validate(text: String): ScreenshotValidationResult {
        val normalized = text.replace('\u00a0', ' ').trim()
        val amount = amountRegex.find(normalized)?.let { match ->
            (match.groups[1]?.value ?: match.groups[2]?.value)
                ?.replace(",", "")
                ?.toDoubleOrNull()
                ?.takeIf { it > 0.0 }
        }
        val reference = referenceRegex.find(normalized)?.groupValues?.getOrNull(1)
            ?.takeIf { it.length == 12 && it.all(Char::isDigit) }
            ?: standaloneReferenceRegex.find(normalized)?.value
        val status = when {
            failedRegex.containsMatchIn(normalized) -> PaymentScreenshotStatus.FAILED
            pendingRegex.containsMatchIn(normalized) -> PaymentScreenshotStatus.PENDING
            processingRegex.containsMatchIn(normalized) -> PaymentScreenshotStatus.PROCESSING
            initiatedRegex.containsMatchIn(normalized) -> PaymentScreenshotStatus.INITIATED
            waitingRegex.containsMatchIn(normalized) -> PaymentScreenshotStatus.WAITING
            completedRegex.containsMatchIn(normalized) -> PaymentScreenshotStatus.COMPLETED
            else -> PaymentScreenshotStatus.UNKNOWN
        }
        val timestamp = timestampRegex.find(normalized)?.value
        val reasons = buildList {
            if (status in setOf(
                    PaymentScreenshotStatus.PENDING,
                    PaymentScreenshotStatus.PROCESSING,
                    PaymentScreenshotStatus.FAILED,
                    PaymentScreenshotStatus.INITIATED,
                    PaymentScreenshotStatus.WAITING,
                )
            ) add(ScreenshotReason.INCOMPLETE_STATUS)
            if (reference == null) add(ScreenshotReason.MISSING_REFERENCE)
            if (timestamp == null) add(ScreenshotReason.MISSING_TIMESTAMP)
        }
        val risk = when {
            status in setOf(PaymentScreenshotStatus.PENDING, PaymentScreenshotStatus.PROCESSING, PaymentScreenshotStatus.FAILED) -> RiskLevel.HIGH_RISK
            status in setOf(PaymentScreenshotStatus.INITIATED, PaymentScreenshotStatus.WAITING) -> RiskLevel.HIGH_RISK
            reference == null || timestamp == null || status != PaymentScreenshotStatus.COMPLETED -> RiskLevel.CAUTION
            else -> RiskLevel.SAFE
        }
        return ScreenshotValidationResult(
            amountRupees = amount,
            status = status,
            referenceId = reference,
            timestamp = timestamp,
            riskLevel = risk,
            reasons = reasons,
            extractedText = normalized,
        )
    }
}
