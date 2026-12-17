"""PetCraft art toolkit: textured cuboid models with hand-painted pixel atlases.

Every model is a list of boxes. Each box face gets its own rectangle in a per-model
texture atlas, painted by a painter function at DENSITY texels per model unit.
Output is a standard Java item model (elements + uv) plus one PNG atlas.
"""
from __future__ import annotations
import json, math, random, colorsys
from dataclasses import dataclass, field
from pathlib import Path
from PIL import Image

DENSITY = 2  # texels per model unit (1 unit = 1/16 block)
FACES = ('north', 'south', 'east', 'west', 'up', 'down')

# ---------------------------------------------------------------- colour helpers
def rgb(h):
    if isinstance(h, tuple): return h[:3]
    h = h.lstrip('#')
    if len(h) == 3: h = ''.join(ch * 2 for ch in h)
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def mix(a, b, t):
    a, b = rgb(a), rgb(b); return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))
def shade(c, k):
    """k<0 darker (towards a cooler hue), k>0 lighter (towards a warmer hue): painterly shading."""
    r, g, b = [x / 255 for x in rgb(c)]
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    if k < 0:
        l = max(0, l * (1 + k)); s = min(1, s * (1 - k * .25)); h = (h + k * -0.02) % 1
    else:
        l = min(1, l + (1 - l) * k); s = s * (1 - k * .15); h = (h - k * 0.01) % 1
    r, g, b = colorsys.hls_to_rgb(h, l, s)
    return (round(r * 255), round(g * 255), round(b * 255))
def jitter(c, rnd, amt=.05):
    return shade(c, (rnd.random() - .5) * 2 * amt)

# ---------------------------------------------------------------- face canvas
class Face:
    """A painter's view of one box face: w*h texels, (0,0)=top-left seen from outside."""
    def __init__(self, img, x, y, w, h, dir, box):
        self.img, self.ox, self.oy, self.w, self.h, self.dir, self.box = img, x, y, w, h, dir, box
        self.rnd = random.Random(hash((box.name, dir, w, h)) & 0xffffffff)
    def set(self, x, y, c, a=255):
        if 0 <= x < self.w and 0 <= y < self.h:
            if a < 255:
                old = self.img.getpixel((self.ox + x, self.oy + y))
                if old[3] > 0:
                    c = mix(old[:3], c, a / 255); a = 255
            self.img.putpixel((self.ox + x, self.oy + y), (*rgb(c), a))
    def get(self, x, y):
        return self.img.getpixel((self.ox + x, self.oy + y))
    def fill(self, c):
        for y in range(self.h):
            for x in range(self.w): self.set(x, y, c)
    def rect(self, x0, y0, x1, y1, c):
        for y in range(max(0, y0), min(self.h, y1)):
            for x in range(max(0, x0), min(self.w, x1)): self.set(x, y, c)
    # unit-space helpers (model units from the face's own top-left)
    def U(self, u): return int(round(u * DENSITY))

# ---------------------------------------------------------------- painters
def solid(c):
    def p(f: Face): f.fill(c)
    return p
def fur(c, belly=None, noise=.028, top=.10, bottom=-.18, edge=-.10, streak=True):
    """Soft fur: vertical light falloff, faint strand streaks, darker rim."""
    def p(f: Face):
        for y in range(f.h):
            t = y / max(1, f.h - 1)
            for x in range(f.w):
                k = 0
                if f.dir == 'up': k = top
                elif f.dir == 'down': k = bottom - .05
                else: k = top * (1 - t) * .6 + bottom * t * .8
                if (x == 0 or x == f.w - 1) and f.dir not in ('up', 'down') and f.w > 3: k += edge * .6
                col = shade(c, k)
                if belly and f.dir == 'down': col = shade(belly, -.08)
                if streak and f.rnd.random() < .12: col = shade(col, -.05 if f.rnd.random() < .6 else .04)
                f.set(x, y, jitter(col, f.rnd, noise))
    return p
def fabric(c, weave=True, trim=None, trim_w=1, stripe=None):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                k = .06 if f.dir == 'up' else (-.18 if f.dir == 'down' else -.10 * y / max(1, f.h))
                col = shade(c, k)
                if weave and (x + y) % 2 == 0: col = shade(col, -.035)
                if stripe and (x // stripe[1]) % 2 == 0: col = shade(stripe[0], k)
                f.set(x, y, jitter(col, f.rnd, .02))
        if trim and f.dir not in ('up', 'down'):
            f.rect(0, f.h - trim_w, f.w, f.h, shade(trim, -.05))
    return p
def metal(c, shine=.45):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                t = (x + y * 1.3) / max(1, f.w + f.h)
                k = shine * (1 - abs(t - .3) * 2.2) if f.dir != 'down' else -.3
                if f.dir == 'up': k += .1
                f.set(x, y, shade(c, max(-.35, min(.6, k))))
        if f.w > 2 and f.h > 2 and f.dir not in ('down',):
            f.set(1, 1, shade(c, .8))
    return p
def gem(c):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                d = (x / max(1, f.w - 1) - .3) ** 2 + (y / max(1, f.h - 1) - .3) ** 2
                f.set(x, y, shade(c, .55 - d * 1.4 if f.dir != 'down' else -.3))
        f.set(min(1, f.w - 1), min(1, f.h - 1), (255, 255, 255))
    return p
def wood(c, grain=True, planks=None, vertical=False):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                a, b = (y, x) if not vertical else (x, y)
                k = -.04 * ((a * 3 + (b // 7) * 5) % 4 == 0) if grain else 0
                if planks and a % planks == planks - 1: k -= .16
                if f.dir == 'up': k += .06
                elif f.dir == 'down': k -= .2
                f.set(x, y, jitter(shade(c, k), f.rnd, .025))
    return p
def glow(c):
    def p(f: Face):
        for y in range(f.h):
            for x in range(f.w):
                d = math.hypot(x - (f.w - 1) / 2, y - (f.h - 1) / 2) / max(1, max(f.w, f.h) / 2)
                f.set(x, y, shade(c, .45 * (1 - d)))
    return p
def layered(*ps):
    def p(f):
        for q in ps: q(f)
    return p

def sprite(fn, ss=4):
    """Paint a shape with PIL ImageDraw at ss× supersampling, downsampled with hard alpha."""
    from PIL import ImageDraw
    def p(f: Face):
        W, H = f.w * ss, f.h * ss
        im = Image.new('RGBA', (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
        fn(d, W, H, f)
        sm = im.resize((f.w, f.h), Image.BOX)
        for y in range(f.h):
            for x in range(f.w):
                r, g, b, a = sm.getpixel((x, y))
                if a >= 110:
                    k = 255 / max(1, a)
                    f.set(x, y, (min(255, round(r * k)), min(255, round(g * k)), min(255, round(b * k))))
    return p
class _Mirror:
    def __init__(self, f): self.f = f; self.w, self.h, self.dir, self.box, self.rnd = f.w, f.h, f.dir, f.box, f.rnd
    def set(self, x, y, c, a=255): self.f.set(self.w - 1 - x, y, c, a)
    def get(self, x, y): return self.f.get(self.w - 1 - x, y)
    def fill(self, c): self.f.fill(c)
    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1): self.set(x, y, c)
def mirrored(p):
    return lambda f: p(_Mirror(f))
def only(dirs, p):
    return lambda f: p(f) if f.dir in dirs else None

# ---------------------------------------------------------------- geometry
@dataclass
class Box:
    name: str
    frm: tuple
    to: tuple
    paint: dict  # dir -> painter, or '*' default
    rot: tuple | None = None  # (axis, angle, origin)
    skip: tuple = ()  # faces to omit
    shade: bool = True
    light: int | None = None
    tint: int | None = None
    uvrot: dict = field(default_factory=dict)
    logical: dict = field(default_factory=dict)  # actual face -> direction the painter was written for
    def size(self, d):
        x = self.to[0] - self.frm[0]; y = self.to[1] - self.frm[1]; z = self.to[2] - self.frm[2]
        return {'north': (x, y), 'south': (x, y), 'east': (z, y), 'west': (z, y), 'up': (x, z), 'down': (x, z)}[d]
    def painter(self, d):
        return self.paint.get(d, self.paint.get('*'))
    def moved(self, dx, dy, dz):
        o = None
        if self.rot: o = (self.rot[0], self.rot[1], tuple(a + b for a, b in zip(self.rot[2], (dx, dy, dz))))
        return Box(self.name, tuple(a + b for a, b in zip(self.frm, (dx, dy, dz))), tuple(a + b for a, b in zip(self.to, (dx, dy, dz))),
                   self.paint, o, self.skip, self.shade, self.light, self.tint, self.uvrot, self.logical)

SWAP = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east', 'up': 'up', 'down': 'down', '*': '*'}
def turn180(b: 'Box', cx=8.0, cz=8.0):
    """Rotate a box half a turn about the vertical axis through (cx, cz)."""
    f = lambda p: (2 * cx - p[0], p[1], 2 * cz - p[2])
    a, z = f(b.frm), f(b.to)
    frm = (min(a[0], z[0]), b.frm[1], min(a[2], z[2])); to = (max(a[0], z[0]), b.to[1], max(a[2], z[2]))
    rot = None
    if b.rot:
        ax, ang, org = b.rot
        rot = (ax, ang if ax == 'y' else -ang, f(org))
    paint = {SWAP[k]: v for k, v in b.paint.items()}
    uvrot = {SWAP[k]: v for k, v in b.uvrot.items()}
    for k in ('up', 'down'): uvrot[k] = (uvrot.get(k, 0) + 180) % 360
    skip = tuple(SWAP[s] for s in b.skip)
    logical = {SWAP[k]: b.logical.get(k, k) for k in FACES}
    return Box(b.name, frm, to, paint, rot, skip, b.shade, b.light, b.tint, uvrot, logical)

def box(name, center, size, paint, rot=None, **kw):
    """Box from its bottom-centre point (x, y, z) and size (w, h, d)."""
    cx, cy, cz = center; w, h, d = size
    if not isinstance(paint, dict): paint = {'*': paint}
    if rot is not None and len(rot) == 2: rot = (rot[0], rot[1], (cx, cy, cz))
    return Box(name, (cx - w / 2, cy, cz - d / 2), (cx + w / 2, cy + h, cz + d / 2), paint, rot, **kw)

class Model:
    def __init__(self, name):
        self.name = name; self.boxes: list[Box] = []
        self.display = None
    def add(self, *bs):
        for b in bs:
            if isinstance(b, (list, tuple)): self.add(*b)
            elif b is not None: self.boxes.append(b)
        return self
    def transformed(self, fn):
        m = Model(self.name); m.display = self.display
        for b in self.boxes: m.boxes.append(fn(b))
        return m
    def bounds(self):
        lo = [min(b.frm[i] for b in self.boxes) for i in range(3)]
        hi = [max(b.to[i] for b in self.boxes) for i in range(3)]
        return lo, hi

# ---------------------------------------------------------------- atlas packing + export
def _pack(rects, maxw):
    """Shelf packer. rects: list of (id, w, h). Returns positions, width, height."""
    order = sorted(rects, key=lambda r: -r[2])
    x = y = shelf = 0; pos = {}
    for rid, w, h in order:
        if x + w > maxw: x = 0; y += shelf; shelf = 0
        pos[rid] = (x, y); x += w; shelf = max(shelf, h)
    return pos, maxw, y + shelf

def _pow2(n):
    p = 16
    while p < n: p *= 2
    return p

def export(models: list[Model], tex_name: str, out_dir: Path, ns='petcraft', tex_folder='item', extra_display=None, min_size=16):
    """Export several models sharing ONE atlas texture. Returns list of model json dicts."""
    rects = []
    for mi, m in enumerate(models):
        for bi, b in enumerate(m.boxes):
            for d in FACES:
                if d in b.skip or b.painter(d) is None: continue
                w, h = b.size(d)
                if w <= 1e-6 or h <= 1e-6: continue
                tw, th = max(1, round(w * DENSITY)), max(1, round(h * DENSITY))
                rects.append(((mi, bi, d), tw, th))
    area = sum(w * h for _, w, h in rects)
    width = _pow2(max(min_size, int(math.sqrt(area) * 1.15), max((w for _, w, _ in rects), default=1)))
    while True:
        pos, W, H = _pack(rects, width)
        if H <= width: break
        width *= 2
    size = width
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    for (mi, bi, d), tw, th in rects:
        b = models[mi].boxes[bi]; x, y = pos[(mi, bi, d)]
        b.painter(d)(Face(img, x, y, tw, th, b.logical.get(d, d), b))
    tex_dir = out_dir / 'assets' / ns / 'textures' / tex_folder
    tex_dir.mkdir(parents=True, exist_ok=True)
    img.save(tex_dir / f'{tex_name}.png')
    outs = []
    for mi, m in enumerate(models):
        els = []
        for bi, b in enumerate(m.boxes):
            faces = {}
            for d in FACES:
                if d in b.skip or b.painter(d) is None: continue
                if min(b.size(d)) <= 1e-6: continue
                k = (mi, bi, d)
                if k not in pos: continue
                x, y = pos[k]; w, h = b.size(d)
                tw, th = max(1, round(w * DENSITY)), max(1, round(h * DENSITY))
                s = 16 / size
                uv = [round(x * s, 4), round(y * s, 4), round((x + tw) * s, 4), round((y + th) * s, 4)]
                f = {'uv': uv, 'texture': '#t'}
                if d in b.uvrot: f['rotation'] = b.uvrot[d]
                if b.tint is not None: f['tintindex'] = b.tint
                faces[d] = f
            el = {'from': [round(v, 4) for v in b.frm], 'to': [round(v, 4) for v in b.to], 'faces': faces}
            if b.rot:
                ax, ang, org = b.rot
                el['rotation'] = {'axis': ax, 'angle': ang, 'origin': [round(v, 4) for v in org]}
            if not b.shade: el['shade'] = False
            if b.light is not None: el['light_emission'] = b.light
            for i in range(3):
                if not (-16 <= el['from'][i] <= 32 and -16 <= el['to'][i] <= 32):
                    raise ValueError(f'{m.name}:{b.name} out of bounds {el["from"]} {el["to"]}')
            els.append(el)
        j = {'textures': {'t': f'{ns}:{tex_folder}/{tex_name}', 'particle': f'{ns}:{tex_folder}/{tex_name}'}, 'elements': els}
        if m.display: j['display'] = m.display
        elif extra_display: j['display'] = extra_display
        outs.append(j)
        mdir = out_dir / 'assets' / ns / 'models' / 'item'
        mdir.mkdir(parents=True, exist_ok=True)
        (mdir / f'{m.name}.json').write_text(json.dumps(j, separators=(',', ':')))
    return outs

def write_item(out_dir: Path, key: str, model_def: dict, ns='petcraft', **extra):
    d = out_dir / 'assets' / ns / 'items'; d.mkdir(parents=True, exist_ok=True)
    (d / f'{key}.json').write_text(json.dumps({'model': model_def, **extra}, separators=(',', ':')))
def m_ref(name, ns='petcraft'): return {'type': 'minecraft:model', 'model': f'{ns}:item/{name}'}
def select(index, cases, fallback=None):
    j = {'type': 'minecraft:select', 'property': 'minecraft:custom_model_data', 'index': index,
         'cases': [{'when': w, 'model': m} for w, m in cases]}
    j['fallback'] = fallback or {'type': 'minecraft:empty'}
    return j
def composite(models): return {'type': 'minecraft:composite', 'models': models}
