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
    # Jewel sockets and fine ivory edging along the outer flight feathers.
    for i,w in enumerate([3,5,7,8,8.5,8.8,8.6,8.1,7.8,7,6,5,3.6,2]):
        parts.append(((.75+i*.45+w)*s,.65,-i,.47,.21,1.01,'quartz_block_top'))
    parts.extend([(s*1.7,.86,-1.6,2.6,.36,2.9,gold),(s*1.7,1.22,-1.6,1.6,.32,1.8,'emerald_block')])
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
    l*=1.28
    h*=1.27
    w*=1.045
    r*=.83
    a*=.91
    b*=.91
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
    for side in (-1,1):
        coat.extend([(side*(w/2+.013),-h*.4,l*.23,.014,.029,.029,gold),
                     (side*(w/2+.014),-h*.4+.006,l*.23,.016,.017,.017,'emerald_block')])
    for side in (-1,1):
        coat.extend([(side*(w/2+.008),-h*.85,l*.26,.026,h*.88,l*.33,berry),
                     (side*(w/2+.009),-h*.88,l*.26,.028,.025,l*.34,ivory)])
    coat.append((0,.012,l*.31,w+.027,.03,.048,ivory))
    # Matching fitted torsos, full chest panels, boots, collars and heraldry.
    for design,fabric,trim,gem in [('coat',berry,seam,gold),('mage','purple_concrete','blue_terracotta',gold),('ranger','green_concrete','brown_concrete','emerald_block'),('skipper','blue_concrete','white_concrete','red_concrete')]:
        robe=coat.copy() if design=='coat' else []
        depth=min(.23,h*1.32)
        robe.extend([(0,0,0,w+.032,.019,l,fabric),(0,-depth,l*.46,w+.025,depth,.034,fabric),
          (0,-depth*.5,l*.49,.054,.056,.026,gem),(0,.018,l*.28,w+.044,.035,.052,trim),
          (0,.02,-.04,w+.035,.016,.041,trim),(0,.036,-.04,.053,.013,.047,gem)])
        for sign in [-1,1]:
            X=sign*(w/2+.013)
            robe.extend([(X,-depth,0,.026,depth,l,fabric),(X,-depth-.008,0,.031,.025,l,trim),
             (X,-depth*.83,-.04,.04,depth*.92,.044,trim),(X,-depth*.72,-.04,.048,.046,.04,gem),
             (X,-depth*1.14,l*.29,.054,depth*1.15,l*.29,fabric),(X,-depth*1.15,l*.29,.064,.029,l*.31,trim)])
            if design=='mage':
                for j in range(3):
                    Z=-l*(.35+j*.11)
                    robe.append((0,-.045*j,Z,w+.04+j*.015,.03,l*.14,trim if j==2 else fabric))
                robe.extend([(X*1.09,-.098,l*.23,.02,.064,.017,gold),(X*1.09,-.075,l*.23,.02,.017,.063,gold)])
            if design=='ranger':
                robe.extend([(X,-depth*.78,-l*.27,.081,.12,.1,trim),(X*1.12,-depth*.52,-l*.27,.06,.026,.033,gold)])
                for j in range(4):robe.append((sign*w*(j+.2)/8,.022,l*(.38-.055*j),w/6,.026,.035,trim))
            if design=='skipper':
                for j in range(3):robe.append((X,-.05-j*.041,l*.27,.067,.019,l*.3,trim))
        model(design,robe)
    # The visible animal and its clothes use the same item renderer and root.
    top,eye,nose,headZ,back={
      'cat':(.447,.355,.42,.349,.354),'chicken':(.681,.571,.265,.184,.432),
      'fox':(.459,.363,.439,.325,.405),'rabbit':(.563,.466,.31,.212,.408),
      'frog':(.564,.462,.293,.123,.443),'wolf':(.56,.452,.394,.339,.518),'pig':(.567,.421,.522,.384,.55)}[animal]
    colors={'cat':['orange_terracotta','orange_concrete','mushroom_stem','gray_concrete','white_concrete','black_terracotta'],
      'wolf':['light_gray_concrete','white_concrete','terracotta','gray_terracotta','light_gray_terracotta'],
      'fox':['orange_concrete','white_concrete'],'rabbit':['brown_terracotta','white_concrete','black_terracotta','yellow_terracotta','light_gray_concrete'],
      'frog':['orange_terracotta','white_terracotta','lime_terracotta'],'pig':['pink_terracotta'],'chicken':['white_concrete']}[animal]
    for tone,fur in enumerate(colors):
        white='white_concrete'
        leg=max(.054,back-h*1.39)
        low=eye-(top-eye)*1.09
        front=nose-.016
        rear=min(headZ-head*.46,l*.4-.045)
        face=[(0,leg,-.037,w-.006,back-leg,l,fur),(0,low,(rear+front)/2,head,top-low,front-rear,fur),
              (0,leg+.012,l*.42,w*.74,(back-leg)*.66,.057,white)]
        for s in [-1,1]:
            ex=s*g/2
            face.extend([(ex,eye-.03,front,.038,.065,.014,ink),(ex-.006,eye+.008,front+.009,.018,.022,.008,white)])
            if animal in ('cat','fox','wolf','rabbit'):
                eh=.156 if animal=='rabbit' else .07
                face.extend([(s*head*.36,top-.014,headZ,head*.25,eh,.056,fur),
                    (s*head*.36,top-.003,headZ+.03,head*.115,eh*.69,.008,'pink_terracotta')])
            if animal=='cat':
                for j in range(2):face.append((s*w*.49,back-.064,-.12+.065*j,.013,.065,.023,'brown_terracotta'))
        if animal=='chicken':
            face.extend([(0,eye-.066,front+.024,.14,.055,.066,'yellow_concrete'),(0,top,headZ,.03,.054,.098,'red_concrete'),(0,low-.035,front,.051,.053,.045,'red_concrete')])
        elif animal=='frog':
            face.append((0,low+.04,front,.32,.014,.016,'brown_concrete'))
            for s in [-1,1]:face.append((s*.22,leg-.02,-.11,.14,.109,.18,fur))
        elif animal=='pig':
            face.append((0,low+.023,front+.023,.153,.084,.056,'pink_concrete'))
            for s in [-1,1]:face.append((s*.041,low+.047,front+.054,.025,.032,.011,'brown_concrete'))
        else:
            face.extend([(0,low+.008,front+.02,head*.52,.064,.079,white),(0,low+.041,front+.063,.05,.035,.022,ink if animal!='rabbit' else 'pink_terracotta')])
        if animal!='frog':
            tail=.14 if animal=='fox' else .068
            for j in range(1 if animal in ('pig','rabbit','chicken') else 3):
                face.append((0,back-.108+j*.049,-l*.5-.058-j*.063,tail,tail,.096,white if j==2 or animal=='rabbit' else fur))
        for frame in range(4):
            shape=list(face)
            for s in [-1,1]:
                for d in ([1] if animal=='chicken' else [-1,1]):
                    shift=(1 if frame==1 else -1 if frame==2 else 0)*s*d
                    lift=max(0,shift)*.044
                    width=min(.107,w*.32)
                    Z=(l*.31*d-.037 if animal!='chicken' else -.02)+shift*.044
                    if frame==3 and d<0:Z+=.063
                    shape.extend([(s*w*.29,lift,Z,width,leg-lift+.016,width,fur if animal!='chicken' else 'yellow_concrete'),
                       (s*w*.29,lift,Z+.017,width+.014,.052,width+.043,white if animal not in ('frog','chicken') else fur)])
                    if frame==3 and d<0:shape.append((s*w*.32,0,Z-.051,width*1.46,leg+.014,width*1.81,fur))
            model('pet'+str(tone)+'f'+str(frame),shape)
    model('shades',frames)

make('acorn',[(0,-6,0,6,2,6,'brown_terracotta'),(0,-4,0,9,7,9,'orange_terracotta'),(0,3,0,12,3,12,'dark_oak_planks'),(0,6,0,2,2,2,'spruce_planks'),(3,6,0,4,1,3,'lime_terracotta')])
make('flower',[(0,-1,0,3,3,2,gold)]+[(x,y-1,-.25,2.4,2.4,1.2,'white_concrete') for x,y in [(0,3),(0,-3),(3,0),(-3,0),(2,2),(-2,2),(2,-2),(-2,-2)]])
make('vacuum',[(0,-4,0,15,4,12,ink),(0,-4,0,12,4,15,ink),(0,0,0,14,2,12,'white_concrete'),(0,0,0,12,2,14,'white_concrete'),(0,2,0,5,1,5,'cyan_concrete')]+[(s*3,-3,d*7.5,1.5,1.5,.3,sky) for s in [-1,1] for d in [-1,1]])
cookie=[]
for w,h in [(14,6),(12,10),(10,12),(6,14)]:
    cookie.extend([(0,-h/2,0,w,h,2.9,'brown_terracotta'),(0,-h/2+.55,0,w-1.1,h-1.1,3.05,'orange_terracotta')])
for a,b in [(-4,0),(0,-4),(2,2),(4,-2),(-2,4),(-1,0)]:
    cookie.append((a,b-.85,0,1.7,1.7,3.28,'dark_oak_planks'))
make('cookie',cookie)
make('football',[(0,-6,0,12,12,12,'white_concrete'),(0,-3,0,6,6,12.3,ink),(0,-3,0,12.3,6,6,ink),(0,-6.15,0,6,12.3,6,ink)])
for name in ['feather','book','bundle','compass','fishing_rod','clock','leather_chestplate','lime_dye']:
    model='minecraft:item/'+('compass_16' if name=='compass' else 'clock_00' if name=='clock' else 'iron_chestplate' if name=='leather_chestplate' else name)
    assets['assets/petcraft/items/'+name+'.json']=dict(model={'type':'minecraft:select','property':'minecraft:display_context',
        'cases':[{'when':['thirdperson_righthand','thirdperson_lefthand'],'model':{'type':'minecraft:empty'}}],
        'fallback':{'type':'minecraft:model','model':model}})
# Keep the normal inventory and first-person model. The server renders a miniature on the animal.
for block in 'oak_planks cherry_planks glass bookshelf shroomlight pink_wool bricks spruce_stairs calcite blue_carpet azalea_leaves stripped_spruce_wood sea_lantern red_wool cherry_leaves amethyst_block quartz_block dark_prismarine blue_ice cherry_stairs moss_block end_rod pink_stained_glass stone_bricks cherry_slab'.split():
    assets['assets/petcraft/items/build_'+block+'.json']=dict(model={'type':'minecraft:select','property':'minecraft:display_context',
        'cases':[{'when':['thirdperson_righthand','thirdperson_lefthand'],'model':{'type':'minecraft:empty'}}],
        'fallback':{'type':'minecraft:model','model':'minecraft:block/'+block}})
assets['assets/petcraft/items/fishing_rod.json']['model']['fallback']={
    'type':'minecraft:condition','property':'minecraft:fishing_rod/cast',
    'on_true':{'type':'minecraft:model','model':'minecraft:item/fishing_rod_cast'},
    'on_false':{'type':'minecraft:model','model':'minecraft:item/fishing_rod'}}
# Tiny silhouettes with GUI transforms so fitted pieces remain legible in the catalogue.
def clone(src,dst,replacements):
    import copy
    data=copy.deepcopy(assets['assets/petcraft/models/item/'+src+'.json'])
    for key,tex in data['textures'].items():
        data['textures'][key]='minecraft:block/'+replacements.get(tex.split('/')[-1],tex.split('/')[-1])
    assets['assets/petcraft/models/item/'+dst+'.json']=data
    assets['assets/petcraft/items/'+dst+'.json']=dict(model=dict(type='minecraft:model',model='petcraft:item/'+dst))
for a in ('cat','chicken','fox','rabbit','frog','wolf','pig'):
    clone('shades_'+a,'rose_'+a,{ink:'magenta_concrete',gold:'pink_concrete'})
    clone('coat_'+a,'winter_'+a,{'red_terracotta':'light_blue_concrete','red_concrete':'blue_concrete',gold:'diamond_block'})
for side in ('left','right'):
    clone(side,'frost_'+side,{navy:'blue_ice','cyan_concrete':'white_concrete',gold:'packed_ice'})
    clone(side,'bee_'+side,{navy:'yellow_concrete',sky:ink,'cyan_concrete':'honeycomb_block',gold:ink})
    clone(side,'orchid_'+side,{navy:'purple_concrete',sky:'pink_concrete','cyan_concrete':'magenta_concrete'})
for name,trim,stone in [('royal',gold,'emerald_block'),('crystal','amethyst_block','diamond_block')]:
    p=[]
    for s in (-1,1):
        p.extend([(s*5,0,0,1,1.6,10,trim),(0,0,s*5,11,1.6,1,trim)])
        for x in (-4,0,4):
            p.extend([(x,1.5,s*5,1.6,2 if x else 3,1,trim),(x,3.5 if x else 4.5,s*5,1.5,1.5,1.5,stone)])
    make(name,p)
make('sprout',[(0,0,0,.9,4,.9,'green_concrete'),(-2,3.5,0,4,1,2,'lime_concrete'),(-3,4.5,0,2,1,1.5,'lime_concrete'),(1.8,2,0,3.5,1,2,'green_concrete'),(3,3,0,2,1,1.5,'green_concrete')])
make('woodcap',[(0,0,0,13,1,10,'green_concrete'),(0,1,0,10,2,8,'lime_terracotta'),(-1,3,-1,8,2,6,'green_concrete'),(-3,5,-2,5,1,4,'green_concrete'),(4,2,0,1,5,1,gold)]+[(4+j*.68,4+j,0,2,1.6,.9,'red_concrete') for j in range(5)])
make('halo',[(0,3,s*5,8,.55,.8,gold) for s in [-1,1]]+[(s*5,3,0,.8,.55,8,gold) for s in [-1,1]]+[(s*4.4,3,t*4.4,1.4,.55,1.4,gold) for s in [-1,1] for t in [-1,1]])
make('cap',[(0,0,0,10,1,10,'white_concrete'),(0,1,0,14,2,11,'red_concrete'),(0,1,0,11,2,14,'red_concrete'),(0,3,0,10,2,10,'red_concrete'),(0,5,0,6,1,6,'red_concrete')]+[(s*3,3.2,t*5,2,1.5,.5,'white_concrete') for s in [-1,1] for t in [-1,1]])
make('lotus',[(0,0,0,13,.65,9,'green_concrete'),(0,0,0,9,.65,13,'lime_concrete'),(0,.7,0,3,2,3,gold)]+[(s*2,.75,t*2,2,2.5,2,pink) for s in [-1,1] for t in [-1,1]])
for path,data in list(assets.items()):
    if '/models/item/' not in path:continue
    name=path.split('/')[-1].split('.')[0]
    if name in ['football','vacuum','acorn']:continue
    scale=2.5 if name.startswith(('rose_','shades_','winter_','coat_','mage_','ranger_','skipper_')) else .78
    data['display']={'gui':{'rotation':[20,145,0],'translation':[0,0 if scale>1 else -2,0],'scale':[scale]*3}}
with zipfile.ZipFile('Grove-4.zip','w',zipfile.ZIP_DEFLATED) as z:
    for file,data in assets.items():
        z.writestr(zipfile.ZipInfo(file,(2026,1,1,0,0,0)),json.dumps(data,separators=(',',':')),compress_type=zipfile.ZIP_DEFLATED)
print(hashlib.sha1(Path('Grove-4.zip').read_bytes()).hexdigest())
