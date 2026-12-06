# Play Music v1.10.0 — performance and listening flow

## Changes
- Compact Home banner and larger mobile song-menu/play touch targets.
- Home now interleaves songs from selected artists rather than using only the first artist. Shared songs are deduplicated, with up to 24 tracks shown. Requests run at a maximum concurrency of three and the refresh has a 25-second overall deadline. Missing providers do not prevent other singers' songs from appearing.
- A device-local Home snapshot displays immediately on return. A complete snapshot is reused for 20 minutes without another artist request. Stale snapshots remain visible while refreshing and survive an unavailable source. Refresh forces a new request; incomplete mixes expose Retry.
- Exact-query cached song matches now appear immediately while the normal unified Music/YouTube search refreshes.
- Artist pages support Popular, Latest and A–Z through validated catalog sorting. Find in loaded songs filters the current pages; Search all songs searches the artist name and entered title in the global search. Load more continues to fetch additional pages.
- Long song lists render 60 rows at a time with Show more loaded songs. The underlying collection, queue and playlist order stay intact. Artist portraits are retained across unrelated UI renders, and offscreen cards/rows use browser rendering containment where supported.
- Expanded player shows connecting/error feedback and a Retry song action. Browser stream requests have a hard deadline, audio preparation has an overall deadline, and retry requests a fresh stream while retaining the resume position. The native service now fails a preparation attempt after 30 seconds and invalidates obsolete callbacks.
- Original package ID in.mehfil.music, signing identity and collection storage keys retained. Version code 11, version name 1.10.0.

## Verification — 5 December 2026
- 30 Node tests passed, including multi-artist interleaving/deduplication, bounded parallel requests, cancellation, artist sorting validation and prior search/backup regressions.
- Browser fixture checks passed: two-artist mix, immediate saved Home without fresh artist requests, cached mix retained during source failure, artist latest/filter controls, failed-stream Retry followed by generated 75-second audio playback, 60-to-120-row list expansion, mobile overflow and no JavaScript errors. These specific failure/playback checks use explicit fixtures and generated audio.
- Live browser check: three selected artists returned a 24-track mix; artist Latest returned 10 tracks; Kesariya returned 38 combined Music/YouTube results and the spinner settled.
- The first live attempt could not load the artist source. Later direct provider/proxy checks succeeded and the repeated live flow passed. Provider availability and cold-start latency remain outside the APK's control; offline snapshots and Retry handle that case. No claim is made that the server always responds immediately.
- All native Android sources compiled against API 36 and converted to DEX. Java playback-order and sleep-timer checks passed. APK signature and package/version verified.

No Android device/emulator or ADB connection was available. Physical-phone, screen-lock and background-playback testing of this version has not been completed. Browser checks are not physical-phone verification.

YouTube still uses its visible official embedded player and external fallback. Video-specific embedding restrictions and native screen-off YouTube audio are not solved by this update. No production backend deployment or public release was performed.

Install over the existing app without uninstalling. Existing personal audio stays on its original device; collection backups do not contain audio bytes.
