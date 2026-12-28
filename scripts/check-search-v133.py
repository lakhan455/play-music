"""Search caret/IME and nonblocking launch regressions. Synthetic metadata only."""
from pathlib import Path
import os,re,subprocess,time
from playwright.sync_api import sync_playwright
root=Path(__file__).resolve().parents[1]
bridge=re.search(r'page.add_init_script\("""(.*?)"""\)',(root/'scripts/check-studio-v128.py').read_text(),re.S).group(1)
server=subprocess.Popen(['node','scripts/preview.mjs'],cwd=root,stdout=subprocess.DEVNULL)
try:
 time.sleep(.5)
 with sync_playwright() as p:
  opts={'headless':True,'args':['--no-sandbox']}
  if os.environ.get('PLAY_MUSIC_BROWSER'):opts['executable_path']=os.environ['PLAY_MUSIC_BROWSER']
  browser=p.chromium.launch(**opts);page=browser.new_page(viewport={'width':390,'height':844});errors=[];page.on('pageerror',lambda e:errors.append(str(e)));page.add_init_script(bridge)
  requests=[];held=[]
  def api(route):
   requests.append(route.request.url)
   if 'q=hold&' in route.request.url:held.append(route);return
   route.fulfill(json={'tracks':[],'data':{'songs':[],'results':[]}})
  page.route('**/api/**',api);page.route('https://**/*',lambda r:r.abort())
  page.goto('http://127.0.0.1:4173');page.wait_for_function("document.querySelector('#accountEmail').textContent==='studio@example.test'")
  page.locator('[data-tab=search]').click();q=page.locator('#query')
  q.fill('hello ');page.wait_for_timeout(950)
  assert q.input_value()=='hello ',q.input_value()
  assert q.evaluate('(e)=>e.selectionStart')==6
  q.press_sequentially('world');page.wait_for_timeout(950);assert q.input_value()=='hello world'
  q.evaluate('(e)=>e.setSelectionRange(5,5)');q.press_sequentially('  ');page.wait_for_timeout(950)
  assert q.input_value()=='hello   world'
  assert q.evaluate('(e)=>[e.selectionStart,e.selectionEnd]')==[7,7]
  q.press_sequentially('new ');page.wait_for_timeout(950);assert q.input_value()=='hello  new  world'
  q.fill('hold');page.wait_for_timeout(750);assert held
  q.fill('hold new ');page.wait_for_timeout(950)
  for route in held:route.fulfill(json={'tracks':[],'data':{'songs':[],'results':[]}})
  page.wait_for_timeout(150);assert q.input_value()=='hold new ';assert q.evaluate('(e)=>e.selectionStart')==9
  # The debounce must not send incomplete IME text, even after the normal interval.
  before=len(requests)
  q.evaluate("e=>{e.dispatchEvent(new CompositionEvent('compositionstart'));e.value='नमस्ते ';e.setSelectionRange(7,7);e.dispatchEvent(new InputEvent('input',{isComposing:true,bubbles:true}));}")
  page.wait_for_timeout(850);assert len(requests)==before
  q.evaluate("e=>e.dispatchEvent(new CompositionEvent('compositionend'))");page.wait_for_timeout(950)
  assert q.input_value()=='नमस्ते ';assert len(requests)>before,(requests,page.locator('#sourceInfo').inner_text(),errors)
  assert not errors,errors
  # Launch still finishes if the entire application module fails to load.
  launch=browser.new_page();launch.route('**/launch.js',lambda r:(_ for _ in ()).throw(AssertionError('Removed launch script requested')));launch.route('**/app.js',lambda r:r.abort());launch.route('https://**/*',lambda r:r.abort())
  launch.goto('http://127.0.0.1:4173');launch.wait_for_function("!document.querySelector('#launchLogo')",timeout=1600)
  android=browser.new_page();android.route('**/app.js',lambda r:r.abort());android.goto('http://127.0.0.1:4173/?native=1');assert android.locator('#launchLogo').count()==0
  reduced=browser.new_page(reduced_motion='reduce');reduced.route('**/app.js',lambda r:r.abort());reduced.goto('http://127.0.0.1:4173');assert reduced.locator('#launchLogo').count()==0
  browser.close();print('PASS search: trailing/middle spaces, caret after debounce/results, IME; launch ends without app/network and respects reduced motion.')
finally:server.terminate();server.wait()
