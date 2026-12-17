# One-Click APK Build Guide (No Android Studio Needed)

## Reason
- This chat workspace does not have the Android SDK or internet access to compile an `.apk` directly.
- Installing Android Studio on your computer takes gigabytes of space and setup time.
- Android always requires one final tap ("Install") for apps outside the Play Store — no personal app can bypass that OS safety check.

## Solution
Use **GitHub Actions** (free for private personal repos) with the included `.github/workflows/build-apk.yml` file. GitHub's cloud computer builds your signed `app-debug.apk` automatically in ~3 minutes and gives you a single download link.

## Exact Steps (One Click to Build)
1. **Unzip** `SanjivMediaBridge.zip` on your computer (or phone browser in desktop mode).
2. Create a **new PRIVATE repository** on [GitHub](https://github.com/new) named `sanjiv-media-bridge`.
3. Upload all files from inside the unzipped `SanjivMediaBridge` folder (make sure the hidden `.github/workflows/build-apk.yml` folder is included — using GitHub Desktop or `git push` is easiest).
4. In your GitHub repo, click the **Actions** tab → click **Build Sanjiv Media Bridge APK** → click **Run workflow**.
5. Wait ~3 minutes until the green checkmark appears.
6. Click the completed run:
   - Copy the **SHA1** line shown in the run **Summary** and paste it into your Google Cloud Console Android OAuth client (`com.sanjiv.mediabridge`).
   - Scroll to **Artifacts** and download **`SanjivMediaBridge-debug-apk`**.
7. Open the downloaded ZIP on your phone, tap **`app-debug.apk`**, and tap **Install**.

## Keeping Google Sign-In Working Across Future Rebuilds
If you plan to rebuild the app later, save one reusable debug keystore so your SHA-1 never changes:
1. Create a keystore once on any computer:
   ```bash
   keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias androiddebugkey -dname "CN=Sanjiv Media Bridge,O=Personal,C=AE" -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Convert it to base64:
   - macOS/Linux: `base64 -i debug.keystore | tr -d '\n'`
   - Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("debug.keystore"))`
3. In GitHub repo → **Settings → Secrets and variables → Actions → New repository secret**:
   - Name: `DEBUG_KEYSTORE_BASE64`
   - Value: paste the base64 text.
4. Keep `debug.keystore` private. Never commit it to the repo.
