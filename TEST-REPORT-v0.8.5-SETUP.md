# Noor-e-Mother v0.8.5 setup package test report

- Source ZIP extraction: PASS
- JavaScript syntax checks (`app/*.js`, backend JS, Quran builder): PASS in the available Node.js runtime
- JSON parse checks: PASS (10 JSON files, 0 parse errors; downloaded Quran payloads are not present until the Windows setup runs)
- SQLite integrity: PASS (`PRAGMA integrity_check` = `ok`; tables: categories, hadeeths, category_hadeeth)
- PowerShell setup script: authored for Windows PowerShell 5.1; this Linux test container does not provide Windows PowerShell, so end-to-end BAT execution is NOT VERIFIED here
- Android Gradle build: NOT RUN; Android SDK and Gradle distribution are not installed in this container
- QuranEnc 114-surah download: NOT RUN; requires the user's Windows PC internet/DNS access
- Firebase, Gemini, GPS, compass, notifications and biometric: NOT LIVE-TESTED

Do not treat this report as a production release certification.
