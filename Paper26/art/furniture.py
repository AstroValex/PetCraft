"""PetCraft home furniture: one textured model per piece (plus light/growth states).

Local space is in blocks: x right, y up from the floor, z toward the room (front = +z).
Each piece is centred on its footprint. Wide pieces (3x1) and rugs use the same units;
rugs are authored at quarter size and scaled up by the display.
"""
from __future__ import annotations
import math, json
from pathlib import Path
from PIL import Image, ImageDraw
from .core import *

# ------------------------------------------------------------------ palette
OAK, BIRCH, SPRUCE, DARK, CHERRY, WALNUT, MANGROVE, ACACIA, BAMBOO, WARPED = (
    '#b8945f', '#dcc896', '#7d5a39', '#4f3622', '#e2a29a', '#6e4b34', '#8a4038', '#c06c3c', '#d9c46a', '#3b8f86')
CREAM, LINEN, ROSE, SAGE, SKY, LILAC, HONEY, MINT, NAVY, BERRY, CORAL = (
    '#f6eedc', '#e9dfcb', '#e98aa3', '#9dbf8a', '#8fc8ec', '#b9a2e8', '#f2b84b', '#9fe0c4', '#33406e', '#b8285b', '#ff8a6b')
GOLD, BRASS, COPPER, IRON, BLACK, WHITE = '#f2c14e', '#d9a441', '#d07a4a', '#b9c0c9', '#2a2a33', '#fbfbf8'

def U(v): return v * 16

class F:
    """Furniture builder in block units, front toward +z, footprint centred on x=z=0."""
    def __init__(self, name):
        self.name = name; self.boxes = []
    def add(self, nm, x, y, z, w, h, d, paint, rot=None, **kw):
        if not isinstance(paint, dict): paint = {'*': paint}
        r = None
        if rot:
            ax, ang = rot[0], rot[1]
            ox, oy, oz = rot[2] if len(rot) > 2 else (x, y, z)
            r = (ax, ang, (8 + U(ox), U(oy), 8 + U(oz)))
        b = Box(nm, (8 + U(x - w / 2), U(y), 8 + U(z - d / 2)), (8 + U(x + w / 2), U(y + h), 8 + U(z + d / 2)), paint, r, **kw)
        self.boxes.append(b); return b
    def panel(self, nm, x, y, z, w, h, painter, back=None, axis='z', **kw):
        """Zero-thickness picture facing +z (or +x)."""
        if axis == 'z':
            return self.add(nm, x, y, z, w, h, 0, {'south': painter, 'north': back or mirrored(painter)}, **kw)
        return self.add(nm, x, y, z, 0, h, w, {'east': painter, 'west': back or mirrored(painter)}, **kw)
    def model(self, scale=1.0):
        m = Model(self.name); m.add(self.boxes)
        return m

# ------------------------------------------------------------------ materials
def plank(c, vertical=False): return wood(c, planks=4, vertical=vertical)
def cushion(c, tuft=True, piping=None):
    piping = piping or shade(c, -.18)
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                k = .10 if f.dir == 'up' else (-.20 if f.dir == 'down' else -.04 - .10 * y / max(1, f.h))
                if f.dir == 'up':
                    dx, dy = min(x, f.w - 1 - x), min(y, f.h - 1 - y)
                    k += .05 * min(1, min(dx, dy) / 3)
                col = shade(c, k)
                if (x + 2 * y) % 5 == 0: col = shade(col, -.025)
                f.set(x, y, col)
        if f.dir != 'down':
            for x in range(f.w): f.set(x, 0, shade(piping, .05))
            if f.dir != 'up':
                for x in range(f.w): f.set(x, f.h - 1, piping)
        if tuft and f.dir == 'up' and f.w > 8 and f.h > 6:
            for tx in range(f.w // 6, f.w, max(4, f.w // 3)):
                for ty in range(f.h // 3, f.h, max(4, f.h // 2)):
                    f.set(tx, ty, shade(c, -.28)); f.set(tx + 1, ty, shade(c, -.15))
    return p
def ceramic(c, band=None):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                t = x / max(1, f.w - 1)
                k = .25 * (1 - abs(t - .32) * 2.2) if f.dir not in ('up', 'down') else (.1 if f.dir == 'up' else -.3)
                f.set(x, y, shade(c, max(-.25, k)))
        if band and f.dir not in ('up', 'down'):
            yb = f.h // 3
            for x in range(f.w):
                f.set(x, yb, band); f.set(x, yb + 1, shade(band, -.15))
    return p
def glass(c='#cfeeff', a=110):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                streak = (x - y) % 7 == 0 or (x - y) % 7 == 1
                f.img.putpixel((f.ox + x, f.oy + y), (*shade(c, .4 if streak else 0), 200 if streak else a))
        for x in range(f.w):
            f.img.putpixel((f.ox + x, f.oy), (*shade(c, -.2), 230))
    return p
def leaves(c, flowers=None, density=.55):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                if f.rnd.random() < density + .25:
                    k = -.18 if (x + y * 3) % 5 == 0 else (.08 if f.rnd.random() < .2 else 0)
                    if f.dir == 'down': k -= .2
                    f.set(x, y, jitter(shade(c, k), f.rnd, .05))
        if flowers:
            for i in range(max(1, f.w * f.h // 14)):
                x, y = f.rnd.randrange(f.w), f.rnd.randrange(f.h)
                f.set(x, y, flowers); f.set(x + 1, y, shade(flowers, -.15))
    return p
def lampshade(c, on=True):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                k = (.35 - .25 * abs(y / max(1, f.h - 1) - .4)) if on else -.18
                if x % 4 == 0: k -= .05
                f.set(x, y, shade(c, k))
    return p
def bulb(c, on=True): return glow(c) if on else solid(shade(c, -.45))
def books(f: Face):
    cols = ['#c0392b', '#2e86c1', '#27ae60', '#f1c40f', '#8e44ad', '#e67e22', '#16a085', '#d35400', '#7f8c8d']
    x = 0
    while x < f.w:
        bw = f.rnd.choice((1, 2, 2, 3)); c = f.rnd.choice(cols); top = f.rnd.randrange(0, max(1, f.h // 4))
        for xx in range(x, min(f.w, x + bw)):
            for y in range(top, f.h): f.set(xx, y, shade(c, -.1 if xx == x else 0))
            f.set(xx, top + 1, shade(c, .35))
        x += bw
def tile(c1, c2, n=4):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                f.set(x, y, c1 if ((x // n) + (y // n)) % 2 == 0 else c2)
    return p
def drawer_front(c, knob=BRASS, rows=2):
    def p(f: Face):
        wood(c, grain=True)(f)
        if f.dir in ('south',):
            for r in range(rows):
                y0 = round(f.h * r / rows); y1 = round(f.h * (r + 1) / rows) - 1
                for x in range(f.w): f.set(x, y1, shade(c, -.3))
                for y in range(y0, y1): f.set(0, y, shade(c, -.2)); f.set(f.w - 1, y, shade(c, -.2))
                ky = (y0 + y1) // 2; kx = f.w // 2
                f.set(kx, ky, knob); f.set(kx - 1, ky, knob)
    return p
def soil(f: Face):
    for y in range(f.h):
        for x in range(f.w): f.set(x, y, jitter('#5b3d2a', f.rnd, .1))

# ------------------------------------------------------------------ scenes for paintings / TV
def scene(kind, W, H, t=0.0):
    """Paint a little landscape into an RGBA image (pixel art, flat colour bands)."""
    im = Image.new('RGBA', (W, H)); d = ImageDraw.Draw(im)
    def grad(c1, c2, y0, y1):
        for y in range(y0, y1):
            d.line((0, y, W, y), fill=(*mix(c1, c2, (y - y0) / max(1, y1 - y0 - 1)), 255))
    if kind == 'dusk':
        grad('#2b2d6b', '#ff8a5b', 0, int(H * .6)); d.ellipse((W * .58, H * .38, W * .78, H * .62), fill=(*rgb('#ffd27a'), 255))
        grad('#3b5ea8', '#1d2b55', int(H * .6), H)
        for i in range(6): d.line((W * .55, H * (.64 + i * .05), W * .82, H * (.64 + i * .05)), fill=(*rgb('#ffb36b'), 255))
        d.polygon([(W * .15, H * .62), (W * .3, H * .62), (W * .26, H * .7), (W * .19, H * .7)], fill=(*rgb('#4a2e2a'), 255)); d.line((W * .225, H * .4, W * .225, H * .62), fill=(*rgb('#4a2e2a'), 255))
        d.polygon([(W * .23, H * .42), (W * .32, H * .58), (W * .23, H * .58)], fill=(*rgb('#fbeed8'), 255))
    elif kind == 'blossom':
        grad('#1c2251', '#5b4a9c', 0, H); d.ellipse((W * .6, H * .1, W * .85, H * .45), fill=(*rgb('#fff3d1'), 255))
        d.rectangle((W * .2, H * .55, W * .26, H), fill=(*rgb('#4a2e2a'), 255))
        for i in range(16):
            x, y = W * (.05 + (i * 37 % 40) / 100), H * (.2 + (i * 23 % 40) / 100)
            d.ellipse((x, y, x + W * .1, y + W * .08), fill=(*rgb(['#ffb3cf', '#ff8fbf', '#ffd6e8'][i % 3]), 255))
        grad('#2d2a5c', '#191838', int(H * .85), H)
    elif kind == 'pine':
        grad('#8fd0ff', '#e2f4ff', 0, int(H * .55))
        d.polygon([(0, H * .55), (W * .3, H * .2), (W * .55, H * .55)], fill=(*rgb('#9ab0c8'), 255)); d.polygon([(W * .2, H * .32), (W * .3, H * .2), (W * .38, H * .32)], fill=(*rgb('#ffffff'), 255))
        d.polygon([(W * .4, H * .55), (W * .72, H * .15), (W, H * .55)], fill=(*rgb('#7f97b3'), 255)); d.polygon([(W * .62, H * .28), (W * .72, H * .15), (W * .8, H * .28)], fill=(*rgb('#ffffff'), 255))
        grad('#5f9c4f', '#3b6e35', int(H * .55), H)
        for i in range(7):
            x = W * (.05 + i * .14); d.polygon([(x, H * .9), (x + W * .06, H * .55), (x + W * .12, H * .9)], fill=(*rgb('#24502f'), 255))
    elif kind == 'lagoon':
        # balloon festival: warm sky, rolling hills, two striped hot-air balloons
        grad('#8fd3ff', '#fff0d6', 0, int(H * .7))
        for x0, y0, c in ((-.2, .55, '#9fd37a'), (.35, .6, '#7fbf62'), (.0, .72, '#5fa34f'), (.55, .75, '#4f9445')):
            d.ellipse((W * x0, H * y0, W * (x0 + .9), H * (y0 + .6)), fill=(*rgb(c), 255))
        for bx, by, r, cols in ((.3, .2, .12, ('#ff6f6f', '#ffd166')), (.68, .32, .08, ('#6fb7ff', '#ffffff'))):
            cx, cy, rr = W * bx, H * by, W * r
            for k in range(6):
                d.pieslice((cx - rr, cy - rr, cx + rr, cy + rr), 180 + k * 30, 210 + k * 30, fill=(*rgb(cols[k % 2]), 255))
            d.ellipse((cx - rr, cy - rr * .35, cx + rr, cy + rr * .35), fill=(*rgb(cols[0]), 255))
            d.polygon([(cx - rr, cy), (cx + rr, cy), (cx + rr * .3, cy + rr * 1.1), (cx - rr * .3, cy + rr * 1.1)], fill=(*rgb(cols[1]), 255))
            d.rectangle((cx - rr * .25, cy + rr * 1.3, cx + rr * .25, cy + rr * 1.6), fill=(*rgb('#8a5a33'), 255))
    elif kind == 'alpine':
        grad('#b9d9ff', '#f0f7ff', 0, H)
        for x0, top, c in ((0, .25, '#7f8fb0'), (.35, .1, '#6d7ea3'), (.65, .3, '#8a9bbb')):
            d.polygon([(W * x0 - W * .2, H * .8), (W * (x0 + .15), H * top), (W * (x0 + .5), H * .8)], fill=(*rgb(c), 255))
            d.polygon([(W * (x0 + .08), H * (top + .12)), (W * (x0 + .15), H * top), (W * (x0 + .22), H * (top + .12))], fill=(*rgb('#ffffff'), 255))
        grad('#a8d08a', '#6fa85a', int(H * .8), H)
    elif kind == 'dawn':
        grad('#ffd1a8', '#ffeede', 0, int(H * .7)); d.ellipse((W * .4, H * .5, W * .6, H * .9), fill=(*rgb('#ff9a5b'), 255))
        grad('#f6b7a3', '#e58aa0', int(H * .7), H)
        for i in range(4): d.arc((W * (.1 + i * .2), H * .2, W * (.16 + i * .2), H * .3), 200, 340, fill=(*rgb('#5b4a6b'), 255))
    elif kind == 'tv':
        # animated "Nature channel": waves move, a boat bobs and a fish leaps
        grad('#5fb3ff', '#ffd9a8', 0, int(H * .55))
        d.ellipse((W * .7, H * .12, W * .85, H * .38), fill=(*rgb('#fff1b0'), 255))
        for i, (x, y) in enumerate(((.1, .15), (.35, .08), (.55, .2))):
            cx = (W * x + t * W * .25) % (W * 1.2) - W * .1
            d.ellipse((cx, H * y, cx + W * .16, H * (y + .08)), fill=(255, 255, 255, 255)); d.ellipse((cx + W * .05, H * (y - .04), cx + W * .13, H * (y + .05)), fill=(255, 255, 255, 255))
        grad('#2f8fd6', '#185a9c', int(H * .55), H)
        for i in range(10):
            x = (W * i / 8 + t * W * .5) % W; y = H * (.6 + (i % 4) * .1)
            d.line((x, y, x + W * .06, y), fill=(*rgb('#bfe8ff'), 255))
        bx = W * (.15 + .5 * t); by = H * (.5 + .02 * math.sin(t * 2 * math.pi * 2))
        d.polygon([(bx, by), (bx + W * .14, by), (bx + W * .11, by + H * .07), (bx + W * .03, by + H * .07)], fill=(*rgb('#8a4b2a'), 255))
        d.line((bx + W * .07, by, bx + W * .07, by - H * .2), fill=(*rgb('#4a2e2a'), 255))
        d.polygon([(bx + W * .075, by - H * .19), (bx + W * .13, by - H * .03), (bx + W * .075, by - H * .03)], fill=(255, 255, 255, 255))
        ph = (t * 3) % 1
        if ph < .5:
            fx = W * (.62 + .2 * ph); fy = H * (.62 - .35 * math.sin(ph * 2 * math.pi))
            d.ellipse((fx, fy, fx + W * .07, fy + H * .06), fill=(*rgb('#ff9b42'), 255))

    elif kind == 'tv_aquarium':
        grad('#14476b','#0c2445',0,H)
        for j in range(9):
            x=W*j/8
            d.line([(x+W*.025*math.sin(t*math.tau+y*.07+j),y) for y in range(int(H*.65),H)],fill=rgb('#357e7c'),width=max(2,W//55))
        for j,c in enumerate(('#ffca73','#65e0d2','#d2b4ff','#ff9aad')):
            x=W*((j*.28+t*(.32+.07*j))%1.25-.12);y=H*(.24+j*.14+.035*math.sin(t*math.tau+j))
            r=W*.055
            d.ellipse((x-r,y-r*.55,x+r,y+r*.55),fill=c)
            d.polygon([(x-r,y),(x-r*1.8,y-r*.5),(x-r*1.8,y+r*.5)],fill=c)
            d.ellipse((x+r*.42,y-r*.13,x+r*.60,y+r*.05),fill='#182d45')
        for j in range(8):
            y=H*((j*.17-t)%1);x=W*(.08+j*.12)
            d.ellipse((x,y,x+W*.019,y+W*.019),outline='#9df2ff')
    elif kind == 'tv_cosmos':
        grad('#18132f','#47376c',0,H)
        for j in range(36):
            x=(j*37%101)*W/100;y=(j*53%97)*H/97
            r=W*(.003+.006*(.5+.5*math.sin(t*math.tau+j)))
            d.ellipse((x-r,y-r,x+r,y+r),fill='#eaf1ff')
        cx=W*.57;cy=H*.48;r=H*.27
        d.ellipse((cx-r,cy-r,cx+r,cy+r),fill='#b889e4')
        d.ellipse((cx-r*.75,cy-r*.75,cx+r,cy+r),fill='#c8a9f2')
        d.ellipse((cx-r*1.65,cy-r*.28,cx+r*1.65,cy+r*.28),outline='#f9d48c',width=max(2,W//48))
        a=t*math.tau;xx=cx+r*1.5*math.cos(a);yy=cy+r*.52*math.sin(a)
        d.ellipse((xx-r*.13,yy-r*.13,xx+r*.13,yy+r*.13),fill='#ecffd6')
    elif kind == 'tv_dream':
        grad('#b799e8','#ffd4b5',0,H)
        for j in range(3):
            y=H*(.66+j*.12);d.ellipse((-W*.25+j*W*.31,y,W*.74+j*W*.31,H*1.5),fill=['#82b5bf','#6d99ab','#4b728d'][j])
        for j in range(5):
            x=W*(.1+j*.205);y=H*(.53+.06*math.sin(t*math.tau+j));r=W*(.065+(j%2)*.025)
            d.rectangle((x-r*.20,y,x+r*.20,y+r*.8),fill='#f7e5cf')
            d.pieslice((x-r,y-r*.65,x+r,y+r*.65),180,360,fill=['#e98aa3','#aa7dd7','#ffc36e'][j%3])
            for k in (-1,0,1):d.ellipse((x+k*r*.45-r*.08,y-r*.3,x+k*r*.45+r*.08,y-r*.12),fill='#fff3d8')
        for j in range(3):
            x=W*(.18+j*.32);y=H*(.16+.04*math.sin(t*math.tau+j));r=W*.043
            d.ellipse((x-r,y-r,x,y+r),fill='#fef4c7');d.ellipse((x,y-r,x+r,y+r),fill='#f8a5cd')
    elif kind == 'tv_fire':
        grad('#321b32','#754134',0,H)
        d.rectangle((W*.24,H*.12,W*.76,H*.91),fill='#a96452')
        d.rectangle((W*.32,H*.28,W*.68,H*.87),fill='#201b29')
        for j in range(6):
            x=W*(.38+j*.046);y=H*(.74-.2*(.5+.5*math.sin(t*math.tau*2+j*1.6)))
            d.polygon([(x-W*.045,H*.84),(x,y),(x+W*.045,H*.84)],fill=['#f6743b','#ffbd55','#ffe9a2'][j%3])
        d.line((W*.35,H*.85,W*.65,H*.85),fill='#5d3827',width=max(3,W//22))
        for j in range(8):
            y=H*(.75-((j*.13+t)%1)*.42);x=W*(.35+(j*29%30)/100)
            d.ellipse((x,y,x+W*.009,y+W*.009),fill='#ffd47a')
    elif kind == 'tv_rain':
        grad('#536088','#b1a6d1',0,H)
        for j in range(8):
            x=W*j*.15;d.ellipse((x-W*.2,H*.50,x+W*.4,H*1.7),fill=['#5d8791','#497878'][j%2])
        for j in range(22):
            x=(j*39%101)*W/100;y=H*((j*.13+t*2)%1)
            d.line((x,y,x-W*.014,y+H*.075),fill='#cce6fa',width=max(1,W//140))
    return im
def picture(kind):
    def p(f: Face):
        im = scene(kind, f.w * 4, f.h * 4).resize((f.w, f.h), Image.BOX)
        for y in range(f.h):
            for x in range(f.w): f.set(x, y, im.getpixel((x, y))[:3])
    return p

# ------------------------------------------------------------------ builders
def legs4(fb, w, d, h, c, t=.09, inset=.06):
    for sx in (-1, 1):
        for sz in (-1, 1):
            fb.add(f'leg{sx}{sz}', sx * (w / 2 - inset - t / 2), 0, sz * (d / 2 - inset - t / 2), t, h, t, wood(c, grain=False))

def seat(name, kind, wood_c, fab, accent=None, wide=1.0):
    fb = F(name); W = .96 * wide
    if kind == 'stool':
        legs4(fb, .62, .62, .32, wood_c, .07)
        fb.add('top', 0, .32, 0, .66, .08, .66, plank(wood_c))
        fb.add('pad', 0, .40, 0, .6, .07, .6, cushion(fab, tuft=False))
    elif kind == 'ottoman':
        fb.add('base', 0, .04, 0, .72, .34, .72, cushion(fab, tuft=False))
        fb.add('top', 0, .38, 0, .76, .08, .76, cushion(fab))
        for sx in (-1, 1):
            for sz in (-1, 1): fb.add(f'f{sx}{sz}', sx * .3, 0, sz * .3, .08, .05, .08, wood(wood_c))
    elif kind in ('chair', 'armchair', 'rocker', 'throne'):
        seat_h = .42
        if kind == 'rocker':
            for sx in (-1, 1):
                fb.add(f'rock{sx}', sx * .36, .02, 0, .07, .06, .5, wood(wood_c))
                fb.add(f'rockf{sx}', sx * .36, .02, .36, .07, .06, .3, wood(wood_c), rot=('x', -22, (sx * .36, .02, .25)))
                fb.add(f'rockb{sx}', sx * .36, .02, -.36, .07, .06, .3, wood(wood_c), rot=('x', 22, (sx * .36, .02, -.25)))
                for sz in (-1, 1): fb.add(f'post{sx}{sz}', sx * .36, .06, sz * .25, .06, .28, .06, wood(wood_c))
        else: legs4(fb, .78, .74, seat_h - .1, wood_c, .08)
        fb.add('frame', 0, seat_h - .1, 0, .84, .12, .8, plank(wood_c))
        fb.add('seat', 0, seat_h + .02, .04, .74, .14, .68, cushion(fab))
        bh = .6 if kind != 'throne' else .85
        fb.add('back', 0, seat_h + .02, -.34, .84, bh, .14, {'*': cushion(fab), 'south': cushion(shade(fab, .04))})
        if kind in ('armchair', 'throne', 'rocker'):
            for sx in (-1, 1): fb.add(f'arm{sx}', sx * .4, seat_h, .0, .1, .26, .72, cushion(shade(fab, -.05), tuft=False))
        if kind == 'throne':
            for sx in (-1, 1): fb.add(f'orb{sx}', sx * .38, seat_h + .86, -.34, .12, .12, .12, metal(accent or GOLD, .5))
            fb.add('crest', 0, seat_h + .87, -.34, .3, .12, .1, metal(accent or GOLD, .5))
        if accent and kind != 'throne':
            fb.add('pillow', .12, seat_h + .16, -.18, .3, .24, .1, cushion(accent, tuft=False), rot=('z', -12))
    return fb

def sofa(name, fab, wood_c, accent, width=1.96, corner=False):
    fb = F(name); h = .38
    for sx in (-1, 1):
        for sz in (-1, 1): fb.add(f'foot{sx}{sz}', sx * (width / 2 - .1), 0, sz * .3, .07, .08, .07, metal(BRASS, .3))
    fb.add('base', 0, .08, 0, width, .22, .82, cushion(shade(fab, -.06), tuft=False))
    n = max(1, round(width / .65))
    for i in range(n):
        x = -width / 2 + .1 + (width - .2) * (i + .5) / n
        fb.add(f'seat{i}', x, .3, .06, (width - .2) / n - .02, .14, .66, cushion(fab))
        fb.add(f'back{i}', x, .3, -.32, (width - .2) / n - .02, .5, .16, cushion(shade(fab, .03)), rot=('x', -8, (x, .3, -.32)))
    for sx in (-1, 1): fb.add(f'arm{sx}', sx * (width / 2 - .06), .08, 0, .14, .5, .82, cushion(shade(fab, -.03), tuft=False))
    fb.add('pillowA', -width / 2 + .32, .44, -.18, .32, .3, .12, cushion(accent, tuft=False), rot=('z', 10))
    fb.add('pillowB', width / 2 - .32, .44, -.18, .32, .3, .12, cushion(shade(accent, .2), tuft=False), rot=('z', -10))
    if corner:
        fb.add('throw', width / 2 - .3, .44, .1, .34, .03, .6, fabric(CREAM, stripe=(accent, 2)))
    return fb

def bed(name, frame_c, sheet, blanket, kind='bed', canopy=None):
    fb = F(name); L = .96
    h_frame = .18 if kind != 'cot' else .3
    if kind == 'cot':
        legs4(fb, .9, .94, .3, frame_c, .06)
    else:
        fb.add('frame', 0, 0, 0, .94, h_frame, .96, plank(frame_c))
    fb.add('mattress', 0, h_frame, 0, .88, .16, .92, cushion(sheet, tuft=False))
    fb.add('blanket', 0, h_frame + .12, .12, .92, .08, .66, {'*': fabric(blanket, stripe=(shade(blanket, -.1), 3)), 'up': cushion(blanket, tuft=False)})
    fb.add('pillow', 0, h_frame + .16, -.33, .62, .12, .22, cushion(WHITE, tuft=False))
    fb.add('head', 0, 0, -.47, .96, .62 if kind != 'canopy' else .7, .06, {'*': plank(frame_c), 'south': cushion(shade(sheet, -.06)) if kind == 'royal' else plank(frame_c)})
    if kind in ('canopy', 'royal'):
        for sx in (-1, 1):
            for sz in (-1, 1): fb.add(f'post{sx}{sz}', sx * .44, 0, sz * .44, .07, 1.5, .07, wood(frame_c, grain=False))
        fb.add('roof', 0, 1.46, 0, .98, .08, .98, fabric(canopy or blanket, trim=GOLD))
        for sx in (-1, 1): fb.add(f'drape{sx}', sx * .46, .85, 0, .03, .62, .9, fabric(canopy or blanket))
        if kind == 'canopy':
            for i in range(5): fb.add(f'star{i}', -.36 + i * .18, 1.38 - (i % 2) * .08, .46, .07, .07, .02, glow('#ffe27a'), light=12, shade=False)
    if kind == 'den':
        fb.add('hood', 0, h_frame, -.3, .96, .7, .36, {'*': cushion(blanket, tuft=False)})
    if kind == 'bunk':
        for sx in (-1, 1):
            for sz in (-1, 1): fb.add(f'post{sx}{sz}', sx * .44, 0, sz * .44, .07, 1.32, .07, wood(frame_c, grain=False))
        fb.add('upper', 0, .95, 0, .9, .12, .92, plank(frame_c)); fb.add('mat2', 0, 1.07, 0, .86, .12, .88, cushion(HONEY, tuft=False))
        fb.add('upper_head', 0, 1.07, -.45, .9, .25, .05, plank(frame_c)); fb.add('pillow2', 0, 1.19, -.33, .5, .1, .2, cushion(WHITE, tuft=False))
        fb.add('rail', 0, 1.15, .44, .9, .1, .04, plank(frame_c))
        for i in range(4): fb.add(f'rung{i}', .38, .2 + i * .22, .47, .2, .04, .04, wood(frame_c))
    if kind == 'nest':
        fb.boxes = [b for b in fb.boxes if b.name not in ('frame', 'head')]
        fb.add('bowl', 0, 0, 0, .96, .14, .96, wood('#9b7a4c'))
        for i in range(12):
            a = i / 12 * 2 * math.pi
            fb.add(f'twig{i}', math.sin(a) * .44, .1, math.cos(a) * .44, .36, .2, .1, wood('#8a6a3c' if i % 2 else '#b08a58'), rot=('y', round(math.degrees(a)) % 180 - 90))
        for i in range(5): fb.add(f'feather{i}', -.3 + i * .15, .3, -.35 + (i % 2) * .1, .04, .2, .1, solid(['#ffffff', '#ffd6e8', '#cfe8ff'][i % 3]), rot=('z', -30 + i * 15))
    return fb

def table(name, top_c, leg_c, h=.68, w=.96, d=.96, round_=False, decor=None, cloth=None, drawers=False):
    fb = F(name)
    if round_:
        fb.add('stem', 0, 0, 0, .12, h - .06, .12, wood(leg_c)); fb.add('foot', 0, 0, 0, .5, .05, .5, wood(leg_c))
        for r in (0, 45): fb.add(f'top{r}', 0, h - .06, 0, w * .74, .06, w * .74, plank(top_c), rot=('y', r) if r else None)
    else:
        legs4(fb, w, d, h - .06, leg_c, .07)
        fb.add('top', 0, h - .06, 0, w, .06, d, plank(top_c))
        if drawers: fb.add('apron', 0, h - .2, .0, w - .1, .14, d - .1, {'*': plank(top_c), 'south': drawer_front(top_c, rows=1)})
    if cloth: fb.add('cloth', 0, h, 0, w * .6, .012, d * .96, fabric(cloth, stripe=(WHITE, 3)))
    for item in decor or []: item(fb, h)
    return fb

def tea_table(name):
    """A round walnut tea table: rounded top (no star), lace cloth, pedestal on four feet,
    two mugs on saucers, a teapot and a plate of cookies. Steam is added in game."""
    fb = F(name); h = .58; WAL = '#6b4a2e'; LACE = '#f7f1e6'
    fb.add('foot_x', 0, 0, 0, .7, .05, .1, wood(WAL)); fb.add('foot_z', 0, 0, 0, .1, .05, .7, wood(WAL))
    fb.add('stem', 0, .05, 0, .1, h - .11, .1, wood('#5a3d25'))
    fb.add('collar', 0, h - .14, 0, .22, .06, .22, wood(WAL))
    for nm, w, d in (('top_a', .64, .62), ('top_b', .52, .84), ('top_c', .58, .74)):
        fb.add(nm, 0, h - .06, 0, w, .06, d, plank(WAL))
    for nm, w, d in (('lace_a', .55, .48), ('lace_b', .42, .7), ('lace_c', .49, .62)):
        fb.add(nm, 0, h, 0, w, .01, d, fabric(LACE, stripe=('#e8dcc8', 4)))
    for i, (x, z, c) in enumerate(((-.2, .12, WHITE), (.2, -.1, '#9fd3c7'))):
        fb.add(f'saucer{i}', x, h + .01, z, .16, .015, .16, ceramic(WHITE))
        fb.add(f'mug{i}', x, h + .025, z, .1, .11, .1, ceramic(c))
        fb.add(f'handle{i}', x + .065, h + .05, z, .03, .06, .02, ceramic(c))
        fb.add(f'tea{i}', x, h + .13, z, .08, .004, .08, solid('#7a4a26'))
    fb.add('pot', .02, h + .01, .22, .14, .11, .13, ceramic('#e9b8c2'))
    fb.add('lid', .02, h + .12, .22, .08, .025, .08, ceramic('#e9b8c2')); fb.add('knob', .02, h + .145, .22, .03, .03, .03, metal(BRASS))
    fb.add('spout', .11, h + .05, .22, .07, .025, .025, ceramic('#e9b8c2'), rot=('z', 30))
    fb.add('plate', -.05, h + .01, -.22, .2, .015, .2, ceramic(WHITE))
    for i, (x, z) in enumerate(((-.09, -.24), (-.01, -.19), (-.03, -.27))):
        fb.add(f'cookie{i}', x, h + .025, z, .07, .02, .07, solid('#c98b4a'))
    for sx in (-1,1):
        x=sx*.375
        fb.add(f'teastem{sx}',x,.02,0,.07,.21,.07,wood(WAL))
        fb.add(f'teafoot{sx}',x,0,0,.23,.04,.36,plank(WAL))
        fb.add(f'teaseat{sx}',x,.22,0,.25,.08,.35,cushion('#d699a9' if sx<0 else '#8bbca5',piping=CREAM))
        fb.add(f'teaback{sx}',x+sx*.09,.28,0,.07,.30,.34,cushion('#d699a9' if sx<0 else '#8bbca5'))
    return fb

# small table-top props
def p_cup(x=0, z=0, c=WHITE):
    def f(fb, h): fb.add('cup', x, h, z, .1, .1, .1, ceramic(c)); fb.add('tea', x, h + .095, z, .08, .006, .08, solid('#8a5a33'))
    return f
def p_books(x=0, z=0):
    def f(fb, h):
        for i, c in enumerate(('#c0392b', '#2e86c1', '#f1c40f')): fb.add(f'bk{i}', x, h + i * .045, z, .24 - i * .02, .045, .17, {'*': fabric(c, weave=False), 'east': solid(CREAM), 'west': solid(CREAM)}, rot=('y', i * 9))
    return f
def p_plant(x=0, z=0):
    def f(fb, h):
        fb.add('pot', x, h, z, .14, .12, .14, ceramic(CORAL)); fb.add('plant', x, h + .12, z, .2, .16, .2, leaves('#5fae4a'))
    return f
def p_lamp(x=0, z=0, on=True):
    def f(fb, h):
        fb.add('lbase', x, h, z, .12, .03, .12, metal(BRASS)); fb.add('lstem', x, h + .03, z, .03, .26, .03, metal(BRASS))
        fb.add('lshade', x, h + .25, z, .2, .14, .2, lampshade(CREAM, on), light=13 if on else None)
    return f
def p_paper(x=0, z=0):
    def f(fb, h): fb.add('paper', x, h, z, .3, .008, .22, solid(CREAM), rot=('y', 12)); fb.add('quill', x + .1, h, z, .02, .2, .02, solid(WHITE), rot=('z', 20))
    return f
def p_map(x=0, z=0):
    def f(fb, h):
        fb.add('map', x, h, z, .5, .01, .36, sprite(lambda d, W, H, ff: (d.rectangle((0, 0, W - 1, H - 1), fill=(*rgb('#f0deb0'), 255)), d.ellipse((W * .2, H * .2, W * .6, H * .7), fill=(*rgb('#9cc98a'), 255)), d.line((W * .3, H * .4, W * .75, H * .75), fill=(*rgb('#c0392b'), 255), width=2))))
        fb.add('globe', x + .32, h, z - .1, .16, .16, .16, ceramic('#4aa3df'))
    return f
def p_mirror(x=0, z=0):
    def f(fb, h):
        fb.add('mframe', x, h, z - .35, .5, .62, .04, metal(GOLD, .4)); fb.add('mglass', x, h + .04, z - .325, .42, .54, .005, {'south': glass('#e6f7ff', 200)})
    return f

def counter(name, body_c, top_c, kind):
    fb = F(name)
    fb.add('body', 0, .06, 0, .96, .8, .88, {'*': plank(body_c), 'south': drawer_front(body_c, rows=2)})
    fb.add('kick', 0, 0, -.02, .9, .06, .82, solid(shade(body_c, -.4)))
    fb.add('top', 0, .86, 0, 1.0, .06, .92, {'*': ceramic(top_c)})
    if kind == 'pantry':
        fb.add('shelf', 0, .92, -.3, .96, .7, .3, {'*': plank(body_c), 'south': books}); fb.add('jar1', -.25, .92, .1, .14, .2, .14, glass('#ffd27a', 170)); fb.add('jar2', .1, .92, .12, .12, .16, .12, glass('#c7f0c0', 170))
    if kind == 'honey':
        for i in range(3): fb.add(f'hj{i}', -.3 + i * .3, .92, .05, .16, .2, .16, {'*': ceramic(HONEY), 'up': solid(shade(HONEY, -.2))})
    if kind in ('range', 'bakery'):
        fb.boxes[0].paint['south'] = layered(plank(body_c), lambda f: [f.set(x, y, '#2a2a33') for y in range(f.h // 3, f.h - 2) for x in range(2, f.w - 2)])
        fb.add('window', 0, .3, .445, .6, .26, .005, {'south': glow('#ff9b42') if kind == 'bakery' else glass('#333344', 220)}, light=12 if kind == 'bakery' else None)
        for sx in (-1, 1):
            for sz in (-1, 1): fb.add(f'burner{sx}{sz}', sx * .22, .92, sz * .2, .22, .02, .22, solid('#3a3a44'))
        fb.add('pot', -.22, .94, .2, .22, .16, .22, metal(COPPER if kind == 'bakery' else IRON, .5))
        if kind == 'bakery': fb.add('bread', .22, .94, -.2, .26, .1, .16, cushion('#d99a52', tuft=False))
    if kind == 'sink':
        fb.add('basin', 0, .87, .05, .6, .02, .5, solid('#a8c8dd'))
        fb.add('tap', 0, .92, -.3, .06, .22, .06, metal(IRON)); fb.add('spout', 0, 1.1, -.2, .06, .05, .22, metal(IRON))
    return fb

def cabinet(name, c, kind, h=1.42):
    fb = F(name)
    if kind == 'bookcase':
        fb.add('back', 0, 0, -.4, .96, h, .06, plank(shade(c, -.2)))
        for sx in (-1, 1): fb.add(f'side{sx}', sx * .45, 0, -.12, .06, h, .62, plank(c))
        fb.add('top', 0, h - .06, -.12, .96, .06, .64, plank(c))
        for i in range(3):
            y0 = .02 + i * (h - .06) / 3
            fb.add(f'shelf{i}', 0, y0, -.12, .86, .05, .6, plank(c))
            fb.add(f'books{i}', 0, y0 + .05, -.1, .84, (h - .06) / 3 - .1, .44, {'south': books, 'up': solid('#e8dcc0'), 'east': solid('#e8dcc0'), 'west': solid('#e8dcc0')})
        fb.add('lamp', -.28, h, -.12, .12, .2, .12, glow('#ffd27a'), light=12, shade=False)
        fb.add('trinket', .25, h, -.1, .16, .16, .16, ceramic('#7fd6ff'))
    else:
        fb.add('body', 0, 0, -.12, .96, h, .66, {'*': plank(c), 'south': drawer_front(c, rows=4 if kind == 'drawer' else 3)})
    if kind == 'map':
        fb.add('globe', .2, h, -.12, .3, .3, .3, ceramic('#4aa3df'), rot=('z', 22)); fb.add('gstand', .2, h, -.12, .08, .06, .08, metal(BRASS))
    if kind == 'art':
        fb.boxes = []
        for sx in (-1, 1): fb.add(f'leg{sx}', sx * .25, 0, 0, .06, 1.4, .06, wood(c), rot=('x', -10, (0, 0, 0)))
        fb.add('legb', 0, 0, -.3, .05, 1.3, .05, wood(c), rot=('x', 18, (0, 0, -.3)))
        fb.add('canvas', 0, .55, .06, .7, .6, .04, {'*': solid(CREAM), 'south': picture('dawn')}, rot=('x', -10, (0, 0, 0)))
        fb.add('ledge', 0, .5, .12, .7, .05, .1, wood(c), rot=('x', -10, (0, 0, 0)))
        fb.add('palette', .3, .0, .3, .3, .02, .22, sprite(lambda d, W, H, ff: (d.ellipse((0, 0, W - 1, H - 1), fill=(*rgb('#d9b47a'), 255)), [d.ellipse((W * x, H * .3, W * x + 3, H * .3 + 3), fill=(*rgb(c2), 255)) for x, c2 in ((.2, '#e74c3c'), (.4, '#3498db'), (.6, '#f1c40f'), (.75, '#2ecc71'))])))
    return fb

def reading_nook(name):
    fb = F(name)
    fb.add('back', 0, 0, -.37, .96, 1.43, .07, plank(BIRCH))
    for sx in (-1,1):
        fb.add(f'side{sx}', sx*.44, 0, -.08, .07, 1.43, .64, plank(OAK))
    fb.add('seat', 0, .25, .07, .84, .08, .7, plank(OAK))
    fb.add('cushion', 0, .33, .08, .82, .11, .67, cushion(SAGE, piping=CREAM))
    fb.add('pillow', -.23, .44, -.19, .26, .27, .13, cushion(ROSE))
    fb.add('middle', 0, .83, -.14, .84, .05, .5, plank(OAK))
    fb.add('books', -.13, .88, -.14, .50, .38, .4, {'south': books, 'up': solid(CREAM)})
    fb.add('lantern', .28, .88, -.06, .13, .22, .13, glow('#ffd69b'), shade=False, light=10)
    fb.add('top', 0, 1.35, -.08, .96, .08, .65, plank(OAK))
    return fb

def tabletop(name, kind):
    fb=F(name)
    if kind=='tea':
        fb.add('tray',0,0,0,.46,.035,.32,plank(WALNUT))
        fb.add('saucer',-.11,.035,0,.15,.02,.15,ceramic(CREAM))
        p_cup(-.11,0,ROSE)(fb,.055)
        fb.add('plate',.12,.035,0,.18,.025,.18,ceramic(SKY))
        for i,(x,z) in enumerate(((.08,-.04),(.15,.04),(.17,-.04))):
            fb.add(f'sweet{i}',x,.06,z,.07,.035,.07,solid('#c78c53'))
    elif kind=='mushroom':
        fb.add('base',0,0,0,.29,.04,.29,ceramic(SAGE))
        fb.add('stem',0,.04,0,.09,.27,.09,ceramic(CREAM))
        fb.add('cap',0,.28,0,.42,.115,.38,glow('#d48cf0'),light=9,shade=False)
        fb.add('cap2',0,.395,0,.26,.06,.24,glow('#ffe4e9'),light=8,shade=False)
    elif kind=='terrarium':
        fb.add('base',0,0,0,.44,.05,.38,metal(BRASS))
        fb.add('moss',0,.05,0,.36,.07,.3,leaves('#548b69'))
        for i,(x,z,y) in enumerate(((-.1,-.04,.28),(.08,.06,.24),(.01,-.07,.34))):
            fb.add(f'crystal{i}',x,.12,z,.10,y-.12,.10,glow(['#a8ddf4','#c7a0ef','#e4ec9c'][i]),light=8)
        fb.add('glass',0,.05,0,.40,.45,.34,clear_glass())
        fb.add('lid',0,.50,0,.43,.035,.37,metal(BRASS))
    else:
        fb.add('base',0,0,0,.34,.06,.34,wood(WALNUT))
        fb.add('stem',0,.06,0,.055,.24,.055,metal(GOLD))
        fb.add('planet',0,.28,0,.20,.20,.20,ceramic('#7164ac'))
        for i,a in enumerate((-22.5,22.5)):
            fb.add(f'orbit{i}',0,.36,0,.46,.026,.04,metal(GOLD),rot=('z',a))
        fb.add('moon',.21,.43,0,.075,.075,.075,glow('#e7edab'),light=8,shade=False)
    return fb

def light_piece(name, kind, c, metal_c, on):
    fb = F(name); L = 15 if on else None
    if kind == 'floor':
        fb.add('base', 0, 0, 0, .3, .05, .3, metal(metal_c)); fb.add('pole', 0, .05, 0, .05, .95, .05, metal(metal_c))
        fb.add('shade', 0, .9, 0, .42, .3, .42, lampshade(c, on), light=L); fb.add('glow', 0, .92, 0, .14, .14, .14, bulb(c, on), light=L, shade=False)
    elif kind == 'table':
        fb.add('base', 0, 0, 0, .22, .04, .22, metal(metal_c)); fb.add('body', 0, .04, 0, .2, .28, .2, ceramic('#f4f0fa'))
        fb.add('pearl', 0, .32, 0, .14, .14, .14, ceramic('#ffffff')); fb.add('shade', 0, .34, 0, .38, .26, .38, {'*': lampshade(c, on), 'down': None}, light=L)
        fb.add('glowb', 0, .36, 0, .1, .1, .1, bulb(c, on), light=L, shade=False)
    elif kind == 'sun':
        fb.add('base', 0, 0, 0, .34, .05, .34, metal(metal_c)); fb.add('pole', 0, .05, 0, .05, .6, .05, metal(metal_c))
        fb.add('orb', 0, .62, 0, .3, .3, .3, bulb(c, on), light=L, shade=False)
        for a in range(0, 180, 45): fb.add(f'ray{a}', 0, .77, 0, .5, .04, .04, bulb('#ffe27a', on), light=L, shade=False, rot=('y', a, (0, .77, 0)))
        for a in (45, -45): fb.add(f'rayz{a}', 0, .57, 0, .04, .44, .04, bulb('#ffe27a', on), light=L, shade=False, rot=('z', a, (0, .79, 0)))
    elif kind == 'lantern':
        fb.add('base', 0, 0, 0, .34, .06, .34, metal(metal_c)); fb.add('glass', 0, .06, 0, .28, .36, .28, {'*': glass(shade(c, .3), 150)})
        fb.add('flame', 0, .12, 0, .1, .2, .1, bulb(c, on), light=L, shade=False); fb.add('cap', 0, .42, 0, .34, .06, .34, metal(metal_c)); fb.add('ring', 0, .48, 0, .12, .1, .04, metal(metal_c))
        for sx in (-1, 1):
            for sz in (-1, 1): fb.add(f'bar{sx}{sz}', sx * .14, .06, sz * .14, .03, .36, .03, metal(metal_c))
    elif kind == 'mushroom':
        fb.add('stem', 0, 0, 0, .14, .5, .14, ceramic(CREAM)); fb.add('cap', 0, .46, 0, .5, .16, .5, {'*': bulb(c, on), 'down': solid(CREAM)}, light=L, shade=not on)
        fb.add('cap2', 0, .6, 0, .3, .08, .3, bulb(c, on), light=L, shade=not on)
    elif kind == 'pendant':
        fb.add('cord', 0, .6, 0, .02, .9, .02, solid(BLACK)); fb.add('shade', 0, .42, 0, .36, .2, .36, lampshade(c, on), light=L)
        fb.add('bulb', 0, .36, 0, .12, .1, .12, bulb(c, on), light=L, shade=False); fb.add('ceilcap', 0, 1.46, 0, .14, .04, .14, metal(metal_c))
    elif kind == 'hearth':
        fb.add('base', 0, 0, -.1, .96, .14, .7, tile('#9a8f86', '#8a7f76')); fb.add('back', 0, .14, -.38, .96, .8, .2, tile('#b25d43', '#9c4f38', 3))
        for sx in (-1, 1): fb.add(f'side{sx}', sx * .42, .14, -.12, .12, .62, .4, tile('#b25d43', '#9c4f38', 3))
        fb.add('mantel', 0, .76, -.12, 1.0, .08, .46, plank(DARK)); fb.add('logs', 0, .14, -.1, .5, .1, .2, wood('#6b4a2a'))
        fb.add('fire', 0, .2, -.12, .36, .34, 0, {'south': flame_sprite(on), 'north': flame_sprite(on)}, light=L, shade=False)
        fb.add('fire2', 0, .2, -.12, 0, .3, .3, {'east': flame_sprite(on), 'west': flame_sprite(on)}, light=L, shade=False)
    elif kind == 'sconce':
        fb.add('plate', 0, .28, .02, .16, .34, .04, metal(metal_c)); fb.add('arm', 0, .42, .1, .04, .04, .16, metal(metal_c))
        fb.add('cup', 0, .4, .2, .1, .06, .1, metal(metal_c)); fb.add('bulb', 0, .46, .2, .08, .1, .08, bulb(c, on), light=L, shade=False)
        fb.add('shade', 0, .44, .2, .22, .18, .22, {'*': lampshade(c, on), 'up': None, 'down': None}, light=L)
        fb.add('shade2', 0, .62, .2, .16, .04, .16, {'*': lampshade(c, on), 'down': None}, light=L)
    elif kind == 'candles':
        fb.add('tray', 0, 0, 0, .5, .04, .36, metal(metal_c))
        for i, (x, z, h) in enumerate(((-.13, -.05, .22), (0, .07, .3), (.13, -.04, .16))):
            fb.add(f'c{i}', x, .04, z, .1, h, .1, ceramic(c)); fb.add(f'fl{i}', x, .04 + h, z, .04, .07, .04, bulb(c, on), light=L, shade=False)
    elif kind == 'orbit':
        fb.add('base', 0, 0, 0, .48, .07, .36, plank(DARK))
        for sx in (-1, 1): fb.add(f'rod{sx}', sx * .18, .07, 0, .025, .48, .025, metal(GOLD))
        fb.add('ring', 0, .54, 0, .42, .03, .04, metal(GOLD)); fb.add('orb', 0, .19, 0, .2, .2, .2, bulb(c, on), light=L, shade=False)
        fb.add('moon', .12, .36, 0, .07, .07, .07, ceramic('#e8e8e8'))
    return fb
def firepit(name, cool, on):
    """Low handcrafted brazier. The continuous sixteen-sided shell and thin
       rolled lip replace the old pile of individual masonry blocks."""
    fb=F(name)
    body='#34515b' if cool else '#423b38'
    lip='#b5d3d8' if cool else '#c98a4e'
    inner='#182432' if cool else '#2c2426'
    hue='#6fe2ff' if cool else '#ff8a35'
    hot='#d6fcff' if cool else '#fff0a2'
    N=16
    def ring(tag,r,y,h,depth,c):
        # The long axis of each section is tangent, so neighbouring sections
        # meet edge-to-edge instead of looking like loose stacked cubes.
        width=2*r*math.tan(math.pi/N)+.014
        for k in range(N):
            a=k*math.tau/N
            fb.add(f'{tag}{k}',r*math.cos(a),y,r*math.sin(a),width,h,depth,
                   solid(c),rot=('y',90-k*360/N))
    def circular(c, ember=False):
        def paint(f):
            for y in range(f.h):
                for x in range(f.w):
                    xx=(x+.5)/f.w*2-1;zz=(y+.5)/f.h*2-1
                    r=math.hypot(xx,zz)
                    if r>1:continue
                    if ember:
                        # Painted fire bed with charred branches and incandescent coals,
                        # not oversized rectangular logs.
                        branch=(abs(xx+zz*.65)<.15 or abs(zz-xx*.55)<.14) and r<.83
                        q=math.sin(x*3.8+y*1.7)+math.cos(x*1.4-y*2.9)
                        col=('#3f3431' if branch else '#26242b')
                        if on and r<.94 and q>1.0:col=mix(hue,hot,min(1,(q-1)*.75))
                        elif on and r<.5 and q>-.2:col=shade(hue,-.4)
                    else:col=c
                    f.set(x,y,col)
        return paint
    # Low tapered foot and broad bowl, a narrow polished metallic rim.
    fb.add('underside',0,.025,0,.82,0,.82,{'up':circular(body),'down':circular(body)})
    ring('foot',.40,.02,.065,.10,shade(body,-.28))
    ring('base',.49,.065,.075,.22,shade(body,-.12))
    ring('curve1',.57,.14,.095,.21,body)
    ring('curve2',.66,.235,.105,.15,shade(body,.04))
    ring('curve3',.72,.34,.085,.115,shade(body,.08))
    ring('rolled_lip',.735,.425,.041,.12,lip)
    ring('inner_lip',.664,.388,.040,.046,shade(lip,-.25))
    fb.add('recessed_ash',0,.386,0,1.31,0,1.31,{'up':circular(inner,True)},light=11 if on else None,shade=not on)
    if on:
        def fire(d,W,H,ff):
            # A single flowing, layered flame silhouette with a luminous heart.
            d.polygon([(W*.08,H*.98),(W*.10,H*.72),(W*.29,H*.47),(W*.40,H*.64),
                (W*.54,H*.03),(W*.73,H*.41),(W*.70,H*.58),(W*.89,H*.35),
                (W*.96,H*.71),(W*.91,H*.96)],fill=(*rgb(hue),255))
            d.polygon([(W*.23,H*.98),(W*.28,H*.75),(W*.45,H*.68),(W*.57,H*.32),
                (W*.72,H*.72),(W*.84,H*.95)],fill=(*rgb(hot),255))
            d.polygon([(W*.41,H*.98),(W*.47,H*.79),(W*.55,H*.65),(W*.67,H*.98)],fill=(255,255,244,255))
        flame=sprite(fire)
        for k,theta in enumerate((0,60,120)):
            fb.add(f'flame{k}',0,.395,0,.69,.50,0,{'south':flame,'north':mirrored(flame)},
                   rot=('y',theta),light=15,shade=False)
    return fb

def garden_lamp(name, c, blossom, on):
    fb=F(name); metalc='#785b36' if not blossom else '#846087'
    fb.add('foot',0,0,0,.44,.10,.44,tile('#6d7269','#9aa38d'))
    fb.add('stem',0,.10,0,.10,1.05,.10,metal(metalc))
    fb.add('collar',0,1.02,0,.30,.08,.30,metal(metalc))
    fb.add('base',0,1.10,0,.38,.08,.38,metal(metalc))
    fb.add('bulb',0,1.18,0,.23,.32,.23,bulb(c,on),light=15 if on else None,shade=False)
    for x in (-1,1):
        for z in (-1,1):
            fb.add(f'frame{x}{z}',x*.17,1.18,z*.17,.036,.32,.036,metal(metalc))
            if blossom:
                fb.add(f'petal{x}{z}',x*.22,1.30,z*.16,.18,.12,.13,ceramic(c),rot=('y',45*x*z))
    fb.add('cap',0,1.50,0,.43,.08,.43,metal(metalc))
    fb.add('finial',0,1.58,0,.13,.10,.13,metal(metalc))
    return fb

def flame_sprite(on):
    def fn(d, W, H, ff):
        if not on:
            d.rectangle((W * .2, H * .8, W * .8, H - 1), fill=(*rgb('#555'), 255)); return
        d.polygon([(W * .1, H), (W * .3, H * .3), (W * .45, H * .6), (W * .55, 0), (W * .7, H * .5), (W * .9, H * .25), (W * .95, H)], fill=(*rgb('#ff7a1a'), 255))
        d.polygon([(W * .3, H), (W * .45, H * .5), (W * .55, H * .3), (W * .7, H)], fill=(*rgb('#ffd27a'), 255))
    return sprite(fn)

def planter(name, pot_c, plant_c, flower=None, kind='bush', stage=2, h=1.12):
    fb = F(name)
    grow = [.35, .7, 1.0][max(0, min(2, stage))]
    if kind in ('patch', 'wheat'):
        fb.add('box', 0, 0, 0, .96, .26, .96, {'*': plank(pot_c), 'up': soil})
        for i in range(9):
            x, z = (i % 3 - 1) * .3, (i // 3 - 1) * .3
            hh = (.18 + .3 * grow) if kind == 'patch' else (.2 + .45 * grow)
            fb.add(f'sprout{i}', x, .26, z, .22, hh, 0, {'south': leaves(plant_c, None, .7), 'north': leaves(plant_c, None, .7)})
            fb.add(f'sproutb{i}', x, .26, z, 0, hh, .22, {'east': leaves(plant_c, None, .7), 'west': leaves(plant_c, None, .7)})
            if stage == 2:
                ripe=flower or '#ffdf85'
                fb.add(f'fruit{i}', x, .26 + hh * .6, z + .02, .095, .12, .095, glow(ripe),light=10,shade=False)
    else:
        fb.add('pot', 0, 0, 0, .44, .36, .44, ceramic(pot_c, band=shade(pot_c, -.2))); fb.add('soil', 0, .34, 0, .38, .02, .38, soil)
        if kind == 'tree':
            th = .42 * grow + .24
            fb.add('trunk', 0, .36, 0, .105, th, .105, wood('#68482d'))
            cr = .18 + .22 * grow; cy = .36 + th
            for j in range(4):
                a=j*math.pi/2 + .41;dx,dz=math.cos(a),math.sin(a)
                fb.add(f'branch{j}',.07*dx,.36+th*.53,.07*dz,.075,th*.51,.075,wood('#795638'),rot=('z',-28 if dx>0 else 28))
                fb.add(f'twig{j}',.18*dx,cy-.19,.18*dz,.075,.22,.075,wood('#795638'))
            clusters=[(0,0,0,.84),(0,.65,0,.57)]
            for j in range(9):
                a=j*math.tau/9;clusters.append((math.cos(a)*.79,.12+(j%3)*.24,math.sin(a)*.79,.47+(j%3)*.045))
            for j,(bx,by,bz,k) in enumerate(clusters):
                rr=cr*k;px,pz=bx*cr,bz*cr
                fb.add(f'crown{j}',px,cy+by*cr,pz,rr*1.75,rr*1.2,rr*1.75,leaves(shade(plant_c,.08*(j%4)-.11),flower if stage==2 else None,.88),rot=('y',(j*27)%60-30))
                if stage==2 and j%2==0:
                    # Warm fairy buds, hanging from the lower greenery.
                    fb.add(f'budstem{j}',px,cy+by*cr-.085,pz,.025,.092,.025,solid('#846847'))
                    fb.add(f'bud{j}',px,cy+by*cr-.13,pz,.07,.075,.07,glow('#ffe0a0' if not flower else flower),shade=False,light=15)
        elif kind == 'fern':
            def frond(f):
                for y in range(f.h):
                    w = f.w * (1 - y / max(1, f.h)) * .5
                    for x in range(f.w):
                        if abs(x - f.w / 2) < w and (x + y) % 3: f.set(x, y, jitter(shade(plant_c, -.15 if x == f.w // 2 else 0), f.rnd, .04))
            for i in range(6):
                a = i * 30 - 75
                fb.add(f'frond{i}', 0, .36, 0, 0, .5 * grow + .3, .45 * grow + .25, {'east': frond, 'west': mirrored(frond)}, rot=('y', a, (0, .36, 0)))
                fb.add(f'frondx{i}', 0, .36, 0, .45 * grow + .25, .5 * grow + .3, 0, {'south': frond, 'north': mirrored(frond)}, rot=('x', 20 if i % 2 else -20, (0, .36, 0)))
        else:
            r = .16 + .2 * grow
            blobs = [(0, .36, 0, 1.0), (-.6, .5, .2, .7), (.6, .48, -.2, .72), (.2, .62, .55, .66), (-.25, .7, -.5, .62), (0, .95, 0, .7)]
            for j, (bx, by, bz, k) in enumerate(blobs):
                if grow < .5 and j > 2: break
                rr = r * k
                fb.add(f'blob{j}', bx * r, .36 + (by - .36) * (.4 + grow) , bz * r, rr * 2, rr * 1.7, rr * 2,
                       leaves(shade(plant_c, .06 * (j % 3) - .04), flower if stage >= 1 else None, .8), rot=('y', (j * 27) % 60 - 30))
    return fb

def rug(name, kind, c1, c2, c3=None, wide=True):
    """Rugs are authored 1/4 size; the display scales them x4 (5x3 or 5x1 blocks)."""
    fb = F(name); w, d = (5 / 4, 3 / 4) if wide else (5 / 4, 1 / 4)
    def pat(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                u, v = x / max(1, f.w - 1), y / max(1, f.h - 1)
                c = c1
                border = min(x, y, f.w - 1 - x, f.h - 1 - y)
                if kind == 'medallion':
                    r = math.hypot(u - .5, (v - .5) * f.h / f.w * 1.6)
                    c = c2 if r < .18 else (c3 or c1) if r < .24 else c1
                elif kind == 'stripes': c = c2 if (x // 3) % 2 else c1
                elif kind == 'waves': c = c2 if (y + int(2 * math.sin(x * .5))) % 6 < 2 else c1
                elif kind == 'checker': c = c2 if (x // 4 + y // 4) % 2 else c1
                elif kind == 'star':
                    ang = math.atan2(v - .5, (u - .5) * f.w / f.h); r = math.hypot((u - .5) * f.w / f.h, v - .5)
                    c = c2 if r < .32 * (.55 + .45 * abs(math.cos(ang * 2.5))) else c1
                elif kind == 'cloud': c = c2 if math.sin(u * 14) * math.cos(v * 9) > .35 else c1
                elif kind == 'petal':
                    r = math.hypot((u - .5) * f.w / f.h, v - .5); a = math.atan2(v - .5, u - .5)
                    c = c2 if r < .38 * abs(math.cos(a * 3)) else c1
                elif kind == 'moon':
                    px=(u-.5)*f.w/f.h; py=v-.5
                    c=c2 if math.hypot(px,py)<.32 and math.hypot(px-.12,py+.095)>.25 else c1
                    if (x*7+y*11)%47==0 and abs(px)>.36:c=c2
                elif kind == 'butterfly':
                    a=abs(u-.5)*f.w/f.h
                    c=c2 if ((a-.23)/.24)**2+((v-.33)/.23)**2<1 or ((a-.22)/.18)**2+((v-.69)/.17)**2<1 else c1
                    if a<.035 and .20<v<.80:c=c3 or c2
                elif kind == 'fern':
                    c=c2 if abs(v-.5-.19*math.sin(u*19))<.09 or (int(u*28)%5<2 and abs(v-.5)<.28) else c1
                elif kind == 'dream':
                    r=math.hypot((u-.5)*f.w/f.h,v-.5)
                    a=math.atan2(v-.5,(u-.5)*f.w/f.h)
                    c=c2 if math.sin(r*27+a*3)>0 else c1
                if border < 2: c = c3 or shade(c1, -.25)
                if border == 2: c = shade(c2, .1)
                f.set(x, y, jitter(c, f.rnd, .03))
        if kind in ('moss', 'shag'):
            for i in range(f.w * f.h // 4): f.set(f.rnd.randrange(f.w), f.rnd.randrange(f.h), shade(c1, .12))
    fb.add('rug', 0, 0, 0, w, .012, d, {'up': pat, 'down': solid(shade(c1, -.3)), 'north': solid(c3 or c1), 'south': solid(c3 or c1), 'east': solid(c3 or c1), 'west': solid(c3 or c1)})
    return fb

def frame_art(name, kind, trim, size=(1, 1)):
    """Wall picture: back on the wall (z=0), facing +z."""
    fb = F(name); w, h = size
    fb.add('frame', 0, .5 - h / 2 + .02 if size == (1, 1) else .04, .03, w - .04, h - .04, .06, {'*': wood(trim), 'south': layered(wood(trim), lambda f: None)})
    y0 = (.5 - h / 2 + .02 if size == (1, 1) else .04)
    fb.add('art', 0, y0 + .06, .061, w - .16, h - .16, 0, {'south': picture(kind)})
    return fb

def sconce_wall(name, c, metal_c, on):
    fb = light_piece(name, 'sconce', c, metal_c, on)
    for b in fb.boxes: pass
    return fb

def plush(name, fur_c, ear='round', accent=PINK if False else '#ff8fb5'):
    fb = F(name); fc = fur_c
    fb.add('body', 0, 0, 0, .3, .26, .24, cushion(fc, tuft=False)); fb.add('head', 0, .24, .02, .36, .3, .3, {'*': cushion(fc, tuft=False), 'south': plush_face(fc)})
    for sx in (-1, 1):
        fb.add(f'arm{sx}', sx * .19, .06, .04, .1, .14, .1, cushion(fc, tuft=False)); fb.add(f'foot{sx}', sx * .09, 0, .12, .1, .07, .1, cushion(shade(fc, .1), tuft=False))
        if ear == 'round': fb.add(f'ear{sx}', sx * .13, .52, .02, .1, .1, .06, cushion(fc, tuft=False))
        elif ear == 'tall': fb.add(f'ear{sx}', sx * .08, .52, .02, .07, .22, .05, cushion(fc, tuft=False))
        elif ear == 'point': fb.add(f'ear{sx}', sx * .12, .5, .02, .1, .1, .05, cushion(fc, tuft=False), rot=('z', 45, (sx * .12, .55, .02)))
        elif ear == 'frog': fb.add(f'ear{sx}', sx * .11, .52, .07, .12, .1, .12, {'*': cushion(fc, tuft=False), 'south': plush_eye()})
        elif ear == 'wing': fb.add(f'ear{sx}', sx * .2, .1, -.02, .04, .14, .14, cushion(WHITE, tuft=False))
    fb.add('bow', 0, .2, .14, .14, .06, .04, cushion(accent, tuft=False))
    return fb
def plush_face(fc):
    def p(f: Face):
        cushion(fc, tuft=False)(f); cx = (f.w - 1) / 2; ey = f.h // 2 - 1
        for s in (-1, 1):
            x = round(cx + s * f.w * .22); f.set(x, ey, BLACK); f.set(x, ey + 1, BLACK); f.set(x, ey, WHITE) if False else None
            f.set(round(cx + s * f.w * .32), ey + 2, '#ff9fb8')
        f.set(round(cx), ey + 2, '#5b3a2a')
    return p
def plush_eye():
    def p(f: Face):
        f.fill(WHITE); f.set(f.w // 2, f.h // 2, BLACK)
    return p

# ------------------------------------------------------------------ catalog
def catalog(state='on'):
    on = state != 'off'
    st = {'0': 0, '1': 1, '2': 2}.get(state, 2)
    tint={'2':'#ffd18a','3':'#8aeaff','4':'#ffa4ce','5':'#cbb1ff','6':'#a3f7a4'}.get(state)
    def hue(default): return tint or default
    C = {}
    C[0] = seat('furn_0', 'armchair', CHERRY, ROSE, accent=CREAM, wide=1)
    C[0] = sofa('furn_0', ROSE, CHERRY, CREAM, width=.96)
    C[1] = reading_nook('furn_1')
    C[2] = rug('furn_2', 'waves', '#2f7fc1', '#8fd3ff', '#1f4f80')
    C[3] = planter('furn_3', '#c96a4a', '#6fbf4a', '#ff8fb5', 'bush', st)
    C[4] = tea_table('furn_4')
    C[5] = light_piece('furn_5', 'lantern', hue('#c6ff6a'), BRASS, on)
    C[6] = bed('furn_6', BIRCH, WHITE, '#bfe6ff')
    C[7] = aquarium('furn_7', on)
    C[8] = light_piece('furn_8', 'mushroom', hue('#b78cff'), IRON, on)
    C[9] = piano('furn_9')
    C[10] = counter('furn_10', HONEY, CREAM, 'honey')
    C[11] = pavilion('furn_11')
    seats = [('stool', OAK, CREAM), ('chair', SPRUCE, '#c0563a'), ('ottoman', BIRCH, SAGE), ('armchair', DARK, '#6b4e8a'),
             ('stool', ACACIA, CORAL), ('rocker', WALNUT, '#e8c37a'), ('armchair', MANGROVE, '#8a2c4f'), ('throne', WARPED, '#2bb3a3')]
    for i, (k, w_, fab) in enumerate(seats):
        C[12 + i] = seat(f'furn_{12 + i}', k, w_, fab, accent=CREAM if k == 'armchair' else (GOLD if k == 'throne' else None))
    beds = [('cot', OAK, WHITE, SKY), ('bed', BIRCH, CREAM, '#8fc8ec'), ('den', SPRUCE, CREAM, '#e67e22'), ('bunk', OAK, CREAM, HONEY),
            ('nest', OAK, CREAM, SAGE), ('bed', SPRUCE, CREAM, '#2e7d4f'), ('canopy', DARK, CREAM, '#3b2a6b'), ('royal', CHERRY, CREAM, '#b8285b')]
    for i, (k, w_, sh, bl) in enumerate(beds):
        C[20 + i] = bed(f'furn_{20 + i}', w_, sh, bl, k, canopy='#4b3a8b' if k == 'canopy' else '#d64a6a')
    tables = [dict(top_c=OAK, leg_c=OAK, decor=[p_cup(), p_plant(.3, -.2)]), dict(top_c=WALNUT, leg_c=WALNUT, drawers=True, decor=[p_paper(), p_lamp(.3, -.25)]),
              dict(top_c=BIRCH, leg_c=BIRCH, h=.38, decor=[p_books(.1, 0)]), dict(top_c=DARK, leg_c=DARK, drawers=True, decor=[p_books(-.25, -.15), p_lamp(.3, -.25)]),
              dict(top_c=WHITE, leg_c=BIRCH, round_=True, decor=[p_plant(0, 0)]), dict(top_c=SPRUCE, leg_c=SPRUCE, decor=[p_map(-.1, 0)]),
              dict(top_c=OAK, leg_c=DARK, cloth=ROSE, decor=[p_cup(-.2, .1), p_cup(.2, -.1)]), dict(top_c=CHERRY, leg_c=CHERRY, drawers=True, decor=[p_mirror(0, 0)])]
    for i, kw in enumerate(tables): C[28 + i] = table(f'furn_{28 + i}', **kw)
    C[36] = counter('furn_36', SPRUCE, CREAM, 'pantry'); C[37] = counter('furn_37', HONEY, WHITE, 'honey')
    C[38] = counter('furn_38', BLACK, '#d0d6de', 'range'); C[39] = counter('furn_39', COPPER, CREAM, 'bakery')
    C[40] = cabinet('furn_40', WALNUT, 'bookcase', 1.76); C[41] = cabinet('furn_41', BIRCH, 'drawer'); C[42] = cabinet('furn_42', DARK, 'map'); C[43] = cabinet('furn_43', OAK, 'art')
    lights = [('hearth', '#ff7a1a', BRASS), ('lantern', '#ffd27a', COPPER), ('table', '#fff4e6', GOLD), ('mushroom', '#ff7a8a', IRON),
              ('sun', HONEY, BRASS), ('lantern', '#ffb36b', COPPER), ('floor', CREAM, BRASS), ('lantern', '#ff9b42', DARK)]
    for i, (k, c, mc) in enumerate(lights): C[44 + i] = light_piece(f'furn_{44 + i}', k, hue(c), mc, on)
    plants = [('patch', OAK, '#5aa83e', '#ff8c2a'), ('patch', SPRUCE, '#3f8f3a', '#d9364a'), ('wheat', BIRCH, '#d9c06a', None),
              ('bush', '#c96a4a', '#5aa83e', '#ff8fd0'), ('bush', '#e7d7c1', '#4f9a3a', '#ffe27a'), ('tree', '#c96a4a', '#ffb3cf', '#ffffff'),
              ('fern', '#d9b47a', '#3f9a3a', None), ('tree', '#7a5a3a', '#4c8f3a', None)]
    for i, (k, pc, lc, fl) in enumerate(plants): C[52 + i] = planter(f'furn_{52 + i}', pc, lc, fl, k, st)
    rugs = [('cloud', '#e9f4ff', '#ffffff', '#b9d4ee'), ('stripes', BERRY, '#ff9cc0', '#6b1530'), ('medallion', '#f2b84b', '#ffefb0', '#b5781f'), ('moss', '#6f9a4a', '#87b05e', '#4f7a3a'),
            ('waves', '#2f7fc1', '#8fd3ff', '#1f4f80'), ('petal', '#ffd6e8', '#ff8fbf', '#d9608f'), ('checker', '#9a6cdb', '#c9a6ff', '#5a3a9c'), ('star', '#1c2251', '#ffe27a', '#0e1230')]
    for i, (k, a, b, c) in enumerate(rugs): C[60 + i] = rug(f'furn_{60 + i}', k, a, b, c, wide=i != 1)
    vases = [('#c96a4a', 'vase'), ('#9dbf8a', 'urn'), ('#f2a33a', 'relic'), ('#8a6b4a', 'totem'), ('#b78cff', 'obelisk'), ('#bfe6ff', 'vase'), ('#ffd27a', 'urn'), ('#ffb3cf', 'fountain')]
    for i, (c, k) in enumerate(vases): C[68 + i] = keepsake(f'furn_{68 + i}', k, c)
    C[76] = record_console('furn_76'); C[77] = music_box('furn_77'); C[78] = album('furn_78'); C[79] = trophy('furn_79')
    C[80] = aquarium('furn_80', on); C[81] = telescope('furn_81'); C[82] = star_chart('furn_82'); C[83] = shrine('furn_83')
    C[84] = sofa('furn_84', LINEN, OAK, SAGE, width=2.9, corner=True)
    C[85] = rug('furn_85', 'medallion', '#f4a33a', '#fff1c4', '#b8661f'); C[86] = rug('furn_86', 'stripes', '#5b6577', '#8f9aad', '#3b4250', wide=False)
    C[87] = table('furn_87', WALNUT, WALNUT, h=.48, w=2.6, d=.9, decor=[p_books(-.8, 0), p_cup(.4, .1), p_plant(1.0, -.1)])
    C[88] = table('furn_88', OAK, DARK, h=.82, w=2.7, d=.9, drawers=True, decor=[p_paper(-.5, 0), p_lamp(-1.1, -.2), p_books(.8, -.1)])
    C[89] = television('furn_89', on)
    C[90] = icebox('furn_90', on); C[91] = counter('furn_91', WHITE, '#9fb3c4', 'sink')
    C[92] = frame_art('furn_92', 'dusk', DARK); C[93] = frame_art('furn_93', 'blossom', GOLD); C[94] = frame_art('furn_94', 'pine', OAK)
    C[95] = planter('furn_95', '#e7d7c1', '#3f8f3a', '#ffffff', 'bush', 2); C[96] = planter('furn_96', '#3a3a55', '#4f8a5a', '#e6c8ff', 'bush', 2)
    plush_list = [('#8a5a33', 'round'), ('#fbf3ea', 'tall'), ('#e3762f', 'point'), ('#f6b2b8', 'round'), ('#9ff4ff', 'round'), ('#79b35a', 'frog'), ('#ffcf2e', 'wing')]
    for i, (c, e) in enumerate(plush_list): C[97 + i] = plush(f'furn_{97 + i}', c, e)
    for i, fn in enumerate((toy_train, toy_boat, toy_duck, toy_rocket, toy_xylo, toy_castle, snow_globe)): C[104 + i] = fn(f'furn_{104 + i}')
    C[111] = rug('furn_111', 'petal', '#ffe0ea', '#e2405e', '#b8285b'); C[112] = rug('furn_112', 'moss', '#5f8f4a', '#7cb35a', '#3f6b2f'); C[113] = rug('furn_113', 'checker', '#cfe8ff', '#ffffff', '#7fb2dd')
    C[114] = cocoa('furn_114'); C[115] = cake('furn_115'); C[116] = bedtime('furn_116'); C[117] = planter('furn_117', '#c96a4a', '#ffb3cf', '#ffffff', 'tree', st)
    C[118] = light_piece('furn_118', 'orbit', hue('#d8f3ff'), GOLD, on)
    for i, (c, mc) in enumerate((('#ffb36b', COPPER), ('#8ff0ff', '#3a8a9a'), ('#e6d8ff', '#3a3550'))): C[119 + i] = light_piece(f'furn_{119 + i}', 'sconce', hue(c), mc, on)
    for i, k in enumerate(('lagoon', 'alpine', 'dawn')): C[122 + i] = frame_art(f'furn_{122 + i}', k, DARK if i else WALNUT, size=(2.94, 1.93))
    for i, c in enumerate((CREAM, '#e2405e', '#9fe0ff')): C[125 + i] = light_piece(f'furn_{125 + i}', 'candles', hue(c), GOLD, on)
    C[128] = rug('furn_128','moon','#222c55','#ffdc8c','#6b579a')
    C[129] = rug('furn_129','butterfly','#e4c1ed','#bf5d9f','#744979')
    C[130] = rug('furn_130','fern','#234f48','#9dcf8f','#d1af75',wide=False)
    C[131] = rug('furn_131','dream','#5c3e86','#65b8bf','#e8c5e5')
    for i,k in enumerate(('tea','mushroom','terrarium','orrery')): C[132+i]=tabletop(f'furn_{132+i}',k)
    C[136]=firepit('furn_136',False,on); C[137]=firepit('furn_137',True,on)
    C[138]=garden_lamp('furn_138',hue('#ffd18a'),False,on); C[139]=garden_lamp('furn_139',hue('#ffa4ce'),True,on)
    return C

# ------------------------------------------------------------------ one-off pieces
def clear_glass(c='#e6f8ff', a=34):
    """Almost invisible pane: a faint tint and a thin lighter rim. No streaks."""
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                rim = x == 0 or y == 0 or x == f.w - 1 or y == f.h - 1
                f.img.putpixel((f.ox + x, f.oy + y), (*rgb(shade(c, .3) if rim else c), 120 if rim else a))
    return p
def reef_wall():
    """Back of the tank: deep blue water fading up, sun rays and soft kelp silhouettes."""
    def fn(d, W, H, ff):
        for y in range(H):
            t = y / H
            d.line((0, y, W, y), fill=(*rgb(mix('#7fe0ff', '#0d4f8a', t)), 255))
        for i in range(5):
            x0 = W * (.08 + i * .21)
            for y in range(int(H * .7)):
                t = y / H; xa = x0 + W * .08 * t
                base = mix('#7fe0ff', '#0d4f8a', t)
                d.line((xa, y, xa + W * .04, y), fill=(*rgb(mix(base, '#e8fbff', .22 * (1 - t / .7))), 255))
        for i in range(9):
            x = W * (.04 + i * .115); h = H * (.35 + .25 * ((i * 7) % 5) / 4)
            for k in range(0, int(h), max(2, H // 24)):
                sway = math.sin(k / H * 9 + i) * W * .012
                d.ellipse((x + sway - W * .012, H - k - H * .03, x + sway + W * .012, H - k), fill=(*rgb('#1f7a5a'), 255))
        for i in range(14):
            x = (i * 37 % 100) / 100 * W; y = (i * 53 % 100) / 100 * H * .8
            r = W * .004 + (i % 3) * W * .002
            d.ellipse((x - r, y - r, x + r, y + r), outline=(*rgb('#dff8ff'), 200))
    return sprite(fn)
def pebbles(c='#f0d9a0'):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                h_ = (x * 928371 + y * 123457) % 97
                col = c if h_ > 20 else ['#e2c88a', '#cfa66f', '#9ac7d8', '#f7b6a8', '#ffffff'][h_ % 5]
                f.set(x, y, shade(col, -.06 if (x + y) % 3 == 0 else 0))
    return p
def aquarium(name, on, small=False):
    """A wide living-room tank: walnut cabinet, crystal-clear glass, a reef scene inside.
    The fish are separate models that swim around in it."""
    fb = F(name); W = 2.86; D = .82; base = .5; H = .98; top = base + H
    fb.add('stand', 0, 0, 0, W + .04, base, D + .04, {'*': plank(WALNUT), 'south': drawer_front(WALNUT, rows=1), 'up': plank(shade(WALNUT, .1))})
    for sx in (-1, 0, 1): fb.add(f'knob{sx}', sx * .9, .2, D / 2 + .03, .08, .04, .02, metal(BRASS))
    fb.add('back', 0, base, -D / 2 + .02, W - .04, H - .02, .02, {'south': reef_wall(), '*': solid('#0d4f8a')})
    fb.add('sand', 0, base, 0, W - .06, .08, D - .06, {'*': pebbles(), 'south': solid('#e2c88a')})
    fb.add('water', 0, base + .08, 0, W - .08, H - .2, D - .08, {'*': clear_glass('#6fd3ff', 46), 'up': clear_glass('#9fe6ff', 90)}, light=10 if on else None)
    # reef props
    fb.add('rock1', -1.0, base + .08, -.12, .4, .22, .3, solid('#7d8a99')); fb.add('rock1b', -1.06, base + .3, -.12, .24, .14, .2, solid('#8f9caa'))
    fb.add('arch', .75, base + .08, -.1, .1, .3, .2, solid('#a69a8a')); fb.add('arch2', 1.15, base + .08, -.1, .1, .3, .2, solid('#a69a8a')); fb.add('arch3', .95, base + .38, -.1, .5, .1, .2, solid('#b8ab99'))
    fb.add('chest', -.2, base + .08, -.18, .22, .14, .14, {'*': plank('#7a4a2a'), 'up': solid(GOLD)}, rot=('y', 18))
    for i, (x, z, c, h) in enumerate([(-1.25, .1, '#ff6fa8', .26), (-.55, -.2, '#ff9b42', .2), (.35, .15, '#c86bff', .24), (1.25, .12, '#ff5f6d', .18), (.1, -.25, '#ffd23a', .16)]):
        fb.add(f'coral{i}', x, base + .08, z, .12, h, .12, gem(c), light=4 if on else None)
        fb.add(f'coralb{i}', x + .07, base + .08 + h * .5, z, .08, h * .6, .08, gem(shade(c, .15)))
    for i, x in enumerate((-1.35, -.8, -.35, .5, 1.0, 1.32)):
        hh = .45 + (i % 3) * .14
        fb.add(f'kelp{i}', x, base + .08, -.25 + (i % 2) * .12, .14, hh, 0, {'south': leaves('#3fbf6a', None, .85), 'north': leaves('#2f9f5a', None, .85)}, rot=('y', 25 * (1 if i % 2 else -1)))
    fb.add('bubbler', 1.2, base + .08, -.3, .06, .06, .06, metal(IRON))
    # crystal-clear glass with a slim black frame
    fb.add('glass', 0, base, 0, W, H, D, {'south': clear_glass(), 'east': clear_glass(), 'west': clear_glass(), 'north': clear_glass(), 'up': clear_glass('#e6f8ff', 0)})
    for sx in (-1, 1):
        for sz in (-1, 1): fb.add(f'post{sx}{sz}', sx * (W / 2 - .015), base, sz * (D / 2 - .015), .03, H, .03, metal(BLACK, .2))
    for sz in (-1, 1): fb.add(f'rimz{sz}', 0, top - .03, sz * (D / 2 - .015), W, .03, .03, metal(BLACK, .2)); fb.add(f'botz{sz}', 0, base, sz * (D / 2 - .015), W, .03, .03, metal(BLACK, .2))
    fb.add('lid', 0, top, -.1, W + .02, .04, D * .55, metal(BLACK, .2))
    fb.add('lamp', 0, top - .01, -.1, W * .8, .02, .1, glow('#e8fbff'), light=15 if on else None, shade=False)
    return fb
def fish_model(name, c, stripe=None, fin=None):
    fb = F(name); fin = fin or shade(c, -.2); stripe = stripe or WHITE
    def side(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                f.set(x, y, shade(c, .12 - .25 * y / max(1, f.h)))
        sx = f.w // 3
        for y in range(f.h): f.set(sx, y, stripe); f.set(min(f.w - 1, sx + 1), y, stripe)
    body = {'*': side, 'up': solid(shade(c, .15)), 'down': solid(shade(c, -.2))}
    fb.add('body', 0, 0, 0, .16, .1, .06, body)
    fb.add('nose', .095, .02, 0, .03, .06, .045, solid(shade(c, .05)))
    fb.add('tail', -.11, -.01, 0, .06, .12, .015, solid(fin))
    fb.add('dorsal', -.01, .1, 0, .07, .035, .012, solid(fin))
    for sz in (-1, 1): fb.add(f'eye{sz}', .06, .05, sz * .031, .022, .022, .004, {'*': solid(BLACK), 'south' if sz > 0 else 'north': lambda f: (f.fill(BLACK), f.set(0, 0, WHITE))})
    return fb
def piano(name):
    fb = F(name)
    fb.add('body', 0, .26, -.2, .96, .7, .5, {'*': wood('#8a1f3a'), 'south': wood('#a52a4a')})
    for sx in (-1, 1): fb.add(f'leg{sx}', sx * .42, 0, .05, .08, .5, .08, wood('#8a1f3a'))
    fb.add('keybed', 0, .5, .12, .92, .08, .22, wood('#8a1f3a'))
    fb.add('keys', 0, .58, .14, .86, .02, .16, {'up': sprite(lambda d, W, H, ff: (d.rectangle((0, 0, W, H), fill=(255, 255, 255, 255)), [d.line((W * i / 14, 0, W * i / 14, H), fill=(*rgb('#888'), 255)) for i in range(14)], [d.rectangle((W * (i + .65) / 14, 0, W * (i + 1.25) / 14, H * .6), fill=(*rgb(BLACK), 255)) for i in range(14) if i % 7 not in (2, 6)])), '*': solid(WHITE)})
    fb.add('sheet', 0, .96, -.02, .4, .24, .02, {'south': sprite(lambda d, W, H, ff: (d.rectangle((0, 0, W, H), fill=(*rgb(CREAM), 255)), [d.line((2, H * (.2 + i * .15), W - 2, H * (.2 + i * .15)), fill=(*rgb('#888'), 255)) for i in range(5)])), '*': solid(CREAM)}, rot=('x', -12))
    fb.add('bench', 0, 0, .36, .62, .22, .26, plank(WALNUT)); fb.add('bench_pad', 0,.22,.36,.60,.09,.25,cushion('#7666a1'))
    fb.add('candle', .36, .96, -.24, .06, .14, .06, ceramic(CREAM)); fb.add('cflame', .36, 1.1, -.24, .03, .05, .03, glow('#ffd27a'), light=12, shade=False)
    return fb
def pavilion(name):
    fb = F(name)
    fb.add('floor', 0, 0, 0, .98, .12, .98, tile('#e8e0f0', '#d6cce6'))
    for sx in (-1, 1):
        for sz in (-1, 1): fb.add(f'col{sx}{sz}', sx * .38, .12, sz * .38, .1, 1.0, .1, ceramic('#f4f0fa'))
    fb.add('roof', 0, 1.12, 0, .98, .1, .98, ceramic('#b39ddb')); fb.add('roof2', 0, 1.22, 0, .6, .1, .6, ceramic('#9a84c9'))
    fb.add('star', 0, .55, 0, .32, .32, .32, glow('#fff4b0'), light=15, shade=False, rot=('y', 45))
    return fb
def keepsake(name, kind, c):
    fb = F(name)
    if kind == 'vase':
        fb.add('base', 0, 0, 0, .3, .06, .3, ceramic(shade(c, -.1))); fb.add('body', 0, .06, 0, .4, .42, .4, ceramic(c, band=WHITE)); fb.add('neck', 0, .48, 0, .2, .18, .2, ceramic(c)); fb.add('lip', 0, .64, 0, .28, .05, .28, ceramic(shade(c, .1)))
        fb.add('flowers', 0, .66, 0, .34, .16, .34, leaves('#5aa83e', '#ffffff', .6))
    elif kind == 'urn':
        fb.add('foot', 0, 0, 0, .3, .1, .3, ceramic(c)); fb.add('body', 0, .1, 0, .5, .4, .5, ceramic(c, band=GOLD)); fb.add('top', 0, .5, 0, .34, .1, .34, ceramic(shade(c, .1)))
        for sx in (-1, 1): fb.add(f'handle{sx}', sx * .29, .28, 0, .06, .18, .06, metal(GOLD))
    elif kind == 'relic':
        fb.add('stand', 0, 0, 0, .44, .2, .44, plank(DARK)); fb.add('amber', 0, .2, 0, .3, .42, .3, glass('#ffb347', 200), rot=('y', 45)); fb.add('bug', 0, .32, 0, .08, .06, .06, solid('#5b3a1f'))
    elif kind == 'totem':
        for i, cc in enumerate(('#8a6b4a', '#a07a52', '#c98a5a')): fb.add(f't{i}', 0, i * .22, 0, .34 - i * .03, .22, .34 - i * .03, {'*': wood(cc), 'south': layered(wood(cc), lambda f: [f.set(x, f.h // 2, '#3b2a1a') for x in range(2, f.w - 2)])})
        fb.add('cap', 0, .66, 0, .46, .1, .46, ceramic('#b8285b'))
        for i in range(5): fb.add(f'spore{i}', -.2 + i * .1, .8 + (i % 2) * .08, 0, .04, .04, .04, glow('#c8ff9a'), light=10, shade=False)
    elif kind == 'obelisk':
        fb.add('base', 0, 0, 0, .4, .1, .4, ceramic('#3a3550')); fb.add('crystal', 0, .1, 0, .24, .6, .24, gem(c), light=9, rot=('y', 45)); fb.add('tip', 0, .7, 0, .14, .12, .14, gem(shade(c, .3)), light=9, rot=('y', 45))
    elif kind == 'fountain':
        fb.add('basin', 0, 0, 0, .9, .26, .9, ceramic('#e8e0d0')); fb.add('water', 0, .2, 0, .78, .02, .78, glass('#6fd0ff', 200))
        fb.add('pillar', 0, .26, 0, .14, .4, .14, ceramic('#e8e0d0')); fb.add('bowl', 0, .62, 0, .4, .1, .4, ceramic('#e8e0d0'))
        fb.add('lotus', 0, .72, 0, .3, .1, .3, {'up': sprite(lambda d, W, H, ff: d.polygon(__import__('art.cosmetics', fromlist=['x']).star_pts(W / 2, H / 2, W / 2, W / 4, 6), fill=(*rgb(c), 255))), '*': solid(c)})
    return fb
def record_console(name):
    fb = F(name)
    fb.add('cab', 0, .08, 0, .96, .5, .6, {'*': plank(WALNUT), 'south': layered(plank(WALNUT), lambda f: [f.set(x, y, shade(WALNUT, -.35)) for y in range(f.h // 4, f.h - 2) for x in range(2, f.w - 2) if (x // 2) % 2 == 0])})
    legs4(fb, .9, .55, .08, WALNUT, .05)
    fb.add('deck', 0, .58, 0, .5, .04, .5, metal(BLACK, .2)); fb.add('disc', 0, .62, 0, .38, .01, .38, sprite(lambda d, W, H, ff: (d.ellipse((0, 0, W - 1, H - 1), fill=(*rgb('#1a1a1f'), 255)), d.ellipse((W * .38, H * .38, W * .62, H * .62), fill=(*rgb('#ff5d8f'), 255)))))
    fb.add('arm', .2, .62, -.1, .04, .04, .3, metal(IRON), rot=('y', 20))
    fb.add('crate', -.38, .58, .1, .18, .22, .3, {'*': plank(OAK), 'up': books})
    return fb
def music_box(name):
    fb = F(name)
    fb.add('box', 0, 0, 0, .34, .16, .26, {'*': wood('#8a3a5a'), 'south': layered(wood('#8a3a5a'), lambda f: f.set(f.w // 2, f.h // 2, GOLD))})
    fb.add('lid', 0, .16, -.12, .34, .2, .02, {'*': wood('#8a3a5a'), 'south': solid('#c8e6ff')}, rot=('x', -20, (0, .16, -.12)))
    fb.add('dancer', 0, .16, .02, .05, .14, .05, ceramic('#ffb3cf')); fb.add('crank', .2, .06, 0, .06, .02, .02, metal(GOLD))
    return fb
def album(name):
    fb = F(name)
    fb.add('cover', 0, 0, 0, .44, .08, .34, {'*': cushion('#8a2c4f', tuft=False), 'up': layered(cushion('#8a2c4f', tuft=False), sprite(lambda d, W, H, ff: d.polygon(__import__('art.cosmetics', fromlist=['x']).heart_pts(W / 2, H / 2, H * .5), fill=(*rgb(GOLD), 255))))})
    fb.add('photo', .12, .08, .08, .14, .005, .12, solid('#9fd8ff'), rot=('y', 15))
    return fb
def trophy(name):
    fb = F(name)
    fb.add('base', 0, 0, 0, .3, .12, .3, plank(DARK)); fb.add('stem', 0, .12, 0, .08, .18, .08, metal(GOLD)); fb.add('cup', 0, .3, 0, .3, .26, .3, metal(GOLD, .6))
    for sx in (-1, 1): fb.add(f'h{sx}', sx * .2, .36, 0, .06, .14, .04, metal(GOLD))
    fb.add('ball', 0, .56, 0, .16, .16, .16, sprite(lambda d, W, H, ff: (d.rectangle((0, 0, W, H), fill=(255, 255, 255, 255)), d.rectangle((W * .35, H * .35, W * .65, H * .65), fill=(*rgb(BLACK), 255)))))
    return fb
def telescope(name):
    fb = F(name)
    for i, a in enumerate((0, 120, 240)):
        r = math.radians(a); fb.add(f'leg{i}', math.sin(r) * .18, 0, math.cos(r) * .18, .04, .7, .04, wood(DARK), rot=('x' if i == 0 else 'z', (-15 if i == 0 else (15 if i == 1 else -15)), (math.sin(r) * .18, 0, math.cos(r) * .18)))
    fb.add('tube', 0, .7, 0, .14, .14, .7, {'*': metal(BRASS, .5), 'south': solid('#7fd6ff')}, rot=('x', -25, (0, .77, 0)))
    fb.add('eyep', 0, .66, -.34, .06, .06, .1, metal(BLACK), rot=('x', -25, (0, .77, 0)))
    return fb
def star_chart(name):
    fb = F(name)
    fb.add('stand', 0, 0, 0, .3, .06, .3, plank(DARK)); fb.add('pole', 0, .06, 0, .05, .5, .05, wood(DARK))
    fb.add('board', 0, .4, .04, .7, .55, .04, {'*': plank(DARK), 'south': sprite(lambda d, W, H, ff: (d.rectangle((0, 0, W, H), fill=(*rgb('#1c2251'), 255)), [d.point((W * ((i * 37) % 97) / 97, H * ((i * 53) % 89) / 89), fill=(255, 255, 220, 255)) for i in range(40)], d.line((W * .2, H * .3, W * .45, H * .2, W * .6, H * .45, W * .8, H * .35), fill=(*rgb('#9fd8ff'), 255))))}, rot=('x', -15))
    return fb
def shrine(name):
    fb = F(name)
    fb.add('base', 0, 0, 0, .9, .14, .7, ceramic('#c9b8a0')); fb.add('step', 0, .14, -.06, .7, .1, .5, ceramic('#d9c8b0'))
    for sx in (-1, 1): fb.add(f'post{sx}', sx * .3, .24, -.1, .08, .7, .08, wood('#c0392b'))
    fb.add('beam', 0, .92, -.1, .86, .08, .12, wood('#c0392b')); fb.add('beam2', 0, .82, -.1, .7, .05, .08, wood('#c0392b'))
    fb.add('orb', 0, .26, -.1, .22, .22, .22, glow('#9fffc8'), light=13, shade=False)
    fb.add('moss', 0, .14, .2, .5, .04, .2, leaves('#5f8f4a', None, .9))
    return fb
def television(name, on):
    """Retro console with a big screen. The screen texture is an animated 'nature channel'."""
    fb = F(name)
    fb.add('console', 0, 0, -.05, 2.8, .46, .62, {'*': plank(WALNUT), 'south': drawer_front(WALNUT, rows=1)})
    for sx in (-1, 1):
        for sz in (-1, 1): fb.add(f'foot{sx}{sz}', sx * 1.3, -.0, sz * .22, .06, .04, .06, metal(BRASS))
    fb.add('stand', 0, .46, -.12, .5, .05, .3, metal(BLACK, .15)); fb.add('neck', 0, .51, -.16, .12, .16, .06, metal(BLACK, .15))
    fb.add('bezel', 0, .62, -.16, 2.3, 1.0, .08, {'*': metal('#22232b', .15), 'south': solid('#22232b')})
    screen = Box('screen', (8 + U(-1.08), U(.68), 8 + U(-.16 + .041)), (8 + U(1.08), U(1.56), 8 + U(-.16 + .041)),
                 {'south': 'TV' if on else solid('#14151c')}, light=15 if on else None, shade=not on)
    fb.boxes.append(screen)
    fb.add('led', 1.05, .64, -.115, .03, .02, .005, {'south': solid('#7dff8a' if on else '#3a3a3a')}, light=15 if on else None, shade=False)
    fb.add('plant', -1.15, .46, .05, .2, .3, .2, leaves('#4f9a3a')); fb.add('pot', -1.15, .46, .05, .16, .12, .16, ceramic(CORAL))
    fb.add('remote', .9, .46, .1, .08, .02, .18, solid(BLACK))
    fb.add('speaker', 1.2, .46, -.1, .2, .5, .2, {'*': plank(WALNUT), 'south': sprite(lambda d, W, H, ff: (d.rectangle((0, 0, W, H), fill=(*rgb(WALNUT), 255)), d.ellipse((W * .2, H * .45, W * .8, H * .85), fill=(*rgb('#2a2a33'), 255)), d.ellipse((W * .35, H * .12, W * .65, H * .35), fill=(*rgb('#2a2a33'), 255))))})
    return fb
def icebox(name, on):
    fb = F(name)
    fb.add('body', 0, 0, -.05, .9, 1.9, .8, {'*': ceramic('#c9ecf2'), 'south': layered(ceramic('#c9ecf2'), lambda f: [f.set(x, f.h // 3, shade('#c9ecf2', -.3)) for x in range(f.w)])})
    fb.add('handle1', .34, 1.4, .36, .05, .3, .05, metal(IRON)); fb.add('handle2', .34, .5, .36, .05, .4, .05, metal(IRON))
    fb.add('magnet1', -.15, 1.1, .355, .1, .1, .01, {'south': spr_heart_local('#ff5d7d')}); fb.add('magnet2', .1, .9, .355, .08, .08, .01, solid('#7fd6ff'))
    fb.add('feet', 0, 0, -.05, .8, .04, .7, solid('#888'))
    return fb
def spr_heart_local(c):
    from .cosmetics import spr_heart
    return spr_heart(c)
def toy_train(name):
    fb = F(name)
    fb.add('cab', -.12, .1, 0, .26, .26, .3, cushion('#2e86c1', tuft=False)); fb.add('boiler', .14, .1, 0, .34, .18, .24, metal('#c0392b', .3))
    fb.add('chimney', .24, .28, 0, .07, .14, .07, metal(BLACK)); fb.add('roof', -.12, .36, 0, .3, .04, .34, metal(GOLD))
    for sx in (-1, 0, 1):
        for sz in (-1, 1): fb.add(f'w{sx}{sz}', sx * .16, 0, sz * .16, .14, .14, .04, sprite(lambda d, W, H, ff: (d.ellipse((0, 0, W - 1, H - 1), fill=(*rgb(BLACK), 255)), d.ellipse((W * .35, H * .35, W * .65, H * .65), fill=(*rgb(GOLD), 255)))) if False else metal(BLACK, .2))
    return fb
def toy_boat(name):
    fb = F(name)
    fb.add('hull', 0, 0, 0, .66, .14, .26, wood('#8a4b2a')); fb.add('deck', 0, .14, 0, .6, .02, .22, plank(BIRCH))
    fb.add('mast', 0, .16, 0, .03, .56, .03, wood(DARK)); fb.add('sail', .1, .26, 0, .3, .42, 0, {'south': sprite(lambda d, W, H, ff: d.polygon([(0, 0), (W, H), (0, H)], fill=(255, 255, 255, 255))), 'north': sprite(lambda d, W, H, ff: d.polygon([(W, 0), (0, H), (W, H)], fill=(255, 255, 255, 255)))})
    fb.add('flag', -.02, .7, 0, .12, .06, 0, {'south': solid('#d6283f'), 'north': solid('#d6283f')})
    return fb
def toy_duck(name):
    fb = F(name)
    fb.add('body', 0, 0, 0, .3, .2, .42, cushion('#ffd23a', tuft=False)); fb.add('head', 0, .18, .1, .22, .22, .2, {'*': cushion('#ffd23a', tuft=False), 'south': plush_face('#ffd23a')})
    fb.add('beak', 0, .21, .23, .1, .05, .07, solid('#ff8a1a'))
    fb.add('tail', 0, .14, -.22, .14, .1, .08, cushion('#ffd23a', tuft=False), rot=('x', -20, (0, .14, -.22)))
    for sx in (-1, 1): fb.add(f'wing{sx}', sx * .16, .05, -.02, .03, .1, .2, cushion('#f2c21f', tuft=False))
    return fb
def toy_rocket(name):
    fb = F(name)
    fb.add('body', 0, .1, 0, .2, .4, .2, ceramic(WHITE, band='#d6283f')); fb.add('nose', 0, .5, 0, .14, .1, .14, ceramic('#d6283f')); fb.add('nose2', 0, .6, 0, .07, .06, .07, ceramic('#d6283f'))
    fb.add('window', 0, .35, .101, .1, .1, .005, {'south': spr_circle_local('#7fd6ff')})
    for sx in (-1, 1): fb.add(f'fin{sx}', sx * .14, .06, 0, .08, .16, .04, ceramic('#d6283f'))
    fb.add('flame', 0, 0, 0, .1, .1, .1, glow('#ffb347'), light=12, shade=False)
    return fb
def spr_circle_local(c):
    from .cosmetics import spr_circle
    return spr_circle(c)
def toy_xylo(name):
    fb = F(name)
    fb.add('frame', 0, 0, 0, .72, .05, .42, plank(SPRUCE))
    for j, c in enumerate(('#e74c3c', '#e67e22', '#f1c40f', '#2ecc71', '#3498db', '#9b59b6')):
        fb.add(f'bar{j}', (j - 2.5) * .11, .05, 0, .094, .04, .4 - j * .04, metal(c, .3))
    fb.add('mallet', .2, .1, .18, .02, .02, .26, wood(OAK), rot=('y', 30)); fb.add('mhead', .28, .1, .28, .05, .05, .05, solid('#d6283f'))
    return fb
def toy_castle(name):
    fb = F(name)
    fb.add('base', 0, 0, 0, .66, .06, .5, cushion('#3498db', tuft=False))
    for j in (-1, 0, 1):
        h = .44 if j == 0 else .28
        fb.add(f't{j}', j * .2, .06, 0, .18, h, .2, {'*': plank('#e8d8b0'), 'south': layered(plank('#e8d8b0'), lambda f: [f.set(x, y, '#5b3a1f') for y in range(f.h - 4, f.h) for x in range(f.w // 2 - 1, f.w // 2 + 1)])})
        fb.add(f'r{j}', j * .2, .06 + h, 0, .22, .08, .24, ceramic('#d6283f'))
    fb.add('flag', 0, .6, 0, .1, .06, 0, {'south': solid('#f1c40f'), 'north': solid('#f1c40f')})
    return fb
def snow_globe(name):
    fb = F(name)
    fb.add('base', 0, 0, 0, .36, .1, .36, plank(WALNUT)); fb.add('globe', 0, .1, 0, .32, .32, .32, {'*': glass('#e8f8ff', 80)})
    fb.add('tree', 0, .12, 0, .12, .18, .12, leaves('#2e7d4f', '#ffffff', .9)); fb.add('snow', 0, .1, 0, .3, .02, .3, solid(WHITE))
    return fb
def cocoa(name):
    fb = F(name)
    fb.add('tray', 0, 0, 0, .6, .03, .34, ceramic(WHITE))
    for sx, c in ((-1, '#7fd6ff'), (1, '#ff9cc0')):
        fb.add(f'mug{sx}', sx * .14, .03, 0, .16, .16, .16, ceramic(c)); fb.add(f'cocoa{sx}', sx * .14, .185, 0, .13, .006, .13, solid('#6b3f22'))
        fb.add(f'mm{sx}', sx * .14 + .02, .19, .02, .04, .03, .04, solid(WHITE)); fb.add(f'hd{sx}', sx * .24, .06, 0, .03, .08, .06, ceramic(c))
    return fb
def cake(name):
    fb = F(name)
    fb.add('plate', 0, 0, 0, .5, .03, .5, ceramic(WHITE)); fb.add('tier1', 0, .03, 0, .42, .16, .42, {'*': layered(fabric('#ffb3cf', weave=False), lambda f: [f.set(x, 1, WHITE) for x in range(f.w)]), 'up': solid('#fff1f6')})
    fb.add('tier2', 0, .19, 0, .28, .12, .28, {'*': fabric('#ff8fb5', weave=False), 'up': solid('#fff1f6')})
    for j in (-1, 0, 1): fb.add(f'berry{j}', j * .08, .31, (j % 2) * .04, .06, .06, .06, gem('#e2253f'))
    fb.add('candle', 0, .31, -.06, .03, .1, .03, ceramic('#7fd6ff')); fb.add('fl', 0, .41, -.06, .02, .03, .02, glow('#ffd27a'), light=12, shade=False)
    return fb
def bedtime(name):
    fb = F(name)
    for j, c in enumerate(('#2e86c1', '#c0392b', '#27ae60', '#8e44ad')):
        fb.add(f'b{j}', (j % 2) * .03, j * .08, 0, .42, .08, .3, {'*': fabric(c, weave=False), 'east': solid(CREAM), 'west': solid(CREAM)}, rot=('y', (j * 7) % 15 - 7))
    fb.add('open', 0, .32, 0, .36, .02, .26, {'up': sprite(lambda d, W, H, ff: (d.rectangle((0, 0, W, H), fill=(*rgb(CREAM), 255)), d.line((W / 2, 0, W / 2, H), fill=(*rgb('#bbb'), 255)), [d.line((W * .08, H * (.2 + i * .15), W * .42, H * (.2 + i * .15)), fill=(*rgb('#999'), 255)) for i in range(4)], d.ellipse((W * .6, H * .2, W * .9, H * .6), fill=(*rgb('#ffd27a'), 255)))), '*': solid(CREAM)})
    fb.add('glasses', .1, .34, .1, .14, .02, .04, solid('#8a6a3a'))
    return fb

# ------------------------------------------------------------------ build
WIDE = {7, 84, 87, 88, 89}
RUGS = {2, 60, 61, 62, 63, 64, 65, 66, 67, 85, 86, 111, 112, 113, 128, 129, 130, 131}
SWITCHABLE = {5, 8, 89, 90, 91, 118, 119, 120, 121, 125, 126, 127,136,137,138,139} | set(range(44, 52))
PLANTS = {3,117} | set(range(52, 60))
TINTED_LIGHTS = {5,8,118,119,120,121,125,126,127,138,139} | set(range(45,52))

TV_CHANNELS={0:'tv',2:'tv_aquarium',3:'tv_cosmos',4:'tv_dream',5:'tv_fire',6:'tv_rain'}
def tv_short(kind, W, H, t):
    """A readable miniature story on every active channel. Each ends with a
    gentle return to its opening shot, so it loops without a hard cut."""
    # Use a shared easing curve so little subjects pause at the important beats.
    u = (1-math.cos(math.tau*t))*.5
    im = scene(kind, W, H, t)
    d = ImageDraw.Draw(im)
    def dot(x,y,r,color):
        d.ellipse((x-r,y-r,x+r,y+r),fill=color)
    def bunny(x,y,scale=1,coat='#f5e5bf',flip=False):
        r=H*.092*scale
        dot(x,y-r*.2,r,coat)
        dot(x+r*.72*(1 if not flip else -1),y-r*.9,r*.71,coat)
        hx=x+r*.72*(1 if not flip else -1)
        for q in (-.26,.17):
            d.rounded_rectangle((hx+r*q-r*.16,y-r*2.38,hx+r*q+r*.16,y-r*1.25),radius=max(1,int(r*.15)),fill=coat)
        dot(hx+r*.25*(1 if not flip else -1),y-r*.98,r*.12,'#30283c')
        dot(x-r*.84*(1 if not flip else -1),y-r*.13,r*.35,'#fff4da')
    def sparkle(x,y,r):
        d.polygon([(x,y-r),(x+r*.23,y-r*.23),(x+r,y),(x+r*.23,y+r*.23),(x,y+r),(x-r*.23,y+r*.23),(x-r,y),(x-r*.23,y-r*.23)],fill='#fff3b8')
    if kind=='tv':
        # A tiny lighthouse welcomes the sailboat as it reaches the headland.
        x=W*.88;y=H*.56
        d.polygon([(W*.78,y),(W*.91,H*.46),(W,H*.49),(W,H*.67),(W*.82,H*.64)],fill='#557d61')
        d.rectangle((x-W*.022,H*.28,x+W*.022,y),fill='#fff1ce')
        d.rectangle((x-W*.022,H*.38,x+W*.022,H*.43),fill='#d75c50')
        d.polygon([(x-W*.038,H*.28),(x,H*.19),(x+W*.038,H*.28)],fill='#b04c55')
        if u>.72:
            light=Image.new('RGBA',im.size);ld=ImageDraw.Draw(light)
            ld.polygon([(x,H*.31),(W*.27,H*.23),(W*.27,H*.58)],fill=(255,231,157,92))
            im=Image.alpha_composite(im,light);d=ImageDraw.Draw(im);sparkle(x,H*.31,H*.055)
    elif kind=='tv_aquarium':
        # A treasure chest opens, releases a glowing pearl, and the fish circle it.
        x=W*.53;y=H*.84
        d.rounded_rectangle((x-W*.10,y-H*.075,x+W*.10,y+H*.075),radius=3,fill='#79554b')
        d.rectangle((x-W*.01,y-H*.075,x+W*.014,y+H*.075),fill='#ffd78e')
        lid=y-H*(.07+.12*u)
        d.rounded_rectangle((x-W*.10,lid-H*.035,x+W*.10,lid+H*.035),radius=3,fill='#dba076')
        if u>.3:
            py=y-H*(.12+.45*u);dot(x,py,H*.064,'#b3e4ff');dot(x,py,H*.032,'#fffbdc')
            for j in range(3):sparkle(x+W*(j-1)*.07,py+H*.12,H*.018)
    elif kind=='tv_cosmos':
        # A comet crosses the planet and blossoms into an orbiting constellation.
        x=W*(.1+.75*u);y=H*(.77-.55*u)
        for j in range(8,0,-1):
            dot(x-W*.018*j,y+H*.009*j,H*(.014+.002*(8-j)),'#927ac9')
        dot(x,y,H*.041,'#fffbd5')
        if u>.76:
            for j in range(5):sparkle(W*(.65+j*.055),H*(.18+.035*math.sin(j*2)),H*.027)
    elif kind=='tv_dream':
        # A little bunny walks to the enchanted mushroom, then watches the stars.
        x=W*(.15+.54*u);y=H*.88
        bunny(x,y,1,'#fff3df',t>.5)
        if u>.68:
            for j in range(3):sparkle(W*(.64+j*.07),H*(.35-j*.065),H*.035)
    elif kind=='tv_fire':
        # A sleepy cat pads onto the rug and curls up beside the hearth.
        x=W*(.13+.14*u);y=H*.89;r=H*.105
        dot(x,y-r*.2,r,'#c58c6e');dot(x+r*.6,y-r*.76,r*.58,'#d9a985')
        for j in (-1,1):
            hx=x+r*.6+j*r*.34
            d.polygon([(hx-r*.19,y-r*1.05),(hx,y-r*1.57),(hx+r*.22,y-r*1.01)],fill='#d9a985')
        d.arc((x-r*1.5,y-r*.45,x-r*.12,y+r*.53),20,280,fill='#e4b88d',width=max(2,int(r*.22)))
        if u>.7:
            d.text((x-r*.1,y-r*2.2),'z',fill='#fff3d7')
            d.text((x+r*.65,y-r*2.8),'z',fill='#fff3d7')
    elif kind=='tv_rain':
        # A bunny opens an umbrella; the rain clears to a tiny rainbow.
        x=W*(.19+.48*u);y=H*.86
        bunny(x,y,.96,'#f0d4aa',t>.5)
        if u<.73:
            r=H*.19;top=y-H*.31
            d.pieslice((x-r,top-r,x+r,top+r),180,360,fill='#e797ae')
            d.line((x,top,x,y-H*.09),fill='#654d79',width=2)
        else:
            for j,c in enumerate(('#f0a1a9','#f6d69b','#c3e2ae','#a0d7ed')):
                r=H*(.42-j*.035)
                d.arc((W*.75-r,H*.47-r,W*.75+r,H*.47+r),180,360,fill=c,width=max(2,int(H*.027)))
    return im

def tv_texture(out: Path, frames=96, w=64, h=27):
    folder=out/'assets/petcraft/textures/item';folder.mkdir(parents=True,exist_ok=True)
    for channel,kind in TV_CHANNELS.items():
        sq=Image.new('RGBA',(w,w*frames))
        for i in range(frames):
            fr=tv_short(kind,w*3,h*3,i/frames).resize((w,h),Image.BOX).resize((w,w),Image.NEAREST)
            sq.paste(fr,(0,i*w))
        name='tv_show' if channel==0 else f'tv_show_{channel}'
        sq.save(folder/f'{name}.png')
        (folder/f'{name}.png.mcmeta').write_text(json.dumps({'animation':{'frametime':3,'interpolate':False}}))

def build(out: Path):
    tv_texture(out)
    defs = {}
    for state in ('on', 'off', '0', '1','2','3','4','5','6'):
        for i, fb in catalog(state).items():
            if state in ('off',) and i not in SWITCHABLE: continue
            if state in ('0', '1') and i not in PLANTS: continue
            if state in ('2','3','4','5','6') and i not in TINTED_LIGHTS: continue
            defs.setdefault(i, {})[state] = fb
    for channel in TV_CHANNELS:
        if channel: defs[89][str(channel)]=television(f'furn_89_{channel}',True)
    for i, states in sorted(defs.items()):
        ms = []
        for st, fb in states.items():
            m = fb.model(); m.name = f'furn_{i}' if st == 'on' else f'furn_{i}_{st}'
            ms.append(m)
        # the TV screen face uses the animated texture instead of the atlas
        tv_boxes = [(m, b) for m in ms for b in m.boxes if b.paint.get('south') == 'TV']
        for m, b in tv_boxes: b.paint['south'] = solid('#000000')
        outs = export(ms, f'furn_{i}', out)
        for (m, b) in tv_boxes:
            mp = out / 'assets/petcraft/models/item' / f'{m.name}.json'
            j = json.loads(mp.read_text())
            j['textures']['tv'] = 'petcraft:item/tv_show'+('_'+m.name.rsplit('_',1)[1] if m.name not in ('furn_89','furn_89_off') else '')
            for el in j['elements']:
                if el['from'][2] == el['to'][2] and 'south' in el['faces'] and el.get('light_emission') == 15:
                    el['faces']['south'] = {'uv': [0, 0, 16, 16], 'texture': '#tv'}
            mp.write_text(json.dumps(j, separators=(',', ':')))
        disp = {'gui': {'rotation': [25, 215, 0], 'scale': [.55, .55, .55] if i in WIDE else [.62, .62, .62], 'translation': [0, -2, 0]}}
        cases = [(st, m_ref(f'furn_{i}_{st}')) for st in states if st != 'on']
        md = select(0, cases, m_ref(f'furn_{i}')) if cases else m_ref(f'furn_{i}')
        write_item(out, f'furn_{i}', md)
        for m in ms:
            mp = out / 'assets/petcraft/models/item' / f'{m.name}.json'
            j = json.loads(mp.read_text()); j['display'] = disp; mp.write_text(json.dumps(j, separators=(',', ':')))
        # Center and normalize only the menu copy. Keep actual room sizes,
        # placements, rotated parts and texture UVs exactly as they were.
        j = json.loads((out / 'assets/petcraft/models/item' / f'furn_{i}.json').read_text())
        elements = j['elements']
        lo = [min(e['from'][axis] for e in elements) for axis in range(3)]
        hi = [max(e['to'][axis] for e in elements) for axis in range(3)]
        middle = [(a+b)/2 for a,b in zip(lo,hi)]
        k = 12.8 / max(max(b-a for a,b in zip(lo,hi)), .1)
        def center(point):
            return [round(8+(v-middle[axis])*k,4) for axis,v in enumerate(point)]
        for el in elements:
            el['from'],el['to'] = center(el['from']),center(el['to'])
            if 'rotation' in el: el['rotation']['origin'] = center(el['rotation']['origin'])
            el['shade'] = False
        # Rugs tilt up to reveal the pattern; wall art is nearly straight-on.
        # Turned 180° so the wheel shows each piece's front (room pieces are placed turned the same way).
        rot = [62,170,0] if i in RUGS else [8,180,0] if 92<=i<=94 or 119<=i<=124 else [38,155,0]   # seen a little from above
        j['display'] = {'gui': {'rotation':rot, 'scale':[1,1,1]}}
        j['ambientocclusion'] = False
        j['gui_light'] = 'front'
        (out / 'assets/petcraft/models/item' / f'room_icon_{i}.json').write_text(json.dumps(j,separators=(',',':')))
        write_item(out, f'room_icon_{i}', m_ref(f'room_icon_{i}'))
    # aquarium fish
    fish = [('#ff8a1f', WHITE), ('#2fd6f0', '#1b3f9a'), ('#ffd23a', '#2a2a33'), ('#ff5fa8', WHITE), ('#3b6fff', '#ffd23a'), ('#e2405e', WHITE), ('#b46bff', '#ffd6ff'), ('#7dff6a', '#1f7a3a')]
    ms = []
    for k, (c, st_) in enumerate(fish):
        m = fish_model(f'furn_fish_{k}', c, st_).model(); m.name = f'furn_fish_{k}'; ms.append(m)
    export(ms, 'furn_fish', out)
    write_item(out, 'furn_fish', select(0, [(str(k), m_ref(f'furn_fish_{k}')) for k in range(8)], m_ref('furn_fish_0')))
    # Private floor light washes: soft colored translucent discs, not claimed as RGB block light.
    washes=[]
    for k,c in enumerate(('#ffd18a','#8aeaff','#ffa4ce','#cbb1ff','#a3f7a4','#ff9a4c')):
        def wash(f, c=c):
            for y in range(f.h):
                for x in range(f.w):
                    r=math.hypot((x+.5)/f.w*2-1,(y+.5)/f.h*2-1)
                    alpha=round(90*max(0,1-r)**1.25)
                    f.set(x,y,c,alpha)
        fb=F(f'room_glow_{k}');fb.add('wash',0,0,0,1,0,1,{'up':wash},light=15,shade=False)
        washes.append(fb.model())
    export(washes,'room_glows',out)
    for k in range(len(washes)): write_item(out,f'room_glow_{k}',m_ref(f'room_glow_{k}'))







