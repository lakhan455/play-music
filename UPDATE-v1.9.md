# Play Music v1.9.0

## Changes
- One search for the music catalog and YouTube. Each source finishes independently and its results appear immediately; the loading state ends even if a request ignores cancellation. Separate source status, retry, cancellation and source filters are included. Music search has an 18-second UI deadline; YouTube has a 28-second deadline. Cold or unavailable providers can require retrying.
- Removed the separate YouTube URL input and saved-link shelf. YouTube result cards open an on-screen official YouTube embedded player, with Open in YouTube as a fallback. Search metadata is fetched from the already-deployed owned backend. No new backend deployment was required.
- First-open artist selection with 23 verified catalog artists and bundled portraits, plus catalog artist search. Choose artists, select Done, and Home shows the selected artists and songs from the first selection. Preferences persist on this device and can be edited later.
- Artist pages retrieve actual artist songs by ID and support loading additional pages. Home includes six real catalog playlists including Bollywood Love Songs, Punjabi hits, Hindi chartbusters, romance, workout and dance.
- Rebuilt the shared interface: charcoal surfaces, circular artist photos, artwork shelves, source filter chips, compact song rows and overflow menus, playlist artwork, mini-player and expanded player. Uses the supplied screenshot for layout direction without copying its watermarked artwork.
- Retains package ID in.mehfil.music, original signing certificate, existing collection keys and backup compatibility. YouTube saved-track metadata is supported in backups. Imported audio files remain on their original device.

## Playback limits
YouTube playback uses its visible official video player and may be blocked for a particular video, account, region or WebView. The tested embed displayed “This video is unavailable”; Open in YouTube remains available. No claim is made that every YouTube video plays inside the APK. YouTube playback is not an offline download or screen-off native audio stream. Embedded playback stops when its dialog closes or the page leaves the foreground. Native queues play music-catalog/local audio; YouTube videos are opened individually. Mixed saved playlists retain YouTube items for individual selection; native Play all plays their music tracks.

Catalog coverage is provider-dependent; “all songs” is not guaranteed. Artist selection is device-local onboarding, not a new account login system. The first Home song shelf uses the first selected artist; all selected artists have their own browsable song pages.

## Validation on 5 December 2026
- 25 Node tests passed, including hard deadlines for unresponsive requests, independent provider results, cache separation, cancellation, pagination, collection routes and YouTube backup validation.
- Java playback-order and sleep-timer checks passed.
- All Android native sources recompiled against Android API 36 and converted to DEX.
- Browser checks passed: onboarding selection/persistence, Home, artist browsing from 10 to 20 songs, search source filters, Library and no horizontal overflow at 390px.
- Live “Kesariya” search completed with 30 music catalog results plus 8 YouTube results. The spinner stopped.
- A real catalog song returned a duration of 315 seconds and played to position 3.221 seconds in the browser, with no media error. This does not verify playback on a physical Android phone.
- Bollywood Love Songs returned 26 available tracks at test time. Counts may change with catalog availability.
- Browser failure simulations passed: stale result suppression, unavailable sources, retry visibility and cancelled searches. These particular error checks used explicit test fixtures.
- Signed APK verification checks the original SHA-256 signing certificate and package/version identity. Version code 10, version name 1.9.0.

Install the APK over the existing app. Do not uninstall the existing app. No physical-device test, Android emulator run, public release or production deployment was performed in this update.
