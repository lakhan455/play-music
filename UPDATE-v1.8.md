# Play Music v1.8.0

Home, Search, Library, playlist detail, dialogs and the expanded player share a refreshed charcoal/green listening-room design. The supplied VibeStream example was used as a layout reference only; the existing app and its saved collection format are retained.

YouTube: Home, Search and Library now include a YouTube shelf. Type a song name to search on YouTube, or paste a supported HTTPS YouTube video link to save it locally. Saved cards open the official YouTube page/app after pausing the existing audio player. Entries survive restart and can be removed. Entries currently use the video ID as their label; automatic title lookup is not implemented. YouTube is external playback, not native in-app audio, offline downloading or background streaming. The experimental extractor in the backend is not connected to this interface. No YouTube API key or live in-app YouTube search integration is claimed.

Validation: 18 Node tests passed, JavaScript syntax check passed, Android web assets synced, APK signature verified with the same certificate as v1.7, package ID in.mehfil.music retained, version code 9. Existing native bytecode was verified identical to the v1.7 signed APK before packaging the new assets. Browser screenshot verification could not run because the installed Chromium executable is missing. Physical-device UI/playback validation is still required.

Install the new APK over your existing app; do not uninstall. No public deployment or GitHub release was performed.
