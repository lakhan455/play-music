# Play Music v1.11.0 — music-first design and faster playback path

## Design
Removed the welcome banner and duplicate Home chips. Home now starts with a greeting and search icon, followed by Recently played when history exists, Made for you, artists and playlists. Recent listening uses compact tiles. Artist portraits remain circular and album art square. Song title/artwork is tappable and keyboard-accessible; each row exposes only its overflow menu. Secondary player controls (queue, volume, playlist save and sleep timer) move into the player options sheet. The mini-player has a real progress line and uses artwork colour when available. Added skeleton placeholders, simplified Library naming and a list layout default for new preferences. Existing layout preferences and personal collections are preserved.

## Playback changes
The live search and artist responses already contain full-song CDN URLs. Earlier versions dropped those fields and requested song metadata again on every play. This release retains short-lived validated URLs and uses them directly. Browser and Android caches are bounded and expire after ten minutes. Legacy items without a fresh hint still resolve metadata. Explicit Retry bypasses cached URLs. A failing direct URL gets one fresh lookup attempt; older pending browser requests cannot overwrite a newer forced refresh. URL validation only accepts HTTPS Saavn CDN hosts without credentials or nonstandard ports. Existing highest-quality selection is preserved.

Android adds two silent prepared-player slots for the first visible music results/Home candidates. The service adopts a warmed player instead of creating and preparing it again. Unused slots expire after 90 seconds, obsolete slots are released and borrowed players transfer ownership to the service. For sequential playback, the next song is warmed during the last 20 seconds; shuffle/repeat do not predict an incorrect next track. No song is audibly played before selection. This opportunistic preparation can use mobile data before a song is tapped. It is memory buffering, not an offline download. Preparation is bounded to two slots.

The service uses two lookup workers and skips obsolete requests, so a previous track's slow lookup is less likely to hold up a new selection. Preparation deadlines and the existing retry UI remain.

## Evidence and limits — 5 December 2026
- 34 Node tests passed, including direct-link zero-lookup behavior, CDN URL validation, freshness, lookup coalescing, force-refresh races and all prior search/mix/backup regressions.
- Native stream policy checks passed; all Android sources compiled and converted to DEX.
- Browser fixture tests verified Home/search navigation, banner removal, overflow-only song rows, row tap, player options and automatic stale-link recovery. Generated audio started in approximately 0.36 seconds with zero extra metadata calls. This is a controlled fixture, not an internet or phone speed claim.
- Live search and artist responses contained full-song URLs. Their catalog round trip took about 6.3 seconds in the probe, which the new direct-link path removes from the tap-to-play sequence.
- Live full-length browser playback succeeded at duration 315 seconds with zero catalog lookups on tap. Startup still took 11.665 seconds because of media delivery/buffering. Separate first-64KB CDN probes took about 7 seconds at both 160 and 320 kbps, so lowering quality would not remove that observed first-byte delay. Quality was not lowered.
- The Android prepared-player optimization was compiled and reviewed but was not exercised on a physical device or emulator; no ADB/device was available. Instant playback on every song/network is NOT verified. Unprepared songs, expired links, server cold starts and YouTube embeds can still wait on the network. This release does not claim to eliminate CDN latency or embedding restrictions.
- Package in.mehfil.music, version 1.11.0, version code 12, original signing certificate verified.

Install over the existing app without uninstalling. No public release or backend deployment was performed.
