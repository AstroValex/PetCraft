"""Check directional ability curves, live island plans, migration geometry and the refreshed pack."""
from pathlib import Path
import re, subprocess, tempfile, zipfile, json, io
h=Path('src/Hop.java').read_text()
w=Path('src/Wilds.java').read_text()
o=Path('src/Wonders.java').read_text()
wild=w[w.index(' static int rx('):w.index(' // A sparse overlay')]
wild='\n'.join(l for l in wild.splitlines() if not l.startswith(' static final Material[]'))
wild=wild[:wild.index(' static Material accentPlant')]+wild[wild.index(' static int hash'):]
plan=o[o.index(' static final int ISLET'):o.index(' static void build(')]
palette=o[o.index(' static final Material[] TOP'):o.index(' static final BlockData CHEST_S')]
helpers=o[o.index(' static final Map<Integer,Integer> TOPS'):o.index(' static void islet(Wilds.Paint')]
helpers='\n'.join(l for l in helpers.splitlines() if 'static Location target(' not in l)
mats=sorted(set(re.findall(r'\b[A-Z][A-Z_]{2,}\b',palette+helpers))-{'TOP','GLOW','TOPS','PADS'})
aliases='\n'.join(' static final Material '+m+'=Material.'+m+';' for m in mats)
ability=h[h.index(' static double abilityLift('):h.index(' boolean blinkClear(')]
source="""import java.util.*;
class AirCheck {
"""+ability+"""
 public static void main(String[] args){
   String[] pets={"RABBIT","CAT","FROG","PIG","WOLF","CHICKEN"};
   for(String p:pets){
     double up=abilityLift(p,1,false),v=up,y=0,peak=0;
     for(int n=0;n<60;n++){y+=v;peak=Math.max(peak,y);v=(v-.08)*.98;}
     assert peak>=5 : p+" peak "+peak;
     assert abilityLift(p,-1,false)<-.9;
     assert abilityLift(p,0,false)>0;
     assert abilityLift(p,1,true)<=.78;
     assert abilitySpeed(p)>.5;
   }
   assert blinkBounds(-1,1,108,1);
   assert blinkBounds(1,0,150,0)&&!blinkBounds(1,0,168,0);
   assert !blinkBounds(3,0,113,0)&&!blinkBounds(3,47,103,0)&&blinkBounds(3,30,103,0);
   assert blinkBounds(3,0,104,0)&&!blinkBounds(2,40,102,0);
   int count=0;
   for(var i:Wonders.all())if(i.kind()==Wonders.ISLET){
     count++;int x=i.x()+6,z=i.z(),top=Wonders.isletTop(i);
     for(int u=-6;u<=6;u++)for(int v=-6;v<=6;v++)assert top-5>Wilds.height(x+u,z+v)+4:"islet touches land "+i;
     assert Wonders.chestY(i)>=Wilds.height(x,z)+12;
     assert Wonders.isletColumn(i,x,z,2).get(top+1)==Material.CHEST;
     int access=0;
     for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
       var c=Wonders.isletColumn(i,x+d[0],z+d[1],2);
       if(c.get(top)==Wonders.TOP[i.biome()]&&c.get(top+1)==Material.AIR)access++;
     }
     assert access>0:"blocked chest "+i;
     // Stepping pads climb from just above the ground to just under the deck, at most two blocks per hop
     var pads=Wonders.pads(i);int prev=Integer.MIN_VALUE;
     for(int[] pd:pads){
       int g=0;for(int[] d:new int[][]{{0,0},{1,0},{-1,0},{0,1},{0,-1}})g=Math.max(g,Wilds.height(pd[0]+d[0],pd[2]+d[1]));
       assert pd[1]>g:"buried pad "+i;
       if(prev!=Integer.MIN_VALUE)assert pd[1]-prev<=2||pd[1]-g<=2:"pad jump too high "+i;
       if(prev==Integer.MIN_VALUE)assert pd[1]-g<=3:"first pad too high "+i;
       assert Wonders.isletColumn(i,pd[0],pd[2],2).get(pd[1])==Wonders.TOP[i.biome()];
       prev=pd[1];
     }
     assert prev==top-2:"pads stop short "+i;
     int sx=i.x()-8;
     assert Wonders.isletColumn(i,sx,i.z(),0).get(i.y()+1)==Material.MOSS_BLOCK;
     assert Wonders.isletColumn(i,x,z,1).get(Wonders.lowTop(i)+1)==Material.CHEST;
   }
   assert count>0;
   System.out.println("Six directional thrust curves, fox bounds and "+count+" high sky islets with stepping pads verified");
 }
}
enum Material {"""+','.join(mats)+"""}
class Wilds {"""+wild+"""}
class Wonders {"""+aliases+palette+plan+helpers+"""}
"""
with tempfile.TemporaryDirectory() as td:
    f=Path(td)/'AirCheck.java';f.write_text(source);subprocess.run(['java','-ea',str(f)],check=True)
power=h[h.index(' void power('):h.index(' void sprint(')]
assert 'isOnGround()' not in power and 'setPitch(0)' not in power
assert 'blinkClear(p,offset)' in power and 'if(m==BARRIER||m==BEDROCK)break;' in power
assert 'high_islets_v3' in o and 'polishIslets(ch)' in o and 'next.containsKey(y)' in o and 'no_lotus_v1' in o
assert 'if(b.isEmpty())b.setType(z==w.z?MOSS_BLOCK:ROOTED_DIRT,false)' not in o
pack=Path('Grove-26-402.zip')
if pack.exists():
    from PIL import Image
    with zipfile.ZipFile(pack) as z:
        for k in range(4):
            model=json.loads(z.read(f'assets/petcraft/models/item/lumi{k}.json'))
            assert model['parent']=='minecraft:item/generated'
            im=Image.open(io.BytesIO(z.read(f'assets/petcraft/textures/item/lumi{k}_round.png')))
            assert im.size==(64,64) and im.getbbox()[3]<=53
            assert all(im.getpixel((x,y))[3]==0 for x in range(64) for y in range(53,64))
        for i in (136,137):
            model=json.loads(z.read(f'assets/petcraft/models/item/furn_{i}.json'))
            assert len(model['elements'])>100 and sum(e.get('light_emission')==15 for e in model['elements'])==3
            off=json.loads(z.read(f'assets/petcraft/models/item/furn_{i}_off.json'))
            assert len(off['elements'])==len(model['elements'])-3
            assert max(e['to'][1] for e in off['elements'])<8
    print("Rounded Lumi sprites and recessed, switchable fire bowls verified")
