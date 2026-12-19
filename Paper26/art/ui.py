"""UI art: colour swatches for the creator and the travel wheel backdrop."""
import json, math
from pathlib import Path
from PIL import Image, ImageDraw
from .core import *

def build(out: Path):
    tex = out / 'assets/petcraft/textures/item'; tex.mkdir(parents=True, exist_ok=True)
    mdl = out / 'assets/petcraft/models/item'; mdl.mkdir(parents=True, exist_ok=True)
    # ---- swatch: a glossy gem-like button tinted by custom_model_data colour 0
    S = 32
    im = Image.new('RGBA', (S, S)); d = ImageDraw.Draw(im)
    for r in range(S // 2, 0, -1):
        k = 1 - r / (S / 2)
        v = int(150 + 105 * k)
        d.ellipse((S / 2 - r, S / 2 - r, S / 2 + r, S / 2 + r), fill=(v, v, v, 255))
    d.ellipse((S * .22, S * .18, S * .42, S * .36), fill=(255, 255, 255, 255))
    im.save(tex / 'swatch_face.png')
    rim = Image.new('RGBA', (16, 16), (255, 255, 255, 255)); rim.save(tex / 'swatch_rim.png')
    ring = Image.new('RGBA', (S, S)); d = ImageDraw.Draw(ring)
    d.ellipse((0, 0, S - 1, S - 1), outline=(140, 255, 150, 255), width=3)
    ring.save(tex / 'swatch_ring.png')
    def swatch(on):
        els = [{'from': [3, 3, 7.5], 'to': [13, 13, 8.5], 'faces': {
                    'south': {'uv': [0, 0, 16, 16], 'texture': '#face', 'tintindex': 0},
                    'north': {'uv': [0, 0, 16, 16], 'texture': '#face', 'tintindex': 0},
                    'up': {'uv': [0, 0, 16, 1], 'texture': '#rim', 'tintindex': 0}, 'down': {'uv': [0, 0, 16, 1], 'texture': '#rim', 'tintindex': 0},
                    'east': {'uv': [0, 0, 1, 16], 'texture': '#rim', 'tintindex': 0}, 'west': {'uv': [0, 0, 1, 16], 'texture': '#rim', 'tintindex': 0}}}]
        if on:
            els.append({'from': [1, 1, 8.6], 'to': [15, 15, 8.6], 'faces': {'south': {'uv': [0, 0, 16, 16], 'texture': '#ring'}, 'north': {'uv': [0, 0, 16, 16], 'texture': '#ring'}}, 'light_emission': 15})
        return {'textures': {'face': 'petcraft:item/swatch_face', 'rim': 'petcraft:item/swatch_rim', 'ring': 'petcraft:item/swatch_ring', 'particle': 'petcraft:item/swatch_rim'}, 'elements': els}
    (mdl / 'swatch.json').write_text(json.dumps(swatch(False)))
    (mdl / 'swatch_on.json').write_text(json.dumps(swatch(True)))
    tint = [{'type': 'minecraft:custom_model_data', 'index': 0, 'default': 0xffffff}]
    write_item(out, 'swatch', select(0, [('on', {'type': 'minecraft:model', 'model': 'petcraft:item/swatch_on', 'tints': tint})],
                                     {'type': 'minecraft:model', 'model': 'petcraft:item/swatch', 'tints': tint}))
    # ---- travel wheel ring: an opaque night-blue disc, warm rim, hub and soft spokes
    W = 256
    def plane(name, img, emissive=True):
        img.save(tex / f'{name}.png')
        j = {'textures': {'t': f'petcraft:item/{name}', 'particle': f'petcraft:item/{name}'},
             'elements': [{'from': [0, 0, 8], 'to': [16, 16, 8], 'shade': False, 'light_emission': 15 if emissive else 0,
                           'faces': {'south': {'uv': [0, 0, 16, 16], 'texture': '#t'}, 'north': {'uv': [16, 0, 0, 16], 'texture': '#t'}}}],
             'display': {'gui': {'rotation': [0, 0, 0], 'scale': [1, 1, 1]}, 'fixed': {'rotation': [0, 0, 0], 'scale': [1, 1, 1]}}}
        (mdl / f'{name}.json').write_text(json.dumps(j))
        write_item(out, name, m_ref(name))
    def big(): return Image.new('RGBA', (W * 2, W * 2))
    def shrink(im): return im.resize((W, W), Image.LANCZOS)
    im = big(); d = ImageDraw.Draw(im); S2 = W * 2
    d.ellipse((4, 4, S2 - 5, S2 - 5), fill=(23, 32, 49, 255))
    d.ellipse((4, 4, S2 - 5, S2 - 5), outline=(255, 206, 110, 255), width=10)
    d.ellipse((22, 22, S2 - 23, S2 - 23), outline=(255, 206, 110, 70), width=3)
    hub = S2 * .25
    d.ellipse((S2 / 2 - hub, S2 / 2 - hub, S2 / 2 + hub, S2 / 2 + hub), fill=(38, 48, 68, 255), outline=(255, 206, 110, 200), width=6)
    shrink(im).save(tex / 'wheel_ring_full.png')
    plane('wheel_ring', shrink(im))
    # A small fixed backplate behind the focused item, not a translucent wedge over it.
    im = big(); d = ImageDraw.Draw(im)
    d.ellipse((9,9,S2-10,S2-10),fill=(53,65,87,255),outline=(255,220,147,255),width=15)
    d.ellipse((29,29,S2-30,S2-30),outline=(130,153,181,255),width=4)
    plane('wheel_focus', shrink(im))

    # one glowing wedge per (option count, index) so nothing has to rotate in game
    for n in range(3, 11):
        for i in range(n):
            im = big(); d = ImageDraw.Draw(im)
            c = S2 / 2; step = 360 / n; mid = i * step - 90       # PIL angles: 0 = east, clockwise
            r0, r1 = S2 * .265, S2 * .475
            pts = []
            for k in range(33):
                a = math.radians(mid - step / 2 + 2 + (step - 4) * k / 32); pts.append((c + math.cos(a) * r1, c + math.sin(a) * r1))
            for k in range(32, -1, -1):
                a = math.radians(mid - step / 2 + 2 + (step - 4) * k / 32); pts.append((c + math.cos(a) * r0, c + math.sin(a) * r0))
            d.polygon(pts, fill=(255, 196, 92, 120))
            d.arc((c - r1, c - r1, c + r1, c + r1), mid - step / 2 + 2, mid + step / 2 - 2, fill=(255, 236, 170, 255), width=8)
            plane(f'wheel_slice_{n}_{i}', shrink(im))
    # ---- wardrobe panel: rounded dark card with a gold hairline; tiles for buttons
    def card(w, h, fill, line, lw, r):
        im = Image.new('RGBA', (w, h)); d = ImageDraw.Draw(im)
        d.rounded_rectangle((2, 2, w - 3, h - 3), radius=r, fill=fill, outline=line, width=lw)
        return im.resize((W, W), Image.LANCZOS)
    plane('panel_bg', card(680, 400, (16, 18, 34, 225), (255, 206, 110, 230), 6, 40))
    plane('tile', card(256, 256, (40, 44, 74, 235), (120, 130, 190, 200), 6, 44))
    plane('tile_on', card(256, 256, (92, 72, 30, 245), (255, 214, 120, 255), 12, 44))
    plane('tile_own', card(256, 256, (30, 64, 48, 240), (120, 220, 150, 230), 8, 44))

