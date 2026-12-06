# Play Music 1.14.0

Added: Library artist filter and list with portraits, artist chooser shortcut, library search across saved songs/playlists/artists, playlist song filter, remote collection shuffle, direct expanded-player playlist/share/queue controls, track-menu sharing, Android system share sheet. Local imported audio is labelled Local files. No placeholder device casting or concert features are shown. Music sharing opens a JioSaavn title/artist search; YouTube sharing uses its watch URL. Library collections remain device-local. Supabase login from 1.13 remains enabled.

Playback: one bounded automatic retry for network socket/timeout errors, truncated downloads and HTTP502/503/504, alongside the existing renewed-link retry for403/404/410. The60second overall startup deadline and complete-file cache validation remain. No instant-first-play claim: first play still downloads the complete audio before local preparation.

Checks: 34 JS tests pass; native Java compilation passes; cache completeness/reuse/cancellation/truncation/HTTPerror/cleanup checks pass. Mobile Chromium fixture checks Library artists/search, playlist filtering, actual generated-WAV playback, share fallback and queue, with no JS errors. Live catalog Tora full download through Java AudioCache:7,537,501bytes in6,362ms; cached lookup1ms. This tests downloading, not Android MediaPlayer playback. No physical phone/emulator playback or Google login test performed.

Install over existing app without uninstalling. Test a song, then replay it. If it still fails: Player > Playback details, send the code, failure stage and received byte count. Those observations are required to identify the remaining phone-specific cause.
