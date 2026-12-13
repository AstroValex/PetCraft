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
    for(int i=-3;i<=2;i++)for(int j=-3;j<=2;j++)if(Math.min(Math.abs(i),Math.abs(j))<=1)h.w.addPluginChunkTicket(i,j,h);
    if(!h.getConfig().getBoolean("boughFair3")){
        fair();
        for(int side:new int[]{-1,1})for(int x:new int[]{20,21,22,46,47,48})for(int z=49;z<=51;z++){
            int y=Math.min(x-19,49-x)-1;
            var stair=(org.bukkit.block.data.type.Stairs)MOSSY_STONE_BRICK_STAIRS.createBlockData();
            stair.setFacing((x<30?side:-side)>0?org.bukkit.block.BlockFace.EAST:org.bukkit.block.BlockFace.WEST);
            h.w.getBlockAt(x*side,100+y,z).setBlockData(stair,false);
        }
        h.getConfig().set("boughFair3",true);h.saveConfig();
    }
    for(int s=0;s<4;s++){
        for(int u:new int[]{-4,0,4})h.sign(Wilds.rx(s,u,25),69,Wilds.rz(s,u,25),
            u==0?"§dPlaza • right-click arch":u<0?"§aFriends • jukebox":"§bDecorate • crafting table");
        h.sign(Wilds.rx(s,0,39),68,Wilds.rz(s,0,39),"§eRight-click the floor light • sky sparks");
    }
    h.sign(84,5,-4,"§6Skywheel • 2 per cart\n§fCatch a passing cart • right-click");
    h.sign(84,3,2,"§d↑ Skywheel");
    h.sign(-25,3,7,"§6Acorn Market • use feather");
    makeWheel();
 }
 boolean inside(Location l,int side){
    if(l.getY()<165.7||l.getY()>=172)return false;
    int x=l.getBlockX(),z=l.getBlockZ();
    if(side<0)return Math.max(Math.abs(x),Math.abs(z))>=23&&Math.max(Math.abs(x),Math.abs(z))<=40&&Math.min(Math.abs(x),Math.abs(z))<=8;
    int v=Wilds.rz(-side&3,x,z);
    return Math.abs(Wilds.rx(-side&3,x,z))<=8&&v>=23&&v<=40;
 }
 void fair(){
    // Retire the fixed wheel and solid backboards in already generated chunks.
    box(64,0,-12,104,40,-6,AIR);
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
    box(80,0,-6,88,0,-4,WARPED_PLANKS);box(81,0,-3,87,0,-3,CHERRY_SLAB);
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
 static final int PERIOD=1200;
 static double phase(int frame){return frame/(double)PERIOD;}
 static double angle(int frame,int cabin){return 2*Math.PI*(phase(frame)+cabin/8.)-Math.PI/2;}
 Location cabin(int i){
    double a=angle(clock,i);
    return h.at(84+16.9*Math.cos(a),20+16.9*Math.sin(a),-8);
 }
 void beam(double a,double radius,float x,float y,float z,boolean radial,Material m){
    BlockDisplay d=h.w.spawn(h.at(84,20,-10),BlockDisplay.class);
    d.setBlock(m.createBlockData());d.setPersistent(false);d.setInterpolationDuration(2);d.setViewRange(1.6f);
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
        rig.add(l,CHERRY_PLANKS,0,.04,-.97,3,.83,.23);
        for(int s:new int[]{-1,1}){
            rig.add(l,DARK_PRISMARINE,s*1.45,.72,-.98,.15,1.39,.15);
            rig.add(l,RED_WOOL,s*.64,.15,-.12,1.23,.08,1.12);
        }
        rig.add(l,paint,0,2.08,0,3.55,.18,2.82);
        rig.add(l,WHITE_WOOL,0,2.26,0,2.85,.17,2.25);
        rig.add(l,OCHRE_FROGLIGHT,0,2.43,0,1.25,.14,1.25);
        rig.add(l,OCHRE_FROGLIGHT,0,-.52,1.31,.72,.34,.08);
        rig.add(l,SPRUCE_PLANKS,0,-.16,-.12,2.56,.31,1.15);
        taps[i]=h.w.spawn(l.clone().add(0,-.56,.58),Interaction.class,e->{
            e.setInteractionWidth(3.25f);e.setInteractionHeight(1.7f);e.setPersistent(false);e.setResponsive(true);
        });h.props.add(taps[i]);
        for(BlockDisplay d:rig.parts){d.setTeleportDuration(1);d.setViewRange(1.5f);h.props.add(d);}cabins.add(rig);
    }
    spin();
 }
 void spin(){
    for(Beam part:beams){
        double a=part.angle+2*Math.PI*phase(clock),rot=a+(part.radial?0:Math.PI/2);
        Transformation tr=part.d.getTransformation();
        tr.getTranslation().set((float)(part.radius*Math.cos(a)-part.length*Math.cos(rot)/2+part.wide*Math.sin(rot)/2),
            (float)(part.radius*Math.sin(a)-part.length*Math.sin(rot)/2-part.wide*Math.cos(rot)/2),-part.depth/2);
        tr.getScale().set(part.length,part.wide,part.depth);tr.getLeftRotation().rotationZ((float)rot);
        part.d.setInterpolationDelay(0);part.d.setTransformation(tr);
    }
 }
 boolean boarding(int i){return Math.sin(angle(clock,i))<-.95;}
 final Interaction[] taps=new Interaction[8];
 final Player[][] riders=new Player[8][2];
 Location rider(Hop.Run r){return cabin(r.ride).add(r.seatIndex==0?-.64:.64,.63,0);}
 void release(Player p,Hop.Run r){
    if(r.ride>=0&&riders[r.ride][r.seatIndex]==p)riders[r.ride][r.seatIndex]=null;
    r.ride=-1;
 }
 boolean board(Player p,Entity clicked){
    int i=0;while(i<8&&taps[i]!=clicked)i++;
    if(i==8)return false;
    Hop.Run r=h.users.get(p);
    if(r==null||!h.chosen(p)||r.mirror||r.home!=null||r.match!=null||r.ride>=0)return true;
    if(!boarding(i)||p.getLocation().distanceSquared(cabin(i))>36){
        h.toast(p,"Catch a passing cart from the platform");return true;
    }
    int n=riders[i][0]==null?0:1;
    if(riders[i][n]!=null){h.toast(p,"Both seats taken • next cart soon");return true;}
    if(h.carry==null){h.toast(p,"Ride needs Paper passenger support");return true;}
    Location l=cabin(i).add(n==0?-.64:.64,.63,0);l.setPitch(6);
    h.travel(p,l);
    ArmorStand seat=h.w.spawn(l,ArmorStand.class,e->{
        e.setGravity(false);e.setInvulnerable(true);e.setPersistent(false);e.setVisible(false);e.setMarker(true);e.setSilent(true);
    });
    if(!seat.addPassenger(p)){seat.remove();unload(p,r);return true;}
    r.seat=seat;r.ride=i;r.seatIndex=n;r.boarded=h.t;riders[i][n]=p;r.last=null;
    if(r.mob instanceof Sittable sitter)sitter.setSitting(true);
    h.toast(p,"Enjoy the view • sneak to exit");return true;
 }
 void unload(Player p,Hop.Run r){
    release(p,r);h.travel(p,h.at(84,1,-5));h.toast(p,"Welcome back to the fair");
 }
 void tick(){
    if(h.t%40==0)wildlife();
    if(h.users.keySet().stream().noneMatch(p->p.getWorld()==h.w&&p.getLocation().distanceSquared(h.at(84,15,-10))<126*126))return;
    clock=(clock+1)%PERIOD;
    {
        spin();
        for(int j=0;j<8;j++){
            Location point=cabin(j);cabins.get(j).follow(point,false,clock);
            taps[j].teleport(point.clone().add(0,-.56,.58));
        }
    }
    if(h.t%10==0)for(int j=0;j<8;j++){
        boolean open=boarding(j);
        taps[j].setCustomNameVisible(open);
        if(open)taps[j].setCustomName("§eRight-click • "+((riders[j][0]==null?1:0)+(riders[j][1]==null?1:0))+" seats free");
    }
    for(var entry:h.users.entrySet()){
        Player p=entry.getKey();Hop.Run r=entry.getValue();
        if(r.ride<0)continue;
        if(r.seat==null||!r.seat.equals(p.getVehicle())||h.t-r.boarded>=PERIOD){
            unload(p,r);continue;
        }
        try{
            if(!Boolean.TRUE.equals(h.carry.invoke(r.seat,rider(r),h.flags))){unload(p,r);continue;}
        }catch(Exception ex){unload(p,r);continue;}
        if(h.t%40==0)h.toast(p,"Skywheel • sneak to disembark");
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
        for(int i=-3;i<=3;i++){
            habitats.add(new Habitat(i*5,58,TropicalFish.class));habitats.add(new Habitat(i*5,68,Salmon.class));
        }
        for(int[] a:Wilds.sites){
            habitats.add(new Habitat(a[0]+12,a[1]+13,TropicalFish.class));
            habitats.add(new Habitat(a[0]-9,a[1]+4,Cat.class));
            habitats.add(new Habitat(a[0]+12,a[1]+11,Frog.class));
            Class<? extends Mob> kind=switch(Wilds.area(a[0],a[1])){
                case 0->Fox.class;case 1->Bee.class;case 2->MushroomCow.class;
                case 3->Bat.class;case 4->Rabbit.class;case 5->Allay.class;default->Turtle.class;
            };
            habitats.add(new Habitat(a[0]-5,a[1]+3,kind));
        }
    }
    int births=0;
    for(Habitat site:habitats){
        Location center=h.at(site.x,Fish.class.isAssignableFrom(site.kind)?-3:0,site.z);Mob live=animals.get(site);
        if(!h.w.isChunkLoaded(site.x>>4,site.z>>4)||h.users.keySet().stream().noneMatch(p->p.getWorld()==h.w&&p.getLocation().distanceSquared(center)<52*52)){
            if(live!=null){live.remove();animals.remove(site);}continue;
        }
        if(live!=null&&live.isValid()){
            if(live.getLocation().distanceSquared(center)>81||live instanceof Fish&&!live.isInWater())live.teleport(center);
            continue;
        }
        if(births>=4||Fish.class.isAssignableFrom(site.kind)&&center.getBlock().getType()!=WATER||!center.getBlock().isPassable()||!center.clone().add(0,1,0).getBlock().isPassable())continue;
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
