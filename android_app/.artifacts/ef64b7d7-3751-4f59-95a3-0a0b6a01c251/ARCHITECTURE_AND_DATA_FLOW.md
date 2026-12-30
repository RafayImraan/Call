# ARCHITECTURE_AND_DATA_FLOW.md

## 1. System Architecture Overview
CallGuard AI follows an on-device, zero-cloud architecture designed around modular background services and local risk evaluation.

## 2. Data Flow Pipeline
1. **Audio Acquisition:** `LiveGuardService` captures speakerphone audio via `SpeechRecognizer`.
2. **Preprocessing:** `AudioPreprocessor` applies echo cancellation and noise suppression.
3. **Intent Evaluation:** `RollingLiveGuardEvaluator` and `LocalRiskDetector` analyze transcribed text against local threat dictionaries and negation rules (<15ms latency).
4. **Defense Trigger:** `AlertDispatcher` fires custom waveform haptics (`Haptics`), high-priority alarm notifications (`PRIORITY_MAX`), and floating warning overlays (`ScamOverlayManager`).
5. **Secure Storage:** Incident summaries are exported locally via `ScamAuditExporter` and encrypted via `SecureAuditDatabase`.
