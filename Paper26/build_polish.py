"""Build the 4.0.5 avatar polish against the actual Paper 26.3 runtime.
No live release files are changed until compilation and validation succeed.
"""
import argparse, hashlib, json, os, re, shutil, subprocess, sys, tempfile, urllib.request, zipfile
from pathlib import Path
from pack_polish import run as polish

ROOT=Path(__file__).resolve().parent
BASE_RELEASE='404 4.0.4'
VERSION='4.0.5'
def hashfile(path,alg='sha256'):return hashlib.new(alg,path.read_bytes()).hexdigest()
def checked(args,**kw):subprocess.run([str(x) for x in args],check=True,**kw)
def main():
    p=argparse.ArgumentParser();p.add_argument('--server-root',type=Path);p.add_argument('--download-paper',action='store_true');p.add_argument('--install',action='store_true');p.add_argument('--publish-files',action='store_true')
    a=p.parse_args()
    release=(ROOT/'release.txt').read_text().split()
    assert ' '.join(release[:2])==BASE_RELEASE,'Expected the verified 4.0.4 release as build input'
    assert hashfile(ROOT/'PetCraft.jar')==release[2] and hashfile(ROOT/'Grove-26-402.zip')==release[3],'Release mismatch'
    javac=shutil.which('javac');java=shutil.which('java')
    if not javac or not java:raise SystemExit('Java 25 JDK with javac is required.')
    with tempfile.TemporaryDirectory(prefix='petcraft405-') as td:
        stage=Path(td);src=stage/'src';shutil.copytree(ROOT/'src',src)
        shutil.copy(ROOT/'sources.txt',stage/'sources.txt')
        pack=stage/'Grove-26-402.zip';polish(ROOT/pack.name,pack,src/'Hop.java')
        h=src/'Hop.java';h.write_text(re.sub(r'static final String PACK="[a-f0-9]{40}"',f'static final String PACK="{hashfile(pack,"sha1")}"',h.read_text(encoding='utf-8')),encoding='utf-8')
        yml=stage/'plugin.yml';yml.write_text((ROOT/'plugin.yml').read_text().replace('version: 4.0.4','version: '+VERSION),encoding='utf-8')
        if a.download_paper:
            request=urllib.request.Request('https://fill.papermc.io/v3/projects/paper/versions/26.3/builds/277',headers={'User-Agent':'PetCraft build (https://github.com/AstroValex/PetCraft)'})
            with urllib.request.urlopen(request,timeout=60) as res:meta=json.load(res)
            download=meta['downloads']['server:default'];paper=stage/'paper.jar'
            request=urllib.request.Request(download['url'],headers={'User-Agent':'PetCraft build (https://github.com/AstroValex/PetCraft)'})
            with urllib.request.urlopen(request,timeout=180) as res, paper.open('wb') as out:shutil.copyfileobj(res,out)
            if download.get('checksums',{}).get('sha256'):assert hashfile(paper)==download['checksums']['sha256']
            runtime=stage/'runtime';runtime.mkdir()
            checked([java,'-Dpaperclip.patchonly=true','-jar',paper],cwd=runtime)
        elif a.server_root:
            folder=a.server_root.resolve()
            runtime=folder/'Local-26.3' if (folder/'Local-26.3').is_dir() else folder
            if not (runtime/'libraries').is_dir():raise SystemExit('Use the folder where Paper already ran (Local-26.3).')
        else:raise SystemExit('Choose --download-paper or --server-root.')
        libs=list((runtime/'libraries').rglob('*.jar'))+list((runtime/'versions').rglob('*.jar'))+list((runtime/'cache').rglob('*.jar'))
        if not libs:raise SystemExit('Paper runtime libraries were not found.')
        # Retain non-code resources (especially courses.bin) from the verified plugin.
        classes=stage/'classes';classes.mkdir()
        with zipfile.ZipFile(ROOT/'PetCraft.jar') as z:z.extractall(classes)
        cp=os.pathsep.join(map(str,libs+[classes]))
        checked([javac,'-encoding','UTF-8','-cp',cp,'-d',classes,'@sources.txt'],cwd=stage)
        shutil.copy(yml,classes/'plugin.yml')
        jar=stage/'PetCraft.jar'
        with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED,compresslevel=7) as z:
            for path in sorted(classes.rglob('*')):
                if path.is_file():z.write(path,path.relative_to(classes).as_posix())
        with zipfile.ZipFile(jar) as z:
            assert z.testzip() is None and 'hop/Hop.class' in z.namelist() and 'hop/QuaternionCompat.class' in z.namelist()
            assert ('version: '+VERSION).encode() in z.read('plugin.yml')
        for test in ('test_avatars.py','test_picker.py','test_rounds.py'):
            shutil.copy(ROOT/test,stage/test)
            checked([sys.executable,stage/test],cwd=stage)
        manifest=f'405 {VERSION} {hashfile(jar)} {hashfile(pack)}\n'
        if a.publish_files:
            for file in (jar,pack,yml):shutil.copy(file,ROOT/file.name)
            shutil.copy(h,ROOT/'src'/'Hop.java')
            (ROOT/'release.txt').write_text(manifest,encoding='ascii')
        if a.install:
            if not a.server_root:raise SystemExit('--install requires --server-root')
            cache=runtime/'petcraft-updates';cache.mkdir(exist_ok=True)
            for file in (jar,pack):
                dest=cache/hashfile(file);tmp=dest.with_suffix('.tmp');shutil.copy(file,tmp);os.replace(tmp,dest)
            current=cache/'current';tmp=cache/'current.tmp';tmp.write_text(manifest,encoding='ascii');os.replace(tmp,current)
            print('Local verified release cached. Start with your existing START.bat.')
        print(manifest.strip())
if __name__=='__main__':main()
