# Real-device release checks — pending

Automated tests do not certify these phone behaviours. Install as an update without uninstalling and record phone model, Android version, network and measured startup delay (Player → Playback details).

| Scenario | Expected result |
| --- | --- |
| Play JioSaavn audio, lock screen for 10 minutes | Continuous audio; lock-screen play/pause/next work |
| Receive a call, then end it | Pause/duck according to Android audio focus; user pause must prevent unwanted resume |
| Disconnect Bluetooth/headphones | Pause immediately without loud speaker playback |
| Turn off internet during a stream, then restore | Position retained; bounded reconnect; no wrong-song switch |
| Switch Wi-Fi to mobile data | Playback recovers; unmetered-only downloads wait |
| Pause a download, close/reopen the app | Queue and pause state remain; Resume works |
| Swipe away app during queued downloads | Android-scheduled work may be delayed; queue must remain |
| Force-stop app, reopen it | Pending queue returns; Android does not run a force-stopped app until reopened |
| Interrupt a resumable download | Continue only if validator and byte range match; otherwise safely restart |
| Fill storage / deny notification permission | Clear actionable failure; collection metadata is preserved |
| Import an older backup | Merge collection; preserve existing audio files; no Google credentials in export |
| Use lyrics on an unmatched recording | Show unavailable, never substitute unrelated lyrics |

No physical phone or emulator was available in this workspace. These checks must not be reported as passed until run on a device.
