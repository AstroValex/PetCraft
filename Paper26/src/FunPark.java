package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static org.bukkit.Material.*;

/** Sunny Fair: a small, colourful carnival on the lawn between the café and the Skywheel.
 *  Red Light Green Light along the north edge, the Glide Jump launch deck with its long landing lawn,
 *  two bowling lanes, a big pinball table, seesaws, striped snack tents, bunting and balloons.
 *  Your Glide Jump distance and Red Light Green Light time go on all-time boards that highlight you. */
final class FunPark {
 static final int VERSION=1;
 static final int X0=44,X1=106,Z0=-66,Z1=-18;
 final Hop h;
 FunPark(Hop h){this.h=h;}
 Location at(double x,double y,double z){return new Location(h.w,x+.5,100+y,z+.5);}
 Location raw(double x,double y,double z){return new Location(h.w,x,100+y,z);}
 void b(int x,int y,int z,Material m){h.w.getBlockAt(x,100+y,z).setType(m,false);}
 void b(int x,int y,int z,String data){h.w.getBlockAt(x,100+y,z).setBlockData(Bukkit.createBlockData(data),false);}
 double lx(Location l){return l.getX();}
 double lz(Location l){return l.getZ();}
 boolean inside(Location l){return l.getWorld()==h.w&&l.getX()>X0-2&&l.getX()<X1+2&&l.getZ()>Z0-2&&l.getZ()<Z1+2&&l.getY()<120;}
 Location spawn(){Location l=at(46,0,-22);l.setYaw(-135);return l;}
 void go(Player p){h.lobby(p);h.travel(p,spawn());p.sendTitle("§e§lSunny Fair","§fRed light green light • glide jump • bowling • pinball • seesaws",5,70,10);}

 final List<Entity> parts=new ArrayList<>();

 // ================================================================== build
 void build(){
    if(h.getConfig().getInt("fair.version")!=VERSION){blocks();h.getConfig().set("fair.version",VERSION);h.saveConfig();}
    decor();
 }
 void blocks(){
    // clear the lawn (trees, flowers) and lay soft grass with candy-coloured paths
    for(int x=X0;x<=X1;x++)for(int z=Z0;z<=Z1;z++){
        for(int y=0;y<=16;y++)b(x,y,z,AIR);
        boolean path=z>=-45&&z<=-43||x>=82&&x<=83&&z>-43;
        b(x,-1,z,path?(Math.floorMod(x+z,3)==0?PINK_TERRACOTTA:Math.floorMod(x+z,3)==1?YELLOW_TERRACOTTA:WHITE_TERRACOTTA):Wilds.hash(x,z)%9==0?MOSS_BLOCK:GRASS_BLOCK);
        if(Math.floorMod(x,6)==0&&Math.floorMod(z,6)==0)b(x,6,z,LIGHT);
    }
    rlglBlocks();jumpBlocks();bowlBlocks();pinBlocks();seesawBlocks();tents();
    for(int x=X0+1;x<X1;x++)for(int z=Z0+1;z<Z1;z++)
        if(h.w.getBlockAt(x,99,z).getType()==GRASS_BLOCK&&h.w.getBlockAt(x,100,z).isEmpty()&&Wilds.hash(x*3,z)%13==0)
            b(x,0,z,Wilds.hash(z,x)%3==0?new Material[]{PINK_TULIP,ALLIUM,CORNFLOWER,DANDELION,OXEYE_DAISY}[Wilds.hash(x,z*7)%5]:SHORT_GRASS);
    // bunting poles along the main path
    for(int x=X0+2;x<X1;x+=9){post(x,-46);post(x,-42);}
 }
 void post(int x,int z){for(int y=0;y<=3;y++)b(x,y,z,STRIPPED_BIRCH_LOG);b(x,4,z,OCHRE_FROGLIGHT);}
 /** Striped snack tents: candy floss, popcorn and lemonade. */
 void tents(){
    int[][] spots={{88,-40,0},{99,-40,1},{88,-24,2},{99,-24,3}};
    Material[][] stripes={{RED_WOOL,WHITE_WOOL},{LIGHT_BLUE_WOOL,WHITE_WOOL},{PINK_WOOL,WHITE_WOOL},{YELLOW_WOOL,WHITE_WOOL}};
    for(int[] t:spots){
        int cx=t[0],cz=t[1];Material[] s=stripes[t[2]];
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
            b(cx+dx,-1,cz+dz,SMOOTH_SANDSTONE);
            int roof=3+(2-Math.max(Math.abs(dx),Math.abs(dz)));
            b(cx+dx,roof,cz+dz,s[Math.floorMod(dx,2)]);
        }
        for(int dx:new int[]{-2,2})for(int dz:new int[]{-2,2})for(int y=0;y<3;y++)b(cx+dx,y,cz+dz,STRIPPED_BIRCH_LOG);
        for(int dx=-1;dx<=1;dx++)b(cx+dx,0,cz-2,t[2]==1?LIGHT_BLUE_CONCRETE:t[2]==2?PINK_CONCRETE:t[2]==3?YELLOW_CONCRETE:RED_CONCRETE);
    }
 }

 // ---------------------------------------------------------------- decor (entities)
 final List<ItemDisplay> balloons=new ArrayList<>();
 void decor(){
    for(Entity e:parts)e.remove();parts.clear();balloons.clear();
    label(46,3.8,-24,"§e§l☀ Sunny Fair ☀\n§fWalk up to any game to play",1.4f);
    label(45,3.2,-60,"§a§l🟢 Red Light Green Light 🔴\n§fCross the green line • freeze on red!",1.0f);
    label(46,5.2,-51,"§6§l✈ Glide Jump\n§fRun up the ramp and off the deck • glide far!",1.0f);
    label(53,4.2,-40,"§d§l🎳 Bowling\n§fStand on a lane • right-click to roll",1.0f);
    label(72,5.2,-47,"§b§l⚡ Pinball\n§fStand on the deck • right-click to launch\n§fLeft / right click = flippers",1.0f);
    label(93,3.2,-32,"§c§l⚖ Seesaws\n§fRight-click a seat • ride with a friend",.9f);
    String[] snacks={"§c§lCandy Floss","§b§lLemonade","§d§lPopcorn","§e§lIce Cream"};int[][] tents={{88,-40},{99,-40},{88,-24},{99,-24}};
    for(int i=0;i<4;i++)label(tents[i][0],5.6,tents[i][1],snacks[i],.9f);
    for(int d=10;d<=50;d+=10)label(JDECK+1+d,1.3,-55.5,"§f§l"+d+" m",1.2f);
    Random rnd=new Random(7);
    Material[] colors={RED_WOOL,YELLOW_WOOL,LIME_WOOL,LIGHT_BLUE_WOOL,MAGENTA_WOOL,ORANGE_WOOL,PINK_WOOL,PURPLE_WOOL};
    for(int k=0;k<14;k++){
        double x=rnd.nextInt(X1-X0-6)+X0+3,z=rnd.nextInt(Z1-Z0-6)+Z0+3;final Material m=colors[k%colors.length];
        ItemDisplay d=h.w.spawn(at(x,8+rnd.nextInt(5),z),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(new ItemStack(m));e.setBrightness(new Display.Brightness(15,15));e.setTeleportDuration(10);});
        var tr=d.getTransformation();tr.getScale().set(1.3f,1.6f,1.3f);d.setTransformation(tr);balloons.add(d);parts.add(d);
    }
    // bunting flags between the poles
    for(int x=X0+2;x+9<X1;x+=9)for(int zz:new int[]{-46,-42})for(int k=1;k<9;k++){
        final Material m=colors[(k+x)%colors.length];double sag=Math.sin(Math.PI*k/9)*.8;
        ItemDisplay f=h.w.spawn(at(x+k,4.1-sag,zz),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(new ItemStack(m));e.setBrightness(new Display.Brightness(15,15));});
        var tr=f.getTransformation();tr.getScale().set(.35f,.4f,.05f);f.setTransformation(tr);parts.add(f);
    }
    rlglDecor();bowlDecor();pinDecor();seesawDecor();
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
    double[][] spots={{47,7.6,-54},{45,5.6,-65}};
    for(int i=0;i<2;i++){
        double[] s=spots[i];
        TextDisplay t=h.w.spawn(at(s[0],s[1],s[2]),TextDisplay.class,e->{e.setPersistent(false);e.setVisibleByDefault(false);e.setBillboard(Display.Billboard.CENTER);
            e.setBrightness(new Display.Brightness(15,15));e.setBackgroundColor(Color.fromARGB(215,14,16,30));e.setShadowed(true);e.setLineWidth(220);});
        var tr=t.getTransformation();tr.getScale().set(1.0f);t.setTransformation(tr);
        p.showEntity(h,t);mine[i]=t;
    }
    boards.put(p.getUniqueId(),mine);refresh(p);
 }
 void refresh(Player p){
    TextDisplay[] mine=boards.get(p.getUniqueId());if(mine==null)return;
    for(int i=0;i<2;i++)if(mine[i].isValid())mine[i].setText(boardText(p,BOARDS[i]));
 }
 void hideBoards(UUID id){TextDisplay[] mine=boards.remove(id);if(mine!=null)for(TextDisplay t:mine)t.remove();}

 // ================================================================== Red Light Green Light (runs east along x)
 static final int RZ0=-63,RZ1=-57,START=47,FINISH=100;
 int light,lightUntil,redStart;LivingEntity doll;
 final Map<UUID,double[]> runners=new HashMap<>();     // start tick, ref x, ref z, caught count
 final Map<UUID,Double> lastX=new HashMap<>();
 void rlglBlocks(){
    for(int x=START-3;x<=FINISH+4;x++)for(int z=RZ0;z<=RZ1;z++){
        Material m=x==START?LIME_CONCRETE:x==FINISH?GOLD_BLOCK:x>FINISH?YELLOW_CONCRETE:(z==RZ0||z==RZ1)?MAGENTA_CONCRETE:Math.floorMod(x,10)==0?RED_CONCRETE:WHITE_CONCRETE;
        b(x,-1,z,m);
    }
    for(int x=START+1;x<=FINISH+5;x++){b(x,0,RZ0-1,WHITE_STAINED_GLASS_PANE);b(x,0,RZ1+1,WHITE_STAINED_GLASS_PANE);}
    for(int z=RZ0-1;z<=RZ1+1;z++)b(FINISH+5,0,z,WHITE_STAINED_GLASS_PANE);
    for(int z=-62;z<=-58;z++)for(int y=6;y<=8;y++)b(FINISH+6,y,z,BLACK_CONCRETE);
    for(int y=0;y<=5;y++)b(FINISH+6,y,-60,QUARTZ_PILLAR);
    lights(0);
 }
 void lights(int state){
    Material c=state==0?LIME_CONCRETE:state==1?YELLOW_CONCRETE:RED_CONCRETE;
    for(int z=-61;z<=-59;z++)for(int y=6;y<=8;y++)b(FINISH+5,y,z,c);
 }
 void rlglDecor(){
    Location l=at(FINISH+3,0,-60);l.setYaw(-90);
    doll=h.bots.spawn(l,"§d§lMiss Blossom","RABBIT",1,Hop.look("Flower crown","Heart cheeks"),3.5f);parts.add(doll);
    light=0;lightUntil=0;
 }
 boolean onTrack(Location l){double x=lx(l),z=lz(l);return z>=RZ0-.2&&z<=RZ1+1.2&&x>START-4&&x<FINISH+5;}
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
                else if(light==2){p.sendTitle("§c§lRED","§fDon't move!",0,20,4);p.playSound(p.getLocation(),Sound.BLOCK_BELL_USE,1,.7f);}
                else p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_HAT,1,1.2f);
            }
        }
    }
    for(Player p:h.users.keySet()){
        Location l=p.getLocation();UUID id=p.getUniqueId();
        if(!inside(l)){runners.remove(id);lastX.remove(id);continue;}
        double x=lx(l);Double before=lastX.put(id,x);
        double[] run=runners.get(id);
        if(run==null){
            if(before!=null&&before<START+.5&&x>=START+.5&&lz(l)>=RZ0&&lz(l)<=RZ1+1){
                runners.put(id,new double[]{h.t,l.getX(),l.getZ(),0});
                p.sendTitle("§a§lGO!","§fRun on green • freeze on red",0,20,5);p.playSound(l,Sound.ENTITY_FIREWORK_ROCKET_LAUNCH,1,1.2f);
            }
            continue;
        }
        if(!onTrack(l)||x<START-3){runners.remove(id);h.toast(p,"§7Left the track • cross the green line to try again");continue;}
        int time=(int)(h.t-run[0]);
        if(light==2&&redAge()==8){run[1]=l.getX();run[2]=l.getZ();}
        if(light==2&&redAge()>8&&Math.hypot(l.getX()-run[1],l.getZ()-run[2])>.3){
            run[3]++;Location back=raw(START-1.5,0,Math.max(RZ0+.5,Math.min(RZ1+.5,lz(l))));back.setYaw(-90);
            h.travel(p,back);run[1]=back.getX();run[2]=back.getZ();
            p.sendTitle("§c§lYou moved!","§fBack to the start • the clock keeps running",0,30,6);p.playSound(p.getLocation(),Sound.ENTITY_VILLAGER_NO,1,1);
            continue;
        }
        if(x>=FINISH){
            runners.remove(id);
            p.sendTitle("§6§l🏁 "+fmt("rlgl",time),run[3]==0?"§aPerfect run, never caught!":"§fCaught "+(int)run[3]+"x",3,60,10);
            p.playSound(l,Sound.UI_TOAST_CHALLENGE_COMPLETE,1,1.2f);h.w.spawnParticle(Particle.FIREWORK,l.clone().add(0,1,0),60,1,1,1,.2);
            record(p,"rlgl",time,true);
            continue;
        }
        if(h.t%4==0)h.toast(p,(light==0?"§a§l● GREEN • RUN":light==1?"§e§l● GET READY…":"§c§l● RED • FREEZE")+"   §f⏱ "+fmt("rlgl",time));
    }
 }
 int redAge(){return h.t-redStart;}
 void faceDoll(){
    if(light==2)redStart=h.t;
    if(doll==null||!doll.isValid())return;
    Location l=doll.getLocation();l.setYaw(light==2?90:-90);doll.teleport(l);
    if(light==2)h.w.playSound(l,Sound.ENTITY_EVOKER_PREPARE_WOLOLO,.8f,1.5f);
 }

 // ================================================================== Glide Jump (launch east)
 static final int JZ0=-54,JZ1=-48,JDECK=54;
 final Map<UUID,Integer> gliding=new HashMap<>();
 void jumpBlocks(){
    for(int x=X0;x<=X1;x++)for(int z=JZ0-1;z<=JZ1+1;z++){
        if(x<=JDECK){b(x,-1,z,z==JZ0-1||z==JZ1+1?WHITE_CONCRETE:ORANGE_CONCRETE);continue;}
        int d=x-JDECK-1;b(x,-1,z,d%10==0?ORANGE_CONCRETE:d%5==0?WHITE_CONCRETE:YELLOW_CONCRETE_POWDER);
    }
    for(int k=0;k<5;k++){int x=JDECK-8+k;
        for(int z=JZ0;z<=JZ1;z++){for(int y=0;y<k;y++)b(x,y,z,QUARTZ_BLOCK);b(x,k,z,"minecraft:quartz_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");}
        b(x,k+1,JZ0-1,WHITE_STAINED_GLASS_PANE);b(x,k+1,JZ1+1,WHITE_STAINED_GLASS_PANE);
    }
    for(int x=JDECK-3;x<=JDECK;x++)for(int z=JZ0;z<=JZ1;z++){for(int y=0;y<4;y++)b(x,y,z,QUARTZ_BLOCK);b(x,4,z,x==JDECK?YELLOW_CONCRETE:LIME_CONCRETE);
        b(x,5,JZ0-1,WHITE_STAINED_GLASS_PANE);b(x,5,JZ1+1,WHITE_STAINED_GLASS_PANE);}
 }
 void jumpTick(){
    for(Player p:h.users.keySet()){
        Location l=p.getLocation();UUID id=p.getUniqueId();
        Integer since=gliding.get(id);
        if(since==null){
            double x=lx(l),z=lz(l);
            if(z>=JZ0&&z<=JZ1+1&&x>=JDECK+.75&&x<JDECK+1.6&&l.getY()>=104.8&&l.getY()<106.5){
                var v=p.getVelocity();double boost=p.isSprinting()?1.25:.95;
                p.setVelocity(new org.bukkit.util.Vector(Math.max(.2,v.getX())+boost,.6,v.getZ()*.4));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING,80,0,false,false,false));
                gliding.put(id,h.t);
                h.w.playSound(l,Sound.ENTITY_BREEZE_WIND_BURST,1,1.2f);h.w.spawnParticle(Particle.CLOUD,l,20,.3,.1,.3,.08);
            }
            continue;
        }
        int age=h.t-since;
        if(h.t%2==0)h.w.spawnParticle(Particle.END_ROD,l,1,.1,.1,.1,0);
        if(age>6&&(p.isOnGround()||age>200)){
            gliding.remove(id);p.removePotionEffect(PotionEffectType.SLOW_FALLING);
            double d=lx(l)-(JDECK+1),z=lz(l);
            if(z<JZ0-1.5||z>JZ1+2.5||d<=0||l.getY()>101.5){h.toast(p,"§7No distance • land on the yellow lawn");continue;}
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
 final List<Seesaw> seesaws=new ArrayList<>(List.of(new Seesaw(88,-32),new Seesaw(99,-32)));
 void seesawBlocks(){
    for(Seesaw s:seesaws){b(s.cx,0,s.cz,"minecraft:stripped_cherry_log[axis=z]");
        for(int x=-4;x<=4;x++)for(int z=-1;z<=1;z++)b(s.cx+x,-1,s.cz+z,Math.abs(x)>=3?LIME_CONCRETE:GREEN_CONCRETE);}
 }
 void seesawDecor(){
    for(Seesaw s:seesaws){
        s.plank=block(raw(s.cx+.5,1.05,s.cz+.5),CHERRY_PLANKS);
        for(int i=0;i<2;i++){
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

 // ================================================================== Bowling (lanes run south along z)
 static final int[] LANES={49,58};
 static final int FOUL=-36,PINZ=-25,FRAMES=5,BACK=-20;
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
        for(int z=FOUL-5;z<=BACK;z++)for(int dx=-4;dx<=4;dx++){
            int x=lane+dx;Material m;
            if(Math.abs(dx)==4)m=z>=FOUL?WHITE_STAINED_GLASS:SMOOTH_QUARTZ;
            else if(Math.abs(dx)==3)m=z>=FOUL?GRAY_CONCRETE:SMOOTH_QUARTZ;
            else m=z==FOUL?RED_CONCRETE:z<FOUL?SMOOTH_QUARTZ:z>=PINZ-1?SMOOTH_QUARTZ:BIRCH_PLANKS;
            if(Math.abs(dx)==4&&z>=FOUL){b(x,-1,z,SMOOTH_QUARTZ);b(x,0,z,m);}else b(x,-1,z,m);
            if(z>=FOUL&&z<PINZ-2&&dx==0&&z%4==0)b(x,-1,z,STRIPPED_BIRCH_WOOD);
        }
        for(int dx=-4;dx<=4;dx++){for(int y=0;y<=3;y++)b(lane+dx,y,BACK+1,BLACK_CONCRETE);b(lane+dx,4,BACK+1,dx%2==0?MAGENTA_STAINED_GLASS:LIGHT_BLUE_STAINED_GLASS);}
    }
 }
 void bowlDecor(){
    lanes.clear();
    for(int x:LANES){
        Lane L=new Lane(x);lanes.add(L);
        for(int i=0;i<10;i++)L.pins[i]=block(raw(0,0,0),WHITE_CONCRETE);
        L.board=label(x,5.6,BACK,"",.9f);L.board.setLineWidth(200);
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
    for(Lane L:lanes)if(Math.abs(x-L.x-.5)<=3&&z>=FOUL-5&&z<=FOUL+.4)return L;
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
    double speed=p.isSprinting()?.55:.45;
    L.bx=Math.max(L.x+.5-2.2,Math.min(L.x+.5+2.2,p.getLocation().getX()));L.bz=FOUL+.6;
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
        if(L.bz<BACK){
            L.vx+=L.curve;L.bx+=L.vx;L.bz+=L.vz;
            double cx=L.x+.5;
            if(Math.abs(L.bx-cx)>2.55){L.bx=cx+Math.signum(L.bx-cx)*3.0;L.vx=0;}
            boolean gutter=Math.abs(L.bx-cx)>2.6;
            if(!gutter)for(int i=0;i<10;i++){
                if(L.down[i])continue;
                double dx=L.pinPos[i][0]-L.bx,dz=L.pinPos[i][1]-L.bz,d=Math.hypot(dx,dz);
                if(d<.5){knock(L,i,dx/d*.25+L.vx*.5,dz/d*.2+L.vz*.55);L.vz*=.9;L.vx+=-dx*.03;}
            }
            if(L.ball!=null)L.ball.teleport(raw(L.bx,.35,L.bz));
            if(h.t%3==0)h.w.spawnParticle(Particle.DUST,raw(L.bx,.1,L.bz),1,0,0,0,0,new Particle.DustOptions(Color.fromRGB(120,200,255),1f));
        }else L.settle++;
        for(int i=0;i<10;i++){
            if(!L.down[i]||Math.abs(L.pinVel[i][0])+Math.abs(L.pinVel[i][1])<.01)continue;
            L.pinPos[i][0]+=L.pinVel[i][0];L.pinPos[i][1]+=L.pinVel[i][1];L.pinVel[i][0]*=.86;L.pinVel[i][1]*=.86;
            L.pinPos[i][0]=Math.max(L.x-2.5,Math.min(L.x+3.5,L.pinPos[i][0]));L.pinPos[i][1]=Math.min(BACK+.6,L.pinPos[i][1]);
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
    if(fr[1]==0||downNow==10)rack(L);else L.up=10-downNow;
    if(over(L)){
        int score=total(L.rolls);
        if(p!=null){p.sendTitle("§d§lGame over!","§fFinal score: §e"+score,4,60,10);
            String key="funpark.bowl."+p.getUniqueId();if(score>h.getConfig().getInt(key,0)){h.getConfig().set(key,score);h.saveConfig();p.sendMessage("§6✦ New bowling best: "+score);}}
        L.owner=null;
    }
    boardText(L);
 }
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

 // ================================================================== Pinball (ball rolls down toward the north deck)
 static final double PL=65,PR=80,PB=-37,PT=-20;
 static final int[][] BUMPERS={{72,-29},{69,-25},{75,-25},{72,-22},{68,-32},{76,-32}};
 static final double FLEN=2.8,PIVY=-34.6,LPX=68.6,RPX=76.4;
 static final double[][] GUIDES={{PL,-30.5,LPX-.2,PIVY+.2},{PR,-30.5,RPX+.2,PIVY+.2}};
 ItemDisplay ball;BlockDisplay flipL,flipR;TextDisplay pinBoard;
 double px,pz,pvx,pvz;boolean live;int balls,score,flipLAt=-99,flipRAt=-99,pinIdle;UUID pinOwner;
 void pinBlocks(){
    for(int x=64;x<=80;x++)for(int z=-38;z<=-20;z++){
        boolean wall=x==64||x==80||z==-20;
        b(x,-1,z,wall?MAGENTA_CONCRETE:(Math.floorMod(x+z,6)==0?CYAN_CONCRETE:BLACK_CONCRETE));
        if(wall)b(x,0,z,LIGHT_BLUE_STAINED_GLASS);
    }
    for(int[] bm:BUMPERS)b(bm[0],0,bm[1],SEA_LANTERN);
    for(int x=69;x<=75;x++){for(int z=-42;z<=-39;z++){b(x,0,z,QUARTZ_BLOCK);b(x,1,z,QUARTZ_BLOCK);}
        b(x,0,-44,"minecraft:quartz_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]");
        b(x,0,-43,QUARTZ_BLOCK);b(x,1,-43,"minecraft:quartz_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]");}
    for(int x:new int[]{68,76})for(int z=-43;z<=-39;z++)b(x,2,z,WHITE_STAINED_GLASS_PANE);
 }
 void pinDecor(){
    flipL=block(raw(LPX,.05,PIVY),YELLOW_CONCRETE);flipR=block(raw(RPX,.05,PIVY),YELLOW_CONCRETE);
    for(double[] g:GUIDES){BlockDisplay d=block(raw(g[0],.05,g[1]),PINK_CONCRETE);double len=Math.hypot(g[2]-g[0],g[3]-g[1]);bar(d,Math.atan2(g[3]-g[1],g[2]-g[0]),len,0);}
    pinBoard=label(72,4.6,-19,"",1.1f);pinBoard.setLineWidth(220);
    live=false;pinOwner=null;flippers();pinText();
 }
 void bar(BlockDisplay d,double theta,double len,int lerp){
    Quaternionf rot=new Quaternionf().rotationY((float)-theta);
    Vector3f off=new Vector3f(0,0,-.15f);rot.transform(off);
    transform(d,off,rot,new Vector3f((float)len,.3f,.3f),lerp);
 }
 double angL(){return h.t-flipLAt<7?Math.toRadians(28):Math.toRadians(-28);}
 double angR(){return Math.PI-(h.t-flipRAt<7?Math.toRadians(28):Math.toRadians(-28));}
 void flippers(){if(flipL!=null&&flipL.isValid())bar(flipL,angL(),FLEN,1);if(flipR!=null&&flipR.isValid())bar(flipR,angR(),FLEN,1);}
 boolean atDeck(Location l){double x=lx(l),z=lz(l);return x>=68.7&&x<=76.3&&z>=-43.5&&z<=-38.8&&l.getY()>=101.5;}
 boolean pinRight(Player p){
    if(!atDeck(p.getLocation()))return false;
    if(pinOwner!=null&&!pinOwner.equals(p.getUniqueId())&&Bukkit.getPlayer(pinOwner)!=null&&h.t-pinIdle<600){h.toast(p,"§7Someone's playing • watch the score!");return true;}
    if(!live){
        if(pinOwner==null||!pinOwner.equals(p.getUniqueId())||balls<=0){pinOwner=p.getUniqueId();balls=3;score=0;}
        px=79;pz=-22;pvx=-.18-Math.random()*.12;pvz=.05;live=true;pinIdle=h.t;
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
 void flipSound(){pinIdle=h.t;h.w.playSound(raw(72,1,-35),Sound.BLOCK_PISTON_CONTRACT,.7f,1.8f);}
 void pinTick(){
    flippers();
    if(!live)return;
    for(int s=0;s<4;s++){
        pvz-=.0042;
        px+=pvx/4;pz+=pvz/4;
        if(px<PL+.3){px=PL+.3;pvx=Math.abs(pvx)*.75;}
        if(px>PR-.3){px=PR-.3;pvx=-Math.abs(pvx)*.75;}
        if(pz>PT-.3){pz=PT-.3;pvz=-Math.abs(pvz)*.75;}
        for(int[] bm:BUMPERS){
            double dx=px-(bm[0]+.5),dz=pz-(bm[1]+.5),d=Math.hypot(dx,dz);
            if(d<.85&&d>0){double nx=dx/d,nz=dz/d;px=bm[0]+.5+nx*.85;pz=bm[1]+.5+nz*.85;
                double dot=pvx*nx+pvz*nz;pvx-=2*dot*nx;pvz-=2*dot*nz;pvx+=nx*.12;pvz+=nz*.12;
                score+=100;h.w.playSound(raw(bm[0],1,bm[1]),Sound.BLOCK_NOTE_BLOCK_BELL,1,.8f+(float)Math.random()*.8f);
                h.w.spawnParticle(Particle.FIREWORK,raw(bm[0]+.5,1,bm[1]+.5),8,.2,.2,.2,.1);pinText();}
        }
        for(double[] g:GUIDES)segment(g[0],g[1],g[2],g[3],0);
        segment(LPX,PIVY,LPX+Math.cos(angL())*FLEN,PIVY+Math.sin(angL())*FLEN,h.t-flipLAt<4?1:0);
        segment(RPX,PIVY,RPX+Math.cos(angR())*FLEN,PIVY+Math.sin(angR())*FLEN,h.t-flipRAt<4?1:0);
        double sp=Math.hypot(pvx,pvz);if(sp>1.1){pvx*=1.1/sp;pvz*=1.1/sp;}
    }
    if(ball!=null)ball.teleport(raw(px,.35,pz));
    if(pz<PB-.6){
        live=false;balls--;Player p=Bukkit.getPlayer(pinOwner);
        h.w.playSound(raw(72,1,-37),Sound.BLOCK_BEACON_DEACTIVATE,1,1.4f);
        if(p!=null)p.sendTitle(balls>0?"§cBall lost!":"§d§lGame over!",balls>0?"§f"+balls+" ball"+(balls==1?"":"s")+" left • right-click to launch":"§fScore: §e"+score,2,40,8);
        if(balls<=0&&p!=null){String key="funpark.pin."+p.getUniqueId();if(score>h.getConfig().getInt(key,0)){h.getConfig().set(key,score);h.getConfig().set("funpark.names."+p.getUniqueId(),p.getName());h.saveConfig();}}
        if(ball!=null)ball.teleport(raw(79,.35,-22));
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
    pinBoard.setText("§b§l⚡ PINBALL\n"+(p==null?"§fStand on the deck • right-click to launch":"§f"+p.getName()+"  §7balls §f"+Math.max(0,balls)+"\n§e§l"+String.format("%,d",score))+"\n§7High score: "+pinTop());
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
        if(in){anyone=true;showBoards(p);}
        else if(boards.containsKey(p.getUniqueId()))hideBoards(p.getUniqueId());
    }
    for(UUID id:new ArrayList<>(boards.keySet()))if(Bukkit.getPlayer(id)==null)hideBoards(id);
    if(doll==null||!doll.isValid()){if(h.w.isChunkLoaded(FINISH>>4,-60>>4))decor();else return;}
    if(!anyone)return;
    rlglTick();jumpTick();seesawTick();bowlTick();pinTick();
    if(h.t%10==0)for(int k=0;k<balloons.size();k++){ItemDisplay d=balloons.get(k);Location l=d.getLocation();l.setY(l.getY()+Math.sin(h.t*.05+k)*.12);l.setYaw(l.getYaw()+3);d.teleport(l);}
 }
}
