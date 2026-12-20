"""Check Lentou's embedded map, all ladder approaches, surfaces, vacuums and basket.
Run from Paper26; this needs only the standard library and Java."""
from pathlib import Path
from collections import deque
import base64,gzip,json,re,subprocess,tempfile
src=Path("src/LentouRoom.java").read_text()
palette=json.loads("["+src.split("static final String[] PALETTE={",1)[1].split("};",1)[0]+"]")
packed="".join(re.findall(r'"([A-Za-z0-9+/=]+)"',src.split("static final String DATA=",1)[1].split(";",1)[0]))
raw=gzip.decompress(base64.b64decode(packed))
assert len(raw)==141*141*90 and max(raw)<len(palette)
assert sum(i!=0 for i in raw)>330000
def block(x,y,z):
    if not(-70<=x<=70 and -70<=z<=70 and -4<=y<86):return "minecraft:air"
    return palette[raw[((y+4)*141+z+70)*141+x+70]]
def air(x,y,z):return block(x,y,z)=="minecraft:air"
def solid(x,y,z):return not air(x,y,z) and not block(x,y,z).startswith(("minecraft:ladder","minecraft:light["))
def accessible(x,y,z):
    return solid(x,y-1,z) and all(not solid(x,y+i,z) for i in (0,1))
def flood(start,valid):
    seen={start};q=deque(seen)
    while q:
        x,z=q.popleft()
        for a,b in ((x+1,z),(x-1,z),(x,z+1),(x,z-1)):
            if (a,b) not in seen and -70<=a<=70 and -70<=b<=70 and valid(a,b):
                seen.add((a,b));q.append((a,b))
    return seen
# Player can reach every ladder base from the spawn, then step onto the
# original surface and reach both hiding positions without animal-specific skills.
floor=flood((4,33),lambda x,z:accessible(x,0,z))
routes=Path("src/CookieRoute.java").read_text().split("HIDING=",1)[1].split(";",1)[0]
spots=[tuple(map(int,m)) for m in re.findall(r"\{(-?\d+),(-?\d+),(-?\d+)\}",routes)]
assert len(spots)==8
for i,(lx,lz,sx,sz,tx,tz,y) in enumerate([
    (-39,-19,-39,-18,-38,-19,23),(23,-14,23,-13,24,-14,23),
    (-46,22,-45,22,-46,21,40),(23,26,23,27,24,26,23)]):
    assert (lx,lz) in floor
    for k in range(y+1):
        assert block(lx,k,lz).startswith("minecraft:ladder")
        assert block(sx,k,sz)=="minecraft:stripped_spruce_log[axis=y]"
    assert accessible(tx,y,tz)
    reach=flood((tx,tz),lambda x,z:accessible(x,y,z))
    for x,z,h in spots[i*2:i*2+2]:
        assert h==y and (x,z) in reach,(i,x,z,y)
def vacuum(x,z):
    return abs(x)<=49 and abs(z)<=49 and all(
        solid(x+u,-1,z+v) and air(x+u,0,z+v) and air(x+u,1,z+v)
        for u in range(-1,2) for v in range(-1,2))
ground=flood((4,33),vacuum)
assert len(ground)>4000
for point in ((2,-21),(15,2),(5,39),(-6,23)):
    assert point in ground
# Basket has a closed rim, a reachable 3-step approach, a clear landing and soft floor.
for dx,dz in ((4,0),(-4,0),(0,4),(0,-4)):
    for y in range(4):assert solid(4+dx,y,21+dz)
for dz,y in ((7,0),(6,1),(5,2),(4,3)):
    assert solid(4,y,21+dz) and not solid(4,y+1,21+dz)
assert all(air(4,y,21) for y in range(0,8))
assert block(4,-1,21).endswith("_wool")
# Compile and execute the actual production block decoder/pathfinder without Bukkit.
pure=src[src.index("final class LentouRoom"):src.index(" static BlockData[] blocks()")]+"\n}"
test="""import java.io.*;import java.util.*;import java.util.zip.*;
class RoomCheck {
 public static void main(String[] a){
    assert LentouRoom.VOLUME.length==141*141*90;
    assert LentouRoom.inBasket(4,0,21);
    assert !LentouRoom.inBasket(4,4,21);
    assert !LentouRoom.inBasket(8,0,21);
    for(int s=0;s<8;s++)assert LentouRoom.slot(LentouRoom.center(s))==s;
    for(int i=0;i<7;i++)assert LentouRoom.center(i)-LentouRoom.center(i+1)>2*LentouRoom.R;
    for(int z=-45;z<=45;z+=10)for(int x=-45;x<=45;x+=10){
      int goal=LentouRoom.nearest(x,z);int[] cost=LentouRoom.distances(goal);
      assert cost[goal]==0&&cost[LentouRoom.cell(4,33)]>=0;
    }
    for(int[] spot:new int[][]{{-38,-19,23},{-36,-20,23},{24,-14,23},{30,-14,23},{-46,21,40},{-45,18,40},{24,26,23},{29,29,23}}){
      var path=LentouRoom.cookiePath(spot,false,4,33);var last=path.get(path.size()-1);
      assert last[0]==spot[0]&&last[1]==spot[2]&&last[2]==spot[1];
      for(var pt:path)assert LentouRoom.open(pt[0],pt[1],pt[2]);
      var back=LentouRoom.cookiePath(spot,true,spot[0],spot[1]);last=back.get(back.size()-1);
      assert LentouRoom.inBasket(last[0],last[1],last[2]);
      for(var pt:back)assert LentouRoom.open(pt[0],pt[1],pt[2]);
    }
    System.out.println("Imported room, four climbable cookie surfaces, basket and vacuum paths verified");
 }
}
"""+pure
with tempfile.TemporaryDirectory() as folder:
    f=Path(folder)/"RoomCheck.java";f.write_text(test)
    subprocess.run(["java","-ea",str(f)],check=True)
