import subprocess,time,json,io,wave,base64
from playwright.sync_api import sync_playwright
server=subprocess.Popen(['node','scripts/preview.mjs'],cwd='mehfil-android',stdout=subprocess.DEVNULL)
try:
 time.sleep(.5)
 with sync_playwright() as p:
  browser=p.chromium.launch(executable_path='/tmp/music-browser/chrome-headless-shell-linux64/chrome-headless-shell',args=['--no-sandbox','--single-process','--no-zygote'])
  page=browser.new_page(viewport={'width':390,'height':844},device_scale_factor=1);errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
  track={'id':'test1','title':'Test Song','artist':'Test Artist','source':'saavn','duration':90,'streamUrl':'https://aac.saavncdn.com/test.mp4','streamExpiresAt':int(time.time()*1000)+500000}
  track2={**track,'id':'test2','title':'Another Song'}
  page.add_init_script('localStorage.setItem("play-music-onboarding","true");localStorage.setItem("mehfil-playlists",'+json.dumps(json.dumps([{'id':'p1','name':'My Mix','tracks':[track,track2]}]))+');localStorage.setItem("play-music-artists",JSON.stringify([{id:"123",name:"Test Artist"}]));')
  buf=io.BytesIO()
  with wave.open(buf,'wb') as w:w.setnchannels(1);w.setsampwidth(2);w.setframerate(8000);w.writeframes(b'\0\0'*8000*4)
  page.route('https://aac.saavncdn.com/**',lambda r:r.fulfill(body=buf.getvalue(),content_type='audio/wav'))
  page.route('**/api/**',lambda r:r.fulfill(json={'data':{'songs':[],'results':[]}}))
  page.goto('http://127.0.0.1:4173');page.wait_for_timeout(600)
  page.locator('[data-tab="collection"]').click();page.locator('#libraryArtistsTab').click();page.locator('#savedArtists strong').scroll_into_view_if_needed();assert page.locator('#savedArtists strong').inner_text()=='Test Artist';page.screenshot(path='/tmp/library114.png')
  page.locator('#collectionQuery').fill('missing');assert page.locator('#savedArtists').inner_text()=='No matching artists.'
  page.locator('[data-view="playlists"]').first.click();page.locator('#playlistCards .playlist-card').click();page.locator('#playlistQuery').fill('Another');assert page.locator('#tracks .track').count()==1
  page.locator('#playlistQuery').fill('');page.locator('#detailPlay').click();page.wait_for_function('!document.getElementById("audio").paused');assert page.locator('#quickQueue').is_visible();page.screenshot(path='/tmp/player114.png');page.locator('#quickShare').click();assert page.locator('#shareLink').input_value().startswith('https://www.jiosaavn.com/search/song/')
  page.locator('[data-close="shareDialog"]').click();page.locator('#quickQueue').click();assert page.locator('#sectionTitle').inner_text()=='Up next'
  assert not errors,errors
  page.screenshot(path='/tmp/ui114.png');print('PASS: mobile library artists/search, playlist filter, real browser WAV playback, share link, player queue; no JS errors')
  browser.close()
finally:server.terminate()
