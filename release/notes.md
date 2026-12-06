Play Music 1.24.0 — account collections and optional sync

- Account-scoped likes, playlists, history, queue and preferences. Explicit old-device import merges safely and retains original data; imported/downloaded audio remains device-wide.
- Optional manual Supabase collection merge, native-only session tokens, revision conflicts and stale-account response protection. Owner-only SQL is included in supabase/library-sync.sql. The database must be set up before sync works; real database/RLS and Google OAuth are not certified by mocked checks.
- In-app stable GitHub update check with numeric version comparison, expected repository/APK validation and explicit release-page opening. Android retains control of installation/signature verification.
- Source dashboard shows observed search-provider states and native playback failure information; no fabricated uptime or all-songs guarantee.

Validation: 63 JavaScript checks; responsive mocked account/login UI checks; production and instrumentation Java compilation. Release publication requires the exact-commit native emulator local-audio smoke workflow. Real catalog availability, Google OAuth, live Supabase writes and physical phone behaviour still require user/device validation.

Cloud merge is manual and additive: local deletions do not propagate; simultaneous edits stay local for the next sync. No audio-file or credential upload. Roadmap items 5–15 remain proposed.
