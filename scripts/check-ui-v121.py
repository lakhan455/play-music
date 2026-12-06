import subprocess,time
from playwright.sync_api import sync_playwright
server=subprocess.Popen(['node','scripts/preview.mjs'],cwd='mehfil-android',stdout=subprocess.DEVNULL)
try:
 time.sleep(.5)
 with sync_playwright() as p:
  b=p.chromium.launch(executable_path='/tmp/music-browser/chrome-headless-shell-linux64/chrome-headless-shell',args=['--no-sandbox','--single-process','--no-zygote']);page=b.new_page(viewport={'width':390,'height':844});errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
  page.add_init_script('''localStorage.setItem('play-music-onboarded-u118','true');window.commands=[];window.downloaded=[];window.downloadPoll=0;window.player={};window.PlayMusicNative={ready:Promise.resolve(),call:async(op,data)=>{commands.push({op,data});if(op==='auth.status')return{signedIn:true,configured:true,user:{id:'u118',name:'Riya',email:'riya@example.com'}};if(op==='download.start'){window.downloadPoll=0;window.started=true;return {accepted:true};}if(op==='download.status'){if(!window.started)return{running:false};window.downloadPoll++;if(window.downloadPoll===1)return{running:true,received:5000,total:10000,title:'Offline test song',source:'saavn',trackId:'Ab12'};window.downloaded=[{id:'dl_saavn_Ab12',source:'local',title:'Offline test song',artist:'Artist',duration:90,downloadSource:'saavn',originalId:'Ab12'}];return {running:false,saved:'dl_saavn_Ab12'};}if(op==='download.list')return{tracks:window.downloaded,bytes:window.downloaded.length*10000};if(op==='download.remove'){window.downloaded=[];return{};}if(op==='file.exists')return{exists:true};if(op==='play'){window.player={...data,playing:true,active:true,position:0,duration:90000};return{accepted:true};}if(op==='state')return window.player;return{};}};''')
  track={'id':'Ab12','source':'saavn','title':'Offline test song','artist':'Artist','downloadAllowed':True,'duration':90}
  def api(r):
   if '/api/search?' in r.request.url or '/api/audius/search?' in r.request.url:
    from urllib.parse import urlparse,parse_qs
    query=parse_qs(urlparse(r.request.url).query).get('q',[''])[0]
    candidates=[track,{**track,'id':'Strong2','source':'audius'},{**track,'id':'Wrong3','artist':'Other singer'},{**track,'id':'Lofi4','title':'Offline test song Lofi'}] if 'Artist' in query else [track]
    r.fulfill(json={'tracks':candidates})
   else:r.fulfill(json={'tracks':[],'data':{'songs':[],'results':[]}})
  page.route('**/api/**',api);page.goto('http://127.0.0.1:4173');page.wait_for_timeout(350)
  page.locator('[data-tab="search"]').click();page.locator('#query').fill('offline test');page.wait_for_selector('#tracks .track');assert 'Full-song source' in page.locator('#tracks .track small').first.inner_text();page.locator('#tracks .track-more').first.click();page.locator('#menuAlternates').click();page.wait_for_selector('#alternateMatches .alternate-result');page.wait_for_function('document.querySelectorAll("#alternateMatches h3").length===2');assert 'Strong metadata matches' in page.locator('#alternateMatches h3').first.inner_text();assert 'Other results' in page.locator('#alternateMatches h3').nth(1).inner_text();assert not [c for c in page.evaluate('window.commands') if c['op']=='play'];assert 'Title, artist, version and duration match' in page.locator('.alternate-result').first.inner_text();page.screenshot(path='/tmp/alternates121.png');page.locator('.alternate-result').first.click();page.wait_for_function('window.player.playing===true');played=[c for c in page.evaluate('window.commands') if c['op']=='play'];assert len(played)==1;assert played[0]['data']['track']['source']=='audius';assert not page.locator('#alternateDialog').is_visible();assert not errors,errors
  print('PASS: source capability labels, strong metadata group vs wrong artist/lofi, no automatic replacement, explicit alternate playback; mocked bridge.')
  b.close()
finally:server.terminate()
