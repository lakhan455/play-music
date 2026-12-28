Row Music 1.34.0 (35)

- Moved Android logo assembly to a native overlay that starts on its first actual draw. The short silent reveal no longer expires while the WebView is still starting. Android reduced-motion settings are respected.
- Added separate visible server-connection, audio-source connection and audio-loading stages with elapsed time. Online audio is no longer mislabeled as cached audio.
- Kept the search spacing/cursor fix and offline saved-song playback.

The online-loading complaint is not claimed resolved: the catalog is hosted on Render Free, which can sleep while idle. Health requests from the development environment timed out, and Render logs showed a new server start. No hosting plan or billing was changed. Online timing on the user's phone remains unverified. Tests use synthetic metadata and silent audio only.
