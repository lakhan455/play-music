"""Package emulator-captured PNGs without altering the images."""
import argparse,zipfile
from pathlib import Path
p=argparse.ArgumentParser();p.add_argument('folder',type=Path);p.add_argument('output',type=Path);a=p.parse_args()
expected=['01-home','02-search-focus','03-search-results','04-liked-songs','05-playlists','06-playlist-detail','07-create-playlist','08-save-to-playlist','09-now-playing','10-recently-played','11-offline-library','12-queue','13-backup-restore','14-help','15-rename-playlist','16-search-empty','17-search-unavailable','18-your-library','19-playlist-edit','20-queue-edit','21-sleep-timer']
images=[]
for name in expected:
 matches=list(a.folder.rglob(name+'.png'))
 if len(matches)!=1:raise SystemExit('Missing or repeated preview: '+name)
 raw=matches[0].read_bytes()
 if not raw.startswith(b'\x89PNG\r\n\x1a\n') or len(raw)<1000:raise SystemExit('Invalid PNG: '+name)
 images.append((name+'.png',raw))
readme='''PLAY MUSIC v1.7.0 — ALL SCREEN PREVIEWS\n\nThese are unedited captures from the Android 15 emulator running the updated app.\nSong labels, collection entries and successful search responses use deterministic demo/local data for UI verification. They are not proof of live catalog availability. The audio regression uses a generated 75-second local WAV.\n\nExtract the ZIP and open index.html to see every screen together. You can also open each numbered PNG.\n\nReview Home, focused Search, paginated results, Liked songs, Playlists, playlist details, create/save/rename playlist, Now Playing, Recent, Offline, Queue, Backup, Help, empty results and unavailable-source handling.\n\nThe Android status/navigation bars and the exact lock-screen media layout vary by phone.\n'''
with zipfile.ZipFile(a.output,'w',zipfile.ZIP_DEFLATED) as z:
 for name,raw in images:z.writestr(name,raw)
 z.writestr('README.txt',readme)
 labels=['Home','Focused search','Search results','Liked songs','Playlists','Playlist details','Create playlist','Save to playlist','Now Playing','Recently played','Offline library','Queue','Backup & restore','Help','Rename playlist','Empty search','Unavailable source','Your Library','Playlist editing','Queue editing','Sleep timer']
 cards=''.join('<figure><a href="'+name+'.png"><img src="'+name+'.png" loading="lazy" alt="'+label+'"></a><figcaption>'+label+'</figcaption></figure>' for name,label in zip(expected,labels))
 gallery='<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>Play Music — All screens</title><style>body{margin:0;padding:36px;background:#101511;color:#eef5ea;font:15px/1.6 system-ui}header{max-width:800px;margin:0 auto 35px}h1{font-size:36px;letter-spacing:-1px}p{color:#a9b9ac}main{display:grid;grid-template-columns:repeat(auto-fit,minmax(240px,1fr));gap:24px;max-width:1500px;margin:auto}figure{margin:0;padding:15px;background:#1b2b20;border:1px solid #354b39;border-radius:22px}img{display:block;width:100%;height:auto;border-radius:13px}figcaption{font-weight:650;margin-top:12px;color:#c1edb2}</style><header><h1>Play Music. Every screen.</h1><p>21 unedited Android 15 captures. The collection and search examples use demo data; they do not verify live music availability. Click any screen to open the full image.</p></header><main>'+cards+'</main></html>'
 z.writestr('index.html',gallery)
print('Verified and packaged',len(images),'unedited Android screen captures')
