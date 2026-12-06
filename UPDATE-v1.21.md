# Play Music 1.21.0

Adds common Hindi/Punjabi/Korean artist/title aliases, Unicode-preserving matching and bounded one-character typo tolerance for saved music/ranking. This is not universal transliteration or automatic spelling correction for every language. Original query runs first across existing providers; an extra known alias query runs only when that provider returns fewer than five tracks. Original matches appear immediately. Alias pages preserve catalog pagination; caches and cancellation prevent stale requests replacing current results.

Expands explicit version tags (lofi, sped-up, acoustic, remaster). Keeps distinct source identities and recordings instead of deleting alternatives based on title alone. Downloaded tracks now participate in instant local search.

Find alternate versions is available from song menus and playback failure recovery. Title, artist, version and known close duration must match before a result enters the strong-metadata group. Wrong artist/version or unknown duration stays in Other results. Metadata does not prove identical audio. There is no automatic source switch: a user tap chooses the alternate. Saved files can be offered alongside online matches.

Shows source capabilities (offline file, full-song source, YouTube video/stream only), and marks recent failed playback attempts for this app session. Source capability is not a successful stream probe or a guarantee of availability. Existing native stream URL freshness/renewal, caches, downloads, language discovery and Library controls remain.

Validation: 52 JS tests covering aliases, typo limits, variant safety, strict metadata comparisons, early independent provider results, alias caching/pagination/cancellation and existing features. Browser tests with mocked Android bridge cover alternate grouping, no automatic play, explicit selection, inline downloads, offline file selection and language/Library navigation. Android production/instrumentation compilation and signed packaging verified. No physical Android or emulator playback test was available. Download queue persistence after process termination is not implemented.
