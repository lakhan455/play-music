import subprocess,time,json
from playwright.sync_api import sync_playwright
server=subprocess.Popen(['node','scripts/preview.mjs'],cwd='mehfil-android',stdout=subprocess.DEVNULL)
try:
 time.sleep(.5)
 with sync_playwright() as p:
  b=p.chromium.launch(executable_path='/tmp/music-browser/chrome-headless-shell-linux64/chrome-headless-shell',args=['--no-sandbox','--single-process','--no-zygote']);page=b.new_page(viewport={'width':390,'height':844});errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
  page.add_init_script('''window.signed=false;window.accountCalls=[];window.PlayMusicNative={ready:Promise.resolve(),call:async(op,data)=>{window.accountCalls.push(op);if(op==='auth.status')return {signedIn:window.signed,configured:true,user:{id:'u116',name:'Riya Test',email:'riya@example.com',picture:'https://lh3.googleusercontent.com/test'}};if(op==='auth.start'){window.signed=true;return{started:true};}if(op==='auth.logout'){window.signed=false;return{signedIn:false};}if(op==='cache.stats')return {bytes:2097152,count:2,limit:100663296};return {};}};''')
  page.route('**/api/**',lambda r:r.fulfill(json={'data':{'songs':[],'results':[]}}))
  page.route('https://lh3.googleusercontent.com/**',lambda r:r.abort())
  page.goto('http://127.0.0.1:4173');page.wait_for_selector('#welcomeScreen[open]');page.locator('#welcomeGoogle').click();page.evaluate("window.dispatchEvent(new Event('play-music-auth-changed'))")
  page.wait_for_selector('#artistDialog[open]');assert page.locator('#artistClose').is_hidden();assert page.locator('#artistDone').is_disabled();assert not page.locator('#welcomeScreen').is_visible()
  page.locator('.artist-choice').first.click();page.locator('#artistDone').click();assert not page.locator('#artistDialog').is_visible();assert page.locator('#profileHome').inner_text()=='R'
  assert page.evaluate("localStorage.getItem('play-music-onboarded-u116')")=='true'
  page.locator('#profileHome').click();page.locator('#cacheOpen').click();assert '2.0 MB' in page.locator('#cacheUsage').inner_text();page.locator('#cacheClear').click();page.wait_for_timeout(100);assert 'cache.clear' in page.evaluate('window.accountCalls')
  page.locator('[data-close="cacheDialog"]').click();page.locator('#googleSignOut').click();page.wait_for_selector('#welcomeScreen[open]');assert not page.evaluate("localStorage.getItem('mehfil-playlists')") is None
  assert not errors,errors
  page.screenshot(path='/tmp/welcome116.png');print('PASS: required Google step, required singer step, per-user completion, profile initial fallback, storage usage/clear, logout returns to login; no JS errors')
  b.close()
finally:server.terminate()
