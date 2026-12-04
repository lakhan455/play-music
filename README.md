# Play Music — personal Android player

**[Download Play Music APK directly](https://github.com/lakhan455/play-music/releases/latest/download/Play-Music.apk)**

[Releases](https://github.com/lakhan455/play-music/releases) · [Source](https://github.com/lakhan455/play-music) · [Music logo](branding/mehfil-icon-512.png)

## v1.4.0
- Focused Search: tapping the search field hides Home content immediately; Back returns to Home.
- Matching saved songs appear immediately. Successful queries/pages cache for five minutes and survive app restarts; input debounces for 400 ms and newer queries cancel older requests.
- Full catalog results paginate in groups of 30 with **Load more songs** instead of a fixed first-page cutoff. Provider availability still governs the returned catalog; this is not a promise of all released music.
- Search has an 8-second frontend deadline; Android search connection/read waits are bounded to 3/4 seconds. A rate-limited provider gets a short cooldown, avoiding repeated requests for each typed query.
- Removed the YouTube link option and video UI. Home collection tiles, search states, playlist cards, dialogs and fallbacks use a consistent dark green design.
- **[Download all 17 actual Android screen previews](https://github.com/lakhan455/play-music/releases/latest/download/Play-Music-Screens.zip)**. The previews use demo/local song labels and a deterministic search fixture, not a live catalog. They are unedited emulator captures. Extract the ZIP and open `index.html` to see the complete gallery, or open the individual PNGs.
- Selecting a song opens the olive Now Playing card automatically, with artwork, volume, seek, shuffle/repeat and Save to playlist. Create a playlist directly from the player.
- Native background playback and Android media-session notification with play/pause, next/previous and seek.
- Music continues when the screen is off/locked or the Activity is closed. Device power-off, Force stop and some manufacturer restrictions stop playback.
- Reopening restores the last song and position; press Play to continue a saved paused session. If the service is still playing, the UI reconnects to its live position.
- Mobile bottom navigation, compact mini-player, larger Now Playing panel, favourites, playlists, queue, shuffle/repeat and listening history.
- Import local audio; collection backup/merge restore. Imported files remain on this phone. Background playback copies a local song into private app storage on its first play.
- The player is bundled inside the APK: no ChatGPT login or private website access required. Music search uses an unofficial JioSaavn adapter. Failed full-song searches now show an error: they never substitute Apple 30-second previews. Older saved preview entries show Find full song and remain in backups. The native resolver also refuses preview items and unexpectedly short streams for long catalog songs. No music API key needed.

The app is now named Play Music. `in.mehfil.music`, `mehfil-*` storage keys and backup format are intentionally retained so upgrades preserve existing collections. The original personal APK and signed releases use the same certificate. Old `Mehfil-Music.apk` release links remain identical compatibility aliases.

## Install
Open the direct link on Android, download the APK, and install. Allow installation from that browser/file manager if requested. Requires Android 8.0+ and a current Android System WebView. Accept the notification prompt if shown for playback controls. Don't uninstall an existing app without a collection backup: a CI debug APK has a different signing key. JSON backups contain song lists, not audio bytes; keep original audio files too.

## Verified behaviour
The Android emulator instrumentation check validates screen-off position advancement, continued playback after closing the Activity, media-notification pause, playback at a position beyond 30 seconds, and saved track/position after service stop and reopening. It also checks that selecting a song opens Now Playing and a user-created playlist survives reload. This uses a generated 75-second local WAV, not a live catalog stream. The live third-party catalog returned HTTP 429 during this release work, so full online playback is not verified or guaranteed. Album art is attached to the native media session and notification when the provider or imported audio supplies it; Android controls the final lock-screen layout. Native code compiles against API 36, and signed APK hash/certificate checks run before release. Device UI checks also verify focused Search, pagination, repeat search caching and the absence of removed video controls, and capture all 17 screens. No physical-phone test is claimed.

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
