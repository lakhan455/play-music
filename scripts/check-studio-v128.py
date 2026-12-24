"""UI coverage with a deterministic native bridge; no live-provider speed claims."""
from pathlib import Path
import os,subprocess,time
from playwright.sync_api import sync_playwright
root=Path(__file__).resolve().parents[1];screens=root/'build/studio-previews';screens.mkdir(parents=True,exist_ok=True)
server=subprocess.Popen(['node','scripts/preview.mjs'],cwd=root,stdout=subprocess.DEVNULL)
try:
 time.sleep(.5)
 with sync_playwright() as p:
  options={'headless':True,'args':['--no-sandbox']}
  if os.environ.get('PLAY_MUSIC_BROWSER'):options['executable_path']=os.environ['PLAY_MUSIC_BROWSER']
  browser=p.chromium.launch(**options);page=browser.new_page(viewport={'width':390,'height':844});errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
  page.add_init_script("""(()=>{if(window!==window.top)return;window.commands=[];window.player={};window.saved=[{source:'local',id:'dl_saavn_night',title:'Midnight frequency',artist:'Test artist',duration:180,image:'/portraits/697691.jpg',downloadSource:'saavn',originalId:'night',downloadBytes:5000000},{source:'local',id:'dl_audius_phonk',title:'Phonk after dark',artist:'Test artist',duration:160,image:'/portraits/455130.jpg',downloadSource:'audius',originalId:'phonk',downloadBytes:4000000}];localStorage.setItem('play-music-onboarded-studio','true');localStorage.setItem('play-music-account:studio:play-music-artists',JSON.stringify([{id:'697691',name:'Artist collection',image:'/portraits/697691.jpg'}]));window.PlayMusicNative={ready:Promise.resolve(),call:async(op,data)=>{commands.push({op,data});if(op==='auth.restore'||op==='auth.status')return{signedIn:true,configured:true,user:{id:'studio',name:'Your listening room',email:'studio@example.test'}};if(op==='download.list')return{tracks:saved,bytes:saved.length*4000000,limit:0,freeBytes:5000000000};if(op==='download.status')return{persistent:true,items:[{source:'saavn',id:'pending',title:'Not saved yet',state:'queued'}],running:false};if(op==='download.remove'){saved=saved.filter(t=>t.id!==data.id);player={};return{};}if(op==='download.start')return{accepted:true};if(op==='file.exists')return{exists:true};if(op==='play'){player={...data,track:data.track,playing:true,active:true,position:0,duration:180000,stage:'ready',audioPath:'offline'};return{accepted:true};}if(op==='state')return player;if(op==='cache.stats')return{bytes:0,count:0,limit:96000000};if(op==='audio.settings')return{quality:'high'};return{};}};})();""")
  songs=[{'id':'night','source':'saavn','title':'Midnight frequency','artist':'Test artist','duration':180,'image':'/portraits/697691.jpg'},{'id':'phonk123','source':'audius','title':'Phonk after dark','artist':'Test artist','duration':160,'downloadAllowed':True,'image':'/portraits/455130.jpg'},{'id':'funk123','source':'saavn','title':'Funk horizon','artist':'Test artist','duration':200,'image':'/portraits/455135.jpg'}]
  video={'id':'abcdefghijk','source':'youtube','title':'Phonk after dark','artist':'Test artist','duration':160}
  def api(route):
   url=route.request.url
   if '/api/youtube/search' in url:route.fulfill(json={'tracks':[video]})
   elif '/api/audius/search' in url:route.fulfill(json={'tracks':[songs[1]]})
   elif '/api/search' in url:route.fulfill(json={'tracks':songs,'total':3})
   elif '/api/catalog' in url:
    if 'kind=artist' in url and 'page=0' in url:assert 'sort=latest' in url
    route.fulfill(json={'data':{'songs':[{'id':t['id'],'name':t['title'],'artist':t['artist'],'duration':t['duration'],'image':[{'url':t['image']}]} for t in songs],'total':3}})
   else:route.fulfill(json={'tracks':[],'data':[]})
  page.route('**/api/**',api);page.route('https://**/*',lambda r:r.abort())
  page.goto('http://127.0.0.1:4173');page.wait_for_function("document.querySelector('#accountEmail').textContent==='studio@example.test'");page.wait_for_selector('#forYouShelf .shelf-card')
  assert page.locator('#studioIntro').count()==0;assert page.locator('#forYouTitle').inner_text()=='Latest from your artists';assert page.locator('[data-language=phonk]').count()==1;assert page.locator('[data-language=funk]').count()==1
  assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
  page.screenshot(path=str(screens/'home-mobile.png'))
  page.locator('[data-tab=collection]').click();page.locator('[data-view=offline]').click();page.wait_for_selector('#tracks .remove-download');assert page.locator('#tracks .track').count()==2
  assert page.locator('#downloadManager,#pauseDownloads,#wifiDownloads,#pendingDownloads').count()==0
  assert 'Not saved yet' not in page.locator('#musicSection').inner_text()
  for row in page.locator('#tracks .track').all():assert row.locator('button').count()==2;assert row.locator('.row-play').is_visible();assert row.locator('.remove-download').is_visible()
  page.screenshot(path=str(screens/'downloads-mobile.png'))
  page.locator('#tracks .row-play').first.click();page.wait_for_function("window.commands.some(c=>c.op==='play')")
  assert not any(c['op']=='file.exists' for c in page.evaluate('window.commands')),'Downloaded song made an unnecessary preflight round trip'
  page.wait_for_selector('#playerDialog[open]');page.screenshot(path=str(screens/'player-mobile.png'));page.locator('[data-close=playerDialog]').click()
  page.locator('#tracks .remove-download').first.click();page.wait_for_function('window.saved.length===1')
  page.locator('#offlineBack').click();page.locator('[data-tab=search]').click();page.locator('#query').fill('phonk');page.locator('#searchForm').evaluate('(e)=>e.requestSubmit()');page.wait_for_selector('.youtube-row')
  page.locator('.youtube-row .track-more').click();assert page.locator('#menuAlternates').inner_text()=='Find an audio recording';page.locator('#menuAlternates').click();page.wait_for_selector('#alternateMatches .alternate-choice')
  assert 'YouTube' not in page.locator('#alternateMatches').inner_text();assert page.locator('#alternateMatches .alternate-download').count()>0
  page.locator('[data-close=alternateDialog]').click();page.locator('.youtube-row .row-play').click();page.wait_for_selector('#youtubeDialog[open]');assert '/embed/abcdefghijk' in page.locator('#youtubeEmbed iframe').get_attribute('src');assert page.locator('#youtubeAudioVersion').is_visible();page.locator('[data-close=youtubeDialog]').click()
  page.screenshot(path=str(screens/'search-mobile.png'))
  for width in [320,390,768,1440]:
   page.set_viewport_size({'width':width,'height':900});page.locator('[data-tab=discover]').click();assert page.evaluate('document.documentElement.scrollWidth<=innerWidth'),str({'width':width,'offenders':page.evaluate('[...document.querySelectorAll("body *")].filter(e=>e.getBoundingClientRect().right>innerWidth+1&&getComputedStyle(e).position!=="fixed").map(e=>({id:e.id,cls:e.className,right:e.getBoundingClientRect().right})).slice(0,18)')})
   if width==1440:page.screenshot(path=str(screens/'home-desktop.png'))
   page.locator('[data-tab=collection]').click();page.locator('[data-view=offline]').click();assert page.evaluate('document.documentElement.scrollWidth<=innerWidth'),f'Downloads overflows at {width}'
  assert not errors,errors
  print('PASS Listening Room: distinct theme, Home/Library/search/player, Downloads has only saved rows and play/delete, no queue controls, no downloaded-file preflight, Phonk/Funk, separate audio-source choices and visible official YouTube player, 320/390/768/1440px layouts. Native bridge mocked.')
  browser.close()
finally:server.terminate();server.wait()
