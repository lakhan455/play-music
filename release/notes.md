## Play Music v1.5.0 — black UI and three tabs

**The live full-song search problem is not resolved.** The configured shared source returned HTTP 429 for the reported Tora query during investigation. No replacement full-song connection was verified. This release improves the interface and personal library while keeping that limitation explicit.

- Exactly three primary tabs: Home, Search, Your Library.
- Playlists, liked songs, downloads, recent songs and the queue are grouped inside Your Library; playlist cards route directly to their songs.
- True black/charcoal theme across screens, status/navigation bars, dialogs, notification tint and the player. White labels, monochrome icons and green controls.
- Empty mini-player is hidden until a current/saved song exists.
- Search retains cached/local matches, a short typing debounce and pagination. A failed source is labelled unavailable, not “song not found.” Short previews are not substituted for full songs.
- Existing collection storage, backup compatibility, original signing identity, background playback and saved position are preserved.

### Verification
10 Node regression checks cover caching, cancellation, cooldown, pagination and resume. Android emulator checks cover the three-tab layout, black background, Library routes, playlists, playable local audio, background/media controls and restored state. Successful search examples in UI checks are fixtures, not live-provider success claims.

### Screens
Play-Music-Screens.zip contains 18 unedited Android 15 captures and an offline index.html gallery. Song names/collection entries use demo data. Extract the ZIP and open index.html to review all screens.

### Update
Install Play-Music.apk over the previous signed personal release; do not uninstall first. Version 1.5.0 / code 6, unchanged package ID and original signing certificate. Android 8.0+ with a current Android System WebView required. Local audio can be imported under Your Library > Downloads. New online songs require a functioning music provider.
