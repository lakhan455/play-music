"""Exercise real queue/transfer code with fake Android/network adapters, without live songs."""
from pathlib import Path
import subprocess,runpy,shutil,tempfile,hashlib
root=Path(__file__).resolve().parents[1]
runpy.run_path(str(root/'scripts/durable-download-jvm-fixtures.py'))
with tempfile.TemporaryDirectory(prefix='music-download-check-') as d:
 temp=Path(d);jar=root/'tests/vendor/json-20250517.jar';assert hashlib.sha256(jar.read_bytes()).hexdigest()=='3ea61b2a06e31edf1c91134fe9106b0ebb16628be169f3db75bc7a2b06b45796','Pinned JSON test dependency changed';classes=temp/'classes';classes.mkdir()
 prod=root/'app/src/main/java/in/mehfil/music'
 files=[p for p in Path('/tmp/durable-test/src').rglob('*.java') if p.name!='AudioSettings.java']+[prod/(n+'.java') for n in ['OfflineDownloads','ResumableTransfer','OfflineFileTransfer','StreamPolicy','AudioCache','RecoveryBudget','DeviceAudio','AudioSettings']]+[root/'tests/ResumableCheck.java',root/'tests/DeviceAudioCheck.java',root/'tests/AudioSettingsCheck.java']
 compiler=['javac','--release','17'] if shutil.which('javac') else ['java','-jar',str(root.parent/'android-toolchain/ecj.jar'),'-17','-proc:none','-nowarn']
 subprocess.run(compiler+['-cp',str(jar),'-d',str(classes)]+list(map(str,files)),check=True)
 for name in ['in.mehfil.music.DurableCheck','ResumableCheck','DeviceAudioCheck','AudioSettingsCheck']:subprocess.run(['java','-cp',str(classes)+':'+str(jar),name],check=True)
