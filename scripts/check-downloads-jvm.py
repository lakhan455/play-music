"""Exercise real queue/transfer code with fake Android/network adapters, without live songs."""
from pathlib import Path
import subprocess,urllib.request,runpy,shutil,tempfile
root=Path(__file__).resolve().parents[1]
runpy.run_path(str(root/'scripts/durable-download-jvm-fixtures.py'))
with tempfile.TemporaryDirectory(prefix='music-download-check-') as d:
 temp=Path(d);jar=temp/'json.jar';jar.write_bytes(urllib.request.urlopen('https://repo.maven.apache.org/maven2/org/json/json/20250517/json-20250517.jar',timeout=30).read());classes=temp/'classes';classes.mkdir()
 prod=root/'app/src/main/java/in/mehfil/music'
 files=list(Path('/tmp/durable-test/src').rglob('*.java'))+[prod/(n+'.java') for n in ['OfflineDownloads','ResumableTransfer','OfflineFileTransfer','StreamPolicy','AudioCache','RecoveryBudget']]+[root/'tests/ResumableCheck.java']
 compiler=['javac','--release','17'] if shutil.which('javac') else ['java','-jar',str(root.parent/'android-toolchain/ecj.jar'),'-17','-proc:none','-nowarn']
 subprocess.run(compiler+['-cp',str(jar),'-d',str(classes)]+list(map(str,files)),check=True)
 for name in ['in.mehfil.music.DurableCheck','ResumableCheck']:subprocess.run(['java','-cp',str(classes)+':'+str(jar),name],check=True)
