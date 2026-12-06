"""Browser bridge fixtures: no real Google/Supabase credentials or network writes."""
import subprocess,time
from playwright.sync_api import sync_playwright
server=subprocess.Popen(['node','scripts/preview.mjs'],stdout=subprocess.DEVNULL)
try:
 time.sleep(.4)
 with sync_playwright() as p:
  b=p.chromium.launch(executable_path='/tmp/music-browser/chrome-headless-shell-linux64/chrome-headless-shell',args=['--no-sandbox','--single-process','--no-zygote'])
  page=b.new_page(viewport={'width':390,'height':844});errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
  page.add_init_script("""const song={source:'saavn',id:'Ab12',title:'Legacy song',artist:'Artist'};localStorage.setItem('mehfil-favourites',JSON.stringify([song]));for(const id of ['A','B'])localStorage.setItem('play-music-onboarded-'+id,'true');window.user='A';window.cloudMode='ok';window.commands=[];window.PlayMusicNative={ready:Promise.resolve(),call:async(op,data)=>{commands.push({op,data});if(op==='auth.status')return{signedIn:!!window.user,configured:true,user:{id:window.user,name:window.user,email:window.user+'@example.test'}};if(op==='download.list')return{tracks:[],bytes:0};if(op==='download.status')return{items:[]};if(op==='cloud.read'){await new Promise(r=>setTimeout(r,200));return {revision:1,payload:{app:'mehfil',version:1,favourites:[{...song,id:'Cloud',title:'Cloud song'}],queue:[],history:[],playlists:[]}};}if(op==='cloud.write')return{saved:window.cloudMode!=='conflict'};if(op==='updates.check')return{newer:true,version:'v9.0.0',current:'1.24.0',notes:'Fixture release'};return{};}};""")
  page.route('**/api/**',lambda r:r.fulfill(json={'tracks':[],'data':{'songs':[],'results':[]}}))
  page.goto('http://127.0.0.1:4173');page.wait_for_function('document.querySelector("#accountName").textContent==="A"');page.wait_for_timeout(200)
  page.locator('#profileHome').click();page.locator('#legacyImport').click();page.wait_for_function('document.querySelector("#favCount").textContent==="1"');assert page.evaluate("JSON.parse(localStorage.getItem('mehfil-favourites')).length")==1
  page.locator('#cloudSync').click();page.wait_for_function('document.querySelector("#cloudStatus").textContent.startsWith("Merged successfully")');assert page.locator('#favCount').inner_text()=='2'
  page.locator('#checkUpdate').click();page.wait_for_selector('#openUpdate:visible');page.locator('#openUpdate').click();assert any(x['op']=='updates.open' for x in page.evaluate('commands'))
  page.locator('#sourceHealth').click();assert 'not checked' in page.locator('#healthText').inner_text();page.locator('[data-close="healthDialog"]').click()
  page.evaluate("window.user='B';window.dispatchEvent(new Event('play-music-auth-changed'))");page.wait_for_function('document.querySelector("#accountName").textContent==="B"');page.wait_for_timeout(100);assert page.locator('#favCount').inner_text()=='0';assert page.locator('#legacyImport').is_hidden()
  # A stale cloud response must not write or merge into the newly selected account.
  before=len([x for x in page.evaluate('commands') if x['op']=='cloud.write']);page.locator('#cloudSync').click();page.evaluate("window.user='A';window.dispatchEvent(new Event('play-music-auth-changed'))");page.wait_for_timeout(450);assert page.locator('#favCount').inner_text()=='2';assert len([x for x in page.evaluate('commands') if x['op']=='cloud.write'])==before
  page.evaluate("window.cloudMode='conflict'");page.locator('#cloudSync').click();page.wait_for_function('document.querySelector("#cloudStatus").textContent.includes("Another device")');assert page.locator('#favCount').inner_text()=='2'
  page.set_viewport_size({'width':320,'height':640});assert page.evaluate('document.documentElement.scrollWidth<=innerWidth');page.screenshot(path='/tmp/accounts124.png');assert not errors,errors
  print('PASS: explicit legacy merge, account A/B isolation, stale cloud response discarded, conflict leaves local data intact, fixed release action, health states, 320px layout. Native/auth/cloud mocked.')
  b.close()
finally:server.terminate()
