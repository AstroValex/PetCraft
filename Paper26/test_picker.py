import tempfile,subprocess
from pathlib import Path
h=Path('src/Hop.java').read_text()
def part(a,b):return h[h.index(a):h.index(b,h.index(a))]
src="""
import java.util.*;
class Picker {
 static class Player {
    Player getUniqueId(){return this;}
    void sendTitle(String x,String y,int a,int b,int c){}
    void sendMessage(String s){}
    boolean isOnline(){return true;}
 }
 static class Material { static String valueOf(String x){return x;} }
 int t=1;
 static class Run { int pickerTicket,preview=-1,angle,spinStart=-1; String kind="RABBIT"; boolean mirror; }
 static class Bukkit {
    static List<Runnable> queue=new ArrayList<>();
    static Bukkit getScheduler(){return new Bukkit();}
    void runTaskLater(Picker p,Runnable a,int t){queue.add(a);}
 }
 Map<Player,Run> users=new HashMap<>();
 Map<Integer,Runnable> buttons=new HashMap<>();
 Map<String,Object> profile=new HashMap<>();
 String BOOK="",SPYGLASS="",ARROW="",LIME_DYE="",REDSTONE_TORCH="";
 Set<Player> dressed=new HashSet<>();
 void begin(Player p,String title){buttons.clear();}
 void button(Player p,int slot,String m,String title,Runnable action,String... lore){buttons.put(slot,action);}
 void thumbnail(Player p,int s,String k,int i){assert i<colorsFor(k).length;}
 int opened=0;
 void open(Player p){opened++;}
 void book(Player p){if(users.get(p).preview<0)choose(p);else colors(p);}
 String swatch(String s){return s;}
 boolean chosen(Player p){return profile.containsKey("species");}
 void pet(Player p,Run r){}
 void welcomePack(Player p){}
 void put(Player p,String k,Object v){profile.put(k,v);}
 Picker commons=this;
 int number(Player p){return 1;}
 Picker getConfig(){return this;}
 int getInt(String k){return 0;}
 int stat(Player p,String k){return 0;}
 void set(String k,int v){}
 void saveConfig(){}
 void lobby(Player p){}
 """+part(' static String[] colorsFor',' static Material swatch')+part(' static final String[] pets',' static final String[] styles')+part(' void schedulePicker',' void thumbnail')+part(' void choose(Player',' void shop(Player')+"""
 public static void main(String[] args){
   int total=0;
   for(int i=0;i<pets.length;i++)for(int j=0;j<colorsFor(pets[i]).length;j++)for(boolean pack:new boolean[]{false,true}){
     Picker x=new Picker();Player p=new Player();Run r=new Run();x.users.put(p,r);
     x.schedulePicker(p,r,160);
     if(pack){x.dressed.add(p);x.schedulePicker(p,r,10);}
     for(var task:Bukkit.queue)task.run();Bukkit.queue.clear();
     assert x.opened==1;
     x.buttons.get(10+i).run();assert !x.buttons.containsKey(24);
     x.buttons.get(10+j).run();assert !x.chosen(p);
     x.buttons.get(22).run();assert r.spinStart==x.t;x.book(p);
     x.buttons.get(18).run();x.buttons.get(10+i).run();x.buttons.get(10+j).run();
     x.buttons.get(24).run();
     assert pets[i].equals(x.profile.get("species"))&&Integer.valueOf(j).equals(x.profile.get("color"));
     total++;
   }
   System.out.println(total+" first-join paths passed");
 }
}
"""
with tempfile.TemporaryDirectory() as d:
    f=Path(d)/'Picker.java'
    f.write_text(src)
    subprocess.run(['java','-ea',str(f)],check=True)
