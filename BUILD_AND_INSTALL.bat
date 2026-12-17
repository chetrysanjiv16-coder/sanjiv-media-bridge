@echo off
setlocal
title Sanjiv Media Bridge - One-Click Build & Install

echo ==================================================
echo  Sanjiv Media Bridge - One-Click Build ^& Install
echo ==================================================
echo.

cd /d "%~dp0"

where java >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java 17 not found. Please install Android Studio first.
    pause
    exit /b 1
)

where adb >nul 2>&1
if errorlevel 1 (
    if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" (
        set "PATH=%LOCALAPPDATA%\Android\Sdk\platform-tools;%PATH%"
    ) else (
        echo [ERROR] adb not found. Open Android Studio once so the Android SDK installs.
        pause
        exit /b 1
    )
)

echo [1/4] Checking connected Android phone...
adb devices

echo.
echo [2/4] Building signed debug APK...
if exist "gradlew.bat" (
    call gradlew.bat :app:assembleDebug
) else (
    where gradle >nul 2>&1
    if errorlevel 1 (
        echo [ERROR] Gradle wrapper not found. Open this folder once in Android Studio to generate it, or install Gradle.
        pause
        exit /b 1
    )
    call gradle :app:assembleDebug
)

if errorlevel 1 (
    echo [ERROR] Build failed. Check the messages above.
    pause
    exit /b 1
)

echo.
echo [3/4] Your Debug SHA-1 fingerprint (copy into Google Cloud Console):
keytool -list -v -keystore "%USERPROFILE%\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android | findstr /I "SHA1:"

echo.
echo [4/4] Installing and launching on your Android phone...
adb install -r "app\build\outputs\apk\debug\app-debug.apk"
if errorlevel 1 (
    echo [INFO] APK built at: app\build\outputs\apk\debug\app-debug.apk
    echo Plug in your phone with USB Debugging ON, or copy that APK to your phone and tap Install.
    pause
    exit /b 0
)

adb shell monkey -p com.sanjiv.mediabridge -c android.intent.category.LAUNCHER 1
echo.
echo Done! Sanjiv Media Bridge is now installed and open on your phone.
pause
