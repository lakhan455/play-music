## Play Music v1.3.0

- Selecting a song opens an olive Now Playing card automatically: large cover, title/artist, elapsed/remaining time, seek, play/pause, skip, shuffle/repeat and volume.
- **Save to playlist** in the player opens your own playlists. Create a new playlist with the current song, or add it to an existing one. Collections stay on this phone and survive app reload/update.
- Real song artwork is loaded into the Android media session and media notification; imported files use embedded covers when available. The final lock-screen layout belongs to Android and differs by phone/version.
- Removed automatic Apple 30-second preview substitution when full-song search fails. Older saved preview entries offer Find full song; they are preserved in collections and backups but cannot play as full tracks.
- Native playback rejects unexpectedly short streams for long catalog songs. Full local audio continues past 30 seconds and retains background controls and resume.

### Important catalog limitation
The third-party full-song source returned HTTP 429 during release verification. This release does not claim that online full-song availability has been restored. It shows an honest unavailable message rather than playing a 30-second substitute. Retry later, or use Offline > Import audio for your own full songs. No API key is needed; importing and saving a playlist are different operations. Saving a catalog entry is not an offline download.

### Verification
Node regression checks passed for unavailable-source handling, CDN selection and resume validation. Android emulator checks cover playback beyond 30 seconds with a generated 75-second local WAV, screen-off playback, notification controls, Activity close, saved position, automatic Now Playing opening and custom-playlist persistence across reload. No physical-phone or live full catalog playback verification is claimed.

### Update
Install Play-Music.apk over the previous signed personal release; the package ID and original signing certificate are unchanged. Do not uninstall first. The old Mehfil-Music.apk URL remains an identical compatibility alias. Android 8.0+, current WebView; online tracks need internet. Power-off and Force stop stop audio. Official YouTube video playback remains separate from the native audio service.
