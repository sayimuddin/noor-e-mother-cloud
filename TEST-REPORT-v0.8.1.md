# Noor-e-Mother v0.8.1 — Bundled Quran + Tafsir Integration Test Report

- Removed in-app Download All controls for Quran and Tafsir.
- Runtime Quran reader now reads local bundled Arabic + Bengali translation JSON.
- Runtime Tafsir reader now reads local bundled Bengali Fathul Majid JSON only.
- Service worker precaches all 114 Quran files and all 114 Tafsir files.
- Added build-time `prepare-tafsir.mjs` to populate the 228 JSON assets before deployment/build.

IMPORTANT: This source archive does NOT yet contain the 228 JSON payload files because network access was unavailable in the packaging environment. Run `node prepare-tafsir.mjs` from this package root on an internet-connected build machine, confirm `TAFSIR-BUNDLE-REPORT.json` reports 114 Quran and 114 Tafsir files with no missing surahs, then deploy/build. Until then, the app has the local-reader code but not the full content bundle. This is not a completed data bundle or tested APK.
