"""Validate the exact prepared signed APK before publishing; never handles private keys."""
from pathlib import Path
import argparse,hashlib,json,re,zipfile
root=Path(__file__).resolve().parents[1]
p=argparse.ArgumentParser();p.add_argument('--certificate-file',type=Path,required=True);args=p.parse_args()
metadata=json.loads((root/'release/metadata.json').read_text())
if not re.fullmatch(r'v\d+\.\d+\.\d+',metadata.get('tag','')):raise SystemExit('Invalid release tag')
apk=root/'release/Mehfil-Music.apk'
sha=hashlib.sha256(apk.read_bytes()).hexdigest()
if sha!=metadata.get('sha256'):raise SystemExit('APK hash mismatch')
cert=args.certificate_file.read_text()
match=re.search(r'Signer #1 certificate SHA-256 digest: ([a-fA-F0-9]+)',cert)
if not match or match.group(1).lower()!=metadata.get('signer_sha256','').lower():raise SystemExit('APK signing certificate mismatch')
with zipfile.ZipFile(apk)as z:
 required={'classes.dex','AndroidManifest.xml','assets/www/index.html','assets/www/app.js','assets/www/collection.mjs'}
 if not required.issubset(z.namelist()):raise SystemExit('Missing application content')
 if any(n.endswith(('.jks','.keystore')) for n in z.namelist()):raise SystemExit('Private key found in APK')
canonical=root/'release/Play-Music.apk'
if not canonical.is_file() or hashlib.sha256(canonical.read_bytes()).hexdigest()!=sha:raise SystemExit('Canonical APK and legacy alias differ')
expected=sha+'  Play-Music.apk\n'+sha+'  Mehfil-Music.apk\n'
if(root/'release/SHA256SUMS.txt').read_text()!=expected:raise SystemExit('Checksum file mismatch')
print('Verified prepared APK, signing certificate, assets and checksum:',metadata['tag'])
