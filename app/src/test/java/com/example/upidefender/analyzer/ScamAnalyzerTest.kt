package com.example.upidefender.analyzer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScamAnalyzerTest {

    @Test
    fun collectRequestIsAlwaysHighRisk() {
        val result = ScamAnalyzer.analyze("upi://collect?pa=scammer@ybl&pn=RefundTeam&am=4999")
        assertEquals(RiskLevel.HIGH_RISK, result.riskLevel)
        assertEquals(DetectedType.UPI_COLLECT, result.detectedType)
        assertTrue(result.reasons.contains(ReasonKey.UPI_COLLECT_REQUEST))
        assertEquals(NextStepKey.HIGH_RISK_UPI_NEVER_PIN, result.nextStepKey)
    }

    @Test
    fun mandateRequestIsAlwaysHighRisk() {
        val result = ScamAnalyzer.analyze("upi://mandate?pa=fake@okaxis&pn=AutoPay&am=1500&recur=MONTHLY")
        assertEquals(RiskLevel.HIGH_RISK, result.riskLevel)
        assertEquals(DetectedType.UPI_MANDATE, result.detectedType)
        assertTrue(result.reasons.contains(ReasonKey.UPI_MANDATE_REQUEST))
    }

    @Test
    fun normalShopPayQrIsSafeWithVerifyReminder() {
        val result = ScamAnalyzer.analyze("upi://pay?pa=sharmakiranan@oksbi&pn=Sharma%20Kirana&am=150")
        assertEquals(RiskLevel.SAFE, result.riskLevel)
        assertEquals(DetectedType.UPI_PAY, result.detectedType)
        assertTrue(result.reasons.contains(ReasonKey.UPI_STANDARD_PAY_QR))
        assertEquals("Sharma Kirana", result.extractedFields.first { it.key == ExtractedFieldKey.PAYEE_NAME }.value)
        assertEquals("150", result.extractedFields.first { it.key == ExtractedFieldKey.AMOUNT }.value)
    }

    @Test
    fun excessivePrefilledAmountIsFlagged() {
        val result = ScamAnalyzer.analyze("upi://pay?pa=shop@okicici&pn=Demo&am=60000")
        assertEquals(RiskLevel.HIGH_RISK, result.riskLevel)
        assertTrue(result.reasons.contains(ReasonKey.UPI_HIGH_AMOUNT))
    }

    @Test
    fun phishingUrlWithApkOrLookalikeIsHighRisk() {
        val apk = ScamAnalyzer.analyze("http://sbi-reward-update.xyz/app.apk")
        assertEquals(RiskLevel.HIGH_RISK, apk.riskLevel)
        assertTrue(apk.reasons.contains(ReasonKey.URL_APK_DOWNLOAD))
        assertTrue(apk.reasons.contains(ReasonKey.URL_LOOKALIKE_PHISHING_DOMAIN))
        assertTrue(apk.reasons.contains(ReasonKey.URL_NOT_HTTPS))

        val shortener = ScamAnalyzer.analyze("https://bit.ly/3fakekyc")
        assertEquals(RiskLevel.CAUTION, shortener.riskLevel)
        assertTrue(shortener.reasons.contains(ReasonKey.URL_SHORTENER))
    }

    @Test
    fun smsWithUrgencyAndOtpAndLinkIsHighRisk() {
        val msg = "URGENT: Your account blocked today! Verify KYC in 2 hours and share OTP at http://paytm-support.top/kyc"
        val result = ScamAnalyzer.analyze(msg)
        assertEquals(RiskLevel.HIGH_RISK, result.riskLevel)
        assertEquals(DetectedType.MESSAGE, result.detectedType)
        assertTrue(result.reasons.contains(ReasonKey.MSG_URGENCY))
        assertTrue(result.reasons.contains(ReasonKey.MSG_SENSITIVE_DATA_REQUEST))
        assertTrue(result.reasons.contains(ReasonKey.MSG_CONTAINS_SUSPICIOUS_LINK))
    }

    @Test
    fun bengaliAndHindiScamMessagesAreCaught() {
        val hi = ScamAnalyzer.analyze("तुरंत आपका खाता बंद हो जाएगा, पैसे पाने के लिए यूपीआई पिन डालें।")
        assertEquals(RiskLevel.HIGH_RISK, hi.riskLevel)
        assertTrue(hi.reasons.contains(ReasonKey.MSG_SENSITIVE_DATA_REQUEST))

        val bn = ScamAnalyzer.analyze("আপনার অ্যাকাউন্ট আজই বন্ধ হয়ে যাবে, ওটিপি ও পিন দিন।")
        assertEquals(RiskLevel.HIGH_RISK, bn.riskLevel)
        assertTrue(bn.reasons.contains(ReasonKey.MSG_SENSITIVE_DATA_REQUEST))
    }
}
