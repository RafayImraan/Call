# Android build

Open `android_app/` in Android Studio, allow Gradle sync, then choose **Build > Make Project**. The project uses Android Gradle Plugin 8.7.3, Kotlin 2.0.21, compile/target SDK 35, and requires JDK 17.

From a terminal with Gradle installed and Android SDK 35 available:

```powershell
cd android_app
gradle assembleDebug
```

Install the debug APK on a connected device with:

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The screen accepts a backend host or URL and a `call_id`. The bridge connects to `ws://<host>:8000/ws/alerts/{call_id}` (or the corresponding `wss://` endpoint). The local notification guard remains opt-in and independent of backend mode selection. Backend `INLINE_STREAM` and `OPT_IN_GUARD` values and alert/feedback payloads are unchanged.

The debug-only manifest permits cleartext traffic for local LAN and emulator testing. Use a trusted TLS endpoint with `wss://` for production builds. Emulator host example: `10.0.2.2:8000`; a phone on the same LAN should use the development computer's LAN address and port 8000.

The app does not record or tap cellular call audio. Notification access must be enabled by the user in Android settings for local notification guarding.
