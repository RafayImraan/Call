# PRODUCTION_BLOCKERS.md

## 1. Production Blockers (Phase 0 Audit Findings)
1. **Audio Capture Feasibility:** Unverified physical speakerphone capture across diverse OEMs.
2. **Offline ASR Isolation:** Unverified strict offline enforcement without cloud fallback.
3. **Android 14/15 Lifecycle Compliance:** Unverified background FGS behavior under OEM battery managers.
4. **Keystore Key Management:** Unverified hardware-backed key protection in `SecureAuditDatabase`.
