"""Saved collection remains playable after an API outage/reload. No external audio."""
from pathlib import Path
import os,re,subprocess,time,json
from urllib.parse import urlparse,parse_qs
from playwright.sync_api import sync_playwright
root=Path(__file__).resolve().parents[1]
bridge=re.search(r'page.add_init_script\("""(.*?)"""\)',(root/'scripts/check-studio-v128.py').read_text(),re.S).group(1)
server=subprocess.Popen(['node','scripts/preview.mjs'],cwd=root,stdout=subprocess.DEVNULL)
try:
 time.sleep(.5)
 with sync_playwright() as p:
  opts={'headless':True,'args':['--no-sandbox']}
  if os.environ.get('PLAY_MUSIC_BROWSER'):opts['executable_path']=os.environ['PLAY_MUSIC_BROWSER']
  browser=p.chromium.launch(**opts);page=browser.new_page(viewport={'width':390,'height':844});errors=[];page.on('pageerror',lambda e:errors.append(str(e)));page.add_init_script(bridge);failed=[False]
  def api(route):
   query=parse_qs(urlparse(route.request.url).query)
   if failed[0]:route.fulfill(status=503,json={'error':'Synthetic collection outage'});return
   if query.get('kind')==['artist']:route.fulfill(json={'success':True,'data':{'songs':[{'id':'cached-fixture','name':'Saved collection fixture','artist':'Fixture artist','duration':180,'downloadUrl':[{'quality':'320kbps','url':'https://aac.saavncdn.com/fixture.mp4'}]}],'total':1}})
   else:route.fulfill(json={'tracks':[],'data':{'songs':[],'results':[]}})
  page.route('**/api/**',api);page.route('https://**/*',lambda r:r.abort())
  page.goto('http://127.0.0.1:4173');page.wait_for_selector('#artistShelf .artist-card');page.locator('#artistShelf .artist-card').first.click();page.wait_for_selector('[data-track-key="saavn:cached-fixture"]');page.wait_for_function("!document.querySelector('#remotePlay').disabled")
  assert page.locator('#launchLogo').count()==0
  page.evaluate("""()=>{const k='play-music-account:studio:row-music-collection-pages-v1',pages=JSON.parse(localStorage.getItem(k));for(const [,e] of pages){e.at=Date.now()-360000;e.until=Date.now()-1;}localStorage.setItem(k,JSON.stringify(pages));}""")
  failed[0]=True;page.reload();page.wait_for_selector('#artistShelf .artist-card');page.locator('#artistShelf .artist-card').first.click()
  page.wait_for_selector('[data-track-key="saavn:cached-fixture"]',timeout=1500);page.wait_for_function("document.querySelector('#sourceInfo').textContent.includes('Saved song list')");page.wait_for_selector('#remoteRetry:not([hidden])')
  page.locator('#tracks .row-play').click();page.wait_for_function("commands.some(c=>c.op==='play'&&c.data.track.id==='cached-fixture')")
  assert not errors,errors;browser.close();print('PASS persistent collection: saved rows after reload/outage, visible retry, playable cached metadata, no app launch animation. Native bridge mocked; no external audio.')
finally:server.terminate();server.wait()
