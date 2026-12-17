#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

echo "=================================================="
echo " Sanjiv Media Bridge - One-Click Build & Install"
echo "=================================================="

command -v java >/dev/null 2>&1 || {
  echo "[ERROR] Java 17 not found. Please install Android Studio first."
  exit 1
}

if ! command -v adb >/dev/null 2>&1; then
  if [ -x "$HOME/Library/Android/sdk/platform-tools/adb" ]; then
    export PATH="$HOME/Library/Android/sdk/platform-tools:$PATH"
  elif [ -x "$HOME/Android/Sdk/platform-tools/adb" ]; then
    export PATH="$HOME/Android/Sdk/platform-tools:$PATH"
  else
    echo "[ERROR] adb not found. Open Android Studio once so the Android SDK installs."
    exit 1
  fi
fi

echo "[1/4] Checking connected Android phone..."
adb devices

echo ""
echo "[2/4] Building signed debug APK..."
if [ -x "./gradlew" ]; then
  ./gradlew :app:assembleDebug
elif command -v gradle >/dev/null 2>&1; then
  gradle :app:assembleDebug
else
  echo "[ERROR] Gradle wrapper not found. Open this folder once in Android Studio, or install Gradle."
  exit 1
fi

echo ""
echo "[3/4] Your Debug SHA-1 fingerprint (copy into Google Cloud Console):"
keytool -list -v -keystore "$HOME/.android/debug.keystore" -alias androiddebugkey -storepass android -keypass android | grep -E "SHA1:" || true

echo ""
echo "[4/4] Installing and launching on your Android phone..."
if adb install -r "app/build/outputs/apk/debug/app-debug.apk"; then
  adb shell monkey -p com.sanjiv.mediabridge -c android.intent.category.LAUNCHER 1
  echo ""
  echo "Done! Sanjiv Media Bridge is now installed and open on your phone."
else
  echo "[INFO] APK built at: app/build/outputs/apk/debug/app-debug.apk"
  echo "Plug in your phone with USB Debugging ON, or copy that APK to your phone and tap Install."
fi
