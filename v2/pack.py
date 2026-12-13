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
# Dimensions in blocks. Body width, length, drop, lens separation,
# lens width and height, temple reach, head width.
for animal,(w,l,h,g,a,b,r,head) in {
    'cat':(.185,.29,.111,.116,.092,.074,.15,.207),
    'chicken':(.302,.188,.113,.142,.088,.074,.114,.188),
    'fox':(.265,.31,.125,.184,.124,.088,.15,.31),
    'rabbit':(.294,.20,.108,.205,.097,.086,.127,.24),
    'frog':(.522,.27,.135,.31,.16,.112,.22,.55),
    'wolf':(.336,.29,.156,.151,.11,.096,.16,.243),
    'pig':(.419,.36,.17,.225,.13,.098,.22,.326)
}.items():
    def model(name,boxes):
        make(name+'_'+animal,[(*(16*v for v in row[:-1]),row[-1]) for row in boxes])
    berry='red_terracotta'
    seam='red_concrete'
    ivory='quartz_block_top'
    # Open chest, belly and ends. The edges sit just outside the torso.
    coat=[(0,0,0,w+.018,.011,l,berry),(0,.011,l*.38,w+.022,.008,.026,ivory),
          (0,.011,-l*.43,w+.021,.005,.013,gold)]
    frames=[(0,.007,.018,g-a+.016,.011,.012,gold),(0,.007,0,g-a+.016,.009,.036,navy)]
    for side in (-1,1):
        x=side*(w/2+.005)
        coat.extend([(x,-h,0,.012,h,l,berry),(x,-h-.004,0,.016,.014,l,seam),
                     (x,-h*.84,-l*.43,.016,h*.84,.013,gold),
                     (x,-h,l*.38,.017,h+.012,.026,ivory),
                     (x+side*.011,-h*.65,.012,.012,.044,.022,gold),
                     (x+side*.011,-h*.65+.011,.012,.012,.022,.044,gold)])
        x=side*g/2
        for width,height in [(a,b*.67),(a*.74,b)]:
            frames.append((x,-height/2,0,width,height,.009,gold))
            frames.append((x,-height*.39,.004,width*.83,height*.78,.011,ink))
        frames.extend([(x-a*.17,b*.12,.011,a*.19,b*.13,.003,sky),
                       (side*head/2,.003,-r/2,.009,.011,r,navy),
                       (side*(head+g)/4,.003,0,abs(head-g)/2+.009,.011,.009,gold)])
    model('coat',coat)
    model('shades',frames)

make('acorn',[(0,-6,0,6,2,6,'brown_terracotta'),(0,-4,0,9,7,9,'orange_terracotta'),(0,3,0,12,3,12,'dark_oak_planks'),(0,6,0,2,2,2,'spruce_planks'),(3,6,0,4,1,3,'lime_terracotta')])
make('flower',[(0,-1,0,3,3,2,gold)]+[(x,y-1,-.25,2.4,2.4,1.2,'white_concrete') for x,y in [(0,3),(0,-3),(3,0),(-3,0),(2,2),(-2,2),(2,-2),(-2,-2)]])
make('vacuum',[(0,-4,0,15,4,12,ink),(0,-4,0,12,4,15,ink),(0,0,0,14,2,12,'white_concrete'),(0,0,0,12,2,14,'white_concrete'),(0,2,0,5,1,5,'cyan_concrete')]+[(s*3,-3,d*7.5,1.5,1.5,.3,sky) for s in [-1,1] for d in [-1,1]])
make('football',[(0,-6,0,12,12,12,'white_concrete'),(0,-3,0,6,6,12.3,ink),(0,-3,0,12.3,6,6,ink),(0,-6.15,0,6,12.3,6,ink)])
for name in ['feather','book','bundle','compass']:
    model='minecraft:item/'+('compass_16' if name=='compass' else 'chest' if name=='bundle' else name)
    assets['assets/petcraft/items/'+name+'.json']=dict(model={'type':'minecraft:select','property':'minecraft:display_context',
        'cases':[{'when':['thirdperson_righthand','thirdperson_lefthand'],'model':{'type':'minecraft:empty'}}],
        'fallback':{'type':'minecraft:model','model':model}})
with zipfile.ZipFile('Heartwood-1.zip','w',zipfile.ZIP_DEFLATED) as z:
    for file,data in assets.items():
        z.writestr(zipfile.ZipInfo(file,(2026,1,1,0,0,0)),json.dumps(data,separators=(',',':')),compress_type=zipfile.ZIP_DEFLATED)
print(hashlib.sha1(Path('Heartwood-1.zip').read_bytes()).hexdigest())
