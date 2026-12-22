"""The seven PetCraft animals: chibi proportions, painted fur, expressive faces, poses.

Model space: feet on y=8, centred on x=z=8, facing north (-z).
"""
from __future__ import annotations
from .core import *

POSES = ('stand', 'stepL', 'stepR', 'runL', 'runR', 'jump', 'sit', 'idle', 'blink', 'sleep')
BLINK = False   # set while building the blink frame; painters capture it when created
X0, Z0, FOOT = 8.0, 8.0, 8.0

# --------------------------------------------------------------------- palettes
PALETTES = {
    'rabbit': [  # Brown, White, Black, Gold, Soft gray
        dict(fur='#a8744a', belly='#f1e2c8', inner='#f2a7a7', dark='#6b4529', eye='#2a1c16', nose='#e7848f', spots=None),
        dict(fur='#f4efe6', belly='#ffffff', inner='#f6b3bc', dark='#c9bfb2', eye='#cf4a62', nose='#f08a9b', spots=None),
        dict(fur='#3a3437', belly='#6b6266', inner='#e898a4', dark='#1f1b1d', eye='#e3b04b', nose='#d77b8b', spots=None),
        dict(fur='#e4b05c', belly='#fbecc8', inner='#f6a59d', dark='#b07b2e', eye='#3b2414', nose='#e98f8a', spots=None),
        dict(fur='#b2ada8', belly='#f0eae4', inner='#efa9b4', dark='#645d59', eye='#282422', nose='#e094a1', spots=None),
    ],
    'cat': [  # Tabby, Red, Siamese, Calico, White, All black
        dict(fur='#9a8a72', belly='#ece2cf', inner='#e7a3a3', dark='#4d4134', eye='#7fbf3d', nose='#d9898e', stripes='#5b4d3c'),
        dict(fur='#e98c3f', belly='#fbe4c4', inner='#f1a7a1', dark='#a9561f', eye='#4fae5f', nose='#e48b87', stripes='#c26324'),
        dict(fur='#efe1c9', belly='#faf3e7', inner='#d99b9b', dark='#5b4436', eye='#4fa9e4', nose='#7a5a4f', points='#5b4436'),
        dict(fur='#f6efe4', belly='#ffffff', inner='#efa3a6', dark='#3b3230', eye='#d8a43a', nose='#e8939a', patches=('#e08a3c', '#3b3230')),
        dict(fur='#f7f5f1', belly='#ffffff', inner='#f2b0b8', dark='#cfc8c0', eye='#4f9fe0', nose='#f094a3'),
        dict(fur='#2c2a33', belly='#3a3742', inner='#c97f8e', dark='#17161b', eye='#f2c94a', nose='#3d2f38'),
    ],
    'fox': [  # Red, Snow
        dict(fur='#e3762f', belly='#fbf1e2', inner='#3a2a24', dark='#2d2220', eye='#2e1e14', nose='#241a17', tip='#fdf8f0', sock='#3b2b26'),
        dict(fur='#eef1f4', belly='#ffffff', inner='#9aa3ad', dark='#7e8792', eye='#3a6fa8', nose='#3a3f47', tip='#ffffff', sock='#aab2bb'),
    ],
    'wolf': [  # Pale, Snowy, Black, Rusty, Ashen
        dict(fur='#d9d3c7', belly='#f4f0e8', inner='#8f877c', dark='#8c8478', eye='#5b4a2f', nose='#2b2626', ruff='#ece7dd'),
        dict(fur='#f5f6f7', belly='#ffffff', inner='#b9bec4', dark='#b4bac1', eye='#4b88c7', nose='#3b3d42', ruff='#ffffff'),
        dict(fur='#2f2d33', belly='#56535b', inner='#1c1b1f', dark='#18171b', eye='#e9b23b', nose='#121114', ruff='#45424a'),
        dict(fur='#b8643a', belly='#efd6bd', inner='#6f3c23', dark='#6c3a22', eye='#3a2716', nose='#2a1d17', ruff='#d9a37f'),
        dict(fur='#7f8085', belly='#c9cacd', inner='#4f5055', dark='#4c4d52', eye='#c9a13a', nose='#26262a', ruff='#a9aaae'),
    ],
    'frog': [  # Temperate, Warm, Cold
        dict(fur='#d98b45', belly='#f4dba6', dark='#9c5a2b', eye='#1c1512', spots='#b5662e', iris='#f3d36b'),
        dict(fur='#efe7d6', belly='#fffaf0', dark='#b9ab92', eye='#1c1512', spots='#d8c9ae', iris='#f6c58b'),
        dict(fur='#79b35a', belly='#e2efc0', dark='#4c7a37', eye='#1c1512', spots='#5d9145', iris='#e9e07a'),
    ],
    'pig': [  # Pink, Spotted, Berkshire, Ginger, Cream
        dict(fur='#f6b2b8', belly='#fbd0d3', dark='#d98591', nose='#ef9aa6', inner='#e98a98'),
        dict(fur='#f7c3c4', belly='#fde0de', dark='#d98591', nose='#ef9aa6', inner='#e98a98', spots='#8a5a4a'),
        dict(fur='#4a3f45', belly='#6a5c63', dark='#2c2529', nose='#f0a7b2', inner='#e98a98', socks='#f3c2c8'),
        dict(fur='#e7a46c', belly='#f6d1ad', dark='#b56f3b', nose='#f2b59b', inner='#e08a7a'),
        dict(fur='#f8eee2', belly='#ffffff', dark='#d8c7b4', nose='#f3b0b9', inner='#efa3ad'),
    ],
    'chicken': [  # White, Brown, Black, Buff, Speckled
        dict(fur='#fbf8f2', belly='#ffffff', dark='#d9d2c6'),
        dict(fur='#b8743f', belly='#d9a06a', dark='#7f4a24'),
        dict(fur='#34323b', belly='#4a4753', dark='#1d1c22'),
        dict(fur='#efc276', belly='#f8dca6', dark='#c8913f'),
        dict(fur='#f4f1ea', belly='#ffffff', dark='#bdb6aa', spots='#3a3532'),
    ],
}
PIG = dict(eye='#2a1e22')
HEN = dict(eye='#231c1a', nose='#f2a33a', comb='#e2403f')

# --------------------------------------------------------------------- face painting
def face_paint(pal, *, eyes=True, nose=True, mouth=True, blush=True, eye_y=.42, eye_gap=.27, eye_w=2, eye_h=3,
               muzzle=None, nose_y=.66, mask=None, brow=None, base=None, smile_y=None):
    closed = BLINK
    base = base or fur(pal['fur'], top=.06, bottom=-.10, streak=False)
    def p(f: Face):
        base(f)
        W, H = f.w, f.h; cx = (W - 1) / 2
        if mask: mask(f)
        if muzzle:
            mw, mh, my = muzzle
            x0 = round(cx - mw / 2 + .5); y0 = round(H * my)
            for y in range(y0, min(H, y0 + mh)):
                for x in range(x0, x0 + mw):
                    corner = (y == y0 and (x == x0 or x == x0 + mw - 1))
                    if not corner: f.set(x, y, jitter(pal.get('belly', '#ffffff'), f.rnd, .02))
        if eyes:
            ey = round(H * eye_y)
            for s in (-1, 1):
                ex = round(cx + s * W * eye_gap - (eye_w - 1) / 2)
                if closed:   # a soft closed-eye curve: ‿
                    for x in range(eye_w): f.set(ex + x, ey + eye_h - 1, pal['eye'])
                    f.set(ex - 1 if s < 0 else ex + eye_w, ey + eye_h - 2, shade(pal['eye'], .25))
                else:
                    for y in range(eye_h):
                        for x in range(eye_w):
                            f.set(ex + x, ey + y, pal['eye'])
                    f.set(ex, ey, (255, 255, 255))                        # main catch-light, same side on both eyes
                    if eye_h >= 3: f.set(ex + eye_w - 1, ey + eye_h - 1, mix(pal['eye'], '#ffffff', .35))
                if blush:
                    bx = ex + (-1 if s < 0 else eye_w); by = ey + eye_h
                    f.set(bx, by, mix(pal.get('fur', '#ffffff'), '#ff7f9c', .55))
        if nose:
            ny = round(H * nose_y)
            nx = round(cx)
            f.set(nx - 1 if W % 2 == 0 else nx, ny, pal['nose']); f.set(nx, ny, pal['nose'])
            if W % 2 == 1: f.set(nx - 1, ny, pal['nose']); f.set(nx + 1, ny, pal['nose'])
            if mouth: smile(f, nx - (1 if W % 2 == 0 else 0), ny + 1, shade(pal.get('dark', '#333333'), -.25))
        if smile_y is not None:
            smile(f, round(cx), round(H * smile_y), shade(pal.get('dark', '#333333'), -.25))
    return p

def smile(f, x, y, c):
    """A small happy 'w' mouth centred between x and x+1, starting on row y."""
    for dx, dy in ((-1, 0), (0, 1), (1, 1), (2, 0)):
        f.set(x + dx, y + dy, c)

def stripes(c, period=4, width=1, vertical=False):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                a = (y if vertical else x) + (f.rnd.random() < .2)
                if a % period < width and f.dir != 'down': f.set(x, y, jitter(c, f.rnd, .04))
    return p
def patches(cols, n=3):
    def p(f: Face):
        for i in range(n):
            if f.dir == 'down': return
            c = cols[i % len(cols)]
            cx, cy = f.rnd.randrange(max(1, f.w)), f.rnd.randrange(max(1, f.h))
            r = f.rnd.uniform(1.5, 3.2)
            for y in range(f.h):
                for x in range(f.w):
                    if (x - cx) ** 2 + (y - cy) ** 2 * 1.2 < r * r: f.set(x, y, jitter(c, f.rnd, .03))
    return p
def speckle(c, chance=.16):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                if f.rnd.random() < chance and f.dir != 'down': f.set(x, y, jitter(c, f.rnd, .05))
    return p
def tipped(c, frac=.3, side='bottom'):
    def p(f: Face):
        if f.dir in ('up', 'down'):
            if (side == 'top' and f.dir == 'up') or (side == 'bottom' and f.dir == 'down') : f.fill(c)
            return
        n = max(1, round(f.h * frac))
        rows = range(f.h - n, f.h) if side == 'bottom' else range(0, n)
        for y in rows:
            for x in range(f.w): f.set(x, y, jitter(c, f.rnd, .03))
    return p
def endcap(c, face='north'):
    """Paint only one end of a box (e.g. a tail tip pointing south)."""
    def p(f: Face):
        if f.dir == face: f.fill(c)
    return p

def tri_ear(name, x, top_y, z, size, depth, outer, inner=None, tip=None, tilt=0):
    """A 45-degree rotated cube half sunk into the head: reads as a pointed ear."""
    def paint_front(f):
        outer(f)
        if inner:
            c = (f.w - 1) / 2
            for y in range(f.h):
                for x in range(f.w):
                    if abs(x - c) + abs(y - c) < f.w * .28 and (x + y) < f.w * 1.0: f.set(x, y, jitter(inner, f.rnd, .03))
        if tip:
            for y in range(f.h):
                for x in range(f.w):
                    if x + y < f.w * .45: f.set(x, y, jitter(tip, f.rnd, .03))
    def paint_side(f):
        outer(f)
        if tip:
            for y in range(f.h):
                for x in range(f.w):
                    if f.dir in ('east', 'west', 'up', 'south') and (x + y < f.w * .45 if f.dir != 'up' else False): f.set(x, y, jitter(tip, f.rnd, .03))
    b = box(name, (x, top_y - size / 2, z), (size, size, depth), {'*': paint_side, 'north': paint_front}, rot=('z', 45 + tilt, (x, top_y, z)))
    return b

# --------------------------------------------------------------------- species
class Rig:
    """Built animal: boxes plus anchor frames used by cosmetics."""
    def __init__(self, kind, boxes, anchors):
        self.kind, self.boxes, self.a = kind, boxes, anchors

def _leg(name, x, z, w, d, h, paint, pose_angle, top_y, foot=None):
    if top_y - h < FOOT: h = max(.4, top_y - FOOT)
    b = box(name, (x, top_y - h, z), (w, h, d), paint)
    if pose_angle:
        b.rot = ('x', pose_angle, (x, top_y, z))
    out = [b]
    if foot:
        fb = box(name + '_foot', (x, top_y - h, z - (foot[1] - d) / 2), (w + .2, foot[0], foot[1]), foot[2])
        if pose_angle: fb.rot = ('x', pose_angle, (x, top_y, z))
        out.append(fb)
    return out

def leg_angles(pose, run=False):
    a = {'stand': (0, 0, 0, 0), 'stepL': (22, -22, -22, 22), 'stepR': (-22, 22, 22, -22),
         'runL': (40, -40, -38, 38), 'runR': (-40, 40, 38, -38), 'jump': (-35, -35, 45, 45), 'sit': (0, 0, 0, 0)}[pose]
    return dict(fl=a[0], fr=a[1], bl=a[2], br=a[3])  # positive = swing foot forward (north)

HEAD_PARTS = ('head', 'snout', 'beak', 'wattle', 'comb', 'ear_l', 'ear_r', 'eye_l', 'eye_r')
def build(kind, color, pose='stand') -> Rig:
    global BLINK
    fn = {'rabbit': rabbit, 'cat': cat, 'fox': fox, 'wolf': wolf, 'frog': frog, 'pig': pig, 'chicken': chicken}[kind]
    BLINK = pose in ('blink','sleep')
    try: rig = fn(color, 'stand' if pose in ('idle', 'blink') else 'sit' if pose=='sleep' else pose)
    finally: BLINK = False
    if pose == 'idle': _idle(rig)
    if pose == 'sleep': _idle(rig, -.35)
    return rig

def _idle(rig, dy=-.45):
    """Breathing frame: the head dips a touch and the tail lifts. Alternated with 'stand' by the plugin."""
    def sh(pt): return (pt[0], pt[1] + dy, pt[2])
    for b in rig.boxes:
        if b.name in HEAD_PARTS or b.name.startswith('ear_') or b.name.startswith('eye_'):
            b.frm, b.to = sh(b.frm), sh(b.to)
            if b.rot: b.rot = (b.rot[0], b.rot[1] + (-8 if b.name.startswith('ear_') and b.rot[0] == 'x' else 0), sh(b.rot[2]))
        elif b.name in ('tail', 'tail_tip') and b.rot and b.rot[0] == 'x':
            b.rot = ('x', b.rot[1] + (12 if b.rot[1] >= 0 else -12), b.rot[2])
    a = rig.a
    for k in ('head', 'snout'):
        if k in a: a[k] = (sh(a[k][0]), sh(a[k][1]))
    for k in ('head_top', 'face', 'neck'): a[k] = sh(a[k])
    if 'ears' in a: a['ears'] = [(sh(e[0]), sh(e[1])) for e in a['ears']]

def _anchors(head, body, extra=None):
    hx0, hy0, hz0 = head.frm; hx1, hy1, hz1 = head.to
    bx0, by0, bz0 = body.frm; bx1, by1, bz1 = body.to
    a = dict(head=(head.frm, head.to), body=(body.frm, body.to),
             head_top=((hx0 + hx1) / 2, hy1, (hz0 + hz1) / 2), head_w=hx1 - hx0, head_h=hy1 - hy0, head_d=hz1 - hz0,
             face=((hx0 + hx1) / 2, hy0, hz0), body_w=bx1 - bx0,
             back=((bx0 + bx1) / 2, by1, bz0 + (bz1 - bz0) * .38), chest=((bx0 + bx1) / 2, by0 + (by1 - by0) * .55, bz0),
             neck=((hx0 + hx1) / 2, hy0, hz0 + (hz1 - hz0) * .5), tail=((bx0 + bx1) / 2, by0 + (by1 - by0) * .6, bz1))
    if extra: a.update(extra)
    return a

def _sit_drop(pose, amount):
    return -amount if pose == 'sit' else (.6 if pose == 'jump' else 0)

# ------------------------------------------------------------ rabbit
def rabbit(ci, pose):
    p = PALETTES['rabbit'][ci]
    # Smooth plush fur, without random dark spots or strand marks.
    def soft(c, belly=None):
        return fur(c, belly=belly, noise=.009, top=.07, bottom=-.10, edge=-.035, streak=False)
    furp = soft(p['fur'], p['belly'])
    drop = _sit_drop(pose, 1.2)
    by = FOOT + 2.2 + drop
    body = box('body', (X0, by, Z0 + .8), (6.2, 5.0, 6.6), {'*': furp, 'north': layered(furp, tipped(p['belly'], .55))})
    head = box('head', (X0, by + 3.4, Z0 - 2.2), (7.0, 6.0, 5.6), {'*': furp,
               'north': face_paint(p, eye_y=.40, eye_gap=.25, muzzle=(6, 3, .58), nose_y=.62, base=furp)})
    ears = []
    ang = {'jump': -18, 'runL': -14, 'runR': -14}.get(pose, -6)
    for s in (-1, 1):
        ex = X0 + s * 1.7
        e = box(f'ear_{"l" if s < 0 else "r"}', (ex, head.to[1] - .6, Z0 - 1.6), (1.8, 6.4, 1.1),
                {'*': soft(p['fur']), 'north': layered(soft(p['fur']), inner_ear(p['inner'])), 'up': soft(p['fur'])},
                rot=('x', ang, (ex, head.to[1] - .6, Z0 - 1.6)))
        ears.append(e)
    tail = box('tail', (X0, by + 2.6, body.to[2] - .4), (2.8, 2.8, 2.4), soft(p['belly']))
    a = leg_angles(pose)
    hop = pose in ('jump',)
    legs = []
    for s, k in ((-1, 'fl'), (1, 'fr')):
        legs += _leg('leg_' + k, X0 + s * 1.7, Z0 - 1.7, 1.5, 1.5, 2.2 + drop * .3 + (.2 if hop else 0), soft(p['fur'], p['belly']), a[k] * .8, by + .1)
    for s, k in ((-1, 'bl'), (1, 'br')):
        legs += _leg('leg_' + k, X0 + s * 2.2, Z0 + 2.6, 1.9, 2.0, 2.2 + drop * .3, soft(p['fur']), a[k] * .7, by + .6,
                     foot=(1.0, 3.6, soft(p['belly'])))
    bs = [body, head, *ears, tail, *legs]
    return Rig('rabbit', bs, _anchors(head, body, dict(ears=[(e.frm, e.to) for e in ears], hat_lift=0, tall_ears=True)))

def inner_ear(c):
    def p(f):
        for y in range(1, f.h - 1):
            for x in range(1, f.w - 1): f.set(x, y, jitter(c, f.rnd, .03))
    return p

# ------------------------------------------------------------ cat
def cat(ci, pose):
    p = PALETTES['cat'][ci]
    extra = []
    if p.get('stripes'): extra.append(tabby(p['stripes']))
    if p.get('patches'): extra.append(patches(p['patches'], 3))
    furp = layered(fur(p['fur'], belly=p['belly']), *extra)
    point = p.get('points')
    drop = _sit_drop(pose, 1.3)
    by = FOOT + 2.6 + drop
    body = box('body', (X0, by, Z0 + 1.0), (5.4, 4.4, 7.6), {'*': furp, 'north': layered(fur(p['fur'], belly=p['belly']), tipped(p['belly'], .5))})
    head_base = fur(p['fur'], top=.06, bottom=-.1, streak=False)
    if p.get('stripes'): head_base = layered(head_base, tabby_face(p['stripes']))
    if p.get('patches'): head_base = layered(head_base, patch_face(p['patches']))
    if point: head_base = layered(head_base, face_mask(point))
    head = box('head', (X0, by + 2.6, Z0 - 2.4), (7.4, 5.8, 5.6), {'*': layered(fur(p['fur'], streak=False), *extra[:1]),
               'north': face_paint(p, eye_y=.38, eye_gap=.24, eye_h=3, muzzle=(5, 2, .64), nose_y=.62, base=head_base)})
    ears = []
    ec = point or (p['patches'][1] if p.get('patches') else p['fur'])
    for s in (-1, 1):
        ears.append(tri_ear(f'ear_{"l" if s < 0 else "r"}', X0 + s * 2.2, head.to[1] - .1, Z0 - 2.9, 2.6, 1.0,
                            fur(ec, streak=False), inner=p['inner'], tilt=s * 8))
    tc = point or (p['patches'][0] if p.get('patches') else p['fur'])
    sway = {'stepL': 10, 'stepR': -10, 'runL': 6, 'runR': -6, 'jump': -20}.get(pose, 0)
    tail1 = box('tail', (X0, by + 3.4, body.to[2] - .2), (1.4, 5.2, 1.4), {'*': layered(fur(tc), *( [stripes(p['stripes'], 3, 1, vertical=True)] if p.get('stripes') else [])),
                'up': fur(p['dark'] if (p.get('stripes') or point) else tc)},
                rot=('x', 28 + sway, (X0, by + 3.4, body.to[2] - .2)))
    tail2 = None
    a = leg_angles(pose)
    legs = []
    sock = point or p['belly']
    for s, k in ((-1, 'fl'), (1, 'fr')):
        legs += _leg('leg_' + k, X0 + s * 1.6, Z0 - 1.8, 1.5, 1.5, 2.6 + (.0 if pose != 'sit' else .4), layered(fur(p['fur'], belly=p['belly']), tipped(sock, .3)), a[k], by + .1)
    for s, k in ((-1, 'bl'), (1, 'br')):
        legs += _leg('leg_' + k, X0 + s * 1.7, Z0 + 3.6, 1.6, 1.8, 2.6 + drop * .5, layered(fur(p['fur']), tipped(sock, .3)), a[k], by + .1)
    bs = [body, head, *ears, tail1, *legs]
    return Rig('cat', bs, _anchors(head, body, dict(ears=[(e.frm, e.to) for e in ears])))

def tabby(c):
    """Clean mackerel bands running across the body (vertical on the sides, across the back on top)."""
    def p(f: Face):
        if f.dir in ('down',): return
        if f.dir in ('east', 'west'):
            for x in range(1, f.w - 1, 4):
                for y in range(0, round(f.h * .72)):
                    xx = x + (1 if y > f.h * .4 else 0)
                    f.set(xx, y, jitter(c, f.rnd, .03))
        elif f.dir == 'up':
            for y in range(1, f.h - 1, 4):
                for x in range(f.w):
                    if abs(x - (f.w - 1) / 2) > f.w * .12 or y % 8 == 1: f.set(x, y, jitter(c, f.rnd, .03))
        elif f.dir == 'south':
            for x in range(f.w):
                if x % 4 == 1: 
                    for y in range(round(f.h * .4)): f.set(x, y, jitter(c, f.rnd, .03))
    return p
def tabby_face(c):
    def p(f: Face):
        cx = (f.w - 1) / 2
        # the classic forehead 'M'
        for dx, y in ((-2, 2), (-1, 1), (0, 2), (1, 1), (2, 2), (-2, 1), (2, 1)):
            f.set(round(cx + dx), y, jitter(c, f.rnd, .02))
        for s in (-1, 1):
            for y in (round(f.h * .55), round(f.h * .68)):
                f.set(round(cx + s * f.w * .46), y, c); f.set(round(cx + s * f.w * .40), y, c)
    return p
def patch_face(cols):
    def p(f: Face):
        for y in range(round(f.h * .5)):
            for x in range(round(f.w * .45)): f.set(x, y, jitter(cols[0], f.rnd, .03))
        for y in range(round(f.h * .35)):
            for x in range(round(f.w * .62), f.w): f.set(x, y, jitter(cols[1], f.rnd, .03))
    return p
def face_mask(c):
    def p(f: Face):
        if f.dir != 'north': return
        cx, cy = (f.w - 1) / 2, f.h * .74
        for y in range(f.h):
            for x in range(f.w):
                d = ((x - cx) / (f.w * .30)) ** 2 + ((y - cy) / (f.h * .34)) ** 2
                if d < 1: f.set(x, y, jitter(mix(f.get(x, y)[:3], c, .85 if d < .55 else .45), f.rnd, .02))
    return p

# ------------------------------------------------------------ fox
def fox(ci, pose):
    p = PALETTES['fox'][ci]
    furp = fur(p['fur'], belly=p['belly'])
    drop = _sit_drop(pose, 1.3)
    by = FOOT + 2.6 + drop
    body = box('body', (X0, by, Z0 + 1.0), (5.4, 4.4, 7.8), {'*': furp, 'north': layered(furp, tipped(p['belly'], .7)), 'down': fur(p['belly'])})
    head = box('head', (X0, by + 2.4, Z0 - 2.4), (7.4, 5.6, 5.4), {'*': furp,
               'north': face_paint(p, eye_y=.34, eye_gap=.25, muzzle=None, nose=False, base=layered(fur(p['fur'], streak=False), cheeks(p['belly'])))})
    snout = box('snout', (X0, head.frm[1] + .2, head.frm[2] - 1.2), (3.4, 2.2, 2.4),
                {'*': fur(p['belly'], streak=False), 'up': fur(p['fur'], streak=False), 'north': snout_paint(p)})
    ears = []
    for s in (-1, 1):
        ears.append(tri_ear(f'ear_{"l" if s < 0 else "r"}', X0 + s * 2.3, head.to[1] - .2, Z0 - 2.4, 3.2, 1.1,
                            fur(p['fur'], streak=False), inner=p['belly'], tip=p['dark'], tilt=s * 6))
    tail = box('tail', (X0, by + 1.4, body.to[2] + 3.0), (3.6, 3.4, 6.4),
               {'*': layered(fur(p['fur']), lambda f: None), 'south': fur(p['tip'], streak=False)},
               rot=('x', 28, (X0, by + 3.0, body.to[2])))
    tip = box('tail_tip', (X0, by + 1.4, body.to[2] + 6.6), (3.0, 3.0, 2.0), fur(p['tip'], streak=False),
              rot=('x', 28, (X0, by + 3.0, body.to[2])))
    a = leg_angles(pose); legs = []
    for s, k in ((-1, 'fl'), (1, 'fr')):
        legs += _leg('leg_' + k, X0 + s * 1.6, Z0 - 1.9, 1.4, 1.4, 2.6, layered(fur(p['fur']), tipped(p['sock'], .55)), a[k], by + .1)
    for s, k in ((-1, 'bl'), (1, 'br')):
        legs += _leg('leg_' + k, X0 + s * 1.7, Z0 + 3.6, 1.6, 1.8, 2.6 + drop * .5, layered(fur(p['fur']), tipped(p['sock'], .55)), a[k], by + .1)
    bs = [body, head, snout, *ears, tail, tip, *legs]
    return Rig('fox', bs, _anchors(head, body, dict(snout=(snout.frm, snout.to), ears=[(e.frm, e.to) for e in ears])))

def cheeks(c):
    def p(f: Face):
        if f.dir != 'north': return
        for y in range(round(f.h * .55), f.h):
            for x in range(f.w):
                if x < f.w * .3 or x >= f.w * .7: f.set(x, y, jitter(c, f.rnd, .02))
    return p
def snout_paint(p):
    def q(f: Face):
        fur(p['belly'], streak=False, noise=.02)(f)
        cx = (f.w - 1) / 2; nx = round(cx - .01)
        for x in range(f.w): f.set(x, 0, shade(p.get('fur', p['belly']), .05))
        # small triangular nose with a highlight
        for dx in (-1, 0, 1): f.set(nx + dx, 0, p['nose'])
        f.set(nx, 1, p['nose']); f.set(nx - 1, 0, shade(p['nose'], .35))
        if f.h >= 4: smile(f, nx - 1, 2, shade(p.get('dark', '#333'), -.25))
    return q

# ------------------------------------------------------------ wolf
def wolf(ci, pose):
    p = PALETTES['wolf'][ci]
    furp = fur(p['fur'], belly=p['belly'])
    drop = _sit_drop(pose, 1.3)
    by = FOOT + 2.9 + drop
    body = box('body', (X0, by, Z0 + 1.2), (6.0, 4.8, 8.2), {'*': layered(furp, saddle(p['dark'])), 'north': furp})
    ruff = box('ruff', (X0, by + .3, Z0 - 2.2), (6.6, 4.8, 2.6), {'*': fur(mix(p['fur'], p['ruff'], .5), belly=p['belly'], streak=True)})
    head = box('head', (X0, by + 3.0, Z0 - 2.6), (7.2, 5.6, 5.4), {'*': furp,
               'north': face_paint(p, eye_y=.38, eye_gap=.24, nose=False, base=layered(fur(p['fur'], streak=False), cheeks(p['belly'])))})
    snout = box('snout', (X0, head.frm[1] + .2, head.frm[2] - 1.3), (3.4, 2.4, 2.6),
                {'*': fur(p['belly'], streak=False), 'up': fur(p['fur'], streak=False), 'north': snout_paint(p)})
    ears = []
    for s in (-1, 1):
        ears.append(tri_ear(f'ear_{"l" if s < 0 else "r"}', X0 + s * 2.2, head.to[1] - .2, Z0 - 2.6, 3.0, 1.2,
                            fur(p['fur'], streak=False), inner=p['inner'], tip=p['dark'], tilt=s * 4))
    tail = box('tail', (X0, by + 1.2, body.to[2] + 2.6), (2.4, 2.4, 5.4), {'*': fur(p['fur']), 'south': fur(p['ruff'])},
               rot=('x', -30 if pose not in ('runL', 'runR') else -10, (X0, by + 3.4, body.to[2])))
    a = leg_angles(pose); legs = []
    for s, k in ((-1, 'fl'), (1, 'fr')):
        legs += _leg('leg_' + k, X0 + s * 1.8, Z0 - 1.6, 1.6, 1.6, 2.9, layered(fur(p['fur']), tipped(p['belly'], .3)), a[k], by + .1)
    for s, k in ((-1, 'bl'), (1, 'br')):
        legs += _leg('leg_' + k, X0 + s * 1.9, Z0 + 3.9, 1.7, 1.9, 2.9 + drop * .5, layered(fur(p['fur']), tipped(p['belly'], .3)), a[k], by + .1)
    bs = [body, ruff, head, snout, *ears, tail, *legs]
    return Rig('wolf', bs, _anchors(head, body, dict(snout=(snout.frm, snout.to), ears=[(e.frm, e.to) for e in ears], chest_z=ruff.frm[2])))

def saddle(c):
    def p(f: Face):
        if f.dir == 'up':
            for y in range(f.h):
                for x in range(f.w):
                    if abs(x - (f.w - 1) / 2) < f.w * .3 and y > f.h * .15: f.set(x, y, jitter(mix(f.get(x, y)[:3], c, .22), f.rnd, .03))
    return p

# ------------------------------------------------------------ frog
def frog(ci, pose):
    p = PALETTES['frog'][ci]
    skin = layered(fur(p['fur'], belly=p['belly'], streak=False, noise=.03), spots(p['spots']))
    drop = {'sit': -.6, 'jump': 1.0}.get(pose, 0)
    by = FOOT + 1.2 + drop
    body = box('body', (X0, by, Z0 + .8), (8.0, 4.0, 7.4), {'*': skin, 'down': fur(p['belly'], streak=False)})
    head = box('head', (X0, by + 1.2, Z0 - 2.4), (8.6, 4.4, 4.8), {'*': skin,
               'north': frog_face(p)})
    eyes = []
    for s in (-1, 1):
        eyes.append(box(f'eye_{"l" if s < 0 else "r"}', (X0 + s * 2.6, head.to[1] - .4, Z0 - 2.6), (2.8, 2.4, 2.8),
                        {'*': fur(p['fur'], streak=False), 'north': frog_eye(p), 'up': fur(shade(p['fur'], .05), streak=False)}))
    a = leg_angles(pose); legs = []
    for s, k in ((-1, 'fl'), (1, 'fr')):
        legs += _leg('leg_' + k, X0 + s * 3.0, Z0 - 1.2, 1.4, 1.4, 1.4 + drop * .3, fur(p['fur'], streak=False), a[k] * .6, by + .2,
                     foot=(.5, 2.2, fur(p['belly'], streak=False)))
    for s, k in ((-1, 'bl'), (1, 'br')):
        thigh = box('leg_' + k, (X0 + s * 4.1, by - .3, Z0 + 3.2), (2.0, 2.6, 3.6), skin)
        if a[k]: thigh.rot = ('x', a[k] * .6, (X0 + s * 4.1, by + 1.0, Z0 + 3.2))
        foot = box('leg_' + k + '_foot', (X0 + s * 4.3, FOOT + max(0, drop), Z0 + 1.6), (2.4, .6, 3.2), fur(p['belly'], streak=False))
        legs += [thigh, foot]
    bs = [body, head, *eyes, *legs]
    return Rig('frog', bs, _anchors(head, body, dict(ears=[(e.frm, e.to) for e in eyes], eye_bumps=True)))

def feather_tips(c):
    def p(f: Face):
        if f.dir in ('east', 'west'):
            for x in range(f.w):
                for y in range(f.h - 2, f.h):
                    if (x + y) % 3: f.set(x, y, jitter(c, f.rnd, .03))
    return p
def spots(c):
    def p(f: Face):
        if f.dir in ('down', 'north'): return
        for i in range(max(1, f.w * f.h // 22)):
            x, y = f.rnd.randrange(f.w), f.rnd.randrange(f.h)
            for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
                if f.rnd.random() < .85: f.set(x + dx, y + dy, jitter(c, f.rnd, .03))
    return p
def frog_face(p):
    def q(f: Face):
        fur(p['fur'], streak=False, noise=.03)(f)
        for y in range(round(f.h * .55), f.h):
            for x in range(f.w): f.set(x, y, jitter(p['belly'], f.rnd, .02))
        my = round(f.h * .52); m = shade(p['dark'], -.25)
        for x in range(2, f.w - 2): f.set(x, my, m)
        f.set(1, my - 1, m); f.set(f.w - 2, my - 1, m)
        for s in (-1, 1):
            f.set(round((f.w - 1) / 2 + s * f.w * .32), my + 2, mix(p['belly'], '#ff7f9c', .5))
        cx = round((f.w - 1) / 2)
        f.set(cx - 2, round(f.h * .32), shade(p['dark'], -.2)); f.set(cx + 1, round(f.h * .32), shade(p['dark'], -.2))
    return q
def frog_eye(p):
    closed = BLINK
    def q(f: Face):
        fur(p['fur'], streak=False)(f)
        if closed:
            for x in range(1, f.w - 1): f.set(x, f.h - 2, p['eye'])
            return
        for y in range(1, f.h):
            for x in range(1, f.w - 1): f.set(x, y, p.get('iris', '#f3d36b'))
        for y in range(2, f.h):
            for x in range(2, f.w - 2): f.set(x, y, p['eye'])
        f.set(2, 2, (255, 255, 255))
    return q

# ------------------------------------------------------------ pig
def pig(ci, pose):
    p = dict(PIG); p.update(PALETTES['pig'][ci])
    skin = fur(p['fur'], belly=p['belly'], streak=False, noise=.022, bottom=-.08)
    if p.get('spots'): skin = layered(skin, patches([p['spots']], 2))
    face = fur(p['fur'], belly=None, streak=False, noise=.022, bottom=-.04)
    drop = _sit_drop(pose, 1.2)
    by = FOOT + 2.0 + drop
    body = box('body', (X0, by, Z0 + 1.0), (7.0, 5.6, 7.8), skin)
    head = box('head', (X0, by + 2.4, Z0 - 2.6), (7.6, 6.2, 5.6), {'*': skin,
               'north': face_paint(p, eye_y=.25, eye_gap=.25, nose=False, mouth=False, base=face, smile_y=.86)})
    snout = box('snout', (X0, head.frm[1] + 1.5, head.frm[2] - .9), (3.4, 2.2, 1.0), {'*': fur(p['nose'], streak=False), 'north': pig_snout(p)})
    ears = []
    for s in (-1, 1):
        ex = X0 + s * 2.6
        e = box(f'ear_{"l" if s < 0 else "r"}', (ex, head.to[1] - .3, Z0 - 3.6), (2.4, 2.2, .7),
                {'*': skin, 'south': layered(skin, inner_ear(p['inner']))}, rot=('x', -55, (ex, head.to[1] - .3, Z0 - 3.6)))
        ears.append(e)
    tail = box('tail', (X0, by + 3.6, body.to[2] + .2), (1.0, 1.6, 1.0), skin, rot=('x', 30, (X0, by + 3.6, body.to[2])))
    a = leg_angles(pose); legs = []
    for s, k in ((-1, 'fl'), (1, 'fr')):
        legs += _leg('leg_' + k, X0 + s * 2.0, Z0 - 1.6, 1.8, 1.8, 2.0, layered(skin, tipped(p.get('socks', shade(p['dark'], -.05)), .2)), a[k], by + .1)
    for s, k in ((-1, 'bl'), (1, 'br')):
        legs += _leg('leg_' + k, X0 + s * 2.0, Z0 + 3.8, 1.8, 1.8, 2.0 + drop * .5, layered(skin, tipped(p.get('socks', shade(p['dark'], -.05)), .2)), a[k], by + .1)
    bs = [body, head, snout, *ears, tail, *legs]
    return Rig('pig', bs, _anchors(head, body, dict(snout=(snout.frm, snout.to), ears=[(e.frm, e.to) for e in ears])))

def pig_snout(p):
    def q(f: Face):
        fur(shade(p['nose'], .12), streak=False, noise=.02)(f)
        y = f.h // 2 - 1
        for s in (-1, 1):
            x = round((f.w - 1) / 2 + s * f.w * .2)
            f.set(x, y, '#9c4f5c'); f.set(x, y + 1, '#b8626f')
        for x in range(f.w): f.set(x, 0, shade(p['nose'], .22))
    return q

# ------------------------------------------------------------ chicken
def chicken(ci, pose):
    p = dict(HEN); p.update(PALETTES['chicken'][ci])
    plain = fur(p['fur'], belly=p['belly'], noise=.03)
    feath = plain
    # spots only on the body and wings, a few clean dots instead of noise; never on the head or face
    if p.get('spots'): feath = layered(feath, speckle(p['spots'], .05))
    drop = _sit_drop(pose, 1.6)
    by = FOOT + 2.6 + drop
    body = box('body', (X0, by, Z0 + 1.0), (6.0, 5.2, 6.8), {'*': feath})
    head = box('head', (X0, by + 3.6, Z0 - 1.6), (5.8, 6.0, 5.0), {'*': plain,
               'north': face_paint(p, eye_y=.24, eye_gap=.26, eye_h=3, nose=False, mouth=False, base=fur(p['fur'], streak=False))})
    beak = box('beak', (X0, head.frm[1] + 2.0, head.frm[2] - 1.0), (2.4, 1.4, 1.6), {'*': metal('#f2a33a', .25)})
    wattle = box('wattle', (X0, head.frm[1] + 1.2, head.frm[2] - .45), (.9, .9, .5), fabric(p['comb'], weave=False))
    comb = [box('comb', (X0, head.to[1] - .1, Z0 - 2.4 + i * 1.1), (1.0, 1.6 - abs(i - 1) * .4, 1.0), fabric(p['comb'], weave=False)) for i in range(3)]
    wing_ang = {'jump': -40, 'runL': -20, 'runR': -20}.get(pose, 0)
    wings = []
    for s in (-1, 1):
        wx = X0 + s * 3.4
        wx = X0 + s * 3.15
        w_ = box(f'wing_{"l" if s < 0 else "r"}', (wx, by + 1.0, Z0 + 1.5), (.6, 3.2, 4.4), {'*': layered(fur(shade(p['fur'], -.03)), feather_tips(p['dark'])), 'south': fur(p['dark'])},
                 rot=('z', s * wing_ang, (wx - s * .45, by + 4.4, Z0 + 1.3)) if wing_ang else None)
        wings.append(w_)
    tail = box('tail', (X0, by + 3.6, body.to[2] - .2), (3.4, 3.0, 1.4), feath, rot=('x', -25, (X0, by + 3.6, body.to[2] - .2)))
    a = leg_angles(pose); legs = []
    for s, k in ((-1, 'bl'), (1, 'br')):
        lk = 'fl' if s < 0 else 'fr'
        legs += _leg('leg_' + k, X0 + s * 1.4, Z0 + .8, .8, .8, 2.6 + drop * .4, metal('#f0a23c', .2), a[lk], by + .1,
                     foot=(.5, 2.4, metal('#f0a23c', .2)))
    bs = [body, head, beak, wattle, *comb, *wings, tail, *legs]
    return Rig('chicken', bs, _anchors(head, body, dict(snout=(beak.frm, beak.to), ears=[(c.frm, c.to) for c in comb], comb=True)))

SPECIES = ('rabbit', 'cat', 'fox', 'wolf', 'frog', 'pig', 'chicken')
def colors(kind): return len(PALETTES[kind])


