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
 *  two bowling lanes, seesaws, a garden lounge, bunting and balloons. Mega Pinball sits on the west lawn north of the café.
 *  Your Glide Jump distance and Red Light Green Light time go on all-time boards that highlight you. */
final class FunPark {
 static final int VERSION=5;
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
 /** Ground the fair, Mega Pinball and the café use: nothing else plants trees here. */
 static boolean reserved(int x,int z){
    return x>=-12&&x<=42&&z>=-82&&z<=-25||x>=X0-6&&x<=X1+6&&z>=Z0-6&&z<=Z1+6||x>=Cafe.X0-6&&x<=Cafe.X1+6&&z>=Cafe.Z0-6&&z<=Cafe.Z1+12;
 }
 Location spawn(){Location l=at(46,0,-44);l.setYaw(-90);return l;}
 void go(Player p){h.lobby(p);h.travel(p,spawn());p.sendTitle("§e§lSunny Fair","§fRed light green light • glide jump • bowling • seesaws • Mega Pinball (west lawn)",5,70,10);}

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
    rlglBlocks();jumpBlocks();bowlBlocks();pinBlocks();seesawBlocks();garden();
    for(int x=X0+1;x<X1;x++)for(int z=Z0+1;z<Z1;z++)
        if(h.w.getBlockAt(x,99,z).getType()==GRASS_BLOCK&&h.w.getBlockAt(x,100,z).isEmpty()&&Wilds.hash(x*3,z)%13==0)
            b(x,0,z,Wilds.hash(z,x)%3==0?new Material[]{PINK_TULIP,ALLIUM,CORNFLOWER,DANDELION,OXEYE_DAISY}[Wilds.hash(x,z*7)%5]:SHORT_GRASS);
    // bunting poles along the main path
    for(int x=X0+2;x<X1;x+=9){post(x,-46);post(x,-42);}
 }
 void post(int x,int z){for(int y=0;y<=3;y++)b(x,y,z,STRIPPED_BIRCH_LOG);b(x,4,z,OCHRE_FROGLIGHT);}
 /** A garden lounge where the snack tents were: flower beds, azalea bushes, lantern posts, benches and a fountain. */
 void garden(){
    for(int x=84;x<=104;x++)for(int z=-41;z<=-21;z++){
        boolean walk=Math.abs(x-94)<=1||Math.abs(z+31)<=1;
        b(x,-1,z,walk?(Math.floorMod(x+z,2)==0?SMOOTH_SANDSTONE:CUT_SANDSTONE):GRASS_BLOCK);
    }
    for(int x=91;x<=97;x++)for(int z=-34;z<=-28;z++){double d=Math.hypot(x-94,z+31);
        if(d<3.6){b(x,-1,z,d<2.6?WATER:MOSSY_STONE_BRICKS);if(d>=2.6)b(x,0,z,MOSSY_STONE_BRICK_SLAB);}}
    b(94,-2,-31,SEA_LANTERN);b(94,0,-31,MOSSY_STONE_BRICK_WALL);b(94,1,-31,MOSSY_STONE_BRICK_WALL);b(94,2,-31,PEARLESCENT_FROGLIGHT);
    int[][] beds={{87,-38},{101,-38},{87,-24},{101,-24}};
    Material[][] flowers={{PINK_TULIP,ALLIUM,PEONY},{CORNFLOWER,LILY_OF_THE_VALLEY,BLUE_ORCHID},{DANDELION,OXEYE_DAISY,SUNFLOWER},{POPPY,RED_TULIP,ROSE_BUSH}};
    for(int k=0;k<4;k++)for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
        int x=beds[k][0]+dx,z=beds[k][1]+dz;
        if(Math.abs(dx)==2||Math.abs(dz)==2){b(x,0,z,Wilds.hash(x,z)%3==0?FLOWERING_AZALEA:AZALEA);continue;}
        b(x,-1,z,MOSS_BLOCK);Material f=flowers[k][Math.floorMod(x*3+z,3)];
        if(f==PEONY||f==SUNFLOWER||f==ROSE_BUSH){b(x,0,z,"minecraft:"+f.name().toLowerCase()+"[half=lower]");b(x,1,z,"minecraft:"+f.name().toLowerCase()+"[half=upper]");}
        else b(x,0,z,f);
    }
    for(int[] l:new int[][]{{90,-36},{98,-36},{90,-26},{98,-26},{84,-31},{104,-31}}){
        for(int y=0;y<=2;y++)b(l[0],y,l[1],SPRUCE_FENCE);b(l[0],3,l[1],"minecraft:lantern[hanging=false,waterlogged=false]");}
    for(int x:new int[]{92,96})for(int z:new int[]{-36,-26})b(x,0,z,"minecraft:cherry_stairs[facing="+(z<-31?"south":"north")+",half=bottom,shape=straight,waterlogged=false]");
    // bushes and lights scattered across the fair lawn
    for(int k=0;k<40;k++){int x=X0+2+Wilds.hash(k,77)%(X1-X0-4),z=Z0+2+Wilds.hash(77,k)%(Z1-Z0-4);
        if(h.w.getBlockAt(x,99,z).getType()!=GRASS_BLOCK||!h.w.getBlockAt(x,100,z).isEmpty())continue;
        b(x,0,z,k%4==0?FLOWERING_AZALEA:k%4==1?AZALEA:k%4==2?SWEET_BERRY_BUSH:FERN);
        if(k%5==0)b(x,1,z,"minecraft:lantern[hanging=false,waterlogged=false]");}
 }

 // ---------------------------------------------------------------- decor (entities)
 final List<ItemDisplay> balloons=new ArrayList<>();
 void decor(){
    for(Entity e:parts)e.remove();parts.clear();balloons.clear();
    label(46,3.8,-24,"§e§l☀ Sunny Fair ☀\n§fWalk up to any game to play",1.4f);
    label(45,3.2,-60,"§a§l🟢 Red Light Green Light 🔴\n§fCross the green line • freeze on red!",1.4f);
    label(46,5.2,-51,"§6§l✈ Glide Jump\n§fRun up the ramp and off the deck • glide far!",1.4f);
    label(53,4.2,-40,"§d§l🎳 Bowling\n§fStand on a lane • right-click to roll",1.4f);
    label(73,3.2,-34,"§c§l⚖ Seesaws\n§fStand on one end • a friend jumps on the other!",1.3f);
    label(94,3.6,-31,"§a§l🌸 Garden Lounge\n§fSit on a bench • enjoy the fountain",1.2f);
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
    double[][] spots={{47,9.4,-54},{45,7.6,-66}};
    for(int i=0;i<2;i++){
        double[] s=spots[i];
        TextDisplay t=h.w.spawn(at(s[0],s[1],s[2]),TextDisplay.class,e->{e.setPersistent(false);e.setVisibleByDefault(false);e.setBillboard(Display.Billboard.CENTER);
            e.setBrightness(new Display.Brightness(15,15));e.setBackgroundColor(Color.fromARGB(215,14,16,30));e.setShadowed(true);e.setLineWidth(220);});
        var tr=t.getTransformation();tr.getScale().set(1.7f);t.setTransformation(tr);t.setDisplayWidth(8);t.setDisplayHeight(8);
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

 // ================================================================== Seesaws (stand on the ends: land on one side to launch whoever is on the other)
 final class Seesaw {
    final int cx,cz;BlockDisplay plank,trim,gripL,gripR,postL,postR;double angle,target;int tiltUntil;
    Seesaw(int x,int z){cx=x;cz=z;}
 }
 final List<Seesaw> seesaws=new ArrayList<>(List.of(new Seesaw(69,-28),new Seesaw(78,-28)));
 final Map<UUID,Double> fallSpeed=new HashMap<>();
 void seesawBlocks(){
    for(Seesaw s:seesaws){
        for(int x=-5;x<=5;x++)for(int z=-2;z<=2;z++)b(s.cx+x,-1,s.cz+z,Math.abs(z)==2||Math.abs(x)==5?WHITE_CONCRETE:Math.floorMod(x+z,2)==0?LIGHT_BLUE_CONCRETE:CYAN_CONCRETE);
        for(int x=-4;x<=4;x++)b(s.cx+x,0,s.cz,BARRIER);   // the board is solid: stand on it, never walk through it
    }
 }
 void seesawDecor(){
    for(Seesaw s:seesaws){
        Location c=raw(s.cx+.5,.96,s.cz+.5);
        s.plank=block(c,RED_CONCRETE);s.trim=block(c,WHITE_CONCRETE);s.gripL=block(c,YELLOW_CONCRETE);s.gripR=block(c,YELLOW_CONCRETE);s.postL=block(c,YELLOW_CONCRETE);s.postR=block(c,YELLOW_CONCRETE);
        for(BlockDisplay d:new BlockDisplay[]{s.plank,s.trim,s.gripL,s.gripR,s.postL,s.postR}){d.setDisplayWidth(9);d.setDisplayHeight(4);}
        // the A-frame stand under the middle
        for(int k:new int[]{-1,1}){BlockDisplay leg=block(raw(s.cx+.5,0,s.cz+.5),LIGHT_BLUE_CONCRETE);
            Quaternionf q=new Quaternionf().rotationZ(k*.45f);Vector3f off=new Vector3f(-.09f,0,-.45f);q.transform(off);
            transform(leg,new Vector3f(off.x+k*.12f,off.y,off.z),q,new Vector3f(.18f,.95f,.9f),0);}
        s.angle=0;place(s);
    }
 }
 void place(Seesaw s){
    Quaternionf rot=new Quaternionf().rotationZ((float)s.angle);
    piece(s.plank,rot,-4f,-.1f,-.5f,8f,.14f,1f);
    piece(s.trim,rot,-4.02f,-.13f,-.52f,8.04f,.04f,1.04f);
    piece(s.postL,rot,-3.3f,.04f,-.06f,.12f,.55f,.12f);piece(s.gripL,rot,-3.3f,.5f,-.4f,.12f,.12f,.8f);
    piece(s.postR,rot,3.18f,.04f,-.06f,.12f,.55f,.12f);piece(s.gripR,rot,3.18f,.5f,-.4f,.12f,.12f,.8f);
 }
 /** A part of the seesaw, given by its corner and size in the board's own (untilted) frame. */
 void piece(BlockDisplay d,Quaternionf rot,float x,float y,float z,float sx,float sy,float sz){
    if(d==null||!d.isValid())return;
    Vector3f off=new Vector3f(x,y,z);rot.transform(off);
    transform(d,off,new Quaternionf(rot),new Vector3f(sx,sy,sz),3);
 }
 int end(Seesaw s,Location l){
    if(Math.abs(l.getZ()-s.cz-.5)>1.2||l.getY()<99.9||l.getY()>102)return -1;
    double dx=l.getX()-s.cx-.5;
    return dx<-1.8&&dx>-4.0?0:dx>1.8&&dx<4.0?1:-1;
 }
 void seesawTick(){
    for(Seesaw s:seesaws){
        if(s.plank==null||!s.plank.isValid())continue;
        List<Player> on0=new ArrayList<>(),on1=new ArrayList<>();
        for(Player p:h.users.keySet()){
            int e=end(s,p.getLocation());if(e<0)continue;
            double was=fallSpeed.getOrDefault(p.getUniqueId(),0.0); // fall distance last tick
            if(p.isOnGround()){
                (e==0?on0:on1).add(p);
                if(was>.5){
                    // landed hard on this end: fling everyone on the other end into the air
                    List<Player> other=e==0?on1:on0;
                    for(Player q:h.users.keySet())if(q!=p&&end(s,q.getLocation())==1-e&&q.isOnGround()){
                        q.setVelocity(q.getVelocity().setY(Math.min(1.35,.7+was*.35)));
                        q.spawnParticle(Particle.CLOUD,q.getLocation(),8,.3,.1,.3,.05);
                    }
                    h.w.playSound(p.getLocation(),Sound.BLOCK_WOODEN_TRAPDOOR_CLOSE,1,.7f);
                    s.target=e==0?.07:-.07;s.tiltUntil=h.t+16;
                }
            }
        }
        if(h.t>s.tiltUntil)s.target=!on0.isEmpty()&&on1.isEmpty()?.07:on0.isEmpty()&&!on1.isEmpty()?-.07:on0.isEmpty()?0:s.target;
        double before=s.angle;s.angle+=(s.target-s.angle)*.4;
        if(Math.abs(before-s.angle)>.004&&h.t%2==0)place(s);
    }
    for(Player p:h.users.keySet())fallSpeed.put(p.getUniqueId(),(double)p.getFallDistance());
 }
 boolean seat(Player p,Entity e){return false;}

 // ================================================================== Bowling (lanes run south along z)
 static final int[] LANES={49,58};
 static final int FOUL=-36,PINZ=-25,FRAMES=5,BACK=-20;
 final class Lane {
    final int x;final BlockDisplay[] pins=new BlockDisplay[10];final ItemDisplay[] pinShows=new ItemDisplay[10];final boolean[] down=new boolean[10];
    final double[][] pinPos=new double[10][2];final double[][] pinVel=new double[10][2];
    ItemDisplay ball;double bx,bz,vx,vz,curve;boolean rolling;int settle;
    UUID owner;int last,up=10;final List<Integer> rolls=new ArrayList<>();TextDisplay board;
    Lane(int x){this.x=x;}
 }
 final List<Lane> lanes=new ArrayList<>();
 static double[] pinHome(int i){int r=i<1?0:i<3?1:i<6?2:3;int first=r*(r+1)/2,k=i-first;return new double[]{(k-r/2.0)*1.05,PINZ+r*1.0};}
 /** A proper little bowling alley: a glowing "stand here" box on the approach, a clean red foul line,
  *  maple lanes with aiming arrows, black gutters, light-capped side walls, a lit pin deck and a neon arch. */
 void bowlBlocks(){
    for(int lane:LANES){
        for(int z=FOUL-5;z<=BACK+2;z++)for(int dx=-4;dx<=4;dx++){
            int x=lane+dx,ax=Math.abs(dx);
            for(int y=0;y<=8;y++)b(x,y,z,AIR);
            Material m;
            if(z<FOUL){                                                     // approach
                boolean box=z>=FOUL-3&&z<=FOUL-1&&ax<=2,edge=box&&(ax==2||z==FOUL-3||z==FOUL-1);
                m=box?(edge?LIME_CONCRETE:LIME_STAINED_GLASS):ax==4?SMOOTH_QUARTZ:Math.floorMod(x+z,2)==0?BIRCH_PLANKS:STRIPPED_BIRCH_WOOD;
                if(box&&!edge)b(x,-2,z,VERDANT_FROGLIGHT);
            }else if(z==FOUL)m=ax<=2?RED_CONCRETE:ax==3?BLACK_CONCRETE:SMOOTH_QUARTZ;   // a clean red foul line
            else if(z<=BACK){
                if(ax==4)m=SMOOTH_QUARTZ;else if(ax==3)m=z>=PINZ-1?SMOOTH_QUARTZ:BLACK_CONCRETE;
                else m=z>=PINZ-1?SMOOTH_QUARTZ:BIRCH_PLANKS;
                if(ax<=2&&z==FOUL+5&&(dx+2)%2==0)m=ORANGE_TERRACOTTA;            // aiming arrows
                if(ax<=1&&z==FOUL+6&&dx==0)m=ORANGE_TERRACOTTA;
            }else m=BLACK_CONCRETE;
            b(x,-1,z,m);
            if(ax==4&&z>=FOUL&&z<=BACK){b(x,0,z,WHITE_STAINED_GLASS);if(Math.floorMod(z,3)==0)b(x,1,z,PEARLESCENT_FROGLIGHT);}
        }
        // pin deck back wall with neon lights, and a neon arch over the lane
        for(int dx=-4;dx<=4;dx++){for(int y=0;y<=3;y++)b(lane+dx,y,BACK+1,y==0?BLACK_CONCRETE:BLACK_STAINED_GLASS);b(lane+dx,4,BACK+1,MAGENTA_CONCRETE);b(lane+dx,5,BACK+1,dx%2==0?PEARLESCENT_FROGLIGHT:MAGENTA_CONCRETE);}
        for(int k=0;k<=16;k++){double a=Math.PI*k/16;int x=lane+(int)Math.round(Math.cos(a)*4.4),y=(int)Math.round(Math.sin(a)*5.5);
            b(x,y,FOUL+2,k%2==0?MAGENTA_STAINED_GLASS:LIGHT_BLUE_STAINED_GLASS);if(k==0||k==16)for(int yy=0;yy<y;yy++)b(x,yy,FOUL+2,WHITE_CONCRETE);}
        // ball return beside the approach
        for(int z=FOUL-5;z<=FOUL-2;z++)b(lane-4,0,z,z==FOUL-5||z==FOUL-2?PURPLE_CONCRETE:SMOOTH_QUARTZ_SLAB);
    }
 }
 void bowlDecor(){
    lanes.clear();
    for(int x:LANES){
        Lane L=new Lane(x);lanes.add(L);
        for(int i=0;i<10;i++){final int n=i;L.pinShows[i]=h.w.spawn(raw(0,0,0),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(Brawl.model(WHITE_CANDLE,"bowling_pin"));e.setTeleportDuration(1);e.setBrightness(new Display.Brightness(15,15));});parts.add(L.pinShows[i]);}
        L.board=label(x,8.2,BACK+.5,"",2.2f);L.board.setLineWidth(200);L.board.setDisplayWidth(10);L.board.setDisplayHeight(8);
        label(x,1.6,FOUL-2,"§a§l▼ STAND HERE ▼\n§fyou'll hold a ball • aim • right-click to roll",.8f);
        for(int k=0;k<3;k++){final Material c=new Material[]{PURPLE_CONCRETE,BLUE_CONCRETE,RED_CONCRETE}[k];
            ItemDisplay rb=h.w.spawn(raw(x-3.5,.75,FOUL-4.4+k*.9),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(Brawl.model(c,"bowling_ball"));e.setBrightness(new Display.Brightness(15,15));});
            var tr=rb.getTransformation();tr.getScale().set(.55f);rb.setTransformation(tr);parts.add(rb);}
        rack(L);boardText(L);
    }
 }
 void rack(Lane L){
    L.up=10;
    for(int i=0;i<10;i++){double[] p=pinHome(i);L.pinPos[i][0]=L.x+.5+p[0];L.pinPos[i][1]=p[1]+.5;L.pinVel[i][0]=0;L.pinVel[i][1]=0;L.down[i]=false;drawPin(L,i,0);}
 }
 void drawPin(Lane L,int i,float tilt){
    ItemDisplay d=L.pinShows[i];if(d==null||!d.isValid())return;
    d.teleport(raw(L.pinPos[i][0],tilt>0?.15:.5,L.pinPos[i][1]));
    Quaternionf rot=new Quaternionf().rotationXYZ(tilt*(i%2==0?1:-1),i*.7f,tilt*.6f);
    transform(d,new Vector3f(),rot,new Vector3f(1f,1f,1f),2);
 }
 Lane laneAt(Location l){
    double x=lx(l),z=lz(l);
    for(Lane L:lanes)if(Math.abs(x-L.x-.5)<=2.7&&z>=FOUL-3&&z<=FOUL+.3)return L;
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
        L.ball=h.w.spawn(raw(L.bx,.3,L.bz),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(Brawl.model(PURPLE_CONCRETE,"bowling_ball"));e.setTeleportDuration(1);e.setBrightness(new Display.Brightness(15,15));});
        var tr=L.ball.getTransformation();tr.getScale().set(.7f);L.ball.setTransformation(tr);parts.add(L.ball);
    }
    ItemDisplay hd=held.remove(p.getUniqueId());if(hd!=null)hd.remove();
    L.rolling=true;L.settle=0;
    h.w.playSound(p.getLocation(),Sound.ENTITY_MINECART_RIDING,.5f,1.6f);
    return true;
 }
 final Map<UUID,ItemDisplay> held=new HashMap<>();
 /** Step into a lane's approach and you hold a ball in front of you, with a dotted aim line down the lane. */
 void holdTick(){
    for(Player p:h.users.keySet()){
        Lane L=laneAt(p.getLocation());
        boolean mine=L!=null&&!L.rolling&&(L.owner==null||L.owner.equals(p.getUniqueId())||h.t-L.last>=1200||Bukkit.getPlayer(L.owner)==null);
        ItemDisplay d=held.get(p.getUniqueId());
        if(!mine){if(d!=null){d.remove();held.remove(p.getUniqueId());}if(L!=null&&!L.rolling&&h.t%20==0)h.toast(p,"§7This lane is in use • try the other one");continue;}
        if(d==null||!d.isValid()){
            d=h.w.spawn(p.getLocation(),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(Brawl.model(PURPLE_CONCRETE,"bowling_ball"));e.setTeleportDuration(1);e.setBrightness(new Display.Brightness(15,15));});
            var tr=d.getTransformation();tr.getScale().set(.6f);d.setTransformation(tr);held.put(p.getUniqueId(),d);parts.add(d);
            h.toast(p,"§a🎳 You picked up a ball • face the pins and right-click to roll");
        }
        Location l=p.getLocation();double yaw=Math.toRadians(l.getYaw());
        d.teleport(l.clone().add(-Math.sin(yaw)*.45,.35,Math.cos(yaw)*.45));
        if(h.t%4==0){
            double dx=-Math.sin(yaw),dz=Math.cos(yaw);if(dz<.3)continue;
            double ang=Math.max(-.16,Math.min(.16,Math.atan2(dx,dz))),sx=Math.max(L.x+.5-2.2,Math.min(L.x+.5+2.2,l.getX()));
            for(double t=1;t<=11;t+=1.2)p.spawnParticle(Particle.DUST,raw(sx+Math.sin(ang)*t,.08,FOUL+.6+Math.cos(ang)*t),1,0,0,0,0,new Particle.DustOptions(Color.fromRGB(255,230,90),.8f));
            p.sendActionBar(net.kyori.adventure.text.Component.text("§a🎳 Aim with your mouse • §eright-click§a to roll • §7sprint for a faster ball"));
        }
    }
    for(UUID id:new ArrayList<>(held.keySet()))if(Bukkit.getPlayer(id)==null){held.remove(id).remove();}
 }
 void bowlTick(){
    holdTick();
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
            if(L.ball!=null){L.ball.teleport(raw(L.bx,.3,L.bz));
                var tr=L.ball.getTransformation();tr.getLeftRotation().rotateX(-(float)(L.vz*2.6));L.ball.setInterpolationDelay(0);L.ball.setInterpolationDuration(1);L.ball.setTransformation(tr);}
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
        if(strike||spare)flashLane(L);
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
 void flashLane(Lane L){
    for(int k=0;k<8;k++){final int n=k;Bukkit.getScheduler().runTaskLater(h,()->{
        for(int dx=-4;dx<=4;dx++)b(L.x+dx,5,BACK+1,RAINBOW[(n+dx+9)%RAINBOW.length]);
        h.w.spawnParticle(Particle.FIREWORK,raw(L.x+.5,3,PINZ+1),25,2,1,1,.15);
        if(n==7)for(int dx=-4;dx<=4;dx++)b(L.x+dx,5,BACK+1,dx%2==0?PEARLESCENT_FROGLIGHT:MAGENTA_CONCRETE);
    },k*4L);}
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
    StringBuilder s=new StringBuilder("§d§l🎳 LANE "+(lanes.indexOf(L)+1)+"\n");
    if(p==null&&L.rolls.isEmpty())s.append("§fStep into the §agreen box§f to pick up a ball\n§fface the pins • §eright-click§f to roll");
    else{
        s.append("§b§l").append(p==null?"":p.getName()).append("\n");
        // one box per frame: X strike, / spare, numbers otherwise
        List<String> marks=new ArrayList<>();int i=0;
        for(int f=0;f<FRAMES;f++){
            if(i>=L.rolls.size()){marks.add("§8  ");continue;}
            int a=L.rolls.get(i);
            if(a==10&&f<FRAMES-1){marks.add("§6X ");i++;continue;}
            String m=(a==10?"§6X":"§f"+a);
            if(i+1<L.rolls.size()){int b2=L.rolls.get(i+1);m+=(a+b2==10&&a!=10?"§b/":b2==10?"§6X":"§f"+b2);i+=2;
                if(f==FRAMES-1&&i<L.rolls.size()){int c=L.rolls.get(i);m+=c==10?"§6X":"§f"+c;i++;}}
            else{m+="§8·";i++;}
            marks.add(m);
        }
        s.append("§7│ ");for(String m:marks)s.append(m).append(" §7│ ");
        s.append("\n§7Frame §f").append(Math.min(FRAMES,fr[0]+1)).append("/").append(FRAMES).append("   §6§lScore ").append(total(L.rolls));
    }
    L.board.setText(s.toString());
 }

 // ================================================================== Mega Pinball (west lawn: ball rolls south toward the raised deck)
 // Table in world x/z. Gravity pulls toward +z (the deck). Plunger lane on the right (x 25..27).
 static final double TL=2,TR=28,TT=-68,DRAIN=-36.6,BR=.35;
 static final double PCX=13,PB=-36;
 static final double LANE=24.5;
 static final double FLEN=4.0,FPZ=-42,LPX=8.7,RPX=17.8,REST=Math.toRadians(25),UP=Math.toRadians(-32);
 static final double[][] BUMP={{13.5,-58.5,.78},{10.5,-54.5,.78},{16.5,-54.5,.78},{6.5,-62.5,.7},{19.5,-62.5,.7}};
 static final double[][] WALLS={ // x1,z1,x2,z2,radius,kick
    {LANE,-36.5,LANE,-60.5,.55,0},
    {28,-62,25,-67.6,.3,0},{25,-67.6,20,-68.6,.3,0},
    {2,-62.5,6,-68.4,.3,0},
    // short inlane guides with a post on top: outside them is an outlane where the ball can slip past and drain
    {4.0,-47.0,LPX-.3,FPZ-.3,.3,0},{4.0,-47.0,4.0,-50.2,.3,0},
    {22.6,-47.0,RPX+.3,FPZ-.3,.3,0},{22.6,-47.0,22.6,-50.2,.3,0},
    {6.4,-53,8.4,-48.2,.35,1},{20.1,-53,18.1,-48.2,.35,1}};
 static final double[] ROLL={9,13,17};
 static final double[][] TARGETS={{22.5,-57.5},{22.5,-55.5},{22.5,-53.5}};   // drop targets on the right
 static final double SAUCER_X=5.5,SAUCER_Z=-55.5;                            // star saucer on the left
 final boolean[] dropped=new boolean[3];boolean jackpot,extraGiven;int jackpotUntil,saucerUntil=-1,resetTargetsAt=-1;
 TextDisplay nameBoard,bigText,modeText,signLabel,padLabel;ItemDisplay bigIcon;int bigUntil;
 final class Flip{final double px;final boolean left;double ang,om;int pressed=-99;BlockDisplay d;double shown=99;
    Flip(double px,boolean left){this.px=px;this.left=left;ang=rest();}
    double rest(){return left?REST:Math.PI-REST;}
    double up(){return left?UP:Math.PI-UP;}}
 final Flip fl=new Flip(LPX,true),fr=new Flip(RPX,false);
 ItemDisplay ball,star;BlockDisplay plunger;TextDisplay pinBoard,backglass;
 double px,pz,pvx,pvz;boolean live,inPlay;int balls,score,mult=1,pinIdle,charge,chargeAt=-99,saveUntil,lastHit=-99,combo;UUID pinOwner;
 final boolean[] lit=new boolean[3];
 final List<int[]> tiles=new ArrayList<>();
 final List<TextDisplay> pops=new ArrayList<>();final Map<TextDisplay,Integer> popAge=new HashMap<>();
 static final Material[] RAINBOW={RED_CONCRETE,ORANGE_CONCRETE,YELLOW_CONCRETE,LIME_CONCRETE,LIGHT_BLUE_CONCRETE,BLUE_CONCRETE,PURPLE_CONCRETE,MAGENTA_CONCRETE,PINK_CONCRETE};
 boolean pinArea(Location l){return l.getWorld()==h.w&&l.getX()>-6&&l.getX()<36&&l.getZ()>-76&&l.getZ()<-26&&l.getY()<125;}
 void pinBlocks(){
    for(int x=-6;x<=35;x++)for(int z=-77;z<=-29;z++){for(int y=0;y<=24;y++)b(x,y,z,AIR);b(x,-1,z,GRASS_BLOCK);}
    tiles.clear();
    for(int x=1;x<=28;x++)for(int z=-69;z<=-36;z++){
        boolean wall=x==1||x==28||z==-69;
        if(wall){b(x,-1,z,PURPLE_CONCRETE);b(x,0,z,z==-69||Math.floorMod(z,3)==0?MAGENTA_STAINED_GLASS:PURPLE_STAINED_GLASS);if(Math.floorMod(z,4)==0||z==-69&&x%4==0)b(x,1,z,"minecraft:end_rod[facing=up]");continue;}
        {double rr=Math.hypot(x+.5-13.5,z+.5+52);int k=Math.floorMod((int)(rr*.4),6);b(x,-1,z,k<4?THEMES[0][k%2]:THEMES[0][4]);}   // calm resting rings, no checkerboard
    }
    // glowing chase tiles: two arrows up the middle and rings around the bumpers
    for(int z=-50;z>=-66;z--)for(int dx=-1;dx<=1;dx++){int x=13+dx;if(Math.abs(dx)<=(Math.floorMod(-z,3)==0?1:0)){tiles.add(new int[]{x,z});}}
    for(double[] c:BUMP)for(int k=0;k<12;k++){double a=k*Math.PI/6;int x=(int)Math.floor(c[0]+Math.cos(a)*1.9),z=(int)Math.floor(c[1]+Math.sin(a)*1.9);tiles.add(new int[]{x,z});}
    for(int z=-38;z>=-58;z-=2)tiles.add(new int[]{26,z});
    for(double r:ROLL)for(int z=-67;z<=-65;z++)tiles.add(new int[]{(int)r,z});
    for(int[] t:tiles)b(t[0],-1,t[1],LIGHT_BLUE_CONCRETE);
    for(double[] c:BUMP){int x=(int)Math.floor(c[0]),z=(int)Math.floor(c[1]);b(x,0,z,OCHRE_FROGLIGHT);}
    for(int z=-60;z<=-37;z++)b((int)LANE,0,z,PURPLE_STAINED_GLASS);
    for(double[] t:TARGETS)b((int)t[0],0,(int)Math.floor(t[1]),RED_CONCRETE);
    for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)if(dx!=0||dz!=0)tiles.add(new int[]{(int)SAUCER_X+dx,(int)Math.floor(SAUCER_Z)+dz});
    b((int)SAUCER_X,-1,(int)Math.floor(SAUCER_Z),"minecraft:black_concrete");b((int)SAUCER_X,-2,(int)Math.floor(SAUCER_Z),SEA_LANTERN);
    
    // the raised viewing deck with a glass rail and stairs from the lawn
    // The deck juts over the bottom of the table like a real pinball apron, so the flippers sit right below you.
    for(int x=5;x<=22;x++){for(int z=-39;z<=-31;z++)for(int y=0;y<=4;y++)b(x,y,z,y==4?(Math.floorMod(x+z,2)==0?PINK_CONCRETE:WHITE_CONCRETE):z==-39?MAGENTA_CONCRETE:QUARTZ_BRICKS);
        b(x,5,-39,"minecraft:magenta_stained_glass_pane[east="+(x<22)+",west="+(x>5)+",north=false,south=false,waterlogged=false]");}
    for(int x=12;x<=15;x++)for(int z=-39;z<=-38;z++)b(x,4,z,VERDANT_FROGLIGHT);   // the glowing play pad
    for(int k=0;k<4;k++)for(int x=11;x<=16;x++){b(x,k,-27-k,"minecraft:quartz_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]");for(int yy=0;yy<k;yy++)b(x,yy,-27-k,QUARTZ_BRICKS);}
    for(int x:new int[]{5,22})for(int z=-39;z<=-32;z++)b(x,5,z,"minecraft:magenta_stained_glass_pane[north="+(z>-39)+",south=true,east="+(z==-39&&x==5)+",west="+(z==-39&&x==22)+",waterlogged=false]");
    for(int x:new int[]{5,22})for(int y=5;y<=8;y++)b(x,y,-31,y==8?PEARLESCENT_FROGLIGHT:CHERRY_FENCE);
    // the backglass tower behind the table
    for(int x=4;x<=25;x++)for(int y=0;y<=11;y++){boolean edge=x==4||x==25||y==0||y==11;b(x,y,-71,edge?(Math.floorMod(x+y,2)==0?MAGENTA_CONCRETE:PURPLE_CONCRETE):BLACK_CONCRETE);if(edge)b(x,y,-70,Math.floorMod(x+y,3)==0?PEARLESCENT_FROGLIGHT:AIR);}
    // garden around it: hedges, flowers and lamps
    for(int x=-2;x<=31;x++)for(int z=-74;z<=-28;z++){
        if(x>=0&&x<=29&&z>=-72&&z<=-30)continue;
        b(x,-1,z,MOSS_BLOCK);int n=Wilds.hash(x,z*5);
        b(x,0,z,n%4==0?FLOWERING_AZALEA:n%4==1?AZALEA:n%4==2?new Material[]{PINK_TULIP,ALLIUM,CORNFLOWER,OXEYE_DAISY}[n/4%4]:AIR);
    }
    // mascot stages in the four corners and bleachers for the crowd along both sides
    for(int[] m:MASCOT_SPOTS)for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){for(int y=0;y<m[1];y++)b(m[0]+dx,y,m[2]+dz,y==m[1]-1?(dx==0&&dz==0?PEARLESCENT_FROGLIGHT:MAGENTA_CONCRETE):QUARTZ_PILLAR);}
    for(int z=-67;z<=-38;z++){b(0,-1,z,MOSS_BLOCK);b(0,0,z,"minecraft:quartz_slab[type=top,waterlogged=false]");b(-1,0,z,QUARTZ_BLOCK);b(-1,1,z,"minecraft:quartz_slab[type=bottom,waterlogged=false]");b(-2,0,z,AIR);
        b(29,0,z,"minecraft:quartz_slab[type=top,waterlogged=false]");b(30,0,z,QUARTZ_BLOCK);b(30,1,z,"minecraft:quartz_slab[type=bottom,waterlogged=false]");b(31,0,z,AIR);}
    // spotlight towers behind the backglass
    for(int x:new int[]{-3,32}){for(int y=0;y<=9;y++)b(x,y,-74,y%3==2?SEA_LANTERN:BLACK_CONCRETE);b(x,10,-74,"minecraft:end_rod[facing=up]");}
 }
 final List<Entity> pinParts=new ArrayList<>();
 void pinDecor(){
    for(Entity e:pinParts)e.remove();parts.removeAll(pinParts);pinParts.clear();for(Orb o:orbs)o.d=null;orbs.clear();
    int from=parts.size();
    fl.d=block(raw(fl.px,.05,FPZ),YELLOW_CONCRETE);fr.d=block(raw(fr.px,.05,FPZ),YELLOW_CONCRETE);
    for(Flip f:new Flip[]{fl,fr}){f.d.setDisplayWidth(10);f.d.setDisplayHeight(2);f.ang=f.rest();f.om=0;f.shown=99;}
    for(double[] g:WALLS){if(g[0]==LANE)continue;BlockDisplay d=block(raw(g[0],.05,g[1]),g[5]==1?LIME_CONCRETE:PINK_CONCRETE);d.setDisplayWidth(10);d.setDisplayHeight(2);
        bar(d,Math.atan2(g[3]-g[1],g[2]-g[0]),Math.hypot(g[2]-g[0],g[3]-g[1]),0,.4f);}
    plunger=block(raw(26.2,.1,-36.6),RED_CONCRETE);transform(plunger,new Vector3f(),new Quaternionf(),new Vector3f(.6f,.5f,.6f),1);
    // the backglass is a real dot-matrix style screen: score on top, the story's scenes in the middle, the mode at the bottom
    star=null;
    backglass=screen(15,8.7,3.0f);bigText=screen(15,4.6,2.6f);modeText=screen(15,1.35,1.25f);
    bigIcon=h.w.spawn(raw(15,6.6,-69.6),ItemDisplay.class,e->{e.setPersistent(false);e.setBrightness(new Display.Brightness(15,15));e.setTeleportDuration(2);e.setItemStack(new ItemStack(AIR));});
    {var tr=bigIcon.getTransformation();tr.getScale().set(2.4f);bigIcon.setTransformation(tr);bigIcon.setDisplayWidth(8);bigIcon.setDisplayHeight(8);parts.add(bigIcon);}
    pinBoard=null;
    signLabel=label(PCX,9.6,-28,"§b§l⚡ MEGA PINBALL ⚡\n§fStep on the green pad and right-click to play",1.1f);
    // the glass ramp on its posts
    for(int k=0;k+1<RAMP.length;k++){double[] a=RAMP[k],b2=RAMP[k+1];
        Vector3f dir=new Vector3f((float)(b2[0]-a[0]),(float)(b2[1]-a[1]),(float)(b2[2]-a[2]));float len=dir.length();dir.normalize();
        Quaternionf q=new Quaternionf().rotationTo(new Vector3f(1,0,0),dir);
        BlockDisplay deck=block(raw(a[0],a[1],a[2]),LIGHT_BLUE_STAINED_GLASS);deck.setDisplayWidth(8);deck.setDisplayHeight(6);
        transform(deck,q.transform(new Vector3f(0,-.06f,-.45f)),new Quaternionf(q),new Vector3f(len+.05f,.08f,.9f),0);
        for(int side:new int[]{-1,1}){BlockDisplay rail=block(raw(a[0],a[1],a[2]),side<0?MAGENTA_CONCRETE:CYAN_CONCRETE);rail.setDisplayWidth(8);rail.setDisplayHeight(6);
            transform(rail,q.transform(new Vector3f(0,.02f,side*.45f-.03f)),new Quaternionf(q),new Vector3f(len+.05f,.12f,.06f),0);}
        if(a[1]>.6){BlockDisplay post=block(raw(a[0],0,a[2]),WHITE_CONCRETE);transform(post,new Vector3f(-.06f,0,-.06f),new Quaternionf(),new Vector3f(.12f,(float)a[1],.12f),0);}
    }
    label(9.4,1.4,-61,"§6§lRAMP §f▲",.7f);
    for(int k=0;k+1<RAIL.length;k++){double[] a=RAIL[k],b2=RAIL[k+1];
        Vector3f dir=new Vector3f((float)(b2[0]-a[0]),(float)(b2[1]-a[1]),(float)(b2[2]-a[2]));float len=dir.length();dir.normalize();
        Quaternionf q=new Quaternionf().rotationTo(new Vector3f(1,0,0),dir);
        for(int side:new int[]{-1,1}){BlockDisplay wire=block(raw(a[0],a[1],a[2]),IRON_BLOCK);wire.setDisplayWidth(8);wire.setDisplayHeight(6);
            transform(wire,q.transform(new Vector3f(0,-.05f,side*.28f-.03f)),new Quaternionf(q),new Vector3f(len+.05f,.06f,.06f),0);}
        if(a[1]>.6){BlockDisplay post=block(raw(a[0],0,a[2]),GRAY_CONCRETE);transform(post,new Vector3f(-.04f,0,-.04f),new Quaternionf(),new Vector3f(.08f,(float)a[1],.08f),0);}
    }
    label(22,1.3,-64.5,"§b§lRAIL §f▲",.65f);
    label(HOLE_X-.5,1.1,HOLE_Z,"§6§l🐰 BURROW",.65f);
    for(int k=0;k<8;k++){double a=k*Math.PI/4;BlockDisplay rim=block(raw(HOLE_X+Math.cos(a)*.62,.0,HOLE_Z+Math.sin(a)*.62),BROWN_CONCRETE);transform(rim,new Vector3f(-.12f,0,-.12f),new Quaternionf(),new Vector3f(.24f,.12f,.24f),0);}
    BlockDisplay pit=block(raw(HOLE_X,0,HOLE_Z),BLACK_CONCRETE);transform(pit,new Vector3f(-.45f,0,-.45f),new Quaternionf(),new Vector3f(.9f,.02f,.9f),0);
    BlockDisplay kick=block(raw(VUK_X,0,VUK_Z),GRAY_CONCRETE);transform(kick,new Vector3f(-.35f,0,-.35f),new Quaternionf(),new Vector3f(.7f,.04f,.7f),0);
    for(double[] g:EGG_WALLS){BlockDisplay w=block(raw(g[0],.05,g[1]),LIGHT_BLUE_STAINED_GLASS);bar(w,Math.atan2(g[3]-g[1],g[2]-g[0]),Math.hypot(g[2]-g[0],g[3]-g[1]),0,.12f);}
    egg=h.w.spawn(raw(EGG_X,.35,eggZ),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(new ItemStack(EGG));e.setTeleportDuration(1);e.setBrightness(new Display.Brightness(15,15));});
    {var tr=egg.getTransformation();tr.getScale().set(.9f);egg.setTransformation(tr);parts.add(egg);}
    label(EGG_X-.5,1.2,-64.6,"§e§l🥚",.8f);
    bunny=h.bots.spawn(new Location(h.w,HOLE_X,98.7,HOLE_Z),"","RABBIT",1,new int[]{-1,-1,-1,-1,-1},1.3f);bunny.setCustomNameVisible(false);parts.add(bunny);
    spinner=block(raw(SPIN_X0,0,SPIN_Z),YELLOW_CONCRETE);spinner.setDisplayWidth(4);spinner.setDisplayHeight(3);
    transform(spinner,new Vector3f(0,0,-.02f),new Quaternionf(),new Vector3f((float)(SPIN_X1-SPIN_X0),1f,.04f),0);
    for(double x:new double[]{SPIN_X0,SPIN_X1}){BlockDisplay pst=block(raw(x,0,SPIN_Z),WHITE_CONCRETE);transform(pst,new Vector3f(-.05f,0,-.05f),new Quaternionf(),new Vector3f(.1f,1.15f,.1f),0);}
    padLabel=label(PADX-.5,6.4,PADZ,"§a§l▼ PLAY HERE ▼",.7f);
    mascots();
    live=false;pinOwner=null;charge=0;flippers(true);pinText();
    pinParts.addAll(parts.subList(from,parts.size()));
 }
 TextDisplay screen(double x,double y,float scale){
    TextDisplay t=h.w.spawn(raw(x,y+100-100,-69.9),TextDisplay.class,e->{e.setPersistent(false);e.setBillboard(Display.Billboard.FIXED);e.setBrightness(new Display.Brightness(15,15));
        e.setBackgroundColor(Color.fromARGB(0,0,0,0));e.setShadowed(true);e.setAlignment(TextDisplay.TextAlignment.CENTER);e.setLineWidth(400);});
    Location l=t.getLocation();l.setYaw(0);t.teleport(l);
    var tr=t.getTransformation();tr.getScale().set(scale);t.setTransformation(tr);t.setDisplayWidth(30);t.setDisplayHeight(8);parts.add(t);return t;
 }
 // ------------------------------------------------------------ the story: five chapters, each lights one shot
 static final int[][] CH_ARROW={{19,20,-58,-54},{20,21,-59,-58},{21,22,-62,-61},{11,12,-60,-59},{6,7,-54,-53}};
 static final String[][] CHAPTERS={
    {"WAKE THE FOREST","knock down all 3 red targets","targets"},
    {"DOWN THE BURROW","sink the ball in the rabbit burrow","burrow"},
    {"RIDE THE RAIL","shoot the top-right rail","rail"},
    {"CRACK THE EGG","knock the egg into its target","egg"},
    {"STAR PARTY","shoot the star saucer for MULTIBALL","saucer"}};
 int chapter,level=1;
 void story(String shot){
    if(!CHAPTERS[chapter][2].equals(shot))return;
    int prize=5000*level;score+=prize*mult;
    String done=CHAPTERS[chapter][0];
    if(chapter==4&&!multiball)startMultiball();
    chapter=(chapter+1)%CHAPTERS.length;if(chapter==0)level++;
    big("§6§l★ "+done+" ★\n§f+"+String.format("%,d",prize*mult),NETHER_STAR);
    scene(new String[]{"party","dig","rail","hatch","party"}[(chapter+4)%5],70);
    fanfare("§6§lCHAPTER COMPLETE");pinText();
 }
 // ------------------------------------------------------------ little movies on the screen (animal actors)
 final List<ItemDisplay> actors=new ArrayList<>();String scene="";int sceneAt,sceneUntil;
 ItemStack pal(String kind,int tone,String pose){
    ItemStack it=new ItemStack(PAPER);var meta=it.getItemMeta();meta.setItemModel(new NamespacedKey("petcraft","pal_"+kind));
    var data=meta.getCustomModelDataComponent();data.setStrings(List.of(String.valueOf(tone),pose,"","","","",""));meta.setCustomModelDataComponent(data);it.setItemMeta(meta);return it;
 }
 ItemDisplay actor(String kind,int tone,double x,double y,float scale){
    ItemDisplay d=h.w.spawn(raw(x,y,-69.55),ItemDisplay.class,e->{e.setPersistent(false);e.setTeleportDuration(2);e.setBrightness(new Display.Brightness(15,15));
        e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);});
    d.setItemStack(pal(kind,tone,"stand"));
    var tr=d.getTransformation();tr.getScale().set(scale);tr.getRightRotation().rotationY((float)Math.PI);d.setTransformation(tr);
    actors.add(d);parts.add(d);pinParts.add(d);return d;
 }
 void scene(String name,int ticks){
    for(ItemDisplay a:actors)a.remove();actors.clear();
    scene=name;sceneAt=h.t;sceneUntil=h.t+ticks;
    switch(name){
        case "attract"->{String[] k={"fox","rabbit","frog","cat","pig","chicken"};for(int i=0;i<k.length;i++)actor(k[i],i%3,6+i*3.2,2.4,1.5f);}
        case "dig"->{actor("rabbit",0,15,1.2,2.2f);}
        case "rail"->{actor("fox",0,5,3.2,1.8f);}
        case "hatch"->{actor("chicken",0,15,1.0,.4f);}
        case "party"->{actor("fox",0,9,2.2,1.7f);actor("rabbit",1,15,2.2,1.7f);actor("frog",2,21,2.2,1.7f);}
        case "sad"->{actor("cat",3,15,2.2,2f);}
        case "launch"->{actor("rabbit",0,6,2.0,1.6f);}
        default->{}
    }
 }
 void sceneTick(){
    if(actors.isEmpty())return;
    int t=h.t-sceneAt;
    if(h.t>sceneUntil&&!scene.equals("attract")){for(ItemDisplay a:actors)a.remove();actors.clear();if(orbs.isEmpty())scene("attract",999999);return;}
    for(int i=0;i<actors.size();i++){ItemDisplay a=actors.get(i);if(!a.isValid())continue;
        Location l=a.getLocation();String pose="stand";
        switch(scene){
            case "attract"->{double x=5.5+Math.floorMod((int)(i*3.2*10+t*.6),190)/10.0;l.setX(x);l.setY(102.4+Math.abs(Math.sin(t*.15+i))*.4);l.setYaw(-90);pose=(t/4+i)%2==0?"stepL":"stepR";}
            case "dig"->{double up=Math.min(1,t/12.0);l.setY(100.4+up*2.2+(t>20?Math.abs(Math.sin(t*.4))*.5:0));l.setYaw(0);pose=t>20?"jump":"stand";
                if(t%4==0)h.w.spawnParticle(Particle.BLOCK,raw(15,2.4,-69.4),6,.6,.2,.05,0,Material.ROOTED_DIRT.createBlockData());}
            case "rail"->{l.setX(5+t*.3);l.setY(103.2+Math.sin(t*.25)*.6);l.setYaw(-90);pose=(t/3)%2==0?"runL":"runR";
                if(t%2==0)h.w.spawnParticle(Particle.ELECTRIC_SPARK,l.clone().add(-.5,-.3,.1),2,.1,.1,0,.02);}
            case "hatch"->{float sc=(float)Math.min(2.2,.4+t*.04);var tr=a.getTransformation();tr.getScale().set(sc);a.setInterpolationDelay(0);a.setInterpolationDuration(2);a.setTransformation(tr);
                pose=t>30?"jump":"stand";l.setY(101+(t>30?Math.abs(Math.sin(t*.3))*.6:0));l.setYaw((float)(Math.sin(t*.2)*30));}
            case "party"->{l.setY(102.2+Math.abs(Math.sin(t*.35+i*1.3))*1.4);l.setYaw((float)((t*15+i*120)%360));pose="jump";
                if(t%6==i*2)h.w.spawnParticle(Particle.FIREWORK,l.clone().add(0,1.5,.2),6,.4,.4,.05,.08);}
            case "sad"->{pose=t<20?"stand":"sit";l.setYaw(0);}
            case "launch"->{l.setX(6+t*.35);l.setY(102+Math.abs(Math.sin(t*.4))*1.2);l.setYaw(-90);pose="jump";}
            default->{}
        }
        a.teleport(l);
        String kind=a.getItemStack().getItemMeta().getItemModel().getKey().replace("pal_","");
        if(t%2==0)a.setItemStack(pal(kind,i%3,pose));
    }
 }
 // ------------------------------------------------------------ the cabinet seat: you float above the deck looking down at the whole table
 ArmorStand cab;
 boolean inCab(Player p){return cab!=null&&cab.isValid()&&p.getVehicle()==cab;}
 void enterCab(Player p){
    Hop.Run r=h.users.get(p);if(r==null)return;h.stand(r);
    Location seat=new Location(h.w,PADX,111,-35.5,180,0);
    h.mountSeat(p,r,seat);cab=r.seat instanceof ArmorStand a?a:null;
    Location look=p.getLocation();look.setYaw(180);look.setPitch(38);p.setRotation(180,38);
    h.toast(p,"§a🎮 Right-click: plunger & right flipper • Left-click: left flipper • Sneak: nudge • F: leave");
 }
 void leaveCab(Player p){
    Hop.Run r=h.users.get(p);if(r==null)return;
    if(inCab(p)){h.stand(r);p.teleport(new Location(h.w,PADX,105,PADZ+1.5,180,20));}
    cab=null;
 }
 boolean playing(Player p){return p.getUniqueId().equals(pinOwner)&&h.t-pinIdle<600;}
 void bar(BlockDisplay d,double theta,double len,int lerp,float thick){
    Quaternionf rot=new Quaternionf().rotationY((float)-theta);
    Vector3f off=new Vector3f(0,0,-thick/2);rot.transform(off);
    transform(d,off,rot,new Vector3f((float)len,.35f,thick),lerp);
 }
 void flippers(boolean force){
    for(Flip f:new Flip[]{fl,fr}){if(f.d==null||!f.d.isValid())continue;
        if(!force&&Math.abs(f.shown-f.ang)<.01)continue;
        f.shown=f.ang;bar(f.d,f.ang,FLEN,1,.5f);}
 }
 // ------------------------------------------------------------ the play pad: where you stand to play
 static final double PADX=14.0,PADZ=-38.4;
 boolean atDeck(Location l){return l.getWorld()==h.w&&l.getX()>=5&&l.getX()<=23&&l.getZ()>=-39.5&&l.getZ()<=-30&&l.getY()>=104.5;}
 boolean owner(Player p){
    if(pinOwner!=null&&!pinOwner.equals(p.getUniqueId())&&Bukkit.getPlayer(pinOwner)!=null&&h.t-pinIdle<600){h.toast(p,"§7Someone's playing • watch the show!");return false;}
    if(pinOwner==null||!pinOwner.equals(p.getUniqueId())){pinOwner=p.getUniqueId();newGame();big("§b§lWELCOME\n§f§l"+p.getName(),NETHER_STAR);scene("launch",60);}
    if(!inCab(p))enterCab(p);
    return true;
 }
 /** Keep the player on the glowing play pad, looking down at the flippers. */
 void snap(Player p,boolean look){
    Location l=p.getLocation();
    if(!look&&Math.hypot(l.getX()-PADX,l.getZ()-PADZ)<1.3&&l.getY()>104.5)return;
    Location to=new Location(h.w,PADX,105,PADZ,look?180:l.getYaw(),look?42:l.getPitch());
    p.teleport(to);if(look)h.toast(p,"§a▶ You're on the play pad • the flippers are right below you");
 }
 // ------------------------------------------------------------ balls (multiball ready)
 final class Orb{double x,z,vx,vz;boolean inPlay,launched;int saucerUntil=-1,rampT=-1,saucerCd,burrowT=-1,burrowCd,railT=-1,popT=-1,orbitAt=-99;ItemDisplay d;
    Orb(double x,double z){this.x=x;this.z=z;}
    void show(double y){
        if(d==null||!d.isValid()){d=h.w.spawn(raw(x,.2,z),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(Brawl.model(IRON_BLOCK,"pinball"));e.setTeleportDuration(1);e.setBrightness(new Display.Brightness(15,15));});
            var tr=d.getTransformation();tr.getScale().set(.75f);d.setTransformation(tr);parts.add(d);pinParts.add(d);}
        d.teleport(raw(x,y,z));
    }
    void remove(){if(d!=null)d.remove();d=null;}}
 final List<Orb> orbs=new ArrayList<>();
 Orb serve(){for(Orb o:orbs)if(!o.launched)return o;Orb o=new Orb(26.5,-38);orbs.add(o);o.show(.2);return o;}
 // ---- feature state
 int ramps,spinLeft,skillLane=-1,skillUntil,firstLane=-1,dropsHit;boolean multiReady,multiball,kickLit=true,tilted;
 final List<Integer> nudges=new ArrayList<>();
 static final double[][] RAMP={{9.9,.2,-61},{8.6,1.6,-64.2},{6.2,3,-65.6},{3.6,3.2,-62.5},{3.2,2.7,-57},{3.4,1.6,-51.5},{5.6,.2,-46.4}};
 static final double SPIN_Z=-59,SPIN_X0=2.3,SPIN_X1=4.6;
 BlockDisplay spinner;double spinAng;
 boolean pinRight(Player p){
    if(!atDeck(p.getLocation())&&!inCab(p))return false;
    if(!owner(p))return true;
    pinIdle=h.t;
    Orb o=null;for(Orb q:orbs)if(!q.launched)o=q;
    if(o==null&&orbs.stream().noneMatch(q->q.launched)){if(balls<=0)newGame();o=serve();}
    if(o!=null){
        if(h.t-chargeAt>6)charge=0;
        charge=Math.min(24,charge+4);chargeAt=h.t;
        if(charge%8==0)h.w.playSound(raw(26,1,-37),Sound.BLOCK_NOTE_BLOCK_HAT,1,.6f+charge/30f);
        p.sendActionBar(net.kyori.adventure.text.Component.text("§dPlunger "+"§c"+"█".repeat(charge/3)+"§8"+"█".repeat(8-charge/3)+" §7let go to launch • aim for the §eblinking lane§7!"));
        return true;
    }
    if(!tilted){fr.pressed=h.t;flipSound();}
    return true;
 }
 boolean pinLeft(Player p){
    if(!atDeck(p.getLocation())&&!inCab(p)||!p.getUniqueId().equals(pinOwner)||orbs.stream().noneMatch(q->q.launched))return false;
    if(!tilted){fl.pressed=h.t;flipSound();}pinIdle=h.t;return true;
 }
 /** Sneak to nudge the table. Too many nudges in a row and it TILTS: flippers die until the ball drains. */
 void nudge(Player p){
    if(!p.getUniqueId().equals(pinOwner)||!atDeck(p.getLocation())&&!inCab(p)||tilted||orbs.stream().noneMatch(q->q.launched&&q.inPlay))return;
    nudges.removeIf(t->h.t-t>200);nudges.add(h.t);
    for(Orb o:orbs)if(o.launched&&o.rampT<0&&o.saucerUntil<0){o.vx+=(Math.random()<.5?-1:1)*.13;o.vz-=.07;}
    h.w.playSound(raw(13,1,-45),Sound.BLOCK_WOODEN_TRAPDOOR_CLOSE,1,.6f);
    if(nudges.size()==2)big("§e§lDANGER\n§fone more nudge = TILT",REDSTONE_TORCH);
    if(nudges.size()>=3){tilted=true;big("§c§l⚠ TILT ⚠\n§fflippers off until the ball drains",BARRIER);h.w.playSound(raw(13,2,-45),Sound.BLOCK_ANVIL_LAND,1,.6f);}
 }
 void newGame(){
    balls=3;score=0;mult=1;chapter=0;level=1;Arrays.fill(lit,false);extraGiven=false;jackpot=false;resetTargets();
    for(Orb o:orbs)o.remove();orbs.clear();eggHits=0;eggZ=-61.9;eggV=0;ramps=0;multiReady=false;multiball=false;kickLit=true;tilted=false;nudges.clear();dropsHit=0;
 }
 void resetTargets(){
    Arrays.fill(dropped,false);resetTargetsAt=-1;
    for(double[] t:TARGETS)b((int)t[0],0,(int)Math.floor(t[1]),RED_CONCRETE);
 }
 /** The big "hallucination" screen on the backglass: huge animated text and a spinning icon. */
 void big(String text,Material icon){
    bigUntil=h.t+50;cheer(50);
    if(bigText!=null&&bigText.isValid())bigText.setText(text);
    if(bigIcon!=null&&bigIcon.isValid())bigIcon.setItemStack(actors.isEmpty()?new ItemStack(icon):new ItemStack(AIR));
    h.w.playSound(raw(14,6,-69),Sound.BLOCK_BEACON_POWER_SELECT,1.5f,1.6f);
    for(int k=0;k<6;k++)h.w.spawnParticle(Particle.FIREWORK,raw(6+k*3.2,6+k%2*3,-69),15,.5,.5,.3,.12);
 }
 void flipSound(){h.w.playSound(raw(13,1,-41),Sound.BLOCK_PISTON_CONTRACT,.8f,1.9f);}
 void launch(Orb o){
    double power=.88+charge/24.0*.48;charge=0;
    o.launched=true;o.inPlay=false;o.x=26.5;o.z=-38;o.vx=0;o.vz=-power;saveUntil=h.t+200;
    if(orbs.stream().filter(q->q.launched).count()==1){skillLane=(int)(Math.random()*3);skillUntil=h.t+160;firstLane=-1;}
    h.w.playSound(raw(26,1,-37),Sound.BLOCK_PISTON_EXTEND,1.2f,1.2f);
    h.w.spawnParticle(Particle.FIREWORK,raw(26.5,.6,-38),12,.2,.1,.2,.08);
    live=true;pinText();
 }
 void startMultiball(){
    multiReady=false;multiball=true;ramps=0;
    big("§d§l✦ MULTIBALL ✦\n§fevery ramp is a JACKPOT!",END_CRYSTAL);fanfare("§d§lMULTIBALL!");
    for(int k=0;k<2;k++){Orb n=new Orb(SAUCER_X+.3,SAUCER_Z+.6);n.launched=true;n.inPlay=true;n.vx=.25+k*.2;n.vz=.15+k*.15;orbs.add(n);n.show(.2);}
    saveUntil=h.t+300;
 }
 void pinTick(){
    Player owner=pinOwner==null?null:Bukkit.getPlayer(pinOwner);
    boolean playing=owner!=null&&h.t-pinIdle<600&&!orbs.isEmpty();
    if(owner!=null&&inCab(owner)&&h.t-pinIdle>600)leaveCab(owner);
    boolean someone=owner!=null&&h.t-pinIdle<600;
    if(h.t%20==0){if(signLabel!=null&&signLabel.isValid())signLabel.setTextOpacity((byte)(someone?0:255));if(padLabel!=null&&padLabel.isValid())padLabel.setTextOpacity((byte)(someone?0:255));
        if(signLabel!=null)signLabel.setBackgroundColor(Color.fromARGB(someone?0:200,30,20,50));if(padLabel!=null)padLabel.setBackgroundColor(Color.fromARGB(someone?0:200,30,20,50));}
    sceneTick();
    if(actors.isEmpty()&&orbs.isEmpty()&&h.t%40==0)scene("attract",999999);
    // plunger: holding right-click charges, letting go fires
    Orb waiting=null;for(Orb q:orbs)if(!q.launched)waiting=q;
    if(waiting!=null&&charge>0){
        if(plunger!=null&&plunger.isValid())transform(plunger,new Vector3f(0,0,(float)(charge/24.0*.9)),new Quaternionf(),new Vector3f(.6f,.5f,.6f),1);
        if(h.t-chargeAt>5){launch(waiting);if(plunger!=null)transform(plunger,new Vector3f(),new Quaternionf(),new Vector3f(.6f,.5f,.6f),1);}
    }
    for(Flip f:new Flip[]{fl,fr}){
        boolean held=!tilted&&h.t-f.pressed<6;double target=held?f.up():f.rest();
        double before=f.ang,speed=held?.5:.25;
        if(Math.abs(target-f.ang)<speed)f.ang=target;else f.ang+=Math.signum(target-f.ang)*speed;
        f.om=f.ang-before;
    }
    flippers(false);
    animate();
    if(resetTargetsAt>0&&h.t>=resetTargetsAt)resetTargets();
    eggTick();
    // the spinner keeps turning and scoring after a fast shot
    if(spinLeft>0){spinLeft--;score+=100*mult;spinAng+=.9;if(h.t%2==0)h.w.playSound(raw(3.5,1,SPIN_Z),Sound.BLOCK_NOTE_BLOCK_HAT,.7f,1.8f);if(spinLeft==0)pinText();}
    if(spinner!=null&&spinner.isValid()&&spinLeft>0)transform(spinner,new Vector3f(0,.5f,0).add(new Quaternionf().rotationX((float)spinAng).transform(new Vector3f(0,-.5f,-.02f))),new Quaternionf().rotationX((float)spinAng),new Vector3f((float)(SPIN_X1-SPIN_X0),1f,.04f),1);
    double a0l=fl.ang-fl.om,a0r=fr.ang-fr.om;
    for(Orb o:new ArrayList<>(orbs)){
        if(!o.launched){o.show(.2);continue;}
        if(o.saucerUntil>=0){
            if(h.t%2==0)h.w.spawnParticle(Particle.END_ROD,raw(SAUCER_X+Math.cos(h.t*.6)*.5,.4,SAUCER_Z+Math.sin(h.t*.6)*.5),1,0,0,0,0);
            if(h.t>=o.saucerUntil){o.saucerUntil=-1;o.saucerCd=h.t+20;o.vx=.42+Math.random()*.1;o.vz=.38;h.w.playSound(raw(SAUCER_X,1,SAUCER_Z),Sound.ENTITY_GENERIC_EXPLODE,.5f,1.8f);}
            o.show(.2);continue;
        }
        if(o.rampT>=0){rampTick(o);continue;}
        if(o.burrowT>=0){burrowTick(o);continue;}
        if(o.railT>=0){railTick(o);continue;}
        for(int s=1;s<=8;s++){
            double sl=a0l+fl.om*s/8,sr=a0r+fr.om*s/8;
            double oz=o.z;
            o.vz+=.012/8;o.x+=o.vx/8;o.z+=o.vz/8;
            if(o.x<TL+BR){o.x=TL+BR;o.vx=Math.abs(o.vx)*.7;}
            if(o.x>TR-BR){o.x=TR-BR;o.vx=-Math.abs(o.vx)*.7;}
            if(o.z<TT+BR){o.z=TT+BR;o.vz=Math.abs(o.vz)*.7;}
            if(o.z<-61)o.inPlay=true;
            if(o.inPlay&&o.x>LANE-.2&&o.z>-63&&o.vx>-.05){o.x=LANE-.2;o.vx=-Math.max(.12,Math.abs(o.vx)*.6);}
            if(o.x>LANE&&o.z>-37.65){o.z=-37.65;o.vz=-Math.abs(o.vz)*.2;o.vx*=.5;}
            // ramp entrance between the left and top bumpers
            if(o.inPlay&&oz>=-61&&o.z<-61&&o.x>8.0&&o.x<10.7&&o.vz<-.3){o.rampT=0;h.w.playSound(raw(9.9,1,-61),Sound.ENTITY_MINECART_RIDING,.8f,1.6f);break;}
            // the rabbit burrow: a slow ball drops in and vanishes underground; a fast one rattles out of the lip
            if(o.burrowT<0&&h.t>o.burrowCd&&Math.hypot(o.x-HOLE_X,o.z-HOLE_Z)<.6){
                if(Math.hypot(o.vx,o.vz)<1.0){story("burrow");scene("dig",60);o.burrowT=0;o.x=HOLE_X;o.z=HOLE_Z;o.vx=0;o.vz=0;hit(HOLE_X,HOLE_Z,1000,"burrow");
                    h.w.playSound(raw(HOLE_X,0,HOLE_Z),Sound.BLOCK_ROOTED_DIRT_BREAK,1.2f,.7f);break;}
                double a=Math.random()*Math.PI*2;o.vx+=Math.cos(a)*.35;o.vz+=Math.sin(a)*.35;o.burrowCd=h.t+10;
                h.w.playSound(raw(HOLE_X,0,HOLE_Z),Sound.BLOCK_CHAIN_HIT,1,1.6f);if(Math.random()<.3)big("§7§lLIP OUT!\n§fslow down to sink it",IRON_BARS);
            }
            // the right habitrail: a ball shot up the top-right gap is caught by a wire rail and carried down the side
            if(o.inPlay&&oz>=-64.5&&o.z<-64.5&&o.x>20.8&&o.x<23.2&&o.vz<-.35){story("rail");scene("rail",60);o.railT=0;h.w.playSound(raw(22,1,-64.5),Sound.BLOCK_CHAIN_PLACE,1,1.4f);
                if(h.t-o.orbitAt<60){hit(22,-64.5,4000,"loop");big("§b§l⟲ LOOP COMBO!\n§f+"+String.format("%,d",4000*mult),PRISMARINE_CRYSTALS);}break;}
            // the captive egg: knock it up its glass channel into the target
            {double dx=o.x-EGG_X,dz=o.z-eggZ,d=Math.hypot(dx,dz);
                if(d<BR*2&&d>0){double nx=dx/d,nz=dz/d;o.x=EGG_X+nx*BR*2;o.z=eggZ+nz*BR*2;double rel=o.vz-eggV;
                    if(rel<0&&nz>.3){eggV+=rel*.9;o.vz-=rel*1.2;h.w.playSound(raw(EGG_X,1,eggZ),Sound.ENTITY_TURTLE_EGG_CRACK,.8f,1.4f);}
                    else{double dot=o.vx*nx+o.vz*nz;if(dot<0){o.vx-=1.5*dot*nx;o.vz-=1.5*dot*nz;}}}}
            for(double[] g:EGG_WALLS)wall(o,g[0],g[1],g[2],g[3],g[4],0);
            // spinner in the left orbit
            if((oz>=SPIN_Z)!=(o.z>=SPIN_Z)&&o.x>SPIN_X0&&o.x<SPIN_X1){if(o.vz<0)o.orbitAt=h.t;int spins=(int)Math.min(30,Math.abs(o.vz)*28);spinLeft+=spins;hit(3.5,SPIN_Z,200,"spin");if(spins>=15)big("§b§lSPINNER x"+spins,FEATHER);}
            // kickback in the left outlane
            if(kickLit&&o.x<4&&o.z>-45.5&&o.vz>0){kickLit=false;o.vz=-1.25;o.vx=.04;big("§a§lKICKBACK!\n§fsaved!",PISTON);h.w.playSound(raw(3,1,-44),Sound.BLOCK_PISTON_EXTEND,1.5f,.8f);}
            for(double[] c:BUMP){
                double dx=o.x-c[0],dz=o.z-c[1],d=Math.hypot(dx,dz),r=c[2]+BR*.6;
                if(d<r&&d>0){double nx=dx/d,nz=dz/d;o.x=c[0]+nx*r;o.z=c[1]+nz*r;
                    double dot=o.vx*nx+o.vz*nz;if(dot<0){o.vx-=2*dot*nx;o.vz-=2*dot*nz;}o.vx+=nx*.28;o.vz+=nz*.28;
                    hit(c[0],c[1],100,"bumper");}
            }
            for(double[] g:WALLS)wall(o,g[0],g[1],g[2],g[3],g[4],(int)g[5]);
            for(int k=0;k<3;k++){if(dropped[k])continue;double[] t=TARGETS[k];
                double dx=o.x-t[0],dz=o.z-t[1],d=Math.hypot(dx,dz);
                if(d<.5+BR&&d>0){double nx=dx/d,nz=dz/d;o.x=t[0]+nx*(.5+BR);o.z=t[1]+nz*(.5+BR);double dot=o.vx*nx+o.vz*nz;if(dot<0){o.vx-=1.6*dot*nx;o.vz-=1.6*dot*nz;}
                    dropped[k]=true;dropsHit++;b((int)t[0],0,(int)Math.floor(t[1]),AIR);hit(t[0],t[1],750,"target");
                    if(dropped[0]&&dropped[1]&&dropped[2]){story("targets");jackpot=true;jackpotUntil=h.t+400;resetTargetsAt=h.t+60;big("§6§l★ JACKPOT LIT ★\n§fshoot the star saucer!",GOLD_BLOCK);}}}
            if(o.saucerUntil<0&&h.t>o.saucerCd&&Math.hypot(o.x-SAUCER_X,o.z-SAUCER_Z)<.6&&Math.hypot(o.vx,o.vz)<1.2){
                o.saucerUntil=h.t+30;o.x=SAUCER_X;o.z=SAUCER_Z;o.vx=0;o.vz=0;
                if(chapter==4){story("saucer");break;}
                if(multiReady){startMultiball();scene("party",80);break;}
                boolean jp=jackpot&&h.t<jackpotUntil;jackpot=false;
                hit(SAUCER_X,SAUCER_Z,jp?10000:1500,"saucer");
                big(jp?"§e§l💰 JACKPOT! 💰\n§f§l+"+String.format("%,d",10000*mult):"§d§l✦ STAR SAUCER ✦\n§f+"+String.format("%,d",1500*mult),jp?DIAMOND_BLOCK:NETHER_STAR);
                break;
            }
            flipper(o,fl,sl);flipper(o,fr,sr);
            for(Orb q:orbs)if(q!=o&&q.launched&&q.rampT<0&&q.saucerUntil<0){
                double dx=o.x-q.x,dz=o.z-q.z,d=Math.hypot(dx,dz);
                if(d<BR*2&&d>0){double nx=dx/d,nz=dz/d,push=(BR*2-d)/2;o.x+=nx*push;o.z+=nz*push;q.x-=nx*push;q.z-=nz*push;
                    double rel=(o.vx-q.vx)*nx+(o.vz-q.vz)*nz;if(rel<0){o.vx-=rel*nx;o.vz-=rel*nz;q.vx+=rel*nx;q.vz+=rel*nz;}}
            }
            double sp=Math.hypot(o.vx,o.vz);if(sp>1.35){o.vx*=1.35/sp;o.vz*=1.35/sp;}
            if(o.x<TL+BR+.05&&o.z>-58&&o.z<-51&&h.t-lastHit>4)hit(o.x,o.z,250,"star");
            for(int k=0;k<3;k++)if(!lit[k]&&Math.abs(o.x-ROLL[k]-.5)<.6&&o.z<-64.5&&o.z>-67.5){lit[k]=true;
                if(h.t<skillUntil&&firstLane<0){firstLane=k;if(k==skillLane){hit(ROLL[k]+.5,-66,5000,"lane");big("§e§l🎯 SKILL SHOT!\n§f+"+String.format("%,d",5000*mult),SPECTRAL_ARROW);}}
                if(firstLane<0)firstLane=k;
                hit(ROLL[k]+.5,-66,500,"lane");
                if(lit[0]&&lit[1]&&lit[2]){Arrays.fill(lit,false);mult=Math.min(5,mult+1);kickLit=true;fanfare("§d§l"+mult+"× MULTIPLIER!");big("§d§l"+mult+"× MULTIPLIER\n§fkickback relit",AMETHYST_CLUSTER);}}
        }
        if(o.rampT<0&&o.saucerUntil<0){double y=.2;if(o.popT>0){o.popT--;y=.2+Math.sin(Math.PI*o.popT/14.0)*2.2;}o.show(y);}
        if(o.launched&&o.rampT<0&&h.t%2==0)h.w.spawnParticle(Particle.DUST,raw(o.x,.45,o.z),1,0,0,0,0,new Particle.DustOptions(Color.fromRGB(java.awt.Color.HSBtoRGB(h.t*.02f,1,1)&0xffffff),.9f));
        // a lone ball that rolled back to the plunger can be launched again
        if(orbs.size()==1&&o.x>LANE&&o.z>-38.2&&Math.abs(o.vz)<.05&&!o.inPlay){o.launched=false;o.x=26.5;o.z=-38;}
        if(o.z>DRAIN&&o.x<LANE)drain(o);
    }
    for(TextDisplay t:new ArrayList<>(pops)){int age=popAge.merge(t,1,Integer::sum);
        if(age>18||!t.isValid()){t.remove();pops.remove(t);popAge.remove(t);continue;}
        Location l=t.getLocation();l.setY(l.getY()+.08);t.teleport(l);
        if(age>12)t.setTextOpacity((byte)(255-(age-12)*35));}
 }
 // ------------------------------------------------------------ burrow, habitrail and captive egg
 static final double HOLE_X=21.5,HOLE_Z=-60.5,VUK_X=3.4,VUK_Z=-61.6;
 static final double[][] UNDER={{HOLE_X,HOLE_Z},{17,-63.5},{11,-64.5},{6,-63.5},{VUK_X,VUK_Z}};
 static final double[][] RAIL={{22,.2,-64.5},{23.3,1.8,-66.6},{25.2,2.8,-64.5},{25.6,2.8,-56},{24.8,2.2,-51},{23.2,1.2,-48},{21.3,.2,-46.2}};
 static final double EGG_X=11.8;static final double[][] EGG_WALLS={{11.15,-64.3,11.15,-61.3,.1},{12.45,-64.3,12.45,-61.3,.1},{11.15,-64.4,12.45,-64.4,.1}};
 double eggZ=-61.9,eggV;int eggHits;LivingEntity bunny;ItemDisplay egg;
 void eggTick(){
    eggV+=.004;eggZ+=eggV;eggV*=.93;
    if(eggZ>-61.9){eggZ=-61.9;eggV=0;}
    if(eggZ<-63.75){eggZ=-63.75;if(eggV<-.05){eggHits++;hit(EGG_X,-64,2000,"egg");story("egg");if(eggHits%3==0)scene("hatch",70);
        if(eggHits%3==0){mult=Math.min(5,mult+1);big("§e§l🐣 THE EGG HATCHED!\n§f"+mult+"× multiplier",EGG);fanfare("§e§l🐣 HATCH!");}
        else big("§e§l🥚 CRACK! "+(eggHits%3)+"/3",EGG);}eggV=Math.abs(eggV)*.4;}
    if(egg!=null&&egg.isValid())egg.teleport(raw(EGG_X,.35,eggZ));
 }
 /** Underground: dirt puffs show the ball travelling, the rabbit peeks out, then the up-kicker pops it out top-left. */
 void burrowTick(Orb o){
    o.burrowT++;int T=44;double t=Math.min(1,o.burrowT/(double)T)*(UNDER.length-1);int k=Math.min(UNDER.length-2,(int)t);double f=t-k;
    double ux=UNDER[k][0]+(UNDER[k+1][0]-UNDER[k][0])*f,uz=UNDER[k][1]+(UNDER[k+1][1]-UNDER[k][1])*f;
    if(o.d!=null&&o.d.isValid())o.d.teleport(raw(ux,-1.5,uz));
    if(o.burrowT%3==0)h.w.spawnParticle(Particle.BLOCK,raw(ux,.15,uz),6,.25,.05,.25,0,Material.ROOTED_DIRT.createBlockData());
    if(o.burrowT%8==0)h.w.playSound(raw(ux,0,uz),Sound.BLOCK_ROOTED_DIRT_STEP,1,.6f);
    if(bunny!=null&&bunny.isValid()){Location bl=bunny.getLocation();double up=o.burrowT<6?o.burrowT/6.0:o.burrowT<26?1:Math.max(0,1-(o.burrowT-26)/6.0);
        bl.setY(98.7+up*1.5);bl.setYaw(bl.getYaw()+12);bunny.teleport(bl);}
    if(o.burrowT==8)big("§6§l🐰 INTO THE BURROW!\n§fwhere will it pop out?",RABBIT_FOOT);
    if(o.burrowT>=T){
        o.burrowT=-1;o.burrowCd=h.t+30;o.x=VUK_X;o.z=VUK_Z;o.vx=.38;o.vz=.18;o.popT=14;
        h.w.playSound(raw(VUK_X,0,VUK_Z),Sound.BLOCK_PISTON_EXTEND,1.3f,1.3f);
        h.w.spawnParticle(Particle.CLOUD,raw(VUK_X,.4,VUK_Z),12,.2,.1,.2,.05);hit(VUK_X,VUK_Z,500,"pop");
    }
 }
 /** The wire rail: around the top-right corner, down the right side, into the right inlane. */
 void railTick(Orb o){
    o.railT++;int seg=RAIL.length-1;double t=Math.min(1,o.railT/34.0)*seg;int k=Math.min(seg-1,(int)t);double f=t-k;
    double[] a=RAIL[k],b2=RAIL[k+1];
    o.x=a[0]+(b2[0]-a[0])*f;o.z=a[2]+(b2[2]-a[2])*f;double y=a[1]+(b2[1]-a[1])*f;
    o.show(y+.25);
    if(o.railT%2==0)h.w.playSound(raw(o.x,y,o.z),Sound.BLOCK_CHAIN_STEP,.5f,1.8f);
    if(o.railT>=34){o.railT=-1;o.x=21.3;o.z=-46.2;o.vx=-.12;o.vz=.3;hit(21.3,-46.2,1500,"rail");}
 }
 boolean atDeckish(Player p){Location l=p.getLocation();return l.getWorld()==h.w&&l.getX()>3&&l.getX()<25&&l.getZ()>-41&&l.getZ()<-28&&l.getY()>103;}
 /** The ball rides up the glass ramp, around the left side and drops into the left inlane. */
 void rampTick(Orb o){
    o.rampT++;int seg=RAMP.length-1;double t=Math.min(1,o.rampT/30.0)*seg;int k=Math.min(seg-1,(int)t);double f=t-k;
    double[] a=RAMP[k],b2=RAMP[k+1];
    o.x=a[0]+(b2[0]-a[0])*f;o.z=a[2]+(b2[2]-a[2])*f;double y=a[1]+(b2[1]-a[1])*f;
    o.show(y+.25);
    if(o.rampT%3==0)h.w.spawnParticle(Particle.ELECTRIC_SPARK,raw(o.x,y+.4,o.z),3,.1,.1,.1,.02);
    if(o.rampT>=30){
        o.rampT=-1;o.x=5.6;o.z=-46.4;o.vx=.12;o.vz=.3;ramps++;
        if(multiball){hit(5.6,-46.4,7500,"ramp");big("§6§l💰 RAMP JACKPOT 💰\n§f+"+String.format("%,d",7500*mult),GOLD_BLOCK);}
        else{hit(5.6,-46.4,2500,"ramp");
            if(ramps>=3&&!multiReady){multiReady=true;big("§d§lMULTIBALL IS LIT\n§fshoot the star saucer!",END_CRYSTAL);}
            else if(!multiReady)big("§b§lRAMP "+ramps+"/3\n§f+"+String.format("%,d",2500*mult),PRISMARINE_SHARD);}
    }
 }
 void flipper(Orb o,Flip f,double ang){
    double ex=Math.cos(ang),ez=Math.sin(ang);
    double s=Math.max(0,Math.min(FLEN,(o.x-f.px)*ex+(o.z-FPZ)*ez));
    double cx=f.px+ex*s,cz=FPZ+ez*s,dx=o.x-cx,dz=o.z-cz,d=Math.hypot(dx,dz),r=.25+BR;
    if(d>=r)return;
    double nx,nz;if(d<1e-6){nx=f.left?ez:-ez;nz=f.left?-ex:ex;if(nz>0){nx=-nx;nz=-nz;}}else{nx=dx/d;nz=dz/d;}
    o.x=cx+nx*r;o.z=cz+nz*r;
    double w=f.om,sx=-ez*s*w,sz=ex*s*w;
    double rx=o.vx-sx,rz=o.vz-sz,dot=rx*nx+rz*nz;
    if(dot<0){rx-=1.4*dot*nx;rz-=1.4*dot*nz;o.vx=rx+sx;o.vz=rz+sz;
        if(Math.abs(w)>.05&&h.t-lastHit>3){lastHit=h.t;h.w.playSound(raw(o.x,1,o.z),Sound.BLOCK_NOTE_BLOCK_BASEDRUM,1,1.2f);}}
 }
 void wall(Orb o,double ax,double az,double bx,double bz,double rad,int kick){
    double ex=bx-ax,ez=bz-az,len2=ex*ex+ez*ez;
    double t=Math.max(0,Math.min(1,((o.x-ax)*ex+(o.z-az)*ez)/len2));
    double cx=ax+ex*t,cz=az+ez*t,dx=o.x-cx,dz=o.z-cz,d=Math.hypot(dx,dz),r=rad+BR;
    if(d>=r||d==0)return;
    double nx=dx/d,nz=dz/d;
    o.x=cx+nx*r;o.z=cz+nz*r;
    double dot=o.vx*nx+o.vz*nz;
    if(dot<0){o.vx-=1.55*dot*nx;o.vz-=1.55*dot*nz;
        if(kick==1){o.vx+=nx*.45;o.vz+=nz*.45;hit(cx,cz,50,"sling");}}
 }
 void hit(double x,double z,int pts,String what){
    if(h.t-lastHit<2&&what.equals("bumper"))return;
    int gain=pts*mult;
    combo=h.t-lastHit<30?combo+1:1;lastHit=h.t;if(combo>=5)gain*=2;
    score+=gain;
    float pitch=what.equals("bumper")?.9f+(float)Math.random()*.9f:what.equals("lane")?1.6f:1.2f;
    h.w.playSound(raw(x,1,z),what.equals("bumper")?Sound.BLOCK_NOTE_BLOCK_BELL:what.equals("sling")?Sound.BLOCK_NOTE_BLOCK_SNARE:what.equals("target")?Sound.BLOCK_NOTE_BLOCK_COW_BELL:Sound.BLOCK_NOTE_BLOCK_CHIME,1.2f,pitch);
    h.w.spawnParticle(Particle.FIREWORK,raw(x,1,z),what.equals("bumper")?14:6,.25,.25,.25,.12);
    if(what.equals("bumper")){int bx=(int)Math.floor(x),bz=(int)Math.floor(z);h.w.getBlockAt(bx,100,bz).setType(new Material[]{PEARLESCENT_FROGLIGHT,VERDANT_FROGLIGHT,SEA_LANTERN,GLOWSTONE}[Wilds.hash(h.t,bx)%4],false);
        Bukkit.getScheduler().runTaskLater(h,()->h.w.getBlockAt(bx,100,bz).setType(OCHRE_FROGLIGHT,false),5);}
    String col=new String[]{"§e","§b","§d","§a","§6"}[Wilds.hash(h.t,(int)x)%5];
    final int shown=gain;final boolean big=combo>=5;
    TextDisplay t=h.w.spawn(raw(x,1.4,z),TextDisplay.class,e->{e.setPersistent(false);e.setBillboard(Display.Billboard.CENTER);e.setBrightness(new Display.Brightness(15,15));e.setBackgroundColor(Color.fromARGB(0,0,0,0));e.setShadowed(true);
        e.setText(col+"§l+"+shown+(big?" §c§lCOMBO!":""));});
    var tr=t.getTransformation();tr.getScale().set(1.6f);t.setTransformation(tr);pops.add(t);popAge.put(t,0);
    if(score/10000!=(score-gain)/10000){fanfare("§6§l"+String.format("%,d",score/10000*10000)+"!");big("§6§l"+String.format("%,d",score/10000*10000)+"!\n§fkeep going!",FIREWORK_ROCKET);}
    if(!extraGiven&&score>=30000){extraGiven=true;balls++;big("§a§l+1 EXTRA BALL!",SLIME_BALL);}
    if(combo==5)big("§c§lCOMBO x5!\n§fdouble points",BLAZE_POWDER);
    pinText();
 }
 void fanfare(String text){
    Player p=pinOwner==null?null:Bukkit.getPlayer(pinOwner);
    if(p!=null)p.sendTitle("",text,0,30,8);
    h.w.playSound(raw(13,2,-55),Sound.ENTITY_PLAYER_LEVELUP,1.2f,1.3f);
    for(int k=0;k<5;k++)h.w.spawnParticle(Particle.FIREWORK,raw(4+k*5,3,-60+k%2*6),20,.4,.4,.4,.15);
    flash=20;cheer(40);
 }
 int flash;
 void animate(){
    if(bigText!=null&&bigText.isValid()){
        if(h.t<bigUntil){float sc=(float)(2.6+Math.sin(h.t*.5)*.25);var tr=bigText.getTransformation();tr.getScale().set(sc);bigText.setInterpolationDelay(0);bigText.setInterpolationDuration(2);bigText.setTransformation(tr);
            if(bigIcon!=null&&bigIcon.isValid()){Location l=bigIcon.getLocation();l.setYaw(l.getYaw()+12);bigIcon.teleport(l);}}
        else if(h.t==bigUntil){bigText.setText("");if(bigIcon!=null&&bigIcon.isValid())bigIcon.setItemStack(new ItemStack(AIR));}
    }
    if(h.t%3!=0)return;
    boolean busy=live||flash>0;flash=Math.max(0,flash-3);
    int phase=h.t/3;
    if(phase%2==0)floorShow(phase/2,busy);
    show(busy);
    if(backglass!=null&&backglass.isValid()&&h.t%6==0)pinText();
 }
 // ------------------------------------------------------------ the light show
 static final Material[][] THEMES={
    // deep, soft tones that are easy on the eyes (no bright checkerboards)
    {PURPLE_TERRACOTTA,BLUE_TERRACOTTA,CYAN_TERRACOTTA,MAGENTA_TERRACOTTA,BLACK_CONCRETE},
    {BLUE_CONCRETE,CYAN_TERRACOTTA,LIGHT_BLUE_TERRACOTTA,PURPLE_CONCRETE,BLACK_CONCRETE},
    {GREEN_TERRACOTTA,CYAN_TERRACOTTA,LIME_TERRACOTTA,BROWN_TERRACOTTA,BLACK_CONCRETE},
    {RED_TERRACOTTA,ORANGE_TERRACOTTA,BROWN_TERRACOTTA,PURPLE_TERRACOTTA,BLACK_CONCRETE}};
 /** The whole playfield is a screen: rings, spinning starburst rays, diagonal waves and checker pulses,
  *  changing theme every few seconds and going full rainbow on big moments. */
 void floorShow(int phase,boolean busy){
    int mode=(h.t/600)%3;Material[] th=THEMES[(h.t/900)%THEMES.length];
    for(int x=2;x<=27;x++)for(int z=-68;z<=-37;z++){
        if(x==(int)LANE&&z>=-60)continue;
        double dx=x+.5-13.5,dz=z+.5+52,r=Math.hypot(dx,dz),a=Math.atan2(dz,dx);
        Material m;
        if(flash>0)m=th[Math.floorMod((int)(r*.35)-phase,4)];
        else switch(mode){
            case 0->{int k=Math.floorMod((int)(r*.4)-phase/3,6);m=k<4?th[k%2]:th[4];}                          // slow soft rings
            case 1->{int k=Math.floorMod((int)Math.floor((a/(Math.PI*2)+.5)*8+phase*.08),4);m=k%2==0?th[k/2]:th[4];} // slowly turning rays
            default->{int k=Math.floorMod((int)((-z-37)*.25+phase*.1),5);m=k<3?th[k%2==0?0:2]:th[4];}            // calm waves rolling up the table
        }
        if(z>=-67&&z<=-65)for(int k=0;k<3;k++)if((int)ROLL[k]==x)m=lit[k]?LIME_CONCRETE:h.t<skillUntil&&k==skillLane?((h.t/4)%2==0?YELLOW_CONCRETE:WHITE_CONCRETE):WHITE_CONCRETE;
        if(x>=2&&x<=3&&z==-44)m=kickLit?LIME_CONCRETE:RED_CONCRETE;                                   // kickback light
        if(x>=8&&x<=10&&z>=-60&&z<=-59)m=(h.t/5)%2==0?ORANGE_CONCRETE:YELLOW_CONCRETE;                 // ramp arrows
        if(x>=21&&x<=22&&z>=-64&&z<=-63)m=(h.t/5)%2==0?LIGHT_BLUE_CONCRETE:WHITE_CONCRETE;              // rail entrance
        if(Math.hypot(x+.5-HOLE_X,z+.5-HOLE_Z)<1.6&&Math.hypot(x+.5-HOLE_X,z+.5-HOLE_Z)>.8)m=(h.t/4)%2==0?ORANGE_CONCRETE:BROWN_CONCRETE;
        if(x==11&&z>=-64&&z<=-62)m=YELLOW_CONCRETE;
        if(pinOwner!=null&&h.t-pinIdle<600){int[] c=CH_ARROW[chapter];if(x>=c[0]&&x<=c[1]&&z>=c[2]&&z<=c[3])m=(h.t/3)%2==0?YELLOW_CONCRETE:ORANGE_CONCRETE;}   // the chapter's shot
        if(multiReady&&Math.abs(x-SAUCER_X)<=1.6&&Math.abs(z+.5-SAUCER_Z)<=1.6&&(h.t/3)%2==0)m=MAGENTA_CONCRETE;
        if(x==(int)SAUCER_X&&z==(int)Math.floor(SAUCER_Z))m=BLACK_CONCRETE;
        b(x,-1,z,m);
    }
    // the backglass frame chases too
    for(int x=4;x<=25;x++)for(int y=0;y<=11;y++){boolean edge=x==4||x==25||y==0||y==11;if(!edge)continue;
        b(x,y,-71,th[Math.floorMod(x+y-phase,4)]);}
 }
 final List<LivingEntity> mascots=new ArrayList<>(),crowd=new ArrayList<>(),toppers=new ArrayList<>();
 int cheerUntil;
 /** Giant animal mascots dance on their stages, the crowd hops, toppers spin on the bumpers and spotlights sweep. */
 void show(boolean busy){
    boolean cheer=h.t<cheerUntil;
    for(int i=0;i<mascots.size();i++){LivingEntity m=mascots.get(i);if(!m.isValid())continue;
        Location l=m.getLocation();double base=MASCOT_SPOTS[i][1]+100;
        l.setY(base+(cheer?Math.abs(Math.sin(h.t*.5+i))*1.6:busy?Math.abs(Math.sin(h.t*.25+i))*.5:0));
        l.setYaw(l.getYaw()+(cheer?30:busy?8:2));m.teleport(l);}
    for(int i=0;i<crowd.size();i++){LivingEntity c=crowd.get(i);if(!c.isValid())continue;
        Location l=c.getLocation();double base=CROWD_Y[i];
        boolean hop=cheer?((h.t/3+i)%2==0):busy&&(h.t/6+i*3)%11==0;
        l.setY(base+(hop?.6:0));c.teleport(l);}
    for(int i=0;i<toppers.size();i++){LivingEntity c=toppers.get(i);if(!c.isValid())continue;
        Location l=c.getLocation();l.setYaw(l.getYaw()+(busy?20:5));c.teleport(l);}
    if(busy&&h.t%2==0)for(int side:new int[]{0,1}){
        double a=Math.sin(h.t*.04+side*Math.PI)*.9,tx=side==0?-2.5:32.5;
        for(double d=1;d<26;d+=1.5)h.w.spawnParticle(Particle.DUST,raw(tx+Math.sin(a)*d*(side==0?1:-1)+(side==0?d*.4:-d*.4),10-d*.35,-73.5+Math.cos(a)*d),1,0,0,0,0,new Particle.DustOptions(side==0?Color.fromRGB(255,120,230):Color.fromRGB(120,220,255),1.4f));
    }
    if(cheer&&h.t%6==0)for(int k=0;k<4;k++)h.w.spawnParticle(Particle.FIREWORK,raw(MASCOT_SPOTS[k][0]+.5,MASCOT_SPOTS[k][1]+4,MASCOT_SPOTS[k][2]+.5),6,.4,.4,.4,.1);
    if(live&&h.t%6==0)music();
 }
 /** A bouncy little arcade loop while the ball is in play. */
 void music(){
    int beat=(h.t/6)%16;Location at=raw(14,6,-36);
    int[] bass={0,0,7,7,5,5,3,3,0,0,7,7,10,10,7,5},mel={12,-1,15,17,-1,19,17,15,12,-1,10,12,-1,15,-1,12};
    h.w.playSound(at,Sound.BLOCK_NOTE_BLOCK_BASS,SoundCategory.RECORDS,.5f,Nest.pitch(bass[beat]+3));
    if(beat%4==0)h.w.playSound(at,Sound.BLOCK_NOTE_BLOCK_BASEDRUM,SoundCategory.RECORDS,.5f,1);
    if(beat%4==2)h.w.playSound(at,Sound.BLOCK_NOTE_BLOCK_SNARE,SoundCategory.RECORDS,.3f,1.2f);
    if(mel[beat]>=0)h.w.playSound(at,Sound.BLOCK_NOTE_BLOCK_BIT,SoundCategory.RECORDS,.35f,Nest.pitch(Math.min(24,mel[beat]+(mult>1?2:0))));
 }
 static final int[][] MASCOT_SPOTS={{-1,3,-72},{30,3,-72},{-1,3,-35},{30,3,-35}};
 final List<Double> crowdY=new ArrayList<>();double[] CROWD_Y=new double[0];
 void mascots(){
    mascots.clear();crowd.clear();toppers.clear();crowdY.clear();
    String[] kinds={"FOX","RABBIT","FROG","CAT"};
    for(int i=0;i<4;i++){int[] m=MASCOT_SPOTS[i];
        LivingEntity a=h.bots.spawn(raw(m[0]+.5,m[1],m[2]+.5),"§e§l"+new String[]{"Foxy","Bun-Bun","Hopper","Whiskers"}[i]+" §7• pinball mascot",kinds[i],i,new int[]{-1,-1,-1,-1,-1},2.6f);
        a.setCustomNameVisible(false);mascots.add(a);parts.add(a);}
    // the crowd in the bleachers on both sides
    for(int side=0;side<2;side++)for(int k=0;k<8;k++){
        int row=k%2;double x=side==0?.5-row:29.5+row,z=-66+k/2*7.5+row*2.2,y=101+row*.5;
        LivingEntity c=h.bots.spawn(new Location(h.w,x,y,z,side==0?-90:90,0),"Fan");
        c.setCustomNameVisible(false);h.bots.hold(c,"sit");crowd.add(c);parts.add(c);crowdY.add(y);}
    CROWD_Y=crowdY.stream().mapToDouble(Double::doubleValue).toArray();
    for(double[] c:BUMP){LivingEntity t=h.bots.spawn(raw(Math.floor(c[0])+.5,1,Math.floor(c[1])+.5),"",new String[]{"FROG","RABBIT","CHICKEN","PIG","CAT"}[toppers.size()%5],toppers.size()%3,new int[]{-1,-1,-1,-1,-1},.7f);
        t.setCustomNameVisible(false);toppers.add(t);parts.add(t);}
 }
 void cheer(int ticks){cheerUntil=Math.max(cheerUntil,h.t+ticks);}
 void drain(Orb o){
    o.remove();orbs.remove(o);
    long left=orbs.stream().filter(q->q.launched).count();
    if(left>0){
        if(left==1&&multiball){multiball=false;big("§d§lMULTIBALL OVER\n§fnice run!",END_ROD);}
        return;
    }
    multiball=false;
    if(h.t<saveUntil&&!tilted){h.w.playSound(raw(13,1,-37),Sound.ENTITY_EXPERIENCE_ORB_PICKUP,1,.7f);
        Player p=Bukkit.getPlayer(pinOwner);if(p!=null)p.sendTitle("","§b§lBALL SAVED! §fpull the plunger again",0,30,8);
        big("§b§lBALL SAVED",SHIELD);serve();live=false;pinText();return;}
    int bonus=tilted?0:(ramps*1000+dropsHit*500+(int)score/50)*1;
    if(bonus>0){score+=bonus*mult;}
    live=false;balls--;tilted=false;nudges.clear();Player p=Bukkit.getPlayer(pinOwner);
    h.w.playSound(raw(13,1,-37),Sound.BLOCK_BEACON_DEACTIVATE,1,1.4f);
    scene("sad",60);
    big(balls>0?"§c§lBALL LOST\n§fbonus +"+String.format("%,d",bonus*mult)+" • "+balls+" left":"§d§lGAME OVER\n§f§l"+String.format("%,d",score),balls>0?REDSTONE_BLOCK:SKELETON_SKULL);
    if(p!=null)p.sendTitle(balls>0?"§cBall lost!":"§d§lGame over!",balls>0?"§fbonus §e+"+String.format("%,d",bonus*mult)+" §f• "+balls+" ball"+(balls==1?"":"s")+" left":"§fScore: §e"+String.format("%,d",score),2,40,8);
    if(balls<=0&&p!=null){final Player who=p;Bukkit.getScheduler().runTaskLater(h,()->{if(balls<=0&&inCab(who))leaveCab(who);},100);}
    if(balls<=0&&p!=null){String key="funpark.pin."+p.getUniqueId();if(score>h.getConfig().getInt(key,0)){h.getConfig().set(key,score);h.getConfig().set("funpark.names."+p.getUniqueId(),p.getName());h.saveConfig();p.sendMessage("§6§l★ New pinball best: §e"+String.format("%,d",score));}}
    mult=1;dropsHit=0;
    if(balls>0)serve();
    pinText();
 }
 String pinTop(){
    var sec=h.getConfig().getConfigurationSection("funpark.pin");if(sec==null)return "§7—";
    String best=null;int top=-1;for(String k:sec.getKeys(false))if(sec.getInt(k)>top){top=sec.getInt(k);best=k;}
    return best==null?"§7—":"§f"+h.getConfig().getString("funpark.names."+best,"?")+" §e"+String.format("%,d",top);
 }
 void pinText(){
    Player p=pinOwner==null?null:Bukkit.getPlayer(pinOwner);
    String c=new String[]{"§d","§b","§e","§a","§6","§c"}[(h.t/6)%6];
    boolean on=p!=null&&h.t-pinIdle<600;
    if(backglass!=null&&backglass.isValid())backglass.setText(on?"§6§l"+String.format("%,d",score)+"\n§7BALL §f"+Math.max(1,4-Math.max(1,balls))+"  "+(mult>1?"§d"+mult+"×  ":"")+"§b"+p.getName():"§6§lMEGA PINBALL\n§7high score "+pinTop());
    if(modeText!=null&&modeText.isValid())modeText.setText(on?"§e§lCH "+(chapter+1)+" • "+CHAPTERS[chapter][0]+"\n§f"+CHAPTERS[chapter][1]:"§7right-click on the green pad to play");
    if(pinBoard!=null&&pinBoard.isValid())pinBoard.setText("§e§lScore §f§l"+String.format("%,d",score)+"   §7Balls §f"+Math.max(0,balls)+"   §dMultiplier §f"+mult+"×\n§7Lanes "+(lit[0]?"§a●":"§8●")+(lit[1]?"§a●":"§8●")+(lit[2]?"§a●":"§8●")+"  §7High score: "+pinTop());
 }

 // ================================================================== input + tick
 boolean right(Player p){
    if(pinArea(p.getLocation()))return pinRight(p);
    if(!inside(p.getLocation()))return false;
    return bowl(p);
 }
 boolean left(Player p){
    return pinArea(p.getLocation())&&pinLeft(p);
 }
 boolean click(Player p,Entity e){
    if(!inside(e.getLocation()))return false;
    return seat(p,e);
 }
 boolean pinNear;
 void tick(){
    boolean anyone=false;pinNear=false;
    for(Player p:h.users.keySet()){
        Hop.Run r=h.users.get(p);
        boolean in=inside(p.getLocation())&&r!=null&&r.match==null&&r.home==null;
        if(in){anyone=true;showBoards(p);}
        else if(boards.containsKey(p.getUniqueId()))hideBoards(p.getUniqueId());
        if(pinArea(p.getLocation())&&r!=null&&r.match==null&&r.home==null)pinNear=true;
    }
    for(UUID id:new ArrayList<>(boards.keySet()))if(Bukkit.getPlayer(id)==null)hideBoards(id);
    if(pinNear&&(backglass==null||!backglass.isValid())&&h.w.isChunkLoaded(13>>4,-55>>4))pinDecor();
    if(pinNear||!orbs.isEmpty())pinTick();
    if(doll==null||!doll.isValid()){if(h.w.isChunkLoaded(FINISH>>4,-60>>4))decor();else return;}
    if(!anyone)return;
    rlglTick();jumpTick();seesawTick();bowlTick();
    if(h.t%10==0)for(int k=0;k<balloons.size();k++){ItemDisplay d=balloons.get(k);Location l=d.getLocation();l.setY(l.getY()+Math.sin(h.t*.05+k)*.12);l.setYaw(l.getYaw()+3);d.teleport(l);}
 }
}
