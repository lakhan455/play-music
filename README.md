# Play Music — personal Android player

**[Download Play Music APK directly](https://github.com/lakhan455/play-music/releases/latest/download/Play-Music.apk)**

[Releases](https://github.com/lakhan455/play-music/releases) · [Source](https://github.com/lakhan455/play-music) · [Music logo](branding/mehfil-icon-512.png)

## v1.5.0 — black interface and three tabs

**Live online song search is still blocked by the configured provider. This is a UI/navigation update, not a claim that live search has been restored.** Cached successful searches and matching personal audio can be shown without a live catalog request. A working catalog connection is still required for new online songs.

- Exactly three bottom tabs: **Home**, **Search**, **Your Library**.
- Playlists, liked songs, downloads, recent songs and queue are filters inside Your Library. Existing collections, backups and the Android package ID are retained.
- True black/charcoal screens, white typography and green controls; streamlined media player and monochrome icons.
- The empty mini-player stays hidden until a current or saved song exists.
- Focused, debounced search retains saved matches, cache and pagination. Provider failures are labelled unavailable rather than implying the song does not exist.
- Native background playback, notification controls and resume are retained for playable audio.
- **[Download 18 screen previews](https://github.com/lakhan455/play-music/releases/latest/download/Play-Music-Screens.zip)**. Extract the ZIP and open `index.html`, or open individual PNGs. These are unedited Android emulator captures using demo/local data. They do not prove live catalog availability.

The app remains **Play Music**, using `in.mehfil.music` and its original storage/backup format for compatible upgrades. The original private signing certificate is retained; old `Mehfil-Music.apk` download links remain aliases.

## Install
Open the direct link on Android, download the APK, and install. Allow installation from that browser/file manager if requested. Requires Android 8.0+ and a current Android System WebView. Accept the notification prompt if shown for playback controls. Don't uninstall an existing app without a collection backup: a CI debug APK has a different signing key. JSON backups contain song lists, not audio bytes; keep original audio files too.

## Verified behaviour
The Android emulator instrumentation check validates screen-off position advancement, continued playback after closing the Activity, media-notification pause, playback at a position beyond 30 seconds, and saved track/position after service stop and reopening. It also checks that selecting a song opens Now Playing and a user-created playlist survives reload. This uses a generated 75-second local WAV, not a live catalog stream. The previous shared catalog returned HTTP 429. Version 1.6 uses the owned Render backend; see the live endpoint checks below. Physical-phone online playback is not claimed. Album art is attached to the native media session and notification when the provider or imported audio supplies it; Android controls the final lock-screen layout. Native code compiles against API 36, and signed APK hash/certificate checks run before release. Device UI checks also verify focused Search, pagination, repeat search caching and the absence of removed video controls, and capture all 21 screens. No physical-phone test is claimed.

## Build
Open this root folder in Android Studio with Android API 36, or on Windows run:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build-on-windows.ps1
```

GitHub Actions builds the app from source. **Background playback device check** runs the custom instrumentation smoke test on an Android emulator. **Publish signed APK release** verifies and publishes only the explicitly prepared APK under `release/`; the private signing key is never committed or uploaded to Actions. Debug artifacts do not replace signed releases.

For repeatable signed builds, preserve the private signing backup outside GitHub. Optional Actions secrets `MEHFIL_KEYSTORE_BASE64` and `MEHFIL_KEYSTORE_PASSWORD` allow source builds with that same key; alias `mehfil`. Never commit either the keystore or password.

## Source and local checks
`app/src/main/java` holds the native audio service, media session, fixed provider adapter and origin-scoped WebMessagePort transport. No global JavaScript interface is exposed. `web/public` holds the shared player UI. Run `python scripts/sync-web.py` after editing it to update the bundled Android assets. The origin and file paths are restricted to app-owned content; imported audio is private and capped at 100 MB per file.

`npm test` checks saved-session validation, cache reuse/expiry, request cancellation/deadlines, rate-limit cooldown, local matches, catalog pagination and allowed stream CDN selection. `PlaybackOrderCheck.java` checks queue boundaries and non-repeating shuffle selection. `npm run dev` is a development-only preview, not a production backend.

To prepare a release, increment versionCode/versionName, sign with the original private key, replace both `release/Play-Music.apk` and its legacy alias, update metadata, SHA256SUMS and release notes, and push. Release tags are immutable; use a new version for a different APK. Online catalog completeness, 320 kbps availability and manufacturer background policies are not guaranteed.

## Owned catalog backend (v1.6)

Catalog URL: https://play-music-catalog-lakhan455.onrender.com/api

The MIT-licensed backend supplied in the uploaded SumitKolhe JioSaavn API archive is in `backend/jiosaavn`, with a Node entry point for Render. On 4 December 2026 the deployed service returned live search results for Tora and Kesariya. The Tora detail returned duration 179 seconds, a 320kbps link, and the audio CDN accepted a byte-range request with HTTP 206 (audio/mp4, total 7,537,501 bytes). The complete fetched test audio was also inspected with ffprobe: AAC, duration 179.332993 seconds, size 7,537,501 bytes. The temporary verification audio was deleted. This verifies a full-length media file, not playback on the user's physical phone.

Search uses a 600ms debounce, minimum three characters and a 20-minute persistent result cache; the backend coalesces simultaneous identical requests and caches search responses for 20 minutes. Stream URLs are fetched fresh when playing. Free Render can sleep after inactivity, so the first uncached request may take about a minute; the app keeps that request open instead of failing after four seconds. Availability and catalog coverage still depend on the upstream service. Cached results are metadata, not offline audio.

Render service: `play-music-catalog-lakhan455`, Singapore, Free, My Workspace. Auto-deploy is off so unrelated APK/release commits do not restart this service. After backend edits, manually deploy the latest main commit in Render. No provider keys, account cookies or proxies are required by this setup.

Local backend checks: `npm --prefix backend/jiosaavn ci --include=dev --ignore-scripts`, then `npm --prefix backend/jiosaavn run build` and `npm --prefix backend/jiosaavn run test:local`.

## Personal listening update (v1.7)

Home now includes a time-of-day greeting, a resume card, actual listening history and personal playlist shelves. A new install keeps the shelves empty until you listen or create a playlist; no listening recommendations are fabricated. Now Playing fills the phone screen, uses artwork colour when image access permits it, and exposes Save to playlist and Sleep timer together.

Playlist detail includes artwork, song count, total known duration and Shuffle play. Edit playlist can attach a cropped/compressed JPG, PNG or WebP cover. Library offers grid/list playlist layouts and name/recently-added sorting without mutating song order. Edit songs in a playlist or Queue adds selection, bulk removal, touch drag handles and accessible move-up/down buttons. Queue includes the current song separately.

Sleep timer offers 15/30/60 minutes, end of current song and cancellation. Android owns the timer in the playback service, using monotonic elapsed time; it continues after closing the Activity or locking the screen. End-of-song sleep pauses before repeat/automatic next. Selecting another song cancels the end-of-song timer; a timed deadline continues across songs. Stopping playback/service clears the timer. It is not revived after process death; playback also stops then. Browser timers depend on browser background scheduling; the Android service is the reliable background implementation.

Existing collection keys and the package ID/signing certificate stay the same. JSON backups still merge rather than overwrite the collection and now preserve playlist covers. Imported audio files are not included. Old version-1 backups remain supported. Cloud sync, licensed lyrics, equalizer and crossfade are not part of this release.
