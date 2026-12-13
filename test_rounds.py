"""Exercise the production cookie, carrier and apartment visibility methods without a client."""
from pathlib import Path
import subprocess,tempfile
a=Path("src/Arcade.java").read_text()
h=Path("src/Hop.java").read_text()
v=Path("src/Village.java").read_text()
root=Path("src/RootWatch.java").read_text()
ad=Path("src/Adventure.java").read_text()
pl=Path("src/Plaza.java").read_text()
source="""
import java.util.*;
class Scenario {
    static class Player {}
    static class Run {boolean mirror,flat,clipped;UUID home;}
    final Map<Player,Run> users=new LinkedHashMap<>();
"""+h[h.index(" boolean renderAvatar("):h.index(" void visibility(")]+"""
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
"""+v[v.index(" static final int PERIOD"):v.index(" Location cabin(int i)")]+"""
"""+a[a.index("    static double lift"):a.index("    void soccer()")]+root[root.index(" static boolean wave"):root.index(" void tick()")]+"""
"""+ad[ad.index(" static int bell("):ad.index(" String verse(")]+pl[pl.index(" static int level("):pl.index(" void xp(")]+"""
"""+a[a.index("    static boolean won("):a.index("    String tally(")]+h[h.index(" static int growth("):h.index(" int nowSeconds(")]+"""
    static void physics(){
        assert !won(2,2)&&won(3,2)&&won(0,3)&&resumeAt(70)==170;
        assert growth(1000,0)==0&&growth(1299,1000)==0&&growth(1300,1000)==1&&growth(1600,1000)==2;
        System.out.println("First to three, 60+40 tick restart and garden milestones passed");
        for(int i=0;i<7;i++)for(int d=20000;d<20365;d++){
            Set<Integer> order=new HashSet<>();for(int j=0;j<4;j++)assert order.add(bell(d,i,j));
            assert bell(d,i,0)!=bell(d+1,i,0);
        }
        assert level(0)==1&&level(79)==1&&level(80)==2&&level(560)==8;
        System.out.println("365 daily routes per region and XP thresholds passed");
        assert lift(-45)>lift(0)&&lift(0)>lift(45);
        assert goalMouth(-30,101,0)&&goalMouth(30,103,2)&&!goalMouth(30,105,0)&&!goalMouth(30,102,5);
        double v=lift(-60);for(int i=0;i<10;i++){double next=bounce(v);assert next==0||next<v;v=next;}assert v==0;
        int waves=0,last=0;
        for(int age=0;age<=1520;age+=2)if(wave(age)){waves++;last=age;}
        assert waves==20&&last+2*Math.ceil(14/.16)<1520;
        assert batch(1)==1&&batch(4)==2&&batch(100)==5;
        System.out.println("Loft, bounce decay, crossbar, 20 defense waves and spawn caps passed");
    }
    static void wheel(){
        for(int i=0;i<8;i++){
            int window=0;
            for(int t=1;t<=PERIOD;t++){
                double a=angle(t,i),step=a-angle(t-1,i);
                assert step>0&&step*16.9<.1;
                if(Math.sin(a)<-.95)window++;
            }
            assert window>=110;
        }
        System.out.println("8 moving boarding windows and continuous wheel speed passed");
    }
    void test(){
        Player owner=new Player(),guest=new Player(),outside=new Player(),other=new Player();
        for(Player p:List.of(owner,guest,outside,other))users.put(p,new Run());
        Run host=users.get(owner),friend=users.get(guest),stranger=users.get(other);
        host.flat=friend.flat=stranger.flat=true;host.home=friend.home=UUID.randomUUID();stranger.home=UUID.randomUUID();
        assert canSee(owner,outside)&&!canSee(outside,owner);
        assert canSee(guest,owner)&&canSee(owner,guest);
        assert !canSee(other,owner)&&!canSee(owner,other);
        assert renderAvatar(owner,owner);host.clipped=true;assert !renderAvatar(owner,owner)&&renderAvatar(guest,owner)&&!renderAvatar(outside,owner);
        host.mirror=true;assert renderAvatar(owner,owner)&&!renderAvatar(guest,owner);
        Set<String> discovered=new HashSet<>();
        for(int wave=1;wave<=3;wave++){
            int[] p=route.next();assert discovered.add(Arrays.toString(p));
            assert Math.abs(p[0])<54&&Math.abs(p[1])<40;
            assert Math.hypot(p[0],p[1]+33)>24;
            ItemDisplay cookie=new ItemDisplay();cargo.put(owner,cookie);
            dropCookie(guest);assert food.isEmpty()&&cargo.size()==1;
            dropCookie(owner);dropCookie(owner);assert food.size()==1&&cargo.isEmpty()&&Arrays.equals(cookie.pos,p);
            cargo.put(guest,food.remove(0));assert cargo.remove(guest)==cookie&&food.isEmpty();
        }
        try{route.next();throw new AssertionError("fourth round");}catch(IllegalStateException ok){}
    }
    public static void main(String[] args){
        physics();wheel();for(int n=0;n<1000;n++)new Scenario().test();
        System.out.println("1,000 randomized routes, carrier resets, recovery and balcony visibility passed");
    }
}
"""+Path("src/CookieRoute.java").read_text().split("import java.util.*;")[1]
with tempfile.TemporaryDirectory() as folder:
    code=Path(folder)/'Scenario.java'
    code.write_text(source)
    subprocess.run(['java','-ea',str(code)],check=True)
