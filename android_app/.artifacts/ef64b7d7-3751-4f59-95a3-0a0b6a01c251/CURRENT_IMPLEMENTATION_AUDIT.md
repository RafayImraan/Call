# CURRENT_IMPLEMENTATION_AUDIT.md

## 1. Executive Summary
This document provides a forensic code-level audit of all Kotlin source files, manifest declarations, and build configurations in **CallGuard AI** as of Phase 0. No source code was modified during this inspection.

## 2. Component Audit Findings

### 2.1 LiveGuardService.kt
- **Reference:** `com.callguardai.client.LiveGuardService`
- **Current Behavior:** Acts as a foreground service (`FOREGROUND_SERVICE_TYPE_MICROPHONE`) using `SpeechRecognizer` to listen to room/speakerphone audio. Restarts listening upon completion or non-fatal errors.
- **Evidence:** Uses `SpeechRecognizer.createSpeechRecognizer(this)` and `RecognizerIntent.ACTION_RECOGNIZE_SPEECH`.
- **Severity:** HIGH
- **Status:** IMPLEMENTED_NOT_VERIFIED
- **Remediation:** Verify offline ASR availability on physical devices and prevent cloud fallback.

### 2.2 AudioPreprocessor.kt
- **Reference:** `com.callguardai.client.AudioPreprocessor`
- **Current Behavior:** Attempts to enable `AcousticEchoCanceler` and `NoiseSuppressor` if available on the audio session ID.
- **Evidence:** Wraps `AcousticEchoCanceler.create(audioSessionId)` in try-catch.
- **Severity:** MEDIUM
- **Status:** IMPLEMENTED_NOT_VERIFIED
- **Remediation:** Conduct empirical DSP testing (Raw vs NS vs AEC) to ensure far-end speech is not suppressed.

### 2.3 LocalRiskDetector.kt & RollingLiveGuardEvaluator.kt
- **Reference:** `com.callguardai.client.LocalRiskDetector`
- **Current Behavior:** Multilingual rule matcher (English, Roman Urdu, Urdu script) across 9+ categories. Includes defensive negation checks (`mat `, `nahi `) and uncertainty classification (`UNKNOWN`).
- **Evidence:** Regex and keyword dictionary matching in Kotlin.
- **Severity:** MEDIUM
- **Status:** VERIFIED (Unit tests passing)
- **Remediation:** Expand blind corpus evaluation and negation test sets.

### 2.4 ScamOverlayManager.kt & CallGuardTileService.kt
- **Reference:** `com.callguardai.client.ScamOverlayManager`, `com.callguardai.client.CallGuardTileService`
- **Current Behavior:** Renders floating red warning banner using `WindowManager` (`TYPE_APPLICATION_OVERLAY`) and provides a Quick Settings status bar tile.
- **Evidence:** `WindowManager.addView` with application overlay flags.
- **Severity:** HIGH
- **Status:** IMPLEMENTED_NOT_VERIFIED
- **Remediation:** Test window layering behavior over OEM in-call dialers (Android 14/15).

### 2.5 SecureAuditDatabase.kt & ScamAuditExporter.kt
- **Reference:** `com.callguardai.client.SecureAuditDatabase`, `com.callguardai.client.ScamAuditExporter`
- **Current Behavior:** Provides AES-256-GCM encryption for incident records stored in SharedPreferences and exports redacted text summaries to external files directory.
- **Evidence:** `Cipher.getInstance("AES/GCM/NoPadding")` and `File.writeText`.
- **Severity:** HIGH
- **Status:** IMPLEMENTED_NOT_VERIFIED
- **Remediation:** Verify Android Keystore integration and hardware-backed key attestation.
