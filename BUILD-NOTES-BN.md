# Noor-e-Mother APK Builder Package

This package combines the v0.8.11 source archive with the v0.8.13 PWA code patch and the Android native integration source. It adds a Windows one-click debug APK build script, a premium launcher icon, the configured HTTPS PWA URL, and a daily Bengali JARVIS greeting in the Android launcher activity.

## Build
Run `START-APK.bat` on Windows. It checks Java and Android SDK, optionally installs SDK platform/build-tools when `sdkmanager` is present, downloads Gradle 8.9 on first run, runs `:app:assembleDebug`, and copies the APK into `dist/`.

## Known prerequisites / limitations
- Android SDK Platform 35 and Build Tools 35.0.0 must be installed.
- JDK 17 or a compatible JDK is required.
- `google-services.json` is required for native Firebase Google sign-in; without it, build can proceed but that sign-in flow is not configured.
- The app opens the hosted PWA at `https://noor-e-mother.gt.tc`; the PWA must be live and accessible over HTTPS.
- Bengali female TTS voice depends on the voice packages available on the target phone.
- Exact alarm and notification permissions remain user-controlled. Test after install, including reboot and Vivo battery restrictions.
- Build output is a debug APK. No signed Play Store release is included.
- No successful Windows/Android SDK build or real-device QA is claimed from this Linux build-preparation environment.
