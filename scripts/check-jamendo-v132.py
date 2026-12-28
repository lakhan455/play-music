"""Jamendo UI with synthetic metadata/native bridge; all external requests blocked."""
from pathlib import Path
import os,re,subprocess,time
from playwright.sync_api import sync_playwright
root=Path(__file__).resolve().parents[1]
bridge=re.search(r'page.add_init_script\("""(.*?)"""\)',(root/'scripts/check-studio-v128.py').read_text(),re.S).group(1)
server=subprocess.Popen(['node','scripts/preview.mjs'],cwd=root,stdout=subprocess.DEVNULL)
try:
 time.sleep(.5)
 with sync_playwright()as p:
  opts={'headless':True,'args':['--no-sandbox']}
  if os.environ.get('PLAY_MUSIC_BROWSER'):opts['executable_path']=os.environ['PLAY_MUSIC_BROWSER']
  browser=p.chromium.launch(**opts);page=browser.new_page(viewport={'width':390,'height':844});errors=[];page.on('pageerror',lambda e:errors.append(str(e)));page.add_init_script(bridge)
  track={'source':'jamendo','id':'123','title':'Jamendo Fixture','artist':'Fixture artist','duration':120,'downloadAllowed':False}
  def api(route):
   u=route.request.url
   if '/api/jamendo/search' in u:route.fulfill(json={'tracks':[track],'page':1,'hasMore':False,'source':'Jamendo'})
   else:route.fulfill(json={'tracks':[],'data':{'songs':[],'results':[]}})
  page.route('**/api/**',api);page.route('https://**/*',lambda r:r.abort())
  page.goto('http://127.0.0.1:4173');page.wait_for_function("document.querySelector('#accountEmail').textContent==='studio@example.test'")
  page.locator('[data-tab=search]').click();page.locator('#query').fill('Jamendo Fixture');page.locator('#searchForm').evaluate('(e)=>e.requestSubmit()');page.wait_for_selector('[data-track-key="jamendo:123"]')
  page.locator('[data-source=jamendo]').click();assert page.locator('#tracks .track').count()==1
  assert page.locator('#tracks a').get_attribute('href')=='https://www.jamendo.com/track/123'
  page.locator('#tracks .row-play').click();page.wait_for_function("commands.some(c=>c.op==='play'&&c.data.track.source==='jamendo')")
  page.wait_for_selector('#playerDialog[open]');page.wait_for_selector('#jamendoCredit:not([hidden])');assert page.locator('#jamendoCredit').get_attribute('href')=='https://www.jamendo.com/track/123'
  page.evaluate("window.player={...player,playing:false,loading:true,stage:'resolving',attemptMs:9500}")
  page.wait_for_function("document.querySelector('#playbackFeedback').textContent.includes('server is responding slowly')")
  page.evaluate("window.player={...player,stage:'opening'}")
  page.wait_for_function("document.querySelector('#playbackFeedback').textContent.includes('audio source')")
  page.evaluate("window.player={...player,stage:'preparing',audioPath:'direct-stream'}")
  page.wait_for_function("document.querySelector('#playbackFeedback').textContent.includes('online audio')")
  page.evaluate("window.player={...player,playing:true,loading:false,stage:'ready'}")
  assert page.locator('#quickDownload').is_disabled();assert 'Stream only' in page.locator('#quickDownload').inner_text();assert not any(c['op']=='download.start' for c in page.evaluate('commands'))
  page.locator('[data-close=playerDialog]').click()
  for width in [320,390,768,1440]:
   page.set_viewport_size({'width':width,'height':900});assert page.evaluate('document.documentElement.scrollWidth<=innerWidth'),width
  assert not errors,errors;browser.close();print('PASS Jamendo UI: independent source, native play command, artist attribution, downloads disabled and responsive layouts. No external audio fetched.')
finally:server.terminate();server.wait()
