package com.example.upidefender.analyzer

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale

enum class RiskLevel {
    SAFE,
    CAUTION,
    HIGH_RISK,
}

enum class DetectedType {
    UPI_PAY,
    UPI_COLLECT,
    UPI_MANDATE,
    URL,
    MESSAGE,
    UNKNOWN,
}

enum class ExtractedFieldKey {
    PAYEE_NAME,
    UPI_ID,
    AMOUNT,
    TRANSACTION_NOTE,
    URL_HOST,
    LINK_FOUND,
}

data class ExtractedField(
    val key: ExtractedFieldKey,
    val value: String,
)

enum class ReasonKey {
    // UPI
    UPI_COLLECT_REQUEST,
    UPI_MANDATE_REQUEST,
    UPI_STANDARD_PAY_QR,
    UPI_HIGH_AMOUNT,
    UPI_AMOUNT_INVALID_OR_ZERO,
    UPI_MISSING_PAYEE_NAME,
    UPI_MISSING_OR_BAD_VPA,
    UPI_NOTE_SUSPICIOUS,
    UPI_DUPLICATE_OR_MISMATCHED_PARAMS,
    UPI_CONTAINS_REDIRECT_URL,

    // URL
    URL_NOT_HTTPS,
    URL_SHORTENER,
    URL_APK_DOWNLOAD,
    URL_IP_ADDRESS,
    URL_LOOKALIKE_PHISHING_DOMAIN,
    URL_RISKY_TLD,
    URL_SUSPICIOUS_SUBDOMAIN_OR_PUNYCODE,
    URL_HTTPS_GENERIC,

    // Message
    MSG_URGENCY,
    MSG_SENSITIVE_DATA_REQUEST,
    MSG_REMOTE_ACCESS_APP,
    MSG_FAKE_REWARD_OR_REFUND,
    MSG_FAKE_KYC_OR_BANK_IMPERSONATION,
    MSG_CONTAINS_SUSPICIOUS_LINK,
    MSG_CONTAINS_LINK,
    MSG_NO_RED_FLAGS,
}

enum class NextStepKey {
    SAFE_UPI_VERIFY_PAYEE,
    SAFE_LINK_CHECK_DOMAIN,
    SAFE_MSG_STAY_ALERT,
    CAUTION_VERIFY_BEFORE_ACTING,
    HIGH_RISK_UPI_NEVER_PIN,
    HIGH_RISK_LINK_DO_NOT_OPEN,
    HIGH_RISK_MSG_IGNORE_BLOCK_1930,
    EMPTY_INPUT,
}

data class AnalysisResult(
    val riskLevel: RiskLevel,
    val detectedType: DetectedType,
    val extractedFields: List<ExtractedField>,
    val reasons: List<ReasonKey>,
    val nextStepKey: NextStepKey,
)

/**
 * Pure Kotlin, offline, deterministic scam analyzer for UPI QR payloads,
 * suspicious links, and SMS / WhatsApp messages.
 *
 * Returns enum keys only — callers map every key via `AppStrings.of(language)`
 * so zero user-facing English strings leak into the UI.
 */
object ScamAnalyzer {

    private const val HIGH_AMOUNT_THRESHOLD = 10_000.0
    private const val EXTREME_AMOUNT_THRESHOLD = 50_000.0

    private val upiUriRegex = Regex("""upi://[a-zA-Z0-9._-]+(?:\?[^\s"'<>]+)?""", RegexOption.IGNORE_CASE)
    private val httpUrlRegex = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE)
    private val bareUrlRegex = Regex(
        """(?<![@\w/.-])((?:[a-zA-Z0-9-]+\.)+(?:com|in|co\.in|net|org|xyz|top|click|loan|buzz|info|support|tk|ml|ga|cf|gq|zip|rest|icu|ly|co|me|app|shop|site|online|vip|live|apk)(?:/[^\s"'<>]*)?)""",
        RegexOption.IGNORE_CASE,
    )
    private val vpaRegex = Regex("""^[a-zA-Z0-9._-]{2,256}@[a-zA-Z]{2,64}$""")
    private val ipv4Regex = Regex("""^\d{1,3}(?:\.\d{1,3}){3}$""")

    private val shortenerDomains = setOf(
        "bit.ly", "tinyurl.com", "t.co", "cutt.ly", "rb.gy", "is.gd",
        "goo.gl", "shorturl.at", "tiny.cc", "ow.ly", "s.id", "lnkd.in",
        "rebrand.ly", "shorte.st", "bitly.com", "v.gd", "clk.sh", "t.ly",
    )

    private val riskyTlds = setOf(
        "xyz", "top", "click", "loan", "buzz", "support", "tk", "ml",
        "ga", "cf", "gq", "zip", "rest", "icu", "vip", "cfd", "sbs",
    )

    // Exact official domains we do NOT flag as lookalike phishing hosts.
    private val officialDomains = setOf(
        "sbi.co.in", "onlinesbi.sbi", "paytm.com", "phonepe.com",
        "hdfcbank.com", "icicibank.com", "axisbank.com", "kotak.com",
        "pnbindia.in", "bankofbaroda.in", "canarabank.com", "unionbankofindia.co.in",
        "npci.org.in", "bhimupi.org.in", "cybercrime.gov.in", "rbi.org.in",
        "pay.google.com", "support.google.com", "amazon.in", "flipkart.com",
        "uidai.gov.in", "incometax.gov.in", "airtel.in", "jio.com",
    )

    private val brandTokens = listOf(
        "sbi", "hdfc", "icici", "axis", "kotak", "pnb", "bob", "canara",
        "paytm", "phonepe", "gpay", "googlepay", "bhim", "upi", "npci",
        "amazonpay", "mobikwik", "freecharge", "cred", "yono", "kyc",
        "electricity", "bescom", "msedcl", "cesc", "indane", "bharatpe",
        "razorpay", "indiapost", "epfo", "incometax", "challan", "fastag",
    )

    private val lureDomainTokens = listOf(
        "update", "verify", "reward", "refund", "cashback", "support",
        "helpdesk", "care", "kyc", "block", "suspend", "secure", "login",
        "bonus", "prize", "lottery", "claim", "unlock", "rekyc", "pan",
        "reactivate", "alert", "customs", "parcel", "complaint",
        "free", "offer", "gift", "official", "customer",
    )

    private val upiNoteSuspiciousRegex = Regex(
        """\b(refund|cashback|reward|prize|lottery|kyc|receive|pin|otp|verify|blocked|helpdesk|support|claim|bonus|collect|win|won|gift)\b|रिफंड|कैशबैक|इनाम|लॉटरी|পিন|রিফান্ড|ক্যাশব্যাক|পুরস্কার|লটারি""",
        RegexOption.IGNORE_CASE,
    )

    private val urgencyRegex = Regex(
        """\b(account\s+blocked|blocked\s+today|will\s+be\s+blocked|suspended|deactivated|within\s+\d+\s*(?:hour|hr|hrs|minute|min|mins)|last\s+warning|urgent|immediately|action\s+required|expire[sd]?\s+today|disconnect(?:ed)?\s+tonight|freeze|frozen|deadline)\b|तुरंत|आज\s*ही\s*बंद|ब्लॉक\s*हो\s*जाएगा|बंद\s*कर\s*दिया|अंतिम\s*चेतावनी|এখনই|আজই\s*বন্ধ|ব্লক\s*হয়ে\s*যাবে|অবিলম্বে|জরুরি|শেষ\s*সতর্কতা""",
        RegexOption.IGNORE_CASE,
    )

    private val sensitiveDataRegex = Regex(
        """\b(otp|one[\s-]?time\s+password|upi\s*pin|mpin|atm\s*pin|cvv|card\s+number|net[\s-]?banking\s+password|passcode|enter\s+(?:your\s+)?pin|share\s+(?:your\s+)?otp|pin\s+to\s+receive|pin\s+for\s+refund|6[\s-]?digit\s+code|4[\s-]?digit\s+pin)\b|ओटीपी|यूपीआई\s*पिन|एटीएम\s*पिन|पिन\s*डालें|पिन\s*बताएं|ওটিপি|পিন\s*দিন|পিন\s*বলুন|ইউপিআই\s*পিন""",
        RegexOption.IGNORE_CASE,
    )

    private val remoteAccessRegex = Regex(
        """\b(anydesk|teamviewer|quicksupport|rustdesk|airdroid|screen\s*share|share\s*(?:your\s*)?screen|remote\s*(?:access|control|app)|install\s+apk|download\s+apk|apk\s+file)\b|स्क्रीन\s*शेयर|एनीडेस्क|স্ক্রিন\s*শেয়ার|এনিডেস্ক""",
        RegexOption.IGNORE_CASE,
    )

    private val rewardRefundRegex = Regex(
        """\b(refund|cashback|lottery|jackpot|lucky\s*draw|prize|you\s+(?:have\s+)?won|congratulations|reward\s+points|claim\s+(?:your|now|rs|₹)|bonus|gift\s+voucher|kbc|crorepati|extra\s+money|double\s+money|part[\s-]?time\s+job|earn\s+daily)\b|रिफंड|कैशबैक|लॉटरी|इनाम|जीत(?:े|ा)\s*हैं|बधाई\s*हो|रिवॉर्ड|রিফান্ড|ক্যাশব্যাক|লটারি|পুরস্কার|জিতেছেন|অভিনন্দন""",
        RegexOption.IGNORE_CASE,
    )

    private val kycImpersonationRegex = Regex(
        """\b(kyc|re[\s-]?kyc|pan\s*(?:card\s*)?update|aadhaar\s*update|sim\s*(?:card\s*)?block|electricity\s*bill|power\s*cut|customs\s*fee|parcel\s*held|courier\s*seized|digital\s*arrest|police\s*case|income\s*tax\s*refund|challan\s*pending|sbi\s*reward|hdfc\s*reward)\b|केवाईसी|बिजली\s*बिल|पैन\s*कार्ड|सिम\s*बंद|কেওয়াইসি|বিদ্যুৎ\s*বিল|প্যান\s*কার্ড|সিম\s*বন্ধ""",
        RegexOption.IGNORE_CASE,
    )

    fun analyze(rawInput: String): AnalysisResult {
        val input = rawInput.trim()
        if (input.isEmpty()) {
            return AnalysisResult(
                riskLevel = RiskLevel.CAUTION,
                detectedType = DetectedType.UNKNOWN,
                extractedFields = emptyList(),
                reasons = emptyList(),
                nextStepKey = NextStepKey.EMPTY_INPUT,
            )
        }

        // 1. Direct UPI QR payload / link
        if (input.startsWith("upi://", ignoreCase = true) && !input.contains('\n') && !input.contains(' ')) {
            return analyzeUpi(input)
        }

        // 2. Direct single URL (with or without http/https scheme)
        if (!input.contains(' ') && !input.contains('\n')) {
            val normalizedUrl = normalizeStandaloneUrl(input)
            if (normalizedUrl != null) {
                return analyzeUrl(normalizedUrl)
            }
        }

        // 3. Free-form SMS / WhatsApp message (may contain UPI strings or URLs inside)
        return analyzeMessage(input)
    }

    private fun analyzeUpi(upiString: String): AnalysisResult {
        val reasons = linkedSetOf<ReasonKey>()
        val fields = mutableListOf<ExtractedField>()
        var risk = RiskLevel.SAFE

        val withoutScheme = upiString.substringAfter("://", "")
        val action = withoutScheme.substringBefore('?').trim().lowercase(Locale.ROOT)
        val rawQuery = withoutScheme.substringAfter('?', "")

        val paramMap = linkedMapOf<String, MutableList<String>>()
        if (rawQuery.isNotEmpty()) {
            rawQuery.split('&').forEach { pair ->
                if (pair.isBlank()) return@forEach
                val rawKey = pair.substringBefore('=').lowercase(Locale.ROOT)
                val rawValue = if (pair.contains('=')) pair.substringAfter('=') else ""
                val decodedValue = safeDecode(rawValue).trim()
                paramMap.getOrPut(rawKey) { mutableListOf() }.add(decodedValue)
            }
        }

        // Check duplicate/conflicting critical parameters
        val criticalKeys = listOf("pa", "pn", "am", "tr", "mc", "mode")
        val hasMismatch = criticalKeys.any { key ->
            val values = paramMap[key].orEmpty().distinct()
            values.size > 1
        }
        if (hasMismatch) {
            reasons.add(ReasonKey.UPI_DUPLICATE_OR_MISMATCHED_PARAMS)
            risk = maxRisk(risk, RiskLevel.HIGH_RISK)
        }

        val pa = paramMap["pa"]?.firstOrNull().orEmpty()
        val pn = paramMap["pn"]?.firstOrNull().orEmpty()
        val am = paramMap["am"]?.firstOrNull().orEmpty()
        val tn = paramMap["tn"]?.firstOrNull().orEmpty()
        val mode = paramMap["mode"]?.firstOrNull().orEmpty()
        val embeddedUrl = paramMap["url"]?.firstOrNull().orEmpty()

        val hasMandateIndicators = action == "mandate" ||
            mode == "04" ||
            paramMap.containsKey("amrule") ||
            paramMap.containsKey("recur") ||
            paramMap.containsKey("validitystart") ||
            paramMap.containsKey("validityend") ||
            paramMap.containsKey("block") ||
            upiString.contains("mandate", ignoreCase = true) ||
            upiString.contains("autopay", ignoreCase = true)

        val detectedType = when {
            hasMandateIndicators -> DetectedType.UPI_MANDATE
            action == "collect" -> DetectedType.UPI_COLLECT
            else -> DetectedType.UPI_PAY
        }

        if (pn.isNotBlank()) fields.add(ExtractedField(ExtractedFieldKey.PAYEE_NAME, pn))
        if (pa.isNotBlank()) fields.add(ExtractedField(ExtractedFieldKey.UPI_ID, pa))
        if (am.isNotBlank()) fields.add(ExtractedField(ExtractedFieldKey.AMOUNT, am))
        if (tn.isNotBlank()) fields.add(ExtractedField(ExtractedFieldKey.TRANSACTION_NOTE, tn))

        when (detectedType) {
            DetectedType.UPI_MANDATE -> {
                reasons.add(ReasonKey.UPI_MANDATE_REQUEST)
                reasons.add(ReasonKey.UPI_COLLECT_REQUEST)
                risk = RiskLevel.HIGH_RISK
            }
            DetectedType.UPI_COLLECT -> {
                reasons.add(ReasonKey.UPI_COLLECT_REQUEST)
                risk = RiskLevel.HIGH_RISK
            }
            else -> {
                reasons.add(ReasonKey.UPI_STANDARD_PAY_QR)
            }
        }

        if (pa.isBlank() || !vpaRegex.matches(pa)) {
            reasons.add(ReasonKey.UPI_MISSING_OR_BAD_VPA)
            risk = maxRisk(risk, RiskLevel.CAUTION)
        }

        if (pn.isBlank()) {
            reasons.add(ReasonKey.UPI_MISSING_PAYEE_NAME)
            risk = maxRisk(risk, RiskLevel.CAUTION)
        }

        if (am.isNotBlank()) {
            val cleanedAmount = am.replace(",", "")
            val amountValue = cleanedAmount.toDoubleOrNull()
            when {
                amountValue == null || amountValue <= 0.0 -> {
                    reasons.add(ReasonKey.UPI_AMOUNT_INVALID_OR_ZERO)
                    risk = maxRisk(risk, RiskLevel.CAUTION)
                }
                amountValue >= EXTREME_AMOUNT_THRESHOLD -> {
                    reasons.add(ReasonKey.UPI_HIGH_AMOUNT)
                    risk = maxRisk(risk, RiskLevel.HIGH_RISK)
                }
                amountValue >= HIGH_AMOUNT_THRESHOLD -> {
                    reasons.add(ReasonKey.UPI_HIGH_AMOUNT)
                    risk = maxRisk(risk, RiskLevel.CAUTION)
                }
            }
        }

        if (tn.isNotBlank() && upiNoteSuspiciousRegex.containsMatchIn(tn)) {
            reasons.add(ReasonKey.UPI_NOTE_SUSPICIOUS)
            risk = maxRisk(risk, RiskLevel.CAUTION)
        }

        if (embeddedUrl.isNotBlank()) {
            reasons.add(ReasonKey.UPI_CONTAINS_REDIRECT_URL)
            val embeddedAnalysis = analyzeUrl(embeddedUrl)
            risk = maxRisk(risk, if (embeddedAnalysis.riskLevel == RiskLevel.SAFE) RiskLevel.CAUTION else embeddedAnalysis.riskLevel)
        }

        val nextStep = when (risk) {
            RiskLevel.HIGH_RISK -> NextStepKey.HIGH_RISK_UPI_NEVER_PIN
            RiskLevel.CAUTION -> NextStepKey.CAUTION_VERIFY_BEFORE_ACTING
            RiskLevel.SAFE -> NextStepKey.SAFE_UPI_VERIFY_PAYEE
        }

        return AnalysisResult(
            riskLevel = risk,
            detectedType = detectedType,
            extractedFields = fields,
            reasons = reasons.toList(),
            nextStepKey = nextStep,
        )
    }

    private fun analyzeUrl(urlString: String): AnalysisResult {
        val reasons = linkedSetOf<ReasonKey>()
        val fields = mutableListOf<ExtractedField>()
        var risk = RiskLevel.SAFE

        val normalized = if (urlString.startsWith("http://", true) || urlString.startsWith("https://", true)) {
            urlString
        } else {
            "https://$urlString"
        }

        val lower = normalized.lowercase(Locale.ROOT)
        val parsed = runCatching { URI(normalized) }.getOrNull()
        val scheme = parsed?.scheme?.lowercase(Locale.ROOT) ?: if (lower.startsWith("http://")) "http" else "https"
        val rawAuthority = parsed?.rawAuthority.orEmpty()
        val host = (parsed?.host ?: extractHostFallback(normalized)).lowercase(Locale.ROOT).trimEnd('.')
        val pathAndQuery = ((parsed?.rawPath.orEmpty()) + "?" + (parsed?.rawQuery.orEmpty())).lowercase(Locale.ROOT)

        if (host.isNotBlank()) {
            fields.add(ExtractedField(ExtractedFieldKey.URL_HOST, host))
        }

        // Check non-HTTPS
        if (scheme == "http") {
            reasons.add(ReasonKey.URL_NOT_HTTPS)
            risk = maxRisk(risk, RiskLevel.CAUTION)
        }

        // Check .apk download
        if (lower.substringBefore('?').substringBefore('#').endsWith(".apk") || pathAndQuery.contains(".apk")) {
            reasons.add(ReasonKey.URL_APK_DOWNLOAD)
            risk = RiskLevel.HIGH_RISK
        }

        // Check raw IP host
        if (host.isNotBlank() && ipv4Regex.matches(host)) {
            reasons.add(ReasonKey.URL_IP_ADDRESS)
            risk = maxRisk(risk, RiskLevel.HIGH_RISK)
        }

        // Check @ trick or punycode or excessive subdomains
        if (rawAuthority.contains('@') || host.contains("xn--")) {
            reasons.add(ReasonKey.URL_SUSPICIOUS_SUBDOMAIN_OR_PUNYCODE)
            risk = maxRisk(risk, RiskLevel.HIGH_RISK)
        }

        // Check shortener
        val isShortener = shortenerDomains.any { host == it || host.endsWith(".$it") }
        if (isShortener) {
            reasons.add(ReasonKey.URL_SHORTENER)
            risk = maxRisk(risk, RiskLevel.CAUTION)
        }

        // Check official domain exemption for brand/lure lookalike detection
        val isOfficialDomain = officialDomains.any { host == it || host.endsWith(".$it") }

        if (host.isNotBlank() && !isOfficialDomain) {
            val hostTokens = host.split('.', '-', '_').filter { it.isNotBlank() }
            val hasBrand = brandTokens.any { token ->
                host.contains(token) || (token.length >= 4 && pathAndQuery.contains(token))
            }
            val hasLure = lureDomainTokens.any { lure ->
                hostTokens.any { it.contains(lure) } || pathAndQuery.contains(lure)
            }
            val hasHyphenBrand = host.contains('-') && brandTokens.any { host.contains(it) }
            val labelCount = host.split('.').size

            if ((hasBrand && hasLure) || hasHyphenBrand) {
                reasons.add(ReasonKey.URL_LOOKALIKE_PHISHING_DOMAIN)
                risk = RiskLevel.HIGH_RISK
            } else if (hasBrand && labelCount >= 4) {
                reasons.add(ReasonKey.URL_SUSPICIOUS_SUBDOMAIN_OR_PUNYCODE)
                reasons.add(ReasonKey.URL_LOOKALIKE_PHISHING_DOMAIN)
                risk = RiskLevel.HIGH_RISK
            } else if (hasBrand) {
                reasons.add(ReasonKey.URL_LOOKALIKE_PHISHING_DOMAIN)
                risk = maxRisk(risk, RiskLevel.CAUTION)
            }

            val tld = host.substringAfterLast('.', "")
            if (tld in riskyTlds) {
                reasons.add(ReasonKey.URL_RISKY_TLD)
                risk = maxRisk(risk, RiskLevel.CAUTION)
            }
        }

        if (reasons.isEmpty()) {
            reasons.add(ReasonKey.URL_HTTPS_GENERIC)
        }

        val nextStep = when (risk) {
            RiskLevel.HIGH_RISK -> NextStepKey.HIGH_RISK_LINK_DO_NOT_OPEN
            RiskLevel.CAUTION -> NextStepKey.CAUTION_VERIFY_BEFORE_ACTING
            RiskLevel.SAFE -> NextStepKey.SAFE_LINK_CHECK_DOMAIN
        }

        return AnalysisResult(
            riskLevel = risk,
            detectedType = DetectedType.URL,
            extractedFields = fields,
            reasons = reasons.toList(),
            nextStepKey = nextStep,
        )
    }

    private fun analyzeMessage(message: String): AnalysisResult {
        val reasons = linkedSetOf<ReasonKey>()
        val fields = mutableListOf<ExtractedField>()
        var risk = RiskLevel.SAFE
        var signalCount = 0

        if (sensitiveDataRegex.containsMatchIn(message)) {
            reasons.add(ReasonKey.MSG_SENSITIVE_DATA_REQUEST)
            risk = RiskLevel.HIGH_RISK
            signalCount++
        }

        if (remoteAccessRegex.containsMatchIn(message)) {
            reasons.add(ReasonKey.MSG_REMOTE_ACCESS_APP)
            risk = RiskLevel.HIGH_RISK
            signalCount++
        }

        if (urgencyRegex.containsMatchIn(message)) {
            reasons.add(ReasonKey.MSG_URGENCY)
            risk = maxRisk(risk, RiskLevel.CAUTION)
            signalCount++
        }

        if (rewardRefundRegex.containsMatchIn(message)) {
            reasons.add(ReasonKey.MSG_FAKE_REWARD_OR_REFUND)
            risk = maxRisk(risk, RiskLevel.CAUTION)
            signalCount++
        }

        if (kycImpersonationRegex.containsMatchIn(message)) {
            reasons.add(ReasonKey.MSG_FAKE_KYC_OR_BANK_IMPERSONATION)
            risk = maxRisk(risk, RiskLevel.CAUTION)
            signalCount++
        }

        // Check embedded UPI URIs
        val embeddedUpis = upiUriRegex.findAll(message).map { it.value.trimEnd('.', ',', ')', ']') }.distinct().toList()
        var foundUpiOrUrlRisk = false
        for (upi in embeddedUpis) {
            val upiResult = analyzeUpi(upi)
            fields.addAll(upiResult.extractedFields.take(3))
            reasons.addAll(upiResult.reasons.filter { it != ReasonKey.UPI_STANDARD_PAY_QR })
            risk = maxRisk(risk, upiResult.riskLevel)
            if (upiResult.riskLevel != RiskLevel.SAFE) {
                foundUpiOrUrlRisk = true
            }
        }

        // Check embedded URLs (strip UPI URIs first so embedded parameters aren't double-counted)
        val messageWithoutUpis = upiUriRegex.replace(message, " ")
        val embeddedUrls = extractUrls(messageWithoutUpis)
        if (embeddedUrls.isNotEmpty()) {
            fields.add(ExtractedField(ExtractedFieldKey.LINK_FOUND, embeddedUrls.first()))
            var anyRiskyUrl = false
            for (url in embeddedUrls) {
                val urlResult = analyzeUrl(url)
                if (urlResult.riskLevel != RiskLevel.SAFE) {
                    anyRiskyUrl = true
                    foundUpiOrUrlRisk = true
                    reasons.addAll(urlResult.reasons.filter { it != ReasonKey.URL_HTTPS_GENERIC })
                    risk = maxRisk(risk, urlResult.riskLevel)
                }
            }
            if (anyRiskyUrl) {
                reasons.add(ReasonKey.MSG_CONTAINS_SUSPICIOUS_LINK)
                signalCount++
            } else {
                reasons.add(ReasonKey.MSG_CONTAINS_LINK)
                risk = maxRisk(risk, RiskLevel.CAUTION)
            }
        }

        // Combining 2+ scam signals (e.g., urgency + KYC, or reward + link) escalates to HIGH_RISK
        if (signalCount >= 2 || (foundUpiOrUrlRisk && signalCount >= 1)) {
            risk = RiskLevel.HIGH_RISK
        }

        if (reasons.isEmpty()) {
            reasons.add(ReasonKey.MSG_NO_RED_FLAGS)
        }

        val nextStep = when (risk) {
            RiskLevel.HIGH_RISK -> NextStepKey.HIGH_RISK_MSG_IGNORE_BLOCK_1930
            RiskLevel.CAUTION -> NextStepKey.CAUTION_VERIFY_BEFORE_ACTING
            RiskLevel.SAFE -> NextStepKey.SAFE_MSG_STAY_ALERT
        }

        return AnalysisResult(
            riskLevel = risk,
            detectedType = DetectedType.MESSAGE,
            extractedFields = fields.distinct(),
            reasons = reasons.toList(),
            nextStepKey = nextStep,
        )
    }

    private fun normalizeStandaloneUrl(input: String): String? {
        if (input.startsWith("http://", true) || input.startsWith("https://", true)) {
            return input
        }
        val match = bareUrlRegex.matchEntire(input)
        return match?.value?.let { "https://$it" }
    }

    private fun extractUrls(text: String): List<String> {
        val cleaned = linkedSetOf<String>()
        httpUrlRegex.findAll(text).forEach { match ->
            cleaned.add(match.value.trimEnd('.', ',', ')', ']', ';'))
        }
        val residual = httpUrlRegex.replace(text, " ")
        bareUrlRegex.findAll(residual).forEach { match ->
            val candidate = match.value.trimEnd('.', ',', ')', ']', ';')
            if (!candidate.startsWith("upi://", true)) {
                cleaned.add(candidate)
            }
        }
        return cleaned.toList()
    }

    private fun extractHostFallback(url: String): String {
        val afterScheme = url.substringAfter("://", url)
        val beforePath = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        return beforePath.substringAfterLast('@').substringBefore(':')
    }

    private fun safeDecode(raw: String): String =
        runCatching { URLDecoder.decode(raw, StandardCharsets.UTF_8.name()) }.getOrDefault(raw)

    private fun maxRisk(a: RiskLevel, b: RiskLevel): RiskLevel =
        if (a.ordinal >= b.ordinal) a else b
}
