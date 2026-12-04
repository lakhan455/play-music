# Mehfil Music — Personal Android Player

## Download for Android

**[Download Mehfil Music APK directly](https://github.com/lakhan455/play-music/releases/latest/download/Mehfil-Music.apk)**

[All releases](https://github.com/lakhan455/play-music/releases) · [App logo](branding/mehfil-icon-512.png)

The direct APK does not require extracting a GitHub Actions ZIP. Open the downloaded APK on Android to install. Current release: v1.1.0 with the new Mehfil waveform/play logo.


This is a real installable Android application, with its player bundled inside the APK. It does **not** open a private ChatGPT Site and does not require ChatGPT login. Android 8.0+ and an up-to-date Android System WebView are required.

## Features
- JioSaavn catalog search and fresh stream resolution through a fixed native network adapter. No API key or separate backend setup required.
- A clearly labelled short Apple preview fallback when the unofficial song source fails.
- Favourites, playlists, queue, shuffle, repeat and recent history stored on the phone.
- Import audio using Android's system file picker; imported files are stored in the app's browser storage.
- JSON collection export through Android's Save dialog and merge restore. MP3/audio bytes are not included in a JSON backup.
- YouTube official video embeds. Availability and background behaviour depend on YouTube and Android WebView.

No “all songs”, permanent availability, background service, cloud sync, lock-screen reliability or 320 kbps guarantee is claimed. No source cookies or IP-block bypass is used. Unofficial providers can stop working. Keep your original audio files and collection backups: uninstalling or clearing app data removes local storage.

## Install the delivered APK
Download `Mehfil-Music.apk` on your Android phone. Open it and allow “Install unknown apps” for the browser/file manager if Android asks. Install, open Mehfil Music and search for a song. No ChatGPT account is needed. The supplied APK is signed for personal installation, not a Play Store upload.

## GitHub APK builds
After uploading this folder to your own repository, open **Actions → Build Android APK**. A push to `main` or **Run workflow** creates an APK artifact. Download **Mehfil-Music-APK**, unzip it, and install the APK.

For upgrade compatibility with the supplied personal APK, keep the private signing backup outside GitHub. In **Settings → Secrets and variables → Actions**, add `MEHFIL_KEYSTORE_BASE64` (base64 of the private `mehfil.jks`) and `MEHFIL_KEYSTORE_PASSWORD` (from the private backup). The alias is `mehfil`. Without these secrets, Actions produces a debug APK that has a different signature and cannot update the supplied APK in place. Never commit the signing key or its password. No signing key is included in this source project.

## Build on Windows
Install Android Studio and Android API 36. Extract this folder, open PowerShell here, and run:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build-on-windows.ps1
```

The script downloads Gradle 8.13 from its official distribution and checks its SHA-256. It outputs `Mehfil-Music-debug.apk`. You can also open this root folder in Android Studio and build `app`. The project uses Android Gradle Plugin 8.11.1, Java 17+, and API 36.

## Source layout
`app/src/main/java` contains the Android host and fixed provider adapter. `web/public` contains the shared web UI. `scripts/sync-web.py` bundles the shared UI with Android-specific export handling into `app/src/main/assets/www`. Run it after changing shared web code. Those generated assets are committed so Python is not required just to build Android. `web/worker.mjs` is the original optional web backend reference; it is not needed by the APK.

## Verification
The delivered APK is compiled and its signature, manifest and bundled assets are checked. The web player was previously tested with a full song. Physical-phone/emulator installation has not been tested in this workspace; test search, playback, file import and backup on your phone before relying on it. Background playback is not guaranteed in this WebView version.

## Publishing a direct APK release
The Publish signed APK release workflow checks the prepared APK hash and signing certificate, then publishes release/Mehfil-Music.apk to GitHub Releases. The private signing key never enters the repository or workflow. To publish an update, build and sign locally using the original private key, update versionCode/versionName, replace release/Mehfil-Music.apk, metadata.json, SHA256SUMS.txt and notes.md, then push. This workflow publishes only this explicitly prepared APK; debug CI builds do not replace the release. The stable download URL always points to the latest non-prerelease. The original personal v1.0.0 and this release share a signing certificate. GitHub CI debug builds use another certificate.
