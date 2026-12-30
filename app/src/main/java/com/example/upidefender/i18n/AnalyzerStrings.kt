package com.example.upidefender.i18n

import com.example.upidefender.analyzer.DetectedType
import com.example.upidefender.analyzer.ExtractedFieldKey
import com.example.upidefender.analyzer.NextStepKey
import com.example.upidefender.analyzer.ReasonKey
import com.example.upidefender.analyzer.RiskLevel

data class AnalyzerStrings(
    val screenTitle: String,
    val screenSubtitle: String,
    val scanQrButton: String,
    val scanQrHint: String,
    val scannerUnavailableMessage: String,
    val scannerErrorMessage: String,
    val scannerCancelledMessage: String,
    val inputSectionLabel: String,
    val inputPlaceholder: String,
    val pasteButton: String,
    val clipboardEmptyMessage: String,
    val clearButton: String,
    val analyzeButton: String,
    val sharedMessageLoadedHint: String,
    val resultHeading: String,
    val detailsHeading: String,
    val reasonsHeading: String,
    val nextStepHeading: String,
    val safeReminder: String,
    val reportFraudAction: String,
    val verdictSafeTitle: String,
    val verdictCautionTitle: String,
    val verdictHighRiskTitle: String,
    val detectedTypeLabels: Map<DetectedType, String>,
    val fieldLabels: Map<ExtractedFieldKey, String>,
    val reasonTexts: Map<ReasonKey, String>,
    val nextStepTexts: Map<NextStepKey, String>,
    val riskVerdictSpoken: Map<RiskLevel, String>,
) {
    fun detectedTypeLabel(type: DetectedType): String =
        detectedTypeLabels[type].orEmpty()

    fun fieldLabel(key: ExtractedFieldKey): String =
        fieldLabels[key].orEmpty()

    fun reasonText(key: ReasonKey): String =
        reasonTexts[key].orEmpty()

    fun nextStepText(key: NextStepKey): String =
        nextStepTexts[key].orEmpty()

    fun verdictTitle(level: RiskLevel): String = when (level) {
        RiskLevel.SAFE -> verdictSafeTitle
        RiskLevel.CAUTION -> verdictCautionTitle
        RiskLevel.HIGH_RISK -> verdictHighRiskTitle
    }

    fun spokenSummary(
        level: RiskLevel,
        reasons: List<ReasonKey>,
        nextStepKey: NextStepKey,
    ): String = buildString {
        append(riskVerdictSpoken[level] ?: verdictTitle(level))
        append(". ")
        reasons.take(2).forEach { reason ->
            append(reasonText(reason))
            append(" ")
        }
        append(nextStepText(nextStepKey))
    }
}

object AnalyzerAppStrings {

    fun of(language: Language): AnalyzerStrings = when (language) {
        Language.EN -> english
        Language.HI -> hindi
        Language.BN -> bengali
    }

    private val english = AnalyzerStrings(
        screenTitle = "Scan QR / Check Link & Message",
        screenSubtitle = "Offline scam checker",
        scanQrButton = "Scan QR Code",
        scanQrHint = "Checks UPI QR codes offline before you pay.",
        scannerUnavailableMessage = "QR scanner needs Google Play Services on this phone. You can still paste a link or message below.",
        scannerErrorMessage = "Could not open QR scanner. Please try again or paste the text below.",
        scannerCancelledMessage = "QR scan cancelled.",
        inputSectionLabel = "Paste / Type Message or Link",
        inputPlaceholder = "Paste a suspicious SMS, WhatsApp message, link, or UPI text here…",
        pasteButton = "Paste from Clipboard",
        clipboardEmptyMessage = "Clipboard is empty. Copy a link or message first.",
        clearButton = "Clear",
        analyzeButton = "Analyze",
        sharedMessageLoadedHint = "Shared message loaded and checked automatically.",
        resultHeading = "Check Result",
        detailsHeading = "Found Details",
        reasonsHeading = "Why we flagged this",
        nextStepHeading = "What to do next",
        safeReminder = "Still verify money in your own UPI app before handing over goods.",
        reportFraudAction = "Report Fraud (1930)",
        verdictSafeTitle = "Looks Okay",
        verdictCautionTitle = "Caution — Double Check",
        verdictHighRiskTitle = "High Risk — Scam Warning",
        detectedTypeLabels = mapOf(
            DetectedType.UPI_PAY to "UPI Pay Request",
            DetectedType.UPI_COLLECT to "UPI Collect Request",
            DetectedType.UPI_MANDATE to "UPI Auto-Pay / Mandate",
            DetectedType.URL to "Web Link",
            DetectedType.MESSAGE to "SMS / WhatsApp Message",
            DetectedType.UNKNOWN to "Unknown Text",
        ),
        fieldLabels = mapOf(
            ExtractedFieldKey.PAYEE_NAME to "Payee Name",
            ExtractedFieldKey.UPI_ID to "UPI ID",
            ExtractedFieldKey.AMOUNT to "Amount",
            ExtractedFieldKey.TRANSACTION_NOTE to "Note",
            ExtractedFieldKey.URL_HOST to "Website",
            ExtractedFieldKey.LINK_FOUND to "Link found",
        ),
        reasonTexts = mapOf(
            ReasonKey.UPI_COLLECT_REQUEST to "This is a request to TAKE money. You NEVER scan a QR code or enter your UPI PIN to receive money.",
            ReasonKey.UPI_MANDATE_REQUEST to "This asks for Auto-Pay / Mandate permission, which can deduct money repeatedly from your bank account.",
            ReasonKey.UPI_STANDARD_PAY_QR to "This is a normal UPI payment code. Scanning it sends money OUT from your account.",
            ReasonKey.UPI_HIGH_AMOUNT to "It has a large pre-filled amount. Check the rupees carefully before paying.",
            ReasonKey.UPI_AMOUNT_INVALID_OR_ZERO to "The pre-filled amount looks unusual or invalid.",
            ReasonKey.UPI_MISSING_PAYEE_NAME to "The receiver's name is missing from this QR code.",
            ReasonKey.UPI_MISSING_OR_BAD_VPA to "The UPI ID is missing or looks unusual.",
            ReasonKey.UPI_NOTE_SUSPICIOUS to "The note mentions refund, cashback, prize, KYC, or PIN — a common scam trick.",
            ReasonKey.UPI_DUPLICATE_OR_MISMATCHED_PARAMS to "Duplicate or mismatched payment details were found inside this code.",
            ReasonKey.UPI_CONTAINS_REDIRECT_URL to "This payment code also contains an extra web link.",
            ReasonKey.URL_NOT_HTTPS to "This link is not secure (uses http:// instead of https://).",
            ReasonKey.URL_SHORTENER to "This is a shortened link that hides the real website address.",
            ReasonKey.URL_APK_DOWNLOAD to "This link tries to download an APK app file. Scam apps can steal OTPs and bank access.",
            ReasonKey.URL_IP_ADDRESS to "This link uses a raw number address instead of a real company website.",
            ReasonKey.URL_LOOKALIKE_PHISHING_DOMAIN to "This website name looks like a fake copy of a bank, UPI app, or KYC portal.",
            ReasonKey.URL_RISKY_TLD to "This link uses a cheap website ending often abused by scammers.",
            ReasonKey.URL_SUSPICIOUS_SUBDOMAIN_OR_PUNYCODE to "This link hides its real domain using tricky characters or extra subdomains.",
            ReasonKey.URL_HTTPS_GENERIC to "The link uses HTTPS, but always confirm the exact website spelling before entering details.",
            ReasonKey.MSG_URGENCY to "The message creates panic or urgency (like account blocked today or act in 2 hours).",
            ReasonKey.MSG_SENSITIVE_DATA_REQUEST to "It asks for secret details like OTP, UPI PIN, ATM PIN, CVV, or password.",
            ReasonKey.MSG_REMOTE_ACCESS_APP to "It mentions screen sharing or remote apps like AnyDesk / TeamViewer. Scammers use these to empty accounts.",
            ReasonKey.MSG_FAKE_REWARD_OR_REFUND to "It promises a refund, cashback, lottery, or prize — a common bait to trap shopkeepers.",
            ReasonKey.MSG_FAKE_KYC_OR_BANK_IMPERSONATION to "It claims to be about KYC, electricity bill cut, SIM block, or police/bank action.",
            ReasonKey.MSG_CONTAINS_SUSPICIOUS_LINK to "This message includes a suspicious link inside.",
            ReasonKey.MSG_CONTAINS_LINK to "This message contains a web link. Verify who sent it before tapping.",
            ReasonKey.MSG_NO_RED_FLAGS to "No obvious scam words were found. Still stay careful with unknown senders.",
        ),
        nextStepTexts = mapOf(
            NextStepKey.SAFE_UPI_VERIFY_PAYEE to "Looks okay, but always verify the payee name and amount before paying. To receive money, check only your own UPI app.",
            NextStepKey.SAFE_LINK_CHECK_DOMAIN to "No major warning found. Still avoid entering OTP or UPI PIN on any link from strangers.",
            NextStepKey.SAFE_MSG_STAY_ALERT to "Looks okay, but never share OTP or PIN and always check your own UPI app for received payments.",
            NextStepKey.CAUTION_VERIFY_BEFORE_ACTING to "Do not click or pay yet. Confirm directly with your bank or official app first.",
            NextStepKey.HIGH_RISK_UPI_NEVER_PIN to "STOP! Do not scan or enter your UPI PIN. Remember: you never need a QR code or PIN to receive money.",
            NextStepKey.HIGH_RISK_LINK_DO_NOT_OPEN to "Do NOT open this link or install any app. Delete it and block the sender.",
            NextStepKey.HIGH_RISK_MSG_IGNORE_BLOCK_1930 to "Do NOT reply, click, or share OTP/PIN. Block the number. If money is lost, call 1930 immediately.",
            NextStepKey.EMPTY_INPUT to "Scan a QR code or paste a message or link first, then tap Analyze.",
        ),
        riskVerdictSpoken = mapOf(
            RiskLevel.SAFE to "Looks okay, please still verify carefully",
            RiskLevel.CAUTION to "Caution. Please double check before acting",
            RiskLevel.HIGH_RISK to "High risk scam warning",
        ),
    )

    private val hindi = AnalyzerStrings(
        screenTitle = "QR स्कैन / लिंक व मैसेज जाँचें",
        screenSubtitle = "ऑफ़लाइन ठगी जाँच",
        scanQrButton = "QR कोड स्कैन करें",
        scanQrHint = "पैसे देने से पहले UPI QR कोड ऑफ़लाइन जाँचें।",
        scannerUnavailableMessage = "इस फ़ोन में QR स्कैनर के लिए Google Play Services उपलब्ध नहीं है। आप नीचे लिंक या मैसेज पेस्ट कर सकते हैं।",
        scannerErrorMessage = "QR स्कैनर नहीं खुल सका। कृपया फिर से कोशिश करें या नीचे टेक्स्ट पेस्ट करें।",
        scannerCancelledMessage = "QR स्कैन रद्द किया गया।",
        inputSectionLabel = "मैसेज या लिंक पेस्ट / टाइप करें",
        inputPlaceholder = "संदिग्ध SMS, WhatsApp मैसेज, लिंक या UPI टेक्स्ट यहाँ पेस्ट करें…",
        pasteButton = "क्लिपबोर्ड से पेस्ट करें",
        clipboardEmptyMessage = "क्लिपबोर्ड खाली है। पहले कोई लिंक या मैसेज कॉपी करें।",
        clearButton = "साफ़ करें",
        analyzeButton = "जाँचें",
        sharedMessageLoadedHint = "शेयर किया गया मैसेज अपने-आप लोड और जाँच लिया गया।",
        resultHeading = "जाँच का नतीजा",
        detailsHeading = "मिली जानकारी",
        reasonsHeading = "यह क्यों संदिग्ध है",
        nextStepHeading = "अब क्या करें",
        safeReminder = "सामान देने से पहले हमेशा अपने खुद के UPI ऐप में पैसा आया है या नहीं ज़रूर देखें।",
        reportFraudAction = "धोखाधड़ी रिपोर्ट (1930)",
        verdictSafeTitle = "ठीक लगता है",
        verdictCautionTitle = "सावधान — दोबारा जाँचें",
        verdictHighRiskTitle = "ख़तरा — ठगी की चेतावनी",
        detectedTypeLabels = mapOf(
            DetectedType.UPI_PAY to "UPI पेमेंट अनुरोध",
            DetectedType.UPI_COLLECT to "UPI कलेक्ट (पैसे माँगने का) अनुरोध",
            DetectedType.UPI_MANDATE to "UPI ऑटो-पे / मैंडेट",
            DetectedType.URL to "वेब लिंक",
            DetectedType.MESSAGE to "SMS / WhatsApp मैसेज",
            DetectedType.UNKNOWN to "अज्ञात टेक्स्ट",
        ),
        fieldLabels = mapOf(
            ExtractedFieldKey.PAYEE_NAME to "पाने वाले का नाम",
            ExtractedFieldKey.UPI_ID to "UPI आईडी",
            ExtractedFieldKey.AMOUNT to "रकम",
            ExtractedFieldKey.TRANSACTION_NOTE to "नोट",
            ExtractedFieldKey.URL_HOST to "वेबसाइट",
            ExtractedFieldKey.LINK_FOUND to "मिला लिंक",
        ),
        reasonTexts = mapOf(
            ReasonKey.UPI_COLLECT_REQUEST to "यह पैसे काटने का अनुरोध है। पैसे पाने के लिए कभी QR कोड स्कैन नहीं किया जाता और न ही UPI PIN डाला जाता है।",
            ReasonKey.UPI_MANDATE_REQUEST to "यह ऑटो-पे / मैंडेट की अनुमति माँग रहा है, जिससे खाते से बार-बार पैसा कट सकता है।",
            ReasonKey.UPI_STANDARD_PAY_QR to "यह सामान्य पेमेंट QR है। इसे स्कैन करने से आपके खाते से पैसा बाहर जाता है।",
            ReasonKey.UPI_HIGH_AMOUNT to "इसमें बड़ी रकम पहले से भरी हुई है। भुगतान से पहले रकम ध्यान से देखें।",
            ReasonKey.UPI_AMOUNT_INVALID_OR_ZERO to "पहले से भरी हुई रकम असामान्य या गलत लग रही है।",
            ReasonKey.UPI_MISSING_PAYEE_NAME to "इस QR कोड में पाने वाले का नाम नहीं दिया गया है।",
            ReasonKey.UPI_MISSING_OR_BAD_VPA to "UPI आईडी गायब है या सही नहीं लग रही।",
            ReasonKey.UPI_NOTE_SUSPICIOUS to "नोट में रिफंड, कैशबैक, इनाम, KYC या PIN लिखा है — यह ठगी का आम तरीक़ा है।",
            ReasonKey.UPI_DUPLICATE_OR_MISMATCHED_PARAMS to "इस कोड में दोहरी या अलग-अलग पेमेंट जानकारी मिली है।",
            ReasonKey.UPI_CONTAINS_REDIRECT_URL to "इस पेमेंट कोड में एक अलग वेब लिंक भी जुड़ा है।",
            ReasonKey.URL_NOT_HTTPS to "यह लिंक सुरक्षित नहीं है (https:// की जगह http:// इस्तेमाल हुआ है)।",
            ReasonKey.URL_SHORTENER to "यह छोटा किया हुआ लिंक है जो असली वेबसाइट का नाम छुपाता है।",
            ReasonKey.URL_APK_DOWNLOAD to "यह लिंक एक APK ऐप डाउनलोड करवाता है। नकली ऐप OTP और बैंक खाता चुरा सकते हैं।",
            ReasonKey.URL_IP_ADDRESS to "यह लिंक असली वेबसाइट नाम की जगह सीधे नंबर पते का इस्तेमाल कर रहा है।",
            ReasonKey.URL_LOOKALIKE_PHISHING_DOMAIN to "यह वेबसाइट नाम किसी बैंक, UPI ऐप या KYC पोर्टल की नकली कॉपी जैसा लगता है।",
            ReasonKey.URL_RISKY_TLD to "इस लिंक में सस्ते वेबसाइट एक्सटेंशन का इस्तेमाल है जिसे ठग अक्सर उपयोग करते हैं।",
            ReasonKey.URL_SUSPICIOUS_SUBDOMAIN_OR_PUNYCODE to "यह लिंक चालाक अक्षरों या ज़्यादा सबडोमेन से असली पता छुपा रहा है।",
            ReasonKey.URL_HTTPS_GENERIC to "लिंक HTTPS पर है, फिर भी जानकारी डालने से पहले वेबसाइट की स्पेलिंग जाँच लें।",
            ReasonKey.MSG_URGENCY to "यह मैसेज डर या जल्दबाज़ी पैदा कर रहा है (जैसे आज खाता बंद होगा या 2 घंटे में वेरिफ़ाई करें)।",
            ReasonKey.MSG_SENSITIVE_DATA_REQUEST to "इसमें OTP, UPI PIN, ATM PIN, CVV या पासवर्ड जैसी गोपनीय जानकारी माँगी गई है।",
            ReasonKey.MSG_REMOTE_ACCESS_APP to "इसमें स्क्रीन शेयर या AnyDesk / TeamViewer जैसे ऐप का ज़िक्र है। ठग इनसे खाता खाली कर देते हैं।",
            ReasonKey.MSG_FAKE_REWARD_OR_REFUND to "इसमें रिफंड, कैशबैक, लॉटरी या इनाम का लालच दिया गया है।",
            ReasonKey.MSG_FAKE_KYC_OR_BANK_IMPERSONATION to "यह KYC, बिजली बिल कटने, सिम बंद होने या बैंक/पुलिस कार्रवाई का दावा करता है।",
            ReasonKey.MSG_CONTAINS_SUSPICIOUS_LINK to "इस मैसेज के अंदर एक संदिग्ध लिंक मौजूद है।",
            ReasonKey.MSG_CONTAINS_LINK to "इस मैसेज में एक वेब लिंक है। क्लिक करने से पहले भेजने वाले को जाँचें।",
            ReasonKey.MSG_NO_RED_FLAGS to "कोई साफ़ ठगी वाले शब्द नहीं मिले, फिर भी अनजान नंबर से सावधान रहें।",
        ),
        nextStepTexts = mapOf(
            NextStepKey.SAFE_UPI_VERIFY_PAYEE to "ठीक लगता है, फिर भी पैसे भेजने से पहले नाम और रकम ज़रूर जाँचें। पैसे लेने के लिए सिर्फ अपना UPI ऐप देखें।",
            NextStepKey.SAFE_LINK_CHECK_DOMAIN to "कोई बड़ी चेतावनी नहीं मिली। फिर भी अनजान लिंक पर OTP या UPI PIN कभी न डालें।",
            NextStepKey.SAFE_MSG_STAY_ALERT to "ठीक लगता है, लेकिन OTP या PIN कभी साझा न करें और मिले पेमेंट अपने खुद के UPI ऐप में जाँचें।",
            NextStepKey.CAUTION_VERIFY_BEFORE_ACTING to "अभी क्लिक या भुगतान न करें। पहले अपने बैंक या आधिकारिक ऐप से सीधे पक्का करें।",
            NextStepKey.HIGH_RISK_UPI_NEVER_PIN to "रुकें! स्कैन न करें और UPI PIN न डालें। याद रखें: पैसे पाने के लिए कभी QR या PIN की ज़रूरत नहीं होती।",
            NextStepKey.HIGH_RISK_LINK_DO_NOT_OPEN to "यह लिंक बिल्कुल न खोलें और कोई ऐप इंस्टॉल न करें। इसे डिलीट कर नंबर ब्लॉक करें।",
            NextStepKey.HIGH_RISK_MSG_IGNORE_BLOCK_1930 to "जवाब न दें, लिंक न खोलें और OTP/PIN न बताएँ। नंबर ब्लॉक करें। पैसे कट गए हों तो तुरंत 1930 पर कॉल करें।",
            NextStepKey.EMPTY_INPUT to "पहले कोई QR कोड स्कैन करें या मैसेज/लिंक पेस्ट करके 'जाँचें' दबाएँ।",
        ),
        riskVerdictSpoken = mapOf(
            RiskLevel.SAFE to "यह ठीक लगता है, फिर भी ध्यान से जाँचें",
            RiskLevel.CAUTION to "सावधान। आगे बढ़ने से पहले दोबारा जाँचें",
            RiskLevel.HIGH_RISK to "बड़ा ख़तरा। ठगी की चेतावनी",
        ),
    )

    private val bengali = AnalyzerStrings(
        screenTitle = "QR স্ক্যান / লিংক ও মেসেজ যাচাই",
        screenSubtitle = "অফলাইন প্রতারণা যাচাই",
        scanQrButton = "QR কোড স্ক্যান করুন",
        scanQrHint = "টাকা দেওয়ার আগে অফলাইনে UPI QR কোড যাচাই করুন।",
        scannerUnavailableMessage = "এই ফোনে QR স্ক্যানারের জন্য Google Play Services নেই। তবে নিচে লিংক বা মেসেজ পেস্ট করতে পারবেন।",
        scannerErrorMessage = "QR স্ক্যানার খোলা যায়নি। আবার চেষ্টা করুন বা নিচে লেখা পেস্ট করুন।",
        scannerCancelledMessage = "QR স্ক্যান বাতিল করা হয়েছে।",
        inputSectionLabel = "মেসেজ বা লিংক পেস্ট / টাইপ করুন",
        inputPlaceholder = "সন্দেহজনক SMS, WhatsApp মেসেজ, লিংক বা UPI লেখা এখানে পেস্ট করুন…",
        pasteButton = "ক্লিপবোর্ড থেকে পেস্ট করুন",
        clipboardEmptyMessage = "ক্লিপবোর্ড খালি আছে। আগে কোনো লিংক বা মেসেজ কপি করুন।",
        clearButton = "মুছে ফেলুন",
        analyzeButton = "যাচাই করুন",
        sharedMessageLoadedHint = "শেয়ার করা মেসেজটি নিজে থেকেই লোড ও যাচাই হয়েছে।",
        resultHeading = "যাচাইয়ের ফলাফল",
        detailsHeading = "পাওয়া তথ্য",
        reasonsHeading = "কেন এটি সন্দেহজনক",
        nextStepHeading = "এখন কী করবেন",
        safeReminder = "মাল দেওয়ার আগে সবসময় নিজের UPI অ্যাপে টাকা ঢুকেছে কিনা দেখে নিন।",
        reportFraudAction = "প্রতারণা রিপোর্ট (1930)",
        verdictSafeTitle = "ঠিক মনে হচ্ছে",
        verdictCautionTitle = "সতর্ক থাকুন — আবার যাচাই করুন",
        verdictHighRiskTitle = "উচ্চ ঝুঁকি — প্রতারণার সতর্কতা",
        detectedTypeLabels = mapOf(
            DetectedType.UPI_PAY to "UPI পেমেন্ট অনুরোধ",
            DetectedType.UPI_COLLECT to "UPI কালেক্ট (টাকা কাটার) অনুরোধ",
            DetectedType.UPI_MANDATE to "UPI অটো-পে / ম্যান্ডেট",
            DetectedType.URL to "ওয়েব লিংক",
            DetectedType.MESSAGE to "SMS / WhatsApp মেসেজ",
            DetectedType.UNKNOWN to "অজানা লেখা",
        ),
        fieldLabels = mapOf(
            ExtractedFieldKey.PAYEE_NAME to "প্রাপকের নাম",
            ExtractedFieldKey.UPI_ID to "UPI আইডি",
            ExtractedFieldKey.AMOUNT to "টাকার পরিমাণ",
            ExtractedFieldKey.TRANSACTION_NOTE to "নোট",
            ExtractedFieldKey.URL_HOST to "ওয়েবসাইট",
            ExtractedFieldKey.LINK_FOUND to "পাওয়া লিংক",
        ),
        reasonTexts = mapOf(
            ReasonKey.UPI_COLLECT_REQUEST to "এটি টাকা কাটার অনুরোধ। টাকা পাওয়ার জন্য কখনোই QR কোড স্ক্যান বা UPI PIN দিতে হয় না।",
            ReasonKey.UPI_MANDATE_REQUEST to "এটি অটো-পে / ম্যান্ডেট অনুমতি চাইছে, যার ফলে ব্যাংক থেকে বারবার টাকা কেটে যেতে পারে।",
            ReasonKey.UPI_STANDARD_PAY_QR to "এটি সাধারণ পেমেন্ট QR কোড। স্ক্যান করলে আপনার অ্যাকাউন্ট থেকে টাকা বাইরে যাবে।",
            ReasonKey.UPI_HIGH_AMOUNT to "এতে বড় অঙ্কের টাকা আগে থেকেই বসানো আছে। পেমেন্টের আগে ভালো করে দেখে নিন।",
            ReasonKey.UPI_AMOUNT_INVALID_OR_ZERO to "বসানো টাকার অঙ্কটি অস্বাভাবিক বা ভুল মনে হচ্ছে।",
            ReasonKey.UPI_MISSING_PAYEE_NAME to "এই QR কোডে প্রাপকের নাম দেওয়া নেই।",
            ReasonKey.UPI_MISSING_OR_BAD_VPA to "UPI আইডি নেই বা ঠিক মনে হচ্ছে না।",
            ReasonKey.UPI_NOTE_SUSPICIOUS to "নোটে রিফান্ড, ক্যাশব্যাক, পুরস্কার, KYC বা PIN লেখা আছে — এটি প্রতারণার সাধারণ কৌশল।",
            ReasonKey.UPI_DUPLICATE_OR_MISMATCHED_PARAMS to "এই কোডের ভেতরে দ্বৈত বা অসঙ্গতিপূর্ণ পেমেন্ট তথ্য পাওয়া গেছে।",
            ReasonKey.UPI_CONTAINS_REDIRECT_URL to "এই পেমেন্ট কোডে একটি বাড়তি ওয়েব লিংকও আছে।",
            ReasonKey.URL_NOT_HTTPS to "এই লিংকটি নিরাপদ নয় (https://-এর বদলে http:// আছে)।",
            ReasonKey.URL_SHORTENER to "এটি একটি সংক্ষিপ্ত লিংক যা আসল ওয়েবসাইটের ঠিকানা লুকিয়ে রাখে।",
            ReasonKey.URL_APK_DOWNLOAD to "এই লিংকটি একটি APK অ্যাপ ডাউনলোড করতে চায়। ভুয়ো অ্যাপ OTP ও ব্যাংকের তথ্য চুরি করতে পারে।",
            ReasonKey.URL_IP_ADDRESS to "আসল ওয়েবসাইট নামের বদলে এই লিংকে সরাসরি সংখ্যা-ঠিকানা ব্যবহার হয়েছে।",
            ReasonKey.URL_LOOKALIKE_PHISHING_DOMAIN to "এই ওয়েবসাইটের নাম কোনো ব্যাংক, UPI অ্যাপ বা KYC পোর্টালের নকল কপির মতো দেখাচ্ছে।",
            ReasonKey.URL_RISKY_TLD to "এই লিংকে সস্তা ওয়েবসাইট এক্সটেনশন আছে যা প্রতারকরা প্রায়ই ব্যবহার করে।",
            ReasonKey.URL_SUSPICIOUS_SUBDOMAIN_OR_PUNYCODE to "কৌশলী অক্ষর বা বাড়তি সাবডোমেইন দিয়ে এই লিংক আসল ঠিকানা লুকাচ্ছে।",
            ReasonKey.URL_HTTPS_GENERIC to "লিংকটি HTTPS-এ আছে, তবুও তথ্য দেওয়ার আগে বানান ভালোভাবে যাচাই করুন।",
            ReasonKey.MSG_URGENCY to "এই মেসেজটি আতঙ্ক বা তাড়াহুড়ো তৈরি করছে (যেমন আজই অ্যাকাউন্ট বন্ধ হবে বা ২ ঘণ্টায় যাচাই করুন)।",
            ReasonKey.MSG_SENSITIVE_DATA_REQUEST to "এতে OTP, UPI PIN, ATM PIN, CVV বা পাসওয়ার্ডের মতো গোপন তথ্য চাওয়া হয়েছে।",
            ReasonKey.MSG_REMOTE_ACCESS_APP to "এতে স্ক্রিন শেয়ার বা AnyDesk / TeamViewer অ্যাপের কথা বলা হয়েছে। প্রতারকরা এগুলো দিয়ে টাকা সরিয়ে নেয়।",
            ReasonKey.MSG_FAKE_REWARD_OR_REFUND to "এতে রিফান্ড, ক্যাশব্যাক, লটারি বা পুরস্কারের লোভ দেখানো হয়েছে।",
            ReasonKey.MSG_FAKE_KYC_OR_BANK_IMPERSONATION to "এটি KYC, বিদ্যুৎ বিল কাটা, সিম বন্ধ বা ব্যাংক/পুলিশের ব্যবস্থার দাবি করছে।",
            ReasonKey.MSG_CONTAINS_SUSPICIOUS_LINK to "এই মেসেজের ভেতরে একটি সন্দেহজনক লিংক রয়েছে।",
            ReasonKey.MSG_CONTAINS_LINK to "এই মেসেজে একটি ওয়েব লিংক আছে। ক্লিক করার আগে প্রেরককে যাচাই করুন।",
            ReasonKey.MSG_NO_RED_FLAGS to "প্রতারণার স্পষ্ট কোনো শব্দ পাওয়া যায়নি, তবুও অচেনা প্রেরকের ব্যাপারে সতর্ক থাকুন।",
        ),
        nextStepTexts = mapOf(
            NextStepKey.SAFE_UPI_VERIFY_PAYEE to "ঠিক মনে হচ্ছে, তবুও টাকা দেওয়ার আগে নাম ও অঙ্ক দেখে নিন। টাকা পেতে শুধু নিজের UPI অ্যাপ চেক করুন।",
            NextStepKey.SAFE_LINK_CHECK_DOMAIN to "বড় কোনো সতর্কতা পাওয়া যায়নি। তবুও অচেনা লিংকে OTP বা UPI PIN কখনো দেবেন না।",
            NextStepKey.SAFE_MSG_STAY_ALERT to "ঠিক মনে হচ্ছে, তবে OTP বা PIN দেবেন না এবং পাওয়া টাকা নিজের UPI অ্যাপে মিলিয়ে নিন।",
            NextStepKey.CAUTION_VERIFY_BEFORE_ACTING to "এখনই ক্লিক বা পেমেন্ট করবেন না। আগে সরাসরি ব্যাংক বা অফিসিয়াল অ্যাপ থেকে নিশ্চিত হোন।",
            NextStepKey.HIGH_RISK_UPI_NEVER_PIN to "থামুন! স্ক্যান করবেন না বা UPI PIN দেবেন না। মনে রাখবেন: টাকা পেতে কখনোই QR কোড বা PIN লাগে না।",
            NextStepKey.HIGH_RISK_LINK_DO_NOT_OPEN to "এই লিংকটি একদমই খুলবেন না বা কোনো অ্যাপ ইনস্টল করবেন না। মুছে ফেলুন ও নম্বর ব্লক করুন।",
            NextStepKey.HIGH_RISK_MSG_IGNORE_BLOCK_1930 to "উত্তর দেবেন না, লিংকে ক্লিক করবেন না, OTP/PIN দেবেন না। নম্বর ব্লক করুন। টাকা চলে গেলে সাথে সাথে 1930-এ কল করুন।",
            NextStepKey.EMPTY_INPUT to "আগে একটি QR কোড স্ক্যান করুন বা মেসেজ/লিংক পেস্ট করে 'যাচাই করুন'-এ ট্যাপ করুন।",
        ),
        riskVerdictSpoken = mapOf(
            RiskLevel.SAFE to "ঠিক মনে হচ্ছে, তবুও সাবধানে যাচাই করুন",
            RiskLevel.CAUTION to "সতর্ক থাকুন। আগে ভালো করে যাচাই করুন",
            RiskLevel.HIGH_RISK to "উচ্চ ঝুঁকি। প্রতারণার সতর্কতা",
        ),
    )
}
