# Play Music 1.13.0 — Supabase Google sign-in

Google sign-in now uses the configured Supabase project directly with browser OAuth and S256 PKCE. Google client secrets remain in the Supabase dashboard. Access/refresh tokens and the pending verifier are encrypted with Android Keystore. The profile is verified through Supabase /user before saving, sessions refresh on account checks, and sign-out clears the local session and attempts to revoke this Supabase session. Local music collections remain device-local. Playback is unchanged from 1.12.

Dashboard requirements:
- Google provider enabled (verified through live settings endpoint).
- Authentication > URL Configuration > Redirect URLs: in.mehfil.music://oauth
- Google Web OAuth redirect URI: https://ayvqrupjydvgmglfcqrl.supabase.co/auth/v1/callback
- If Google app is in Testing, add the signing-in Gmail under Google Auth Platform > Audience > Test users.

Validation: 34 existing JS tests passed; native Java compiled against Android API 36; JVM mocked-network checks exercise the actual GoogleLogin class: PKCE request, exchange, /user verification, profile mapping, expiry refresh, rejected refresh, denied callback, sign-out. Live authorize request returned HTTP302 to accounts.google.com with the correct Supabase callback. No real Google account sign-in or physical Android playback test was performed.

Install as an update without uninstalling. Open profile > Continue with Google > choose Gmail > return to app. Confirm name/email, close and reopen app, then sign out. A redirect allowlist mistake can send the browser to the configured Site URL instead of the app; add the exact app callback above.

Reproduce mocked auth checks: run scripts/auth-jvm-fixtures.py to create /tmp/supabase-test/src, supply org.json JSON-java jar under /tmp/supabase-test/json.jar, compile those fixtures plus app/src/main/java/in/mehfil/music/GoogleLogin.java with Java17+ (or ECJ), run in.mehfil.music.AuthCheck. Fixtures are development-only and must never be packaged in the APK.
