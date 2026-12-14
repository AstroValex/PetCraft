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
# Hinge origin. The display half turn cancels the item renderer rotation.
for sign,side in [(-1,'left'),(1,'right')]:
    for index,(prefix,base,trim,widths) in enumerate([
        ('',navy,gold,[3,5,7,8,9,9,8,7,6,5,4,3,2]),
        ('bee_',sky,ink,[3,6,9,10,10,9,6,3,4,5,5,4,2]),
        ('orchid_','purple_concrete',pink,[4,7,11,12,11,7,4,5,7,8,7,5,2]),
        ('frost_','blue_ice','quartz_block_top',[3,6,12,7,6,11,7,5,9,5,4,6,3,1]),
        ('glide0_',ink,'orange_concrete',[3,6,10,13,11,8,6,10,8,6,4,7,5,3,1]),
        ('glide1_','green_terracotta','lime_concrete',[2,4,6,7,8,9,8,8,7,6,6,5,4,3,2,1]),
        ('glide2_','purple_concrete','magenta_concrete',[4,8,12,11,9,7,6,5,4,3,3,3,2,2,1,1]),
        ('glide3_','cyan_concrete','diamond_block',[3,5,8,10,9,7,8,10,8,6,5,4,3,3,2,1]),
        ('phoenix_', 'red_concrete',gold,[4,9,13,7,11,6,10,4,9,4,7,4,5,2,1]),
        ('petal_', pink,'white_concrete',[3,8,11,13,11,8,4,8,10,9,6,3]),
        ('kite_', sky,navy,[2,4,6,8,10,12,10,8,6,4,2,1,1,1,1]),
        ('ray_', ink,sky,[2,7,13,12,9,7,5,4,3,2,2,1]),
        ('moth_', 'cyan_concrete','sea_lantern',[3,7,10,12,13,9,5,6,8,6,4,2,1,1,1,1])]):
        parts=[]
        for j,w in enumerate(widths):
            root=.3+j*(.27 if index in (1,2) else .44)
            height=(.23*j if index in (3,4) else .08*j)
            color=base
            if index==1 and j in (2,6,9):color='yellow_concrete'
            if index==12 and j in [3,4,9]:color='blue_concrete'
            if index==7:color=['purple_concrete','blue_concrete','cyan_concrete','lime_concrete'][j//4]
            parts.extend([(sign*(root+w/2),height,-j,w,.62,1.08,color),
                          (sign*(root+w-.32),height-.06,-j,.66,.86,1.06,trim),
                          (sign*(root+.26),height+.5,-j,.52,.32,1.1,trim)])
            if index in (3,4) and w>=9:
                for step in range(3):
                    parts.append((sign*(root+w-.22+step*.5),height+.55+step*.87,-j,.84,1,.84,trim))
            elif index==6 and j in (3,6,9):
                parts.append((sign*(root+w-.4),height,-j-2,1,.6,5,trim))
            elif j in (3,4,9) and w>=5:
                parts.append((sign*(root+w*.6),height+.62,-j,1.4,.18,1.04,'sea_lantern'))
        make(prefix+side,parts)
# Dimensions in blocks. Body width, length, drop, lens separation,
# lens width and height, temple reach, head width.
for animal,(w,l,h,g,a,b,r,head) in {
    'cat':(.199,.29,.111,.134,.101,.079,.165,.233),
    'chicken':(.356,.275,.139,.134,.091,.078,.121,.191),
    'fox':(.265,.321,.125,.193,.109,.078,.129,.31),
    'rabbit':(.294,.20,.108,.205,.097,.086,.127,.24),
    'frog':(.522,.27,.135,.31,.16,.112,.22,.55),
    'wolf':(.336,.29,.156,.151,.11,.096,.16,.243),
    'pig':(.419,.36,.17,.225,.13,.098,.22,.326)
}.items():
    def model(name,boxes):
        if animal=="chicken" and name.startswith(("coat","mage","ranger","skipper","suit","hive","icecoat","lotuscoat")):
            # Wrap the breast below the wattle and join the side panels.
            boxes=boxes+[(0,-.205,.19,.31,.078,.021,boxes[0][-1]),(0,-.208,.202,.318,.016,.013,gold)]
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
    model('shades',frames)
    # The bridge and temple arms stay in the same eye plane as the lenses.
    for i,(base,accent) in enumerate([('orange_concrete',ink),('cyan_concrete','white_concrete'),('purple_concrete',gold),(ink,'diamond_block')]):
        mask=[(0,b*.36,0,head+.014,b*.24,.014,base),(0,-b*.26,0,g-a+.021,b*.68,.014,base)]
        for side in (-1,1):
            mask.extend([(side*head/2,-b*.42,0,.019,b*.96,.015,base),
                         (side*head/2,0,-r/2,.009,.015,r,base),
                         (side*g/2,-b*.61,0,a+.018,b*.23,.016,base)])
            if i==0:
                mask.extend([(side*g*.31,-b,0,g*.64,b*.51,.02,base),
                             (side*g*.32,-b*.86,.011,g*.56,.012,.01,accent),
                             (side*g*.52,-b*.82,.011,.013,.019,.01,accent)])
            elif i==1:
                for j in (0,1):mask.append((side*head*.48,-b*(.48+j*.33),.013,head*.41,.009,.009,accent))
            elif i==2:
                for j in range(3):mask.append((side*g*(.38+j*.14),b*(.49+j*.13),.005,g*.2,.018,.018,accent))
            else:
                for j in range(3):mask.append((side*head*(.41-j*.085),-b*(.74+j*.17),0,head*.18,.027,.023,base if j!=1 else accent))
        if i==2:mask.append((0,-b*.98,.016,.026,b*.72,.042,gold))
        if i==3:mask.append((0,-b*.27,.013,.015,b*.95,.012,accent))
        model('lens'+str(i),mask)
    # Tailored silhouettes. The opening follows the chest and leaves legs free.
    for number,(name,fabric,trim) in enumerate([
        ('suit0','orange_concrete','white_concrete'),('suit1','green_terracotta','brown_concrete'),
        ('suit2',navy,'purple_concrete'),('suit3',ink,'cyan_concrete'),
        ('hive','yellow_concrete','brown_concrete'),('icecoat','light_blue_concrete','white_wool'),
        ('lotuscoat','lime_terracotta',pink)]):
        parts=[(0,0,0,w+.024,.014,l,fabric),(0,-h,l*.435,w+.024,h,.025,fabric)]
        for side in (-1,1):
            x=side*(w/2+.012)
            parts.extend([(x,-h,0,.024,h,l,fabric),(x,-h,l*.30,.046,h,l*.26,trim)])
            if name=='suit0':
                # Life vest with split buoyancy chambers and a rescue ring.
                for j in range(3):parts.append((x,-h*(j+1)/3,0,.066,h*.29,l*.88,trim if j==1 else fabric))
                for j in (-1,1):parts.append((side*w*.21,.016,j*l*.2,w*.39,.05,l*.36,fabric))
            if name=='suit1':
                # Rolled bedroll, brass buckles and twin trail panniers.
                parts.extend([(x,-h*.87,-l*.19,.105,h*.88,l*.48,trim),(x,-h*.36,-l*.19,.12,.029,l*.51,gold),
                              (side*w*.29,.02,-l*.3,w*.11,.105,.108,trim)])
            if name=='suit2':
                for j in range(5):
                    parts.append((side*w*.25,-.018*j,-l*(.26+j*.115),w*.47,.033,l*.17,gold if j==4 else trim))
                parts.extend([(x*1.07,-h*.68,.01,.022,.065,.02,gold),(x*1.07,-h*.56,.01,.022,.02,.064,gold)])
            if name=='suit3':
                for j in range(3):parts.append((x,-h*(j+1)/3,l*(.22-j*.18),.085-j*.014,h*.37,l*.42,trim if j==1 else 'polished_deepslate'))
                for j in range(4):parts.append((side*w*.17,.013+j*.004,l*(.24-j*.17),w*.29,.038,.036,trim))
            if name=='hive':
                for j in range(3):
                    z=l*(.25-.31*j)
                    parts.extend([(x,-h,z,.03,h,l*.1,trim),(side*w/4,.015,z,w*.54,.015,l*.1,trim)])
                parts.append((x,-.03,-l*.18,.098,.06,l*.44,'white_stained_glass'))
            if name=='icecoat':
                for j in range(5):parts.append((side*w*j/9,.01+.016*(4-j),l*.33,w*.14,.06,.09,trim))
                parts.extend([(x,-h,0,.048,.045,l,trim),(x,-h*.44,0,.043,.046,.046,'blue_ice')])
            if name=='lotuscoat':
                for j in range(5):parts.append((side*(w*.35+.027*j),.018-j*.028,-l*.22,w*.28,.032,l*(.54-.07*j),trim if j%2==0 else 'white_concrete'))
        if name=='suit1':parts.append((0,.019,-l*.3,w+.08,.094,.098,'lime_terracotta'))
        model(name,parts)
    for phase in range(4):
        pixels=[(0,0,0,g+a,.017,.02,ink)]
        for side in (-1,1):
            x=side*g*.5
            pixels.extend([(x,-b*.47,0,a,b,.015,ink),(side*head/2,.002,-r*.5,.014,.013,r,ink)])
            for j in range(4):
                pixels.append((x+a*(j-1.5)*.22,b*(.21-.12*j),.011,a*.21,b*.21,.008,gold if j==phase else 'white_concrete'))
        model('pixel'+str(phase),pixels)


make('acorn',[(0,-6,0,6,2,6,'brown_terracotta'),(0,-4,0,9,7,9,'orange_terracotta'),(0,3,0,12,3,12,'dark_oak_planks'),(0,6,0,2,2,2,'spruce_planks'),(3,6,0,4,1,3,'lime_terracotta')])
make('flower',[(0,-1,0,3,3,2,gold)]+[(x,y-1,-.25,2.4,2.4,1.2,'white_concrete') for x,y in [(0,3),(0,-3),(3,0),(-3,0),(2,2),(-2,2),(2,-2),(-2,-2)]])
make('vacuum',[(0,1,0,9,2,8,'orange_concrete'),(0,-2,7,10,2,1,ink)]+[(t*4,-4,6,5,.8,5,'cyan_concrete') for t in (-1,1)]+[(t*3,-1.8,7.6,1.5,1.4,.4,'sea_lantern') for t in (-1,1)]+[(0,-4,0,15,4,12,ink),(0,-4,0,12,4,15,ink),(0,0,0,14,2,12,'white_concrete'),(0,0,0,12,2,14,'white_concrete'),(0,2,0,5,1,5,'cyan_concrete')]+[(s*3,-3,d*7.5,1.5,1.5,.3,sky) for s in [-1,1] for d in [-1,1]])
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
# Seasonal collections. All fitted pieces use the individual animal templates.
make('sundae',[(0,0,0,11,1,10,'brown_concrete'),(0,1,0,8,3,8,'pink_concrete'),(0,4,0,6,2,6,'white_concrete'),(0,6,0,2,2,2,'red_concrete')]+[(s*2,6,0,1,3,1,gold) for s in (-1,1)])
make('sailcap',[(0,0,1,12,.8,12,navy),(0,1,0,11,2,10,'white_concrete'),(0,3,0,9,1,8,sky),(0,1,5,2,2,1,gold)])
make('antlers',[(0,0,0,11,1,4,'brown_concrete')]+[(s*(4+j),j*2,0,1.5,2.5,1.6,'brown_terracotta') for s in (-1,1) for j in range(4)]+[(s*4,4,0,3,1,1,gold) for s in (-1,1)]+[(s*3,4,0,1,3,1,gold) for s in (-1,1)])
make('astral',[(0,0,0,11,1,10,navy),(0,1,0,9,1,8,gold)]+[(s*4,2,0,2,5,2,'amethyst_block') for s in (-1,1)]+[(0,2+y,3,6-abs(y-2)*2,1,1,'diamond_block') for y in range(5)])
make('heartpin',[(0,-3,0,2,1,1,pink),(0,-2,0,4,1,1,pink),(0,-1,0,6,2,1,'red_concrete')]+[(s*2,1,0,2,1,1,'red_concrete') for s in (-1,1)])
make('bowpin',[(0,0,0,2,2,2,gold)]+[(s*2,-1,0,3,4,1,sky) for s in (-1,1)])
make('leafpin',[(i-2,i-2,0,2,3,1,'lime_concrete') for i in range(5)]+[(0,0,1,2,2,1,gold)])
make('starpin',[(0,-4,0,2,8,1,gold),(0,-1,0,8,2,1,gold),(0,-2,1,4,4,1,'diamond_block')])
make('oakpin',[(0,-2,0,4,4,2,'brown_terracotta'),(0,2,0,6,1,3,gold),(1,3,0,2,2,1,'green_concrete')])
make('sporepin',[(0,-2,0,2,4,1,'white_concrete'),(0,1,0,7,2,2,'red_concrete'),(0,3,0,4,1,2,'red_concrete')]+[(s*2,2,1,1,1,1,'white_concrete') for s in [-1,1]])
make('compasspin',[(0,-3,0,5,6,1,gold),(0,-2,1,4,4,1,navy)]+[(i-1,i-1,2,1,1,1,'red_concrete') for i in range(3)])
for mood,color in enumerate(['cyan_concrete','lime_concrete','orange_concrete','red_concrete']):
    ghost=[(0,-3,0,9,7,6,color),(0,4,0,7,1,5,color),(0,5,0,4,1,4,color)]
    for d in (-1,1):
        ghost.extend([(d*5,-1,0,2,2,3,color),(d*3,-5,0,2,2,5,color),
                      (d*2,0,3,1.6,2,1,ink),(d*2.2,1,3.55,.65,.7,.2,'white_concrete')])
        for j in range(4):
            ghost.extend([(d*(5+j),j*.95,-1,1.25,2.7,1.4,"white_concrete"),(d*(5+j),j*.95-1.4,-1,1.25,1.4,1.3,"light_blue_concrete")])
        ghost.append((d*3,-1,3,1,.55,.5,"pink_concrete"))
        if mood>=2:ghost.append((d*2.6,2.4,3,2,.8,1,ink))
        if mood==1:ghost.append((d,-1,3,1,.8,1,ink))
    ghost.extend([(0,-2,3,2,.9,1,ink),(0,-4,0,2,1,5,color)])
    ghost += [(x,y,-z,w,h,d,m) for x,y,z,w,h,d,m in ghost if z>=3]
    make('lumi'+str(mood),ghost)
white='white_concrete';leaf='lime_concrete';ruby='red_concrete';ice='diamond_block'
make('decks',[(0,4,0,13,1,2,ink),(0,5,0,9,.7,2,ice)]+[(s*x,y,0,w,h,d,c) for s in [-1,1] for x,y,w,h,d,c in [(6,0,1,5,2,ink),(6,-2,3,4,5,navy),(6.5,-1.5,3,3,3,ice)]])
make('berrycap',[(0,0,0,13,1,10,white),(0,1,0,10,4,9,ruby),(0,5,0,7,2,7,ruby),(0,7,0,9,1,3,leaf),(1,8,0,1,2,1,leaf)]+[(x,y,4.6,.6,1,.4,gold) for x,y in [(-3,2),(0,3),(3,2)]])
make('raft',[(x,0,0,2,1.6,10,'bamboo_block') for x in [-4,-2,0,2,4]]+[(0,1,0,.65,9,.65,'oak_planks')]+[(j/2,9-j,0,1+j,1,.7,white if j!=3 else ruby) for j in range(6)])
make('cloudhat',[(x,0,0,5,y,8,white) for x,y in [(-4,3),(0,6),(4,4)]]+[(i,-2,3,.8,2,.8,ice) for i in [-4,0,4]])
make('sunhat',[(0,0,0,14,1,13,gold),(0,1,0,9,2,9,'yellow_concrete'),(0,3,0,9,1,9,leaf),(0,4,0,7,1,7,gold)]+[(4+x,2+y,4.8,1.6,1.6,1,white if x or y else 'orange_concrete') for x,y in [(0,0),(0,1.6),(0,-1.6),(1.6,0),(-1.6,0)]])
make('chef',[(0,0,0,10,4,9,white),(0,.6,0,10.3,1,9.3,ruby)]+[(x,4,0,5,5-abs(x)/2,10,white) for x in [-4,0,4]])
make('peacock',[(0,0,0,11,1,9,gold)]+[(j*2,1,-2,1.9,8-abs(j)*1.4,1.2,'cyan_concrete') for j in range(-3,4)]+[(j*2,8-abs(j)*1.4,-1,1,1,1,ice) for j in range(-3,4)])
make('rosebud',[(0,0,0,12,1,8,leaf)]+[(x,y,z,w,3,d,c) for x,y,z,w,d,c in [(0,1,0,8,8,ruby),(-2,3,1,4,6,pink),(2,3,-1,4,6,ruby),(1,5,0,3,4,pink)]])
make('cometpin',[(0,-3,0,2,6,1,gold),(0,-1,0,6,2,1,gold)]+[(2+j,j,0,1,1,1,white) for j in range(4)])
make('firepin',[(0,-3,0,5,3,1,sky),(0,0,0,3,3,1,ice),(1,3,0,1,2,1,white),(0,-2,1,2,3,1,white)])
make('keypin',[(x,-3,0,1.8,6,1,white) for x in [-3,-1,1,3]]+[(x,0,1,1,3,1,ink) for x in [-2,0,2]])
make('fishpin',[(0,-2,0,6,4,1,'orange_concrete'),(-4,-3,0,2,6,1,gold),(0,-2,1,1,4,1,white),(2,0,1,1,1,1,ink)])
make('lumipin',[(0,-2,0,6,4,2,ice),(0,-3,0,3,1,1,sky)]+[(x,2,0,2,1,2,ice) for x in [-2,2]]+[(x,0,1,1,1,1,navy) for x in [-1.4,1.4]])
make('lumicrown',[(0,0,0,12,1,9,ice)]+[(x,1,-2,2,6-abs(x)*.6,2,white) for x in [-5,-2.5,0,2.5,5]]+[(0,2,4,3,3,2,gold)])
make('lanternpin',[(0,-3,0,4,6,3,'sea_lantern'),(0,3,0,6,1,4,navy),(0,-4,0,5,1,4,gold),(0,4,0,1,2,1,gold)])

make('briar',[(0,0,0,12,1,10,'dark_oak_planks')]+[(x,1,z,1.5,2+(abs(x)==5),1.5,'emerald_block') for x in (-5,-2,2,5) for z in (-4,4)]+[(0,1,z,2,3,2,gold) for z in (-5,5)]+[(0,4,z,1,1,1,ruby) for z in (-5,5)])
for path,data in list(assets.items()):
    if '/models/item/' not in path:continue
    name=path.split('/')[-1].split('.')[0]
    if name in ['football','vacuum','acorn']:continue
    scale=2.5 if name.startswith(('pixel','hive','icecoat','lotuscoat','suit','lens','rose_','shades_','winter_','coat_','mage_','ranger_','skipper_')) else .78
    data['display']={'gui':{'rotation':[20,145,0],'translation':[0,0 if scale>1 else -2,0],'scale':[scale]*3}}
    if name.startswith('lumi') and name[-1].isdigit():data['display']['gui']={'rotation':[0,0,0],'scale':[.93]*3}
# Small woven swatches shared across fitted pieces, with a diamond stitch.
import zlib,struct
def chunk(t,b):
    return struct.pack(">I",len(b))+t+b+struct.pack(">I",zlib.crc32(t+b))
def swatch(rgb):
    pixels=bytearray()
    for y in range(16):
        pixels.append(0)
        for x in range(16):
            shift=25 if abs(x%8-4)+abs(y%8-4)==3 else 6*((x+y)%2)-4
            pixels.extend(max(0,min(255,c+shift)) for c in bytes.fromhex(rgb))
    return bytes.fromhex("89504e470d0a1a0a")+chunk(b"IHDR",struct.pack(">IIBBBBB",16,16,8,2,0,0,0))+chunk(b"IDAT",zlib.compress(pixels))+chunk(b"IEND",b"")
cloth=dict(red_terracotta="ba3151",red_concrete="8c1c39",green_concrete="347858",green_terracotta="506b49",purple_concrete="75469e",blue_concrete="265791",blue_terracotta="303262",black_concrete="20213c",orange_concrete="ed6840",yellow_concrete="ffbf41",light_blue_concrete="82c7ec",lime_terracotta="6da446",brown_concrete="71402b",white_concrete="f2e9df",cyan_concrete="24bcb5",pink_concrete="eb89a9")
cloth.update(gold_block="ffca4d",emerald_block="39e690",diamond_block="61f6f7",quartz_block_top="fff6ea",white_wool="fff6f8",blue_ice="509eea",white_stained_glass="bdedff",polished_deepslate="394563")
for path,data in assets.items():
    if '/models/item/' in path and path.split('/')[-1].startswith(('coat_','winter_','suit','hive_','lotuscoat_','icecoat_','mage_','ranger_','skipper_')):
        for k,tex in data['textures'].items():
            key=tex.split('/')[-1]
            assert key in cloth,key
            data['textures'][k]='petcraft:item/weave_'+key
with zipfile.ZipFile('Grove-12.zip','w',zipfile.ZIP_DEFLATED) as z:
    for key,rgb in cloth.items():
        z.writestr(zipfile.ZipInfo('assets/petcraft/textures/item/weave_'+key+'.png',(2026,1,1,0,0,0)),swatch(rgb))
    for file,data in assets.items():
        z.writestr(zipfile.ZipInfo(file,(2026,1,1,0,0,0)),json.dumps(data,separators=(',',':')),compress_type=zipfile.ZIP_DEFLATED)
print(hashlib.sha1(Path('Grove-12.zip').read_bytes()).hexdigest())
