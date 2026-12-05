# Noor-e-Mother v0.8.2 — Static Verification Report

## Updated source modules
- Faith Library: 15 bundled Bengali dua/azkar entries with Arabic, transliteration, Bengali meaning, source and daily count.
- Digital Tasbih: per-dhikr counters, target selection (33/99/100/custom none), vibration feedback and session history.
- Family Sharing: explicit per-section consent for pregnancy summary, appointments, baby notes and memories; list and revoke shares; Firestore viewer access remains limited to the owner's sharedViews document.
- Noor AI: existing authenticated backend call retained; browser Bengali SpeechRecognition fallback added.
- Bengali Voice: browser recognition/TTS fallback; native Android bridge still preferred when available. Female voice remains device-engine dependent.
- Google Login: Firebase Google provider flow retained; auth-state observer added for redirect/reload status.
- Cloud Sync: whole app-state encrypted client-side using PBKDF2-SHA256 + AES-256-GCM before Firestore write.
- Admin Dashboard: existing backend/admin UI retained; health endpoint reports non-secret config status.
- PDF Export: print-ready health/pregnancy report; user selects Save as PDF in browser print dialog.
- Gemini default model updated from shut-down Gemini 2.0 Flash to Gemini 3.8 Flash; API key remains server-side.

## Checks run
- `node --check app/app.js` — PASS
- `node --check app/integrations.js` — PASS
- `node --check admin-content-backend-v0.4/backend/src/server.js` — PASS
- `node --check admin-content-backend-v0.4/backend/public/admin.js` — PASS
- `node --check prepare-tafsir.mjs` — PASS
- Dua/Azkar JSON parse and unique IDs (15 records) — PASS
- Static asset references for dua/azkar in service worker — PASS

## Still blocked / not honestly markable as complete
- The archive still does not contain the actual 114 Quran JSON + 114 Tafsir JSON payloads. Run `node prepare-tafsir.mjs` on an internet-connected build machine; check `TAFSIR-BUNDLE-REPORT.json` has 114/114 for both sets and no missing surahs. The app must not be published before this.
- Firebase Google Login, Firestore cloud sync, share/revoke, and rules deployment require the user's Firebase project and authorized domain; not live-tested here.
- Noor AI requires a valid Gemini API key in backend `.env`; no live provider test was possible.
- Admin Dashboard requires Firebase Admin service account and a trusted admin custom claim; not live-tested.
- Browser/Android Bengali speech recognition and TTS, female voice availability, Android biometric and alarms require real-device tests.
- PDF print dialog was statically reviewed, not browser/device rendered.
- No Android SDK/Gradle/device environment in this session; no signed APK built.
- Local PWA data is still stored in browser localStorage without at-rest encryption; only cloud payload and Medical Vault export are encrypted.

This package is an enhanced source build, not a deployed production release or signed APK.


## v0.8.3 data-source update
- Replaced incomplete Fathul Majid bundle target (Surah 114 empty in the upstream dataset) with QuranEnc official `bengali_zakaria` annotated translation and explanatory footnotes, version 1.1.1.
- UI labels this accurately as annotated notes, not a standalone tafsir book.
- Build-time script now validates every surah and emits `QURAN-TAFSIR-BUNDLE-REPORT.json`. The data files are not yet present until the script is run on an internet-connected build machine.
