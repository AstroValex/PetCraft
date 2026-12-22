"""Exercise production room controls and rotation geometry without launching Minecraft."""
from pathlib import Path
import subprocess,tempfile
n=Path('src/Nest.java').read_text()
h=Path('src/Hop.java').read_text()
def part(a,b):return n[n.index(a):n.index(b,n.index(a))]
source = """
class RoomCheck {
""" + part(' static int steps(', ' void tools(') + part(' static boolean painting(', ' static boolean surface(') + part(' static boolean toy(', ' static boolean couch(') + part(' static double halfWidth(', ' int covering(') + part(' static boolean solidPiece(', ' boolean enters(') + part(' static final int DRAPE_BEAM=', ' void drapes(') + part(' static final int NORMAL=', ' boolean occupied(') +  """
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
         boolean old=Math.abs(u)+x<=7&&v-z>=25&&v+z<=39&&(rug(i)||Math.abs(u)>x||v-z>28)
            &&!(u-x<=-5&&v-z<=25)&&!(u-x<=-7&&v-z<=28&&v+z>=26);   // the attic stairs stay clear
         assert valid(i,t,u,v)==old: i+" "+t+" "+u+" "+v;
      }
   }
   assert solidPiece(84)&&solidPiece(40)&&solidPiece(88);
   assert !solidPiece(97)&&!solidPiece(132)&&!solidPiece(135);
   assert verticalContact(100,100,1.0)&&!verticalContact(101.1,100,1.0);
   assert span(130,0,false)==0&&span(128,0,false)==1;
   assert DRAPE_BEAM==34&&DRAPE_HEIGHT==71;
   assert drapeStyle(3)==3&&drapeStyle(6)==6&&drapeStyle(7)==0;
   assert drapeDrop(7)>drapeDrop(1)&&DRAPE_HEIGHT-drapeDrop(7)>66;
   assert bedSeat(6)&&bedSeat(20)&&bedSeat(27)&&!bedSeat(17);
   assert Math.abs(cushionHeight(17)-.58)<.001&&Math.abs(cushionHeight(9)-.31)<.001;
   for(int t=0;t<2000;t++)assert Math.abs(rockAngle(t))<=.151;
   int diag=nextTurn(0);
   assert Math.abs(reach(84,diag,true)-1.98/Math.sqrt(2))<.00001;
   assert valid(84,diag,0,33)&&valid(84,diag,0,30,1)&&!valid(84,diag,0,34,1)&&valid(40,0,-2,25,1)&&valid(40,0,0,28,1)&&!valid(40,0,6,28,1);
   assert level(UP+500)==1&&base(UP+500)==500&&level(4500)==0&&floorY(1)==172;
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


# Regression: furniture uses height-aware sliding rather than cancelling all movement;
# placement geometry is still checked above and real seat anchors remain supported.
w=Path('src/Wheel.java').read_text()
assert 'nest.blocked(' not in h and 'boolean blocked(' not in n and 'nest.slide(r,from,to)' in h
assert 'void mountSeat(' in h and 'nest.overlap(' in h and 'nest.remember(' in h
menu=part(' void menu(Player p)', ' void finish(Player p,boolean reset)')
assert 'h.wheel.open(' in menu and 'h.begin(' not in menu and 'h.open(p)' not in menu
assert 'room_icon_' in menu and 'WHEEL_PAGE=8' in n
assert 'menuPage(p,rootPage)' in menu and '()->choose(p,group,slot)' in menu
assert 'waitSneakRelease' in w and '!p.isSneaking())s.waitSneakRelease=false' in w
assert 'if(users.get(p).wheel!=null){wheel.click(p);return;}' in h
toy=part(' void playToy(', ' /** Home spot')
assert toy.count('playSound(')==1 and 'if(i==108)g.playSound' in toy
use=n[n.index(' boolean use(Player p,Player host'):];assert 'playSound(' not in use and 'playTune(' not in use
assert 'i==9||i==1' in use and 'if(i==40)' in use and 'life.menu(p)' not in use
assert 'piano(Player p' in n and 'void music()' in n
assert 'if(i==89){television(p,host,id);return true;}' in use
assert 'r.seatKind=Nest.NORMAL' in h and 'r.seatSource=-1' in h
assert 'seat.addPassenger(p)' in h and 'nest.roomMotion(r)' in h
assert 'r.drape.parts' in n and 'DRAPE_BEAM' in n and 'drape_preview_' in n
assert 'roofHeight(r.side,u,row)' in n and 'if(y<0)continue' in n and 'roofTimber(l.getBlock().getType())' in n
makeover=Path('src/Makeover.java').read_text()
life=Path('src/Life.java').read_text()
assert 'BOOK_X=-6, BOOK_Y=2, BOOK_Z=-8' in makeover and 'setSlotOccupied(4,true)' in makeover
assert 'b.getX()==Makeover.BOOK_X' in life and 'b.getType()==CHISELED_BOOKSHELF' in life
assert 'menu(p)' not in life[life.index(' boolean click(Player p,Block b)'):life.index(' void build()',life.index(' boolean click(Player p,Block b)'))]
assert 'prop(-10,0,0' not in makeover and 'prop(10,0,0' not in makeover
assert 'r.seatKind==PIANO&&elapsed>0' in n

assert 'wheel_focus' in w and 'wheel_slice_' not in w and 'Billboard.FIXED' in w
print('Silent passive decorations, musical interactions, wheel pagination, back routing, and height-aware solid furniture and walk-through decor passed')



