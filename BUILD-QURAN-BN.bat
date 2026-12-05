@echo off
setlocal
cd /d "%~dp0"
echo ================================================
echo Noor-e-Mother - Download and verify Quran 114 Surahs
echo ================================================
where node >nul 2>nul
if errorlevel 1 (
  echo Node.js 20 or later is required.
  pause
  exit /b 1
)
node --version
node prepare-tafsir.mjs
if errorlevel 1 (
  echo.
  echo Quran bundle is incomplete. Check internet and rerun this file.
  echo See QURAN-TAFSIR-BUNDLE-REPORT.json for failed Surahs.
  pause
  exit /b 1
)
echo.
echo Quran 114/114 complete. Creating final source ZIP...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Compress-Archive -Path '.\\*' -DestinationPath '..\\Noor-e-Mother-v0.8.4-COMPLETE.zip' -Force"
if errorlevel 1 (
  echo ZIP creation failed. The Quran data is still saved in this project folder.
  pause
  exit /b 1
)
echo.
echo SUCCESS: ..\Noor-e-Mother-v0.8.4-COMPLETE.zip
echo Next: use this source folder/ZIP for your Android/PWA build.
pause
