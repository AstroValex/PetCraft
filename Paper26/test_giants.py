"""Exercise actual statue geometry and map exclusions using the production pure planners."""
from pathlib import Path
import re, subprocess, tempfile
w=Path('src/Wilds.java').read_text()
wild=w[w.index(' static int rx('):w.index(' // A sparse overlay')]
wild='\n'.join(l for l in wild.splitlines() if not l.startswith(' static final Material[]'))
wild=wild[:wild.index(' static Material accentPlant')]+wild[wild.index(' static int hash'):]
wonder=Path('src/Wonders.java').read_text()
wonder=wonder[wonder.index(' static final int ISLET'):wonder.index(' static void build(')]
cave=Path('src/Caves.java').read_text()
cave=cave[cave.index(' record Room('):cave.index(' static boolean shell(')]
g=Path('src/Giants.java').read_text()
geometry=g[g.index('    static final String KEY='):g.index('    final Hop h;')]
mats=set(re.findall(r'\b[A-Z][A-Z_]{2,}\b',geometry))-{'KEY','BATCH','NAMES','SITES','FOLIAGE','SEA'}
# Enum constants as static aliases in the pure geometry harness.
materials=', '.join(sorted(mats))
aliases='\n'.join(' static final Material '+m+'=Material.'+m+';' for m in sorted(mats))
source="""import java.util.*;
class GiantTest {
 public static void main(String[] args){
    Set<Long> all=new HashSet<>();
    for(int id=0;id<Giants.NAMES.length;id++){
        var m=Giants.model(id);
        assert m.cells.size()>600&&m.cells.size()<12000;
        assert m.cells.keySet().stream().anyMatch(p->p.y()>=19)||id==2;
        if(id==0||id==2){
            for(int x=-2;x<=2;x++)for(int z=-4;z<=4;z++)for(int y=0;y<5;y++)
                assert !m.cells.containsKey(new Giants.Point(x,y,z)):"blocked passage";
        }
        // Full models must be one connected sculpture (multiple grounded
        // supports are valid, but no floating accidental pieces).
        Set<Giants.Point> reached=new HashSet<>();
        ArrayDeque<Giants.Point> queue=new ArrayDeque<>();
        for(var p:m.cells.keySet())if(p.y()==0){queue.add(p);reached.add(p);}
        while(!queue.isEmpty()){
            var p=queue.remove();
            for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)for(int dz=-1;dz<=1;dz++){
                if(dx==0&&dy==0&&dz==0)continue;
                var q=new Giants.Point(p.x()+dx,p.y()+dy,p.z()+dz);
                if(m.cells.containsKey(q)&&reached.add(q))queue.add(q);
            }
        }
        assert reached.size()==m.cells.size():Giants.NAMES[id]+" disconnected "+(m.cells.size()-reached.size());
        int count=0;
        for(int[] xy:Giants.SITES[id]){
            var s=Giants.plan(id,xy[0],xy[1],xy.length==3?xy[2]:Giants.facing(xy[0],xy[1]));
            if(s==null)continue;
            count++;
            assert s.voxels().size()<15000&&s.chunks().size()<=9;
            assert s.feet().size()>0;
            for(var v:s.voxels()){
                assert v.y()>Wilds.height(v.x(),v.z());
                assert v.y()<=225&&Giants.safeColumn(v.x(),v.z());
                assert s.chunks().contains(Giants.key(v.x()>>4,v.z()>>4));
            }
            System.out.println(Giants.NAMES[id]+": "+s.x()+", "+s.z()+" | "+s.voxels().size()+" blocks | "+s.chunks().size()+" chunks");
        }
        assert count>=2:Giants.NAMES[id]+" needs fallback clearings ("+count+")";
        System.out.println(Giants.NAMES[id]+" passes with "+count+" terrain-safe candidate clearings");
    }
 }
}
enum Material {"""+materials+"""}
class Giants {
"""+aliases+geometry+"""}
class Wilds {"""+wild+"""}
class Wonders {"""+wonder+"""}
class Caves {"""+cave+"}\n"
with tempfile.TemporaryDirectory() as td:
    p=Path(td)/'GiantTest.java';p.write_text(source)
    subprocess.run(['java','-ea',str(p)],check=True)
assert 'getChunkAtAsync(cx,cz,true)' in g and 'BATCH=192' in g
assert 'type.isAir()' in g and 'if(!clear(v))' in g and 'if(occupied())' in g
assert '!leaves.isPersistent()' in g and '++leafTrim>12' in g and 'site.passage' in g
assert '.setType(v.m,false)' in g and '.setType(AIR' not in g
assert 'new Giants(this).start();' in Path('src/Hop.java').read_text()
print('Scenic models, terrain boundaries, safe openings and additive installer verified')
