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
    # ---- travel wheel ring: soft dark disc with a glowing rim and spokes
    W = 128
    im = Image.new('RGBA', (W, W)); d = ImageDraw.Draw(im)
    d.ellipse((2, 2, W - 3, W - 3), fill=(20, 22, 40, 150), outline=(255, 214, 120, 230), width=3)
    d.ellipse((W * .36, W * .36, W * .64, W * .64), fill=(40, 34, 70, 200), outline=(255, 214, 120, 200), width=2)
    for i in range(8):
        a = math.radians(i * 45 + 22.5)
        d.line((W / 2 + math.sin(a) * W * .15, W / 2 - math.cos(a) * W * .15, W / 2 + math.sin(a) * W * .48, W / 2 - math.cos(a) * W * .48), fill=(255, 214, 120, 90), width=1)
    im.save(tex / 'wheel_ring.png')
    j = {'textures': {'t': 'petcraft:item/wheel_ring', 'particle': 'petcraft:item/wheel_ring'},
         'elements': [{'from': [0, 0, 8], 'to': [16, 16, 8], 'shade': False, 'light_emission': 15,
                       'faces': {'south': {'uv': [0, 0, 16, 16], 'texture': '#t'}, 'north': {'uv': [16, 0, 0, 16], 'texture': '#t'}}}],
         'display': {'gui': {'rotation': [0, 0, 0], 'scale': [1, 1, 1]}}}
    (mdl / 'wheel_ring.json').write_text(json.dumps(j))
    write_item(out, 'wheel_ring', m_ref('wheel_ring'))
