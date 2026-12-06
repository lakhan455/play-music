# Optional collection sync setup

1. Open the **Play Music** project in Supabase → **SQL Editor** → **New query**.
2. Paste `library-sync.sql` from this folder and click **Run**.
3. In the installed app, open your profile → **Sync collection now**.

The APK uses the existing public publishable key and the signed-in user's encrypted native session. Do not put a service-role key or Google client secret in the app or chat.

This is an explicit, manual, additive merge of online song metadata, likes, playlists and preferences. Audio, imported-file references, playback queue/history, stream URLs and credentials are not uploaded. Local deletions do not remove cloud copies; a later merge may restore them. Two devices cannot overwrite the same revision: retry a conflict to read and merge the newer snapshot. Changes made during a sync remain locally and can be sent on the next tap. Sync is not enabled automatically by login.

The SQL restricts reads to `auth.uid() = user_id`. Direct authenticated writes are revoked. The transactional RPC derives the owner from the JWT and uses revision compare-and-swap. No anonymous access is granted. The table limits payloads to 2 MB. Run the following acceptance check with two disposable test users before production: A writes/reads a snapshot; B cannot select A's row; B cannot directly insert/update/delete; two writes using A's same expected revision result in exactly one returned row total. Database execution and these live RLS checks require access to your project and are not certified by mocked UI tests.

Existing device collections are retained. After signing in, use **Import old device collection into this account** only for the intended owner. It merges likes/playlists/queue/history, keeps the original legacy keys, and records the claimed owner. Imported/downloaded audio is deliberately shared on this device. This account separation is not OS-level encryption or separate Android user profiles.
