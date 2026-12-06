# Play Music 1.23.0

Refines the Google-first login with the existing approved logo, restrained mint/black background, clear step indicator, legible headline, branded Google CTA and compact feature hints. Adds accessible busy state, duplicate-tap guard, actionable errors, correct disabled state when sign-in is unconfigured and account recheck after returning from the browser. Artist onboarding remains required. No password form or test account bypass is added to production.

Synchronizes the existing v1.8–v1.22 implementation to GitHub, including durable downloads, language discovery, source matching, radio, lyrics and collection controls. Keeps the original signing identity/package/data.

Release automation verifies the exact prepared APK, certificate, checksum, source manifest and bundled web assets, and requires the native emulator workflow on the same source commit. CI nativeOnly instrumentation tests generated local audio and the real signed-out login layout. Default manual instrumentation still requires real Google sign-in. CI does not certify real Google OAuth, all online sources or physical phones.

Local checks: 58 JavaScript tests, mocked-auth login browser scenarios at 390px and 320px (busy, duplicate click, failure, return, unconfigured state and required next step), existing feature browser regressions, production/instrumentation compilation and signed packaging. Exact CI results are recorded in the GitHub Actions run; do not treat a queued run as passed.

ROADMAP-15.md contains proposed next features; they are not claimed as implemented by this login/release update.
