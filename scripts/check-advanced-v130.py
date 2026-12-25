"""Deterministic metadata/native bridge tests. No external music is fetched or played."""
from pathlib import Path
import os,re,subprocess,time,json
from urllib.parse import urlparse,parse_qs
from playwright.sync_api import sync_playwright
root=Path(__file__).resolve().parents[1];screens=root/'build/studio-previews';screens.mkdir(parents=True,exist_ok=True)
bridge=re.search(r'page.add_init_script\("""(.*?)"""\)',(root/'scripts/check-studio-v128.py').read_text(),re.S).group(1)
server=subprocess.Popen(['node','scripts/preview.mjs'],cwd=root,stdout=subprocess.DEVNULL)
try:
 time.sleep(.5)
 with sync_playwright() as p:
  opts={'headless':True,'args':['--no-sandbox']}
  if os.environ.get('PLAY_MUSIC_BROWSER'):opts['executable_path']=os.environ['PLAY_MUSIC_BROWSER']
  browser=p.chromium.launch(**opts);page=browser.new_page(viewport={'width':390,'height':844});errors=[];calls=[]
  page.on('pageerror',lambda e:errors.append(str(e)));page.add_init_script(bridge)
  page.add_init_script("""window.collectionWrites=0;const original=Storage.prototype.setItem;Storage.prototype.setItem=function(k,v){if(k.includes(':mehfil-'))collectionWrites++;return original.call(this,k,v);};""")
  def api(route):
   params=parse_qs(urlparse(route.request.url).query);kind=params.get('kind',[''])[0];n=int(params.get('page',['0'])[0]);calls.append((kind,n))
   if kind=='playlist-search':
    query=params.get('q',[''])[0];base=500 if 'romantic' in query else 600
    results=[{'id':str(base+n*30+i),'name':query+' fixture '+str(n*30+i),'songCount':32,'image':[{'url':'/portraits/697691.jpg'}]} for i in range(30 if n==0 else 2)]
    route.fulfill(json={'data':{'results':results,'total':32}})
   elif kind=='playlist':
    ids=range(n*30,min(n*30+30,32));route.fulfill(json={'data':{'songs':[{'id':'fixture'+str(i),'name':'Song fixture '+str(i),'artist':'Test artist','duration':180} for i in ids],'songCount':32}})
   elif kind=='artist':route.fulfill(json={'data':{'songs':[{'id':'artist'+str(i),'name':'Artist fixture '+str(i),'artist':'Test artist','duration':180} for i in range(3)],'total':3}})
   else:route.fulfill(json={'tracks':[],'data':{'results':[]}})
  page.route('**/api/**',api);page.route('https://**/*',lambda r:r.abort())
  page.goto('http://127.0.0.1:4173');page.wait_for_selector('#forYouShelf .shelf-card');page.wait_for_selector('#playlistCategories button')
  assert page.locator('#playlistCategories button').count()==17
  assert page.locator('#editorialShelf .explore-playlist').count()>=7
  assert page.locator('#editorialShelf button button').count()==0
  page.wait_for_function("!document.querySelector('#launchLogo')",timeout=2000)
  page.locator('[data-category=romantic]').click();page.wait_for_selector('[data-playlist-id="500"]')
  assert page.locator('#editorialShelf .explore-playlist').count()==30
  page.locator('[data-playlist-id="500"] .playlist-save').click()
  page.wait_for_function("JSON.parse(localStorage.getItem('play-music-account:studio:mehfil-playlists')||'[]').some(p=>p.tracks.length===32)")
  assert ('playlist',0) in calls and ('playlist',1) in calls
  page.locator('[data-playlist-id="500"] .playlist-play').click();page.wait_for_function("commands.some(c=>c.op==='play'&&c.data.track.id==='fixture0')")
  page.locator('[data-close=playerDialog]').click();page.locator('#remoteBack').click();page.locator('#playlistMore').click();page.wait_for_selector('[data-playlist-id="530"]')
  assert page.locator('#editorialShelf .explore-playlist').count()==32
  page.locator('[data-category=hindi]').click();page.wait_for_selector('[data-playlist-id="600"]')
  page.locator('[data-category=romantic]').click();page.wait_for_selector('[data-playlist-id="500"]')
  assert not page.locator('[data-playlist-id="600"]').count(),'Stale category response crossed over'
  page.locator('[data-tab=search]').click();search=page.locator('#searchForm input');assert search.evaluate("e=>getComputedStyle(e).borderTopWidth==='0px'&&getComputedStyle(e).backgroundColor==='rgba(0, 0, 0, 0)'")
  assert page.locator('.search-icon svg').count()==1
  page.screenshot(path=str(screens/'clean-search-v130.png'))
  before=page.evaluate('collectionWrites');page.locator('[data-tab=discover]').click();page.locator('[data-tab=collection]').click();page.locator('[data-tab=discover]').click();after=page.evaluate('collectionWrites');assert after-before<=1,(before,after)
  page.locator('[data-category=for-you]').click()
  for width in [320,390,768,1440]:
   page.set_viewport_size({'width':width,'height':900});assert page.evaluate('document.documentElement.scrollWidth<=innerWidth'),width
   if width==390:page.screenshot(path=str(screens/'playlists-v130-mobile.png'))
  page.evaluate("Object.defineProperty(navigator,'onLine',{get:()=>false,configurable:true})")
  page.locator('[data-category=romantic]').click();assert 'Saved playlist list' in page.locator('#playlistExplorerStatus').inner_text()
  assert page.locator('[data-playlist-id="500"]').count()==1
  reduced=browser.new_page(reduced_motion='reduce');reduced.route('https://**/*',lambda r:r.abort());reduced.goto('http://127.0.0.1:4173');assert reduced.locator('#launchLogo').count()==0
  assert not errors,errors
  print('PASS advanced UI: 17 categories, personal/catalog mixes, paginated playlist discovery, complete 32-song Save, Play, category isolation, cached offline metadata, clean SVG search, unchanged-library write suppression, reduced-motion startup, 320/390/768/1440px. Native bridge mocked.')
  browser.close()
finally:server.terminate();server.wait()
