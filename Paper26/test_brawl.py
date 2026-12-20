"""Verify original arena blueprint and six spawns using the production Java geometry."""
from pathlib import Path
import re,subprocess,tempfile
src=Path("src/BrawlArena.java").read_text()
body=src[src.index("final class BrawlArena"):src.index(" static boolean generate(")]+"\n}"
names=sorted(set(re.findall(r"\b[A-Z][A-Z_]+\b",body))-{"BASE","STRIDE","CHESTS"})
test="""import java.util.*;
class ArenaCheck {
 public static void main(String[] args){
   assert BrawlArena.radius(0)==19;
   assert BrawlArena.radius(800)==16;
   assert BrawlArena.radius(2800)==5;
   for(int i=0;i<7;i++)assert BrawlArena.center(i)-BrawlArena.center(i+1)>48;
   for(int n=0;n<6;n++){
      double angle=n*Math.PI/3+.18;
      int x=(int)Math.floor(16*Math.cos(angle)+.5),z=(int)Math.floor(16*Math.sin(angle)+.5);
      assert BrawlArena.at(x,-1,z)!=Material.AIR;
      assert BrawlArena.at(x,0,z)==Material.AIR;
      assert BrawlArena.at(x,1,z)==Material.AIR;
   }
   assert BrawlArena.CHESTS.length==8;
   Set<String> seen=new HashSet<>();ArrayDeque<int[]> q=new ArrayDeque<>();
   q.add(new int[]{0,0});seen.add("0,0");
   while(!q.isEmpty()){
      int[] p=q.remove();
      for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
         int x=p[0]+d[0],z=p[1]+d[1];String k=x+","+z;
         if(BrawlArena.at(x,-1,z)!=Material.AIR&&BrawlArena.at(x,0,z)==Material.AIR&&seen.add(k))q.add(new int[]{x,z});
      }
   }
   for(int[] c:BrawlArena.CHESTS){
     assert BrawlArena.at(c[0],0,c[1])==Material.CHEST;
     assert seen.contains((c[0]+1)+","+c[1])||seen.contains((c[0]-1)+","+c[1]);
   }
   assert seen.size()>850;
   assert BrawlArena.at(0,12,0)==Material.TINTED_GLASS;
   System.out.println("Starfall: six safe spawns, eight reachable loot shrines, isolated arenas and storm verified");
 }
}
"""+ "enum Material {"+",".join(names)+"}\n"+re.sub(r"\b("+"|".join(names)+r")\b",r"Material.\1",body)
with tempfile.TemporaryDirectory() as td:
    f=Path(td)/"ArenaCheck.java";f.write_text(test);subprocess.run(["java","-ea",str(f)],check=True)
