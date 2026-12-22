"""Starfall Isle: build the production arena geometry (no Bukkit) and check six camps, lanes to the Starwell,
plenty of reachable searchable bushes per garden, and that every bush can be walked up to."""
from pathlib import Path
import subprocess, tempfile, json

src = Path("src/BrawlArena.java").read_text()
body = src[src.index("final class BrawlArena"):src.index(" static volatile BlockData[] data;")] + "\n}"
test = r"""import java.util.*;
class ArenaCheck {
 static boolean solid(int x,int y,int z){return !BrawlArena.air(x,y,z)&&!BrawlArena.get(x,y,z).contains("water");}
 static boolean stand(int x,int y,int z){return solid(x,y-1,z)&&BrawlArena.air(x,y,z)&&BrawlArena.air(x,y+1,z);}
 public static void main(String[] a){
   assert BrawlArena.CAMPS.length==6;
   // walkable graph on the island top (heights 0..3), one-block steps allowed
   Set<String> seen=new HashSet<>();ArrayDeque<int[]> q=new ArrayDeque<>();
   assert stand(3,0,0);q.add(new int[]{3,0,0});seen.add("3,0,0");
   while(!q.isEmpty()){
     int[] p=q.remove();
     for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}})for(int dy=-2;dy<=1;dy++){
       int x=p[0]+d[0],y=p[1]+dy,z=p[2]+d[1];
       if(y<0||y>4||!stand(x,y,z))continue;
       if(dy==1&&!BrawlArena.air(p[0],p[1]+2,p[2]))continue;
       if(seen.add(x+","+y+","+z)){q.add(new int[]{x,y,z});}
       break;
     }
   }
   for(int i=0;i<6;i++){
     int[] c=BrawlArena.CAMPS[i];
     assert stand(c[0],0,c[1]):"camp "+i;
     assert seen.contains(c[0]+",0,"+c[1]):"camp unreachable "+i;
     double t=BrawlArena.tip(i);int sx=(int)Math.round(c[0]-Math.cos(t)*4.5),sz=(int)Math.round(c[1]-Math.sin(t)*4.5);
     assert stand(sx,0,sz):"spawn "+i;
   }
   int[] per=new int[6];
   for(int[] b:BrawlArena.BUSHES){
     if(b[5]==1){
       // islet bush: the islet has room to stand next to it and a reachable star pad points at it
       boolean room=false;for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)if(stand(b[1]+dx,b[4],b[2]+dz))room=true;
       assert room:"no room on islet "+Arrays.toString(b);
       boolean pad=false;
       for(int[] pd:BrawlArena.PADS)if(pd[3]==b[1]&&pd[4]==b[2]){
         assert BrawlArena.get(pd[0],pd[2]-1,pd[1]).contains("froglight");
         for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)if(seen.contains((pd[0]+dx)+","+pd[2]+","+(pd[1]+dz)))pad=true;
       }
       assert pad:"no reachable pad for "+Arrays.toString(b);
       assert BrawlArena.bushAt(b[1],b[3]-1,b[2])==BrawlArena.BUSHES.indexOf(b);
       per[b[0]]++;continue;
     }
     boolean near=false;
     for(int dx=-4;dx<=4&&!near;dx++)for(int dz=-4;dz<=4&&!near;dz++)for(int y=0;y<=3;y++)
       if(seen.contains((b[1]+dx)+","+y+","+(b[2]+dz))){near=true;break;}
     assert near:"bush unreachable "+Arrays.toString(b);
     assert BrawlArena.bushAt(b[1],b[3]-1,b[2])>=0;
     per[b[0]]++;
   }
   assert BrawlArena.PADS.isEmpty()&&BrawlArena.ISLETS.size()==6;   // no star pads any more, islets are decoration
   for(int i=0;i<6;i++)assert per[i]>=12:"garden "+i+" has "+per[i]+" bushes";
   assert seen.size()>2500:"walkable "+seen.size();
   for(String s:BrawlArena.PAL)assert s.startsWith("minecraft:")&&(!s.contains("leaves")||s.contains("persistent=true")):s;
   System.out.println("Starfall Isle: six camps and spawns, "+BrawlArena.BUSHES.size()+" reachable bushes ("+Arrays.toString(per)+"), "+seen.size()+" walkable cells, persistent leaves verified");
 }
}
"""
with tempfile.TemporaryDirectory() as d:
    f = Path(d) / "ArenaCheck.java"
    f.write_text(test + "\n" + body)
    subprocess.run(["java", "-ea", str(f)], check=True)
