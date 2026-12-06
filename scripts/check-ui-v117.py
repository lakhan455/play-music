import subprocess,time
from playwright.sync_api import sync_playwright
server=subprocess.Popen(['node','scripts/preview.mjs'],cwd='mehfil-android',stdout=subprocess.DEVNULL)
try:
 time.sleep(.5)
 with sync_playwright() as p:
  b=p.chromium.launch(executable_path='/tmp/music-browser/chrome-headless-shell-linux64/chrome-headless-shell',args=['--no-sandbox','--single-process','--no-zygote']);page=b.new_page(viewport={'width':390,'height':844});errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
  page.add_init_script('''localStorage.setItem('play-music-onboarded-u117','true');window.commands=[];window.downloaded=[];window.downloadPoll=0;window.player={};window.PlayMusicNative={ready:Promise.resolve(),call:async(op,data)=>{commands.push({op,data});if(op==='auth.status')return{signedIn:true,configured:true,user:{id:'u117',name:'Riya',email:'riya@example.com'}};if(op==='download.start'){window.downloadPoll=0;return {accepted:true};}if(op==='download.status'){window.downloadPoll++;if(window.downloadPoll===1)return{running:true,received:5000,total:10000,title:'Offline test song'};window.downloaded=[{id:'dl_audius_Ab12',source:'local',title:'Offline test song',artist:'Artist',duration:90}];return {running:false,saved:'dl_audius_Ab12'};}if(op==='download.list')return{tracks:window.downloaded,bytes:window.downloaded.length*10000};if(op==='download.remove'){window.downloaded=[];return{};}if(op==='file.exists')return{exists:true};if(op==='play'){window.player={...data,playing:true,active:true,position:0,duration:90000};return{accepted:true};}if(op==='state')return window.player;return{};}};''')
  track={'id':'Ab12','source':'audius','title':'Offline test song','artist':'Artist','downloadAllowed':True,'duration':90}
  def api(r):
   if '/audius/search' in r.request.url:r.fulfill(json={'tracks':[track]})
   else:r.fulfill(json={'tracks':[],'data':{'songs':[],'results':[]}})
  page.route('**/api/**',api);page.goto('http://127.0.0.1:4173');page.wait_for_timeout(350)
  page.locator('[data-tab="search"]').click();page.locator('#query').fill('offline test');page.wait_for_selector('#tracks .track');page.locator('#tracks .track-more').click();page.locator('#menuDownload').click();page.wait_for_function("document.querySelector('#downloadMessage').textContent.includes('Download complete')")
  page.locator('#downloadLibrary').click();page.wait_for_selector('#tracks .track');assert page.locator('#sectionTitle').inner_text()=='Downloads';assert 'Downloaded' in page.locator('#tracks .track small').inner_text();page.screenshot(path='/tmp/downloads117.png')
  page.context.set_offline(True);page.locator('#tracks .track-title').click();page.wait_for_function('window.player.playing===true');calls=page.evaluate('window.commands');play=next(c for c in calls if c['op']=='play');assert play['data']['track']['source']=='local';assert play['data']['track']['id']=='dl_audius_Ab12';assert page.locator('#quickDownload').inner_text()=='Offline';assert page.locator('#quickDownload').is_disabled();page.screenshot(path='/tmp/player117.png')
  page.locator('[data-close="playerDialog"]').click();page.context.set_offline(False);page.locator('#tracks .remove-download').click();page.wait_for_function('window.downloaded.length===0');assert not errors,errors
  print('PASS: allowed download flow, progress, completed offline Library, saved local playback command with network disabled, Offline badge, remove download, no JS errors. Native bridge is mocked; not a physical-device download test.')
  b.close()
finally:server.terminate()
