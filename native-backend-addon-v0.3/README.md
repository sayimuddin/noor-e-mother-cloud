# Noor-e-Mother — Native + Backend Integration Add-on

This add-on contains real source implementations for the unfinished integration layer. It is **not a finished APK** and cannot become live until the project owner creates Firebase/OAuth/AI credentials, installs the Android files in the actual Flutter host app, deploys the backend, and runs device tests.

## Included
- Firebase Admin backend: Firebase ID-token verification, user-scoped Firestore API, admin-only routes, AI proxy, Quran Foundation Content API proxy.
- Firestore and Storage security rules.
- Android Kotlin: system BiometricPrompt gate, AlarmManager exact medicine alarms with 5-minute acknowledgement loop and reboot rescheduling, SpeechRecognizer + Bengali TTS voice module.
- Admin dashboard starter.
- Hadith/tafsir content acquisition and licensing workflow notes.

## 1. Backend setup
```bash
cd backend
cp .env.example .env
npm install
# Set GOOGLE_APPLICATION_CREDENTIALS to a Firebase service-account JSON path,
# or run in a Firebase/GCP environment with Application Default Credentials.
npm run dev
```
Never put service-account JSON, AI API keys, OAuth client secrets, or Quran Foundation client secrets in the app or public web folder.

Required environment variables are documented in `backend/.env.example`.

## 2. Firebase
1. Create a Firebase project and Android app with the final applicationId.
2. Enable Authentication > Google.
3. Add SHA-1 and SHA-256 signing fingerprints.
4. Download `google-services.json` into Android `app/`.
5. Enable Firestore and Storage.
6. Deploy `firebase/firestore.rules` and `firebase/storage.rules`.
7. Set custom claim `admin=true` for a trusted admin UID using a secure server-side script. Never let clients set their own role.

Google sign-in uses Credential Manager + Firebase Auth. The exact OAuth Web Client ID is a Firebase/Google Cloud project value and must be inserted as `default_web_client_id`.

## 3. Android native integration
Copy Kotlin files from `android/app/src/main/java/com/nooremother/nativebridge/` into the matching package in the actual Android app. For `BiometricGate`, the host activity must be a `FragmentActivity` (Flutter host: use `FlutterFragmentActivity` and register the embedding plugin correctly). Merge permissions and receivers from `AndroidManifest.additions.xml`. Merge dependencies from `dependencies.gradle.kts`. Call `ExactAlarmAccess.request(context)` from a clear user action before scheduling exact medicine reminders.

- Biometric module uses AndroidX BiometricPrompt and device credential fallback.
- Medicine alarms are one-shot exact alarms rescheduled every five minutes until the user taps Taken or Snooze/Skip. Android 12+ requires the user to grant exact-alarm access. Reboot rescheduling is included. Force-stop, OEM battery controls, revoked permissions, and device shutdown can still affect delivery; test on the target Vivo/Android device.
- Speech module uses tap-to-talk. It does not secretly listen in the background. Bengali speech recognition depends on the device speech service and installed language support; Bengali TTS depends on the installed TTS engine/voice.

## 4. Noor AI
The backend provides `/api/ai/chat` as a server-side proxy to an OpenAI-compatible API. Configure `AI_BASE_URL`, `AI_MODEL`, and `AI_API_KEY`. The prompt includes guardrails: no diagnosis, no medication changes, and urgent symptoms should be referred to a clinician/emergency services. The app should display AI output as informational only.

## 5. Quran, Tafsir, Hadith, and Prophet biographies
- Quran Foundation Content APIs provide Quran text, translations, tafsir, audio, and other resources. Register a backend app and store its client secret only in this backend. This add-on proxies `/api/content/quran/*` and `/api/content/tafsirs/*` using OAuth2 client credentials.
- Legacy unauthenticated `api.quran.com/api/v4` and `api.qurancdn.com/api/v4` endpoints were marked deprecated on 2026-12-01. Use the current Quran Foundation Content API.
- HadeethEnc offers Bengali downloads in CSV/SQLite/Excel. Download the current Bengali dataset from its official site, accept and follow its terms, retain publisher/source/version metadata, do not modify texts, and import it into a protected content collection. No hadith corpus is fabricated or bundled here.
- Tafsir access depends on the tafsir resources/scopes approved for your Quran Foundation app. Do not label a translation as tafsir or substitute AI-generated text for scholarly tafsir.
- The 25-prophet list is a catalog, not a complete scholarly biography corpus. For publication, each long biography must be reviewed against Qur'an and reliable tafsir/hadith sources by a qualified reviewer. Do not claim details beyond reliable evidence.

## 6. Verification performed in this package
- Node syntax checks (`npm run check`) for backend JavaScript.
- Static JSON parse checks for package/config files.
- ZIP integrity check.

Not performed here: Firebase deployment, Google sign-in against your project, Quran API call (no credentials), AI provider call (no API key), Kotlin/Gradle compile, APK build, or real Android alarm/biometric/voice tests. These must pass before production release.
