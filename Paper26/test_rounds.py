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
    static class CommandSender {
        String msg="";
        void sendMessage(String s){msg=s;}
        boolean isOp(){return false;}
    }
    static class Command {}
    static class Player extends CommandSender {
        UUID id=UUID.randomUUID();
        UUID getUniqueId(){return id;}
        String getName(){return "Tester";}
        void sendExperienceChange(float f,int l){}
    }
    static class Bukkit {static boolean online=true;static Player target;static boolean getOnlineMode(){return online;}static Player getPlayerExact(String n){return target!=null&&target.getName().equals(n)?target:null;}}
    static class Plaza {
        int selected=-1;
        void theme(int i){selected=i;}
"""+next(line for line in pl.splitlines() if "List<String> seasons=" in line)+"""
        static int level(int xp){return 1+xp/80;}
    }
    Plaza plaza=new Plaza();
    Scenario watch=this;
    int starts,menus;
    boolean start(){starts++;return true;}
    Map<String,Object> profile=new HashMap<>();
    void set(String key,String value){}
    String k(Player p){return "";}
    String getString(String key,String d){return (String)profile.getOrDefault(key,d);}
    Scenario arcade=this;
    void cancel(Player p){}
    void exit(Player p){}
    void lobby(Player p){users.get(p).mirror=false;}
    boolean getBoolean(String key,boolean d){return d;}
    Scenario getConfig(){return this;}
    void saveConfig(){}
    void applyPack(Player p,boolean b){}
    void welcomePack(Player p){}
    void survey(Player p,Run r,String[] a){}
    void restoreSpecies(Player p,Run r){r.kind="RABBIT";}
    void toggleView(Player p){}
    void builderMode(Player p){}
    boolean chosen(Player p){return profile.containsKey("species");}
    java.math.BigInteger worn(Player p){return java.math.BigInteger.ZERO;}
    void bar(Player p){}
    void pet(Player p,Run r){}
    int stat(Player p,String s){return 0;}
    void book(Player p){menus++;}
    int picker;
    void choose(Player p){assert !chosen(p);picker++;}
    int show;void put(Player p,String name,Object value){if(name.equals("showAnimal"))show=(Integer)value;if(value==null)profile.remove(name);else profile.put(name,value);}
"""+h[h.index(" static final UUID DESIGNER"):h.index(" void restoreSpecies(")]+next(line for line in h.splitlines() if " boolean designer(" in line)+h[h.index(" int colorIndex("):h.index(" void tick()",h.index(" public boolean onCommand("))]+"""
    void commands(){
        Player p=new Player();users.put(p,new Run());Bukkit.target=p;profile.put("species","RABBIT");profile.put("color",0);profile.put("acorns",73);profile.put("door",9);
        for(String cmd:new String[]{"defend","season blossom","other"})onCommand(p,null,"pet",cmd.split(" "));
        assert starts==0&&menus==0&&plaza.selected==-1;
        p.id=DESIGNER;Bukkit.online=false;
        onCommand(p,null,"pet",new String[]{"defend"});assert starts==0;
        Bukkit.online=true;
        onCommand(p,null,"pet",new String[]{"season","blossom"});
        onCommand(p,null,"pet",new String[]{"defend"});
        assert starts==1&&menus==0&&plaza.selected==0;
        for(String animal:pets){show=0;onCommand(p,null,"pet",new String[]{"dev",animal.toLowerCase(Locale.ROOT)});assert show==1&&users.get(p).kind.equals(animal);}
        onCommand(p,null,"pet",new String[]{"dev","frog","3"});assert users.get(p).testColor==2;
        onCommand(p,null,"pet",new String[]{"dev","off"});assert users.get(p).testColor==-1;
        onCommand(p,null,"pet",new String[]{"recolor","2"});assert profile.get("color").equals(1);
        Player outsider=new Player();onCommand(outsider,null,"pet",new String[]{"reset","Tester"});assert chosen(p);
        onCommand(p,null,"pet",new String[0]);assert menus==1;
        onCommand(p,null,"pet",new String[]{"reset"});assert !chosen(p)&&!profile.containsKey("color")&&picker==1;
        assert profile.get("acorns").equals(73)&&profile.get("door").equals(9)&&profile.get("petInitialized").equals(1);
        System.out.println("Verified designer, offline denial, season, defend, menu routing, temporary palettes and safe reset passed");
    }
    static class Run {String kind;int dev,testColor=-1,ride=-1,preview=-1,spinStart=-1,pickerTicket;java.math.BigInteger testWear;Object match;boolean mirror,flat,clipped;UUID home;}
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
"""+next(line for line in h.splitlines() if "[] styles=" in line)+next(line for line in h.splitlines() if "[] category=" in line)+h[h.index(" static java.math.BigInteger toggle("):h.index(" void colorSpark(")]+pl[pl.index(" static int dayReward"):pl.index(" void claim(")]+pl[pl.index(" static int unlock"):pl.index(" static String rarity")]+"""
"""+h[h.index(" static final String[] pets="):h.index(" static final String[] styles=")]+h[h.index(" static String[] colorsFor("):h.index(" static Material swatch(")]+h[h.index(" static int cooldown("):h.index(" boolean allies(")]+"""
"""+ad[ad.index(" static long award("):ad.index(" void talk(")]+"""
    static void physics(){
        long collection=(1L<<47)|16;
        for(int region=0;region<7;region++){
            collection=award(collection,region);assert (collection&(1L<<(13+region)))!=0;
            collection=award(collection,region);assert (collection&(1L<<(48+region)))!=0;
            assert award(collection,region)==collection;
        }
        assert Long.bitCount(collection)==16;
        for(String pet:pets){
            int ticks=cooldown(pet);assert ticks>0&&ticks<=40;assert meter(0,ticks)==20&&meter(ticks,ticks)==8;
            for(int i=1;i<=ticks;i++)assert meter(i,ticks)<20&&meter(i,ticks)>=8&&meter(i,ticks)<=meter(i-1,ticks);
        }
        new Scenario().commands();
        assert styles.length==111&&category.length==111&&dayReward(1,1)==0&&dayReward(1,2)==25;
        assert unlock(23)==1&&unlock(24)==2&&unlock(25)==5&&unlock(26)==10&&unlock(47)==18;
        for(int i=0;i<styles.length;i++)for(int j=0;j<styles.length;j++){
            var zero=java.math.BigInteger.ZERO;
            var mask=toggle(zero.setBit(i),j);
            assert mask.equals(i==j?zero:category[i]==category[j]?zero.setBit(j):zero.setBit(i).setBit(j));
        }
        System.out.println("All "+styles.length*styles.length+" outfit pairs, daily claim and rarity gates passed");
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
        for(int age=0;age<=1240;age+=2)if(wave(age)){waves++;last=age;}
        assert waves==25&&last+2*Math.ceil(14/.24)<1240;
        assert batch(1)==1&&batch(4)==2&&batch(100)==5;
        System.out.println("Loft, bounce decay, crossbar, 25 defense waves and spawn caps passed");
    }
    static void wheel(){
        for(int i=0;i<8;i++){
            int window=0;
            for(int t=1;t<=PERIOD;t++){
                double a=angle(t,i),step=a-angle(t-1,i);
                assert step>0&&step*25.9<.1;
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
        for(int wave=1;wave<=4;wave++){
            int[] p=route.next();assert discovered.add(Arrays.toString(p));
            assert Math.abs(p[0])<=70&&Math.abs(p[1])<=70&&p[2]>=20;
            assert Math.hypot(p[0]-4,p[1]-21)>17;
            ItemDisplay cookie=new ItemDisplay();cargo.put(owner,cookie);
            dropCookie(guest);assert food.isEmpty()&&cargo.size()==1;
            dropCookie(owner);dropCookie(owner);assert food.size()==1&&cargo.isEmpty()&&Arrays.equals(cookie.pos,Arrays.copyOf(p,2));
            cargo.put(guest,food.remove(0));assert cargo.remove(guest)==cookie&&food.isEmpty();
        }
        try{route.next();throw new AssertionError("fifth round");}catch(IllegalStateException ok){}
    }
    public static void main(String[] args){
        physics();wheel();for(int n=0;n<1000;n++)new Scenario().test();
        System.out.println("1,000 randomized routes, carrier resets, recovery and balcony visibility passed");
    }
}
"""+Path("src/CookieRoute.java").read_text().split("import java.util.*;")[1]
arena=Path("src/Arenas.java").read_text()
source+="class Arenas { "+arena[arena.index(" static final int[][][] hiding"):arena.index(" static final Arenas[] rooms")]+"""
static Arenas[] rooms={null,new Arenas()};
int perch(int[] spot){return 2;}
}
"""
with tempfile.TemporaryDirectory() as folder:
    code=Path(folder)/'Scenario.java'
    code.write_text(source)
    subprocess.run(['java','-ea',str(code)],check=True)

