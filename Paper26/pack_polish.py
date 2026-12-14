"""Refit all seven composite avatars against their own actual model geometry.
Only the avatar models are modified; textures, items, world and other assets are preserved.
"""
import copy, hashlib, json, re, statistics, sys, zipfile
from pathlib import Path

SPECIES = 'rabbit cat fox wolf frog pig chicken'.split()
BASE = 'assets/petcraft/models/item/'
POSES = 'stand stepL stepR runL runR jump sit'.split()
COLORS = [5,6,2,5,3,5,5]

def bounds(parts):
    return ([min(e['from'][i] for e in parts) for i in range(3)],
            [max(e['to'][i] for e in parts) for i in range(3)])
def center(e,i): return (e['from'][i]+e['to'][i])/2
def width(e,i): return e['to'][i]-e['from'][i]
def transform(e, fn):
    e['from']=[round(fn(i,v),4) for i,v in enumerate(e['from'])]
    e['to']=[round(fn(i,v),4) for i,v in enumerate(e['to'])]
    if 'rotation' in e:
        e['rotation']['origin']=[round(fn(i,v),4) for i,v in enumerate(e['rotation']['origin'])]
def move(e,axis,delta):
    transform(e,lambda i,v:v+delta if i==axis else v)
def resize(parts, axis, scale, anchor):
    for e in parts: transform(e,lambda i,v:anchor+(v-anchor)*scale if i==axis else v)

def fit(species, parts, category, base, raised=False):
    body,head=base[0],base[2]
    lo,hi=head['from'],head['to']
    bl,bh=body['from'],body['to']
    if category==0: # headwear: central attachment, rabbit ears left clear
        low,high=bounds(parts)
        cap=(3.45 if species=='rabbit' else (hi[0]-lo[0])*1.06)
        resize(parts,0,min(1,cap/(high[0]-low[0])),8)
        resize(parts,1,.78 if species=='rabbit' else .88,low[1])
        low,high=bounds(parts)
        # Base enters the scalp by a hair, avoiding an airborne hat.
        for e in parts: move(e,1,hi[1]-.09-low[1])
        low,high=bounds(parts)
        target=(lo[2]+hi[2])/2
        for e in parts: move(e,2,target-(low[2]+high[2])/2)
    elif category==1: # facial plates, glasses & masks: head-front plane, not the old generic face
        low,high=bounds(parts)
        resize(parts,0,min(1,(hi[0]-lo[0])*1.04/(high[0]-low[0])),8)
        plates=[e for e in parts if width(e,2)<.85 and center(e,2)>=(lo[2]+hi[2])/2]
        if not plates: plates=parts
        # Eyes are just in front of the head cuboid, so the mask needs clearance.
        plate_z=statistics.median(e['from'][2] for e in plates)
        dz=hi[2]+.34-plate_z
        eye_y=hi[1]-((hi[1]-lo[1])*.47)
        plate_y=statistics.median(center(e,1) for e in plates)
        dy=max(-1.25,min(1.25,eye_y-plate_y))
        for e in parts: move(e,2,dz);move(e,1,dy)
        # Temples stay attached; keep thin front details ahead of the face plane.
        for e in plates:
            if e['from'][2]<hi[2]+.25: move(e,2,hi[2]+.25-e['from'][2])
    elif category==2: # clothes and backpacks: fit shell surfaces to actual torso
        # Keep detailed belt/buckle positions relative to their panel.
        left=[e for e in parts if center(e,0)<8-(8-bl[0])*.64]
        right=[e for e in parts if center(e,0)>8+(bh[0]-8)*.64]
        for side,edge,sign in ((left,bl[0],-1),(right,bh[0],1)):
            walls=[e for e in side if width(e,0)<.7 and width(e,1)>1.1 and width(e,2)>.8]
            if walls:
                inner=statistics.median(e['to' if sign<0 else 'from'][0] for e in walls)
                delta=edge+sign*.065-inner
                for e in side: move(e,0,delta)
        top=[e for e in parts if width(e,1)<.7 and width(e,0)>1.5 and width(e,2)>1.2 and center(e,1)>=(bl[1]+bh[1])/2]
        if top:
            lowest=min(e['from'][1] for e in top)
            delta=max(0,bh[1]+.055-lowest)
            for e in parts:
                if center(e,1)>=lowest:move(e,1,delta)
        # Surface-facing end panels should not disappear into the rump or breast.
        for e in parts:
            if width(e,2)<.65 and width(e,0)>1.2 and width(e,1)>.65:
                if center(e,2)<bl[2]+.7 and e['to'][2]>bl[2]-.055:
                    move(e,2,bl[2]-.055-e['to'][2])
                elif center(e,2)>bh[2]-.5 and e['from'][2]<bh[2]+.055 and e['to'][1]<lo[1]+.35:
                    move(e,2,bh[2]+.055-e['from'][2])
    elif category==3: # fold wing span toward shoulder while keeping wing roots intact
        for e in parts:
            transform(e,lambda i,v:8+(v-8)*(.83 if species in ('rabbit','chicken','frog') else .88) if i==0 else v)
    elif category==4: # pins: small, attached forehead badge instead of floating above head
        low,high=bounds(parts)
        for axis,limit in [(0,1.35),(1,1.15),(2,.38)]:
            resize(parts,axis,min(1,limit/max(.001,high[axis]-low[axis])),low[axis])
        low,high=bounds(parts)
        for e in parts:
            move(e,0,8-(low[0]+high[0])/2)
            move(e,1,hi[1]-.34-(low[1]+high[1])/2)
            move(e,2,hi[2]+.035-low[2])

def polish_body(species, name, parts):
    # Transform the assembled parts about the feet, including all cosmetic layers.
    if species=='rabbit':
        if re.fullmatch(r'pal_rabbit_\d+',name):
            for e in parts:
                if e['from'][1]>=16.7 and 10<e['from'][2]<13:
                    transform(e,lambda i,v:16.7+(v-16.7)*.82 if i==1 else v)
        resize(parts,1,.91,8)
    elif species=='frog':
        resize(parts,1,1.20,8)
    for e in parts:
        assert all(-16<=x<y<=32 for x,y in zip(e['from'],e['to'])),(name,e['from'],e['to'])

def run(old,new,source):
    h=Path(source).read_text(encoding='utf-8')
    groups=json.loads('['+h.split('[] category={')[1].split('}')[0]+']')
    with zipfile.ZipFile(old) as z:
        original={n:z.read(n) for n in z.namelist()}
    bases={s:json.loads(original[BASE+f'pal_{s}_0.json'])['elements'] for s in SPECIES}
    out=dict(original);changed=0
    for path,data in original.items():
        if not path.startswith(BASE):continue
        name=Path(path).stem
        m=re.fullmatch(r'pal_([a-z]+)_(?:(wear|raised)(\d+)|(\d+)(?:_(stand|stepL|stepR|runL|runR|jump|sit))?)',name)
        if not m or m[1] not in SPECIES:continue
        species,typ,num,_,pose=m.groups()
        model=json.loads(data);parts=model['elements']
        if typ:
            fit(species,parts,groups[int(num)],bases[species],typ=='raised')
        polish_body(species,name,parts)
        out[path]=json.dumps(model,separators=(',',':'),ensure_ascii=False).encode()
        changed+=out[path]!=data
    assert changed>500,changed
    with zipfile.ZipFile(new,'w',zipfile.ZIP_DEFLATED,compresslevel=7) as z:
        for name,data in out.items():z.writestr(name,data)
    with zipfile.ZipFile(new) as z:
        assert z.testzip() is None
        assert set(z.namelist())==set(original)
        for species,n in zip(SPECIES,COLORS):
            item=json.loads(z.read('assets/petcraft/items/pal_'+species+'.json'))['model']
            def refs(node):
                if node['type']=='minecraft:model':yield node['model']
                elif node['type']=='minecraft:select':
                    for case in node['cases']:yield from refs(case['model'])
                    yield from refs(node['fallback'])
            for layer in item['models']:
                for ref in refs(layer):assert 'assets/'+ref.replace(':','/models/')+'.json' in out
            for c in range(n):
                for pose in POSES:
                    obj=json.loads(z.read(BASE+f'pal_{species}_{c}_{pose}.json'))
                    assert min(e['from'][1] for e in obj['elements'])>=8
    print(f'Updated {changed} avatar models, validated all composite references; pack SHA1 {hashlib.sha1(Path(new).read_bytes()).hexdigest()}')

if __name__=='__main__':
    run(*sys.argv[1:4])
