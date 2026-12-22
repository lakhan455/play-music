"""Validate the exact prepared signed APK before publishing; never handles private keys."""
from pathlib import Path
import argparse,hashlib,json,re,zipfile
root=Path(__file__).resolve().parents[1]
p=argparse.ArgumentParser();p.add_argument('--certificate-file',type=Path,required=True);args=p.parse_args()
ORIGINAL_CERT='bae16368ddee66742dda39427946815ab64c25a667cda6a51028343bed164145'
metadata=json.loads((root/'release/metadata.json').read_text())
if not re.fullmatch(r'v\d+\.\d+\.\d+',metadata.get('tag','')):raise SystemExit('Invalid release tag')
if metadata.get('signer_sha256')!=ORIGINAL_CERT:raise SystemExit('Original signing identity is required')
gradle=(root/'app/build.gradle').read_text();android_manifest=(root/'app/src/main/AndroidManifest.xml').read_text()
version=metadata['tag'][1:];code=metadata['version_code']
if "versionName '"+version+"'" not in gradle or 'versionCode '+str(code) not in gradle:raise SystemExit('Release/Gradle version mismatch')
if 'android:versionName="'+version+'"' not in android_manifest or 'android:versionCode="'+str(code)+'"' not in android_manifest:raise SystemExit('Release/manifest version mismatch')

manifest_bytes=(root/'release/source-manifest.json').read_bytes()
if hashlib.sha256(manifest_bytes).hexdigest()!=metadata.get('source_manifest_sha256'):raise SystemExit('Source manifest checksum mismatch')
manifest=json.loads(manifest_bytes)
for name,expected in manifest.items():
 path=(root/name).resolve()
 if not path.is_relative_to(root.resolve()) or hashlib.sha256(path.read_bytes()).hexdigest()!=expected:raise SystemExit('Prepared source mismatch: '+name)
apk=root/'release/Mehfil-Music.apk'
sha=hashlib.sha256(apk.read_bytes()).hexdigest()
if sha!=metadata.get('sha256'):raise SystemExit('APK hash mismatch')
cert=args.certificate_file.read_text()
match=re.search(r'Signer #1 certificate SHA-256 digest: ([a-fA-F0-9]+)',cert)
if not match or match.group(1).lower()!=metadata.get('signer_sha256','').lower():raise SystemExit('APK signing certificate mismatch')
with zipfile.ZipFile(apk)as z:
 required={'classes.dex','AndroidManifest.xml','assets/www/index.html','assets/www/app.js','assets/www/collection.mjs'}
 if not required.issubset(z.namelist()):raise SystemExit('Missing application content')
 for path in (root/'app/src/main/assets/www').rglob('*'):
  if path.is_file() and z.read('assets/www/'+path.relative_to(root/'app/src/main/assets/www').as_posix())!=path.read_bytes():raise SystemExit('Bundled web assets mismatch')
 if any(n.endswith(('.jks','.keystore')) for n in z.namelist()):raise SystemExit('Private key found in APK')
canonical=root/'release/Play-Music.apk'
if not canonical.is_file() or hashlib.sha256(canonical.read_bytes()).hexdigest()!=sha:raise SystemExit('Canonical APK and legacy alias differ')
expected=sha+'  Play-Music.apk\n'+sha+'  Mehfil-Music.apk\n'
if metadata.get('aab_sha256'):
 aab=root/'release/Play-Music.aab'
 if hashlib.sha256(aab.read_bytes()).hexdigest()!=metadata['aab_sha256']:raise SystemExit('AAB hash mismatch')
 expected+=metadata['aab_sha256']+'  Play-Music.aab\n'
 with zipfile.ZipFile(aab)as bundle,zipfile.ZipFile(apk)as installed:
  if bundle.read('base/dex/classes.dex')!=installed.read('classes.dex'):raise SystemExit('AAB/APK code mismatch')
  for path in (root/'app/src/main/assets/www').rglob('*'):
   if path.is_file() and bundle.read('base/assets/www/'+path.relative_to(root/'app/src/main/assets/www').as_posix())!=path.read_bytes():raise SystemExit('AAB assets mismatch')
  if any(n.endswith(('.jks','.keystore'))for n in bundle.namelist()):raise SystemExit('Private key found in AAB')
if(root/'release/SHA256SUMS.txt').read_text()!=expected:raise SystemExit('Checksum file mismatch')
print('Verified prepared APK, signing certificate, assets and checksum:',metadata['tag'])
