# Play Music 1.15.0 — third-party source search

Search now queries JioSaavn, Audius and the existing YouTube search independently. Audius adds public API-accessible audio, not a complete mainstream catalogue. Each source has a separate persistent cache/deadline and source tab. Audius pagination contributes to Load more. Likes, playlists, queue, backups, session restoration, sharing and native playback accept Audius tracks. Source labels distinguish JioSaavn/Audius/YouTube. Imported audio remains available.

Audius playback resolves fresh track metadata from discoveryprovider.audius.co and rejects gated/deleted/unavailable/opted-out tracks. It accepts only HTTPS cidstream URLs from explicitly allowed content-node domains. Native MediaPlayer streams this audio; it does not wait for a complete download or persist Audius audio files. The default Audius redirect was observed timing out; a fresh API-returned node successfully returned HTTP206 audio/mpeg (8192 bytes). Another track returned503, so availability is not guaranteed.

YouTube remains a visible official embedded player. Its existing backend search timed out during live checking; Search on YouTube opens the real external search results even when server search is unavailable. No bot API or private Telegram access was obtained. No new YouTube extraction/anti-bot bypass was added. Jamendo, Spotify and other services needing keys/contracts were not claimed as connected.

Playback errors offer Find other versions to run a fresh combined search. JioSaavn's verified complete-file cache and one transient retry remain unchanged from1.14; first playback still waits for the full download. Adding sources does not itself fix that startup delay.

Validation:38 JavaScript tests passed, Android native sources compiled against API36, mobile Chromium fixture verified independent source failure, Audius tab/label, resolved audio playback using generated WAV, favourites/playlist chooser and external YouTube fallback with no JS errors. Existing Library/player UI fixture also passed. Live Audius search returned results and one audio range probe succeeded. No physical Android playback or actual Google account sign-in test was performed.

Install over the existing app without uninstalling. Search a title/artist, select a source and play. If playback fails use Find other versions; report Playback details for any persistent device error.
