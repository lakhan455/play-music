from pathlib import Path
import shutil
root=Path(__file__).resolve().parents[1]
assets=root/'app/src/main/assets/www'
if assets.exists():shutil.rmtree(assets)
shutil.copytree(root/'web/public',assets)
p=assets/'index.html';s=p.read_text();s=s.replace('<head>','<head><script>window.PLAY_MUSIC_ANDROID=true;</script><script src="native-player.js"></script>');s=s.replace('<button id="installOpen" class="secondary">Install app</button>','<button id="installOpen" class="secondary" hidden>Install app</button>');s=s.replace('This site is private to your signed-in account.','This Android app stores your collection on this phone and needs no ChatGPT login.');p.write_text(s)
p=assets/'app.js';s=p.read_text();s=s.replace("if('serviceWorker'in navigator)navigator.serviceWorker.register('/sw.js').catch(()=>{});",'');s=s.replace("$('saveBackup').href=backupUrl;","window.__mehfilBackupText=makeBackup({favourites,queue,history,playlists,preferences:{language:chosenLanguage,sort:listSort,layout:listLayout,artists:selectedArtists}});$('saveBackup').href='https://appassets.androidplatform.net/export-backup';");s=s.replace("$('saveBackup').download='mehfil-collection-'+new Date().toISOString().slice(0,10)+'.json';",'');p.write_text(s)
print('Bundled Android assets updated')
