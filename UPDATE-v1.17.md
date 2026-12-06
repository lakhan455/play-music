# Play Music 1.17.0 — style and offline downloads

## Interface
Unified mint accent, consistent line SVG icons for main player actions, compact four-action row, two-line song titles, artwork-colour player background, improved fallback art, Library spacing and a profile card with Google photo/name, singer preferences, Downloads and storage controls. Downloads appear as their own Library tab with search, sorting, Play all, offline labels and Remove controls. Original app icon is unchanged pending logo approval.

## Offline downloads
Downloads are implemented for Audius tracks explicitly marked downloadable and not gated/restricted. Metadata is fetched fresh before requesting the official download endpoint; cached search hints never authorize a download. JioSaavn and YouTube are streaming-only in this feature, labelled Stream only. Imported audio already works offline. This release does not claim every track supports downloads.

A separate bounded worker saves audio under app files/music (not the evictable streaming cache), validates status/MIME/size/completeness, syncs and renames the complete temporary file, and commits its metadata. UI shows progress, cancel and failure. Maximum80MiB per file,500MiB total with80MiB reserved before starting each download; downloads are never automatically evicted. Keep the app open until complete; this is not an Android system background download service. Cancellation and failed responses remove partial files. Old abandoned partial files are cleaned after24hours.

Offline tracks use local-file playback, including seeking, playlists and native media controls. Cache clear preserves offline downloads and imported files. Removal protects the currently selected active track. Playlist/like references are preserved; deleting downloaded audio may leave a saved reference requiring the online song again. Artwork may fall back to bundled art offline. Android backup/export of collection lists does not include audio files.

After a previous verified Google sign-in, a network failure during session refresh permits local library access using the encrypted saved profile (labelled offline); it does not extend an access token or grant authenticated server permissions. Explicit revoked/invalid refresh responses400/401/403 still clear the session. A first Google login still needs internet.

## Verification
42 JS tests passed. JVM tests check complete downloads, HTTP/MIME/size rejection, cancellation, unsafe redirects and partial cleanup. Mocked Android controller tests check permission resolution before fetching, saved file/metadata, reopening without network, denied downloads without erasing existing files, current-file protection and removal. Google auth JVM checks include offline saved-profile access while preserving revoked-session rejection. Native and instrumentation Java sources compile against API36.

Mobile Chromium fixtures verify the download progress/completion UI, Library listing, local playback command with network disabled, Offline badge, removal and no JS errors. Login/onboarding/profile and prior search/player/playlist UI fixtures pass. These use a mocked native bridge; no physical-device download, Google sign-in or MediaPlayer playback has been verified. The existing progressive pipeline is unchanged from1.16.

Install over the existing app without uninstalling. Find an eligible Audius song > More > Download for offline. After completion open Library > Downloads, turn off internet and test playback. Keep original imported audio and backups separately.
