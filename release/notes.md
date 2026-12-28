Row Music 1.33.0 (34)

- Fixed search text losing spaces and moving the cursor when debounced results load.
- Kept incomplete Hindi/other keyboard composition out of automatic searches.
- Reduced initial audio range reads from 64 KB to 16 KB and later blocks from 256 KB to 64 KB, reducing the bytes each slow-link read must wait for. Selected audio quality is unchanged.
- Added a short, silent two-piece logo reveal (550 ms), with a 650 ms cleanup fallback and reduced-motion bypass. It never waits for login or network.
- Preserved offline Downloads, session restore, playlists and Jamendo stream-only discovery.

Tests use synthetic metadata and silent audio. Actual song startup still depends on provider response, encoding and connection; these checks do not certify live-provider or physical-phone latency.
