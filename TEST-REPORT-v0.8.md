# Noor-e-Mother v0.8 — Test Report

## Completed static checks
- `node --check` passed for `app/app.js` and `app/integrations.js`.
- Service worker cache namespace bumped to `noor-mother-v08`.
- ZIP integrity check passed.
- Quran Foundation credentials are no longer required by the app's Tafsir UI or `.env.example`.
- Bengali Tafsir UI supports three repository-listed edition slugs and per-surah IndexedDB cache.

## Not yet verified
- Live CDN fetch and exact JSON payload schema on a deployed browser/device were not run in this environment.
- Actual 114-surah availability and per-edition ayah completeness have not been downloaded/verified here. The app reports missing files/ayahs rather than fabricating text.
- Offline reading requires a successful first download and sufficient browser storage.
- No APK build, Firebase deployment, or real-device test was performed.

## Source / licensing
See `TAFSIR-DATA-SOURCE-BN.md`. Repository software license does not automatically establish redistribution rights for every included tafsir text.
