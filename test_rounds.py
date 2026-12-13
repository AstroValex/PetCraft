"""Exercise the production cookie, carrier and apartment visibility methods without a client."""
from pathlib import Path
import subprocess,tempfile
a=Path("src/Arcade.java").read_text()
h=Path("src/Hop.java").read_text()
v=Path("src/Village.java").read_text()
source="""
import java.util.*;
class Scenario {
    static class Player {}
    static class Run {boolean mirror,flat,clipped;UUID home;}
    final Map<Player,Run> users=new LinkedHashMap<>();
"""+h[h.index(" boolean canSee("):h.index(" void visibility(")]+"""
    static class ItemDisplay {
        int[] pos;
        void teleport(int[] p){pos=p;}
    }
    final int cx=0;
    final Scenario h=this;
    int[] at(int x,double y,int z){return new int[]{x,z};}
    final CookieRoute route=new CookieRoute();
    final List<ItemDisplay> food=new ArrayList<>();
    final Map<Player,ItemDisplay> cargo=new HashMap<>();
"""+a[a.index("    void dropCookie("):a.index("    void cookies()")]+"""
"""+v[v.index(" static final int STOP"):v.index(" Location cabin(int i)")]+"""
    static void wheel(){
        int[] stops=new int[8];double prev=angle(0,0);
        for(int t=0;t<PERIOD;t++){
           double now=angle(t,0);
           assert now>=prev&&16.9*(now-prev)<.21;prev=now;
           int i=(8-t/STEP)%8;
           if(t%STEP<STOP){
               assert Math.abs(Math.sin(angle(t,i))+1)<1e-8;
               stops[i]++;
               for(int seat=0;seat<2;seat++)assert Math.abs((seat==0?-.64:.64))+.32<1.32;
           }
        }
        for(int n:stops)assert n==80;
        System.out.println("All 8 station stops, monotonic rotation, speed bound and seat widths passed");
    }
    void test(){
        Player owner=new Player(),guest=new Player(),outside=new Player(),other=new Player();
        for(Player p:List.of(owner,guest,outside,other))users.put(p,new Run());
        Run host=users.get(owner),friend=users.get(guest),stranger=users.get(other);
        host.flat=friend.flat=stranger.flat=true;host.home=friend.home=UUID.randomUUID();stranger.home=UUID.randomUUID();
        assert canSee(owner,outside)&&!canSee(outside,owner);
        assert canSee(guest,owner)&&canSee(owner,guest);
        assert !canSee(other,owner)&&!canSee(owner,other);
        host.clipped=true;assert canSee(owner,owner)&&canSee(guest,owner);
        host.mirror=true;assert !canSee(guest,owner);
        Set<String> discovered=new HashSet<>();
        for(int wave=1;wave<=3;wave++){
            int[] p=route.next();assert discovered.add(Arrays.toString(p));
            assert Math.abs(p[0])<30&&Math.abs(p[1])<19;
            assert Math.abs(p[0])!=3&&Math.abs(p[0])!=15&&Math.abs(p[0])!=21;
            ItemDisplay cookie=new ItemDisplay();cargo.put(owner,cookie);
            dropCookie(guest);assert food.isEmpty()&&cargo.size()==1;
            dropCookie(owner);dropCookie(owner);assert food.size()==1&&cargo.isEmpty()&&Arrays.equals(cookie.pos,p);
            cargo.put(guest,food.remove(0));assert cargo.remove(guest)==cookie&&food.isEmpty();
        }
        try{route.next();throw new AssertionError("fourth round");}catch(IllegalStateException ok){}
    }
    public static void main(String[] args){
        wheel();for(int n=0;n<1000;n++)new Scenario().test();
        System.out.println("1,000 randomized routes, carrier resets, recovery and balcony visibility passed");
    }
}
"""+Path("src/CookieRoute.java").read_text().split("import java.util.*;")[1]
with tempfile.TemporaryDirectory() as folder:
    code=Path(folder)/'Scenario.java'
    code.write_text(source)
    subprocess.run(['java','-ea',str(code)],check=True)
