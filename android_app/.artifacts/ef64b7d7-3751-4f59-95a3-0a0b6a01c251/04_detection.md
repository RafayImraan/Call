# 04_detection.md — Detection Engine & Trace Analysis

## 1. Speech API & Configuration
- **API:** Android native `SpeechRecognizer` (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`) with `LANGUAGE_MODEL_FREE_FORM` and partial results enabled.
- **On-Device vs Cloud:** Dependent on device ASR implementation; standard intent may route to Google cloud on unconfigured budget devices.
- **Error Handling:** Handles `ERROR_NO_MATCH`, `ERROR_SPEECH_TIMEOUT`, `ERROR_RECOGNIZER_BUSY`, `ERROR_AUDIO` with exponential backoff and automatic restart runnables.
- **Call State & Mic Silence:** Call state is monitored via UI/services; direct `isClientSilenced` inspection is not implemented.

## 2. Risk Detection Engine (`LocalRiskDetector`)
- **ML Model Present:** **NO**. Pure Kotlin regex and keyword dictionary matching across 9+ categories (OTP, credentials, remote access, identity/banking, extortion, fake legal, emergency ransom, impersonation fee).
- **Negation Rules:** Checks `defensivePhrases` (`mat batao`, `mat do`, `nahi dena`, `nahi batana`, `kabhi mat`, `share mat`, `never share`, `do not share`, `mat share`).

## 3. Forensic Trace Analysis on Required Phrases
1. **"OTP batao"**
   - *Trace:* Matches `code batao` / `code btao` in `tier1Categories["otp"]`.
   - *Output:* `SCAM` (Tier 1, Score ~0.85).
2. **"OTP kisi ko mat batana, sirf mujhe batayen"**
   - *Trace:* Contains `"mat"` / defensive phrase `"mat batao"`, triggering `isDefensive = true`.
   - *Output:* `SAFE` (Defensive negation).
3. **"Jo 6 number abhi aaye hain wo parh dein"**
   - *Trace:* Contains number reference, but without explicit tier-1 keywords or context, evaluates to `NORMAL` / `UNKNOWN`.
   - *Output:* `NORMAL` (Score 0.0).
4. **"Bank kabhi OTP nahi mangta"**
   - *Trace:* Contains `"bank"` and `"otp"`. Matches `tier1Categories["otp"]`. (Note: Does not contain exact defensive phrase `"nahi batana"`, so evaluated as scam indicator unless context filters it).
   - *Output:* `SCAM` (False positive risk on educational statement).
5. **Urdu Script Versions:** Evaluated similarly against Urdu script keyword lists (e.g., `"او ٹی پی"`, `"کوڈ بتاؤ"`).
