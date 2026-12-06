import subprocess,time
from playwright.sync_api import sync_playwright
server=subprocess.Popen(['node','scripts/preview.mjs'],cwd='mehfil-android',stdout=subprocess.DEVNULL)
try:
 time.sleep(.5)
 with sync_playwright() as p:
  b=p.chromium.launch(executable_path='/tmp/music-browser/chrome-headless-shell-linux64/chrome-headless-shell',args=['--no-sandbox','--single-process','--no-zygote']);page=b.new_page(viewport={'width':390,'height':844});errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
  page.add_init_script('''localStorage.setItem('play-music-onboarded-u118','true');window.commands=[];window.downloaded=[];window.downloadPoll=0;window.player={};window.PlayMusicNative={ready:Promise.resolve(),call:async(op,data)=>{commands.push({op,data});if(op==='auth.status')return{signedIn:true,configured:true,user:{id:'u118',name:'Riya',email:'riya@example.com'}};if(op==='download.start'){window.downloadPoll=0;window.currentDownload=data;window.started=true;return {accepted:true};}if(op==='download.status'){if(!window.started)return{running:false};window.downloadPoll++;if(window.downloadPoll===1)return{running:true,received:5000,total:10000,title:'Offline test song',source:'saavn',trackId:window.currentDownload.id};window.downloaded.push({id:'dl_saavn_'+window.currentDownload.id,source:'local',title:'Offline test song',artist:'Artist',duration:90,downloadSource:'saavn',originalId:window.currentDownload.id});return {running:false,saved:'dl_saavn_'+window.currentDownload.id};}if(op==='download.list')return{tracks:window.downloaded,bytes:window.downloaded.length*10000};if(op==='download.remove'){window.downloaded=[];return{};}if(op==='file.exists')return{exists:true};if(op==='play'){window.player={...data,playing:true,active:true,position:0,duration:90000};return{accepted:true};}if(op==='state')return window.player;return{};}};''')
  track={'id':'Ab12','source':'saavn','title':'Offline test song','artist':'Artist','downloadAllowed':True,'duration':90}
  def api(r):
   if '/api/search?' in r.request.url:r.fulfill(json={'tracks':[track,{**track,'id':'Cd34','title':'Second song'}]})
   else:r.fulfill(json={'tracks':[],'data':{'songs':[],'results':[]}})
  page.route('**/api/**',api);page.goto('http://127.0.0.1:4173');page.wait_for_timeout(350)
  page.locator('[data-tab="search"]').click();page.locator('#query').fill('offline test');page.wait_for_selector('#tracks .track');buttons=page.locator('#tracks .row-download');buttons.nth(0).click();buttons.nth(1).click();assert 'Queued' in buttons.nth(1).inner_text();assert len([c for c in page.evaluate('window.commands') if c['op']=='download.start'])==1;page.wait_for_function('window.downloaded.length===2');starts=[c for c in page.evaluate('window.commands') if c['op']=='download.start'];assert [c['data']['id'] for c in starts]==['Ab12','Cd34'];assert not page.locator('#downloadDialog').is_visible();assert not errors,errors
  print('PASS: separate songs queue and download sequentially without popup, no duplicate native start, both downloads retained; mocked bridge.')
  b.close()
finally:server.terminate()
