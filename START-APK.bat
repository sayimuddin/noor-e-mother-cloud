@echo off
setlocal
cd /d "%~dp0"
title Noor-e-Mother - One Click APK Builder
color 0A
echo ==============================================================
echo          NOOR-E-MOTHER - AUTOMATIC ANDROID APK BUILDER - HOTFIX 4
echo ==============================================================
echo HOTFIX 4: Auto JDK 21 installer enabled. If this line is not visible, you launched an older BAT.
echo.
where powershell.exe >nul 2>&1
if errorlevel 1 (
  echo ERROR: Windows PowerShell was not found.
  pause
  exit /b 1
)
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0BUILD-APK.ps1"
set "RC=%ERRORLEVEL%"
echo.
if "%RC%"=="0" (
  echo SUCCESS: APK build completed. See the dist folder.
) else (
  echo BUILD FAILED. Please read BUILD-LOG.txt.
)
echo.
pause
exit /b %RC%
