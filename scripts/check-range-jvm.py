from pathlib import Path
import subprocess,shutil,tempfile
root=Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory() as d:
 compiler=['javac','--release','17'] if shutil.which('javac') else ['java','-jar',str(root.parent/'android-toolchain/ecj.jar'),'-17','-proc:none','-nowarn']
 subprocess.run(compiler+['-d',d]+[str(root/p) for p in ['app/src/main/java/in/mehfil/music/StreamPolicy.java','app/src/main/java/in/mehfil/music/RangeReader.java','app/src/main/java/in/mehfil/music/JamendoPolicy.java','tests/RangeReaderCheck.java']],check=True)
 subprocess.run(['java','-cp',d,'in.mehfil.music.RangeReaderCheck'],check=True)
