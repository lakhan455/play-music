# Play Music 1.16.0

## First launch
Android shows Google sign-in before Home. After successful login, choose at least one favourite singer, then Done opens Home. Onboarding completion is stored per verified account ID; an existing valid sign-in session does not ask the user to sign in every launch. Sign-out pauses audio and returns to the login screen. Profile buttons display the signed-in user's Google photo, or the actual name/email initial if loading the photo fails. The old fixed L was removed. This is a client onboarding gate, not server authorization for the public music catalog. Playlists and imported files remain device-local and are preserved across sign-in/out.

## Playback
JioSaavn downloads can prepare playback after the first128KiB when the server declares a bounded complete file size. Android MediaDataSource reads through GrowingAudio, which waits for requested bytes and never returns unwritten bytes. The download continues and enters the96MiB completed-file cache only after size validation. Unknown-length responses retain complete-download playback. MediaPlayer preparation/decoder failure can fall back once to a renewed-link complete download. Download failure after playback starts stops with an error; cancellation unblocks the reader and removes the incomplete file. Seek ahead can buffer until those bytes arrive. This changes the download/decoder handoff, not the source's network latency.

A live Tora test made128KiB available after6995ms and completed7,537,501bytes after9465ms. This measures the shared Java downloader's available buffer, NOT actual MediaPlayer start on a phone. No subsecond playback claim is made.

Player buttons reflect loading versus actual playing; notification offers Cancel loading during startup. Buffering has a separate reported state. Cache storage controls show bytes/song count and clear completed cached audio while preserving the selected current song, playlists, likes and imported audio. Clear does not remove active partial downloads.

## Search and Home
Results rank title/artist matches ahead of unrelated results. Explicit Cover/Remix/Slowed/Live/Instrumental title markers are shown; unmarked songs are not falsely labelled original. Exact requested versions remain preferred. Provider isolation from1.15 remains. Home removes the redundant shortcut-tile block once listening history is present.

## Logo
A new mint/cyan P/play/ribbon icon concept was generated for approval. No app icon assets were changed without approval.

## Verification
40 JS tests passed. JVM tests verify early reads before completion, waiting for seeks into unavailable bytes, EOF, cancellation, network failure, actual AudioCache observer handoff before completion, reads after atomic rename, cache usage/clear/current-track preservation; existing cache correctness tests also pass. Native production and Android instrumentation sources compiled against API36. Mobile Chromium with a mocked native bridge checks required login, singer selection, per-account completion, real initial fallback, storage controls and logout gating; previous UI and generated-WAV browser playback fixtures pass.

No physical Android device/emulator is available. Real Google login, Android MediaPlayer progressive decoding, audio focus, lockscreen playback, screen-off persistence and network transitions MUST still be tested on a phone. Browser/JVM checks are not substitutes. Install over the existing app, keep the old app data, and report Playback details for a failure.

Device instrumentation prerequisite: manually finish real Google login and singer selection before running the smoke suite. It does not bypass production login.
