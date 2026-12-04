## Play Music v1.2.0

- Renamed the Android app to **Play Music** while preserving its existing package ID and collection storage.
- Native foreground audio service keeps streamed songs and imported audio playing with the screen locked or the player screen closed.
- Android media notification and lock-screen play/pause, previous/next and seek support through a media session.
- Last song, playback list and position are saved. Reopen to continue from that point with Play; reopening does not unexpectedly autoplay paused music.
- Redesigned navigation, compact mobile mini-player and a larger Now Playing panel.
- Audio focus handling for other apps/calls, pause on headphone disconnect, and private native copies of imported songs for background playback.

### Verified
Android emulator smoke test passed: position advanced with the screen off, audio continued after Activity close, notification pause worked, and the track/position survived stopping the service and reopening. The web UI also restored a real song at its saved position. GitHub Android build passed. Physical phone models and manufacturer battery restrictions can behave differently.

### Install / update
Download **Play-Music.apk** and install it over the original personal APK. Same signing certificate and package ID; no uninstall is needed for compatible previous personal releases. The old Mehfil-Music.apk link is retained as an identical alias. A previously installed GitHub CI debug build has a different signing key: back up your collection before changing installations.

Requires Android 8.0+ with an up-to-date Android System WebView. Online songs need internet; unofficial catalog availability varies. Official YouTube videos use YouTube's player and are not handled by the background audio service. Powering the phone fully off or force-stopping the app stops playback.
