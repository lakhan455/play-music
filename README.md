## 1.30.0 — Playlists and a lighter player

Home includes a playlist explorer with 17 mood/language/style categories, provider playlist metadata and personal mixes built from existing library/listening data. Play and Save controls open playlists or copy their complete available song metadata (up to 500 songs), with cancellation and account isolation. Saved playlist metadata is not downloaded audio. Offline favourites contains completed local downloads only.

Clean SVG search controls and flatter surfaces replace nested outlines. A bundled logo reveal runs during startup, is non-interactive, ends within 1.1 seconds and respects reduced motion. Repeated renders suppress unchanged collection writes; rows use content visibility, artwork decodes asynchronously, and catalog metadata has a shorter cache lifetime. The next song warms stream metadata only instead of automatically transferring its whole audio file. Online latency still depends on the existing providers and backend hosting. No additional provider credentials or paid hosting changes are included.

## 1.29.0 — Latest releases and offline opening

Home starts with the latest catalog releases from your chosen artists; the large Find your frequency banner is removed. Fresh quality variants bypass a second song-details request without overriding High/Auto/Data saver. Saved sessions open Downloads directly when offline; authentication work no longer queues behind file imports or cloud sync. Online playback still depends on the provider and connection.

## 1.28.0 — Listening Room

Distinct ink/copper Home, Library and player design. Downloads contains completed saved songs with play/delete only. Original provider IDs prefer their saved device copy without waiting for network workers; online audio goes directly to Android MediaPlayer rather than a whole-file cache transfer. High quality is the default on new installs; existing choices stay intact. Actual online startup still depends on source/network availability.

YouTube remains a visible official video player. Find an audio recording searches separate music sources; it does not extract YouTube audio or promise every YouTube song as MP3. Phonk and Funk discovery are included. Downloaded codecs are preserved as supplied; renaming a file is not MP3 conversion.

## 1.27.0 update

Offline downloads use free phone storage without an app quota or song-count cap. Existing downloads remain in app-private device storage (uninstall/clear-data removes them). Library and storage management can delete each saved song. Saved Google sessions restore before sign-in UI; invalid/revoked sessions still require login. Downloads remain subject to source eligibility, free storage and transfer safeguards.

# Play Music

**[Download the latest signed Android APK](https://github.com/lakhan455/play-music/releases/latest/download/Play-Music.apk)** · [All releases](https://github.com/lakhan455/play-music/releases) · [Login preview](https://github.com/lakhan455/play-music/releases/latest/download/Play-Music-login.png)

Android 8.0+ · package `in.mehfil.music` · current source **1.30.0**

Install the signed APK as an update over the existing app. Do not uninstall to update: playlists, imported files and downloads are stored on the device. CI debug APKs use a different signing key and are not substitutes for the signed release.

## Current experience

- Refined Google-first login, loading/error/retry states and required artist onboarding.
- Home, Search and Your Library; language/style discovery, favourites, personal shelves and artist/language-based song radio.
- Parallel source search, known multilingual aliases, source/version labels and metadata-reviewed alternatives.
- Native audio playback, media notification, saved position, bounded reconnection and sleep timer.
- Durable download queue, inline button progress, pause/retry and unmetered-only settings for supported audio sources.
- Library list/grid, playlists, queue editing/undo, local audio and merged preference/collection backups.
- Matching LRCLIB lyrics with timed highlighting when available.

JioSaavn and Audius audio depend on source availability. YouTube uses a visible video player; it is not a native background-audio/download bridge. No worldwide-catalog, always-instant playback or universal download guarantee is made. Android may delay background jobs; force-stopped apps require reopening. Google sign-in does not enable cloud sync. Backup files contain collection metadata/preferences, not audio files or Google credentials.

## Verification and releases

`npm test` runs JavaScript regressions. Native JVM fixtures and browser checks are in `tests/` and `scripts/`. `DEVICE-QA-v1.22.md` records physical-phone checks that still need device evidence.

GitHub's **Background playback device check** supports an explicit `nativeOnly` instrumentation mode: it captures the real signed-out login screen and tests generated local audio, screen-off progress, Activity-close continuity, media notification, saved position and sleep timers. It does not forge a Google account, test real OAuth or certify online catalog playback. The default manual instrumentation mode still requires real sign-in.

**Publish signed APK release** verifies the prepared APK's hash, original certificate, source manifest and bundled web assets. It waits for the device workflow to pass on the same commit before publishing the immutable version tag and updating the stable latest-download link. No private signing material is committed or sent to Actions. Only a prepared, already signed APK is published.

## Build

Use Android Studio/API 36 and JDK 17, or `build-on-windows.ps1`. After web edits, run `python scripts/sync-web.py`. GitHub Actions builds debug artifacts independently; the original signing key is required for compatible signed updates.

## Backend

`backend/jiosaavn` contains the supplied MIT-licensed JioSaavn API source and project adapters. Owned API: `https://play-music-catalog-lakhan455.onrender.com/api`. Free hosting can sleep; API/CDN availability is outside the APK's control. Backend auto-deploy is off: publishing an APK does not automatically deploy backend changes. Keep credentials in server configuration, never in Git.

See `UPDATE-v1.23.md` for this update, `UPDATE-v1.22.md` for the consolidated feature set and `ROADMAP-15.md` for proposed next updates.
