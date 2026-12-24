"""UI regressions with a mocked native bridge; production controllers are tested separately."""
from pathlib import Path
import os,subprocess,time
from playwright.sync_api import sync_playwright
root=Path(__file__).resolve().parents[1]
server=subprocess.Popen(['node','scripts/preview.mjs'],cwd=root,stdout=subprocess.DEVNULL)
try:
 time.sleep(.5)
 with sync_playwright() as p:
  options={'headless':True,'args':['--no-sandbox']}
  if os.environ.get('PLAY_MUSIC_BROWSER'):options['executable_path']=os.environ['PLAY_MUSIC_BROWSER']
  browser=p.chromium.launch(**options)
  page=browser.new_page(viewport={'width':390,'height':844});errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
  page.add_init_script("""window.commands=[];window.user=true;window.statusFail=false;window.loginSeen=false;window.saved=[{source:'local',id:'dl_saavn_fixture',title:'Downloaded fixture',downloadSource:'saavn',originalId:'fixture',downloadBytes:12000}];localStorage.setItem('play-music-onboarded-restore','true');new MutationObserver(()=>{if(document.querySelector('#welcomeScreen')?.open)window.loginSeen=true;}).observe(document,{childList:true,subtree:true,attributes:true,attributeFilter:['open']});window.PlayMusicNative={ready:Promise.resolve(),call:async(op,data)=>{commands.push({op,data});if(op==='auth.restore'){await new Promise(r=>setTimeout(r,200));return{signedIn:user,configured:true,cached:true,user:{id:'restore',name:'Saved listener',email:'saved@example.test'}};}if(op==='auth.status'){if(statusFail)throw Error('Network unavailable');return{signedIn:user,configured:true,user:{id:'restore',name:'Saved listener',email:'saved@example.test'}};}if(op==='auth.logout'){user=false;return{};}if(op==='download.list')return{tracks:saved,bytes:saved.length*12000,limit:0,partialBytes:0,freeBytes:5000000000,importedBytes:0};if(op==='download.status')return{persistent:true,items:[],running:false};if(op==='download.remove'){window.saved=saved.filter(t=>t.id!==data.id);return{};}if(op==='cache.stats')return{bytes:0,count:0,limit:96000000};if(op==='audio.settings')return{quality:'auto'};return{};}};""")
  page.route('**/api/**',lambda route:route.fulfill(json={'tracks':[],'data':{'songs':[],'results':[]}}))
  page.goto('http://127.0.0.1:4173');page.wait_for_function("document.querySelector('#accountEmail').textContent==='saved@example.test'")
  assert not page.evaluate('window.loginSeen'),'Saved session flashed the login screen'
  page.evaluate("window.statusFail=true;window.dispatchEvent(new Event('play-music-auth-changed'))")
  page.wait_for_function("document.querySelector('#accountStatus').textContent.includes('saved library')")
  assert not page.evaluate("document.querySelector('#welcomeScreen').open"),'Network failure forced login'
  page.reload();page.wait_for_function("document.querySelector('#accountEmail').textContent==='saved@example.test'")
  assert not page.evaluate('window.loginSeen'),'Reload flashed login'
  page.locator('#profileHome').click();page.locator('#cacheOpen').click();page.wait_for_selector('.storage-song')
  assert 'no app storage limit' in page.locator('#storageSummary').inner_text()
  assert page.locator('#downloadLimit').count()==0
  page.locator('.storage-song button').click();page.wait_for_function('window.saved.length===0');assert page.locator('.storage-song').count()==0
  page.set_viewport_size({'width':320,'height':640});assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
  page.evaluate("document.querySelector('#cacheDialog').close();document.querySelector('#accountDialog').close();window.user=false;window.dispatchEvent(new Event('play-music-auth-changed'))")
  page.wait_for_selector('#welcomeScreen[open]');assert not errors,errors
  print('PASS UI: saved-session launch/reload without login flash, network refresh failure keeps library, unsigned account requires login, no quota selector, deleting a saved song updates storage, 320px layout. Native bridge mocked.')
  # Cold document with no connectivity and missing singer-onboarding flag must still reach saved music.
  offline=browser.new_page(viewport={'width':390,'height':844});offline.on('pageerror',lambda e:errors.append(str(e)))
  offline.add_init_script("""Object.defineProperty(navigator,'onLine',{get:()=>false});window.commands=[];window.PlayMusicNative={ready:Promise.resolve(),call:async(op,data)=>{commands.push({op,data});if(op==='auth.restore')return{signedIn:true,configured:true,offline:true,user:{id:'offline-fixture',email:'offline@example.test'}};if(op==='auth.status')throw Error('Offline launch must not refresh auth');if(op==='download.list')return{tracks:[{source:'local',id:'dl_saavn_offline',title:'Saved offline fixture',downloadSource:'saavn',originalId:'offline'}]};if(op==='download.status')return{persistent:true,items:[]};if(op==='state')return{};return{};}};""")
  offline.route('**/api/**',lambda route:route.abort());offline.route('https://**/*',lambda route:route.abort())
  offline.goto('http://127.0.0.1:4173');offline.wait_for_selector('#tracks .row-play')
  assert offline.evaluate("document.body.classList.contains('downloads-view')&&!document.querySelector('#welcomeScreen').open&&!document.querySelector('#artistDialog').open")
  offline.locator('#tracks .row-play').click();offline.wait_for_function("commands.some(c=>c.op==='play'&&c.data.track.id==='dl_saavn_offline')")
  assert not offline.evaluate("commands.some(c=>c.op==='auth.status'||c.op==='file.exists')")
  assert not errors,errors
  print('PASS offline cold document: Downloads and play command without auth refresh, singer onboarding, API connection or file preflight. Native bridge mocked.')
  browser.close()
finally:server.terminate();server.wait()
