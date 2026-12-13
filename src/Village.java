package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.util.Transformation;
import static org.bukkit.Material.*;

/** Public village fixtures, shared geometry for private suites and nearby wildlife. */
final class Village implements Listener {
 final Hop h;
 Village(Hop h){this.h=h;}
 void b(int x,int y,int z,Material m){h.block(x,y,z,m);}
 void box(int x,int y,int z,int a,int c,int d,Material m){h.box(x,y,z,a,c,d,m);}
 void start(){
    for(int i=3;i<=6;i++)h.w.addPluginChunkTicket(i,-1,h);
    for(int i=0;i<=2;i++)for(int j=1;j<=2;j++)h.w.addPluginChunkTicket(i,j,h);
    if(!h.getConfig().getBoolean("groveSuite1")){
        suite();fair();
        h.getConfig().set("groveSuite1",true);h.saveConfig();
    }
    h.sign(19,39,24,"§6Workshop");
    h.sign(26,39,24,"§ePlaza");
    h.sign(33,39,24,"§dFriends");
    h.sign(84,4,-4,"§6✦ Skywheel ✦\n§fUse the gold block to board");
    h.sign(84,3,2,"§d↑ Skywheel");
    h.sign(-25,3,7,"§6Acorn Market • use feather");
    makeWheel();
 }
 void suite(){
    // Upper branch runs from the trunk towards the pond and arcade.
    for(int j=0;j<23;j++){
        int x=6+j,z=9+j;
        box(x-2,26+j/3,z-2,x+2,28+j/3,z+2,DARK_OAK_LOG);
        if(j%4==0)box(x-3,25+j/3,z-3,x+3,26+j/3,z+3,FLOWERING_AZALEA_LEAVES);
    }
    box(17,36,22,35,45,41,AIR);
    box(18,34,23,34,35,40,STRIPPED_SPRUCE_LOG);
    box(19,35,24,33,35,39,OAK_PLANKS);
    box(18,36,23,34,42,23,BIRCH_PLANKS);
    box(18,42,23,34,42,34,SPRUCE_PLANKS);
    for(int j=0;j<5;j++)box(17+j,43+j,22+j,35-j,43+j,35-j,j%2==0?DARK_PRISMARINE:WARPED_PLANKS);
    for(int x:new int[]{18,34}){
        box(x,36,23,x,41,33,GLASS);
        box(x,36,34,x,40,40,BARRIER);
        box(x,36,34,x,36,40,GLASS);
        for(int z:new int[]{23,28,33,40}){
            box(x,35,z,x,z==40?36:42,z,STRIPPED_DARK_OAK_LOG);
            if(z==40)b(x,37,z,LANTERN);
            else b(x,40,z,OCHRE_FROGLIGHT);
        }
    }
    box(19,36,40,33,41,40,BARRIER);box(19,36,40,33,36,40,GLASS);
    // Anti-leap ceiling over the open balcony.
    box(18,42,34,34,42,40,BARRIER);
    for(int x=19;x<34;x+=3){
        box(x,41,24,x,41,33,STRIPPED_SPRUCE_LOG);
        for(int z:new int[]{25,32}){b(x,40,z,CHAIN);b(x,39,z,OCHRE_FROGLIGHT);}
    }
    for(int x:new int[]{19,26,33}){
        box(x-1,36,23,x+1,39,23,WARPED_PLANKS);
        b(x,37,24,x==26?GOLD_BLOCK:x==19?CRAFTING_TABLE:AMETHYST_BLOCK);
        b(x,38,23,SEA_LANTERN);
    }
    for(int x:new int[]{22,30}){
        box(x-1,36,24,x+1,39,24,BOOKSHELF);b(x,40,24,POTTED_AZALEA_BUSH);
        box(x-2,36,33,x+2,36,33,FLOWERING_AZALEA_LEAVES);
        box(x-1,36,34,x+1,36,34,CHERRY_STAIRS);
        for(int d:new int[]{-2,2}){b(x+d,36,34,CHERRY_SLAB);b(x+d,37,33,LANTERN);}
        box(x-1,35,37,x+1,35,37,SEA_LANTERN);
        box(x-1,36,37,x+1,36,37,ORANGE_CARPET);
    }
    box(23,35,27,29,35,31,CYAN_WOOL);box(24,35,28,28,35,30,PINK_TERRACOTTA);
    box(20,36,27,22,36,29,CHERRY_PLANKS);box(20,37,27,20,37,29,WHITE_WOOL);
    box(21,37,27,22,37,29,CYAN_CARPET);
    box(31,36,28,32,36,30,SPRUCE_SLAB);
    b(32,36,27,BOOKSHELF);b(32,37,27,LANTERN);
    box(19,36,40,19,37,40,FLOWERING_AZALEA_LEAVES);box(33,36,40,33,37,40,FLOWERING_AZALEA_LEAVES);
    // Carve sight lines only through the canopy in front of the balcony.
    for(int x=12;x<=43;x++)for(int z=41;z<=49;z++)for(int y=30;y<=42;y++)
        if(Tag.LEAVES.isTagged(h.w.getBlockAt(x,100+y,z).getType()))b(x,y,z,AIR);
 }
 boolean inside(Location l){
    return l.getBlockX()>=18&&l.getBlockX()<=34&&l.getBlockZ()>=23&&l.getBlockZ()<=40&&l.getY()>=135.8&&l.getY()<142;
 }
 void fair(){
    // Retire the fixed wheel and solid backboards in already generated chunks.
    box(64,0,-12,104,39,-8,AIR);
    for(int i=0;i<3;i++){
        int x=h.land.gx(i);
        box(x-7,0,1,x+7,6,1,AIR);
        for(int d:new int[]{-1,1}){
            box(x+5*d,0,2,x+5*d,6,2,STRIPPED_SPRUCE_LOG);
            box(x+5*d,2,3,x+5*d,4,3,OCHRE_FROGLIGHT);
            b(x+5*d,1,3,FLOWERING_AZALEA_LEAVES);
            for(int j=0;j<4;j++)b(x+5*d,6-j,3+j,CHERRY_SLAB);
        }
        box(x-4,6,2,x+4,6,2,CHERRY_PLANKS);
        for(int j=-4;j<=4;j+=2)b(x+j,5,2,LANTERN);
    }
    box(64,-1,-8,104,-1,-2,CHERRY_PLANKS);
    box(81,-1,-3,87,-1,2,SMOOTH_SANDSTONE);
    for(int d:new int[]{-1,1}){
        for(int j=0;j<=20;j++){
            int x=84+d*(10-j/2);
            box(x-1,j,-14,x+1,j,-13,DARK_PRISMARINE);if(j%4==0)b(x,j,-12,SEA_LANTERN);
        }
        for(int j=0;j<5;j++){
            int x=84+d*(6+j*3);
            b(x,0,-4,FLOWERING_AZALEA_LEAVES);b(x,1,-4,j%2==0?LANTERN:PINK_TULIP);
        }
    }
    box(83,19,-14,85,21,-11,GOLD_BLOCK);
    box(82,0,-5,86,0,-5,WARPED_PLANKS);b(84,1,-5,GOLD_BLOCK);
    // Fabric canopies, lit displays and flower baskets at the two shops.
    for(int x:new int[]{-25,25}){
        for(int i=-4;i<=4;i++){
            box(x+i,4,14,x+i,4,16,i%2==0?WHITE_WOOL:x<0?CYAN_WOOL:PINK_WOOL);
            if(Math.abs(i)>=3){b(x+i,0,16,CHERRY_PLANKS);b(x+i,1,16,POTTED_CORNFLOWER);b(x+i,3,16,LANTERN);}
        }
        box(x-3,-1,7,x+3,-1,14,x<0?CYAN_TERRACOTTA:PINK_TERRACOTTA);
        for(int d:new int[]{-2,2}){
            box(x+d,0,10,x+d,1,10,CHISELED_BOOKSHELF);
            b(x+d,2,10,OCHRE_FROGLIGHT);b(x+d,3,10,AMETHYST_CLUSTER);
        }
    }
 }
 record Beam(BlockDisplay d,double angle,double radius,float length,float wide,float depth,boolean radial){}
 final List<Beam> beams=new ArrayList<>();
 final List<Hop.Rig> cabins=new ArrayList<>();
 int clock;
 static final int PERIOD=800;
 static double angle(int frame,int cabin){return 2*Math.PI*(frame/(double)PERIOD+cabin/8.)-Math.PI/2;}
 Location cabin(int i){
    double a=angle(clock,i);
    return h.at(84+16.9*Math.cos(a),20+16.9*Math.sin(a),-8);
 }
 void beam(double a,double radius,float x,float y,float z,boolean radial,Material m){
    BlockDisplay d=h.w.spawn(h.at(84,20,-10),BlockDisplay.class);
    d.setBlock(m.createBlockData());d.setPersistent(false);d.setInterpolationDuration(4);d.setViewRange(1.6f);
    d.setBrightness(new Display.Brightness(14,15));h.props.add(d);
    beams.add(new Beam(d,a,radius,x,y,z,radial));
 }
 void makeWheel(){
    for(int i=0;i<32;i++)beam(angle(0,0)+2*Math.PI*(i+.5)/32,16.82,3.44f,.69f,.7f,false,i%4==0?SEA_LANTERN:i%2==0?CYAN_CONCRETE:WARPED_PLANKS);
    for(int i=0;i<8;i++){
        beam(angle(0,i),8.45,16.9f,.34f,.38f,true,i%2==0?OCHRE_FROGLIGHT:CHERRY_PLANKS);
        var rig=h.new Rig();Location l=cabin(i);
        Material paint=new Material[]{RED_CONCRETE,LIGHT_BLUE_CONCRETE,YELLOW_CONCRETE,PINK_CONCRETE}[i%4];
        rig.add(l,paint,0,-.68,0,3.3,.6,2.6);
        for(int s:new int[]{-1,1})rig.add(l,paint,s*1.46,-.1,0,.3,.96,2.6);
        rig.add(l,CHERRY_PLANKS,0,.04,-1.18,3,.46,.23);
        rig.add(l,OCHRE_FROGLIGHT,0,-.52,1.31,.72,.34,.08);
        for(BlockDisplay d:rig.parts){d.setViewRange(1.5f);h.props.add(d);}cabins.add(rig);
    }
    spin();
 }
 void spin(){
    for(Beam part:beams){
        double a=part.angle+2*Math.PI*clock/PERIOD,rot=a+(part.radial?0:Math.PI/2);
        Transformation tr=part.d.getTransformation();
        tr.getTranslation().set((float)(part.radius*Math.cos(a)-part.length*Math.cos(rot)/2+part.wide*Math.sin(rot)/2),
            (float)(part.radius*Math.sin(a)-part.length*Math.sin(rot)/2-part.wide*Math.cos(rot)/2),-part.depth/2);
        tr.getScale().set(part.length,part.wide,part.depth);tr.getLeftRotation().rotationZ((float)rot);
        part.d.setInterpolationDelay(0);part.d.setTransformation(tr);
    }
 }
 void board(Player p){
    Hop.Run r=h.users.get(p);
    if(r==null||!h.chosen(p)||r.mirror||r.home!=null||r.match!=null||r.ride>=0)return;
    if(r.waiting){r.waiting=false;h.toast(p,"Left Skywheel queue");return;}
    r.waiting=true;h.toast(p,"Next cabin in up to 5s • stay near the gold block");
 }
 void unload(Player p,Hop.Run r){
    r.ride=-1;r.waiting=false;
    h.travel(p,h.at(84,0,-3));h.toast(p,"Welcome back to the fair");
 }
 void tick(){
    if(h.t%40==0)wildlife();
    if(h.t%2!=0)return;
    if(h.users.keySet().stream().noneMatch(p->p.getLocation().distanceSquared(h.at(84,15,-10))<125*125))return;
    clock=(clock+2)%PERIOD;
    if(clock%4==0)spin();
    for(int j=0;j<8;j++)cabins.get(j).follow(cabin(j),false,clock);
    boolean loading=clock%100==0;
    for(var entry:h.users.entrySet()){
        Player p=entry.getKey();Hop.Run r=entry.getValue();
        if(r.ride>=0){
            if(r.seat==null||!r.seat.equals(p.getVehicle())||h.t-r.boarded>=PERIOD){unload(p,r);continue;}
            try{
                Location next=cabin(r.ride);next.setYaw(0);
                if(!Boolean.TRUE.equals(h.carry.invoke(r.seat,next,h.flags))){unload(p,r);continue;}
            }catch(Exception ex){unload(p,r);continue;}
            if(h.t%20==0)h.toast(p,"Skywheel • sneak to disembark");
        }else if(r.waiting){
            if(p.getLocation().distanceSquared(h.at(84,0,-4))>25||r.mirror||r.match!=null||r.home!=null){r.waiting=false;continue;}
            if(!loading)continue;
            if(h.carry==null){h.toast(p,"Skywheel requires Paper");r.waiting=false;continue;}
            int i=(8-clock/100)%8;Location l=cabin(i);
            h.travel(p,l);ArmorStand seat=h.w.spawn(l,ArmorStand.class,e->{
                e.setGravity(false);e.setInvulnerable(true);e.setPersistent(false);e.setVisible(false);e.setMarker(true);e.setSilent(true);
            });
            if(!seat.addPassenger(p)){seat.remove();unload(p,r);continue;}
            r.seat=seat;r.ride=i;r.boarded=h.t;r.waiting=false;loading=false;
        }
    }
 }
 record Habitat(int x,int z,Class<? extends Mob> kind){}
 final List<Habitat> habitats=new ArrayList<>();
 final Map<Habitat,Mob> animals=new HashMap<>();
 void wildlife(){
    if(habitats.isEmpty()){
        for(int sign:new int[]{-1,1}){
            habitats.add(new Habitat(sign*26,44,Frog.class));habitats.add(new Habitat(sign*30,56,Turtle.class));
            habitats.add(new Habitat(sign*18,30,Rabbit.class));habitats.add(new Habitat(sign*34,12,Wolf.class));
        }
        habitats.add(new Habitat(42,24,Cat.class));habitats.add(new Habitat(66,18,Rabbit.class));
        for(int[] a:Wilds.sites){
            habitats.add(new Habitat(a[0]+12,a[1]+11,Frog.class));
            habitats.add(new Habitat(a[0]-5,a[1]+3,Rabbit.class));
        }
    }
    int births=0;
    for(Habitat site:habitats){
        Location center=h.at(site.x,0,site.z);Mob live=animals.get(site);
        if(!h.w.isChunkLoaded(site.x>>4,site.z>>4)||h.users.keySet().stream().noneMatch(p->p.getWorld()==h.w&&p.getLocation().distanceSquared(center)<52*52)){
            if(live!=null){live.remove();animals.remove(site);}continue;
        }
        if(live!=null&&live.isValid()){
            if(live.getLocation().distanceSquared(center)>81)live.teleport(center);
            continue;
        }
        if(births>=4||!center.getBlock().isPassable()||!center.clone().add(0,1,0).getBlock().isPassable())continue;
        Mob m=h.w.spawn(center,site.kind,e->{
            e.setPersistent(false);e.setInvulnerable(true);e.setCollidable(false);e.setCanPickupItems(false);
            e.addScoreboardTag("petcraft_wild");
        });
        if(m instanceof Ageable a){a.setAdult();a.setAgeLock(true);}
        if(m instanceof Wolf w)w.setAngry(false);
        animals.put(site,m);births++;
    }
 }
 @EventHandler public void calm(EntityTargetLivingEntityEvent e){
    if(e.getEntity().getScoreboardTags().contains("petcraft_wild"))e.setCancelled(true);
 }
 void stop(){for(Mob m:animals.values())m.remove();}
}
