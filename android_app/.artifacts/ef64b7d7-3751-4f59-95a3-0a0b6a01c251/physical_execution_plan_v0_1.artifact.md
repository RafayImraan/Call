# CallGuard AI: Physical Device Execution Plan v0.1

This document codifies the principal security architect's enforced execution order, evidence package structure, and strict pass/fail criteria for physical hardware validation.

## Enforced Execution Order
1. **Device & Audio Feasibility (GAP-01):** Raw mic, NS-only, AEC-only empirical testing on physical devices (measuring caller intelligibility, false suppression, SNR).
2. **Android Lifecycle Feasibility (GAP-02):** FGS-01 to FGS-05 validation across Android versions and OEMs.
3. **Offline ASR Verification (GAP-03):** Airplane mode, DNS/network interception audit ensuring zero silent cloud fallback.
4. **Risk Engine & Speaker Attribution (GAP-02/06):** Overlapping speech, code-switching, and unknown speaker state handling.
5. **Security Verification (GAP-04):** Keystore key protection, exported log security, and threat modeling.
6. **Battery & Closed Beta (GAP-05):** Idle vs active drain profiling and usability pilot.

---

## Standard Evidence Record Format (Mandatory for Every Test Run)
- **Test ID:** Unique identifier (e.g., DSP-01, FGS-02)
- **Build:** Git commit SHA and APK hash
- **Device:** Exact model and OEM (e.g., Infinix X6853)
- **Environment:** Android OS build, permissions, battery settings
- **Configuration:** DSP settings, ASR model version
- **Input:** Dataset version and test-case ID
- **Expected vs. Actual:** Defined expected behavior vs. measured result
- **Status:** [PASS / FAIL / BLOCKED / NOT RUN]
- **Evidence:** Logcat snippets, reproduction steps
