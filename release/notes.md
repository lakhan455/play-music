## Play Music v1.4.0 — faster focused search and every screen preview

- Tap Search to hide Home immediately. Clear, recent searches and Back are available; results replace the Home feed.
- Matching saved songs show immediately. Successful online query/pages cache for 5 minutes, including across app restarts. Typing debounces for 400 ms, newer queries cancel older UI requests, and stale results cannot replace the current screen.
- Requests have a bounded 8-second UI deadline (Android search connect/read limits 3/4 seconds). HTTP 429 triggers a short cooldown instead of repeatedly hammering the source.
- Load more songs retrieves subsequent catalog pages of 30; search is no longer limited to the initial 24 songs.
- Removed the YouTube link button and video player.
- Updated Home tiles, Search, Liked, Playlists/detail/create/save/rename, Now Playing, Recent, Offline, Queue, Backup and Help with consistent spacing, colors, readable text and artwork fallbacks. Removed unnecessary collection storage writes every playback tick.
- Background audio, lock-screen media session, saved position and original collection storage remain compatible.

### All screen images
Download **Play-Music-Screens.zip** for 17 unedited Android 15 emulator captures. They use demo/local song labels and deterministic search responses to demonstrate layout and verify the search flow. They are not evidence of live catalog availability. Extract the ZIP and open index.html for a gallery of every screen, or open individual PNGs; read the included README.

### Verification and catalog limitation
10 Node regression checks pass. Android device checks cover focused search, pagination, repeat-query cache, custom playlist persistence, automatic player opening, playback beyond 30 seconds using generated local audio, background/notification controls and saved position. APK content, signing certificate and checksum are verified before publishing.

The live full-song source still returned HTTP 429 during this update. App-side speed improvements do not remove the external source's request limit or guarantee every song. Cached searches and imported local files work independently; failed full searches are never substituted with 30-second previews.

### Install
Install **Play-Music.apk** over the previous signed personal release. Do not uninstall first. Version 1.4.0 / code 5; unchanged application ID and signing certificate. Android 8.0+ and a current Android System WebView required. Manufacturer background restrictions and full phone power-off/Force stop can stop playback.
