package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static org.bukkit.Material.*;

/** Sunny Fun Park: a big bright playground floating in the sky, always in daylight.
 *  Red Light Green Light (cross the line to start, freeze on red, your time is saved), the Glide Jump
 *  (sprint off the launch deck, glide, all-time distance board with your own line highlighted), two seesaws
 *  for friends, a two-lane bowling alley (5 frames, real scoring) and a giant pinball table with flippers
 *  you work with left and right click. */
final class FunPark {
 static final int PX=-8600,PZ=0,VERSION=3;
 static final int X0=-62,X1=62,Z0=-44,Z1=92;
 final Hop h;
 FunPark(Hop h){this.h=h;}
 Location at(double x,double y,double z){return new Location(h.w,PX+x+.5,100+y,PZ+z+.5);}
 Location raw(double x,double y,double z){return new Location(h.w,PX+x,100+y,PZ+z);}
 void b(int x,int y,int z,Material m){h.w.getBlockAt(PX+x,100+y,PZ+z).setType(m,false);}
 void b(int x,int y,int z,String data){h.w.getBlockAt(PX+x,100+y,PZ+z).setBlockData(Bukkit.createBlockData(data),false);}
 double lx(Location l){return l.getX()-PX;}
 double lz(Location l){return l.getZ()-PZ;}
 boolean inside(Location l){return l.getWorld()==h.w&&lx(l)>X0-2&&lx(l)<X1+2&&lz(l)>Z0-2&&lz(l)<Z1+2;}
 Location spawn(){Location l=at(0,0,-38);l.setYaw(0);return l;}
 void go(Player p){h.lobby(p);h.travel(p,spawn());p.sendTitle("§e§lSunny Fun Park","§fRed light green light • glide jump • bowling • pinball • seesaws",5,70,10);}

 final List<Entity> parts=new ArrayList<>();
 final Set<UUID> sunny=new HashSet<>();

 // ================================================================== build
 void build(){
    for(int cx=(PX+X0)>>4;cx<=(PX+X1)>>4;cx++)for(int cz=(PZ+Z0)>>4;cz<=(PZ+Z1)>>4;cz++)h.w.addPluginChunkTicket(cx,cz,h);
    if(h.getConfig().getInt("funpark.version")!=VERSION){blocks();h.getConfig().set("funpark.version",VERSION);h.saveConfig();}
    decor();
 }
 void blocks(){
    for(int x=X0;x<=X1;x++)for(int z=Z0;z<=Z1;z++){
        for(int y=0;y<=12;y++)b(x,y,z,AIR);
        b(x,-2,z,WHITE_CONCRETE);
        boolean spine=Math.abs(x)<=2,cross=z>=-16&&z<=-12||z>=24&&z<=26;
        boolean edge=Math.abs(x)==3&&!cross||(z==-17||z==-11||z==23||z==27)&&Math.abs(x)>3;
        b(x,-1,z,spine||cross?(Math.floorMod(x+z,4)==0?PINK_CONCRETE:SMOOTH_QUARTZ):edge?LIGHT_BLUE_CONCRETE:Wilds.hash(x,z)%9==0?MOSS_BLOCK:GRASS_BLOCK);
        if(x==X0||x==X1||z==Z0||z==Z1){b(x,0,z,WHITE_STAINED_GLASS);b(x,1,z,WHITE_STAINED_GLASS);}
        if(Math.floorMod(x,7)==0&&Math.floorMod(z,7)==0)b(x,7,z,LIGHT);
    }
    // lamp posts around the rim
    for(int x=X0+1;x<X1;x+=12)for(int z:new int[]{Z0+1,Z1-1})post(x,z);
    for(int z=Z0+1;z<Z1;z+=12)for(int x:new int[]{X0+1,X1-1})post(x,z);
    // arrival plaza: a flower ring around a fountain of light
    for(int x=-6;x<=6;x++)for(int z=-36;z<=-24;z++){double d=Math.hypot(x,z+30);
        if(d<6.5)b(x,-1,z,d<2?SEA_LANTERN:d<3.2?LIGHT_BLUE_CONCRETE:d<5?WHITE_CONCRETE:YELLOW_CONCRETE);
        if(d>=5.5&&d<6.5&&Math.floorMod(x+z,2)==0)b(x,0,z,new Material[]{PINK_TULIP,ALLIUM,CORNFLOWER,DANDELION}[Math.floorMod(x*3+z,4)]);}
    for(int x=-6;x<=6;x++)for(int z=-36;z<=-24;z++){double d=Math.hypot(x,z+30);if(d>=5.5&&d<6.5)b(x,-1,z,GRASS_BLOCK);}
    rlglBlocks();jumpBlocks();bowlBlocks();pinBlocks();seesawBlocks();garden();
 }
 /** Cherry trees, flower beds, a rainbow gate and the Ferris wheel frame. */
 void garden(){
    for(int x=X0+1;x<X1;x++)for(int z=Z0+1;z<Z1;z++)
        if(h.w.getBlockAt(PX+x,99,PZ+z).getType()==GRASS_BLOCK&&h.w.getBlockAt(PX+x,100,PZ+z).isEmpty()&&Wilds.hash(x*3,z)%11==0)
            b(x,0,z,Wilds.hash(z,x)%4==0?new Material[]{PINK_TULIP,ALLIUM,CORNFLOWER,DANDELION,OXEYE_DAISY}[Wilds.hash(x,z*7)%5]:SHORT_GRASS);
    int[][] trees={{-24,-32},{24,-32},{-30,6},{30,6},{-30,-6},{30,-6},{57,-34},{57,-6},{57,22},{57,50},{57,78},{-8,40},{6,40},{-8,58},{6,58},{-36,16},{-36,72},{-36,88}};
    for(int[] t:trees){int x=PX+t[0],z=PZ+t[1];
        for(int k=-1;k<=1;k++)for(int j=-1;j<=1;j++)for(int y=0;y<=12;y++)h.w.getBlockAt(x+k,100+y,z+j).setType(AIR,false);
        h.tree(x,z);}
    // flower beds along the spine
    for(int z=-20;z<=88;z+=9)for(int side:new int[]{-5,5}){
        if(z>=23&&z<=27||z>=-17&&z<=-11)continue;
        for(int k=-1;k<=1;k++){int x=side+k;b(x,-1,z,GRASS_BLOCK);b(x,0,z,new Material[]{PEONY,ROSE_BUSH,LILAC,SUNFLOWER}[Math.floorMod(z/9+k,4)]);
            b(x,1,z,"minecraft:"+new String[]{"peony","rose_bush","lilac","sunflower"}[Math.floorMod(z/9+k,4)]+"[half=upper]");}
    }
    // rainbow gate over the spine just past the plaza
    Material[] bands={RED_STAINED_GLASS,ORANGE_STAINED_GLASS,YELLOW_STAINED_GLASS,LIME_STAINED_GLASS,LIGHT_BLUE_STAINED_GLASS,BLUE_STAINED_GLASS,PURPLE_STAINED_GLASS};
    for(int band=0;band<7;band++){double r=9-band*.6;
        for(int k=0;k<=60;k++){double a=Math.PI*k/60;int x=(int)Math.round(Math.cos(a)*r),y=(int)Math.round(Math.sin(a)*r);
            b(x,y,-20,bands[band]);}}
    // Ferris wheel frame (the wheel itself turns as displays)
    for(int y=0;y<=11;y++){int off=(11-y)/3;b(-2-off-4,y,FERRIS_Z,QUARTZ_PILLAR);b(-2+off+4,y,FERRIS_Z,QUARTZ_PILLAR);}
    for(int x=-8;x<=4;x++)for(int z=FERRIS_Z-3;z<=FERRIS_Z+3;z++)b(x,-1,z,Math.floorMod(x+z,2)==0?YELLOW_CONCRETE:WHITE_CONCRETE);
    b(-2,11,FERRIS_Z,GOLD_BLOCK);
 }
 static final int FERRIS_Z=80;
 final List<ItemDisplay> wheel=new ArrayList<>();
 void ferrisDecor(){
    wheel.clear();
    Material[] cabins={RED_CONCRETE,YELLOW_CONCRETE,LIME_CONCRETE,LIGHT_BLUE_CONCRETE,MAGENTA_CONCRETE,ORANGE_CONCRETE,PINK_CONCRETE,PURPLE_CONCRETE};
    for(int k=0;k<32;k++){final Material m=k<8?cabins[k]:k%3==0?SEA_LANTERN:k%3==1?PEARLESCENT_FROGLIGHT:OCHRE_FROGLIGHT;final boolean cab=k<8;
        ItemDisplay d=h.w.spawn(at(-2,11,FERRIS_Z),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(new ItemStack(m));e.setBrightness(new Display.Brightness(15,15));e.setTeleportDuration(5);});
        var tr=d.getTransformation();tr.getScale().set(cab?1.6f:.55f);d.setTransformation(tr);wheel.add(d);parts.add(d);}
    ferrisTick(true);
 }
 void ferrisTick(boolean now){
    if(!now&&h.t%5!=0)return;
    double base=h.t*.006;
    for(int k=0;k<wheel.size();k++){
        double a,r;
        if(k<8){a=base+k*Math.PI/4;r=9;}else{int j=k-8;a=base+j*Math.PI/12;r=j%2==0?9.6:5;}
        Location l=at(-2+Math.cos(a)*r,11.5+Math.sin(a)*r,FERRIS_Z-1.2);
        wheel.get(k).teleport(l);
    }
 }
 void post(int x,int z){for(int y=0;y<=2;y++)b(x,y,z,QUARTZ_PILLAR);b(x,3,z,PEARLESCENT_FROGLIGHT);}

 // ---------------------------------------------------------------- decor (entities)
 final List<ItemDisplay> balloons=new ArrayList<>();
 void decor(){
    for(Entity e:parts)e.remove();parts.clear();balloons.clear();
    label(0,4.2,-30,"§e§l☀ Sunny Fun Park ☀\n§fWalk up to any game to play",1.6f);
    label(-47,3.2,-18,"§a§l🟢 Red Light Green Light 🔴\n§fCross the line to start • freeze on red!",1.1f);
    label(42,3.2,-18,"§6§l✈ Glide Jump\n§fSprint up the ramp and off the deck • glide far!",1.1f);
    label(20,4.2,27,"§d§l🎳 Starlight Bowling\n§fStand on a lane • right-click to roll",1.1f);
    label(-22,5.2,22,"§b§l⚡ Mega Pinball\n§fStand on the deck • right-click to launch\n§fLeft-click / right-click = flippers",1.1f);
    label(0,3.2,-6,"§c§l⚖ Seesaws\n§fRight-click a seat • ride with a friend",1.0f);
    for(int d=10;d<=60;d+=10)label(52,1.4,23+d,"§f§l"+d+" m",1.4f);
    Random rnd=new Random(7);
    Material[] colors={RED_WOOL,YELLOW_WOOL,LIME_WOOL,LIGHT_BLUE_WOOL,MAGENTA_WOOL,ORANGE_WOOL,PINK_WOOL,PURPLE_WOOL};
    for(int k=0;k<22;k++){
        double x=rnd.nextInt(X1-X0-10)+X0+5,z=rnd.nextInt(Z1-Z0-10)+Z0+5;final Material m=colors[k%colors.length];
        ItemDisplay d=h.w.spawn(at(x,9+rnd.nextInt(8),z),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(new ItemStack(m));e.setBrightness(new Display.Brightness(15,15));e.setTeleportDuration(10);});
        var tr=d.getTransformation();tr.getScale().set(1.6f,2f,1.6f);d.setTransformation(tr);balloons.add(d);parts.add(d);
    }
    rlglDecor();bowlDecor();pinDecor();seesawDecor();ferrisDecor();
 }
 TextDisplay label(double x,double y,double z,String text,float scale){
    TextDisplay t=h.w.spawn(at(x,y,z),TextDisplay.class,e->{e.setPersistent(false);e.setBillboard(Display.Billboard.CENTER);e.setBrightness(new Display.Brightness(15,15));
        e.setBackgroundColor(Color.fromARGB(200,30,20,50));e.setShadowed(true);e.setAlignment(TextDisplay.TextAlignment.CENTER);});
    t.setText(text);var tr=t.getTransformation();tr.getScale().set(scale);t.setTransformation(tr);parts.add(t);return t;
 }
 BlockDisplay block(Location l,Material m){
    BlockDisplay d=h.w.spawn(l,BlockDisplay.class,e->{e.setPersistent(false);e.setBlock(m.createBlockData());e.setBrightness(new Display.Brightness(15,15));e.setTeleportDuration(1);});
    parts.add(d);return d;
 }
 static void transform(Display d,Vector3f translation,Quaternionf rotation,Vector3f scale,int lerp){
    d.setInterpolationDelay(0);d.setInterpolationDuration(lerp);
    d.setTransformation(new Transformation(translation,rotation,scale,new Quaternionf()));
 }

 // ================================================================== personal leaderboards
 static final String[] BOARDS={"jump","rlgl"};
 final Map<UUID,TextDisplay[]> boards=new HashMap<>();
 void record(Player p,String board,int value,boolean lowerIsBetter){
    String key="funpark."+board+"."+p.getUniqueId();
    int old=h.getConfig().getInt(key,-1);
    h.getConfig().set("funpark.names."+p.getUniqueId(),p.getName());
    boolean best=old<0||(lowerIsBetter?value<old:value>old);
    if(best)h.getConfig().set(key,value);
    h.saveConfig();
    if(best&&old>=0)p.sendMessage("§6✦ New personal best!");
    for(Player o:h.users.keySet())if(boards.containsKey(o.getUniqueId()))refresh(o);
 }
 String fmt(String board,int v){return board.equals("jump")?String.format("%.1f m",v/10.0):String.format("%d:%04.1f",v/1200,(v%1200)/20.0);}
 String boardText(Player viewer,String board){
    boolean low=board.equals("rlgl");
    var sec=h.getConfig().getConfigurationSection("funpark."+board);
    List<Map.Entry<String,Integer>> rows=new ArrayList<>();
    if(sec!=null)for(String k:sec.getKeys(false))rows.add(Map.entry(k,sec.getInt(k)));
    rows.sort((a,b)->low?Integer.compare(a.getValue(),b.getValue()):Integer.compare(b.getValue(),a.getValue()));
    StringBuilder s=new StringBuilder(board.equals("jump")?"§6§l🏆 Glide Jump • all-time\n":"§a§l🏆 Red Light Green Light • fastest\n");
    String me=viewer.getUniqueId().toString();int mine=-1;
    for(int i=0;i<rows.size();i++)if(rows.get(i).getKey().equals(me))mine=i;
    for(int i=0;i<Math.min(8,rows.size());i++){
        var r=rows.get(i);String name=h.getConfig().getString("funpark.names."+r.getKey(),"?");
        boolean you=r.getKey().equals(me);
        s.append(you?"§a§l":"§f").append(i==0?"🥇 ":i==1?"🥈 ":i==2?"🥉 ":"  "+(i+1)+". ").append(name).append(" §7— ").append(you?"§a§l":"§e").append(fmt(board,r.getValue())).append("\n");
    }
    if(rows.isEmpty())s.append("§7Nobody yet • be the first!\n");
    if(mine>=8)s.append("§a§l  ").append(mine+1).append(". You — ").append(fmt(board,rows.get(mine).getValue())).append("\n");
    s.append(mine>=0?"§a§lYour best: "+fmt(board,rows.get(mine).getValue()):"§7Your best: —");
    return s.toString();
 }
 void showBoards(Player p){
    TextDisplay[] mine=boards.get(p.getUniqueId());
    if(mine!=null&&mine[0].isValid())return;
    mine=new TextDisplay[2];
    double[][] spots={{42,4.6,-21},{-47,4.6,-21}};
    for(int i=0;i<2;i++){
        double[] s=spots[i];
        TextDisplay t=h.w.spawn(at(s[0],s[1]+1.4,s[2]),TextDisplay.class,e->{e.setPersistent(false);e.setVisibleByDefault(false);e.setBillboard(Display.Billboard.CENTER);
            e.setBrightness(new Display.Brightness(15,15));e.setBackgroundColor(Color.fromARGB(215,14,16,30));e.setShadowed(true);e.setLineWidth(220);});
        var tr=t.getTransformation();tr.getScale().set(1.15f);t.setTransformation(tr);
        p.showEntity(h,t);mine[i]=t;
    }
    boards.put(p.getUniqueId(),mine);refresh(p);
 }
 void refresh(Player p){
    TextDisplay[] mine=boards.get(p.getUniqueId());if(mine==null)return;
    for(int i=0;i<2;i++)if(mine[i].isValid())mine[i].setText(boardText(p,BOARDS[i]));
 }
 void hideBoards(UUID id){TextDisplay[] mine=boards.remove(id);if(mine!=null)for(TextDisplay t:mine)t.remove();}

 // ================================================================== Red Light Green Light
 static final int RX0=-58,RX1=-36,START=-14,FINISH=84;
 int light,lightUntil;Mannequin doll;
 final Map<UUID,double[]> runners=new HashMap<>();     // start tick, ref x, ref z, caught count
 final Map<UUID,Double> lastZ=new HashMap<>();
 void rlglBlocks(){
    for(int x=RX0;x<=RX1;x++)for(int z=START-2;z<=FINISH+4;z++){
        Material m=z==START?LIME_CONCRETE:z==FINISH?GOLD_BLOCK:z>FINISH?YELLOW_CONCRETE:(x==RX0||x==RX1)?MAGENTA_CONCRETE:Math.floorMod(z,10)==0?RED_CONCRETE:WHITE_CONCRETE;
        b(x,-1,z,m);
    }
    for(int z=START+1;z<=FINISH+5;z++){b(RX0-1,0,z,WHITE_STAINED_GLASS);b(RX1+1,0,z,WHITE_STAINED_GLASS);}
    for(int x=RX0-1;x<=RX1+1;x++)b(x,0,FINISH+5,WHITE_STAINED_GLASS);
    for(int x=-50;x<=-44;x++)for(int y=9;y<=13;y++)b(x,y,FINISH+6,BLACK_CONCRETE);
    for(int y=0;y<=8;y++)b(-47,y,FINISH+6,QUARTZ_PILLAR);
    lights(0);
 }
 void lights(int state){
    Material c=state==0?LIME_CONCRETE:state==1?YELLOW_CONCRETE:RED_CONCRETE;
    for(int x=-49;x<=-45;x++)for(int y=10;y<=12;y++)b(x,y,FINISH+5,c);
 }
 void rlglDecor(){
    Location l=at(-47,0,FINISH+3);l.setYaw(0);
    doll=h.human(l,"blossom","§d§lMiss Blossom");doll.getAttribute(org.bukkit.attribute.Attribute.SCALE).setBaseValue(3.2);parts.add(doll);
    light=0;lightUntil=0;
 }
 boolean onTrack(Location l){double x=lx(l),z=lz(l);return x>=RX0-.2&&x<=RX1+1.2&&z>START-3&&z<FINISH+5;}
 void rlglTick(){
    boolean any=!runners.isEmpty();
    if(h.t>=lightUntil){
        Random r=new Random();
        if(!any){if(light!=0){light=0;lights(0);faceDoll();}lightUntil=h.t+20;}
        else{
            light=light==0?1:light==1?2:0;
            lightUntil=h.t+(light==0?40+r.nextInt(80):light==1?14:30+r.nextInt(40));
            lights(light);faceDoll();
            for(UUID id:runners.keySet()){Player p=Bukkit.getPlayer(id);if(p==null)continue;
                if(light==0){p.sendTitle("§a§lGREEN","§fRun!",0,14,4);p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,1,1.6f);}
                else if(light==2){p.sendTitle("§c§lRED","§fDon't move!",0,20,4);p.playSound(p.getLocation(),Sound.BLOCK_BELL_USE,1,.7f);
}
                else p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_HAT,1,1.2f);
            }
        }
    }
    for(Player p:h.users.keySet()){
        Location l=p.getLocation();UUID id=p.getUniqueId();
        if(!inside(l)){runners.remove(id);lastZ.remove(id);continue;}
        double z=lz(l);Double before=lastZ.put(id,z);
        double[] run=runners.get(id);
        if(run==null){
            if(before!=null&&before<START+.5&&z>=START+.5&&lx(l)>=RX0&&lx(l)<=RX1+1){
                runners.put(id,new double[]{h.t,l.getX(),l.getZ(),0});
                p.sendTitle("§a§lGO!","§fRun on green • freeze on red",0,20,5);p.playSound(l,Sound.ENTITY_FIREWORK_ROCKET_LAUNCH,1,1.2f);
            }
            continue;
        }
        if(!onTrack(l)||z<START-3){runners.remove(id);h.toast(p,"§7Left the track • cross the green line to try again");continue;}
        int time=(int)(h.t-run[0]);
        if(light==2&&redAge()==8){run[1]=l.getX();run[2]=l.getZ();}
        if(light==2&&redAge()>8){
            double moved=Math.hypot(l.getX()-run[1],l.getZ()-run[2]);
            if(moved>.3){
                run[3]++;Location back=raw(Math.max(RX0+.5,Math.min(RX1+.5,lx(l))),0,START-1.5);back.setYaw(0);
                h.travel(p,back);run[1]=back.getX();run[2]=back.getZ();
                p.sendTitle("§c§lYou moved!","§fBack to the start • the clock keeps running",0,30,6);p.playSound(p.getLocation(),Sound.ENTITY_VILLAGER_NO,1,1);
                continue;
            }
        }
        if(z>=FINISH){
            runners.remove(id);
            p.sendTitle("§6§l🏁 "+fmt("rlgl",time),run[3]==0?"§aPerfect run, never caught!":"§fCaught "+(int)run[3]+"x",3,60,10);
            p.playSound(l,Sound.UI_TOAST_CHALLENGE_COMPLETE,1,1.2f);h.w.spawnParticle(Particle.FIREWORK,l.clone().add(0,1,0),60,1,1,1,.2);
            record(p,"rlgl",time,true);
            continue;
        }
        if(h.t%4==0)h.toast(p,(light==0?"§a§l● GREEN • RUN":light==1?"§e§l● GET READY…":"§c§l● RED • FREEZE")+"   §f⏱ "+fmt("rlgl",time));
    }
 }
 int redStart;
 int redAge(){return h.t-redStart;}
 void faceDoll(){
    if(light==2)redStart=h.t;
    if(doll==null||!doll.isValid())return;
    Location l=doll.getLocation();l.setYaw(light==2?180:0);doll.teleport(l);
    if(light==2)h.w.playSound(l,Sound.ENTITY_EVOKER_PREPARE_WOLOLO,.8f,1.5f);
 }

 // ================================================================== Glide Jump
 static final int JX0=34,JX1=50,DECK=22;
 final Map<UUID,Integer> gliding=new HashMap<>();
 void jumpBlocks(){
    for(int x=JX0;x<=JX1;x++)for(int z=-16;z<=12;z++)b(x,-1,z,x==38||x==46?WHITE_CONCRETE:x>38&&x<46?ORANGE_CONCRETE:SMOOTH_QUARTZ);
    for(int k=0;k<6;k++){int z=13+k;
        for(int x=38;x<=46;x++){for(int y=0;y<k;y++)b(x,y,z,QUARTZ_BLOCK);b(x,k,z,"minecraft:quartz_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]");}
        b(37,k+1,z,WHITE_STAINED_GLASS);b(47,k+1,z,WHITE_STAINED_GLASS);
    }
    for(int z=19;z<=DECK;z++)for(int x=38;x<=46;x++){for(int y=0;y<5;y++)b(x,y,z,QUARTZ_BLOCK);b(x,5,z,z==DECK?YELLOW_CONCRETE:LIME_CONCRETE);
        b(37,6,z,WHITE_STAINED_GLASS);b(47,6,z,WHITE_STAINED_GLASS);}
    for(int x=JX0;x<=JX1;x++)for(int z=DECK+1;z<=Z1-1;z++){
        int d=z-DECK-1;b(x,-1,z,d%10==0?ORANGE_CONCRETE:d%5==0?WHITE_CONCRETE:YELLOW_CONCRETE_POWDER);
    }
    for(int z=DECK+1;z<Z1;z++){b(JX0-1,0,z,WHITE_STAINED_GLASS);b(JX1+1,0,z,WHITE_STAINED_GLASS);}
 }
 void jumpTick(){
    for(Player p:h.users.keySet()){
        Location l=p.getLocation();UUID id=p.getUniqueId();
        Integer since=gliding.get(id);
        if(since==null){
            double x=lx(l),z=lz(l);
            if(x>=38&&x<=47&&z>=DECK+.75&&z<DECK+1.6&&l.getY()>=105.8&&l.getY()<107.5&&inside(l)){
                var v=p.getVelocity();double boost=p.isSprinting()?1.3:1.0;
                p.setVelocity(new org.bukkit.util.Vector(v.getX()*.4,.62,Math.max(.2,v.getZ())+boost));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING,80,0,false,false,false));
                gliding.put(id,h.t);
                h.w.playSound(l,Sound.ENTITY_BREEZE_WIND_BURST,1,1.2f);h.w.spawnParticle(Particle.CLOUD,l,20,.3,.1,.3,.08);
            }
            continue;
        }
        int age=h.t-since;
        if(h.t%2==0)h.w.spawnParticle(Particle.END_ROD,l,1,.1,.1,.1,0);
        if(age>6&&(p.isOnGround()||age>200||!inside(l))){
            gliding.remove(id);p.removePotionEffect(PotionEffectType.SLOW_FALLING);
            double d=lz(l)-(DECK+1);double x=lx(l);
            if(!inside(l)||x<JX0||x>JX1+1||d<=0||l.getY()>101.5){h.toast(p,"§7No distance • land on the yellow field");continue;}
            int cm=(int)Math.round(d*10);
            p.sendTitle("§6§l"+fmt("jump",cm)+"!","§fGlide Jump",2,50,8);p.playSound(l,Sound.ENTITY_PLAYER_LEVELUP,1,1.3f);
            h.w.spawnParticle(Particle.FIREWORK,l.clone().add(0,.5,0),40,.6,.3,.6,.15);
            record(p,"jump",cm,false);
        }
    }
 }

 // ================================================================== Seesaws
 final class Seesaw {
    final int cx,cz;BlockDisplay plank;final Interaction[] seats=new Interaction[2];
    final UUID[] riders=new UUID[2];final ArmorStand[] stands=new ArmorStand[2];
    double angle;
    Seesaw(int x,int z){cx=x;cz=z;}
 }
 final List<Seesaw> seesaws=new ArrayList<>(List.of(new Seesaw(-8,2),new Seesaw(8,2)));
 void seesawBlocks(){
    for(Seesaw s:seesaws){b(s.cx,0,s.cz,"minecraft:stripped_cherry_log[axis=z]");
        for(int x=-4;x<=4;x++)for(int z=-1;z<=1;z++)b(s.cx+x,-1,s.cz+z,Math.abs(x)>=3?LIME_CONCRETE:GREEN_CONCRETE);}
 }
 void seesawDecor(){
    for(Seesaw s:seesaws){
        s.plank=block(raw(s.cx+.5,1.05,s.cz+.5),CHERRY_PLANKS);
        for(int i=0;i<2;i++){final int k=i;
            s.seats[i]=h.w.spawn(raw(s.cx+.5+(i==0?-3:3),1,s.cz+.5),Interaction.class,e->{e.setPersistent(false);e.setInteractionWidth(1f);e.setInteractionHeight(1.2f);e.setResponsive(true);});
            parts.add(s.seats[i]);
        }
        s.angle=0;place(s);
    }
 }
 void place(Seesaw s){
    float a=(float)s.angle;
    Quaternionf rot=new Quaternionf().rotationZ(a);
    Vector3f off=new Vector3f(-3.6f,-.11f,-.55f);rot.transform(off);
    transform(s.plank,off,rot,new Vector3f(7.2f,.22f,1.1f),3);
    for(int i=0;i<2;i++){
        double side=i==0?-1:1,ex=Math.cos(a)*3.1*side,ey=Math.sin(a)*3.1*side;
        Location seat=raw(s.cx+.5+ex,1.0+ey,s.cz+.5);
        s.seats[i].teleport(seat.clone().subtract(0,.4,0));
        if(s.stands[i]!=null&&s.stands[i].isValid()){
            Location st=seat.clone().add(0,.05,0);st.setYaw(i==0?-90:90);
            s.stands[i].teleport(st,io.papermc.paper.entity.TeleportFlag.EntityState.RETAIN_PASSENGERS);
            Player p=Bukkit.getPlayer(s.riders[i]);Hop.Run r=p==null?null:h.users.get(p);
            if(r!=null&&r.seat==s.stands[i]){r.seatPose=st.clone().subtract(0,.39,0);r.seatPose.setPitch(0);}
        }
    }
 }
 void seesawTick(){
    for(Seesaw s:seesaws){
        if(s.plank==null||!s.plank.isValid())continue;
        for(int i=0;i<2;i++)if(s.riders[i]!=null){
            Player p=Bukkit.getPlayer(s.riders[i]);Hop.Run r=p==null?null:h.users.get(p);
            if(r==null||r.seat!=s.stands[i]||s.stands[i]==null||!s.stands[i].isValid()){s.riders[i]=null;s.stands[i]=null;}
        }
        double target;boolean a=s.riders[0]!=null,c=s.riders[1]!=null;
        if(a&&c)target=.36*Math.sin(h.t*.07);
        else if(a)target=.33;
        else if(c)target=-.33;
        else target=0;
        double before=s.angle;s.angle+=(target-s.angle)*.25;
        if(h.t%2==0)place(s);
        if(a&&c&&Math.signum(before)!=Math.signum(s.angle)){
            h.w.playSound(raw(s.cx,1,s.cz),Sound.BLOCK_WOODEN_TRAPDOOR_CLOSE,.6f,.8f);
            for(int i=0;i<2;i++){Player p=Bukkit.getPlayer(s.riders[i]);if(p!=null)p.spawnParticle(Particle.HEART,p.getLocation().add(0,1.5,0),1,.2,.1,.2,0);}
        }
    }
 }
 boolean seat(Player p,Entity e){
    for(Seesaw s:seesaws)for(int i=0;i<2;i++)if(s.seats[i]==e){
        Hop.Run r=h.users.get(p);if(r==null||r.match!=null)return true;
        if(r.seat!=null){h.stand(r);return true;}
        if(s.riders[i]!=null){h.toast(p,"§7Someone is already sitting there");return true;}
        Location l=s.seats[i].getLocation().add(0,.45,0);l.setYaw(i==0?-90:90);
        h.mountSeat(p,r,l);
        if(r.seat!=null){s.riders[i]=p.getUniqueId();s.stands[i]=r.seat;h.toast(p,s.riders[1-i]==null?"§fWaiting for a friend on the other end • sneak to hop off":"§aWheee! • sneak to hop off");}
        return true;
    }
    return false;
 }

 // ================================================================== Bowling
 static final int[] LANES={16,24};
 static final int FOUL=36,PINZ=58,FRAMES=5;
 final class Lane {
    final int x;final BlockDisplay[] pins=new BlockDisplay[10];final boolean[] down=new boolean[10];
    final double[][] pinPos=new double[10][2];final double[][] pinVel=new double[10][2];
    ItemDisplay ball;double bx,bz,vx,vz,curve;boolean rolling;int settle;
    UUID owner;int last,up=10;final List<Integer> rolls=new ArrayList<>();TextDisplay board;
    Lane(int x){this.x=x;}
 }
 final List<Lane> lanes=new ArrayList<>();
 static double[] pinHome(int i){int r=i<1?0:i<3?1:i<6?2:3;int first=r*(r+1)/2,k=i-first;return new double[]{(k-r/2.0)*1.05,PINZ+r*1.0};}
 void bowlBlocks(){
    for(int lane:LANES){
        for(int z=28;z<=64;z++)for(int dx=-4;dx<=4;dx++){
            int x=lane+dx;Material m;
            if(Math.abs(dx)==4)m=z>=FOUL?WHITE_STAINED_GLASS:SMOOTH_QUARTZ;
            else if(Math.abs(dx)==3)m=z>=FOUL?GRAY_CONCRETE:SMOOTH_QUARTZ;
            else m=z==FOUL?RED_CONCRETE:z<FOUL?SMOOTH_QUARTZ:z>=PINZ-1?SMOOTH_QUARTZ:BIRCH_PLANKS;
            if(Math.abs(dx)==4&&z>=FOUL){b(x,-1,z,SMOOTH_QUARTZ);b(x,0,z,m);}else b(x,-1,z,m);
            if(z>=FOUL&&z<PINZ-2&&dx==0&&z%4==0)b(x,-1,z,MAPLE());
        }
        for(int dx=-4;dx<=4;dx++){for(int y=0;y<=3;y++)b(lane+dx,y,65,BLACK_CONCRETE);b(lane+dx,4,65,dx%2==0?MAGENTA_STAINED_GLASS:LIGHT_BLUE_STAINED_GLASS);}
    }
 }
 static Material MAPLE(){return STRIPPED_BIRCH_WOOD;}
 void bowlDecor(){
    lanes.clear();
    for(int x:LANES){
        Lane L=new Lane(x);lanes.add(L);
        for(int i=0;i<10;i++)L.pins[i]=block(raw(0,0,0),WHITE_CONCRETE);
        L.board=label(x,5.6,64,"",1.0f);L.board.setLineWidth(200);
        rack(L);boardText(L);
    }
 }
 void rack(Lane L){
    L.up=10;
    for(int i=0;i<10;i++){double[] p=pinHome(i);L.pinPos[i][0]=L.x+.5+p[0];L.pinPos[i][1]=p[1]+.5;L.pinVel[i][0]=0;L.pinVel[i][1]=0;L.down[i]=false;drawPin(L,i,0);}
 }
 void drawPin(Lane L,int i,float tilt){
    BlockDisplay d=L.pins[i];if(d==null||!d.isValid())return;
    d.teleport(raw(L.pinPos[i][0],0,L.pinPos[i][1]));
    Quaternionf rot=new Quaternionf().rotationXYZ(tilt*(i%2==0?1:-1),i*.7f,tilt*.6f);
    Vector3f off=new Vector3f(-.15f,0,-.15f);rot.transform(off);
    transform(d,off,rot,new Vector3f(.3f,.95f,.3f),2);
 }
 Lane laneAt(Location l){
    double x=lx(l),z=lz(l);
    for(Lane L:lanes)if(Math.abs(x-L.x-.5)<=3&&z>=27&&z<=FOUL+.4)return L;
    return null;
 }
 boolean bowl(Player p){
    Lane L=laneAt(p.getLocation());if(L==null)return false;
    if(L.rolling){h.toast(p,"§7Ball still rolling…");return true;}
    if(L.owner!=null&&!L.owner.equals(p.getUniqueId())&&h.t-L.last<1200&&Bukkit.getPlayer(L.owner)!=null){h.toast(p,"§7This lane is in use • try the other one");return true;}
    if(L.owner==null||!L.owner.equals(p.getUniqueId())||over(L)){L.owner=p.getUniqueId();L.rolls.clear();rack(L);}
    L.last=h.t;
    double yaw=Math.toRadians(p.getLocation().getYaw());
    double dx=-Math.sin(yaw),dz=Math.cos(yaw);if(dz<.3){h.toast(p,"§7Face down the lane to roll");return true;}
    double ang=Math.max(-.16,Math.min(.16,Math.atan2(dx,dz)));
    double speed=p.isSprinting()?.62:.5;
    L.bx=Math.max(L.x+.5-2.2,Math.min(L.x+.5+2.2,p.getLocation().getX()-PX));L.bz=FOUL+.6;
    L.vx=Math.sin(ang)*speed;L.vz=Math.cos(ang)*speed;L.curve=(Math.random()-.5)*.004;
    if(L.ball==null||!L.ball.isValid()){
        L.ball=h.w.spawn(raw(L.bx,.35,L.bz),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(new ItemStack(HEART_OF_THE_SEA));e.setBillboard(Display.Billboard.CENTER);e.setTeleportDuration(1);e.setBrightness(new Display.Brightness(15,15));});
        var tr=L.ball.getTransformation();tr.getScale().set(.9f);L.ball.setTransformation(tr);parts.add(L.ball);
    }
    L.rolling=true;L.settle=0;
    h.w.playSound(p.getLocation(),Sound.ENTITY_MINECART_RIDING,.5f,1.6f);
    return true;
 }
 void bowlTick(){
    for(Lane L:lanes){
        if(!L.rolling)continue;
        if(L.bz<64){
            L.vx+=L.curve;L.bx+=L.vx;L.bz+=L.vz;
            double cx=L.x+.5;
            if(Math.abs(L.bx-cx)>2.55){L.bx=cx+Math.signum(L.bx-cx)*3.0;L.vx=0;}       // gutter ball
            boolean gutter=Math.abs(L.bx-cx)>2.6;
            if(!gutter)for(int i=0;i<10;i++){
                if(L.down[i])continue;
                double dx=L.pinPos[i][0]-L.bx,dz=L.pinPos[i][1]-L.bz,d=Math.hypot(dx,dz);
                if(d<.5){knock(L,i,dx/d*.25+L.vx*.5,dz/d*.2+L.vz*.55);L.vz*=.9;L.vx+=-dx*.03;}
            }
            if(L.ball!=null)L.ball.teleport(raw(L.bx,.35,L.bz));
            if(h.t%3==0)h.w.spawnParticle(Particle.DUST,raw(L.bx,.1,L.bz),1,0,0,0,0,new Particle.DustOptions(Color.fromRGB(120,200,255),1f));
        }else L.settle++;
        // knocked pins slide and topple others
        for(int i=0;i<10;i++){
            if(!L.down[i]||Math.abs(L.pinVel[i][0])+Math.abs(L.pinVel[i][1])<.01)continue;
            L.pinPos[i][0]+=L.pinVel[i][0];L.pinPos[i][1]+=L.pinVel[i][1];L.pinVel[i][0]*=.86;L.pinVel[i][1]*=.86;
            L.pinPos[i][0]=Math.max(L.x-2.5,Math.min(L.x+3.5,L.pinPos[i][0]));L.pinPos[i][1]=Math.min(64.6,L.pinPos[i][1]);
            for(int j=0;j<10;j++){if(L.down[j])continue;
                double dx=L.pinPos[j][0]-L.pinPos[i][0],dz=L.pinPos[j][1]-L.pinPos[i][1],d=Math.hypot(dx,dz);
                if(d<.55&&Math.random()<.85)knock(L,j,L.pinVel[i][0]*.8+dx*.1,L.pinVel[i][1]*.8+dz*.1);}
            drawPin(L,i,1.45f);
        }
        if(L.settle>25){L.rolling=false;scoreRoll(L);}
    }
 }
 void knock(Lane L,int i,double vx,double vz){
    L.down[i]=true;L.pinVel[i][0]=vx;L.pinVel[i][1]=vz;drawPin(L,i,1.45f);
    h.w.playSound(raw(L.pinPos[i][0],.5,L.pinPos[i][1]),Sound.BLOCK_BAMBOO_WOOD_HIT,1,.8f+(float)Math.random()*.5f);
 }
 void scoreRoll(Lane L){
    int downNow=0;for(boolean d:L.down)if(d)downNow++;
    int before=L.up;
    int knocked=Math.max(0,before-(10-downNow));
    L.rolls.add(knocked);
    Player p=L.owner==null?null:Bukkit.getPlayer(L.owner);
    int[] fr=frameState(L.rolls);
    boolean strike=knocked==10&&before==10,spare=!strike&&downNow==10;
    if(p!=null){
        if(strike){p.sendTitle("§6§lSTRIKE!","§f✦ all ten pins",2,40,8);h.w.spawnParticle(Particle.FIREWORK,raw(L.x+.5,1,PINZ+1),80,1.2,1,1.2,.2);p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,1,1.4f);}
        else if(spare){p.sendTitle("§b§lSPARE!","§fnice pickup",2,40,8);p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,1,1.4f);}
        else h.toast(p,"§f"+knocked+" pin"+(knocked==1?"":"s"));
    }
    // reset pins when the frame ends (or in the last frame after a strike/spare)
    if(fr[1]==0||downNow==10)rack(L);else L.up=10-downNow;
    if(over(L)){
        int score=total(L.rolls);
        if(p!=null){p.sendTitle("§d§lGame over!","§fFinal score: §e"+score,4,60,10);
            String key="funpark.bowl."+p.getUniqueId();if(score>h.getConfig().getInt(key,0)){h.getConfig().set(key,score);h.saveConfig();p.sendMessage("§6✦ New bowling best: "+score);}}
        L.owner=null;
    }
    boardText(L);
 }
 /** {frame index (0-based), roll in frame} for the next roll; frame==FRAMES means the game is over. */
 static int[] frameState(List<Integer> rolls){
    int f=0,i=0;
    while(f<FRAMES-1&&i<rolls.size()){
        if(rolls.get(i)==10){i++;f++;continue;}
        if(i+1<rolls.size()){i+=2;f++;}else return new int[]{f,1};
    }
    if(f<FRAMES-1)return new int[]{f,0};
    int left=rolls.size()-i;
    if(left==0)return new int[]{f,0};
    if(left==1)return new int[]{f,1};
    boolean bonus=rolls.get(i)==10||rolls.get(i)+rolls.get(i+1)>=10;
    if(left==2)return bonus?new int[]{f,2}:new int[]{FRAMES,0};
    return new int[]{FRAMES,0};
 }
 boolean over(Lane L){return frameState(L.rolls)[0]>=FRAMES;}
 static int total(List<Integer> r){
    int s=0,i=0;
    for(int f=0;f<FRAMES&&i<r.size();f++){
        if(r.get(i)==10){s+=10+(i+1<r.size()?r.get(i+1):0)+(i+2<r.size()?r.get(i+2):0);i++;}
        else if(i+1<r.size()&&r.get(i)+r.get(i+1)==10){s+=10+(i+2<r.size()?r.get(i+2):0);i+=2;}
        else{s+=r.get(i)+(i+1<r.size()?r.get(i+1):0);i+=2;}
    }
    return s;
 }
 void boardText(Lane L){
    if(L.board==null||!L.board.isValid())return;
    Player p=L.owner==null?null:Bukkit.getPlayer(L.owner);
    int[] fr=frameState(L.rolls);
    StringBuilder s=new StringBuilder("§d§l🎳 Lane "+(lanes.indexOf(L)+1)+"\n");
    if(p==null&&L.rolls.isEmpty())s.append("§fStand here and right-click to bowl\n§7Sprint while rolling for a faster ball");
    else{
        s.append("§f").append(p==null?"":p.getName()).append("   §7Frame §f").append(Math.min(FRAMES,fr[0]+1)).append("/").append(FRAMES).append("\n§e");
        for(int r:L.rolls)s.append(r==10?"X":r).append(" ");
        s.append("\n§6Score: §f").append(total(L.rolls));
    }
    L.board.setText(s.toString());
 }

 // ================================================================== Pinball
 static final double PL=-29,PR=-14,PB=31,PT=62;
 static final int[][] BUMPERS={{-22,46},{-25,51},{-19,51},{-22,56},{-26,41},{-18,41}};
 static final double FLEN=2.8,PIVY=34.4,LPX=-25.4,RPX=-17.6;
 ItemDisplay ball;BlockDisplay flipL,flipR;TextDisplay pinBoard;
 double px,pz,pvx,pvz;boolean live;int balls,score,flipLAt=-99,flipRAt=-99,pinIdle;UUID pinOwner;
 void pinBlocks(){
    for(int x=-30;x<=-14;x++)for(int z=30;z<=62;z++){
        boolean wall=x==-30||x==-14||z==62;
        b(x,-1,z,wall?MAGENTA_CONCRETE:(Math.floorMod(x+z,6)==0?CYAN_CONCRETE:BLACK_CONCRETE));
        if(wall)b(x,0,z,LIGHT_BLUE_STAINED_GLASS);
    }
    for(int[] bm:BUMPERS)b(bm[0],0,bm[1],SEA_LANTERN);
    // the control deck behind the flippers
    for(int x=-25;x<=-19;x++){for(int z=25;z<=28;z++){b(x,0,z,QUARTZ_BLOCK);b(x,1,z,QUARTZ_BLOCK);}
        b(x,0,23,"minecraft:quartz_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]");
        b(x,0,24,QUARTZ_BLOCK);b(x,1,24,"minecraft:quartz_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]");}
    for(int x=-26;x<=-18;x+=8)for(int z=24;z<=28;z++)b(x,2,z,WHITE_STAINED_GLASS);
 }
 void pinDecor(){
    flipL=block(raw(LPX,.05,PIVY),YELLOW_CONCRETE);flipR=block(raw(RPX,.05,PIVY),YELLOW_CONCRETE);
    for(double[] g:GUIDES){BlockDisplay d=block(raw(g[0],.05,g[1]),PINK_CONCRETE);double len=Math.hypot(g[2]-g[0],g[3]-g[1]);bar(d,Math.atan2(g[3]-g[1],g[2]-g[0]),len,0);}
    pinBoard=label(-22,4.6,63,"",1.2f);pinBoard.setLineWidth(220);
    live=false;pinOwner=null;flippers();pinText();
 }
 static final double[][] GUIDES={{PL,39.5,LPX-.2,PIVY+.2},{PR,39.5,RPX+.2,PIVY+.2}};
 void bar(BlockDisplay d,double theta,double len,int lerp){
    Quaternionf rot=new Quaternionf().rotationY((float)-theta);
    Vector3f off=new Vector3f(0,0,-.15f);rot.transform(off);
    transform(d,off,rot,new Vector3f((float)len,.3f,.3f),lerp);
 }
 double angL(){return h.t-flipLAt<7?Math.toRadians(28):Math.toRadians(-28);}
 double angR(){return Math.PI-(h.t-flipRAt<7?Math.toRadians(28):Math.toRadians(-28));}
 void flippers(){if(flipL!=null&&flipL.isValid())bar(flipL,angL(),FLEN,1);if(flipR!=null&&flipR.isValid())bar(flipR,angR(),FLEN,1);}
 boolean atDeck(Location l){double x=lx(l),z=lz(l);return x>=-25.3&&x<=-17.7&&z>=24.5&&z<=29.2&&l.getY()>=101.5;}
 boolean pinRight(Player p){
    if(!atDeck(p.getLocation()))return false;
    if(pinOwner!=null&&!pinOwner.equals(p.getUniqueId())&&Bukkit.getPlayer(pinOwner)!=null&&h.t-pinIdle<600){h.toast(p,"§7Someone's playing • watch the score!");return true;}
    if(!live){
        if(pinOwner==null||!pinOwner.equals(p.getUniqueId())||balls<=0){pinOwner=p.getUniqueId();balls=3;score=0;}
        px=-15.0;pz=59;pvx=-.18-Math.random()*.12;pvz=.05;live=true;pinIdle=h.t;
        if(ball==null||!ball.isValid()){ball=h.w.spawn(raw(px,.35,pz),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(new ItemStack(HEART_OF_THE_SEA));e.setBillboard(Display.Billboard.CENTER);e.setTeleportDuration(1);e.setBrightness(new Display.Brightness(15,15));});
            var tr=ball.getTransformation();tr.getScale().set(.7f);ball.setTransformation(tr);parts.add(ball);}
        h.w.playSound(raw(px,1,pz),Sound.BLOCK_PISTON_EXTEND,1,1.4f);pinText();return true;
    }
    flipRAt=h.t;flipSound();return true;
 }
 boolean pinLeft(Player p){
    if(!atDeck(p.getLocation())||!live||!p.getUniqueId().equals(pinOwner))return false;
    flipLAt=h.t;flipSound();return true;
 }
 void flipSound(){pinIdle=h.t;h.w.playSound(raw(-22,1,34),Sound.BLOCK_PISTON_CONTRACT,.7f,1.8f);}
 void pinTick(){
    flippers();
    if(!live)return;
    for(int s=0;s<4;s++){
        pvz-=.0042;
        px+=pvx/4*1;pz+=pvz/4*1;
        // walls
        if(px<PL+.3){px=PL+.3;pvx=Math.abs(pvx)*.75;}
        if(px>PR-.3){px=PR-.3;pvx=-Math.abs(pvx)*.75;}
        if(pz>PT-.3){pz=PT-.3;pvz=-Math.abs(pvz)*.75;}
        // bumpers
        for(int[] bm:BUMPERS){
            double dx=px-(bm[0]+.5),dz=pz-(bm[1]+.5),d=Math.hypot(dx,dz);
            if(d<.85&&d>0){double nx=dx/d,nz=dz/d;px=bm[0]+.5+nx*.85;pz=bm[1]+.5+nz*.85;
                double dot=pvx*nx+pvz*nz;pvx-=2*dot*nx;pvz-=2*dot*nz;pvx+=nx*.12;pvz+=nz*.12;
                score+=100;h.w.playSound(raw(bm[0],1,bm[1]),Sound.BLOCK_NOTE_BLOCK_BELL,1,.8f+(float)Math.random()*.8f);
                h.w.spawnParticle(Particle.FIREWORK,raw(bm[0]+.5,1,bm[1]+.5),8,.2,.2,.2,.1);pinText();}
        }
        // guides and flippers
        for(double[] g:GUIDES)segment(g[0],g[1],g[2],g[3],0);
        segment(LPX,PIVY,LPX+Math.cos(angL())*FLEN,PIVY+Math.sin(angL())*FLEN,h.t-flipLAt<4?1:0);
        segment(RPX,PIVY,RPX+Math.cos(angR())*FLEN,PIVY+Math.sin(angR())*FLEN,h.t-flipRAt<4?1:0);
        double sp=Math.hypot(pvx,pvz);if(sp>1.1){pvx*=1.1/sp;pvz*=1.1/sp;}
    }
    if(ball!=null)ball.teleport(raw(px,.35,pz));
    if(pz<PB-.6){
        live=false;balls--;Player p=Bukkit.getPlayer(pinOwner);
        h.w.playSound(raw(-22,1,31),Sound.BLOCK_BEACON_DEACTIVATE,1,1.4f);
        if(p!=null)p.sendTitle(balls>0?"§cBall lost!":"§d§lGame over!",balls>0?"§f"+balls+" ball"+(balls==1?"":"s")+" left • right-click to launch":"§fScore: §e"+score,2,40,8);
        if(balls<=0&&p!=null){String key="funpark.pin."+p.getUniqueId();if(score>h.getConfig().getInt(key,0)){h.getConfig().set(key,score);h.getConfig().set("funpark.names."+p.getUniqueId(),p.getName());h.saveConfig();}}
        if(ball!=null)ball.teleport(raw(-15.0,.35,59));
        pinText();
    }
 }
 void segment(double ax,double az,double bx,double bz,int kick){
    double ex=bx-ax,ez=bz-az,len2=ex*ex+ez*ez;
    double t=Math.max(0,Math.min(1,((px-ax)*ex+(pz-az)*ez)/len2));
    double cx=ax+ex*t,cz=az+ez*t,dx=px-cx,dz=pz-cz,d=Math.hypot(dx,dz);
    if(d>=.45||d==0)return;
    double nx=dx/d,nz=dz/d;
    px=cx+nx*.45;pz=cz+nz*.45;
    double dot=pvx*nx+pvz*nz;
    if(dot<0){pvx-=1.6*dot*nx;pvz-=1.6*dot*nz;}
    if(kick==1){double k=.35+.6*t;pvx+=nx*k;pvz+=nz*k;score+=10;}
 }
 String pinTop(){
    var sec=h.getConfig().getConfigurationSection("funpark.pin");if(sec==null)return "§7—";
    String best=null;int top=-1;for(String k:sec.getKeys(false))if(sec.getInt(k)>top){top=sec.getInt(k);best=k;}
    return best==null?"§7—":"§f"+h.getConfig().getString("funpark.names."+best,"?")+" §e"+top;
 }
 void pinText(){
    if(pinBoard==null||!pinBoard.isValid())return;
    Player p=pinOwner==null?null:Bukkit.getPlayer(pinOwner);
    pinBoard.setText("§b§l⚡ MEGA PINBALL\n"+(p==null?"§fStand on the deck • right-click to launch":"§f"+p.getName()+"  §7balls §f"+Math.max(0,balls)+"\n§e§l"+String.format("%,d",score))+"\n§7High score: "+pinTop());
 }

 // ================================================================== input + tick
 boolean right(Player p){
    if(!inside(p.getLocation()))return false;
    return pinRight(p)||bowl(p);
 }
 boolean left(Player p){
    if(!inside(p.getLocation()))return false;
    return pinLeft(p);
 }
 boolean click(Player p,Entity e){
    if(!inside(e.getLocation()))return false;
    return seat(p,e);
 }
 void tick(){
    boolean anyone=false;
    for(Player p:h.users.keySet()){
        Hop.Run r=h.users.get(p);
        boolean in=inside(p.getLocation())&&r!=null&&r.match==null&&r.home==null;
        if(in){
            anyone=true;
            if(sunny.add(p.getUniqueId())){p.setPlayerTime(6000,false);showBoards(p);}
            if(p.getLocation().getY()<95){h.travel(p,spawn());h.toast(p,"§7Oops! Back to the plaza");}
        }else if(sunny.remove(p.getUniqueId())){if(r==null||r.match==null)p.resetPlayerTime();hideBoards(p.getUniqueId());}
    }
    for(UUID id:new ArrayList<>(boards.keySet()))if(Bukkit.getPlayer(id)==null){hideBoards(id);sunny.remove(id);}
    if(!anyone)return;
    if(doll==null||!doll.isValid())decor();
    rlglTick();jumpTick();seesawTick();bowlTick();pinTick();ferrisTick(false);
    if(h.t%10==0)for(int k=0;k<balloons.size();k++){ItemDisplay d=balloons.get(k);Location l=d.getLocation();l.setY(l.getY()+Math.sin(h.t*.05+k)*.12);l.setYaw(l.getYaw()+3);d.teleport(l);}
    if(h.t%20==0)h.w.spawnParticle(Particle.END_ROD,at(0,1.5,-30),6,.6,1.2,.6,.03);
 }
}
