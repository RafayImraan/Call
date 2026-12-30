# 02_architecture.md — Architecture & Data Flow

## 1. Class & Service Reference
- `MainActivity`: Entry activity constructing programmatic UI, registering broadcast receivers, launching permission requests.
- `LiveGuardService`: Manages `SpeechRecognizer`, evaluates streaming transcripts via `RollingLiveGuardEvaluator`, posts broadcasts.
- `CallBridgeService`: Manages OkHttp WebSocket connection (`OkHttpCallSocketClient`) for backend alert synchronization.
- `NotificationGuardService`: Intercepts system notifications from messaging/dialer apps, classifies risk, and dispatches alerts.
- `CallGuardTileService`: Quick Settings tile toggling `LiveGuardService`.
- `SecureAuditDatabase`: AES-256-GCM encryption helper using Android Keystore.
- `ScamAuditExporter`: Plaintext text exporter for incident logs.

## 2. Data Flow Mermaid Diagram
```mermaid
sequenceDiagram
    participant User
    participant LiveGuardService
    participant LocalRiskDetector
    participant AlertDispatcher
    participant UI / Overlay / Haptics

    User->>LiveGuardService: Start Live Guard (Mic)
    LiveGuardService->>LocalRiskDetector: Transcribed Utterance
    LocalRiskDetector-->>LiveGuardService: Risk Assessment (SCAM / CAUTION / NORMAL / SAFE)
    alt Scam / Threat Detected
        LiveGuardService->>AlertDispatcher: Dispatch Alert Event
        AlertDispatcher->>UI / Overlay / Haptics: Trigger Haptics, Notification & ScamOverlayManager
    end
```

## 3. Dead Code, Unused Classes & Stubs
- `AudioPreprocessor.kt`: Object `AudioPreprocessor` defines `applyAudioEffects()` but is **never called** anywhere in `LiveGuardService` or the codebase. Status: `DEAD_CODE`.
- WebSocket backend integration in `CallBridgeService` and `MainActivity`: Functional, but requires an external WebSocket server (optional dev mode).
