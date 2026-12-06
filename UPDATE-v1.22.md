# Play Music 1.22.0 — consolidated update

## Delivered

1. Local personal Home: Daily Blend draws from favourites, home songs and history; Rediscover uses older listening history. Artist spacing, recording duplicate removal and remembered radio skips keep mixes varied. This is local curation, not a trained recommendation service.
2. Song radio: explicitly starts from artist and selected-language search matches. Native audio sources form a finite queue; the seed recording, duplicates and remembered skips are excluded. YouTube videos keep their separate visible player.
3. Playback recovery: save playback position, wait for validated connectivity and reconnect at 2/5/15-second delays, stopping after three recovery retries. User pause/stop/track changes invalidate delayed retries. A buffering stall has a deadline. Audio focus/headphone controls remain in the native service. These need real-device verification.
4. Durable downloads: native queue of up to 20 tasks survives reopening, with persisted pause and unmetered-only choices. Android JobScheduler schedules work without a new custom download notification. Resume uses Range + If-Range only with a matching validator and exact Content-Range; otherwise safely restarts. Completed file/metadata registry is compatible with prior versions. Retries are bounded, storage limits remain 80 MB/file and 500 MB total. Android may delay jobs; force-stop blocks background work until reopening. No uninterrupted-background guarantee.
5. Search: Songs/Artists/Playlists tabs, paged catalog entity results, version filters and optional known-alias suggestions. Filters remain selected while the same pending query completes.
6. Lyrics: explicit LRCLIB lookup for the current recording, strict metadata/duration match, synced line highlighting, line seek and follow toggle; plain-lyrics/unavailable states when timing or matching lyrics are missing. No lyrics are fabricated. A live LRCLIB probe returned synced/plain lyrics; browser fixtures separately tested the interface.
7. Queue: Play Next, Clear and Undo, alongside existing reorder/batch edit. Song radio ends after its queue rather than looping the same list. Queue updates are sent to the native service.
8. Player polish: existing artwork colours/mini-player gestures retained, new lyrics view, larger mobile touch targets and reduced-motion support.
9. Backup: collection exports include artist/language/display preferences. Restore merges, validates and preserves existing files; credentials/audio files are not exported. Older v1 collection backups remain supported. Optional cloud sync has not been enabled.
10. QA/diagnostics: first UI-frame timing and queue/cache context in Playback details; a real-device checklist is included. There was no connected Android phone/emulator; screen-lock, calls, Bluetooth and OS process lifecycle tests are pending.

## Validation

58 JavaScript tests. Native JVM fixtures cover persisted queue/pause, two-source IDs, duplicate/cancel handling, unmetered constraints, safe range resume/restart/validator rejection and bounded recovery policy. Browser fixtures with mocked native bridge/lyrics provider cover personal shelves, filters/entity search, radio, lyrics highlight/seek, queue undo, preferences export/restore, reopened durable download UI, inline downloads, language/Library regression. Production and instrumentation sources compiled; signed APK/package assets verified. No claim of real-phone playback, latency or battery performance certification.
