#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

APP="Noor-e-Mother"
REPO_DIR="$HOME/noor-e-mother-cloud-build"
ZIP_NAME="Noor-e-Mother-CLOUD-APK-BUILDER.zip"

clear
echo "=================================================="
echo "       NOOR-E-MOTHER - TERMUX CLOUD APK BUILDER"
echo "=================================================="
echo
echo "This script uploads the included source to YOUR GitHub repo."
echo "GitHub Actions builds the APK in the cloud; your phone does not compile Android."
echo

pkg update -y
pkg install -y git gh openssh curl unzip

if ! gh auth status >/dev/null 2>&1; then
  echo
  echo "GitHub login required. Follow the device-code instructions."
  gh auth login --hostname github.com --git-protocol https --web
fi

read -rp "Paste your EMPTY GitHub repository URL (e.g. https://github.com/USERNAME/noor-e-mother): " REPO_URL
if [[ ! "$REPO_URL" =~ ^https://github\.com/[^/]+/[^/]+/?$ ]]; then
  echo "Invalid GitHub repository URL."
  exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
if [[ ! -f "$SCRIPT_DIR/integration-source-v0.3/android/settings.gradle.kts" ]]; then
  echo "Source folder not found. Extract the complete ZIP first and run this script from its root."
  exit 1
fi

rm -rf "$REPO_DIR"
mkdir -p "$REPO_DIR"
cp -a "$SCRIPT_DIR/." "$REPO_DIR/"
cd "$REPO_DIR"
rm -rf .git
git init -b main
git config user.name "$(gh api user --jq .login)"
git config user.email "$(gh api user --jq .login)@users.noreply.github.com"
git add .
git commit -m "Initial Noor-e-Mother cloud APK builder"
git remote add origin "$REPO_URL"
git push -u origin main

echo
echo "Source uploaded. GitHub Actions build has been triggered by push."
echo "Open this repository in GitHub > Actions > Noor-e-Mother Android APK."
echo "When the run is green, open it and download Noor-e-Mother-debug-apk artifact."
echo
echo "If the workflow does not appear, open Actions tab and enable workflows."
echo "Note: this is a DEBUG APK. Native Firebase Google sign-in needs your Android google-services.json."
echo "Do not upload signing keys, passwords, or private tokens to this repository."
