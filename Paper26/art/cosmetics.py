"""PetCraft wardrobe. Every piece is built from the animal's own anchor frames so it fits
each species: hats sit on the scalp between the ears, glasses on the eye line, coats wrap
the body, wings root at the shoulder blades and charms hang from a collar under the chin.
"""
from __future__ import annotations
import math
from .core import *
from . import species as S

# ------------------------------------------------------------------ anchors per species
EYE = {'rabbit': (.40, 3), 'cat': (.38, 3), 'fox': (.34, 3), 'wolf': (.36, 3), 'frog': None, 'pig': (.25, 3), 'chicken': (.24, 2)}
GAP = {'rabbit': .25, 'cat': .24, 'fox': .25, 'wolf': .25, 'pig': .26, 'chicken': .27}

class Fit:
    def __init__(self, rig: S.Rig, kind: str):
        a = rig.a; self.kind = kind; self.a = a
        (hx0, hy0, hz0), (hx1, hy1, hz1) = a['head']
        (bx0, by0, bz0), (bx1, by1, bz1) = a['body']
        self.hx, self.hy, self.hz = (hx0 + hx1) / 2, hy1, (hz0 + hz1) / 2
        self.hw, self.hh, self.hd = hx1 - hx0, hy1 - hy0, hz1 - hz0
        self.k = self.hw / 7.2            # head scale vs. the reference cat head
        self.head_lo, self.head_hi = (hx0, hy0, hz0), (hx1, hy1, hz1)
        self.body_lo, self.body_hi = (bx0, by0, bz0), (bx1, by1, bz1)
        # eyes / face plane
        if kind == 'frog':
            ex = a['ears'][0]
            self.eye_y = (ex[0][1] + ex[1][1]) / 2 + .1
            self.face_z = ex[0][2]
            self.gap = abs(((a['ears'][1][0][0] + a['ears'][1][1][0]) / 2) - self.hx)
            self.fk = self.gap / 1.8
        else:
            frac, eh = EYE[kind]
            self.eye_y = hy1 - self.hh * frac - (eh / 2) / DENSITY
            self.face_z = hz0
            self.gap = self.hw * GAP[kind]
            self.fk = self.k
        # chest / collar
        chest_z = a.get('chest_z', bz0)
        self.chest_y = (by0 + hy0) / 2 + .2
        self.chest_z = chest_z
        if kind == 'frog':
            self.chest_y = hy0 + .9; self.chest_z = hz0
        if kind == 'chicken':
            self.chest_z = min(bz0, hz0 + 1.0); self.chest_y = hy0 - .9
        self.neck_y = hy0
        # back (wing root)
        self.back = (self.hx, by1, max(hz1 + .6, (bz0 + bz1) / 2 + .3))
        self.bw = bx1 - bx0
        self.tall_ears = a.get('tall_ears', False)
        # hats sit on top of what pokes up from the head: the pig's ears and the chicken's comb
        if kind == 'chicken': self.hy += 1.5
        if kind == 'pig': self.hy += .75
        if kind == 'frog':
            # Frogs wear hats perched on top of their eye bumps, never over the eyes.
            self.hy = max(e[1][1] for e in a['ears']) - .15
            self.k *= .88

    # --- frame transforms (local units are 'reference cat' units)
    def H(self, x, y, z): return (self.hx + x * self.k, self.hy + y * self.k, self.hz + z * self.k)
    def F(self, x, y, z): return (self.hx + x * self.fk, self.eye_y + y * self.fk, self.face_z - z * self.fk)
    def C(self, x, y, z): return (self.hx + x * self.k, self.chest_y + y * self.k, self.chest_z - z * self.k)
    def B(self, x, y, z): return (self.back[0] + x * self.k, self.back[1] + y * self.k, self.back[2] + z * self.k)

    def mk(self, frame, name, center, size, paint, rot=None, kscale=None, **kw):
        fn = {'H': self.H, 'F': self.F, 'C': self.C, 'B': self.B}[frame]
        k = kscale or (self.fk if frame == 'F' else self.k)
        c = fn(*center); s = tuple(v * k for v in size)
        if rot is not None:
            ax, ang = rot[0], rot[1]
            org = fn(*rot[2]) if len(rot) > 2 else c
            rot = (ax, ang, org)
        return box(name, c, s, paint, rot=rot, **kw)

# ------------------------------------------------------------------ sprite shapes
def _poly(d, pts, fill, outline=None, w=1):
    d.polygon(pts, fill=fill, outline=outline)
def star_pts(cx, cy, r1, r2, n=5, rot=-90):
    pts = []
    for i in range(n * 2):
        r = r1 if i % 2 == 0 else r2; a = math.radians(rot + i * 180 / n)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts
def heart_pts(cx, cy, s):
    pts = []
    for i in range(64):
        t = i / 64 * 2 * math.pi
        x = 16 * math.sin(t) ** 3; y = 13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t)
        pts.append((cx + x * s / 34, cy - y * s / 34))
    return pts
def RGBA(c, a=255): return (*rgb(c), a)

def spr_heart(c, outline=None):
    def fn(d, W, H, f):
        d.polygon(heart_pts(W / 2, H / 2 + H * .04, min(W, H) * .98), fill=RGBA(c), outline=RGBA(outline or shade(c, -.35)))
        d.ellipse((W * .24, H * .22, W * .40, H * .38), fill=RGBA(shade(c, .55)))
    return sprite(fn)
def spr_star(c, inner=.45, outline=None, n=5):
    def fn(d, W, H, f):
        d.polygon(star_pts(W / 2, H / 2 + H * .04, min(W, H) * .5, min(W, H) * .5 * inner, n), fill=RGBA(c), outline=RGBA(outline or shade(c, -.3)))
        d.polygon(star_pts(W / 2, H / 2 + H * .04, min(W, H) * .22, min(W, H) * .1, n), fill=RGBA(shade(c, .5)))
    return sprite(fn)
def spr_circle(c, ring=None, hl=True):
    def fn(d, W, H, f):
        d.ellipse((1, 1, W - 2, H - 2), fill=RGBA(c), outline=RGBA(ring or shade(c, -.3)), width=max(2, W // 8))
        if hl: d.ellipse((W * .25, H * .2, W * .45, H * .4), fill=RGBA(shade(c, .6)))
    return sprite(fn)
def spr_flower(petal, center, n=6, inner=.36):
    def fn(d, W, H, f):
        cx, cy, r = W / 2, H / 2, min(W, H) / 2
        for i in range(n):
            a = 2 * math.pi * i / n; px, py = cx + math.cos(a) * r * .55, cy + math.sin(a) * r * .55
            d.ellipse((px - r * .42, py - r * .42, px + r * .42, py + r * .42), fill=RGBA(petal), outline=RGBA(shade(petal, -.18)))
        d.ellipse((cx - r * inner, cy - r * inner, cx + r * inner, cy + r * inner), fill=RGBA(center), outline=RGBA(shade(center, -.3)))
    return sprite(fn)
def spr_moon(c):
    def fn(d, W, H, f):
        d.ellipse((1, 1, W - 2, H - 2), fill=RGBA(c))
        d.ellipse((W * .32, -H * .05, W * 1.1, H * .82), fill=(0, 0, 0, 0))
    return sprite(fn)

# ------------------------------------------------------------------ material shortcuts
GOLD = '#f2c14e'; SILVER = '#d7dde6'; INK = '#2b2d42'; WHITE = '#fbfbf8'
def gold(): return metal(GOLD, .5)
def silver(): return metal(SILVER, .45)
def felt(c, trim=None): return fabric(c, trim=trim)
def lit(p): return p

# ================================================================== HEAD (slot 0)
def hat_brim(f, name, crown_c, *, brim_c=None, band_c=None, crown=(4.6, 2.8, 4.4), brim=(7.6, .5, 7.0), tilt=0, extra=()):
    brim_c = brim_c or shade(crown_c, -.05)
    out = [f.mk('H', name + '_brim', (0, -.25, 0), brim, felt(brim_c), rot=('z', tilt, (0, 0, 0)) if tilt else None),
           f.mk('H', name + '_crown', (0, .2, 0), crown, felt(crown_c), rot=('z', tilt, (0, 0, 0)) if tilt else None)]
    if band_c: out.append(f.mk('H', name + '_band', (0, .2, 0), (crown[0] + .2, .9, crown[2] + .2), felt(band_c), rot=('z', tilt, (0, 0, 0)) if tilt else None))
    return out + list(extra)

def cone_hat(f, name, c, *, trim, levels=6, base=5.6, h=1.3, bend=.55, stars=None, brim=7.8):
    out = [f.mk('H', name + '_brim', (0, -.3, 0), (brim, .55, brim), felt(c, trim=trim))]
    y = .2; w = base; x = 0
    for i in range(levels):
        out.append(f.mk('H', f'{name}_l{i}', (x, y, 0), (w, h, w), felt(c)))
        y += h * .92; w *= .78; x -= bend * (i / levels) ** 1.4 * 2.2
    out.append(f.mk('H', name + '_band', (0, .2, 0), (base + .2, .9, base + .2), felt(trim)))
    if stars:
        out.append(f.mk('H', name + '_tipstar', (x - .9, y - .2, 0), (2.0, 2.0, 0), {'north': spr_star(stars), 'south': spr_star(stars)}, light=12, shade=False))
        out.append(f.mk('H', name + '_s1', (1.6, 1.6, -2.85), (1.3, 1.3, 0), {'north': spr_star(stars)}, light=10, shade=False))
        out.append(f.mk('H', name + '_s2', (-1.2, 2.9, -2.25), (1.0, 1.0, 0), {'north': spr_star(stars)}, light=10, shade=False))
    return out

def crown_ring(f, name, metal_c, gem_c, *, w=5.2, h=2.2, spikes=5, gem_shape='round', light=None, band=True, y=-.1):
    """Four spiky panels around the scalp, with gems on the front."""
    def side(n):
        def fn(d, W, H, face):
            base_h = H * .38
            d.rectangle((0, H - base_h, W, H), fill=RGBA(metal_c))
            for i in range(n):
                x0 = W * i / n; x1 = W * (i + 1) / n
                d.polygon([(x0, H - base_h + 1), ((x0 + x1) / 2, 1), (x1, H - base_h + 1)], fill=RGBA(metal_c))
                d.ellipse(((x0 + x1) / 2 - W * .04, 0, (x0 + x1) / 2 + W * .04, W * .08), fill=RGBA(shade(metal_c, .5)))
            d.line((0, H - base_h * .55, W, H - base_h * .55), fill=RGBA(shade(metal_c, -.25)), width=max(1, H // 14))
        return layered(sprite(fn), lambda f2: [f2.set(x, y, shade(f2.get(x, y)[:3], .25 if (x + y) % 5 == 0 else 0)) for y in range(f2.h) for x in range(f2.w) if f2.get(x, y)[3] > 0])
    p = side(spikes); ps = side(max(2, spikes - 2))
    out = []
    for nm, c, s in ((name + '_n', (0, y, -w / 2), (w, h, 0)), (name + '_s', (0, y, w / 2), (w, h, 0))):
        out.append(f.mk('H', nm, c, s, {'north': p, 'south': p}, light=light))
    for nm, c, s in ((name + '_e', (w / 2, y, 0), (0, h, w)), (name + '_w', (-w / 2, y, 0), (0, h, w))):
        out.append(f.mk('H', nm, c, s, {'east': ps, 'west': ps}, light=light))
    if gem_c:
        out.append(f.mk('H', name + '_gem', (0, y + .25, -w / 2 - .12), (1.1, 1.1, .3), gem(gem_c), light=light))
        for s in (-1, 1): out.append(f.mk('H', name + f'_gem{s}', (s * 1.6, y + .3, -w / 2 - .1), (.7, .7, .25), gem(shade(gem_c, .1)), light=light))
    return out

def halo(f, name, c, y=2.6, r=3.4, thick=.8, light=15):
    out = []
    for i in range(8):
        a = math.radians(i * 45)
        out.append(f.mk('H', f'{name}_{i}', (math.sin(a) * r, y, math.cos(a) * r), (r * .82, thick, thick),
                        {'*': glow(c)}, rot=('y', i * 45 % 180 if i * 45 % 180 <= 90 else i * 45 % 180 - 180), light=light, shade=False))
    return out

def flower_crown(f, name, cols, leaf='#6fae4a'):
    """A ring of blossoms standing around the scalp line, facing outward."""
    W, D = f.hw / f.k + .4, f.hd / f.k + .4
    out = [f.mk('H', name + '_vine', (0, -.7, 0), (W, .7, D), {'*': fabric(leaf, weave=False), 'up': None, 'down': None})]
    spots = [(-W / 2 + W * t, -D / 2, 'north') for t in (.15, .5, .85)] + [(W / 2, -D / 2 + D * t, 'east') for t in (.3, .75)] + \
            [(-W / 2, -D / 2 + D * t, 'west') for t in (.3, .75)] + [(-W / 2 + W * t, D / 2, 'south') for t in (.3, .7)]
    for i, (x, z, side) in enumerate(spots):
        c = cols[i % len(cols)]
        size = 2.2 if side == 'north' and i == 1 else 1.7
        if side in ('north', 'south'):
            out.append(f.mk('H', f'{name}_f{i}', (x, -.9, z + (-.05 if side == 'north' else .05)), (size, size, 0), {'north': spr_flower(c, '#ffe27a', 5), 'south': spr_flower(c, '#ffe27a', 5)}))
        else:
            out.append(f.mk('H', f'{name}_f{i}', (x + (.05 if side == 'east' else -.05), -.9, z), (0, size, size), {'east': spr_flower(c, '#ffe27a', 5), 'west': spr_flower(c, '#ffe27a', 5)}))
    return out

def headphones(f, name, band_c, cup_c, light_c):
    out = [f.mk('H', name + '_band', (0, .05, 0), (7.6, .9, 1.2), felt(band_c))]
    for s in (-1, 1):
        out.append(f.mk('H', name + f'_post{s}', (s * 3.75, -2.0, 0), (.6, 2.2, 1.0), felt(band_c)))
        out.append(f.mk('H', name + f'_cup{s}', (s * 4.0, -4.2, 0), (1.1, 2.8, 2.8), {'*': felt(cup_c), 'east' if s > 0 else 'west': spr_circle(light_c, ring=cup_c)}, light=11))
    return out

def antlers(f, name, c, tip):
    out = []
    for s in (-1, 1):
        out.append(f.mk('H', f'{name}_a{s}', (s * 1.8, -.2, .4), (.8, 3.2, .8), wood(c), rot=('z', -s * 18, (s * 1.8, -.2, .4))))
        out.append(f.mk('H', f'{name}_b{s}', (s * 2.9, 1.5, .4), (.7, 2.4, .7), wood(c), rot=('z', -s * 48, (s * 2.4, 1.6, .4))))
        out.append(f.mk('H', f'{name}_c{s}', (s * 2.1, 2.4, .2), (.6, 1.8, .6), wood(c), rot=('x', -25, (s * 2.1, 2.4, .2))))
        out.append(f.mk('H', f'{name}_t{s}', (s * 3.9, 2.6, .4), (.6, .6, .6), solid(tip)))
        out.append(f.mk('H', f'{name}_leaf{s}', (s * 1.1, .2, -.6), (1.4, 0, 1.0), {'up': sprite(lambda d, W, H, ff: d.ellipse((0, 0, W - 1, H - 1), fill=RGBA('#7cc35a'))), 'down': solid('#5c9a40')}))
    return out

def mushroom_cap(f, name, cap, spot, rim='#f6eee2'):
    def spotted(fc):
        fabric(cap, weave=False)(fc)
        for i in range(max(2, fc.w * fc.h // 30)):
            x, y = fc.rnd.randrange(fc.w), fc.rnd.randrange(fc.h)
            for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
                fc.set(x + dx, y + dy, spot)
    return [f.mk('H', name + '_rim', (0, -.3, 0), (8.0, .7, 8.0), {'*': spotted, 'down': solid(rim)}),
            f.mk('H', name + '_dome', (0, .35, 0), (6.4, 1.6, 6.4), spotted),
            f.mk('H', name + '_top', (0, 1.9, 0), (4.4, .9, 4.4), spotted)]

def rose(f, name):
    petal = lambda c: fabric(c, weave=False)
    out = [f.mk('H', name + '_leafs', (0, -.3, 0), (6.4, .5, 6.4), {'up': spr_star('#5fb345', .5, n=6), 'down': solid('#4a8f37'), 'north': solid('#5fb345'), 'south': solid('#5fb345'), 'east': solid('#5fb345'), 'west': solid('#5fb345')})]
    for i, (w, h, y, c, r) in enumerate(((4.8, 2.4, 0, '#c9284a', 0), (4.0, 2.6, .9, '#e2405e', 45), (3.0, 2.2, 2.0, '#f0566f', 0), (1.8, 1.4, 3.4, '#ff7a90', 45))):
        out.append(f.mk('H', f'{name}_p{i}', (0, y, 0), (w, h, w), petal(c), rot=('y', r) if r else None))
    return out

def chef_hat(f, name):
    return [f.mk('H', name + '_band', (0, -.3, 0), (6.2, 1.6, 6.2), felt(WHITE, trim='#e9e4dc')),
            f.mk('H', name + '_puff', (0, 1.2, 0), (7.4, 2.6, 7.4), fabric(WHITE, weave=False)),
            f.mk('H', name + '_puff2', (0, 3.4, 0), (5.6, 1.2, 5.6), fabric('#fffefc', weave=False))]

def strawberry(f, name):
    def berry(fc):
        fabric('#e8424e', weave=False)(fc)
        for y in range(1, fc.h, 3):
            for x in range((y // 3) % 2, fc.w, 3): fc.set(x, y, '#ffe07a')
    return [f.mk('H', name + '_b', (0, -.3, 0), (6.8, 3.2, 6.8), berry), f.mk('H', name + '_b2', (0, 2.9, 0), (4.6, 1.4, 4.6), berry),
            f.mk('H', name + '_leaf', (0, 4.2, 0), (5.4, .5, 5.4), {'up': spr_star('#5fb345', .55, n=6), 'down': solid('#4a8f37'), 'north': solid('#5fb345'), 'south': solid('#5fb345'), 'east': solid('#5fb345'), 'west': solid('#5fb345')}),
            f.mk('H', name + '_stem', (0, 4.6, 0), (.6, 1.2, .6), solid('#4a8f37'))]

def cloud_hat(f, name):
    c = '#ffffff'; puff = fabric(c, weave=False)
    return [f.mk('H', name + '_1', (0, .3, 0), (6.6, 2.0, 5.2), puff), f.mk('H', name + '_2', (-1.6, 1.6, 0), (3.2, 2.0, 3.6), puff),
            f.mk('H', name + '_3', (1.4, 1.9, -.3), (3.4, 2.2, 3.8), puff), f.mk('H', name + '_4', (3.6, .6, .2), (2.2, 1.6, 2.8), puff),
            f.mk('H', name + '_rain', (0, -.2, -2.7), (5.0, .1, 0), {'north': sprite(lambda d, W, H, ff: None)})]

def sunflower(f, name):
    return [f.mk('H', name + '_disc', (0, 1.6, -.6), (6.4, 6.4, 0), {'north': spr_flower('#ffcf2e', '#6b4423', 12, .42), 'south': spr_flower('#f0b81d', '#4f8f35', 12, .2)},
                 rot=('x', 18, (0, 1.6, -.6))),
            f.mk('H', name + '_stem', (0, -.2, -.6), (.6, 2.0, .6), solid('#4f8f35'))]

def peacock(f, name):
    out = []
    for i, ang in enumerate((-36, -18, 0, 18, 36)):
        def fan(d, W, H, ff):
            d.ellipse((W * .15, 0, W * .85, H * .55), fill=RGBA('#2bb3a3'))
            d.ellipse((W * .3, H * .1, W * .7, H * .4), fill=RGBA('#1f5fa8'))
            d.ellipse((W * .4, H * .17, W * .6, H * .32), fill=RGBA('#f2c14e'))
            d.line((W / 2, H * .5, W / 2, H), fill=RGBA('#3c8b5a'), width=max(1, W // 8))
        out.append(f.mk('H', f'{name}_{i}', (0, -.2, 1.4), (2.2, 5.6, 0), {'north': sprite(fan), 'south': mirrored(sprite(fan))}, rot=('z', ang, (0, -.2, 1.4))))
    return out

def sprout(f, name, c='#7fd15a'):
    leaf = lambda d, W, H, ff: d.ellipse((0, H * .1, W - 1, H * .9), fill=RGBA(c), outline=RGBA(shade(c, -.25)))
    return [f.mk('H', name + '_stem', (0, -.2, 0), (.6, 2.4, .6), solid('#5aa83e')),
            f.mk('H', name + '_l', (-1.1, 2.0, 0), (2.2, 0, 1.4), {'up': sprite(leaf), 'down': solid(shade(c, -.2))}, rot=('z', 22, (0, 2.0, 0))),
            f.mk('H', name + '_r', (1.1, 2.0, 0), (2.2, 0, 1.4), {'up': sprite(leaf), 'down': solid(shade(c, -.2))}, rot=('z', -22, (0, 2.0, 0)))]

def bonnet(f, name, c, petal):
    out = [f.mk('H', name + '_cap', (0, -1.0, .6), (7.4, 2.8, 5.6), felt(c, trim=shade(c, .3)))]
    for i, (x, z) in enumerate(((-2.6, -1.6), (2.6, -1.6), (0, -2.6))):
        out.append(f.mk('H', f'{name}_p{i}', (x, 1.6, z), (2.6, 2.6, 0), {'north': spr_flower(petal, '#ffe27a', 6), 'south': spr_flower(petal, '#ffe27a', 6)}))
    return out

def sailor(f, name, top='#fbfbf8', band='#24408e'):
    return [f.mk('H', name + '_band', (0, -.3, 0), (6.2, 1.4, 6.2), felt(band)), f.mk('H', name + '_top', (0, .9, 0), (6.8, .6, 6.8), felt(top)),
            f.mk('H', name + '_bill', (0, -.3, -3.6), (4.8, .4, 1.8), felt(INK)), f.mk('H', name + '_anchor', (0, -.2, -3.15), (1.2, 1.2, .12), gold())]

def tiara(f, name, c, gem_c):
    def fn(d, W, H, ff):
        d.rectangle((0, H * .7, W, H), fill=RGBA(c))
        d.polygon([(W * .15, H * .75), (W * .5, H * .02), (W * .85, H * .75)], fill=RGBA(c))
        d.polygon(star_pts(W / 2, H * .45, H * .28, H * .12), fill=RGBA(gem_c))
    zf = -(f.hd / f.k) / 2 - .15
    return [f.mk('H', name + '_front', (0, -1.0, zf), (5.0, 3.2, 0), {'north': layered(sprite(fn)), 'south': sprite(fn)}, light=10),
            f.mk('H', name + '_band', (0, -.7, 0), (f.hw / f.k + .3, .6, f.hd / f.k + .3), {'*': metal(c, .4), 'up': None, 'down': None})]

def bamboo_hat(f, name):
    out = []
    for i, (w, y) in enumerate(((9.2, -.2), (7.2, .3), (5.2, .8), (3.2, 1.3), (1.4, 1.8))):
        out.append(f.mk('H', f'{name}_{i}', (0, y, 0), (w, .55, w), wood('#d9b46a', planks=3)))
    out.append(f.mk('H', name + '_tie', (0, -.25, 0), (6.0, .4, 6.0), felt('#c2463e')))
    return out

def pumpkin_head(f, name):
    def face(fc):
        fabric('#f08a24', weave=False)(fc)
        for x in range(0, fc.w, 3): [fc.set(x, y, shade('#f08a24', -.15)) for y in range(fc.h)]
    return [f.mk('H', name + '_p', (0, -.2, 0), (6.2, 3.0, 6.2), face), f.mk('H', name + '_stem', (0, 2.8, 0), (.8, 1.2, .8), wood('#6b4f2a'))]

def beanie(f, name, c, pom):
    return [f.mk('H', name + '_cuff', (0, -.4, 0), (7.6, 1.6, 6.6), fabric(c, stripe=(shade(c, -.12), 2))),
            f.mk('H', name + '_top', (0, 1.0, 0), (6.8, 1.6, 6.0), fabric(c)), f.mk('H', name + '_top2', (0, 2.4, 0), (5.0, .8, 4.4), fabric(c)),
            f.mk('H', name + '_pom', (0, 3.0, 0), (2.2, 2.0, 2.2), fabric(pom, weave=False))]

def party_hat(f, name):
    def stripes_(fc):
        for y in range(fc.h):
            for x in range(fc.w): fc.set(x, y, '#ff6fae' if ((x + y) // 2) % 2 else '#7fd6ff')
    out = []
    y = 0; w = 4.4
    for i in range(5):
        out.append(f.mk('H', f'{name}_{i}', (0, y, 0), (w, 1.2, w), stripes_)); y += 1.1; w *= .74
    out.append(f.mk('H', name + '_pom', (0, y, 0), (1.4, 1.4, 1.4), fabric('#ffe27a', weave=False)))
    return out

def tricorn(f, name):
    return [f.mk('H', name + '_crown', (0, -.1, 0), (5.4, 2.6, 5.0), felt('#2b2d3a')),
            f.mk('H', name + '_bf', (0, -.3, -2.6), (8.2, 1.8, .6), felt('#2b2d3a', trim=GOLD), rot=('x', -20, (0, -.3, -2.6))),
            f.mk('H', name + '_bl', (-3.4, -.3, .8), (.6, 1.8, 6.0), felt('#2b2d3a', trim=GOLD), rot=('z', -20, (-3.4, -.3, .8))),
            f.mk('H', name + '_br', (3.4, -.3, .8), (.6, 1.8, 6.0), felt('#2b2d3a', trim=GOLD), rot=('z', 20, (3.4, -.3, .8))),
            f.mk('H', name + '_skull', (0, .6, -2.85), (1.6, 1.6, 0), {'north': sprite(lambda d, W, H, ff: (d.ellipse((1, 0, W - 2, H * .75), fill=RGBA(WHITE)), d.rectangle((W * .3, H * .6, W * .7, H - 1), fill=RGBA(WHITE)), d.ellipse((W * .25, H * .25, W * .45, H * .45), fill=RGBA(INK)), d.ellipse((W * .55, H * .25, W * .75, H * .45), fill=RGBA(INK))))})]

def viking(f, name):
    out = [f.mk('H', name + '_dome', (0, -.6, 0), (7.6, 2.6, 6.8), silver()), f.mk('H', name + '_top', (0, 1.8, 0), (5.2, 1.0, 4.6), silver()),
           f.mk('H', name + '_rim', (0, -.7, 0), (7.9, .7, 7.1), metal('#b8875a', .3))]
    for s in (-1, 1):
        out.append(f.mk('H', f'{name}_h{s}', (s * 4.4, .2, 0), (2.4, 1.2, 1.2), fabric('#f3ead6', weave=False), rot=('z', s * 30, (s * 3.7, .4, 0))))
        out.append(f.mk('H', f'{name}_h2{s}', (s * 5.4, 1.6, 0), (1.0, 2.0, 1.0), fabric('#f3ead6', weave=False), rot=('z', -s * 10, (s * 5.4, 1.6, 0))))
    return out

def cowboy(f, name):
    return hat_brim(f, name, '#a8703d', brim_c='#9a6434', band_c='#5b3a22', crown=(4.6, 2.6, 4.2), brim=(9.2, .45, 7.6)) + \
        [f.mk('H', name + '_lip_l', (-4.4, -.1, 0), (.5, 1.0, 7.6), felt('#9a6434')), f.mk('H', name + '_lip_r', (4.4, -.1, 0), (.5, 1.0, 7.6), felt('#9a6434')),
         f.mk('H', name + '_star', (0, .65, -2.25), (1.1, 1.1, .15), gold())]

def top_hat(f, name):
    return hat_brim(f, name, '#1f1f2a', brim_c='#1f1f2a', band_c='#b3263a', crown=(4.6, 4.6, 4.6), brim=(7.4, .45, 7.4)) + \
        [f.mk('H', name + '_flower', (2.35, .8, -1.2), (1.4, 1.4, 0), {'north': spr_flower('#ffffff', '#ffd54a', 5)})]

def detective(f, name):
    plaid = lambda fc: [fc.set(x, y, '#8a6b4a' if (x % 4 == 0 or y % 4 == 0) else '#b89a73') for y in range(fc.h) for x in range(fc.w)]
    return [f.mk('H', name + '_cap', (0, -.3, 0), (7.0, 2.4, 6.4), plaid), f.mk('H', name + '_bf', (0, -.3, -3.6), (4.6, .45, 1.8), plaid),
            f.mk('H', name + '_bb', (0, -.3, 3.6), (4.6, .45, 1.8), plaid), f.mk('H', name + '_knob', (0, 2.1, 0), (1.0, .6, 1.0), plaid)]

def bunny_band(f, name, c='#ffb3cf'):
    out = [f.mk('H', name + '_band', (0, -.2, 0), (7.6, .6, 1.0), felt('#ffffff'))]
    for s in (-1, 1):
        out.append(f.mk('H', f'{name}_e{s}', (s * 1.6, .2, 0), (1.6, 4.2, .4), {'*': felt('#ffffff'), 'north': layered(felt('#ffffff'), S.inner_ear(c))}, rot=('z', -s * 12, (s * 1.6, .2, 0))))
    out.append(f.mk('H', name + '_bow', (-2.8, .2, -.6), (1.8, 1.2, .5), felt(c)))
    return out

def witch(f, name):
    return cone_hat(f, name, '#3b2a56', trim='#8fe06a', levels=6, base=5.4, h=1.4, bend=.9, stars=None, brim=9.0) + \
        [f.mk('H', name + '_buckle', (0, .25, -2.8), (1.4, 1.0, .15), gold())]

def knight_helm(f, name):
    return [f.mk('H', name + '_dome', (0, -2.2, 0), (7.8, 4.4, 6.8), silver()),
            f.mk('H', name + '_plume', (0, 2.2, 1.0), (1.2, 3.2, 3.6), felt('#d8394a'), rot=('x', 18, (0, 2.2, 1.0)))]

# ================================================================== FACE (slot 1)
def glasses(f, name, frame_c, lens_c, shape='round', size=1.9, glow_lens=False):
    out = []
    def lens(d, W, H, ff):
        if shape == 'heart': d.polygon(heart_pts(W / 2, H / 2, min(W, H) * .98), fill=RGBA(lens_c), outline=RGBA(frame_c), width=max(2, W // 7))
        elif shape == 'star': d.polygon(star_pts(W / 2, H / 2 + 1, W * .5, W * .26), fill=RGBA(lens_c), outline=RGBA(frame_c), width=max(2, W // 8))
        elif shape == 'square': d.rectangle((1, H * .12, W - 2, H * .88), fill=RGBA(lens_c), outline=RGBA(frame_c), width=max(2, W // 7))
        elif shape == 'moon':
            d.ellipse((1, 1, W - 2, H - 2), fill=RGBA(lens_c), outline=RGBA(frame_c), width=max(2, W // 7))
            d.ellipse((W * .5, H * .15, W * .9, H * .55), fill=RGBA(shade(lens_c, .6)))
        elif shape == 'pixel':
            d.rectangle((0, H * .2, W - 1, H * .8), fill=RGBA(INK))
            for i in range(3): d.rectangle((W * (.15 + i * .25), H * .3, W * (.25 + i * .25), H * .45), fill=RGBA('#ffffff'))
        else: d.ellipse((1, 1, W - 2, H - 2), fill=RGBA(lens_c), outline=RGBA(frame_c), width=max(2, W // 7))
        if shape not in ('pixel',): d.line((W * .3, H * .28, W * .42, H * .22), fill=(255, 255, 255, 230), width=max(1, W // 10))
    g = f.gap
    sz = size * (1.15 if f.kind == 'frog' else 1)
    for s in (-1, 1):
        out.append(f.mk('F', f'{name}_lens{s}', (s * g / f.fk, -sz / 2, .35), (sz, sz, 0), {'north': sprite(lens), 'south': mirrored(sprite(lens))}, light=12 if glow_lens else None))
        out.append(f.mk('F', f'{name}_arm{s}', (s * (g / f.fk + sz / 2 + .05), .15, -1.3), (.25, .3, 3.3), solid(frame_c)))
    bridge = max(.2, 2 * g / f.fk - sz)
    out.append(f.mk('F', name + '_bridge', (0, .15, .35), (bridge + .1, .35, .2), solid(frame_c)))
    return out

def mask(f, name, painter, w=7.2, h=3.2, y=-1.6):
    return [f.mk('F', name, (0, y, .3), (w, h, 0), {'north': painter, 'south': solid(shade(INK, .1))})]

def owl_mask(d, W, H, ff):
    d.polygon([(0, H * .2), (W * .5, H * .45), (W, H * .2), (W * .92, H * .9), (W * .5, H), (W * .08, H * .9)], fill=RGBA('#8a5a33'))
    for s in (.27, .73):
        d.ellipse((W * s - W * .17, H * .25, W * s + W * .17, H * .85), fill=RGBA('#f1d9a6'))
        d.ellipse((W * s - W * .08, H * .42, W * s + W * .08, H * .7), fill=(0, 0, 0, 0))
    d.polygon([(W * .45, H * .62), (W * .55, H * .62), (W * .5, H * .85)], fill=RGBA('#f2a33a'))
def guard_visor(d, W, H, ff):
    d.rounded_rectangle((0, H * .22, W - 1, H * .78), radius=H * .25, fill=RGBA('#1b2440'))
    d.rectangle((W * .08, H * .42, W * .92, H * .55), fill=RGBA('#6be4ff'))
def pumpkin_mask(d, W, H, ff):
    d.rounded_rectangle((0, 0, W - 1, H - 1), radius=H * .3, fill=RGBA('#f08a24'))
    for s in (.28, .72): d.polygon([(W * s - W * .1, H * .45), (W * s, H * .15), (W * s + W * .1, H * .45)], fill=(0, 0, 0, 0))
    d.polygon([(W * .2, H * .65), (W * .35, H * .78), (W * .5, H * .65), (W * .65, H * .78), (W * .8, H * .65), (W * .65, H * .92), (W * .35, H * .92)], fill=RGBA('#5a2a0c'))
def whiskers(d, W, H, ff):
    for s in (0, 1):
        x0 = 0 if s == 0 else W * .66
        for i in range(3):
            y = H * (.35 + i * .2)
            d.line((x0, y + (i - 1) * H * .08 * (1 if s else -1), x0 + W * .34, y), fill=RGBA('#7ef0c3'), width=max(1, H // 12))
def bandana_mask(d, W, H, ff):
    d.polygon([(0, H * .1), (W, H * .1), (W * .85, H * .7), (W * .5, H), (W * .15, H * .7)], fill=RGBA('#d63a3a'))
    for i in range(6): d.ellipse((W * (.15 + i * .12), H * .3, W * (.2 + i * .12), H * .38), fill=RGBA('#ffffff'))

def heart_cheeks(f, name):
    def heart(d, W, H, ff): d.polygon(heart_pts(W / 2, H / 2, W * .95), fill=RGBA('#ff6f9c'))
    g = f.gap
    return [f.mk('F', f'{name}_{s}', (s * (g / f.fk + .9), -2.6, .32), (1.4, 1.4, 0), {'north': sprite(heart)}, light=12, shade=False) for s in (-1, 1)]

def monocle(f, name):
    g = f.gap
    def lens(d, W, H, ff): d.ellipse((1, 1, W - 2, H - 2), fill=RGBA('#cfe9ff', 150), outline=RGBA(GOLD), width=max(2, W // 6))
    return [f.mk('F', name + '_lens', (g / f.fk, -1.1, .35), (2.2, 2.2, 0), {'north': sprite(lens), 'south': mirrored(sprite(lens))}),
            f.mk('F', name + '_chain', (g / f.fk + 1.0, -3.0, .3), (.18, 2.2, .18), solid(GOLD))]

def ski_goggles(f, name):
    g = f.gap
    out = [f.mk('F', name + '_strap', (0, -.45, -(f.hd / f.fk) / 2 + .05), (f.hw / f.fk + .4, .9, f.hd / f.fk + .3), {'*': felt('#ff6b3d'), 'up': None, 'down': None, 'north': None})]
    def lens(d, W, H, ff):
        d.rounded_rectangle((0, 0, W - 1, H - 1), radius=H * .35, fill=RGBA('#f2f2f2'))
        d.rounded_rectangle((W * .06, H * .14, W * .94, H * .86), radius=H * .3, fill=RGBA('#8a5cff'))
        d.line((W * .2, H * .3, W * .45, H * .3), fill=RGBA('#e2d6ff'), width=max(1, H // 6))
    out.append(f.mk('F', name + '_lens', (0, -1.4, .45), (2 * g / f.fk + 2.6, 2.4, 0), {'north': sprite(lens), 'south': solid('#444')}))
    return out

# ================================================================== BODY / COATS (slot 2)
def coat(f, name, c, *, trim=None, pattern=None, collar=None, buttons=None, hood=None, cape=None, belt=None, zip_=None, fur_trim=None, length=1.0):
    (bx0, by0, bz0), (bx1, by1, bz1) = f.body_lo, f.body_hi
    g = .32
    h = (by1 - by0) * .85 * length
    paint = fabric(c, trim=trim, trim_w=2)
    if pattern: paint = layered(paint, pattern)
    out = [box(name + '_shell', ((bx0 + bx1) / 2, by1 - h + g * .2, (bz0 + bz1) / 2), (bx1 - bx0 + 2 * g, h + g, bz1 - bz0 + 2 * g), {'*': paint, 'down': None})]
    if fur_trim:
        out.append(box(name + '_hem', ((bx0 + bx1) / 2, by1 - h, (bz0 + bz1) / 2), (bx1 - bx0 + 2 * g + .3, .9, bz1 - bz0 + 2 * g + .3), {'*': S.fur(fur_trim), 'down': None, 'up': None}))
    hy0 = f.head_lo[1]
    if collar:
        out.append(box(name + '_collar', (f.hx, hy0 - .7, f.body_lo[2] + 1.1), (bx1 - bx0 + 2 * g + .4, 1.2, 2.6), {'*': S.fur(collar) if fur_trim else fabric(collar), 'down': None}))
    if buttons:
        for i in range(3):
            out.append(box(f'{name}_btn{i}', (f.hx, by1 - 1.0 - i * 1.0, bz0 - g - .05), (.6, .6, .12), metal(buttons, .4)))
    if zip_:
        out.append(box(name + '_zip', (f.hx, by1 - h + .1, bz0 - g - .04), (.25, h, .1), metal(zip_, .3)))
    if belt:
        out.append(box(name + '_belt', ((bx0 + bx1) / 2, by0 + (by1 - by0) * .35, (bz0 + bz1) / 2), (bx1 - bx0 + 2 * g + .12, .7, bz1 - bz0 + 2 * g + .12), {'*': fabric(belt), 'down': None, 'up': None}))
        out.append(box(name + '_buckle', (f.hx + (bx1 - bx0) / 2 + g + .08, by0 + (by1 - by0) * .35 - .05, (bz0 + bz1) / 2), (.15, .8, .8), gold()))
    if hood:
        out.append(box(name + '_hood', (f.hx, hy0 - .2, f.head_hi[2] + .1), (f.hw * .78, 2.2, 1.4), fabric(hood)))
    if cape:
        out.append(box(name + '_cape', (f.hx, by0 - .4, bz1 + g + .3), (bx1 - bx0 + 1.6, by1 - by0 + 1.2, .25), fabric(cape, trim=trim), rot=('x', 14, (f.hx, by1 + .6, bz1 + g + .3))))
    return out

def plaid(c1, c2):
    def p(fc):
        for y in range(fc.h):
            for x in range(fc.w):
                if x % 6 in (0, 1) or y % 6 in (0, 1): fc.set(x, y, mix(fc.get(x, y)[:3], c2, .55))
    return p
def stars_pattern(c):
    def p(fc):
        if fc.dir == 'down': return
        for i in range(max(1, fc.w * fc.h // 26)):
            x, y = fc.rnd.randrange(fc.w), fc.rnd.randrange(fc.h); fc.set(x, y, c)
            if fc.rnd.random() < .4: fc.set(x + 1, y, shade(c, -.2)); fc.set(x, y + 1, shade(c, -.2))
    return p
def bee_stripes():
    def p(fc):
        if fc.dir in ('east', 'west', 'up'):
            for y in range(fc.h):
                for x in range(fc.w):
                    a = x if fc.dir != 'up' else y
                    if (a // 3) % 2 == 0: fc.set(x, y, '#2b2524')
    return p
def chevrons(c):
    def p(fc):
        if fc.dir in ('east', 'west'):
            for x in range(fc.w):
                y = fc.h // 2 + abs(x - fc.w // 2) // 2 - 2
                for dy in (0, 1): fc.set(x, y + dy, c)
    return p
def leaves_pattern(c):
    def p(fc):
        for i in range(max(1, fc.w * fc.h // 18)):
            x, y = fc.rnd.randrange(fc.w), fc.rnd.randrange(fc.h)
            fc.set(x, y, c); fc.set(x + 1, y + 1, shade(c, -.15))
    return p
def armor_plates(c):
    def p(fc):
        for y in range(0, fc.h, 4):
            for x in range(fc.w): fc.set(x, y, shade(c, -.3))
    return p

# ================================================================== BACK / WINGS (slot 3)
def wing_shape(kind, c1, c2, c3=None):
    c3 = c3 or shade(c1, .45)
    def fn(d, W, H, ff):
        if kind == 'butterfly':
            d.ellipse((W * .05, 0, W * .95, H * .62), fill=RGBA(c1), outline=RGBA(shade(c1, -.35)), width=max(1, W // 16))
            d.ellipse((W * .25, H * .45, W * .85, H * .98), fill=RGBA(c2), outline=RGBA(shade(c2, -.35)), width=max(1, W // 16))
            d.ellipse((W * .35, H * .12, W * .6, H * .36), fill=RGBA(c3))
            d.ellipse((W * .45, H * .62, W * .65, H * .8), fill=RGBA(shade(c3, -.1)))
        elif kind == 'feather':
            pts = [(0, H * .05), (W, H * .25), (W * .92, H * .45), (W * .98, H * .62), (W * .8, H * .75), (W * .78, H * .95), (W * .45, H * .88), (0, H * .5)]
            d.polygon(pts, fill=RGBA(c1))
            for i in range(4): d.line((W * .1, H * (.15 + i * .1), W * (.95 - i * .1), H * (.3 + i * .17)), fill=RGBA(c2), width=max(1, W // 14))
            d.polygon([(0, H * .05), (W, H * .25), (W * .9, H * .32), (0, H * .2)], fill=RGBA(c3))
        elif kind == 'bee':
            d.ellipse((0, H * .05, W * .95, H * .6), fill=(*rgb(c1), 200), outline=RGBA(c2), width=max(1, W // 14))
            d.ellipse((W * .15, H * .5, W * .8, H * .95), fill=(*rgb(c1), 200), outline=RGBA(c2), width=max(1, W // 14))
        elif kind == 'bat':
            pts = [(0, H * .1), (W, 0), (W * .85, H * .45), (W * .65, H * .35), (W * .55, H * .75), (W * .35, H * .55), (W * .2, H * .9), (0, H * .55)]
            d.polygon(pts, fill=RGBA(c1), outline=RGBA(c2))
        elif kind == 'kite':
            d.polygon([(0, H * .35), (W * .55, 0), (W, H * .45), (W * .45, H)], fill=RGBA(c1), outline=RGBA(c2), width=max(1, W // 14))
            d.line((W * .55, 0, W * .45, H), fill=RGBA(c2), width=max(1, W // 16)); d.line((0, H * .35, W, H * .45), fill=RGBA(c2), width=max(1, W // 16))
        elif kind == 'ray':
            d.polygon([(0, H * .4), (W * .7, 0), (W, H * .35), (W * .75, H * .8), (0, H * .7)], fill=RGBA(c1), outline=RGBA(c2))
            for i in range(5): d.ellipse((W * (.2 + i * .12), H * .4, W * (.24 + i * .12), H * .46), fill=RGBA(c3))
        elif kind == 'fan':
            for i in range(6):
                a = math.radians(-80 + i * 22)
                d.polygon([(0, H * .85), (W * .95 * math.cos(a) + 0, H * .85 + H * .8 * math.sin(a)), (W * .95 * math.cos(a + .3), H * .85 + H * .8 * math.sin(a + .3))], fill=RGBA(c1 if i % 2 else c2))
        elif kind == 'crystal':
            d.polygon([(0, H * .45), (W * .45, 0), (W * .6, H * .3), (W, H * .2), (W * .75, H * .6), (W * .9, H * .85), (W * .4, H * .75), (W * .15, H)], fill=RGBA(c1), outline=RGBA(c3))
            d.line((0, H * .45, W * .75, H * .6), fill=RGBA(c3), width=max(1, W // 14))
    return sprite(fn)

def wings(f, name, kind, c1, c2, c3=None, size=(6.0, 6.0), spread=22, light=None, flap=False):
    w, h = size; out = []
    ang = spread + (38 if flap else 0)
    for s in (-1, 1):
        sp = wing_shape(kind, c1, c2, c3)
        pn = {'south': sp if s > 0 else mirrored(sp), 'north': mirrored(sp) if s > 0 else sp}
        cx = s * (w / 2 + .3)
        out.append(f.mk('B', f'{name}_{s}', (cx, -.7, .2), (w, h, 0), pn, rot=('y', -s * ang, (s * .3, 0, .2)), light=light, shade=light is None))
    return out

def backpack(f, name, c, flap_c):
    return [f.mk('B', name + '_bag', (0, -1.2, .9), (4.4, 3.8, 2.4), {'*': fabric(c), 'up': fabric(flap_c)}),
            f.mk('B', name + '_flap', (0, 1.8, -.4), (4.6, .6, 3.0), fabric(flap_c, trim=GOLD)),
            f.mk('B', name + '_roll', (0, 2.4, 1.3), (5.2, 1.4, 1.4), fabric('#6f9a5a'))]

def jetpack(f, name):
    out = [f.mk('B', name + '_body', (0, -1.6, 1.0), (4.6, 4.0, 2.2), silver())]
    for s in (-1, 1):
        out.append(f.mk('B', f'{name}_t{s}', (s * 1.6, -2.4, 2.4), (1.6, 4.2, 1.6), metal('#e84a5f', .4)))
        out.append(f.mk('B', f'{name}_f{s}', (s * 1.6, -3.6, 2.4), (1.1, 1.2, 1.1), glow('#ffb347'), light=15, shade=False))
    return out

def balloon(f, name, c):
    return [f.mk('B', name + '_string', (0, 0, .6), (.15, 7.0, .15), solid('#ffffff')),
            f.mk('B', name + '_ball', (0, 6.8, .6), (3.6, 4.2, 3.6), {'*': layered(fabric(c, weave=False), lambda fc: fc.set(1, 1, '#ffffff'))}),
            f.mk('B', name + '_knot', (0, 6.4, .6), (.8, .5, .8), solid(shade(c, -.2)))]

def cape(f, name, c, inner, clasp=GOLD, emblem=None):
    """A draped quadruped cape: a mantle over the shoulders, a sheet along the back,
    side drapes that fall halfway down the flanks and a short flared tail flap."""
    (bx0, by0, bz0), (bx1, by1, bz1) = f.body_lo, f.body_hi
    w, h, d = bx1 - bx0, by1 - by0, bz1 - bz0
    t = .22; trim = shade(c, -.28) if clasp is None else clasp
    cloth = fabric(c, trim=trim); lining = fabric(inner)
    z0, z1 = bz0 + .9, bz1 + .15
    zc, zl = (z0 + z1) / 2, z1 - z0
    out = [box(name + '_back', (f.hx, by1 + .02, zc), (w + .7, t, zl), {'*': cloth, 'down': lining})]
    drop = min(h * .62, 3.4)
    for s_ in (-1, 1):
        x = f.hx + s_ * (w / 2 + .36)
        out.append(box(f'{name}_side{s_}', (x, by1 - drop + .1, zc + .25), (t, drop, zl - .6),
                       {'*': cloth, 'east' if s_ < 0 else 'west': lining}, rot=('z', -s_ * 9, (x, by1 + .1, zc))))
    flap = min(h * .5, 2.6)
    out.append(box(name + '_tail', (f.hx, by1 - flap + .1, z1 + .1), (w + .5, flap, t), {'*': cloth, 'north': lining},
                   rot=('x', -24, (f.hx, by1 + .1, z1 + .1))))
    out.append(box(name + '_mantle', (f.hx, by1 - .35, bz0 + .9), (w + 1.1, 1.0, 1.6), fabric(shade(c, -.08), trim=trim)))
    out.append(box(name + '_clasp', (f.hx, f.neck_y - 1.1, f.chest_z - .35), (1.3, 1.3, .35), metal(clasp or GOLD, .5)))
    if emblem:
        out.append(box(name + '_emblem', (f.hx, by1 + .26, zc + .6), (2.4, 0, 2.4), {'up': emblem}))
    return out

# ================================================================== CHARMS (slot 4)
def collar(f, name, band_c, charm_painter=None, charm_size=2.0, light=None, bell=False, bow=None):
    (bx0, by0, bz0), (bx1, by1, bz1) = f.body_lo, f.body_hi
    y = f.neck_y - .55
    out = [box(name + '_band', (f.hx, y, f.chest_z + 1.2), (bx1 - bx0 + .5, .8, 2.9), {'*': fabric(band_c), 'down': None, 'up': None})]
    cz = f.chest_z - .25
    if bell:
        out.append(box(name + '_bell', (f.hx, y - 1.4, cz - .2), (1.4, 1.4, 1.4), gold()))
    if charm_painter:
        out.append(box(name + '_charm', (f.hx, y - .15 - charm_size, cz - .05), (charm_size, charm_size, 0), {'north': charm_painter, 'south': mirrored(charm_painter)}, light=light, shade=light is None))
        out.append(box(name + '_ring', (f.hx, y - .25, cz), (.4, .4, .2), gold()))
    if bow:
        for s in (-1, 1):
            out.append(box(f'{name}_bow{s}', (f.hx + s * .9, y - .7, cz - .1), (1.6, 1.4, .5), felt(bow), rot=('z', s * 15, (f.hx, y - .1, cz - .1))))
        out.append(box(name + '_knot', (f.hx, y - .5, cz - .25), (.7, .8, .6), felt(shade(bow, -.1))))
    return out

def spr_acorn(d, W, H, ff):
    d.ellipse((W * .15, H * .3, W * .85, H * .98), fill=RGBA('#c9853d'))
    d.rectangle((W * .05, H * .22, W * .95, H * .45), fill=RGBA('#7a4e27'))
    d.rectangle((W * .45, 0, W * .55, H * .25), fill=RGBA('#5b3a1f'))
def spr_mushroom(d, W, H, ff):
    d.pieslice((0, 0, W - 1, H * 1.1), 180, 360, fill=RGBA('#e2403f'))
    d.rectangle((W * .35, H * .5, W * .65, H - 1), fill=RGBA('#f6eee2'))
    for x, y in ((.3, .2), (.62, .15), (.5, .36)): d.ellipse((W * x - 2, H * y - 2, W * x + 2, H * y + 2), fill=RGBA('#ffffff'))
def spr_compass(d, W, H, ff):
    d.ellipse((0, 0, W - 1, H - 1), fill=RGBA(GOLD)); d.ellipse((W * .14, H * .14, W * .86, H * .86), fill=RGBA('#f8f2df'))
    d.polygon([(W / 2, H * .18), (W * .58, H / 2), (W * .42, H / 2)], fill=RGBA('#d9364a')); d.polygon([(W / 2, H * .82), (W * .58, H / 2), (W * .42, H / 2)], fill=RGBA('#5b6b8c'))
def spr_flame(c1, c2):
    def fn(d, W, H, ff):
        d.polygon([(W * .5, 0), (W * .85, H * .45), (W * .8, H * .8), (W * .5, H), (W * .2, H * .8), (W * .15, H * .45), (W * .35, H * .3)], fill=RGBA(c1))
        d.polygon([(W * .5, H * .35), (W * .68, H * .65), (W * .5, H * .92), (W * .32, H * .65)], fill=RGBA(c2))
    return sprite(fn)
def spr_key(d, W, H, ff):
    d.rectangle((W * .15, 0, W * .85, H * .55), fill=RGBA('#fbfbf8'), outline=RGBA('#2b2d42'))
    for i in range(3): d.rectangle((W * (.22 + i * .22), 0, W * (.32 + i * .22), H * .32), fill=RGBA('#2b2d42'))
    d.rectangle((W * .15, H * .55, W * .85, H - 1), fill=RGBA('#fbfbf8'), outline=RGBA('#2b2d42'))
def spr_fish(d, W, H, ff):
    d.ellipse((0, H * .25, W * .75, H * .75), fill=RGBA('#ff9b42')); d.polygon([(W * .65, H / 2), (W, H * .2), (W, H * .8)], fill=RGBA('#ff7a1a'))
    d.ellipse((W * .15, H * .38, W * .25, H * .48), fill=RGBA('#2b2d42'))
def spr_lantern(d, W, H, ff):
    d.rectangle((W * .3, 0, W * .7, H * .12), fill=RGBA('#5b3a1f'))
    d.rounded_rectangle((W * .12, H * .12, W * .88, H * .9), radius=W * .2, fill=RGBA('#ffcf5a'), outline=RGBA('#c1462e'), width=max(1, W // 8))
    d.rectangle((W * .3, H * .9, W * .7, H - 1), fill=RGBA('#5b3a1f'))
def spr_leaf(d, W, H, ff):
    d.ellipse((W * .1, 0, W * .9, H * .9), fill=RGBA('#7cc35a')); d.line((W / 2, H * .1, W / 2, H - 1), fill=RGBA('#4a8f37'), width=max(1, W // 8))
def spr_oak(d, W, H, ff):
    spr_acorn(d, W, H, ff)
def spr_shooting(d, W, H, ff):
    for i in range(3): d.line((0, H * (.55 + i * .12), W * .55, H * (.3 + i * .1)), fill=RGBA(['#ff8bd1', '#ffd36b', '#7fd6ff'][i]), width=max(1, H // 10))
    d.polygon(star_pts(W * .68, H * .32, W * .32, W * .14), fill=RGBA('#ffe27a'), outline=RGBA('#e0a92b'))
def spr_medal(d, W, H, ff):
    d.polygon([(W * .2, 0), (W * .45, 0), (W * .5, H * .4), (W * .55, 0), (W * .8, 0), (W * .62, H * .45), (W * .38, H * .45)], fill=RGBA('#4a7bd6'))
    d.ellipse((W * .18, H * .38, W * .82, H - 1), fill=RGBA(GOLD), outline=RGBA('#c08a1e'))
    d.polygon(star_pts(W * .5, H * .7, W * .18, W * .08), fill=RGBA('#fff1b8'))
def spr_lumi(d, W, H, ff):
    d.polygon(heart_pts(W / 2, H / 2, min(W, H) * .98), fill=RGBA('#9ff4ff'), outline=RGBA('#3fb6d9'))
    d.ellipse((W * .3, H * .3, W * .45, H * .45), fill=RGBA('#ffffff'))

# ================================================================== CATALOG
# id -> (name, slot, builder(fit, flap) -> boxes)
def _cat():
    C = {}
    def add(i, name, slot, fn): C[i] = (name, slot, fn)
    # ---- original 81 ids (names kept, a few retitled)
    add(0, 'Starlight hat', 0, lambda f, fl: cone_hat(f, 'w0', '#2c2f6b', trim='#f2c14e', stars='#ffe27a'))
    add(1, 'Moon shades', 1, lambda f, fl: glasses(f, 'w1', '#1b1d2b', '#2e3560', 'moon'))
    add(2, 'Berry jacket', 2, lambda f, fl: coat(f, 'w2', '#b8285b', trim='#ffd1e0', buttons=GOLD, collar='#ffd1e0'))
    add(3, 'Firefly wings', 3, lambda f, fl: wings(f, 'w3', 'bee', '#e9fbff', '#9ee86a', size=(5, 5), light=12, flap=fl))
    add(4, 'Daisy', 4, lambda f, fl: collar(f, 'w4', '#6fae4a', spr_flower('#ffffff', '#ffd54a', 8), 2.4))
    add(5, 'Emerald crown', 0, lambda f, fl: crown_ring(f, 'w5', GOLD, '#2ecc71'))
    add(6, 'Toadstool cap', 0, lambda f, fl: mushroom_cap(f, 'w6', '#d9363e', '#fff7ec'))
    add(7, 'Sun halo', 0, lambda f, fl: halo(f, 'w7', '#ffd54a'))
    add(8, 'Rose lenses', 1, lambda f, fl: glasses(f, 'w8', '#d9a066', '#ffc2d4', 'round', 2.0))
    add(9, 'Winter coat', 2, lambda f, fl: coat(f, 'w9', '#3d6fb6', trim='#ffffff', fur_trim='#fbfbf8', collar='#fbfbf8', zip_=SILVER))
    add(10, 'Orchid wings', 3, lambda f, fl: wings(f, 'w10', 'butterfly', '#c77dff', '#ff9ad5', '#fff0fb', flap=fl))
    add(13, 'Tiny sprout', 0, lambda f, fl: sprout(f, 'w13'))
    add(14, 'Bumble wings', 3, lambda f, fl: wings(f, 'w14', 'bee', '#d8f3ff', '#6c90a8', size=(4.6, 4.6), flap=fl))
    add(16, 'Geode crown', 0, lambda f, fl: crown_ring(f, 'w16', '#9a6cdb', '#e6c8ff', spikes=4, light=9))
    add(17, 'Glacier wings', 3, lambda f, fl: wings(f, 'w17', 'crystal', '#a8e6ff', '#5fb7e8', '#ffffff', flap=fl, light=8))
    add(19, 'Lotus bonnet', 0, lambda f, fl: bonnet(f, 'w19', '#fff4f8', '#ff9ac4'))
    add(20, 'Starweaver robes', 2, lambda f, fl: coat(f, 'w20', '#2c2f6b', trim=GOLD, pattern=stars_pattern('#ffe27a'), cape='#3c2f7d', length=1.15))
    add(21, 'Greenwood ranger', 2, lambda f, fl: coat(f, 'w21', '#4f7a3a', trim='#8a5a33', pattern=leaves_pattern('#7cb35a'), belt='#6b4423', hood='#3f6b2f'))
    add(22, 'Harbor sailor', 2, lambda f, fl: coat(f, 'w22', '#ffffff', trim='#24408e', collar='#24408e', pattern=chevrons('#24408e'), buttons=GOLD))
    add(23, 'Feathered cap', 0, lambda f, fl: hat_brim(f, 'w23', '#3f7a52', band_c='#c9a227', crown=(5.0, 2.0, 4.6), brim=(7.2, .45, 6.6), extra=[f.mk('H', 'w23_feather', (2.4, .6, .6), (.5, 4.4, 1.6), fabric('#e2403f', weave=False), rot=('z', -28, (2.4, .6, .6)))]))
    add(24, 'Sundae crown', 0, lambda f, fl: [f.mk('H', 'w24_cone', (0, -.2, 0), (5.4, 1.8, 5.4), wood('#d9a05b', planks=2)), f.mk('H', 'w24_scoop', (0, 1.4, 0), (5.8, 2.2, 5.8), fabric('#ffb3cf', weave=False)), f.mk('H', 'w24_scoop2', (0, 3.4, 0), (4.6, 1.8, 4.6), fabric('#fff2d6', weave=False)), f.mk('H', 'w24_cherry', (0, 5.0, 0), (1.4, 1.4, 1.4), gem('#e2253f'))])
    add(25, 'Sailor cap', 0, lambda f, fl: sailor(f, 'w25'))
    add(26, 'Forest antlers', 0, lambda f, fl: antlers(f, 'w26', '#8a6a4a', '#f6eee2'))
    add(27, 'Astral tiara', 0, lambda f, fl: tiara(f, 'w27', '#dfe8ff', '#7fd6ff'))
    add(28, 'Pumpkin grin', 1, lambda f, fl: mask(f, 'w28', sprite(pumpkin_mask), w=7.4, h=4.0, y=-2.2))
    add(29, 'Mint whiskers', 1, lambda f, fl: mask(f, 'w29', sprite(whiskers), w=9.0, h=2.4, y=-3.6))
    add(30, 'Owl mask', 1, lambda f, fl: mask(f, 'w30', sprite(owl_mask), w=7.8, h=3.6, y=-2.0))
    add(31, 'Night guard', 1, lambda f, fl: mask(f, 'w31', sprite(guard_visor), w=7.6, h=2.8, y=-1.5))
    add(32, 'Rescue vest', 2, lambda f, fl: coat(f, 'w32', '#ff7a1a', trim='#ffe27a', pattern=lambda fc: [fc.set(x, fc.h // 2, '#f2f2f2') for x in range(fc.w)] if fc.dir in ('east', 'west', 'north', 'south') else None, length=.8))
    add(33, 'Trail pack', 2, lambda f, fl: backpack(f, 'w33', '#b8733d', '#8a5a33'))
    add(34, 'Comet cape', 2, lambda f, fl: cape(f, 'w34', '#2b3a8f', '#7fd6ff', clasp='#bfe9ff', emblem=sprite(lambda d, W, H, ff: d.polygon(star_pts(W/2, H/2, W*.48, W*.2), fill=RGBA('#ffe27a')))))
    add(35, 'Night armor', 2, lambda f, fl: coat(f, 'w35', '#5a6375', trim='#9aa6bb', pattern=armor_plates('#5a6375'), buttons='#c7d0e0'))
    add(36, 'Ember wings', 3, lambda f, fl: wings(f, 'w36', 'feather', '#ff7a1a', '#ffd36b', '#ffe9a8', flap=fl, light=10))
    add(37, 'Jade wings', 3, lambda f, fl: wings(f, 'w37', 'feather', '#3fb68a', '#1f7a5c', '#a8f0cf', flap=fl))
    add(38, 'Dusk wings', 3, lambda f, fl: wings(f, 'w38', 'bat', '#3b2a56', '#22183a', flap=fl))
    add(39, 'Aurora wings', 3, lambda f, fl: wings(f, 'w39', 'butterfly', '#6be4ff', '#a78bfa', '#d6fff4', flap=fl, light=9))
    add(40, 'Heart pin', 4, lambda f, fl: collar(f, 'w40', '#e2405e', spr_heart('#ff5d7d'), 2.0))
    add(41, 'Sky bow', 4, lambda f, fl: collar(f, 'w41', '#7fc4ff', bow='#7fc4ff'))
    add(42, 'Sprout pin', 4, lambda f, fl: collar(f, 'w42', '#6fae4a', sprite(spr_leaf), 1.8))
    add(43, 'Star brooch', 4, lambda f, fl: collar(f, 'w43', '#2c2f6b', spr_star('#ffe27a'), 2.2, light=10))
    add(48, 'Acorn clasp', 4, lambda f, fl: collar(f, 'w48', '#8a5a33', sprite(spr_acorn), 2.0))
    add(49, 'Honeybee suit', 2, lambda f, fl: coat(f, 'w49', '#ffcf2e', trim='#2b2524', pattern=bee_stripes(), hood='#ffcf2e'))
    add(50, 'Mushroom pin', 4, lambda f, fl: collar(f, 'w50', '#d9363e', sprite(spr_mushroom), 2.0))
    add(51, 'Captain’s compass', 4, lambda f, fl: collar(f, 'w51', '#24408e', sprite(spr_compass), 2.2))
    add(52, 'Polar parka', 2, lambda f, fl: coat(f, 'w52', '#e84a5f', fur_trim='#fbfbf8', collar='#fbfbf8', zip_=SILVER, hood='#fbfbf8'))
    add(53, 'Pixel glints', 1, lambda f, fl: glasses(f, 'w53', INK, INK, 'pixel', 2.0))
    add(54, 'Lotus gown', 2, lambda f, fl: coat(f, 'w54', '#ffd6ea', trim='#ff9ac4', pattern=leaves_pattern('#ffffff'), length=1.2, collar='#ffffff'))
    add(57, 'Rootkeeper mantle', 2, lambda f, fl: cape(f, 'w57', '#3e5a2e', '#8a6a4a', clasp='#7cc35a'))
    add(60, 'Vinyl DJ', 0, lambda f, fl: headphones(f, 'w60', '#2b2d42', '#ff5d8f', '#7fd6ff'))
    add(61, 'Strawberry', 0, lambda f, fl: strawberry(f, 'w61'))
    add(62, 'Bamboo hat', 0, lambda f, fl: bamboo_hat(f, 'w62'))
    add(63, 'Cloud nine', 0, lambda f, fl: cloud_hat(f, 'w63'))
    add(64, 'Sunflower', 0, lambda f, fl: sunflower(f, 'w64'))
    add(65, 'Sugar chef', 0, lambda f, fl: chef_hat(f, 'w65'))
    add(66, 'Peacock', 0, lambda f, fl: peacock(f, 'w66'))
    add(67, 'Rosebud', 0, lambda f, fl: rose(f, 'w67'))
    add(68, 'Shooting star', 4, lambda f, fl: collar(f, 'w68', '#2c2f6b', sprite(spr_shooting), 2.6, light=11))
    add(69, 'Blue flame', 4, lambda f, fl: collar(f, 'w69', '#24408e', spr_flame('#4fb6ff', '#e8fbff'), 2.2, light=15))
    add(70, 'Piano key', 4, lambda f, fl: collar(f, 'w70', INK, sprite(spr_key), 2.0))
    add(71, 'Lucky fish', 4, lambda f, fl: collar(f, 'w71', '#3fa9d6', sprite(spr_fish), 2.4))
    add(72, 'Phoenix wings', 3, lambda f, fl: wings(f, 'w72', 'feather', '#ff4b2b', '#ffb347', '#ffe27a', size=(7, 6.4), flap=fl, light=13))
    add(73, 'Petal fan', 3, lambda f, fl: wings(f, 'w73', 'fan', '#ff9ac4', '#ffe0ef', flap=fl))
    add(74, 'Kite sails', 3, lambda f, fl: wings(f, 'w74', 'kite', '#ffcf2e', '#d63a3a', flap=fl))
    add(75, 'Stingray', 3, lambda f, fl: wings(f, 'w75', 'ray', '#3b6fb6', '#1f3f78', '#9fd8ff', flap=fl))
    add(76, 'Lumi heart', 4, lambda f, fl: collar(f, 'w76', '#3fb6d9', sprite(spr_lumi), 2.2, light=14))
    add(77, 'Lumi crown', 0, lambda f, fl: crown_ring(f, 'w77', '#9ff4ff', '#ffffff', spikes=5, light=13))
    add(78, 'Moon moth', 3, lambda f, fl: wings(f, 'w78', 'butterfly', '#d6f5c9', '#a7e0c2', '#ffe27a', flap=fl, light=8))
    add(79, 'Wish lantern', 4, lambda f, fl: collar(f, 'w79', '#c1462e', sprite(spr_lantern), 2.2, light=14))
    add(80, 'Briar crown', 0, lambda f, fl: crown_ring(f, 'w80', '#5b7a3a', '#e2405e', spikes=7))
    # ---- new pieces (81+)
    add(81, 'Pompom beanie', 0, lambda f, fl: beanie(f, 'w81', '#ff6b6b', '#ffffff'))
    add(82, 'Party hat', 0, lambda f, fl: party_hat(f, 'w82'))
    add(83, 'Pirate tricorn', 0, lambda f, fl: tricorn(f, 'w83'))
    add(84, 'Viking helm', 0, lambda f, fl: viking(f, 'w84'))
    add(85, 'Cowboy hat', 0, lambda f, fl: cowboy(f, 'w85'))
    add(86, 'Top hat', 0, lambda f, fl: top_hat(f, 'w86'))
    add(87, 'Detective cap', 0, lambda f, fl: detective(f, 'w87'))
    add(88, 'Bunny band', 0, lambda f, fl: bunny_band(f, 'w88'))
    add(89, 'Witch hat', 0, lambda f, fl: witch(f, 'w89'))
    add(90, 'Flower crown', 0, lambda f, fl: flower_crown(f, 'w90', ['#ff9ac4', '#ffffff', '#ffd54a', '#b79af0']))
    add(91, 'Heart glasses', 1, lambda f, fl: glasses(f, 'w91', '#ff3f7f', '#ff8fb5', 'heart', 2.3))
    add(92, 'Star glasses', 1, lambda f, fl: glasses(f, 'w92', '#f2b01e', '#fff1a8', 'star', 2.4))
    add(93, 'Scholar specs', 1, lambda f, fl: glasses(f, 'w93', '#8a6a3a', '#e8f6ff', 'round', 1.9))
    add(94, 'Monocle', 1, lambda f, fl: monocle(f, 'w94'))
    add(95, 'Ski goggles', 1, lambda f, fl: ski_goggles(f, 'w95'))
    add(96, 'Heart cheeks', 1, lambda f, fl: heart_cheeks(f, 'w96'))
    add(97, 'Cozy hoodie', 2, lambda f, fl: coat(f, 'w97', '#7d8fd6', trim='#5d6db6', hood='#7d8fd6', zip_=SILVER))
    add(98, 'Hero cape', 2, lambda f, fl: cape(f, 'w98', '#d6283f', '#ffd54a', emblem=sprite(lambda d, W, H, ff: d.polygon(heart_pts(W/2, H/2, W*.95), fill=RGBA('#ffd54a')))))
    add(99, 'Knight armor', 2, lambda f, fl: coat(f, 'w99', '#c7d0e0', trim='#8a96ad', pattern=armor_plates('#c7d0e0'), belt='#6b4423', cape='#2b4aa0'))
    add(100, 'Raincoat', 2, lambda f, fl: coat(f, 'w100', '#ffd23a', trim='#e0a92b', buttons='#2b2d42', hood='#ffd23a'))
    add(101, 'Plaid flannel', 2, lambda f, fl: coat(f, 'w101', '#c23b3b', pattern=plaid('#c23b3b', '#2b2d42'), buttons='#f6eee2', collar='#c23b3b'))
    add(102, 'Tuxedo', 2, lambda f, fl: coat(f, 'w102', '#22222c', buttons='#f6f6f6', collar='#ffffff') + collar(f, 'w102c', '#22222c', bow='#b3263a'))
    add(103, 'Explorer backpack', 3, lambda f, fl: backpack(f, 'w103', '#4f7a3a', '#8a5a33'))
    add(104, 'Rocket jetpack', 3, lambda f, fl: jetpack(f, 'w104'))
    add(105, 'Angel wings', 3, lambda f, fl: wings(f, 'w105', 'feather', '#ffffff', '#d9e6f2', '#ffffff', size=(6.6, 6.2), flap=fl, light=10))
    add(106, 'Dragon wings', 3, lambda f, fl: wings(f, 'w106', 'bat', '#3fa36b', '#1f5f3c', size=(7, 6), flap=fl))
    add(107, 'Party balloon', 3, lambda f, fl: balloon(f, 'w107', '#ff5d8f'))
    add(108, 'Bell collar', 4, lambda f, fl: collar(f, 'w108', '#d6283f', bell=True))
    add(109, 'Champion medal', 4, lambda f, fl: collar(f, 'w109', '#4a7bd6', sprite(spr_medal), 2.6))
    add(110, 'Polka bowtie', 4, lambda f, fl: collar(f, 'w110', '#ff9ac4', bow='#ff6fae'))
    return C
CATALOG = _cat()
# Trails (slot 5) keep their particle code in the plugin; only menu icons are generated.
TRAILS = {11: 'Petal trail', 12: 'Soul trail', 15: 'Spore trail', 18: 'Stardust trail', 44: 'Honey sparks', 45: 'Sea mist', 46: 'Moon dust',
          47: 'Northern lights', 55: 'Melody trail', 56: 'Halo mist', 58: 'Runes of Ink', 59: 'Mirage trail'}

