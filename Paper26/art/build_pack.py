"""Assemble the PetCraft resource pack: the legacy pack minus everything regenerated here,
plus freshly generated animals, wardrobe, icons, furniture and UI art.

python3 art/build_pack.py OUT.zip [--base Grove-26-402.zip]
"""
import argparse, json, shutil, sys, tempfile, zipfile, re
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

ROOT = Path(__file__).resolve().parent.parent
# Legacy assets superseded by generated ones (avatar parts and the old per-species wear models).
LEGACY = re.compile(r'assets/petcraft/(models/item|items|textures/item)/('
                    r'pal_.*|fur_.*|weave_.*|'
                    r'(shades|coat|rose|winter|mage|ranger|skipper|lens\d|suit\d|hive|icecoat|pixel\d|lotuscoat)_(rabbit|cat|fox|wolf|frog|pig|chicken).*|'
                    r'nightcap.*|cap\.json|halo.*|flower.*|royal.*|sprout.*|crystal.*|lotus\.json|woodcap.*|sundae.*|sailcap.*|antlers.*|astral.*|'
                    r'heartpin.*|bowpin.*|leafpin.*|starpin.*|oakpin.*|sporepin.*|compasspin.*|decks.*|berrycap.*|raft.*|cloudhat.*|sunhat.*|chef.*|'
                    r'peacock.*|rosebud.*|cometpin.*|firepin.*|keypin.*|fishpin.*|lumipin.*|lumicrown.*|lanternpin.*|briar.*|'
                    r'(orchid|bee|frost|glide\d|phoenix|petal|kite|ray|moth)_(left|right).*|left\.json|right\.json'
                    r')$')

def main():
    ap = argparse.ArgumentParser(); ap.add_argument('out'); ap.add_argument('--base', default=str(ROOT / 'Grove-26-402.zip'))
    ap.add_argument('--skip-avatars', action='store_true')
    a = ap.parse_args()
    from art import build_avatars, furniture, ui, starfall_art
    with tempfile.TemporaryDirectory() as td:
        stage = Path(td)
        kept = dropped = 0
        with zipfile.ZipFile(a.base) as z:
            for n in z.namelist():
                if n.endswith('/'): continue
                if LEGACY.match(n): dropped += 1; continue
                p = stage / n; p.parent.mkdir(parents=True, exist_ok=True); p.write_bytes(z.read(n)); kept += 1
        if not a.skip_avatars: build_avatars.build(stage)
        furniture.build(stage)
        ui.build(stage)
        starfall_art.build(stage)
        # Standalone wearable icons are flat-lit only in menus; the worn meshes
        # and actual furniture retain normal world lighting.
        for path in (stage / 'assets/petcraft/models/item').glob('icon_*.json'):
            icon = json.loads(path.read_text())
            if 'elements' not in icon: continue
            icon['ambientocclusion'] = False
            icon['gui_light'] = 'front'
            for element in icon['elements']: element['shade'] = False
            path.write_text(json.dumps(icon,separators=(',',':')))
        meta = json.loads((stage / 'pack.mcmeta').read_text())
        meta['pack']['description'] = 'PetCraft • handmade animals, wardrobe & homes'
        (stage / 'pack.mcmeta').write_text(json.dumps(meta))
        out = Path(a.out); out.parent.mkdir(parents=True, exist_ok=True)
        files = sorted(p for p in stage.rglob('*') if p.is_file())
        with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
            for p in files:
                zi = zipfile.ZipInfo(p.relative_to(stage).as_posix(), date_time=(2026, 1, 1, 0, 0, 0))
                zi.compress_type = zipfile.ZIP_DEFLATED
                z.writestr(zi, p.read_bytes())
        print(f'pack: kept {kept} legacy files, dropped {dropped}, total {len(files)} -> {out} ({out.stat().st_size // 1024} KB)')

if __name__ == '__main__': main()

