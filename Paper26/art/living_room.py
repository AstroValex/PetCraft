"""Cookie Chaos: Giant Living Room.

Reads the owner-supplied MCEdit schematic (art/maps/giant_living_room.schematic), keeps every
authored block, and adds what the game needs:
  * a plank floor under the room (the schematic has none),
  * cobwebs removed (they trap small animals),
  * climbable wooden posts with ladders up to each big piece of furniture,
  * a picnic-basket drop-off with stair crates outside and a ladder inside,
  * hidden light blocks under the ceiling.
Then it computes, with the same movement rules players have (walk, 1-block jump, drop, ladders),
which surfaces are reachable, and picks cookie hiding spots that sit well away from any edge.

Writes src/LivingRoom.java (palette + gzip volume + spots + ladders).
Run from Paper26:  python3 art/living_room.py
"""
import base64, gzip, random, sys
from collections import deque
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(Path(__file__).resolve().parent))
from nbt import parse  # noqa: E402

COL = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan',
       'purple', 'blue', 'brown', 'green', 'red', 'black']
PLANK = {0: 'oak', 1: 'spruce', 2: 'birch', 3: 'jungle', 4: 'acacia', 5: 'dark_oak'}
FACE = {0: 'east', 1: 'west', 2: 'south', 3: 'north'}
AIR = 'minecraft:air'


def legacy(i, d):
    if i == 0 or i == 30: return AIR                       # cobwebs removed
    simple = {1: 'stone', 2: 'grass_block[snowy=false]', 3: 'dirt', 14: 'gold_ore', 15: 'iron_ore', 16: 'coal_ore',
              21: 'lapis_ore', 41: 'gold_block', 56: 'diamond_ore', 73: 'redstone_ore[lit=false]',
              74: 'redstone_ore[lit=false]', 85: 'oak_fence[east=false,north=false,south=false,waterlogged=false,west=false]',
              129: 'emerald_ore', 155: 'quartz_block', 172: 'terracotta', 173: 'coal_block', 43: 'smooth_quartz'}
    if i in simple: return 'minecraft:' + simple[i]
    if i == 5: return f'minecraft:{PLANK[d]}_planks'
    if i == 35: return f'minecraft:{COL[d]}_wool'
    if i == 95: return f'minecraft:{COL[d]}_stained_glass'
    if i == 159: return f'minecraft:{COL[d]}_terracotta'
    if i == 251: return f'minecraft:{COL[d]}_concrete'
    if i == 252: return f'minecraft:{COL[d]}_concrete_powder'
    if i == 44: return 'minecraft:quartz_slab[type=' + ('top' if d & 8 else 'bottom') + ',waterlogged=false]'
    if i in (156, 164):
        n = 'quartz_stairs' if i == 156 else 'dark_oak_stairs'
        return f'minecraft:{n}[facing={FACE[d & 3]},half={"top" if d & 4 else "bottom"},shape=straight,waterlogged=false]'
    raise KeyError((i, d))


# --------------------------------------------------------------------------------------------- volume
# Local frame: x = sx - CX, z = sz - CZ, y = sy (floor surface at y = 0, floor blocks at y = -1).
CX, CZ = 48, 52
X0, X1, Z0, Z1, Y0, Y1 = -48, 48, -52, 60, -1, 61     # inclusive bounds of the stored volume
WX, WZ, WY = X1 - X0 + 1, Z1 - Z0 + 1, Y1 - Y0 + 1
INNER = (-47, 47, -51, 52)                                 # walkable interior (inside the walls)


class Room:
    def __init__(self, path):
        d = parse(gzip.open(path).read())
        W, H, L = d['Width'], d['Height'], d['Length']
        B, D = d['Blocks'], d['Data']
        self.v = [AIR] * (WX * WY * WZ)
        for sy in range(min(H, Y1 + 1)):
            for sz in range(L):
                for sx in range(W):
                    s = legacy(B[(sy * L + sz) * W + sx], D[(sy * L + sz) * W + sx] & 15)
                    if s != AIR: self.set(sx - CX, sy, sz - CZ, s)

    def idx(self, x, y, z): return ((y - Y0) * WZ + (z - Z0)) * WX + (x - X0)

    def get(self, x, y, z):
        if not (X0 <= x <= X1 and Z0 <= z <= Z1 and Y0 <= y <= Y1): return 'minecraft:bedrock'
        return self.v[self.idx(x, y, z)]

    def set(self, x, y, z, s): self.v[self.idx(x, y, z)] = s

    def open(self, x, y, z):
        s = self.get(x, y, z)
        return s == AIR or s.startswith('minecraft:ladder') or s.startswith('minecraft:light[')

    def ladder(self, x, y, z): return self.get(x, y, z).startswith('minecraft:ladder')

    def stand(self, x, y, z):
        a, b, c, d = INNER
        return a <= x <= b and c <= z <= d and 0 <= y < Y1 - 1 and not self.open(x, y - 1, z) \
            and self.open(x, y, z) and self.open(x, y + 1, z)


room = Room(ROOT / 'art' / 'maps' / 'giant_living_room.schematic')

# Floor: long oak boards with a darker seam every fourth row.
for x in range(X0, X1 + 1):
    for z in range(Z0, Z1 + 1):
        if room.get(x, -1, z) == AIR:
            room.set(x, -1, z, 'minecraft:spruce_planks' if z % 4 == 0 else 'minecraft:oak_planks')

# ------------------------------------------------------------------------------------- picnic basket
BX, BZ = 24, 38          # basket centre (local)
SPAWN = (17, 0, 38)
WOVEN = ['minecraft:stripped_oak_wood[axis=y]', 'minecraft:brown_terracotta']
for dx in range(-3, 4):
    for dz in range(-3, 4):
        x, z = BX + dx, BZ + dz
        rim = max(abs(dx), abs(dz)) == 3
        room.set(x, -1, z, 'minecraft:red_wool' if (dx + dz) % 2 == 0 else 'minecraft:white_wool')
        for y in range(0, 6): room.set(x, y, z, AIR)
        if rim:
            for y in range(0, 3): room.set(x, y, z, WOVEN[(dx + dz + y) % 2])
            room.set(x, 3, z, 'minecraft:red_carpet' if (dx + dz) % 2 == 0 else 'minecraft:white_carpet')
# crate steps on the west side lead up to the rim (each step one block)
for k, x in enumerate((BX - 6, BX - 5, BX - 4)):
    for z in (BZ - 1, BZ, BZ + 1):
        for y in range(0, k + 1): room.set(x, y, z, 'minecraft:barrel[facing=up,open=false]' if y == k else 'minecraft:spruce_planks')
# inside ladder on the east rim to climb back out
for y in range(0, 4): room.set(BX + 2, y, BZ, 'minecraft:ladder[facing=west,waterlogged=false]')

# ------------------------------------------------------------------------------------- movement rules
def moves(n, use_ladders=True):
    x, y, z = n
    out = []
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        a, c = x + dx, z + dz
        if room.stand(a, y, c): out.append((a, y, c)); continue
        if room.stand(a, y + 1, c) and room.open(x, y + 2, z): out.append((a, y + 1, c)); continue
        if room.open(a, y, c) and room.open(a, y + 1, c):
            k = y - 1
            while k >= 0 and room.open(a, k, c):
                if room.stand(a, k, c): out.append((a, k, c)); break
                k -= 1
    if use_ladders and room.ladder(x, y, z) and room.open(x, y + 1, z) and room.open(x, y + 2, z):
        out.append((x, y + 1, z))
    return out


def reachable(start):
    seen = {start}; q = deque([start])
    while q:
        n = q.popleft()
        for m in moves(n):
            if m not in seen: seen.add(m); q.append(m)
    return seen


def surfaces():
    """Flat connected regions of standable cells at one height."""
    cells = {(x, y, z) for x in range(INNER[0], INNER[1] + 1) for z in range(INNER[2], INNER[3] + 1)
             for y in range(0, 58) if room.stand(x, y, z)}
    comp = {}; out = []
    for c in cells:
        if c in comp: continue
        group = [c]; comp[c] = len(out); i = 0
        while i < len(group):
            x, y, z = group[i]; i += 1
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                m = (x + dx, y, z + dz)
                if m in cells and m not in comp: comp[m] = len(out); group.append(m)
        out.append(group)
    return out


def roomy(x, y, z):
    if not all(room.stand(x + a, y, z + b) for a in range(-2, 3) for b in range(-2, 3)): return False
    return room.open(x, y + 2, z)


# ------------------------------------------------------------------------------------------ ladders
LADDERS = []          # (lx, lz, base y, top y, ex, ez)  ex/ez = first cell on the surface


def ladder_at(tops, reach, goal):
    """Find the shortest ladder from a reachable floor to any cell in tops.
    Prefer a ladder fixed straight onto a furniture face; otherwise stand a wooden post beside it."""
    best = None
    for (ex, t, ez) in tops:
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for post in (False, True):
                px, pz = (ex + dx, ez + dz) if post else (ex, ez)
                lx, lz = px + dx, pz + dz
                if post and room.stand(px, t, pz): continue
                if not (INNER[0] + 1 <= lx <= INNER[1] - 1 and INNER[2] + 1 <= lz <= INNER[3] - 1): continue
                yb = None
                for k in range(t - 1, -1, -1):
                    if not room.open(lx, k - 1, lz): yb = k; break
                if yb is None or (lx, yb, lz) not in reach: continue
                h = t - yb
                if h < 2 or h > 50: continue
                if not all(room.open(lx, y, lz) for y in range(yb, t + 3)): continue
                if post:
                    if not all(room.open(px, y, pz) for y in range(yb, t + 2)): continue
                else:
                    if not all(not room.open(px, y, pz) for y in range(yb, t)): continue
                if any(room.ladder(lx + a, y, lz + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) for y in range(yb, t)): continue
                score = h + (6 if post else 0) + (0 if (ex, t, ez) in goal else 2) + 0.01 * (abs(lx - SPAWN[0]) + abs(lz - SPAWN[2]))
                if best is None or score < best[0]: best = (score, ex, ez, t, px, pz, lx, lz, yb, dx, dz, post)
    return best


def place_ladder(group, reach, all_groups):
    goal = set(group)
    tops = set(group)
    # lips and steps around the surface (a sofa front, a shelf rim) are fine landing cells too
    near = {(x + a, y + dy, z + b) for (x, y, z) in group for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) for dy in (-1, 1)}
    for g in all_groups:
        if g[0] not in reach and any(c in near for c in g): tops |= set(g)
    best = ladder_at(tops, reach, goal)
    if not best: return False
    _, ex, ez, t, px, pz, lx, lz, yb, dx, dz, post = best
    face = {(1, 0): 'east', (-1, 0): 'west', (0, 1): 'south', (0, -1): 'north'}[(dx, dz)]
    if post:
        for y in range(yb, t): room.set(px, y, pz, 'minecraft:stripped_spruce_log[axis=y]')
    for y in range(yb, t + 1): room.set(lx, y, lz, f'minecraft:ladder[facing={face},waterlogged=false]')
    LADDERS.append((lx, lz, yb, t, ex if not post else px, ez if not post else pz))
    return True


reach = reachable(SPAWN)
for _ in range(30):
    groups = [g for g in surfaces() if len(g) >= 36 and g[0][1] >= 3 and g[0] not in reach and any(roomy(*c) for c in g)]
    groups.sort(key=lambda g: (-len(g)))
    placed = False
    allg = surfaces()
    for g in groups:
        if place_ladder(g, reach, allg):
            reach = reachable(SPAWN); placed = True; break
    if not placed: break

# hidden lights just under the ceiling and at mid-height around the walls
for x in range(-44, 45, 8):
    for z in range(-48, 50, 8):
        for y in (57, 30):
            if room.get(x, y, z) == AIR: room.set(x, y, z, 'minecraft:light[level=15,waterlogged=false]')

reach = reachable(SPAWN)

# -------------------------------------------------------------------------------------- cookie spots
cand = [c for c in reach if roomy(*c)
        and (c[0] - BX) ** 2 + (c[2] - BZ) ** 2 > 12 ** 2
        and (c[1] > 0 or (INNER[0] + 5 <= c[0] <= INNER[1] - 5 and INNER[2] + 5 <= c[2] <= INNER[3] - 5))]
high = [c for c in cand if c[1] > 0]
low = [c for c in cand if c[1] == 0]
rng = random.Random(7)


def spread(pool, n):
    pool = sorted(pool); out = []
    if not pool: return out
    out.append(rng.choice(pool))
    dist = {c: (c[0] - out[0][0]) ** 2 + (c[2] - out[0][2]) ** 2 + 4 * (c[1] - out[0][1]) ** 2 for c in pool}
    while len(out) < n and dist:
        c = max(dist, key=dist.get)
        if dist[c] < 9: break
        out.append(c); del dist[c]
        for k in dist: dist[k] = min(dist[k], (k[0] - c[0]) ** 2 + (k[2] - c[2]) ** 2 + 4 * (k[1] - c[1]) ** 2)
    return out


SPOTS = spread(high, 80) + spread(low, 30)

# -------------------------------------------------------------------------------------------- write
pal = [AIR]; index = {AIR: 0}; raw = bytearray(len(room.v))
for i, s in enumerate(room.v):
    if s not in index: index[s] = len(pal); pal.append(s)
    raw[i] = index[s]
assert len(pal) < 256
blob = base64.b64encode(gzip.compress(bytes(raw), 9)).decode()
chunks = [blob[i:i + 60000] for i in range(0, len(blob), 60000)]

java = ['package hop;', '',
        '// GENERATED by art/living_room.py from art/maps/giant_living_room.schematic. Do not edit by hand.',
        '/** Cookie Chaos map data: the Giant Living Room (supplied by the PetCraft owner) with PetCraft floor,',
        ' *  ladders, picnic basket and lights. Logic lives in LivingRoom.java. */',
        'final class LivingRoomData {',
        f' static final int X0={X0},X1={X1},Z0={Z0},Z1={Z1},Y0={Y0},Y1={Y1};',
        f' static final int BASKET_X={BX},BASKET_Z={BZ},SPAWN_X={SPAWN[0]},SPAWN_Z={SPAWN[2]};',
        ' static final String[] PALETTE={']
java += [f'    "{s}",' for s in pal]
java += [' };', ' static final String[] DATA={']
java += [f'    "{c}",' for c in chunks]
java += [' };', ' /** x, y, z of every cookie hiding spot (all reachable, none near an edge). */', ' static final int[][] SPOTS={']
java += ['    ' + ','.join('{%d,%d,%d}' % c for c in SPOTS[i:i + 8]) + ',' for i in range(0, len(SPOTS), 8)]
java += [' };', ' /** ladder x, z, bottom y, top y, then the surface cell it leads onto. */', ' static final int[][] LADDERS={']
java += ['    {%d,%d,%d,%d,%d,%d},' % l for l in LADDERS]
java += [' };', '}', '']
(ROOT / 'src' / 'LivingRoomData.java').write_text('\n'.join(java), encoding='utf-8')
print(f'{len(pal)} states, {len(blob)} b64 chars in {len(chunks)} chunks, {len(LADDERS)} ladders, '
      f'{len(reach)} reachable cells, {len(high)}+{len(low)} candidate spots -> {len(SPOTS)} spots')
for l in LADDERS: print('ladder', l)

if '--dump' in sys.argv:
    import json
    pal2 = pal; blocks = []
    for y in range(Y0, Y1 + 1):
        for z in range(Z0, Z1 + 1):
            for x in range(X0, X1 + 1): blocks.append(index[room.get(x, y, z)])
    json.dump({'origin': [X0, Y0, Z0], 'size': [WX, WY, WZ], 'blocks': blocks, 'palette': pal2, 'entities': []},
              open(sys.argv[sys.argv.index('--dump') + 1], 'w'))
if '--report' in sys.argv:
    for g in sorted(surfaces(), key=len, reverse=True)[:40]:
        xs = [c[0] for c in g]; zs = [c[2] for c in g]
        print('y=%d n=%d x%d..%d z%d..%d roomy=%d reach=%s' % (g[0][1], len(g), min(xs), max(xs), min(zs), max(zs),
              sum(roomy(*c) for c in g), g[0] in reach))
