"""Install the pinned optional extractor without changing the system Python."""
from pathlib import Path
import subprocess,sys,venv
root=Path(__file__).resolve().parents[1]
target=root/'.youtube-venv'
venv.EnvBuilder(with_pip=True).create(target)
subprocess.run([str(target/'bin/python'),'-m','pip','install','--disable-pip-version-check','-r',str(root/'requirements-youtube.txt')],check=True)
