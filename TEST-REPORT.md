# Noor-e-Mother v0.7 verification report

## Checks actually run and passed
- `node --check`: PWA `app.js`, `integrations.js`, Admin UI `admin.js`, both backend `server.js` files, `admin.js`, `content.js`, and `set-admin.mjs`.
- HadeethEnc JSON parses; 1,924 hadith records and 413 category labels.
- Prophet JSON parses; 25 records.
- HadeethEnc SQLite `PRAGMA integrity_check` returns `ok`.
- AES-256-GCM/PBKDF2 vault export/import round-trip passed in Node WebCrypto; incorrect passphrase correctly rejected.
- PWA static assets and Android native bridge dependency files exist.

## Integrated source flows included
- Firebase Web SDK config, Google popup/redirect sign-in, email sign-in, encrypted Firestore backup/restore.
- UID-specific read-only family pregnancy-summary share; Firestore rules do not grant family members access to the owner's other collections.
- Admin UI at `/admin/`: overview, user search/details/disable-enable/role, content create/list/delete, topic notifications, audit log.
- Backend serves PWA at `/app/`, Admin at `/admin/`, API at `/api/` on the same origin.
- Noor AI authenticated backend request and tap-to-talk Bengali voice/TTS hooks.
- Medical Vault AES-256-GCM encrypted export/import; cloud sync encrypts app state before Firestore upload.
- Quran 114-surah Arabic + Bengali caching to IndexedDB; Quran Foundation Tafsir resource discovery and paginated all-ayah cache flow.
- Android Kotlin WebView host/JS bridge, BiometricPrompt, exact AlarmManager, 5-minute acknowledgement loop, reboot rescheduling, runtime permission requests, Bengali speech recognition and TTS.

## Not verified / still requires owner configuration and real-device testing
- Firebase project setup, Google/email sign-in, Firestore sync, family sharing and Admin claim on a live project.
- Firebase service-account deployment, production CORS, AI provider key, Quran Foundation production credentials/scopes, full Quran/Tafsir download.
- Android Gradle/Kotlin compilation, `google-services.json`, real PWA HTTPS domain in `noor_pwa_url`, signed APK.
- Real-device Google sign-in inside WebView, biometric sensor, notification permission, exact alarm, reboot persistence, OEM battery restrictions, Bengali female TTS availability and voice recognition.
- Browser localStorage remains plaintext at rest. Medical Vault encrypts export and Cloud Sync payload; it does not yet transparently encrypt all live localStorage records.
- Family sharing is limited to pregnancy summary, not full medical-record sharing.

This is an integrated source package, not a deployed service or signed, production-tested APK. No external credentials or user secrets are included.
