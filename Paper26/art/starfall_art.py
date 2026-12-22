"""Starfall Showdown art: six quest-giver skins (64x64 player skins shown on mannequins through the
profile skin patch) and six magic wand item sprites. All hand-drawn in code."""
import json
from pathlib import Path
from PIL import Image

def rgb(h):
    h = h.lstrip('#'); return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def shade(h, k):
    r, g, b = rgb(h)
    if k >= 0: return '#%02x%02x%02x' % tuple(int(c + (255 - c) * k) for c in (r, g, b))
    return '#%02x%02x%02x' % tuple(int(c * (1 + k)) for c in (r, g, b))

# ---------------------------------------------------------------------------------------- skins
BOXES = {  # name: (u, v, w, h, d) base layer; overlay offsets in OVER
    'head': (0, 0, 8, 8, 8), 'body': (16, 16, 8, 12, 4), 'rarm': (40, 16, 4, 12, 4), 'larm': (32, 48, 4, 12, 4),
    'rleg': (0, 16, 4, 12, 4), 'lleg': (16, 48, 4, 12, 4)}
OVER = {'head': (32, 0), 'body': (16, 32), 'rarm': (40, 32), 'larm': (48, 48), 'rleg': (0, 32), 'lleg': (0, 48)}

def faces(u, v, w, h, d):
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
            'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h)}

class Skin:
    def __init__(self): self.im = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    def paint(self, part, fn, over=False):
        u, v, w, h, d = BOXES[part]
        if over: u, v = OVER[part]
        for face, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for y in range(fh):
                for x in range(fw):
                    c = fn(face, x, y, fw, fh)
                    if c: self.im.putpixel((x0 + x, y0 + y), (*rgb(c), 255) if isinstance(c, str) else c)
    def px(self, part, face, x, y, c, over=False):
        u, v, w, h, d = BOXES[part]
        if over: u, v = OVER[part]
        x0, y0, _, _ = faces(u, v, w, h, d)[face]
        self.im.putpixel((x0 + x, y0 + y), (*rgb(c), 255))

def noise(x, y, s=0): return ((x * 928371 + y * 12547 + s * 7919) % 97) / 97.0

def person(skin, hair, eyes, shirt, pants, shoes, *, hair_style='short', beard=None, mouth='#a0524a', brows=None, glasses=None):
    S = Skin()
    def head(face, x, y, w, h):
        c = skin
        if face == 'top': return shade(hair, -.05 * noise(x, y))
        if face in ('back',) and y < 6 + (hair_style == 'long') * 2: return shade(hair, -.08 * noise(x, y, 1))
        if face in ('right', 'left') and (y < 3 or (y < 6 and (x < 2 if face == 'left' else x > 5))) : return shade(hair, -.06 * noise(x, y, 2))
        if face == 'front':
            if y < 2 or (y == 2 and x in (0, 7)): return shade(hair, -.05 * noise(x, y, 3))
            if hair_style == 'long' and x in (0, 7) and y < 7: return hair
        if face == 'bottom': return shade(skin, -.15)
        return shade(c, -.04 * noise(x, y, 4))
    S.paint('head', head)
    # face details
    for x, col in ((1, 'white'), (2, eyes), (5, eyes), (6, 'white')):
        S.px('head', 'front', x, 4, '#ffffff' if col == 'white' else col)
    S.px('head', 'front', 2, 4, shade(eyes, -.3)); S.px('head', 'front', 5, 4, shade(eyes, -.3))
    b = brows or shade(hair, -.25)
    for x in (1, 2, 5, 6): S.px('head', 'front', x, 3, b)
    S.px('head', 'front', 3, 5, shade(skin, -.12)); S.px('head', 'front', 4, 5, shade(skin, -.12))
    for x in (3, 4): S.px('head', 'front', x, 6, mouth)
    S.px('head', 'front', 1, 5, shade(skin, .12)); S.px('head', 'front', 6, 5, shade(skin, .12))
    if glasses:
        for x in (0, 1, 2, 3, 4, 5, 6, 7): S.px('head', 'front', x, 4, glasses) if x in (0, 3, 4, 7) else None
        for x in (1, 2, 5, 6): S.px('head', 'front', x, 4, '#ffffff' if x in (1, 6) else eyes)
    if beard:
        for y in range(5, 8):
            for x in range(8):
                if y == 5 and x in (3, 4): continue
                if y == 6 and x in (3, 4): S.px('head', 'front', x, y, mouth); continue
                if y >= 6 or x in (0, 1, 6, 7): S.px('head', 'front', x, y, shade(beard, -.08 * noise(x, y, 5)))
    def torso(face, x, y, w, h): return shirt(face, x, y, w, h) if callable(shirt) else shade(shirt, -.06 * noise(x, y, 6))
    S.paint('body', torso)
    def arm(face, x, y, w, h):
        if y >= h - 3: return shade(skin, -.03 * noise(x, y, 7))
        return torso(face, x, y + 2, w, h) if callable(shirt) else shade(shirt if not callable(shirt) else '#888888', -.06 * noise(x, y, 8))
    S.paint('rarm', arm); S.paint('larm', arm)
    def leg(face, x, y, w, h):
        if y >= h - 3 or face == 'bottom': return shade(shoes, -.1 * noise(x, y, 9))
        return pants(face, x, y, w, h) if callable(pants) else shade(pants, -.07 * noise(x, y, 10))
    S.paint('rleg', leg); S.paint('lleg', leg)
    return S

def build_skins(out: Path):
    d = out / 'assets/petcraft/textures/entity/starfall'; d.mkdir(parents=True, exist_ok=True)

    # 0 Sunny the Gardener: straw hat, green overalls over a white shirt
    def overalls(face, x, y, w, h):
        if face in ('front', 'back') and y < 4 and 2 <= x <= 5 and face == 'front': return '#5aa34a' if y > 0 else '#4b8c3e'
        if face == 'front' and y < 4 and x in (1, 6): return '#4b8c3e'
        if y >= 6: return shade('#5aa34a', -.08 * noise(x, y))
        return shade('#f4f1e6', -.05 * noise(x, y, 1))
    s = person('#e8b48c', '#c86a2b', '#3d6b2a', overalls, '#5aa34a', '#6b4425')
    s.px('body', 'front', 2, 6, '#e8c44a'); s.px('body', 'front', 5, 6, '#e8c44a')
    s.paint('head', lambda f, x, y, w, h: ('#e9c869' if f == 'top' or y < 2 else '#a5462e' if y == 2 else None) if f != 'bottom' else None, over=True)
    s.im.save(d / 'sunny.png')

    # 1 Professor Morel: red mushroom cap, grey beard, brown coat, round glasses
    def coat(face, x, y, w, h):
        if face == 'front' and x in (3, 4): return '#efe6d2' if y < 4 else '#5a3a22'
        if face == 'front' and x == 3 and y in (5, 8): return '#d8b25a'
        return shade('#7a4f2e', -.08 * noise(x, y, 2))
    s = person('#f0c9a6', '#b9b5ad', '#3a3a5a', coat, '#3f3a35', '#2a2320', beard='#cfcac2', glasses='#2b2b2b')
    def cap(f, x, y, w, h):
        if f == 'bottom': return None
        if f == 'top' or y < 3: return '#ffffff' if noise(x, y, 11) > .78 else '#c8322a'
        return None
    s.paint('head', cap, over=True)
    s.im.save(d / 'morel.png')

    # 2 Frost the Fisher: blue parka with a fur hood ring, red scarf
    def parka(face, x, y, w, h):
        if y < 2: return '#d6403a'                      # scarf
        if face == 'front' and x in (3, 4) and y > 2: return '#cfe3ef'
        return shade('#4f8fc7', -.08 * noise(x, y, 3))
    s = person('#f2d2bf', '#5b3b2a', '#2f5f8f', parka, '#2e3446', '#1d2230')
    s.paint('head', lambda f, x, y, w, h: ('#f3efe8' if (f == 'front' and (y < 2 or x in (0, 7))) or (f in ('left', 'right', 'back') and y < 7) or f == 'top' else None) if f != 'bottom' else None, over=True)
    s.paint('body', lambda f, x, y, w, h: '#d6403a' if y < 2 or (f == 'front' and x == 5 and y < 6) else None, over=True)
    s.im.save(d / 'frost.png')

    # 3 Captain Saffron: explorer khaki, red neckerchief, leather belt, safari hat
    def khaki(face, x, y, w, h):
        if y < 2 and face == 'front' and 2 <= x <= 5: return '#c8362e'
        if y == 7: return '#5a3a1e' if not (face == 'front' and x in (3, 4)) else '#d8b25a'
        if face == 'front' and y in (3, 4) and x in (1, 6): return '#9c8758'
        return shade('#c9b27a', -.08 * noise(x, y, 4))
    s = person('#8a5a3c', '#1c1410', '#3a2414', khaki, '#a8915a', '#4a2e18', mouth='#5e2e24')
    s.paint('head', lambda f, x, y, w, h: ('#d7c08a' if f == 'top' or y < 2 else '#6a4626' if y == 2 else None) if f != 'bottom' else None, over=True)
    s.im.save(d / 'saffron.png')

    # 4 Blossom the Tea Master: pink robe with blossoms and a red sash, hair in a bun
    def robe(face, x, y, w, h):
        if 6 <= y <= 7: return '#b8273a'
        if face == 'front' and y < 6 and x == 3 + (y % 2 == 0): return '#f7d8e3'
        if noise(x, y, 12) > .86: return '#ffffff'
        return shade('#f18fb0', -.06 * noise(x, y, 5))
    s = person('#f6dccb', '#1c1820', '#3a2a40', robe, lambda f, x, y, w, h: shade('#f18fb0', -.06 * noise(x, y, 6)), '#f6f1ea', hair_style='long')
    s.paint('head', lambda f, x, y, w, h: ('#1c1820' if f == 'top' and 2 <= x <= 5 and 2 <= y <= 5 else '#e0567a' if f == 'top' and x == 6 and y == 2 else None), over=True)
    s.im.save(d / 'blossom.png')

    # 5 Old Moss: long white beard, mossy green hooded cloak
    def cloak(face, x, y, w, h):
        if face == 'front' and x in (3, 4) and y < 5: return '#e9e6df'      # beard over the chest
        if noise(x, y, 13) > .82: return '#7fae4a'
        return shade('#3f6b35', -.1 * noise(x, y, 7))
    s = person('#e6c3a5', '#e9e6df', '#2a4a2a', cloak, '#3f6b35', '#3b2a1e', beard='#e9e6df')
    s.paint('head', lambda f, x, y, w, h: ('#3f6b35' if (f in ('top', 'back', 'left', 'right')) or (f == 'front' and (y < 2 or x in (0, 7))) else None) if f != 'bottom' else None, over=True)
    s.paint('body', cloak, over=True)
    s.im.save(d / 'moss.png')

    # 6 Nova the Star Keeper (Starfall Gate): midnight robe with stars, silver hair, glowing star circlet
    def starrobe(face, x, y, w, h):
        if noise(x, y, 14) > .9: return '#fff3a8'
        if face == 'front' and x in (3, 4): return '#2a1f5c' if y > 1 else '#d8b25a'
        if y == 6: return '#d8b25a'
        return shade('#3b2f86', -.12 * noise(x, y, 8))
    s = person('#f1d6c8', '#e6e9f5', '#7a5cff', starrobe, starrobe, '#1d1840', hair_style='long', brows='#b9bfd8')
    s.paint('head', lambda f, x, y, w, h: ('#fff3a8' if f == 'front' and y == 1 and x in (2, 3, 4, 5) else '#d8b25a' if y == 1 and f != 'top' else None), over=True)
    s.px('head', 'front', 3, 0, '#fffbe0', over=True); s.px('head', 'front', 4, 0, '#fffbe0', over=True)
    s.paint('body', lambda f, x, y, w, h: '#fff3a8' if noise(x, y, 15) > .93 else None, over=True)
    s.im.save(d / 'nova.png')

    # 7 Bean the Barista (café): cream shirt, green apron, brown hair bun, rosy cheeks
    def apron(face, x, y, w, h):
        if face == 'front' and 1 <= x <= 6 and y >= 2: return '#2f6b4f' if not (y == 5 and 2 <= x <= 5) else '#3e8763'
        if face == 'front' and y < 2 and x in (1, 6): return '#2f6b4f'
        if face == 'back' and y == 6: return '#2f6b4f'
        return shade('#f2e6d0', -.06 * noise(x, y, 9))
    s = person('#f3d0b5', '#6b3f22', '#4a2e1a', apron, '#4a3a30', '#3a2a20')
    s.px('head', 'front', 1, 5, '#f2a0a0'); s.px('head', 'front', 6, 5, '#f2a0a0')
    s.paint('head', lambda f, x, y, w, h: ('#6b3f22' if f == 'top' and 2 <= x <= 5 and 2 <= y <= 5 else None), over=True)
    s.im.save(d / 'barista.png')

# ---------------------------------------------------------------------------------------- wands
WANDS = {
    'wand_ember': ('#4a2c1a', '#7a4a2a', ['#ffef7a', '#ffb02e', '#ff5a1f', '#b8261a']),
    'wand_storm': ('#5c6470', '#9aa4b2', ['#ffffff', '#fff27a', '#ffd21f', '#c99a10']),
    'wand_gust': ('#d9cfb4', '#efe8d6', ['#ffffff', '#e4f7ff', '#b9e6f5', '#87c3d8']),
    'wand_frost': ('#7cc4e8', '#c8ecfb', ['#ffffff', '#d9f5ff', '#8fdcff', '#3f9fd8']),
    'wand_bubble': ('#e07ab4', '#f6b8d8', ['#ffffff', '#ffe0f2', '#ff9fd6', '#c86aa8']),
    'wand_comet': ('#5a2f8a', '#8a5ad0', ['#ffffff', '#fff3b0', '#ffd34a', '#b98be8']),
}

def wand_sprite(handle, light, tip, kind):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    def p(x, y, c):
        if 0 <= x < 16 and 0 <= y < 16: im.putpixel((x, y), (*rgb(c), 255))
    # shaft from bottom-left to the head; 2 px wide with a highlight edge
    for i in range(0, 10):
        x, y = 2 + i, 13 - i
        p(x, y, handle); p(x + 1, y, light if i % 3 else handle)
        if i < 3: p(x, y + 1, shade(handle, -.3))
    p(3, 12, '#d8b25a'); p(4, 12, '#d8b25a'); p(6, 9, '#d8b25a'); p(7, 9, '#d8b25a')   # gold bands
    cx, cy = 12, 3
    if kind == 'wand_ember':
        for (x, y, k) in ((12, 1, 0), (11, 2, 1), (12, 2, 0), (13, 2, 1), (10, 3, 2), (11, 3, 1), (12, 3, 0), (13, 3, 1), (14, 3, 2),
                          (11, 4, 2), (12, 4, 1), (13, 4, 2), (12, 0, 2), (14, 1, 3), (10, 1, 3)): p(x, y, tip[k])
    elif kind == 'wand_storm':
        for (x, y, k) in ((13, 0, 1), (12, 1, 1), (11, 2, 2), (12, 2, 0), (13, 2, 2), (12, 3, 1), (11, 4, 2), (14, 1, 3), (10, 3, 3), (13, 3, 3)): p(x, y, tip[k])
    elif kind == 'wand_gust':
        for (x, y, k) in ((11, 1, 1), (12, 1, 0), (13, 1, 1), (14, 2, 2), (13, 3, 1), (12, 3, 0), (11, 3, 2), (10, 2, 3), (12, 2, 3), (13, 2, 2)): p(x, y, tip[k])
    elif kind == 'wand_frost':
        for (x, y, k) in ((12, 0, 1), (12, 1, 0), (12, 2, 0), (12, 3, 0), (12, 4, 2), (10, 2, 2), (11, 2, 0), (13, 2, 0), (14, 2, 2),
                          (11, 1, 2), (13, 1, 2), (11, 3, 2), (13, 3, 2)): p(x, y, tip[k])
    elif kind == 'wand_bubble':
        for (x, y, k) in ((11, 0, 2), (12, 0, 2), (13, 0, 2), (10, 1, 2), (14, 1, 2), (10, 2, 2), (14, 2, 2), (10, 3, 3), (14, 3, 3),
                          (11, 4, 3), (12, 4, 3), (13, 4, 3), (11, 1, 0), (12, 1, 1), (11, 2, 1)): p(x, y, tip[k])
    else:
        for (x, y, k) in ((12, 0, 1), (12, 1, 0), (11, 2, 0), (12, 2, 0), (13, 2, 0), (10, 2, 2), (14, 2, 2), (12, 3, 1), (11, 4, 2), (13, 4, 2),
                          (9, 5, 3), (15, 1, 3)): p(x, y, tip[k])
    return im

def build_wands(out: Path):
    tex = out / 'assets/petcraft/textures/item'; mdl = out / 'assets/petcraft/models/item'; items = out / 'assets/petcraft/items'
    for d in (tex, mdl, items): d.mkdir(parents=True, exist_ok=True)
    for name, (handle, light, tip) in WANDS.items():
        wand_sprite(handle, light, tip, name).save(tex / f'{name}.png')
        (mdl / f'{name}.json').write_text(json.dumps({'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'petcraft:item/{name}'}}))
        (items / f'{name}.json').write_text(json.dumps({'model': {'type': 'minecraft:model', 'model': f'petcraft:item/{name}'}}))

MUGS = ['minecraft:block/white_terracotta', 'minecraft:block/brown_terracotta', 'minecraft:block/lime_terracotta', 'minecraft:block/brown_concrete',
        'minecraft:block/pink_concrete', 'minecraft:block/orange_terracotta', 'minecraft:block/yellow_terracotta']
CUPS = ['minecraft:block/white_concrete', 'minecraft:block/red_concrete', 'minecraft:block/white_concrete', 'minecraft:block/orange_concrete',
        'minecraft:block/white_concrete', 'minecraft:block/light_gray_concrete', 'minecraft:block/light_blue_concrete']

def build_mugs(out: Path):
    mdl = out / 'assets/petcraft/models/item'; items = out / 'assets/petcraft/items'
    for i, (liquid, cup) in enumerate(zip(MUGS, CUPS)):
        foam = 'minecraft:block/white_wool' if i in (0, 1, 2, 5) else liquid
        el = [
            {'from': [5, 0, 5], 'to': [11, 7, 11], 'faces': {f: {'texture': '#cup'} for f in ('north', 'south', 'east', 'west', 'down')} | {'up': {'texture': '#liquid'}}},
            {'from': [5.5, 6.6, 5.5], 'to': [10.5, 7.3, 10.5], 'faces': {'up': {'texture': '#foam'}}},
            {'from': [11, 2, 7.25], 'to': [13, 3, 8.75], 'faces': {f: {'texture': '#cup'} for f in ('north', 'south', 'east', 'up', 'down')}},
            {'from': [12, 3, 7.25], 'to': [13, 5, 8.75], 'faces': {f: {'texture': '#cup'} for f in ('north', 'south', 'east', 'west')}},
            {'from': [11, 5, 7.25], 'to': [13, 6, 8.75], 'faces': {f: {'texture': '#cup'} for f in ('north', 'south', 'east', 'up', 'down')}},
        ]
        if i == 5:
            el.append({'from': [6.5, 7.3, 6.5], 'to': [9.5, 9, 9.5], 'faces': {f: {'texture': '#foam'} for f in ('north', 'south', 'east', 'west', 'up')}})
        model = {'textures': {'cup': cup, 'liquid': liquid, 'foam': foam, 'particle': cup}, 'elements': el,
                 'display': {'fixed': {'scale': [1, 1, 1]}, 'gui': {'rotation': [25, 45, 0], 'scale': [1.1, 1.1, 1.1]}, 'ground': {'scale': [.8, .8, .8]}}}
        (mdl / f'mug_{i}.json').write_text(json.dumps(model))
        (items / f'mug_{i}.json').write_text(json.dumps({'model': {'type': 'minecraft:model', 'model': f'petcraft:item/mug_{i}'}}))

def box(f, t, tex, sides=('north', 'south', 'east', 'west', 'up', 'down')):
    return {'from': f, 'to': t, 'faces': {k: {'texture': tex} for k in sides}}

def save(out: Path, name, textures, elements, display=None):
    mdl = out / 'assets/petcraft/models/item'; items = out / 'assets/petcraft/items'
    model = {'textures': textures | {'particle': list(textures.values())[0]}, 'elements': elements,
             'display': display or {'fixed': {'scale': [1, 1, 1]}, 'gui': {'rotation': [25, 45, 0], 'scale': [.9, .9, .9]}, 'ground': {'scale': [.7, .7, .7]}}}
    (mdl / f'{name}.json').write_text(json.dumps(model))
    (items / f'{name}.json').write_text(json.dumps({'model': {'type': 'minecraft:model', 'model': f'petcraft:item/{name}'}}))

def build_props(out: Path):
    """Round party balloons on a string, a glossy bowling ball and striped bowling pins."""
    for name, col in (('red', 'red'), ('yellow', 'yellow'), ('blue', 'light_blue'), ('green', 'lime'), ('pink', 'pink'), ('purple', 'purple')):
        t = {'b': f'minecraft:block/{col}_concrete', 's': 'minecraft:block/white_wool', 'h': 'minecraft:block/white_concrete'}
        el = [box([5, 4, 5], [11, 15, 11], '#b'), box([4, 6, 4], [12, 13, 12], '#b'), box([6, 15, 6], [10, 16, 10], '#b'),
              box([6, 3, 6], [10, 4, 10], '#b'), box([7, 2, 7], [9, 3, 9], '#b'),
              box([7.75, -14, 7.75], [8.25, 2, 8.25], '#s'), box([9, 11, 3.9], [10.5, 13, 4], '#h', ('north',))]
        save(out, f'balloon_{name}', t, el)
    t = {'b': 'minecraft:block/purple_concrete', 'k': 'minecraft:block/black_concrete', 'g': 'minecraft:block/magenta_concrete'}
    el = [box([4, 4, 4], [12, 12, 12], '#b'), box([5, 3, 5], [11, 13, 11], '#b'), box([3, 5, 5], [13, 11, 11], '#b'), box([5, 5, 3], [11, 11, 13], '#b'),
          box([6, 12.9, 6], [7, 13.05, 7], '#k', ('up',)), box([9, 12.9, 6], [10, 13.05, 7], '#k', ('up',)), box([7.5, 12.9, 9], [8.5, 13.05, 10], '#k', ('up',)),
          box([6, 8, 2.95], [8, 10, 3], '#g', ('north',))]
    save(out, 'bowling_ball', t, el)
    t = {'w': 'minecraft:block/white_concrete', 'r': 'minecraft:block/red_concrete'}
    el = [box([6, 0, 6], [10, 3, 10], '#w'), box([5.5, 3, 5.5], [10.5, 8, 10.5], '#w'), box([6.5, 8, 6.5], [9.5, 10, 9.5], '#w'),
          box([6.4, 10, 6.4], [9.6, 11, 9.6], '#r'), box([6.5, 11, 6.5], [9.5, 11.6, 9.5], '#w'), box([6.4, 11.6, 6.4], [9.6, 12.2, 9.6], '#r'),
          box([6, 12.2, 6], [10, 15, 10], '#w'), box([6.5, 15, 6.5], [9.5, 16, 9.5], '#w')]
    save(out, 'bowling_pin', t, el)
    # a polished chrome ball: a soft radial shine with a bright highlight and a pink reflection of the table
    tex = out / 'assets/petcraft/textures/item'; tex.mkdir(parents=True, exist_ok=True)
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            d = ((x - 5.5) ** 2 + (y - 5.0) ** 2) ** .5
            v = max(0, 1 - d / 13)
            r = g = b = int(95 + 150 * v ** 1.4)
            if y >= 11: r, g, b = int(r * .9 + 40), int(g * .75), int(b * .9 + 25)
            if d < 2.2: r = g = b = 255
            im.putpixel((x, y), (min(255, r), min(255, g), min(255, b), 255))
    im.save(tex / 'chrome_ball.png')
    t = {'b': 'petcraft:item/chrome_ball'}
    el = [box([5, 3, 5], [11, 13, 11], '#b'), box([3, 5, 5], [13, 11, 11], '#b'), box([5, 5, 3], [11, 11, 13], '#b'),
          box([4, 4, 4], [12, 12, 12], '#b'), box([6, 2.5, 6], [10, 13.5, 10], '#b'), box([2.5, 6, 6], [13.5, 10, 10], '#b'), box([6, 6, 2.5], [10, 10, 13.5], '#b')]
    save(out, 'pinball', t, el)

def build(out: Path):
    build_skins(out); build_wands(out); build_mugs(out); build_props(out)

if __name__ == '__main__':
    import sys
    build(Path(sys.argv[1]))
