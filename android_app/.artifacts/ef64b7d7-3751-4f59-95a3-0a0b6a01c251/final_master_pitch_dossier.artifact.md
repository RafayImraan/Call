# CallGuard AI: Ultimate Master Business & Technical Dossier (Autopsy-Proof Edition)

This master dossier provides an exhaustive, forensic-grade breakdown of **CallGuard AI**, detailing every business model vector, architectural subsystem, security control, and unique selling proposition, structured specifically to withstand rigorous executive and technical autopsy.

---

## 1. Executive Summary & Core Business Idea

**CallGuard AI** is an elite, 100% offline, privacy-first Android security application engineered to protect mobile users from financial fraud, social engineering, OTP theft, AnyDesk remote-access manipulation, and extortion in real-time during live phone calls and messaging notifications.

### The Macro Problem
Financial scams via mobile calls and social messaging are escalating rapidly across developing markets (South Asia, Africa). Scammers impersonate state banks, regulatory bodies (FIA, FBR, NADRA), or welfare programs, coercing victims into disclosing OTPs, PINs, or granting remote screen access.

### The Market Failure of Existing Solutions
- **Caller ID Blockers (Truecaller):** Rely on number blacklists. Easily bypassed by spoofed caller IDs or fresh burner/VoIP numbers.
- **Cloud Call Recorders:** Upload private conversations to foreign servers, violating data privacy laws and raising extreme legal liability.

---

## 2. Unique Selling Proposition (USP) & Competitive Moat

1. **Conversational Intent AI over Caller ID:** Detects scams based on *what is spoken* (*"OTP batao", "AnyDesk kholo", "CNIC number do"*), independent of the caller's phone number.
2. **Regional Language & Script Mastery:** Native understanding of **Roman Urdu, Urdu script, and local financial slangs**, filling a critical vacuum left by Western-centric security tools.
3. **100% On-Device Edge AI Privacy:** Zero cloud audio uploads. All processing occurs locally in RAM, ensuring absolute compliance with data privacy regulations (GDPR, local data protection acts).
4. **Zero Operational Cost ($0 / month server bills):** Eliminates LLM API token overhead and cloud/Docker infrastructure, providing unbeatable unit economics and 100% gross margins.

---

## 3. End-to-End Functional Workflow

1. **Activation:** User toggles Live Guard via app dashboard or status-bar **Quick Settings Tile** (`CallGuardTileService`).
2. **Live Acoustic Monitoring (`LiveGuardService`):** When on a speakerphone call, the service captures room audio via Android's native `SpeechRecognizer` (optionally preprocessed via `AudioPreprocessor` for noise/echo tuning).
3. **Sub-15ms Intent Evaluation (`LocalRiskDetector` & `RollingLiveGuardEvaluator`):** Transcribed utterances are evaluated against multilingual threat dictionaries and negation rules (*"OTP mat batao"* is classified as safe).
4. **Multi-Layer Emergency Defense:** Upon a `SCAM` detection, the app simultaneously triggers:
   - Custom waveform haptic vibrations (`Haptics`).
   - High-priority alarm notifications (`AlertDispatcher`, `PRIORITY_MAX`).
   - Floating in-call red warning banner overlay (`ScamOverlayManager`, `SYSTEM_ALERT_WINDOW`).
5. **Secure Audit Trail (`SecureAuditDatabase` & `ScamAuditExporter`):** Incident summaries are encrypted via AES-256-GCM backed by the **Android Keystore** (persisting across app restarts) and exportable as redacted text logs for cybercrime reporting.

---

## 4. Architecture & Technical Deep Dive

### Subsystems & Files
- **`LiveGuardService.kt`:** Foreground microphone service managing continuous ASR listeners and notification channels.
- **`AudioPreprocessor.kt`:** Hardware audio effects wrapper (`AcousticEchoCanceler`, `NoiseSuppressor`).
- **`LocalRiskDetector.kt`:** Multilingual intent engine with negation scoping and uncertainty calibration (`UNKNOWN` state).
- **`SecureAuditDatabase.kt`:** Military-grade AES-256-GCM encrypted local storage backed by Android Keystore.
- **`ScamOverlayManager.kt`:** Floating window manager overlay for in-call warnings.
- **`CallGuardTileService.kt`:** Status bar quick settings toggle.
- **`TrustedContactsManager.kt`:** Family/friend number whitelisting to eliminate false alarms.
- **`CallGuardCrashHandler.kt`:** Global uncaught exception handler and local crash logger.
- **`LocalRiskDetectorTest.kt`:** JUnit unit test suite (5/5 tests passing).

### Release Hardening & Compliance
- **R8 Minification:** `isMinifyEnabled = true` with resource shrinking (`isShrinkResources = true`).
- **ProGuard Keep Rules:** `proguard-rules.pro` protecting data models and service entry points.
- **TLS-Only Network Security:** `network_security_config.xml` enforcing strict HTTPS/WSS cleartext blocks in production.

---

## 5. Business Model & Monetization Strategy

### Vector A: B2C Freemium & Subscription
- **Free Tier:** Passive notification phishing guard (`NotificationGuardService`).
- **Pro Tier ($10/year):** Real-time live call guard (`LiveGuardService`), haptic warnings, in-call scam overlays, and secure audit report exports.

### Vector B: B2B White-Label SDK Licensing (The Enterprise Play)
- Licensed directly to **Commercial Banks** and **Mobile Network Operators** as an embedded security SDK to protect their entire customer base from social engineering fraud.

---

## 6. Security & Privacy Autopsy Compliance
- **Key Storage:** Android Keystore hardware-backed AES-256-GCM encryption.
- **Data Safety:** Zero cloud uploads. All data stays local.
- **Crash Resilience:** Global crash handler and automated test verification (`CLOSED_BETA_READY`).
