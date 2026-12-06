# Next 15 major updates

v1.24 implements priorities 1–4. Cloud sync requires the included SQL to be installed and live owner-isolation checks before production use. v1.25 adds one-tap saved-playlist downloads (up to 200 queued eligible songs), measured startup stages and a download storage manager. Remaining audio/platform/recommendation updates are still proposed.

| Priority | Update | User benefit |
| --- | --- | --- |
| 1 | Account-separated collections | Switching Google accounts does not expose or mix another account's local collection |
| 2 | Optional Supabase cloud sync | Restore playlists/favourites/preferences on another device, with owner-only database policies and conflict handling |
| 3 | In-app GitHub update checker | Clear version/changelog, explicit download action and unchanged signing identity |
| 4 | Provider health and recovery dashboard | Distinguish source outage, expired link, connectivity and unavailable recording |
| 5 | One-tap offline playlists | Group downloads, per-playlist completion and storage estimates |
| 6 | Storage manager | Adjustable caps, per-song sizes, safe cleanup and clear cache/download separation |
| 7 | Improved recommendation controls | Mood/language preferences, artist exclusions and explainable “why this song” |
| 8 | Optional continuous radio | Refill a finite batch without repeating recent recordings; explicit opt-in |
| 9 | Gapless playback and optional crossfade | Smoother transitions for compatible native audio, with an off switch |
| 10 | Equalizer and volume controls | Device-supported EQ, saved presets and clipping-aware settings |
| 11 | Bedtime fade | Gradually reduce volume before the existing sleep timer stops playback |
| 12 | Playlist sharing/import | Share metadata-based playlists; avoid persisting expired stream links |
| 13 | Android home-screen widget | Useful play/pause/next and current-song shortcut without opening the app |
| 14 | Android Auto integration | Appropriate native browsing and media controls for driving |
| 15 | Accessibility and device performance programme | TalkBack, large text, high contrast, battery/network testing and measured startup/playback baselines |

Suggested order: 1–4 first, then 5–8, then audio/platform extras. Cloud sync needs schema and row-level security; login alone is not sync. Catalog coverage, full playback/download access and source restrictions continue to apply.
