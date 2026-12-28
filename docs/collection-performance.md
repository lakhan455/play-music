# Collection loading and caching (1.35.0)

The collection timeout is a metadata failure, distinct from native audio preparation.

- Public metadata work is shared by URL. Cancelling one screen stops its wait, while another consumer can still receive the same response. An account switch aborts the shared request and prevents late writes.
- Up to 16 artist/playlist pages (512,000 serialized characters) persist per account. Pages are fresh for five minutes and may be displayed as saved data for up to 24 hours. Expired lists are labeled as saved, a refresh is attempted, and Retry remains visible on failure.
- Cached stream hints retain their original expiration. Restore validates supported sources and HTTPS hosts. Metadata caching does not download audio or extend stream expiration.
- The backend caches successful, bounded public artist/album/playlist/song metadata for two minutes, in addition to existing song-search caching. At most 64 upstream responses under 512 KiB each are retained in memory. Failures are not cached. Station creation, authenticated data and unrelated endpoints are excluded.
- All custom native and web launch animations have been removed.

These paths are tested with synthetic metadata and generated silent audio. First uncached data still requires a responsive server/provider. The Render Free plan and billing are unchanged; cache misses after an idle restart still incur that platform's startup delay. This change does not promise instant live-song playback.
