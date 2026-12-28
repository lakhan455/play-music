Row Music 1.35.0 (36)

- Removed the custom native and web launch animations.
- Saved artist and playlist pages now survive app restarts, render immediately when revisited, and remain visible when a refresh fails. Saved lists are labeled clearly; a visible Retry remains available.
- Deduplicated collection requests so cancelled Home renders do not repeatedly restart the same metadata lookup. Account changes still cancel and isolate pending work.
- Added short server-side caching for public artist, album, playlist and song metadata to reduce repeated upstream lookups. Failed responses are not cached.
- Kept valid stream hints within their original expiry; no audio quality reduction or full-song startup download was added.
- Collection errors distinguish source availability, rate limiting and network timeouts.

The hosting plan remains Free. These changes reduce repeated work and preserve saved lists; first uncached requests still depend on server/provider availability. Tests use synthetic metadata and silent audio, not copyrighted live-song playback. Physical-phone startup speed is not certified.
