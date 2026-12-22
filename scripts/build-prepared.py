"""Prepare matching signed APK/AAB with an external toolchain and private signing files.
Private signing material must stay outside this repository. No secrets are printed.
"""
from pathlib import Path
import subprocess,zipfile,shutil,json,hashlib,re,argparse
r=Path(__file__).resolve().parents[1]
p=argparse.ArgumentParser();p.add_argument('--toolchain',type=Path,required=True);p.add_argument('--keystore',type=Path,required=True);p.add_argument('--password-file',type=Path,required=True);args=p.parse_args()
t=args.toolchain.resolve();key=args.keystore.resolve();password=args.password_file.resolve()
if key.is_relative_to(r) or password.is_relative_to(r):raise SystemExit('Keep signing files outside the repository')
bt=t/'build-tools/android-16';sdk=t/'platform/android-36/android.jar';aapt=t/'aapt2-maven/aapt2';bundle=t/'bundletool.jar';b=r/'build/prepared';b.mkdir(parents=True,exist_ok=True)
version=re.search(r"versionName '([^']+)'",(r/'app/build.gradle').read_text())[1];code=int(re.search(r'versionCode (\d+)',(r/'app/build.gradle').read_text())[1])
def run(a):subprocess.run(list(map(str,a)),cwd=r,check=True)
run(['python','scripts/sync-web.py'])
manifest=b/'AndroidManifest.xml';manifest.write_text((r/'app/src/main/AndroidManifest.xml').read_text().replace('<manifest ','<manifest package="in.mehfil.music" ',1))
gen=b/'gen';classes=b/'classes';dex=b/'dex';test=b/'test-classes'
for folder in [gen,classes,dex,test]:
 if folder.exists():shutil.rmtree(folder)
 folder.mkdir()
res=b/'res.zip';res.unlink(missing_ok=True)
run([aapt,'compile','--dir',r/'app/src/main/res','-o',res])
linked=b/'resources.apk';run([aapt,'link','-o',linked,'-I',sdk,'--manifest',manifest,'--version-code',code,'--version-name',version,'--java',gen,'-A',r/'app/src/main/assets','-R',res,'--auto-add-overlay'])
compiler=['java','-jar',t/'ecj.jar','-1.8','-proc:none','-nowarn','-bootclasspath',str(sdk)+':'+str(bt/'core-lambda-stubs.jar')]
run(compiler+['-d',classes]+list((r/'app/src/main/java').rglob('*.java'))+list(gen.rglob('*.java')))
run(compiler+['-cp',classes,'-d',test]+list((r/'app/src/androidTest/java').rglob('*.java')))
run(['java','-cp',bt/'lib/d8.jar','com.android.tools.r8.D8','--lib',sdk,'--min-api','26','--output',dex]+list(classes.rglob('*.class')))
raw=b/'unsigned.apk';shutil.copyfile(linked,raw)
with zipfile.ZipFile(raw,'a',zipfile.ZIP_DEFLATED)as z:z.write(dex/'classes.dex','classes.dex')
aligned=b/'aligned.apk';run([bt/'zipalign','-f','4',raw,aligned]);apk=r/'release/Play-Music.apk'
run(['java','-jar',bt/'lib/apksigner.jar','sign','--ks',key,'--ks-key-alias','mehfil','--ks-pass','file:'+str(password),'--out',apk,aligned])
badging=subprocess.check_output([str(bt/'aapt'),'dump','badging',str(apk)],text=True)
if "versionCode='"+str(code)+"'" not in badging or "versionName='"+version+"'" not in badging:raise SystemExit('Packaged APK version mismatch')
cert=subprocess.check_output(['java','-jar',str(bt/'lib/apksigner.jar'),'verify','--verbose','--print-certs',str(apk)],text=True);(b/'certificate.txt').write_text(cert);shutil.copyfile(apk,r/'release/Mehfil-Music.apk')
proto=b/'proto.apk';run([aapt,'convert','--output-format','proto','-o',proto,linked]);base=b/'base.zip'
with zipfile.ZipFile(proto)as source,zipfile.ZipFile(base,'w',zipfile.ZIP_DEFLATED)as out:
 for name in source.namelist():
  if not name.endswith('/'):out.writestr('manifest/AndroidManifest.xml' if name=='AndroidManifest.xml' else name,source.read(name))
 out.write(dex/'classes.dex','dex/classes.dex')
unsigned=b/'unsigned.aab';unsigned.unlink(missing_ok=True);run(['java','-jar',bundle,'build-bundle','--modules='+str(base),'--output='+str(unsigned)])
aab=r/'release/Play-Music.aab'
run(['java','-m','jdk.jartool/sun.security.tools.jarsigner.Main','-keystore',key,'-storepass:file',password,'-signedjar',aab,unsigned,'mehfil'])
run(['java','-m','jdk.jartool/sun.security.tools.jarsigner.Main','-verify',aab]);run(['java','-jar',bundle,'validate','--bundle='+str(aab)])
sha=lambda path:hashlib.sha256(path.read_bytes()).hexdigest()
paths=sorted([f for folder in ['app/src/main','web/public']for f in (r/folder).rglob('*')if f.is_file()]+[r/f for f in ['app/build.gradle','build.gradle','scripts/sync-web.py','scripts/build-prepared.py']])
m=r/'release/source-manifest.json';m.write_text(json.dumps({str(f.relative_to(r)):sha(f)for f in paths},indent=2)+'\n')
metadata={'tag':'v'+version,'version_code':code,'sha256':sha(apk),'aab_sha256':sha(aab),'signer_sha256':'bae16368ddee66742dda39427946815ab64c25a667cda6a51028343bed164145','source_manifest_sha256':sha(m)}
(r/'release/metadata.json').write_text(json.dumps(metadata,indent=2)+'\n');(r/'release/SHA256SUMS.txt').write_text(sha(apk)+'  Play-Music.apk\n'+sha(apk)+'  Mehfil-Music.apk\n'+sha(aab)+'  Play-Music.aab\n')
run(['python','scripts/verify-release.py','--certificate-file',b/'certificate.txt']);print('Prepared',metadata['tag'],'APK',apk.stat().st_size,'AAB',aab.stat().st_size)
