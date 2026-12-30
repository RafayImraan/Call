# ANDROID_COMPATIBILITY_MATRIX.md

## 1. Platform Compatibility Overview
Target SDK 35, Min SDK 26 (Android 8.0 to Android 15/16).

## 2. Compatibility Findings
- **Microphone FGS (`FOREGROUND_SERVICE_TYPE_MICROPHONE`):** Implemented in manifest and services. Requires physical device testing on Android 14/15 for background start restrictions.
- **Overlay Permission (`SYSTEM_ALERT_WINDOW`):** Declared in manifest. Subject to OEM dialer window layering overrides.
- **Notification Listener (`BIND_NOTIFICATION_LISTENER_SERVICE`):** Implemented in `NotificationGuardService`. Requires explicit user toggle in system settings.
- **SpeechRecognizer:** Dependent on device ASR implementation; unverified for strict offline behavior without physical inspection.
