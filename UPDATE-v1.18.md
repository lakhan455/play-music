# Play Music 1.18.0

Applies the approved mint P logo to the launcher, splash and in-app branding. The launcher resource name changes to refresh stale icons.

Adds full-song JioSaavn downloads when a valid full stream is available, alongside eligible Audius downloads. Downloaded items play through local files; source-specific IDs preserve existing downloads. YouTube and restricted sources remain stream-only. Files are validated before being saved; cancellation and failed partial files are cleaned up.

Adds a bottom song menu, player swipe gestures, download progress/saved badges, removable recent searches and reduced-motion support.

Validation: 43 JavaScript tests; native download-controller and transfer fixtures; browser interface checks with a mocked Android bridge. A real Tora audio file downloaded successfully (7,537,501 bytes). Android sources compiled; no physical-device or emulator playback test was available. Network and provider availability still affect playback/downloads.
