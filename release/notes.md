Play Music 1.26.0 — ribbon logo and signed Android App Bundle

- Replaced the old logo with the supplied ribbon/play identity in polished platinum silver. Applied to the adaptive launcher icon, system splash, login, app branding and playback fallback artwork. A new launcher resource name and safe padding avoid stale branding references and cropping.
- Three raster finishes included: Platinum (installed), Ice Titanium and Mint Silver. The original supplied reference was used for generated finish edits; no text/corner sparkle in the final marks.
- Added a signed Play-Music.aab for Play Console upload, alongside the directly installable Play-Music.apk. Both use the existing signing identity and version code 27. The AAB is not directly installable on a phone.
- Reproducible external-toolchain build script generates APK and AAB from the same AAPT2 resources and compiled code. Private signing files remain outside the repository. Packaging is not Play Store submission or approval.

Validation: 65 JavaScript regression checks; production/instrumentation compilation; exact APK/AAB code and web-asset equality; original APK and AAB signing certificate; bundletool validation and signed universal APK generation; mocked login layout checks. Publication waits for exact-commit Android local-audio/background playback and current native login screenshot checks. Real Google OAuth, online songs and live Supabase sync are not certified by these tests.

Existing Library/download features are retained. Supabase sync setup remains described in supabase/README.md.

CI reliability: pinned the test-only JSON library with SHA-256 and upstream public-domain license, removing a rate-limited test download. App package bytes are unchanged by this CI repair.
