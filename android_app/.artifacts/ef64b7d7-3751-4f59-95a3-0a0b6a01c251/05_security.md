# 05_security.md — Security & Privacy Audit

## 1. Encryption & Key Handling
- **Implementation:** `SecureAuditDatabase` uses AES-256-GCM encryption (`Cipher.getInstance("AES/GCM/NoPadding")`) backed by the **Android Keystore** (`AndroidKeyStore`, alias `CallGuardMasterKey`).
- **Storage:** Encrypted strings stored in SharedPreferences (`callguard_secure_audit`).
- **Plaintext:** Incident report text files exported via `ScamAuditExporter` are plaintext `.txt` files stored in external files directory.
- **Logs & Leaks:** `SensitiveTextRedactor` redacts CNICs, IBANs, phone numbers, credit card numbers, and PIN/OTP codes before snippet logging or dispatch.

## 2. Network Paths & Manifest Permissions
- **Network Paths:** WebSocket connection in `CallBridgeService` connecting to configurable server URL. Enforces TLS (`network_security_config.xml` sets `cleartextTrafficPermitted="false"` for release).
- **Permissions:** `INTERNET`, `VIBRATE`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MICROPHONE`, `SYSTEM_ALERT_WINDOW`, `BIND_NOTIFICATION_LISTENER_SERVICE`.
- **R8 / ProGuard:** Minification enabled (`isMinifyEnabled = true`), resource shrinking enabled (`isShrinkResources = true`), with explicit keep rules in `proguard-rules.pro`.
