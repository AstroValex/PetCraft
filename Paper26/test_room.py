"""Exercise production room controls and rotation geometry without launching Minecraft."""
from pathlib import Path
import subprocess,tempfile
n=Path('src/Nest.java').read_text()
h=Path('src/Hop.java').read_text()
def part(a,b):return n[n.index(a):n.index(b,n.index(a))]
source = """
class RoomCheck {
""" + part(' static int steps(', ' void tools(') + part(' static boolean painting(', ' static boolean small(') + part(' static double halfWidth(', ' int covering(') + """
 static int oldSpan(int i,int turn,boolean x){
    boolean longAxis=x==((turn&1)==0);
    if(rug(i))return longAxis?2:i==86||i==61?0:1;
    return longAxis&&(i==84||i==7||i>=87&&i<=89)?1:0;
 }
 public static void main(String[] args){
   int turn=0;
   for(int k=0;k<8;k++){
      assert degrees(turn)==k*45;
      for(int side=0;side<4;side++)assert degrees(worldTurn(turn,side))==(k*45+side*90)%360;
      turn=nextTurn(turn);
   }
   assert turn==0;
   // Existing rooms: cardinal angles, legal grid positions and dimensions unchanged.
   for(int i=-1;i<128;i++)for(int t=0;t<4;t++){
      assert degrees(t)==90*t;
      int x=oldSpan(i,t,true),z=oldSpan(i,t,false);
      assert span(i,t,true)==x&&span(i,t,false)==z;
      for(int u=-8;u<=8;u++)for(int v=24;v<=40;v++){
         boolean old=Math.abs(u)+x<=7&&v-z>=25&&v+z<=39&&(rug(i)||Math.abs(u)>x||v-z>28);
         assert valid(i,t,u,v)==old: i+" "+t+" "+u+" "+v;
      }
   }
   int diag=nextTurn(0);
   assert Math.abs(reach(84,diag,true)-1.98/Math.sqrt(2))<.00001;
   assert valid(84,diag,0,33);
   assert !valid(84,diag,7,33);
   assert !valid(84,diag,0,25);
   assert contains(84,diag,.9,.9,0);
   assert !contains(84,diag,.9,-.9,0);
   assert !intersects(.49,.49,0,.49,.49,0,1,0);
   assert intersects(1.49,.49,diag,.49,.49,0,1,1);
   assert !intersects(1.49,.49,diag,.49,.49,0,2,-2);
   System.out.println("8 directions × 4 rooms, saved cardinal placements, diagonal bounds, collision and footprint checks passed");
 }
}
"""
with tempfile.TemporaryDirectory() as d:
    f=Path(d)/'RoomCheck.java';f.write_text(source)
    subprocess.run(['java','-ea',str(f)],check=True)
tools=part(' void tools(', ' void done(')
active=tools.split('if(r.edit>=0){',1)[1].split('return;',1)[0]
assert active.count('bag.setItem(')==2 and 'bag.setItem(0,h.item(p,BRUSH' in active and 'bag.setItem(1,h.item(p,SHEARS' in active
assert all(v not in tools for v in ('Previous design','Next design','Catalogue','Turn 90°','Finish editing'))
assert 'nest.rotate(p,r)' in h and 'Nest.degrees(Nest.worldTurn(turn,r.side))' in h and 'degrees(worldTurn(r.rotation,r.side))' in n
assert 'else nest.done(p,r)' in h and 'p.isSneaking())undo' not in n # undo has its own cooldown block
print('Two active tools, input routing, finish and consistent preview/render yaw passed')
