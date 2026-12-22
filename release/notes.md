Play Music 1.27.0 (version code 28)

- Keep offline downloads on this phone without the former 500 MB app quota or 200-song queue cap. Free phone storage is still required; individual transfer and source eligibility checks remain.
- Recover downloads blocked by the old quota and allow failed songs to be retried.
- Delete individual downloads from Library or storage management, including the currently playing offline song (playback stops).
- Restore a saved Google session before showing the login screen and refresh in the background. Save rotated refresh credentials before a separate profile request can fail.
- Allow more time for download metadata when the catalog service is waking up.

Signed with the existing app key. Existing offline files and account collections are retained when installed as an update. Logout, revoked sessions, cleared app data or reinstalling may require sign-in again.

Validation: JavaScript regressions, real download/session controllers with deterministic network adapters, prepared APK/AAB source and signing checks, plus the exact-commit Android device workflow. See attached Device-validation.txt for the device result. Generated audio and synthetic account fixtures do not certify real Google sign-in, provider availability or every tester's phone.
