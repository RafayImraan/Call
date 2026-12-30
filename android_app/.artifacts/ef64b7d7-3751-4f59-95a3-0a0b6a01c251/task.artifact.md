# Task List: CallGuard AI — Complete Implementation Plan ("Walidain ki Hifazat")

- `[x]` Step A — Foundation & Infrastructure
  - `[x]` Task A.1: Initialize HifazatGuard foundation, Room database schemas, consent states, and OEM wizard skeleton
- `[x]` Step B — Simulated-Call Harness & Dataset Tools
  - `[x]` Task B.1: Implement dev-mode simulated-call harness and label spreadsheet logger
- `[x]` Step C — Detection Core & Telephony Engine
  - `[x]` Task C.1: Wire Call Detection state machine (SIM + WhatsApp hints), speaker routing verify, KWS + ASR confirmation adapters, and recorded Urdu voice prompts
- `[x]` Step D — NotificationGuard & Incident Correlation
  - `[x]` Task D.1: Implement notification parser, URL heuristics, incident store, and multi-channel timeline
- `[x]` Step E — Safety Loop & User-Side Fallback
  - `[x]` Task E.1: Implement user-side speech detection fallback, trusted contacts whitelist, and post-call summary feedback
- `[x]` Step F — Evidence & OTA Threat Dictionary Sync
  - `[x]` Task F.1: Build evidence report generator (redaction, SHA-256 hash, PDF/JSON) and signed OTA rule package sync with rollback
- `[x]` Step G — Family & OEM Survival Polish
  - `[x]` Task G.1: Build guardian device health heartbeat, emergency FCM/SMS alerts, and brand-specific OEM survival wizards (Infinix, Tecno, Xiaomi, Samsung)
- `[x]` Step H — Monetization & Release Hardening
  - `[x]` Task H.1: Implement entitlement flags, Play Billing integration, brand config, and verify release build
