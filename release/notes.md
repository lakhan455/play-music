Play Music 1.25.0 — offline playlists, storage and playback timing

- One-tap downloads for saved playlists and Liked Songs: eligible sources only, deduplicated durable queue (up to 200 pending songs), inline completion percentage, stream-only counts and approximate 64–320 kbps size range. No download modal or custom download notification. Failed source downloads can be retried; availability is checked by the source.
- Storage manager separates saved downloads, unfinished downloads, imported native audio, temporary playback cache and device free space. Choose 100/250/500 MB or 1 GB download budget. Lowering the budget does not delete existing files. Remove individual offline copies explicitly; active playback files are protected. Clearing playback cache preserves offline downloads.
- Transfer budget is enforced for known and unknown-length responses. Small budgets no longer reserve 80 MB for each small song. Range validators and exact resume checks remain.
- Playback details expose cold-network/cache/offline path, resolution, ready and native player-start timings. These measure native request to player events, not exact speaker latency or guaranteed instant playback.

Validation: 65 JavaScript tests; real Java queue/transfer tests with fake Android/network adapters (atomic batch validation, duplicate handling, enqueue during active transfer, non-destructive budget updates, known/unknown-length budget enforcement); responsive mocked UI checks. Publication requires exact-commit Android emulator tests, including offline startup metrics, native local-audio controls, screen-off/background playback and account playback reset.

No real Google OAuth, live Supabase sync or all-catalog playback certification. Supabase sync still needs the owner's SQL setup described in supabase/README.md. Recommendations, crossfade, widgets and other unimplemented roadmap items remain pending. Imported/downloaded files are kept.
