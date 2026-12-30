# 03_features.md — Features & Surface Area

## 1. UI Screens & Interactive Elements (`MainActivity`)
- **Header Card:** Displays app title and subtitle. Status: `WORKING`.
- **Live Call Guard Card:** Status badge, language selector buttons (Auto, Urdu, English), "Start Live Guard" toggle button, "Test Vibration & Alert" button. Status: `WORKING`.
- **Latest Alert Card:** Displays dynamic risk labels, scores, reasons, snippet, and latency. Status: `WORKING`.
- **Trusted Contacts Whitelist Card:** Phone number input field, "Add Trusted Contact" button, and saved count status. Status: `WORKING`.
- **Forwarding & Notification Access Card:** Forwarding state badge, carrier USSD check button (`*#21#`), and Notification Access settings button. Status: `WORKING`.
- **Backend Sync & Feedback Card:** WebSocket URL inputs, connection/disconnection buttons, and feedback submission buttons. Status: `IMPLEMENTED-UNTESTED`.

## 2. Permissions & Manifest Declarations
- `INTERNET`, `VIBRATE`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `FOREGROUND_SERVICE_MICROPHONE`, `SYSTEM_ALERT_WINDOW`.
- **Behavior if Denied:** `LiveGuardService` launches permission launcher; if denied, displays permission error state (`LiveGuardState.UNAVAILABLE`).

## 3. Services & Lifecycle Handlers
- **Foreground Services:** `LiveGuardService` (microphone type), `CallBridgeService` (data sync type).
- **Notification Listener:** `NotificationGuardService` (requires manual user toggle in system settings).
- **Quick Settings Tile:** `CallGuardTileService` (toggles live guard).
- **Crash Handler:** `CallGuardCrashHandler` (global uncaught exception handler logging to local files).
- **Status:** `WORKING` (subject to OEM background execution constraints).
