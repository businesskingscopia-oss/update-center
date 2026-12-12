# OTA Starter — Build, APK Export & Self-Update Guide

## 1. Export the Compiled `.apk` to Any Folder on Your Machine

After exporting/cloning this project from Google AI Studio to your local machine, open a terminal in the project root.

### Option A: Direct Gradle Command (Any OS)

**Debug APK (uses `debug.keystore`):**
```bash
# macOS / Linux
./gradlew exportOtaDebugApk -PapkOutputDir="$HOME/Desktop/ota-builds"

# Windows (PowerShell / CMD)
gradlew.bat exportOtaDebugApk -PapkOutputDir="C:\Users\%USERNAME%\Desktop\ota-builds"
```

**Release APK (uses your upload keystore):**
Set your keystore environment variables first (important: Android requires OTA updates to be signed with the **exact same keystore** as the installed app):
```bash
export KEYSTORE_PATH="$HOME/keystores/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"

./gradlew exportOtaReleaseApk -PapkOutputDir="$HOME/Desktop/ota-builds"
```

### Option B: Helper Scripts

- **macOS / Linux:**
  ```bash
  chmod +x scripts/build-ota-apk.sh
  ./scripts/build-ota-apk.sh "$HOME/Desktop/ota-builds" debug
  ```
- **Windows PowerShell:**
  ```powershell
  .\scripts\build-ota-apk.ps1 -OutputDir "C:\Users\You\Desktop\ota-builds" -Variant debug
  ```

### What Gets Exported to Your Target Folder
By default (when `-PapkOutputDir` is omitted), running `./gradlew exportOtaDebugApk` or `./gradlew exportOtaReleaseApk` outputs to the **`spakifix apk/`** folder in the project root. You can override it anytime with `-PapkOutputDir=/your/custom/folder`.

Running either task leaves Gradle's standard `app/build/outputs/apk/` intact and writes three files into your output folder:
1. `ota-starter-v<versionName>-<variant>.apk` (versioned APK)
2. `latest.apk` (copy for convenience)
3. `version.json` (auto-populated with `versionCode`, `versionName`, and the exact `sha256` checksum of the built APK)

---

## 2. Host Your `version.json` & `.apk` (e.g., GitHub)

1. Upload `ota-starter-v1.1.0-release.apk` to a **GitHub Release** (or another HTTPS static host).
2. Update `apkUrl` in the generated `version.json` with the direct download URL of the `.apk`.
3. Commit `version.json` to your GitHub repo and grab its raw URL:
   `https://raw.githubusercontent.com/<user>/<repo>/main/version.json`
4. Set that URL in `app/build.gradle.kts` under `OTA_MANIFEST_URL` (or paste it directly inside the app's **Remote Manifest URL** field to test immediately without rebuilding).

---

## 3. Testing the Full Self-Update Loop

1. Build & install **v1.0.0 (`versionCode = 1`)** onto an Android phone/emulator.
2. Bump `versionCode = 2` and `versionName = "1.1.0"` in `app/build.gradle.kts`.
3. Run `./gradlew exportOtaDebugApk -PapkOutputDir="$HOME/Desktop/ota-builds"` (use the same `debug` or `release` variant/keystore as step 1!).
4. Host the v1.1.0 APK and updated `version.json`.
5. Re-open the v1.0.0 app on your device:
   - App checks `version.json` automatically on launch.
   - Popup appears showing `v1.0.0 (1) -> v1.1.0 (2)` and release notes.
   - Tapping **Update** downloads the APK with live progress, verifies its SHA-256 hash, prompts for **Allow from this source** (`REQUEST_INSTALL_PACKAGES`) if needed, and launches the Android installer automatically upon returning from Settings.
