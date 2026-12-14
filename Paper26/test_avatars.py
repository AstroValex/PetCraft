import json, zipfile, re
from pathlib import Path
h=Path('src/Hop.java').read_text()
groups=json.loads('['+h.split('[] category={')[1].split('}')[0]+']')
z=zipfile.ZipFile('Grove-26-402.zip')
assert 'displayAnchor' not in h and 'p.addPassenger(d)' in h
assert 'meta.setCustomModelDataComponent(data)' in h
for species,n in zip('rabbit cat fox wolf frog pig chicken'.split(),[5,6,2,5,3,5,5]):
    item=json.loads(z.read('assets/petcraft/items/pal_'+species+'.json'))['model']
    assert item['type']=='minecraft:composite'
    keys=[set(map(str,range(n))),set('stand sit stepL stepR runL runR jump'.split())]
    keys+=[{str(i) for i,g in enumerate(groups) if g==slot} for slot in range(5)]
    assert len(item['models'])==len(keys)
    for j,layer in enumerate(item['models']):
        assert layer['property']=='minecraft:custom_model_data'
        def resolve(m):
            if m['type']=='minecraft:model':yield m['model']
            elif m['type']=='minecraft:select':
                for option in m['cases']:yield from resolve(option['model'])
                yield from resolve(m['fallback'])
            else:assert m['type']=='minecraft:empty'
        if j==1:
            assert layer['index']==0
            assert {c['when'] for c in layer['cases']}==keys[0]
            for c in layer['cases']:
                assert c['model']['index']==1
                assert {p['when'] for p in c['model']['cases']}==keys[1]
        else:
            assert layer['index']==j
            assert {c['when'] for c in layer['cases']}==keys[j]
        for ref in resolve(layer):
            model=ref.replace(':','/models/')
            data=json.loads(z.read('assets/'+model+'.json'))
            assert data['elements']
            for part in data['elements']:
                for face in part['faces'].values():
                    assert face['texture'][1:] in data['textures']
                assert all(-16<=x<y<=32 for x,y in zip(part['from'],part['to']))
            if j==1:assert min(e['from'][1] for e in data['elements'])>=8
print('Seven composite avatars, 31 palettes, seven poses and all wearable selectors passed')
