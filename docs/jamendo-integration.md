# Row Music: Jamendo integration preparation

Status: metadata adapter prepared and tested; not wired into the Android app, not deployed, no new APK/AAB. Existing release 1.31.0 remains unchanged. No live Jamendo audio or metadata was requested during testing. All 80 Node tests pass, including 8 Jamendo fixture tests.

`web/jamendo.mjs` is server-side only. Supply the Client ID at runtime using a server environment/secret binding; never hardcode it in public assets, repository files, screenshots, or APK resources. No Client Secret is required for public catalog reads. The adapter defaults to disabled. It returns metadata and attribution links only, with `playable:false` and `downloadAllowed:false`. No provider audio/download URLs are returned, stored, or fetched. It supports singles and album tracks, relevance ranking, bounded responses, pagination, cancellation, deadlines and 429 cooldown. A provider failure does not require changing the existing catalog.

Before enabling an integration:

1. Owner must declare whether Row Music is ad-supported, subscription-based, otherwise commercial, or non-commercial. Creating a Client ID is not commercial licensing approval.
2. Use the Read-only plan for public catalog search. Read & Write is unnecessary unless Jamendo account write features are later added.
3. Confirm the applicable API/content permissions with Jamendo. API terms restrict offline access; a track's download flag alone does not establish permission to offer offline listening inside this app.
4. Keep Jamendo offline/download support disabled unless explicit applicable permission is obtained. Existing user-imported/device audio is separate.
5. After permissions are resolved, wire the server adapter, native catalog route and separate Jamendo discovery UI. Native source validation currently does not accept Jamendo tracks, intentionally. Then build/test a new version using the original signing identity, and use Row Music consistently in app and store names.

Official references (checked 25 December 2026):
- https://developer.jamendo.com/v3.0/authentication
- https://developer.jamendo.com/v3.0/tracks
- https://devportal.jamendo.com/api_terms_of_use

Owner can send this enquiry to licensing@jamendo.com (not sent automatically):

Subject: API usage and licensing enquiry for Row Music Android app

Hello Jamendo team,

I develop Row Music, an Android music player published at https://play.google.com/store/apps/details?id=in.mehfil.music . I would like to add independent-music discovery and streaming through your API, with artist attribution. Please explain the applicable permissions, commercial/ad-supported pricing, and whether a separate agreement can permit in-app offline listening/downloads. Offline support for Jamendo will remain disabled unless permitted. Please let me know what additional application and monetization details you need.

Thank you,
Lakhan Prajapat
