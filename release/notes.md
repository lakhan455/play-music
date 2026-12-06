Play Music v1.23.0

- Refined Google-first login with the approved logo, clearer typography, branded Google button, busy/error/retry states and browser-return recovery. Artist onboarding stays required.
- Consolidates the v1.8–v1.22 feature set into the public GitHub source: language discovery, parallel search, metadata-reviewed alternatives, native recovery, durable downloads, personal Home/radio, lyrics, Library/queue controls and preference backup.
- Keeps the original package/signing certificate. Install Play-Music.apk as an update without uninstalling. Existing collections and files stay on the device.
- The stable latest-download link now follows this published release.

The release gate checks APK hash, original certificate, bundled web assets and matching source manifest, and requires native emulator checks for this exact source commit. Native tests use generated local audio and a signed-out login capture; they do not certify real Google OAuth, online catalog playback or physical phones. See Device-validation.txt for the actual emulator result.

Source availability and download permissions apply. YouTube remains a visible video player, not a native audio/download bridge. Android may delay background work. Cloud sync is not enabled. ROADMAP-15.md lists proposed next features, not completed additions.
