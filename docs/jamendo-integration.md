# Row Music Jamendo integration — 1.32.0

Current scope: Jamendo independent-music search and stream-only playback in the browser and Android player, with attribution links and preserved playlists/backup. Existing offline downloads and imported audio remain separate. Jamendo is excluded from native download sources and its download flag is never treated as permission for offline listening.

Owner selected a free release with subscription deferred. This release assumes no advertising, subscription or other monetization. Before introducing ads/subscriptions or other commercial use, obtain an applicable agreement from Jamendo and update configuration. Free-to-download alone is not a blanket commercial license.

Server configuration (Render catalog service, Dashboard-managed):
- JAMENDO_CLIENT_ID: private runtime value supplied by the owner; never committed or bundled in APK.
- JAMENDO_ENABLED=true
- JAMENDO_USAGE=non-commercial

All three are required to enable the routes. Any other usage value blocks Jamendo calls. Read-only API access is sufficient; no Client Secret/OAuth is used for public search. Every playback re-resolves track metadata and verifies a supported Creative Commons license and approved HTTPS storage hostname. No stream URL is stored in backups or browser search metadata. A failed Jamendo search does not erase other providers' results.

Implementation:
- web/jamendo.mjs: bounded server-only adapter, attribution, validation, deadlines and 429 cooldown.
- backend/jiosaavn/src/jamendo.ts: catalog search/stream-resolution routes. The build copies the shared adapter into dist.
- Android MainActivity/PlaybackService and JamendoPolicy: catalog bridge and guarded native playback.
- web/public: optional provider in UnifiedSearch, source filter, stream-only controls and attribution links.

Validation uses synthetic metadata and generated silent audio only. No external song audio is fetched during tests. Live API metadata smoke tests can verify credentials/search availability but cannot certify playback on a physical phone or playback latency.

Official references checked 25 December 2026:
- https://developer.jamendo.com/v3.0/authentication
- https://developer.jamendo.com/v3.0/tracks
- https://devportal.jamendo.com/api_terms_of_use
