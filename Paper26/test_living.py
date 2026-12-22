"""Cookie Chaos: Giant Living Room. Uses the production LivingRoom navigation code (without Bukkit) to check
that every cookie spot is reachable by an animal from the spawn (walk, hop, drop, ladders), that vacuums can
reach every spot by climbing, that spots sit away from edges, and that the basket has its ladder."""
from pathlib import Path
import re, subprocess, tempfile

src = Path("src/LivingRoom.java").read_text()
data = Path("src/LivingRoomData.java").read_text()
pure = src[src.index("final class LivingRoom"):src.index(" // ---------------------------------------------------------------- world generation")] + "\n}"
pure = pure.replace("static BlockData[] blocks()", "")
test = r"""import java.util.*;
import java.io.*;
import java.util.zip.GZIPInputStream;
class LivingCheck {
 public static void main(String[] a){
   int[] spawn={LivingRoomData.SPAWN_X,0,LivingRoomData.SPAWN_Z};
   assert LivingRoom.stand(spawn[0],0,spawn[2]);
   int animal=0,vac=0;
   for(int[] s:LivingRoomData.SPOTS){
     assert LivingRoom.stand(s[0],s[1],s[2]);
     for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)assert LivingRoom.stand(s[0]+dx,s[1],s[2]+dz):"edge "+Arrays.toString(s);
     List<int[]> p=LivingRoom.route(spawn,s,false,null,40000);
     assert !p.isEmpty();int[] end=p.get(p.size()-1);
     assert end[0]==s[0]&&end[1]==s[1]&&end[2]==s[2]:"animal cannot reach "+Arrays.toString(s);
     animal++;
     int[] from={-30,0,-30};
     List<int[]> v=LivingRoom.route(from,s,true,null,40000);
     int[] e=v.get(v.size()-1);
     assert e[0]==s[0]&&e[1]==s[1]&&e[2]==s[2]:"vacuum cannot reach "+Arrays.toString(s);
     vac++;
   }
   int high=0;for(int[] s:LivingRoomData.SPOTS)if(s[1]>0)high++;
   assert high>=40:"too few furniture spots "+high;
   // basket: closed rim, soft floor, inside ladder, steps outside
   int bx=LivingRoomData.BASKET_X,bz=LivingRoomData.BASKET_Z;
   for(int[] d:new int[][]{{3,0},{-3,0},{0,3},{0,-3}})for(int y=0;y<3;y++)assert LivingRoom.solid(bx+d[0],y,bz+d[1]);
   assert LivingRoom.ladder(bx+2,0,bz)&&LivingRoom.ladder(bx+2,2,bz);
   assert LivingRoom.inBasket(bx+.5,0,bz+.5)&&!LivingRoom.inBasket(bx+4,0,bz);
   List<int[]> in=LivingRoom.route(spawn,new int[]{bx,0,bz},false,null,40000);
   int[] e=in.get(in.size()-1);assert e[0]==bx&&e[2]==bz:"basket unreachable";
   assert LivingRoomData.LADDERS.length>=6;
   System.out.println("Living room: "+animal+" cookie spots reachable by animals and vacuums ("+high+" on furniture), basket and "+LivingRoomData.LADDERS.length+" ladders verified");
 }
}
"""
with tempfile.TemporaryDirectory() as d:
    f = Path(d) / "LivingCheck.java"
    f.write_text("import java.util.*;\nimport java.io.*;\nimport java.util.zip.GZIPInputStream;\n" + test.split("\n", 3)[3] + "\n" + pure + "\n" + data.split("package hop;", 1)[1])
    subprocess.run(["java", "-ea", str(f)], check=True)
