# Play Music — Google login activate karna

Google Cloud console current browser mein `Site Unavailable` / HTTP 403 de raha tha. Isliye project, OAuth client aur live Google sign-in create/verify nahi hue. APK mein real login flow ka code hai; configuration hone tak button setup pending dikhata hai. Firebase ki zaroorat nahi hai.

## 1. Google Cloud project aur consent setup

Google Cloud console mein apne account se project banayein, naam `Play Music` rakh sakte hain. Google Auth Platform mein app branding configure karein: app name Play Music, support/developer email apna email. Audience External rakhein; testing ke liye apna Google account test users mein add karein. Basic identity scopes `openid`, `email`, `profile` chahiye. Gmail inbox/read permissions nahi chahiye.

Official guide: https://developers.google.com/identity/protocols/oauth2/web-server

## 2. OAuth client banayein

Client type **Web application** hona chahiye, kyunki Google ka callback backend par aata hai. Is flow ke liye Android-type client ko substitute na karein.

Authorized redirect URI EXACTLY:

```
https://play-music-catalog-lakhan455.onrender.com/auth/google/callback
```

Client ID aur client secret ko Google console se lein. Secret chat, source code ya APK mein mat rakhein; server environment settings mein set karein.

## 3. Backend environment

| Variable | Value |
|---|---|
| `GOOGLE_OAUTH_CLIENT_ID` | Google console ka Web client ID |
| `GOOGLE_OAUTH_CLIENT_SECRET` | Us client ka secret; server par hi |
| `AUTH_PUBLIC_ORIGIN` | `https://play-music-catalog-lakhan455.onrender.com` |
| `AUTH_SESSION_SECRET` | Random secret, minimum 32 characters |

PowerShell mein session secret generate karne ke liye apne computer par run karein:

```powershell
$sessionBytes = New-Object byte[] 32
$sessionRng = [Security.Cryptography.RandomNumberGenerator]::Create()
$sessionRng.GetBytes($sessionBytes)
[Convert]::ToBase64String($sessionBytes)
$sessionRng.Dispose()
```

Output ko sirf server ki `AUTH_SESSION_SECRET` setting mein rakhein.

## 4. Delivered backend deploy karein

Delivered source ke `Play-Music/backend/jiosaavn` mein `src/mobile-auth.ts`, updated `src/node-server.ts`, `package.json` aur `package-lock.json` hain. In changes ko existing catalog repository mein apply karke usi Render service par deploy karein. Service root `backend/jiosaavn` ho to normal commands:

```
npm ci --include=dev --ignore-scripts
npm run build
npm start
```

Existing build script YouTube support bhi install karta hai; us behavior ko is release ne replace nahi kiya. Secrets set karna aur new backend code deploy karna dono zaroori hain. Ye deploy is session mein nahi kiya gaya.

## 5. Verify

1. `https://play-music-catalog-lakhan455.onrender.com/api/mobile-auth/config` par `enabled: true` milna chahiye.
2. Updated APK mein profile icon → Continue with Google.
3. Google sign-in system browser mein hoga; app Google password collect nahi karta.
4. Successful sign-in ke baad app par wapas aakar verified name/email dikhna chahiye.
5. App close/reopen aur Sign out on this device check karein.

APK rebuild ki zaroorat nahi honi chahiye agar isi backend origin aur callback ko use karte hain. Browser callback se sirf single-use short-lived code aata hai, token nahi; code app ke PKCE verifier se redeem hota hai. Tokens Android Keystore se encrypted storage mein rehte hain.

Google sign-in identity ke liye hai. Existing library device-local rahegi; cloud playlist sync is release mein add nahi hai. Testing-mode client ko sabhi public users ke liye ready samajh kar release na karein; Google console ki audience/publishing requirements complete karein.

## Playback issue ko reliable tareeke se handle karna

v1.12 Android player ko direct CDN streaming ke bajaye verified private cache file deta hai. First play par complete audio download hota hai aur percentage dikhta hai. Successful cached song ko dobara play karne par catalog/CDN download nahi chahiye, jab tak OS/storage eviction se cache clear na ho. Cache 96 MB completed files tak bounded hai; per-file limit 40 MB hai. Imported local audio alag rehta hai.

Tora test: full 7,537,501-byte AAC file Java HTTP path se lagbhag 7.8 seconds mein mili, duration 179.33 seconds verify hui, repeated cache lookup ne network use nahi kiya. Ye physical-phone playback verification nahi hai. First network download ko har connection par instant banana possible nahi; third-party catalog/CDN availability par permanent zero-delay guarantee nahi di ja sakti.

Agar updated APK par failure aaye, player mein Playback details kholkar **Stage, Failure stage aur Code** bhejein. `AUDIO_HTTP_403` CDN refusal, `AUDIO_NETWORK_TIMEOUT` network wait, `AUDIO_INCOMPLETE` incomplete response, aur `AUDIO_LOCAL_PREPARE_TIMEOUT` downloaded-file preparation issue ko alag karte hain. Profile email/token ya full stream link ki zaroorat nahi hai.
