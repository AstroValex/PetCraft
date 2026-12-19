"""Generate every animal, colour, pose and fitted wardrobe piece into a pack folder."""
import sys, json, hashlib
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from art.core import *
from art import species as S, cosmetics as K

FLAP = {'stepL', 'runL', 'jump'}
def build(out: Path, only=None, kinds=S.SPECIES):
    report = {}
    for kind in kinds:
        # bodies
        for c in range(S.colors(kind)):
            ms = []
            for pose in S.POSES:
                m = Model(f'pal_{kind}_{c}_{pose}'); m.add([turn180(b) for b in S.build(kind, c, pose).boxes]); ms.append(m)
            export(ms, f'pal_{kind}_{c}', out)
        rigs = {pose: S.build(kind, 0, pose) for pose in S.POSES}
        slot_cases = {k: [] for k in range(5)}
        for cid, (name, slot, fn) in sorted(K.CATALOG.items()):
            if only and cid not in only: continue
            variants = {}   # key -> (model name, boxes)
            pose_map = {}
            for pose in S.POSES:
                fit = K.Fit(rigs[pose], kind)
                fl = slot == 3 and pose in FLAP
                key = (tuple(round(v, 3) for v in (fit.hy, fit.body_hi[1], fit.eye_y)), fl)
                if key not in variants:
                    variants[key] = (f'wear_{cid}_{kind}_{len(variants)}', fn(fit, fl))
                pose_map[pose] = variants[key][0]
            ms = []
            for mname, boxes in variants.values():
                m = Model(mname); m.add([turn180(b) for b in boxes]); ms.append(m)
            export(ms, f'wear_{cid}_{kind}', out)
            names = sorted(set(pose_map.values()))
            if len(names) == 1: sel = m_ref(names[0])
            else:
                default = pose_map['stand']
                sel = select(1, [([p for p in S.POSES if pose_map[p] == n], m_ref(n)) for n in names if n != default], m_ref(default))
            slot_cases[slot].append((str(cid), sel))
        if kind == 'cat':
            icons(out, rigs['stand'], only)
            trail_icons(out, only)
        body = select(0, [(str(c), select(1, [(p, m_ref(f'pal_{kind}_{c}_{p}')) for p in S.POSES], m_ref(f'pal_{kind}_{c}_stand'))) for c in range(S.colors(kind))])
        parts = [body] + [select(2 + k, slot_cases[k]) for k in range(5) if slot_cases[k]]
        write_item(out, f'pal_{kind}', composite(parts))
    return report

def _scaled(b, k, c, target):
    f = lambda p: tuple(target[i] + (p[i] - c[i]) * k for i in range(3))
    rot = (b.rot[0], b.rot[1], f(b.rot[2])) if b.rot else None
    return Box(b.name, f(b.frm), f(b.to), b.paint, rot, b.skip, b.shade, b.light, b.tint, b.uvrot, b.logical)

def icons(out, rig, only=None):
    """Stand-alone, centred copies of every piece for menus and the shop wall."""
    for cid, (name, slot, fn) in sorted(K.CATALOG.items()):
        if only and cid not in only: continue
        boxes = fn(K.Fit(rig, 'cat'), False)
        lo = [min(min(b.frm[i], b.to[i]) for b in boxes) for i in range(3)]
        hi = [max(max(b.frm[i], b.to[i]) for b in boxes) for i in range(3)]
        span = max(hi[i] - lo[i] for i in range(3))
        k = min(1.6, 13.0 / max(span, .1))
        c = [(lo[i] + hi[i]) / 2 for i in range(3)]
        m = Model(f'icon_{cid}'); m.add([_scaled(b, k, c, (8, 8, 8)) for b in boxes])
        m.display = {'gui': {'rotation': [15, -20, 0] if slot == 3 else [20, 200, 0], 'scale': [1, 1, 1]}, 'fixed': {'rotation': [0, 180, 0], 'scale': [1, 1, 1]},
                     'ground': {'scale': [.5, .5, .5]}, 'thirdperson_righthand': {'scale': [.4, .4, .4]}, 'firstperson_righthand': {'scale': [.4, .4, .4]}}
        export([m], f'icon_{cid}', out)
        write_item(out, f'icon_{cid}', m_ref(f'icon_{cid}'))

# A distinct icon for each particle-only cosmetic. These are menu art, not worn meshes.
def trail_icons(out, only=None):
    art = {
        11: ('#ff77ba', K.spr_flower('#ff9ac7', '#ffe4ad', n=5)),
        12: ('#59dfff', K.spr_flame('#55dbff', '#d3faff')),
        15: ('#9cdf68', sprite(K.spr_leaf)),
        18: ('#c495ff', K.spr_star('#c495ff', n=4)),
        44: ('#ffbb49', K.spr_circle('#ffbb49', '#ff911f')),
        45: ('#3bc7ff', K.spr_circle('#7deaff', '#3bc7ff')),
        46: ('#d1b4ff', K.spr_moon('#e1cdff')),
        47: ('#47ffb3', K.spr_star('#47ffb3', n=4)),
        55: ('#ff78c8', sprite(lambda d,w,h,f: (
            d.ellipse((w*.12,h*.62,w*.50,h*.92), fill=K.RGBA('#ff78c8')),
            d.rectangle((w*.40,h*.12,w*.50,h*.77), fill=K.RGBA('#ff91d2')),
            d.polygon([(w*.48,h*.12),(w*.85,h*.30),(w*.85,h*.53),(w*.48,h*.33)], fill=K.RGBA('#ffd5ec'))
        ))),
        56: ('#8cefff', K.spr_circle('#8cefff', '#ffffff', hl=False)),
        58: ('#a05aff', K.spr_star('#a05aff', n=4)),
        59: ('#ffb426', K.spr_star('#ffb426', n=4)),
    }
    assert set(art) == set(K.TRAILS)
    for cid, (color, motif) in art.items():
        if only and cid not in only: continue
        name = f'icon_{cid}'
        m = Model(name)
        for k, (x,y,size,painter) in enumerate((
            (8.9, 7.7, 7.0, motif),
            (3.9, 4.6, 3.2, K.spr_star(color, n=4)),
            (11.9, 2.3, 2.2, K.spr_star(shade(color,.5), n=4)),
        )):
            m.add(box(f'spark_{k}', (x,y,8), (size,size,.2),
                      {'north':painter,'south':painter}, shade=False, light=12))
        m.display = {'gui': {'rotation': [0,180,0], 'scale':[1,1,1]},
                     'fixed': {'rotation':[0,180,0], 'scale':[1,1,1]}}
        export([m], name, out)
        write_item(out, name, m_ref(name))

if __name__ == '__main__':
    only = set(int(x) for x in sys.argv[2].split(',')) if len(sys.argv) > 2 and sys.argv[2] else None
    build(Path(sys.argv[1]), only)
    print('avatars built')

