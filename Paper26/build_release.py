"""Build and verify a PetCraft release against the real Paper 26.3 runtime.

  python3 build_release.py --download-paper --publish-files        # CI
  python3 build_release.py --server-root ../Local-26.3 --publish-files  # local

Steps: generate the resource pack (art/), stamp its SHA-1 into Hop.java, compile every
source in sources.txt, run the scenario tests, and only then replace PetCraft.jar,
Grove-26-402.zip, plugin.yml and release.txt.
"""
import argparse, hashlib, json, os, re, shutil, subprocess, sys, tempfile, urllib.request, zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
VERSION = '5.10.0'
COUNTER = 600
PACK = 'Grove-26-402.zip'

def hashfile(path, alg='sha256'): return hashlib.new(alg, Path(path).read_bytes()).hexdigest()
def checked(args, **kw): subprocess.run([str(x) for x in args], check=True, **kw)

def stamp_pack_hash(source, pack):
    # The updater checks SHA-256, but Bukkit's resource pack protocol requires SHA-1.
    digest = hashfile(pack, 'sha1')
    stamped, count = re.subn(r'(static final String PACK\s*=\s*")[^"]*(")', lambda m: m[1]+digest+m[2], source)
    if count != 1 or not re.search(r'static final String PACK\s*=\s*"'+digest+r'"', stamped):
        raise RuntimeError('Exactly one resource pack SHA-1 constant must be stamped')
    return stamped, digest

def main():
    p = argparse.ArgumentParser()
    p.add_argument('--server-root', type=Path); p.add_argument('--download-paper', action='store_true')
    p.add_argument('--publish-files', action='store_true'); p.add_argument('--skip-pack', action='store_true')
    a = p.parse_args()
    javac = shutil.which('javac'); java = shutil.which('java')
    if not javac or not java: raise SystemExit('Java 25 JDK with javac is required.')
    with tempfile.TemporaryDirectory(prefix='petcraft-') as td:
        stage = Path(td)
        # 1. resource pack
        pack = stage / PACK
        if a.skip_pack: shutil.copy(ROOT / PACK, pack)
        else: checked([sys.executable, ROOT / 'art' / 'build_pack.py', pack, '--base', ROOT / PACK])
        # 2. sources with the pack hash stamped in
        src = stage / 'src'; shutil.copytree(ROOT / 'src', src)
        shutil.copy(ROOT / 'sources.txt', stage / 'sources.txt')
        h = src / 'Hop.java'
        regression, expected = stamp_pack_hash('static final String PACK="'+('a'*64)+'";', pack)
        assert regression == 'static final String PACK="'+expected+'";'
        source, pack_sha1 = stamp_pack_hash(h.read_text(encoding='utf-8'), pack)
        h.write_text(source, encoding='utf-8')
        assert len(pack_sha1)==40 and hashfile(pack, 'sha1')==pack_sha1
        print('Minecraft resource pack SHA-1:', pack_sha1)
        yml = stage / 'plugin.yml'
        yml.write_text(re.sub(r'(?m)^version: .*$', 'version: ' + VERSION, (ROOT / 'plugin.yml').read_text()), encoding='utf-8')
        # 3. Paper runtime
        if a.download_paper:
            req = urllib.request.Request('https://fill.papermc.io/v3/projects/paper/versions/26.3/builds/277', headers={'User-Agent': 'PetCraft build (https://github.com/AstroValex/PetCraft)'})
            with urllib.request.urlopen(req, timeout=60) as res: meta = json.load(res)
            download = meta['downloads']['server:default']; paper = stage / 'paper.jar'
            req = urllib.request.Request(download['url'], headers={'User-Agent': 'PetCraft build (https://github.com/AstroValex/PetCraft)'})
            with urllib.request.urlopen(req, timeout=180) as res, paper.open('wb') as out: shutil.copyfileobj(res, out)
            if download.get('checksums', {}).get('sha256'): assert hashfile(paper) == download['checksums']['sha256']
            runtime = stage / 'runtime'; runtime.mkdir()
            checked([java, '-Dpaperclip.patchonly=true', '-jar', paper], cwd=runtime)
        elif a.server_root:
            folder = a.server_root.resolve()
            runtime = folder / 'Local-26.3' if (folder / 'Local-26.3').is_dir() else folder
            if not (runtime / 'libraries').is_dir(): raise SystemExit('Use the folder where Paper already ran (Local-26.3).')
        else: raise SystemExit('Choose --download-paper or --server-root.')
        libs = list((runtime / 'libraries').rglob('*.jar')) + list((runtime / 'versions').rglob('*.jar')) + list((runtime / 'cache').rglob('*.jar'))
        if not libs: raise SystemExit('Paper runtime libraries were not found.')
        # 4. compile (keep courses.bin from the verified plugin)
        classes = stage / 'classes'; classes.mkdir()
        with zipfile.ZipFile(ROOT / 'PetCraft.jar') as z:
            z.extract('hop/courses.bin', classes)
        cp = os.pathsep.join(map(str, libs + [classes]))
        checked([javac, '-encoding', 'UTF-8', '-nowarn', '-cp', cp, '-d', classes, '@sources.txt'], cwd=stage)
        shutil.copy(yml, classes / 'plugin.yml')
        with zipfile.ZipFile(pack) as z:
            (classes / 'petcraft-icon.png').write_bytes(z.read('pack.png'))
        jar = stage / 'PetCraft.jar'
        with zipfile.ZipFile(jar, 'w', zipfile.ZIP_DEFLATED, compresslevel=7) as z:
            for path in sorted(classes.rglob('*')):
                if path.is_file():
                    zi = zipfile.ZipInfo(path.relative_to(classes).as_posix(), date_time=(2026, 1, 1, 0, 0, 0)); zi.compress_type = zipfile.ZIP_DEFLATED
                    z.writestr(zi, path.read_bytes())
        with zipfile.ZipFile(jar) as z:
            assert z.testzip() is None and 'hop/Hop.class' in z.namelist() and 'hop/Wheel.class' in z.namelist()
            assert ('version: ' + VERSION).encode() in z.read('plugin.yml')
            if pack_sha1.encode('ascii') not in z.read('hop/Hop.class'):
                raise RuntimeError('Compiled plugin does not contain the SHA-1 of the generated resource pack')
            assert hashfile(pack,'sha1') == pack_sha1
        # 5. tests run against the staged sources and pack
        # the staged pack already sits at stage/PACK for the tests
        (stage / 'art').mkdir(exist_ok=True)
        shutil.copy(ROOT / 'art' / 'furniture.py', stage / 'art' / 'furniture.py')
        for test in ('test_avatars.py', 'test_picker.py', 'test_rounds.py', 'test_room.py', 'test_giants.py', 'test_living.py', 'test_brawl.py', 'test_cozy.py', 'test_air.py'):
            shutil.copy(ROOT / test, stage / test)
            checked([sys.executable, stage / test], cwd=stage)
        manifest = f'{COUNTER} {VERSION} {hashfile(jar)} {hashfile(pack)}\n'
        if a.publish_files:
            for file in (jar, pack, yml): shutil.copy(file, ROOT / file.name)
            shutil.copy(h, ROOT / 'src' / 'Hop.java')
            (ROOT / 'release.txt').write_text(manifest, encoding='ascii')
        print(manifest.strip())

if __name__ == '__main__': main()







