# Noor-e-Mother Integration Pack v0.3

This pack adds the previously missing integration source areas:
- Firebase Auth (Google Credential Manager) and Firestore sync repository
- Android BiometricPrompt app lock
- Native exact medicine alarm, 5-minute repeat until acknowledged, reboot rescheduling
- Android SpeechRecognizer + TextToSpeech voice bridge ("JARVIS") linked to Noor AI API
- Node/Express Noor AI backend (Gemini server-side; API key stays on server)
- Admin backend with role checks
- QuranEnc/HadeethEnc content-provider adapters and source/attribution metadata
- 25-prophet educational summary data
- Firestore security rules

## Critical setup still required
1. Create your Firebase project and register Android package `com.nooremother.app`.
2. Add SHA-1/SHA-256 fingerprints in Firebase, enable Google provider, download `google-services.json` to `android/app/`.
3. Set Firebase Admin service account JSON outside source control as `GOOGLE_APPLICATION_CREDENTIALS`.
4. Set `GEMINI_API_KEY` on the backend server. Never put it in Android code.
5. Set `ADMIN_UIDS` to comma-separated Firebase UIDs of administrators.
6. Review and accept content-provider terms before redistributing their data. The app fetches attributed content rather than bundling unlicensed complete collections.
7. Run Android build and test on a real phone. Exact alarm permission and notification permission are user-controlled; OEM battery management can still affect delivery.

## Build
- Android: open `android/` in Android Studio, install SDK 35+, JDK 17, then build `:app:assembleDebug`.
- Backend: `cd backend && npm install && npm start`
- Backend env: copy `.env.example` to `.env`, fill values.
- Firebase rules: `firebase deploy --only firestore:rules --project YOUR_PROJECT_ID`

## Scope and verification
Source checks and Node syntax checks are possible in this package. No APK, Firebase deployment, Google OAuth, Gemini request, actual biometric sensor, or real device alarm test is claimed as passed. Those require your project credentials/device.
