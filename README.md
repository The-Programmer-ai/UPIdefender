# UPIdefender

**Team Visionary — University Prototype (Android / Kotlin)**

UPIdefender is a lightweight, offline-first Android companion app that helps small shopkeepers double-check suspicious UPI QR codes, payment links/messages, payment screenshots, and incoming credit notifications before handing over goods.

---

## Problem & Intended User

Small shopkeepers and street/counter vendors accept dozens of UPI payments under heavy time pressure. Scammers exploit this rush with:
- Fake or edited "Payment Successful" screenshots
- UPI **collect** or **mandate** requests disguised as payments to receive money
- Phishing links, APK download links, and urgent KYC/refund SMS or WhatsApp messages

UPIdefender is built for **small shopkeepers accepting UPI payments on modest Android devices**, prioritizing large high-contrast controls, minimal clutter, square legacy-style cards, and spoken alerts in regional languages.

---

## Implemented Features

### 1. QR Code, Link & Message Scam Analyzer
- **Screen:** `CheckLinkOrQrScreen.kt` + `analyzer/ScamAnalyzer.kt`
- Scans QR codes using **Google Play Services Code Scanner** (`play-services-code-scanner`)—no camera permission required.
- Accepts pasted clipboard text or **Android Share Sheet (`ACTION_SEND`, `text/plain`)** input directly from SMS/WhatsApp.
- Classifies inputs into `SAFE`, `CAUTION`, or `HIGH_RISK` across UPI URIs (`upi://pay`, `collect`, `mandate`), URLs, and text messages:
  - Detects UPI collect/mandate requests, suspicious notes, high/zero/invalid amounts, malformed VPAs, duplicate/mismatched parameters, and redirect URLs.
  - Flags non-HTTPS URLs, URL shorteners, `.apk` downloads, raw IPv4 hosts, lookalike/punycode domains, and risky TLDs.
  - Flags message urgency cues, OTP/PIN/CVV requests, remote-access app lures, fake reward/refund claims, and KYC/bank impersonation.
  - Extracts key fields (Payee Name, UPI ID, Amount, Transaction Note, Host/Link) with clear reasons and a recommended next step.

### 2. On-Device Screenshot Checker (OCR + Structure Validation)
- **Screen:** `CheckScreenshotScreen.kt` + `analyzer/ScreenshotValidator.kt`
- Pick an image via Android Photo Picker (`PickVisualMedia`) or capture a photo via `TakePicture` (`FileProvider` backed by app cache).
- Runs **on-device unbundled ML Kit Latin OCR** (`play-services-mlkit-text-recognition`).
- Extracts visible **Amount**, **Status** (`COMPLETED`, `PENDING`, `PROCESSING`, `FAILED`, `INITIATED`, `WAITING`, `UNKNOWN`), **12-digit UTR / Reference ID**, and **Date/Time**.
- Highlights missing fields and incomplete/failed statuses, displays an expandable raw OCR text view, and shows a prominent disclaimer banner.

### 3. Notification Listener Credit Log & Screenshot Cross-Check
- **Components:** `payments/PaymentNotificationService.kt`, `payments/PaymentLogRepository.kt`, `ui/screens/RecentPaymentsScreen.kt`
- Optional `NotificationListenerService` that listens for incoming payment credit alerts and **persists only notifications classified as incoming credits** (excluding collect/debit/failed/OTP text) locally in `SharedPreferences` (up to the latest 25 entries).
- **Recent Payments** screen displays logged credits with relative timestamps, optional sample/demo credit insertion for testing, and TTS readout of the latest credit.
- **Screenshot Cross-Check:** On `CheckScreenshotScreen`, when Notification Access is enabled and an amount is detected in the screenshot, the app checks for a matching real credit within the last **15 minutes** (excluding demo entries) and warns if none is found.

### 4. Multilingual UI (EN / HI / BN) + Native Android TTS
- **Components:** `i18n/Language.kt`, `i18n/AppStrings.kt`, `i18n/AnalyzerStrings.kt`, `tts/TtsManager.kt`
- Full in-app 1-tap switcher for **English (`en-IN`)**, **Hindi (`hi-IN`)**, and **Bengali (`bn-IN`)**, persisted locally.
- Uses **Android native `TextToSpeech`** (no cloud TTS API) to read aloud the safety checklist, emergency actions, analyzer verdicts, screenshot verdicts/missing-credit warnings, latest payment credit, and safety limits dialog.
- Handles missing/unsupported voice packs gracefully with a shortcut to device TTS voice installation settings.

### 5. Emergency Reporting & 3-Step Safe-Action Checklist
- **Components:** `ui/screens/HomeScreen.kt`, `ui/screens/ReportFraudSheet.kt`, `ui/components/SharedComponents.kt`
- Interactive **3-step safe-action checklist** directly on the home screen.
- **1-tap dial `1930`** (National Cyber Crime Helpline) via `ACTION_DIAL`.
- **1-tap open `https://cybercrime.gov.in`** via `ACTION_VIEW`.
- Dedicated **Report Fraud** bottom sheet and **About / Safety Limits** dialog with TTS readout.

---

## Tech Stack & Lightweight Architecture

- **Language:** Kotlin (`2.2.10`), targeting Java 11 bytecode
- **UI:** Jetpack Compose + Material 3 (`compose-bom:2025.12.00`), custom high-contrast legacy theme (deep blue, trust green, black-slate, square corners) with light and dark modes; dynamic Material You colors intentionally disabled for consistent safety semantics.
- **On-Device ML & Scanning:**
  - `com.google.android.gms:play-services-code-scanner:16.1.0` (unbundled QR scanner)
  - `com.google.android.gms:play-services-mlkit-text-recognition:19.0.2` (unbundled OCR via `com.google.mlkit.vision.DEPENDENCIES = barcode_ui,ocr`)
- **System Services:** `NotificationListenerService` + native Android `TextToSpeech`
- **Persistence:** Local `SharedPreferences` only (selected language and last 25 credit entries)
- **Zero External Backend:** All scanning, OCR, regex heuristics, notification matching, and speech run on-device. No server, database, analytics SDK, or user account is required.
- **Release Optimization:** R8 minification (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`) configured with keep rules in `app/src/main/keepRules/rules.keep`.

---

## Limitations & Safety Disclaimer

- **Guide Only — Not Proof of Payment:** QR/link analysis, OCR screenshot checks, and notification matching are heuristic aids only. A screenshot or notification alone cannot prove that money has settled in your bank account.
- **Always Verify in Your Official UPI / Bank App:** Confirm every credit in your own official UPI app or bank passbook/statement before handing over goods or services.
- **No PIN / OTP Collected:** UPIdefender never asks for, collects, stores, or transmits UPI PINs, OTPs, bank credentials, or account numbers.
- **OCR Accuracy:** Screenshot OCR depends on image clarity, lighting, and Latin-script layout; edited or spoofed screenshots can still look structurally valid.
- **Android 13+ Restricted Settings (Sideloaded APKs):** If you install the app via APK/sideloading on Android 13 or newer, **Notification Access** will initially be blocked as a *Restricted Setting*. To enable it:
  1. Open **Settings → Apps → UPIdefender**.
  2. Tap the **⋮ (three dots)** menu in the top-right corner and choose **Allow restricted settings**.
  3. Return to **Settings → Special app access → Notification access** and enable **UPIdefender**.
- **Voice Data Requirement:** Regional TTS (`hi-IN`, `bn-IN`) requires the corresponding voice pack to be installed on the device via Android's TTS engine settings.
- **Prototype Status:** Built as a university prototype by **Team Visionary**. Not affiliated with NPCI, RBI, or any bank/UPI provider.

---

## Build & Setup Instructions

### Prerequisites
- Android Studio (latest stable) or JDK 11+ with Android SDK configured
- Android device or emulator running **Android 7.0 (API 24) or higher** (`compileSdk` / `targetSdk`: 37)
- Google Play Services on the device for unbundled QR scanning and ML Kit OCR model download on first use

### Build Debug APK
```bash
./gradlew assembleDebug
```
On Windows PowerShell:
```powershell
.\gradlew.bat assembleDebug
```

The debug APK is generated at:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### Run Unit Tests
```bash
./gradlew testDebugUnitTest
```
