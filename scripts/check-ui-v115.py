import subprocess,time,io,wave,json
from playwright.sync_api import sync_playwright
server=subprocess.Popen(['node','scripts/preview.mjs'],cwd='mehfil-android',stdout=subprocess.DEVNULL)
try:
 time.sleep(.5)
 with sync_playwright() as p:
  browser=p.chromium.launch(executable_path='/tmp/music-browser/chrome-headless-shell-linux64/chrome-headless-shell',args=['--no-sandbox','--single-process','--no-zygote'])
  page=browser.new_page(viewport={'width':390,'height':844});errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
  page.add_init_script('localStorage.setItem("play-music-onboarding","true")')
  t={'id':'Ab12','title':'Third source song','artist':'Audius Artist','source':'audius','duration':90}
  def api(r):
   u=r.request.url
   if '/audius/search' in u:r.fulfill(json={'tracks':[t],'hasMore':False})
   elif '/audius/stream' in u:r.fulfill(json={'url':'https://v.monophonic.digital/tracks/cidstream/QmTest'})
   else:r.fulfill(status=503,json={'error':'Fixture source offline'})
  page.route('**/api/**',api)
  buf=io.BytesIO()
  with wave.open(buf,'wb') as w:w.setnchannels(1);w.setsampwidth(2);w.setframerate(8000);w.writeframes(b'\0\0'*8000*10)
  page.route('https://v.monophonic.digital/**',lambda r:r.fulfill(body=buf.getvalue(),content_type='audio/wav'))
  page.goto('http://127.0.0.1:4173');page.locator('[data-tab="search"]').click();page.locator('#query').fill('third source');page.wait_for_selector('#tracks .track');assert page.locator('#tracks .track small').inner_text().endswith('Audius')
  page.locator('[data-source="audius"]').click();assert page.locator('#tracks .track').count()==1
  assert 'search_query=third%20source' in page.locator('#youtubeSearchLink').get_attribute('href')
  page.locator('#tracks .track .track-title').click();page.wait_for_function('!document.getElementById("audio").paused');assert page.locator('#expandedTitle').inner_text()=='Third source song'
  page.locator('#quickSave').click();assert page.locator('#addPlaylistDialog').is_visible();page.locator('[data-close="addPlaylistDialog"]').click();page.locator('[data-close="playerDialog"]').click()
  page.locator('#tracks .track-more').click();page.locator('#menuLike').click();assert 'audius' in page.evaluate('localStorage.getItem("mehfil-favourites")')
  assert not errors,errors
  print('PASS: source isolation, Audius tab/label, URL resolution and real WAV playback, playlist chooser, favourites, YouTube fallback; no JS errors')
  browser.close()
finally:server.terminate()
