Play Music v1.6.0

- Replaced the failing shared catalog with your own Free Render backend in Singapore.
- Live verification: Tora and Kesariya search returned HTTP 200. Tora's 179-second track supplied a 320kbps link; its audio CDN accepted a byte-range request with HTTP 206. ffprobe confirmed the fetched AAC media duration is 179.33 seconds, so the tested file is not a 30-second preview.
- Search waits 600ms after typing stops and requires at least three characters. Older requests are cancelled; repeated queries use a 20-minute persistent cache.
- The backend caches searches for 20 minutes and shares simultaneous identical requests. Fresh playback URLs are resolved when a song is played.
- Free Render can sleep after inactivity. The first uncached search can take around a minute while it wakes up; the app now allows that wait. Warm-server logs for the tested query were 249ms, then 5ms from the backend cache, excluding network latency.
- Existing black theme, three tabs, personal playlists, background media controls and saved playback position are retained.

Install Play-Music.apk over the previous version. Keep the installed app and its data; uninstalling deletes the local collection. No API key is needed for this setup. Provider availability and catalog completeness are not guaranteed. Endpoint checks do not establish online playback on the user's physical phone; Android emulator playback tests use local generated audio.
