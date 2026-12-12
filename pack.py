"""Build PetCraft's optional item-only Java 1.21.4 resource pack."""
import json,hashlib,zipfile
from pathlib import Path
assets={'pack.mcmeta':dict(pack=dict(pack_format=46,description="PetCraft • Moonlit wardrobe"))}
def make(name,pieces):
    tex={m:'minecraft:block/'+m for *_,m in pieces}
    elements=[]
    for x,y,z,w,h,d,m in pieces:
        lo=[round(8+x-w/2,3),round(8+y,3),round(8+z-d/2,3)]
        hi=[round(8+x+w/2,3),round(8+y+h,3),round(8+z+d/2,3)]
        assert all(-16<=a<b<=32 for a,b in zip(lo,hi))
        elements.append({'from':lo,'to':hi,'faces':{face:{'uv':[4,4,12,12],'texture':'#'+m} for face in 'up down east west north south'.split()}})
    assets['assets/petcraft/models/item/'+name+'.json']=dict(textures=tex,elements=elements,gui_light='front')
    assets['assets/petcraft/items/'+name+'.json']=dict(model=dict(type='minecraft:model',model='petcraft:item/'+name))
navy='blue_terracotta';ink='black_concrete';sky='light_blue_concrete';gold='gold_block';mint='verdant_froglight_side';pink='pink_concrete'
# Petite nightcap, faceted brim, rolled gold edge, bent point and two hanging stars.
hat=[]
for y,m,r in [(0,gold,7.1),(.36,navy,7.36)]:
    for w,d in [(2,1),(1.8,1.5),(1.5,1.8),(1,2)]:
        hat.append((0,y,0,w*r,.38,d*r,m))
for x,y,r,h,m in [(0,.74,5.2,1.4,navy),(0,2.14,4.9,1.25,'cyan_concrete'),(0,3.39,4.65,.38,gold),(0,3.77,4.4,1.5,navy),(-.4,5.27,3.6,1.6,navy),(-1,6.87,2.9,1.5,navy),(-1.9,8.37,2.1,1.2,navy),(-3,9.57,1.5,1.1,navy),(-4.5,10.67,1,.75,navy)]:
    for w,d in [(2,1.34),(1.34,2),(1.72,1.72)]:hat.append((x,y,0,w*r,h,d*r,m))
for s in [-1,1]:
    hat.extend([(0,1.5,s*5.25,2.8,2.6,.48,gold),(0,2,s*5.52,1.65,1.6,.3,'diamond_block'),(-2.3,4.2,s*4.45,.42,1.3,.18,gold),(-2.3,4.6,s*4.45,1.3,.42,.18,gold)])
hat.extend([(-5.6,9.4,0,.26,1.8,.26,gold),(-5.6,7.55,0,.58,2,.58,gold),(-5.6,8.22,0,1.85,.64,.53,gold)])
make('nightcap',hat)
for s,name in [(-1,'left'),(1,'right')]:
    parts=[]
    # Wing hinge at origin, swept back along negative Z.
    for i,w in enumerate([3,5,7,8,8.5,8.8,8.6,8.1,7.8,7,6,5,3.6,2]):
        x=1+i*.45+w/2
        parts.extend([(x*s,0,-i,w,.7,1.02,navy),(x*s,.7,-i,w*.77,.14,1.02,'cyan_concrete' if i<7 else sky),((1.28+i*.45)*s,.72,-i,.52,.15,1.04,gold)])
        if i in [3,6,9,11]:parts.append(((x+.7)*s,.84,-i,1.3,.1,1.1,'diamond_block'))
    make(name,parts)
glasses=[(0,0,0,3,.65,.8,gold)]
for s in [-1,1]:
    glasses.extend([(s*3.8,-2.25,0,5.45,4.5,.7,gold),(s*3.8,-2.7,0,4.3,5.4,.7,gold),(s*3.8,-1.85,0,4.65,3.7,.94,ink),(s*3.8,-2.3,0,3.45,4.6,.94,ink),(s*3.8-.6,.7,0,1.3,.55,1.01,sky)])
make('shades',glasses)
make('coat',[(0,0,0,12,4,10,'red_terracotta'),(0,3.9,0,12.3,1.4,10.4,'red_concrete'),(0,4.95,3.8,12.6,1.3,3,'white_concrete'),(0,3,5.4,2.4,2.4,.6,gold)])
with zipfile.ZipFile('Moonlit-08.zip','w',zipfile.ZIP_DEFLATED) as z:
    for file,data in assets.items():
        z.writestr(zipfile.ZipInfo(file,(2026,1,1,0,0,0)),json.dumps(data,separators=(',',':')),compress_type=zipfile.ZIP_DEFLATED)
print(hashlib.sha1(Path('Moonlit-08.zip').read_bytes()).hexdigest())
