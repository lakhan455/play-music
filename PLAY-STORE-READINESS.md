# Play Store setup — remaining work

Privacy and external deletion-request pages are in policy-site/. These describe version 1.26.0 honestly; they are not a compliance certification.

Before submitting a store build:
- Add accessible privacy-policy and account-deletion request links inside the app, including before/at sign-in. The published v1.26.0 AAB does not yet contain those links.
- The owner must monitor lakhhanprajapat@gmail.com and process verified deletion requests in Supabase. Signing out is not deletion. Remove requested collection rows and the authentication user; verify relevant storage/records. Never ask for passwords/OTP. Do not delete users merely as a test.
- Confirm rights/permission for catalog streaming, downloads and listing artwork. No music license has been supplied in this chat. A public API is not proof of redistribution permission.
- Complete Data safety, audience, content rating, app access and other declarations from the actual final build. Optional cloud sync remains dependent on installing/testing the SQL schema and RLS.
- Collect real-device sign-in/playback and reviewer-access evidence. An emulator local-audio smoke test does not certify real Google OAuth or live catalog playback.
- The Play Console dashboard shown by the user requires closed testing with 12 opted-in testers continuously for 14 days before applying for production access.

Account deletion URL uses a manual email request flow. No actual user deletion was performed while creating these pages. Policy-site pages have no scripts, tracking pixels, external fonts or submission database; hosting access logs remain the hosting provider's responsibility.
