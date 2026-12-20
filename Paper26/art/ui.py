"""UI art: colour swatches for the creator and the travel wheel backdrop."""
import json, math
from pathlib import Path
from PIL import Image, ImageDraw
from .core import *

def build(out: Path):
    tex = out / 'assets/petcraft/textures/item'; tex.mkdir(parents=True, exist_ok=True)
    mdl = out / 'assets/petcraft/models/item'; mdl.mkdir(parents=True, exist_ok=True)
    # Original, pixel-art PetCraft server crest: moon, rabbit silhouette and a glowing grove.
    logo=Image.new('RGBA',(64,64),(0,0,0,0));draw=ImageDraw.Draw(logo)
    draw.rounded_rectangle((1,1,62,62),radius=12,fill='#17223d',outline='#f2c16c',width=2)
    draw.ellipse((5,6,58,58),fill='#354568')
    for x,y in ((10,12),(49,9),(15,23),(53,31),(46,51),(12,48)):
        draw.polygon([(x,y-3),(x+1,y-1),(x+3,y),(x+1,y+1),(x,y+3),(x-1,y+1),(x-3,y),(x-1,y-1)],fill='#ffe1a3')
    draw.ellipse((39,9,53,23),fill='#ffe4a9');draw.ellipse((44,8,55,19),fill='#354568')
    for x,y,w in ((10,42,13),(46,43,14),(17,48,9)):
        draw.polygon([(x-w//2,y),(x,y-17),(x+w//2,y),(x+3,y-1),(x+3,y+8),(x-3,y+8),(x-3,y-1)],fill='#4ca889')
    draw.rounded_rectangle((20,13,27,31),radius=3,fill='#f4e6d3',outline='#d0ae9c')
    draw.rounded_rectangle((36,13,43,31),radius=3,fill='#f4e6d3',outline='#d0ae9c')
    draw.rectangle((23,16,25,27),fill='#e996ac');draw.rectangle((38,16,40,27),fill='#e996ac')
    draw.rounded_rectangle((17,27,46,47),radius=6,fill='#f4e6d3',outline='#d0ae9c')
    draw.rectangle((24,32,26,35),fill='#24253a');draw.rectangle((37,32,39,35),fill='#24253a')
    draw.rectangle((29,38,34,39),fill='#da8b9c')
    draw.polygon([(30,47),(32,50),(34,47)],fill='#df8aac')
    draw.rounded_rectangle((9,50,54,60),radius=3,fill='#223554',outline='#f2c16c')
    glyphs={'P':('110','101','110','100','100'),'E':('111','100','110','100','111'),'T':('111','010','010','010','010'),'C':('111','100','100','100','111'),'R':('110','101','110','101','101'),'A':('010','101','111','101','101'),'F':('111','100','110','100','100')}
    for i,ch in enumerate('PETCRAFT'):
        for y,line in enumerate(glyphs[ch]):
            for x,v in enumerate(line):
                if v=='1':draw.point((16+i*4+x,53+y),fill='#fff0d6')
    logo.save(out / 'pack.png')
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




    # Sculpted, opaque vines: connected stems, overlapping leaves and tiny flower lights.
    # No alpha-masked picture planes, so the drapes read as plants from either side.
    themes={
        0:('#315b37','#579d59','#92cb78','#ffd065'),
        1:('#4b356e','#9571ce','#bca1ef','#e4c7ff'),
        2:('#386653','#65af89','#a0d8a4','#f49bbc'),
        4:('#394662','#638ac0','#97c4ed','#ffd589'),
        5:('#29645c','#3aab99','#8adfbd','#ff9ec8'),
        6:('#70405e','#b96391','#e6a0be','#ffe0a5'),
    }
    for look,(stem,leaf,highlight,bloom) in themes.items():
        name=f'drape_{look}';m=Model(name)
        def leaf_at(x,y,z,side,j):
            # A tapered silhouette made from two overlapping, opaque 3-D shapes.
            a=side*(35 if j%2==0 else 46)
            m.add(box('leaf',(x,y,z),(.91,1.52,.43),solid(shade(leaf,(j%3-1)*.09)),rot=('z',a),shade=False))
            m.add(box('tip',(x-side*.53,y+.93,z),(.54,.86,.32),solid(highlight),rot=('z',a),shade=False))
        def blossom(x,y,z,j):
            for dx,dy in ((-.34,.12),(.34,.12),(0,-.28),(0,.48)):
                m.add(box('petal',(x+dx,y+dy,z),(.62,.56,.5),solid(shade(bloom,.06*(j%3))),shade=False))
            m.add(box('heart',(x,y+.12,z+.08),(.33,.36,.62),glow('#ffdc91'),shade=False,light=8))
        # Top vine connects all hanging strands and tucks into the wooden beam.
        m.add(box('garland',(8,15.48,8),(15.85,.52,.65),solid(stem),shade=False))
        for n in range(5):
            x0=1.65+n*3.16
            length=12.8+(n*7+look*3)%4*.64
            z=7.5+(n%2)*.9
            points=[(x0+.59*math.sin(k*.94+n*.8),16-length*k/6) for k in range(7)]
            for j,((tx,ty),(bx,by)) in enumerate(zip(points,points[1:])):
                dy=ty-by;dx=tx-bx;a=-math.degrees(math.atan2(dx,dy))
                m.add(box('connected_stem',(bx,by-.04,z),(.34,math.hypot(dx,dy)+.1,.36),solid(stem),rot=('z',a,(bx,by,z)),shade=False))
                m.add(box('joint',(bx,by-.13,z),(.38,.29,.4),solid(stem),shade=False))
                side=1 if (j+n)%2==0 else -1
                leaf_at(bx,by+.06,z,side,j+n)
                if (j+n+look)%3==0:blossom(bx-side*.42,by-.07,z+.14,j+n)
            # Drooping tips have a last small leaf, not detached pixel debris.
            x,y=points[-1];leaf_at(x,y-.45,z,-1,n)
            leaf_at(x0,14.62,z,1,n)
        m.display={'gui':{'rotation':[6,0,0],'scale':[.83,.83,.83]}}
        export([m],name,out)
        model=json.loads((mdl/f'{name}.json').read_text())
        model.update(ambientocclusion=False,gui_light='front')
        (mdl/f'{name}.json').write_text(json.dumps(model,separators=(',',':')))
        write_item(out,'drape_preview_'+str(look),m_ref(name))
    write_item(out,'balcony_drape',select(0,[(str(i),m_ref(f'drape_{i}')) for i in themes],m_ref('drape_0')))
