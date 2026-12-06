# Play Music v1.12.0

The v1.11 phone screenshots showed a real native preparation timeout. The earlier browser playback tests did not verify that phone failure. This release replaces the Android direct-URL and speculative prepared-player path with explicit HTTP delivery into a bounded private complete-file cache, then local MediaPlayer playback. Removed WarmAudio. Downloads have validated CDN destinations, bounded redirects/timeouts/file sizes, content-type/length checks, cancellation cleanup and progress. Complete files are atomically promoted; partial responses never become playable cache entries. Cache hits avoid fresh stream lookup and download. Expired/refused links receive one fresh lookup retry. Duplicate error text is hidden, and playback details show stage, failure code, bytes and elapsed startup time.

The browser player remains a streaming implementation; Android owns the new file-cache path. The cache is 96 MB for complete files with a 40 MB per-file maximum, and the OS may evict it. This is not an unlimited/offline-download feature. Existing imported files and personal collections retain their keys and locations.

Google sign-in code is added with an external browser flow, Google-verified ID tokens on the backend, nonce/state checks, one-use PKCE-bound handoffs, signed app sessions, encrypted Android Keystore storage, app return handling, profile display and sign-out. Only basic Google identity scopes are requested. Cloud library sync is not implemented. Google Cloud console returned HTTP 403/Site Unavailable; no project/client was created. Login is NOT activated, and the backend has NOT been deployed. See Google_Login_Setup_v1.12.md for the required owner setup and deployment. The UI explicitly shows setup pending until a configured backend is available.

Verification on 5 December 2026:
- 34 app Node tests and 7 backend Node tests passed.
- Java AudioCache checks passed for complete file reuse, cancellation, HTTP403, truncated responses and temporary cleanup.
- The actual Java cache downloader fetched the 7,537,501-byte Tora file in 7,770 ms. Its next cache lookup took 0 ms with no download. ffprobe verified AAC and duration 179.332993 seconds. This measures the data/cache path, not physical-phone playback startup.
- Browser fixture checks passed for download percentage, one visible error, stage/code details and unconfigured Google login. Previous row/player navigation and stale-link recovery fixtures passed.
- Native sources and the revised Android instrumentation test compiled. The instrumentation now includes a deterministic generated cached-file playback case instead of the obsolete v1.7 screen-capture flow. It was NOT run: no device/emulator/ADB was available.
- APK package in.mehfil.music, version code 13/name 1.12.0, original certificate verified.

The user's specific physical-phone failure has not been re-tested on that phone. No permanent/instant online playback guarantee or live Google sign-in success is claimed. First download still depends on network/CDN availability; cached repeat playback removes that dependency until eviction.
