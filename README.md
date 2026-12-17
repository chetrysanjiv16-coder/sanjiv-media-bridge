# Sanjiv Media Bridge (Android)

Private Android app built with **Kotlin + Jetpack Compose + Material 3** (single-activity, min SDK 26).<br>
Pick up to 20 photos/videos with the Android Photo Picker and upload only those selected files to your Google Drive folder **`Sanjiv Instagram Media Inbox`**.

## Key Privacy & Design Choices
- **No broad gallery permissions:** Does NOT request `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, or `READ_EXTERNAL_STORAGE`.
- **No silent scanning:** Files are only read after you pick them using `PickMultipleVisualMedia`.
- **Narrowest Drive scope:** Requests only `https://www.googleapis.com/auth/drive.file` so the app can only see files it creates.
- **GPS stripping by default:** Photo GPS EXIF tags are stripped before upload while keeping orientation and capture date. Toggle **"Include location metadata"** in Settings (default OFF).<br>
  *(Transparency note: Android's `ExifInterface` strips GPS tags from images like JPEG/WebP/HEIF/PNG. Video container location atoms in MP4/MOV files are not rewritten by `ExifInterface`.)*
- **Duplicate detection:** Computes SHA-256 hash per selected file and skips already-uploaded files.
- **Resumable uploads:** Uses WorkManager + Google Drive resumable upload sessions with Wi-Fi-only enabled by default.
- **Metadata file:** Uploads `batch.json` with `batch_id`, `uploaded_at_dubai` (`Asia/Dubai` timezone), `note`, original filenames, media types, dimensions/durations, and SHA-256 hashes.
- **Secure token storage:** OAuth access tokens are encrypted locally via Android Keystore (`AES/GCM/NoPadding`). No ads, no analytics, no trackers, no hard-coded secrets.

---

## Step 1: Open in Android Studio & Build a Signed Debug APK
1. Install **Android Studio** (Ladybug or newer recommended) on your computer.
2. Unzip `SanjivMediaBridge.zip` and choose **Open** → select the `SanjivMediaBridge` folder.
3. Let Gradle sync (it downloads dependencies from Google Maven / Maven Central).
4. Run **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. Your signed debug APK will be created at:<br>
   `app/build/outputs/apk/debug/app-debug.apk`
6. Copy `app-debug.apk` to your phone and install it (enable "Install unknown apps" for your file manager once).

*(Note: Android Studio signs debug APKs automatically using your local `~/.android/debug.keystore`. Never commit keystores to Git.)*

---

## Step 2: Set Up Google Cloud Project & OAuth Consent Screen
1. Go to [Google Cloud Console](https://console.cloud.google.com/) and create a new project named **`Sanjiv Media Bridge`**.
2. Open **APIs & Services → Library**, search for **Google Drive API**, and click **Enable**.
3. Open **APIs & Services → OAuth consent screen** (or **Google Auth platform**):
   - User Type: **External** (for personal Gmail) or **Internal** (if Workspace).
   - App name: `Sanjiv Media Bridge`
   - Support email / developer email: your email.
   - **Scopes:** Add only `https://www.googleapis.com/auth/drive.file`.
   - **Test users:** Add your own Google email address while in Testing mode.
4. Get your **debug SHA-1 fingerprint** on your computer:
   ```bash
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
   ```
   Copy the **SHA1** value.
5. Open **APIs & Services → Credentials → Create Credentials → OAuth client ID**:
   - Application type: **Android**
   - Package name: `com.sanjiv.mediabridge`
   - SHA-1 certificate fingerprint: paste the SHA-1 from step 4.
   - Click **Create**. *(You do NOT need to hard-code any client secret in the app.)*

---

## Step 3: Test Checklist on Your Phone
1. **Sign in:** Open the app → tap **Sign in with Google** → approve `drive.file` access.
2. **Select media:** Tap **Choose Photos & Videos** → pick **3 photos + 1 video** (taken with location on if testing GPS stripping).
3. **Add a note:** On the Review screen, confirm thumbnails, file sizes, video duration, and remove buttons work. Enter a test note (e.g., `Friday menu shoot, Sanjiv & team, 17 Dec`).
4. **Upload:** Tap **Upload Selected Files**. Confirm per-file progress on the **Uploads** tab (test **Pause** and **Resume** once).
5. **Verify in Google Drive:** Open Google Drive → **`Sanjiv Instagram Media Inbox`** → open the `batch_xxxxxxxx` folder → confirm:
   - All 3 photos + 1 video are present.
   - `batch.json` is present and contains `batch_id`, `uploaded_at_dubai` (`+04:00`), your `note`, filenames, dimensions/durations, and `sha256` hashes.
6. **Verify GPS is absent:** Download one uploaded photo from Drive and inspect its EXIF tags (e.g., with ExifTool or a photo info app) to confirm GPS latitude/longitude are missing while orientation and capture date remain intact.
7. **Verify duplicate skip:** Re-select the **same** photo in the app → on the Review screen it shows **"Already uploaded earlier — will be skipped"**, and after uploading, its status is `SKIPPED_DUPLICATE` (not uploaded a second time).
