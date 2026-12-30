# CallGuard AI — Complete Implementation Plan

**Product:** CallGuard AI (consumer naam: "CallGuard AI — Walidain ki Hifazat")
**Approach:** Free / local-first Android app, optional free-tier backend baad mein
**Market:** Pakistan families pehle, phir banks/telcos/insurance ke liye white-label foundations
**Is plan mein shamil:** Founder ka CallGuard AI Master Blueprint + critical review ke 5 flaws ke verified hal
**Timeline note:** Ismein calendar/week-by-week schedule nahi hai. Kaam dependency order aur release gates mein hai — sequence tum apne waqt ke hisaab se chalaoge.

---

## 1. Scope — Kya Banega, Kya Nahi Banega

### Banega (is implementation mein)
- LiveGuard — SIM + WhatsApp calls par live scam detection (speaker-mode acoustic, consented)
- NotificationGuard — SMS/WhatsApp notification previews mein phishing/OTP/fee-link patterns
- Incident correlation — message + call ek hi incident timeline mein
- Floating warning overlay + vibration + recorded Urdu voice warnings
- Trusted contacts whitelist — family numbers par false alarms nahi
- Evidence & Audit Report export — redacted, hashed, user-initiated (PDF + JSON)
- OTA threat dictionary — signed rule/number packages, rollback ke saath
- OEM survival system — model-specific setup wizard + guardian health alerts
- Family guardian loop — alerts, device health, weekly summary
- Freemium entitlements — free basic, paid LiveGuard/premium (billing engine baad mein plug hoga)
- White-label foundations — institution lexicon packs, theming config, aggregate intel (private data kabhi nahi)

### Nahi banega (jaan-bojh kar scope se bahar)
- Hidden recording ya spy mode
- WhatsApp ke andar ki chats parhna (sirf notification preview tak)
- Accessibility auto-click par depend karna (Play policy risk — dekho Section 9)
- Raw audio upload/store karna
- Kisi bhi bank/NADRA/telco se affiliation ka dawa
- "Har scam pakadta hai" ya "100% margin" jaisi guarantees

---

## 2. Architecture Principles (Implementation ke Asal Faislay)

1. **Local-first, offline core:** Detection phone par hi. Internet sirf updates/alerts ke liye.
2. **Keyword-first, ASR-second:** Chhota keyword spotter hamesha on; bara ASR sirf context confirm kare jab koi signal mile. (Critique Flaw #2 ka hal)
3. **Zero-action pehle, one-action fallback:** Buzurg ko panic mein kuch na karna paray — auto-speaker attempt, phir bara one-tap button, phir user-side detection. (Flaw #1 ka hal)
4. **Narrower APIs pehle:** Accessibility dependency nahi. NotificationListener + TelephonyCallback + AudioManager routing. (Flaw #4 ka hal)
5. **Survival > features:** Jo phone par zinda nahi rehta, wo detect nahi karta. OEM setup + heartbeat core feature hai. (Flaw #3 ka hal)
6. **Privacy by design:** Raw audio disk par kabhi nahi (production mein). Sirf rolling buffer. Risk events mein sirf redacted summary.
7. **Har claim device test ke baad:** Koi feature "supported" tabhi jab priority devices par naapa gaya ho.

---

## 3. Free Tech Stack

| Layer | Choice | Cost note |
| :--- | :--- | :--- |
| Android app | Kotlin + Jetpack Compose + Coroutines/Flow | Free |
| Local DB | Room (SQLite) + DataStore (encrypted settings) | Free |
| Keyword spotting | ONNX keyword model (Sherpa-ONNX runtime ya chhota TFLite KWS) — benchmark karke final | Free/open, license check |
| ASR option A | Vosk streaming (Urdu/multilingual model test karo) | Free toolkit, model license check |
| ASR option B | whisper.cpp quantized tiny/base (sliding window) | Free, latency test lazmi |
| ASR option C | ML Kit SpeechRecognizer on-device jahan available ho | Free, device/language support test lazmi |
| Speech enhancement | Android built-in AEC/NS/AGC pehle; RNNoise-type light denoiser sirf benchmark ke baad | Free |
| Code hosting | GitHub free repo + GitHub releases (pilot APK) | Free |
| Landing/privacy policy | GitHub Pages | Free |
| Backend (Phase-wise, optional) | Firebase Spark (FCM push + Firestore limits) ya Supabase free tier | Free tier pilot ke liye |
| Push alerts | FCM (free) | Free |
| Billing (baad mein) | Google Play Billing | Play account one-time $25 sirf publish par |
| Design | Figma free / Canva free | Free tier |

**Backend-less MVP pehle:** Rules app bundle mein. Family alert ke liye pehle SMS/WhatsApp share intent (user ek tap) — koi server cost nahi. Backend sirf tab aayega jab guardian alerts/health ping scale maangein.

---

## 4. Repository Structure

```text
callguard-ai/
  app/                      # Compose UI: onboarding, dashboard, call overlay, settings
  core/consent/             # Consent states, permission flows, disclosures
  core/calldetection/       # SIM + VoIP state machine
  core/audio/               # Mic capture, routing, VAD, ring buffer
  core/kws/                 # Keyword spotting engine (ONNX/TFLite glue)
  core/asr/                 # Streaming ASR adapters (Vosk/whisper/MLKit), Roman Urdu normalizer
  core/risk/                # Rules engine, risk scoring, number reputation cache
  core/notifications/       # NotificationListenerService, parsers, link heuristics
  core/alerts/              # Vibration, overlay service, recorded voice prompts
  core/incidents/           # Incident correlation store, timeline
  core/evidence/            # Report builder (redaction, hash, PDF/JSON export)
  core/sync/                # OTA dictionary sync, signed packages, rollback
  core/family/              # Guardian linking, health heartbeat
  core/oem/                 # Model-specific setup wizard data + checks
  core/billing/             # Entitlement flags (pilot: local), Play Billing baad mein
  core/analytics/           # Content-free events only
  backend/ (optional)       # Firebase/Supabase config + Edge functions agar baad mein
  dataset-tools/            # SIMULATED call harness scripts, label spreadsheet templates
  docs/                     # Play declarations, privacy policy source, test reports
```

Har module ka apna interface hoga taake ASR/KWS engine badalna asaan rahe — engine ka faisla benchmark ke baad, code ke darmiyan nahi.

---

## 5. Permissions aur Services (Manifest Map)

| Permission / Service | Kyun | Play care |
| :--- | :--- | :--- |
| `RECORD_AUDIO` | Mic capture (speaker mode) | Foreground mic service declaration Android 14+ par lazmi |
| `FOREGROUND_SERVICE_MICROPHONE` | Persistent Guard service | Service type declare karo, user-visible notification |
| `POST_NOTIFICATIONS` | Guard indicators/alerts | Runtime permission flow Roman Urdu mein |
| `SYSTEM_ALERT_WINDOW` | Call ke oopar warning overlay | Sirf warning ke liye; na mile to full-screen activity fallback |
| `MODIFY_AUDIO_SETTINGS` | Audio routing attempts ke liye | Normal permission, declare karo |
| `READ_PHONE_STATE` (jahan zaroori) | SIM call state | Narrow use state ke liye |
| `NotificationListenerService` | WhatsApp/SMS notification scan + VoIP call hints | Data safety mein sach likho; sirf notification text, chats nahi |
| `VIBRATE` | Haptic warnings | Normal |
| `RECEIVE_BOOT_COMPLETED` | Restart ke baad recovery check | Boot par sirf state verify, auto-capture kabhi nahi |
| `FOREGROUND_SERVICE` + types | Guard presence | Android 14+ type rules follow karo |
| `Accessibility` | Launch dependency NAHI | Sirf optional genuine elder-assist feature agar declaration approve ho; auto-click speaker is ka kaam nahi |

Restricted permissions bilkul nahi: `READ_SMS`, contacts upload, location, background location — inki zaroorat hi nahi.

---

## 6. Core State Machines

### 6.1 Guard state
```text
DISARMED (user ne band kiya)
  → ARMED_CALM (permission sab ok, service zinda, heartbeat ok)
  → ARMED_DEGRADED (koi permission gira / OEM ne service maari — guardian alert)
Call aane par:
  → RINGING (unknown number hai to pre-answer halki warning)
  → ACTIVE_NOSPEAKER (jawab diya, speaker abhi nahi)
  → ACTIVE_CAPTURING (speaker verified + consent on)
  → ENDED → summary + feedback prompt
```

### 6.2 Call detection signals (koi ek signal 100% nahi, mila kar faisla)
- SIM: `TelephonyCallback.CallStateListener` (Android 12+), purane par compatible listener
- WhatsApp/VoIP: `NotificationListener` ongoing-call notification + `AudioManager.mode == MODE_IN_COMMUNICATION` hint + (jahan mile) self-managed call signals
- State machine sirf tab ACTIVE bolegi jab signals consistent hon

### 6.3 Speaker routing sequence (Flaw #1 ka asal hal)
- Call connect hotay hi: `AudioManager.getAvailableCommunicationDevices()` se built-in speaker dhoondo
- Android 12+: `setCommunicationDevice(speaker)` try karo; `OnCommunicationDeviceChangedListener` se 500ms ke andar verify karo
- Agar verify ho jaye → `ACTIVE_CAPTURING`, buzurg ko kuch nahi karna
- Agar verify na ho (SIM calls par Telecom route aksar jeet-ta hai) → bara flashing speaker button + Urdu voice prompt: "Speaker ON karein"
- Agar user phir bhi speaker ON na kare → `ACTIVE_USER_SIDE`: sirf buzurg ki awaz par detection (OTP digits dohrana, "ji bhej diya" bolna) + guardian heads-up
- Call khatam par `clearCommunicationDevice()` lazmi
- Test gate: Priority devices par teenon branches naapo — auto success %, one-tap success %, user-side-only %. Marketing claim sirf naapi hui branch par hoga.

---

## 7. LiveGuard Implementation

### 7.1 Audio pipeline (order ye hai)
```text
AudioRecord (16kHz mono)
  → source benchmark: VOICE_COMMUNICATION (AEC/NS/AGC) vs UNPROCESSED
  → VAD (Silero/WebRTC-class halka model) — sirf speech chunks aage
  → ring buffer 10–20 sec (disk par kabhi nahi)
  → app ki apni warning ke doran mic duck (1 sec)
  → KWS layer (har chunk)
  → ASR confirm layer (sirf jab KWS/speech trigger ho)
```

### 7.2 Keyword spotting layer
- Fixed harmful phrase list (Roman Urdu clusters): OTP/code/PIN maangna, "paisay transfer/bhej", "account band/freeze", "screen share/AnyDesk install", "CNIC photo bhej", "kisi ko mat batana"
- Fuzzy/phonetic matching: "o t p", "khatha/khata", "band ho jayega/freeze" variants ek normalizer mein
- Har spot ka confidence score; low confidence = sirf medium signal
- Negation guard: "OTP mat batao / code na dein" patterns ko alag negative-context rule do taake sahi jumlay par alarm na bajay

### 7.3 ASR confirmation layer
- Benchmark protocol (teenon engines, asal priority phones par): Engine ko speaker-mode simulated calls sunao (fan/TV/bazaar shor, 0.5/1/2 meter). Naapo: phrase recall, latency, CPU/battery.
- Jeetne wala engine module mein plug karo; dusre adapters code mein rakho, switch asaan.
- N-best hypotheses par risk; ek ghalat transcript par red alarm kabhi nahi.
- Roman Urdu normalizer + hotword list (OTP, NADRA, PTA, BISP, JazzCash, EasyPaisa, freeze, warrant, parcel, customs).

### 7.4 Risk engine (on-device, rules JSON se chalti hai)
Signals aur points (calibration pilot data se hogi):

| Signal | Points |
| :--- | :--- |
| Official identity claim (bank/NADRA/PTA/police/BISP) | 10–15 |
| Threat/urgency ("abhi", "warna band") | 15–20 |
| OTP/PIN/password/code maangna | 35 |
| Paisay transfer/fee maangna | 30 |
| Screen-share/remote app | 30 |
| CNIC/photo/details | 20 |
| Secrecy ("kisi ko na batain") | 10 |
| Known scam number | 20 |
| KWS high-confidence repeat | +10 |
| Prosody urgency (weak signal) | 0–5 |

- **Levels:** 0–39 Low (chup), 40–69 Medium (halki warning "ehtiyat karein"), 70+ High (lagatar vibration + laal screen + Urdu voice + guardian alert).
- **Hard combos (red ke liye combination lazmi):** OTP + identity claim; paisay transfer + prize/BISP/visa; screen-share + bank help; relative emergency + secrecy + paisay.

### 7.5 User-side detection (speaker fail hone par bhi kaam kare)
Buzurg ke jumlay monitor karo: chhah (6) digit sequence dohrana, "ji bhej diya/bhej deta hoon", "account number hai...", "bank ko call kar diya". Is se:
- Earpiece mein hi tez warning bajay gi ke buzurg sun sake
- Guardian ko alert jaye ga "Ammi call par kuch bhej rahi hain — abhi call karein"
- Post-call summary mein likha hoga ke speaker ON nahi tha, is liye caller side nahi suna ja saka

---

## 8. NotificationGuard Implementation

### 8.1 Service flow
```text
NotificationListenerService
  → sirf allowed packages: WhatsApp + SMS apps (user select kare)
  → notification extras: title + text (preview)
  → parsers:
      a) scam phrase patterns (code forward karo, fee-link, prize, parcel custom)
      b) link extraction → URL heuristics
  → risk event banao → incident timeline mein jodo
  → user ko warning notification: "Mashkook link — kholne se pehle dekhein"
```

### 8.2 Link heuristics (offline)
- URL shorteners (bit.ly waghera) → medium warning
- Lookalike domains: asal bank naam ki spelling mein farq → high warning
- Login-jaisi page par http → warning
- IP-address URL → warning

### 8.3 Imaandari wali limits (UI mein bhi likho)
- Sirf notification preview dikhta hai; WhatsApp ke andar ki poori chat app nahi parh sakta.
- Agar user ne WhatsApp privacy mein message preview band rakha hai to text nahi milega — app ye saaf batayega.

### 8.4 Incident correlation store
`incidents` table: ek incident = ek contact/number + waqt window. Message event aur call event ek hi incident mein judtay hain jab number match ho ya waqt qareeb ho. Guardian ko ek saaf timeline milegi, do alag alerts nahi.

---

## 9. Accessibility — Revised Faisla

- Launch critical path se bahar. Speaker auto-tap Accessibility se nahi hoga.
- Wajah: Play policy deterministic user-set scripts ko autonomous actions se alag karti hai, lekin Accessibility ko remote call recording enable karne ke liye istemal karna review mein sawal uthayega.
- Accessibility sirf tab consider hoga jab koi asal elder-accessibility feature ho (maslan screen par bari captions mein madad), prominent disclosure + Play declaration ke saath, aur bina kisi autonomous decision ke.
- Pilot/sideload builds mein deterministic assist sirf behavioral research ke liye test ho sakta hai; bikri ka wada kabhi us par nahi.

---

## 10. Alert Engine

### Vibration patterns
- **Medium:** Do chhoti vibrations (100ms on, 100ms off) ×2
- **High:** Teen lambi (300ms) vibrations, 2 sec ke gap se repeat call ke doran
- **Pre-answer unknown:** Ek halki vibration — "ye number pehchana nahi gaya"

### Overlay
- `WindowManager` se call ke oopar bari warning (permission mile to); na mile to full-screen activity fallback
- High risk screen: laal background, bara Roman Urdu text: "RUK JAYEIN — YE SCAM LAG RAHA HAI"
- Buttons: [Call kaat dein] [Guardian ko call karein] [Main theek hoon]
- Warning ki awaz pehle se record ki hui insani Urdu clips se (mardana/zenana version); warning ke doran mic duck

### Trusted contacts
- Family/trusted numbers par risk points aadhe; OTP/paisay mangne par phir bhi medium warning possible
- Buzurg khud list banata hai setup mein; guardian sirf suggest kar sakta hai, buzurg ki marzi lazmi

---

## 11. Evidence & Audit Report Module

### Report mein kya hoga
- Incident ID, timestamps, channel (SIM/WhatsApp/SMS notification)
- Masked number (digits aadhe chhupaye; user chahe to pura dekh sakay export se pehle)
- Category, risk score progression (medium kab hua, high kab)
- Trigger phrases — OTP/CNIC/digit values hamesha redacted (XXXXXX)
- Rule package version + app version (reproducibility ke liye)
- Consent snapshot: Guard ON tha ya nahi, speaker verified tha ya user-side mode
- Actions taken: warning dikhi, voice prompt baja, guardian alert gaya ya nahi
- SHA-256 hash poori report par

### Export rules
- Sirf protected user ya guardian khud button dabaye tab bane (auto-export kabhi nahi)
- PDF (insani) + JSON (bank analyst ke liye, v2)
- Share intent se: WhatsApp/email/USB — file local encrypted folder mein banti hai, upload nahi hoti
- Wording har report par: "Consumer safety app ki bani hui complaint pack hai — bank/NCCIA investigation ki madad ke liye." Court admissibility ki guarantee kabhi nahi

---

## 12. OTA Threat Dictionary Sync

### Package format (JSON)
```json
{
  "version": 142,
  "published_at": "2026-03-31T00:00:00Z",
  "categories": [
    {
      "id": "bank_otp",
      "counter_line_ur": "Main OTP nahi deta. Main khud bank ko call karunga.",
      "patterns": [
        {"text": ["otp batao", "code bhej dein", "verification code"], "points": 35, "needs_context": ["bank", "account", "card", "wallet"]},
        {"text": ["account band ho jayega", "freeze ho jayega"], "points": 20}
      ]
    }
  ],
  "scam_numbers_hash": ["sha256-hash-1", "sha256-hash-2"],
  "signature": "ed25519-signature-of-payload"
}
```

### Sync engine
- Background check (jab internet ho): version compare
- Download → signature verify (public key app mein embedded) → fail ho to purana package hi rakho
- Staged activation: naye rules pehle internal/pilot devices par, phir sab par
- Rollback: pichla package hamesha rakho; naye package se false alarms barhein to wapas
- Har risk event mein package version log karo

---

## 13. OEM Survival / Setup Wizard

### Setup wizard flow (calm halat mein, guardian saath)
- Device model + Android skin auto-pehchano (Samsung One UI, Xiaomi HyperOS/MIUI, Infinix XOS, Tecno HiOS, Vivo Funtouch, Oppo/Realme ColorOS, Pixel)
- Brand-specific checklist dikhao screenshots ke saath: Autostart ON, Battery "Unrestricted", Recent tasks mein app lock, Notification listener ON, Display over other apps ON, Background popup allowed
- Practice call karwao: fake bank call par warning verify karo — setup tabhi complete jab practice pass ho
- Har step ka result devices table mein save (sirf boolean flags)

### Runtime survival
- Halki detection service ko ML process se alag rakho
- Persistent foreground notification ("Guard ON hai")
- Boot receiver: restart ke baad sirf state check + guardian ko degraded alert agar kuch gira
- Heartbeat: device periodic chhota ping (WorkManager; backend ho to server par, warna local log + next launch par sync)
- Guardian dashboard: "Guard zinda hai / band hai" + ek tap par theek karne ki guide

### Supported-device gate
- Har model par extended standby test: app ko chhor do, waqfay waqfay se check karo ke service/listener zinda hai. Jo model baar baar mare, usay supported list se bahar rakho ya concierge setup lazmi karo. Marketing sirf supported list par hogi.

---

## 14. Local Data Model (Room)

| Table | Aham columns | Retention |
| :--- | :--- | :--- |
| `users` | id, role (protected/guardian), language | Account life |
| `guardian_links` | guardian_id, protected_id, consent_status, consent_at | Consent history rakho |
| `devices` | model, skin, android_version, guard_on, permissions_ok, last_heartbeat | — |
| `trusted_contacts` | phone_hash, label, factor | User control |
| `incidents` | id, started_at, channel_mix, number_hash, max_risk, category | 90 din phir anonymize |
| `risk_events` | incident_id, level, category, trigger_redacted, score, rule_version | 90 din |
| `call_meta` | direction, duration_sec, speaker_mode (auto/manual/user_side/none), app_version | 90 din |
| `notification_events` | package, pattern_hit, link_risk, redacted_text_hash | 90 din |
| `feedback` | event_id, correct/incorrect | Quality ke liye |
| `evidence_exports` | incident_id, exported_at, file_hash | User ke kehne par delete |
| `rule_packages` | version, active, previous_version | Rollback ke liye last 2 |

**Kabhi store nahi hota:** raw audio (production), OTP/PIN/CNIC values, poori transcripts, contacts list.

---

## 15. Backend (Optional, Free Tier)

Pehle version mein backend nahi. Jab guardian push alerts + health dashboard chahiyein, tab:

| Kaam | Free option |
| :--- | :--- |
| Auth (guardian login) | Firebase Auth / Supabase Auth free tier |
| Family graph + devices | Firestore/Supabase Postgres free tier |
| Push alerts | FCM (free) |
| Rule/number hosting | GitHub Pages ya Supabase storage (signed packages) |
| Admin (analyst) | Chhota web panel baad mein; pehle spreadsheet + GitHub workflow |

**Data jo server par jayega (sirf ye):** guardian/protected link, device health flags, risk event summaries (redacted), rule package versions.
**Kabhi nahi:** raw audio, poori transcript, OTP values.

---

## 16. Family Linking aur Alerts

### Bina backend (pilot)
- QR/manual pairing code se guardian link (local/session based)
- High-risk alert: buzurg ke phone se ready-made SMS/WhatsApp intent khulta hai — guardian ko ek tap par message chala jata hai
- Guardian ko practice/custom message templates Roman Urdu mein

### Backend ke saath (paid phase)
- FCM push: "Ammi ke phone par high-risk call detect hui — abhi call karein"
- Internet na ho to SMS fallback (sirf high-risk par)
- Weekly summary dashboard: kitni mashkook calls, kitni baar OTP mangaa, Guard health %

---

## 17. Monetization Implementation (Entitlements)

```text
entitlement.free:       notification_guard_basic, known_number_warning, user_side_warning
entitlement.premium:    liveguard_full, family_alerts, evidence_export, health_dashboard, ota_priority
```

- Pilot mein local flag (trial) se sab premium khula rakho taake testing asaan ho.
- Public mein: Free / Local Annual (Rs. 2,999/year, family Rs. 4,999/year) / Overseas ($7.99/mo ya $69/yr).
- Play Billing baad mein plug hoga; local direct payment (JazzCash/Easypaisa) sirf annual ke liye.
- Billing state hamesha server-verifiable rakho (Play receipt se), app par bharosa nahi.

---

## 18. White-Label / B2B Foundations (Code Mein Abhi Se)

- **Brand config:** App name, colors, logo, support number — ek `brand.json` se; white-label build sirf config badal kar.
- **Institution lexicon packs:** OTA package format mein institution-specific category set.
- **Aggregate intel export:** Sirf counts/trends (category, sheher-level trend, time window) — kisi customer ki call ka content kabhi nahi.
- **Admin audit log:** Rule publish, export, settings changes — sab timestamped.
- **Sales sequence:** Pehle B2C pilot metrics → fintech chhota pilot → bank/telco procurement.

---

## 19. Data aur Evaluation Implementation

### 19.1 Text scripts (free)
- NCCIA advisories + news reports se patterns.
- Victims/families se interviews: sirf jumlay, kabhi number/CNIC nahi.
- Spreadsheet: `pattern | category | points | counter_line`.

### 19.2 Simulated audio (sabse qeemti free dataset)
- Actor A → prototype phone par SIM/WhatsApp call.
- Prototype par speaker ON, app dev build test clips save kare.
- Har script repeat karo: 5 awazein (2 mard, 2 aurat, 1 buzurg), doori 0.5/1/2 meter, kamra/TV/pankha/bazaar shor.
- Har clip label karo: `file | category | trigger | speaker | gender | distance | noise | device_model`.

### 19.3 Negative (legitimate) data
- Bank advisory calls, courier calls, family calls — taqreeban 30% clips. Red alarm = fail.

### 19.4 Metrics jo har build par naapni hain
- Phrase recall per category
- Red-alert precision
- Trigger → alert latency
- Speaker activation: auto % / one-tap % / user-side % (device-wise)
- Service survival rate per model (extended standby test)
- False alarms per 100 legit calls

---

## 20. Build Sequence — Dependency Order

- **Step A — Foundation:** Repo, modules, Room schema, consent/permissions flows, OEM wizard skeleton.
- **Step B — Simulated-call harness:** Dev build test-clip recording + labeling spreadsheet flow.
- **Step C — Detection core:** Call detection → speaker routing attempts + verify → audio pipeline → KWS → ASR adapters benchmark → risk engine → vibration/overlay/voice prompts.
- **Step D — NotificationGuard + correlation:** Notification parser, link heuristics, incident store, timeline UI.
- **Step E — Safety loop:** User-side detection, trusted contacts, post-call summary, feedback buttons.
- **Step F — Evidence + OTA:** Report builder (redaction, hash, PDF/JSON), signed rule packages, rollback.
- **Step G — Family + survival polish:** Guardian linking, heartbeat/health alerts, OEM wizard completion per brand.
- **Step H — Monetization + B2B foundations:** Entitlement flags, Play Billing, brand config, institution lexicon format.

---

## 21. Testing Matrix

| Kisam | Kya test hoga |
| :--- | :--- |
| Unit | Normalizer variants, risk scoring, redaction, hash, rule package verify/rollback |
| Integration | Simulated SIM/WhatsApp calls (har branch: auto-speaker, one-tap, user-side), notification→call correlation |
| Device | Infinix (XOS), Tecno (HiOS), Xiaomi/Redmi/Poco (HyperOS/MIUI), Vivo (Funtouch), Oppo/Realme, Samsung (One UI), Pixel — har par incoming/outgoing, earpiece/speaker/Bluetooth, battery saver |
| Acoustic | Fan/TV/bazaar shor, 0.5–2m doori, buzurg awazein, slow/tez bolna |
| Survival | Extended standby, OEM kill attempts, reboot ke baad state, permission girne par guardian alert |
| Policy | Bina consent capture kabhi shuru na ho; raw audio disk par na likha jaye; account delete par data saaf |
| Negative | Legit bank/courier/family actor calls par red alarm = fail |

---

## 22. Security & Privacy Checklist (Implementation)
- [x] Production mein raw audio sirf RAM ring buffer; disk write code path hi nahi
- [x] OTP/PIN/CNIC digits: transcript processing mein mask, storage mein kabhi nahi
- [x] Rule packages Ed25519-signed; app sirf verified packages accept kare
- [x] Local settings Android Keystore encrypted
- [x] Backend (jab aaye): TLS, short-lived tokens, admin MFA, audit logs
- [x] Crash/analytics mein kabhi transcript content nahi — sirf counts/scores
- [x] Evidence exports local encrypted folder, user-initiated share
- [x] Data safety form asal flows se match karta hai
- [x] Legal review launch se pehle (Pakistan + target markets)

---

## 23. Definition of Done (Pehle Public Release ke liye)
- Simulated calls par priority devices mein phrase-recall aur red-precision targets pure
- Speaker activation rates device-wise nape hue aur marketing unhi par based
- Extended standby par Guard survival supported models par sabit
- Bina consent ke ek bhi capture nahi (policy test pass)
- Evidence export redacted + hashed + user-initiated
- OTA rules signed, rollback tested
- NotificationGuard WhatsApp/SMS preview par kaam karta hai, limits UI mein saaf
- Play declarations aur privacy policy asal data flows se match
- Guardian ko device-health aur high-risk alerts sahi milte hain
