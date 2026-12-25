Plus Music 1.31.0 (32)

- App display name changed to Plus Music; package and saved libraries retained.
- Bounded HTTPS range reads allow the native player to read required audio bytes and seek without waiting for whole-file buffering, with direct-stream fallback.
- Warm upcoming stream metadata and coalesce simultaneous catalog lookups. Selected quality is retained.
- Correct remote preparation timeout handling and ignore stale player callbacks.
- Includes the existing playlist explorer, clean controls, startup animation and offline Downloads from 1.30.

Validation uses generated silent audio and metadata fixtures. Live catalog/CDN latency, physical phone behavior and real Google OAuth are not certified by these tests. Network/provider speed still affects online playback.

Play Console main store listing name must be changed separately to Plus Music. Existing package in.mehfil.music is unchanged.

Native range tests use a 20-minute silent WAV: short files may be buffered fully by Android. The range cache is bounded, but Android decides how much source data it requests.
