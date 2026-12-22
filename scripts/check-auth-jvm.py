"""Run the production session restore/refresh controller with deterministic adapters."""
from pathlib import Path
import subprocess,runpy,tempfile,hashlib,shutil
root=Path(__file__).resolve().parents[1]
runpy.run_path(str(root/'scripts/auth-jvm-fixtures.py'))
jar=root/'tests/vendor/json-20250517.jar'
assert hashlib.sha256(jar.read_bytes()).hexdigest()=='3ea61b2a06e31edf1c91134fe9106b0ebb16628be169f3db75bc7a2b06b45796'
with tempfile.TemporaryDirectory(prefix='music-auth-check-') as d:
 files=list(Path('/tmp/supabase-test/src').rglob('*.java'))+[root/'app/src/main/java/in/mehfil/music/GoogleLogin.java']
 compiler=['javac','--release','17'] if shutil.which('javac') else ['java','-jar',str(root.parent/'android-toolchain/ecj.jar'),'-17','-proc:none','-nowarn']
 subprocess.run(compiler+['-cp',str(jar),'-d',d]+list(map(str,files)),check=True)
 subprocess.run(['java','-cp',d+':'+str(jar),'in.mehfil.music.AuthCheck'],check=True)
