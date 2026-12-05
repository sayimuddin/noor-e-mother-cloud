@echo off
setlocal EnableExtensions
cd /d "%~dp0"
title Noor-e-Mother Automatic Setup
color 0A
echo ============================================================
echo       NOOR-E-MOTHER - AUTOMATIC SETUP AND BUILD
echo ============================================================
echo.
where powershell.exe >nul 2>nul
if errorlevel 1 (
  echo ERROR: Windows PowerShell is required.
  pause
  exit /b 1
)
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0SETUP-NOOR-E-MOTHER.ps1"
set "RC=%ERRORLEVEL%"
echo.
if not "%RC%"=="0" (
  echo Setup stopped with an error. Read the message above and SETUP-LOG.txt.
) else (
  echo Setup finished. Check the dist folder for generated packages.
)
echo.
pause
exit /b %RC%
