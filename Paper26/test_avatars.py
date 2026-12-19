"""Validate the generated avatars, wardrobe and furniture inside the shipped pack."""
import json, zipfile
from pathlib import Path
h = Path('src/Hop.java').read_text()
groups = json.loads('[' + h.split('[] category={')[1].split('}')[0] + ']')
z = zipfile.ZipFile('Grove-26-402.zip')
names = set(z.namelist())
assert 'displayAnchor' not in h and 'p.addPassenger(d)' in h
assert 'meta.setCustomModelDataComponent(data)' in h
POSES = set('stand sit stepL stepR runL runR jump idle blink'.split())

def resolve(m):
    t = m['type']
    if t == 'minecraft:model': yield m['model']
    elif t == 'minecraft:select':
        for option in m['cases']: yield from resolve(option['model'])
        yield from resolve(m['fallback'])
    elif t == 'minecraft:composite':
        for part in m['models']: yield from resolve(part)
    else: assert t == 'minecraft:empty', t

def check_model(ref, floor=None):
    path = 'assets/' + ref.replace(':', '/models/') + '.json'
    assert path in names, path
    data = json.loads(z.read(path))
    assert data['elements'], ref
    for part in data['elements']:
        for face in part['faces'].values():
            assert face['texture'][1:] in data['textures'], ref
        assert all(-16 <= x <= y <= 32 for x, y in zip(part['from'], part['to'])), ref
    for tex in data['textures'].values():
        t = 'assets/' + tex.replace(':', '/textures/') + '.png'
        assert t in names, t
    if floor is not None: assert min(e['from'][1] for e in data['elements']) >= floor, ref
    return data

total = 0
for species, n in zip('rabbit cat fox wolf frog pig chicken'.split(), [5, 6, 2, 5, 3, 5, 5]):
    item = json.loads(z.read('assets/petcraft/items/pal_' + species + '.json'))['model']
    assert item['type'] == 'minecraft:composite'
    body, slots = item['models'][0], item['models'][1:]
    assert body['index'] == 0 and {c['when'] for c in body['cases']} == set(map(str, range(n)))
    for c in body['cases']:
        assert c['model']['index'] == 1 and {p['when'] for p in c['model']['cases']} == POSES
        for ref in resolve(c['model']): check_model(ref, floor=7.5)
    assert len(slots) == 5
    for j, layer in enumerate(slots):
        assert layer['property'] == 'minecraft:custom_model_data' and layer['index'] == 2 + j
        assert {c['when'] for c in layer['cases']} == {str(i) for i, g in enumerate(groups) if g == j}, (species, j)
        for ref in resolve(layer): check_model(ref); total += 1
# Every wardrobe entry, including particle-only trails, must resolve to a standalone icon.
icons = list(range(len(groups)))
for i in icons:
    item = json.loads(z.read(f'assets/petcraft/items/icon_{i}.json'))['model']
    assert item == {'type':'minecraft:model','model':f'petcraft:item/icon_{i}'}, i
    check_model(item['model'])
closet = Path('src/Closet.java').read_text()
assert 'avatarStack(' not in closet
assert '"icon_"+n' in closet and 'TAB_ICON={0,93,98,105,109,11}' in closet
assert 'Soft gray' in h and 'Salt and pepper' not in h

furniture = h.count('"', h.index('static final String[] furniture='), h.index('};', h.index('static final String[] furniture='))) // 2
for i in range(furniture):
    item = json.loads(z.read(f'assets/petcraft/items/furn_{i}.json'))['model']
    for ref in resolve(item): check_model(ref)
assert 'assets/petcraft/textures/item/tv_show.png.mcmeta' in names
print(f'Seven animals, 31 colours, 7 poses, {total} fitted wardrobe models, {len(icons)} icons and {furniture} furniture pieces passed')

