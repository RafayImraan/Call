# 01_inventory.md — Repository Inventory

## 1. Full File Tree & Purpose
- `AndroidManifest.xml`: Declares application metadata, activities (`MainActivity`), services (`CallBridgeService`, `LiveGuardService`, `NotificationGuardService`, `CallGuardTileService`), receivers (`AlertReceiver`), and required permissions (`INTERNET`, `VIBRATE`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `SYSTEM_ALERT_WINDOW`, etc.).
- `AlertModels.kt`: Data class `AlertEvent`, `AlertParser` JSON parser, and `ForwardingStatusHelper`.
- `AlertReceiver.kt`: `AlertDispatcher` (posts high-priority alarm notifications and triggers haptics/overlay) and `AlertReceiver` BroadcastReceiver.
- `AudioPreprocessor.kt`: Unused helper object attempting `AcousticEchoCanceler` and `NoiseSuppressor`.
- `CallBridgeService.kt`: Foreground service managing OkHttp WebSocket connection to backend alert/transcript server with exponential backoff reconnects.
- `CallGuardCrashHandler.kt`: Global `Thread.UncaughtExceptionHandler` logging stack traces to local documents directory.
- `CallGuardTileService.kt`: `TileService` for Quick Settings status bar live guard toggle.
- `Haptics.kt`: Waveform and one-shot vibration effect generator.
- `LiveGuardService.kt`: Foreground service (`FOREGROUND_SERVICE_TYPE_MICROPHONE`) managing `SpeechRecognizer` speech-to-text loop.
- `LocalRiskDetector.kt`: Multilingual rule matcher (English, Roman Urdu, Urdu script) with uncertainty calibration and negation checks.
- `MainActivity.kt`: Programmatically constructed Material 3 card dashboard UI.
- `NotificationGuardService.kt`: `NotificationListenerService` monitoring incoming WhatsApp/SMS notifications for phishing/scam text.
- `ScamAuditExporter.kt`: Exports redacted incident reports as plaintext text files to external files directory.
- `SecureAuditDatabase.kt`: AES-256-GCM encrypted local storage backed by Android Keystore.
- `TrustedContactsManager.kt`: SharedPreferences-backed trusted phone number whitelister.
- `LocalRiskDetectorTest.kt`: JUnit 4 unit test suite (5 tests covering risk classification).
- `app/build.gradle.kts`: Gradle build configuration (Compile SDK 35, Min SDK 26, Target SDK 35, R8 minification enabled for release with ProGuard rules).
- `proguard-rules.pro`: ProGuard keep rules for data models and entry points.

## 2. Technical Stack & Configuration
- **Languages:** Kotlin 1.9+ / Java 17 bytecode compatibility.
- **Dependencies:** `androidx.core:core-ktx:1.15.0`, `androidx.activity:activity-ktx:1.9.3`, `com.squareup.okhttp3:okhttp:4.12.0`, `junit:junit:4.13.2`.
- **SDK Versions:** Min SDK 26, Compile SDK 35, Target SDK 35.
- **Git History Summary:** Single active branch containing the complete CallGuard AI client implementation. No remote upstream tracking configured in workspace.
