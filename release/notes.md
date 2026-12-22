Play Music 1.28.0 (version code 29)

- New Listening Room design: warm ink/copper palette, distinct buttons, rounded artwork and a redesigned Home, Library and player.
- Downloads shows only completed saved songs with play and delete actions. Remove queue/pause/Wi-Fi controls and migrate old paused/Wi-Fi-only preferences so they cannot silently block downloads.
- Saved audio and completed cache hits open without waiting for a network worker. Original catalog IDs also use their downloaded copy when queued.
- Online audio starts directly in Android MediaPlayer instead of waiting for the temporary whole-file cache transfer. Normal source resolution, Android buffering and recovery still apply.
- New installations default to High audio quality, up to the source's available 320 kbps. Existing explicit quality preferences are retained. Downloads select the highest available source quality, without transcoding or upscaling.
- Add Phonk and Funk discovery. YouTube stays in the official visible player; Find an audio recording searches separate music sources and lets the user choose a recording and save it where downloads are supported. This is not YouTube-to-MP3 extraction, and no complete YouTube catalog coverage is claimed.

Original signing identity retained. APK and AAB have matching source assets/code and version code 29. See Device-validation.txt for the exact Android result. Local and synthetic fixtures do not certify every live source, Google sign-in, recording availability or playback speed on all phones/networks.
