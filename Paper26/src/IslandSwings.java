package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;

/** Quiet, visitable island swings with passenger-retaining movement and safe exits. */
final class IslandSwings {
 final Hop h;
 IslandSwings(Hop h){this.h=h;}
 static final int PERIOD=92,DURATION=900;
 static double angle(int elapsed){return .54*Math.sin(elapsed*Math.PI*2/PERIOD);}
 static double swingZ(int elapsed){return 2.7*Math.sin(angle(elapsed));}
 static double swingY(int elapsed){return 2.7*(1-Math.cos(angle(elapsed)));}
 static final Set<Material> GROUND=Set.of(GRASS_BLOCK,MOSS_BLOCK,DIRT,COARSE_DIRT,PODZOL,SNOW_BLOCK,ROOTED_DIRT,MYCELIUM);
 final List<Swing> swings=new ArrayList<>();
 final class Swing {
    final Location ground,pivot,exit;final Hop.Rig frame=h.new Rig();
    final BlockDisplay[] ropes=new BlockDisplay[2];final BlockDisplay board;
    final Interaction tap;Player rider;ArmorStand seat;int started,trip;
    Swing(Location floor){
        ground=floor;pivot=floor.clone().add(0,3.5,0);exit=floor.clone().add(0,0,2.5);
        for(int d:new int[]{-1,1}){
            frame.add(ground,STRIPPED_SPRUCE_LOG,d*1.65,0,0,.26,3.6,.26);
            frame.add(ground,OAK_PLANKS,d*1.65,0,0,.59,.17,.59);
            frame.add(ground,DARK_OAK_PLANKS,d*1.65,3.42,0,.45,.22,.46);
            frame.add(ground,CHERRY_LEAVES,d*1.65,3.57,0,.70,.42,.72);
        }
        frame.add(ground,STRIPPED_CHERRY_LOG,0,3.42,0,3.8,.26,.32);
        for(Display d:frame.parts){d.setViewRange(1.2f);h.props.add(d);}
        for(int i=0;i<2;i++){
            ropes[i]=h.w.spawn(pivot,BlockDisplay.class);
            ropes[i].setBlock(STRIPPED_SPRUCE_WOOD.createBlockData());ropes[i].setPersistent(false);
            ropes[i].setInterpolationDuration(2);h.props.add(ropes[i]);
        }
        board=h.w.spawn(pivot,BlockDisplay.class);board.setBlock(CHERRY_PLANKS.createBlockData());
        board.setPersistent(false);board.setInterpolationDuration(2);h.props.add(board);
        tap=h.w.spawn(floor.clone().add(0,.56,0),Interaction.class,e->{
            e.setInteractionWidth(1.7f);e.setInteractionHeight(1.3f);e.setPersistent(false);e.setResponsive(true);
        });h.props.add(tap);
        TextDisplay label=h.w.spawn(floor.clone().add(0,2.35,0),TextDisplay.class);
        label.setText("§d§lGarden swing\n§fRight-click to ride");label.setBillboard(Display.Billboard.CENTER);label.setPersistent(false);
        label.setBrightness(new Display.Brightness(15,15));h.props.add(label);pose(0);
    }
    Location point(int elapsed){return ground.clone().add(0,1.25+swingY(elapsed),swingZ(elapsed));}
    void pose(int elapsed){
        double a=angle(elapsed);
        for(int i=0;i<2;i++){
            var tr=ropes[i].getTransformation();
            tr.getTranslation().set(i==0?-.62f:.56f,0,0);tr.getScale().set(.065f,2.7f,.065f);
            // Rope extends downward from its fixed beam, not from the seat.
            tr.getLeftRotation().rotationX((float)(Math.PI-a));
            ropes[i].setInterpolationDelay(0);ropes[i].setTransformation(tr);
        }
        var tr=board.getTransformation();tr.getTranslation().set(-.77f,(float)(-2.7+swingY(elapsed)-.08),(float)(swingZ(elapsed)-.27));
        tr.getScale().set(1.54f,.14f,.54f);tr.getLeftRotation().rotationX((float)(-a*.27));board.setInterpolationDelay(0);board.setTransformation(tr);
    }
 }
 /** Only clear, flat, naturally surfaced ground. No blocks are replaced to install a swing. */
 Location site(int x,int z){
    int y=Wilds.height(x,z);
    if(y<99||Wilds.shore(x,z)<25||Wilds.roadGap(x,z)<8)return null;
    for(int dx:new int[]{-2,0,2})for(int dz:new int[]{-3,0,3})if(Math.abs(Wilds.height(x+dx,z+dz)-y)>1)return null;
    for(int dx=-2;dx<=2;dx++)for(int dz=-3;dz<=3;dz++){
        if(!GROUND.contains(h.w.getBlockAt(x+dx,y,z+dz).getType()))return null;
        for(int dy=1;dy<=5;dy++){
            var b=h.w.getBlockAt(x+dx,y+dy,z+dz);
            if(!b.getType().isAir()&&!b.isPassable()||b.isLiquid())return null;
        }
    }
    return new Location(h.w,x+.5,y+1,z+.5);
 }
 void start(){
    // Search bounded natural clearings around the hub and two scenic groves.
    for(int[] target:new int[][]{{-45,-45},{-62,52},{116,71},{-174,178},{92,201},{37,-246}}){
        Location found=null;
        for(int radius=0;radius<=28&&found==null;radius+=4){
            for(int a=0;a<12&&found==null;a++){
                int x=target[0]+(int)Math.round(radius*Math.cos(a*Math.PI/6)),z=target[1]+(int)Math.round(radius*Math.sin(a*Math.PI/6));
                found=site(x,z);
            }
        }
        if(found!=null){Location selected=found;if(swings.stream().noneMatch(s->s.ground.distanceSquared(selected)<100))swings.add(new Swing(selected));}
    }
    h.getLogger().info("Installed "+swings.size()+" natural-clearance garden swings");
 }
 boolean board(Player p,Entity target){
    for(Swing s:swings)if(s.tap==target){
        if(s.rider==p)return true;
        Hop.Run r=h.users.get(p);
        if(r==null||!h.festival.free(p)||p.getLocation().distanceSquared(s.ground)>16){h.toast(p,"Stand beside the swing first");return true;}
        if(s.rider!=null){h.toast(p,"This swing is occupied");return true;}
        if(h.carry==null){h.toast(p,"Swing needs Paper passenger support");return true;}
        Location l=s.point(0);l.setYaw(0);h.travel(p,l);
        ArmorStand seat=h.w.spawn(l,ArmorStand.class,e->{e.setVisible(false);e.setSmall(true);e.setGravity(false);e.setInvulnerable(true);e.setPersistent(false);e.setMarker(true);e.setSilent(true);});
        if(!seat.addPassenger(p)){seat.remove();h.travel(p,s.exit);return true;}
        r.seat=seat;r.seatPose=l.clone().subtract(0,.39,0);r.last=null;s.seat=seat;s.rider=p;s.started=h.t;s.trip=r.trip;
        h.toast(p,"Enjoy the breeze • sneak to hop off");return true;
    }
    return false;
 }
 void release(Swing s,boolean returnToGround){
    Player p=s.rider;ArmorStand seat=s.seat;s.rider=null;s.seat=null;s.pose(0);
    if(seat!=null)seat.remove();if(p==null)return;
    Hop.Run r=h.users.get(p);
    if(returnToGround&&r!=null&&r.trip==s.trip&&p.isOnline()&&r.match==null&&!r.flat){
        h.travel(p,s.exit);h.toast(p,"Back on the path");
    }
 }
 void tick(){
    for(Swing s:swings){
        if(s.rider==null)continue;Player p=s.rider;Hop.Run r=h.users.get(p);
        if(r==null||!p.isOnline()||r.trip!=s.trip||r.seat!=s.seat||!s.seat.isValid()||!s.seat.equals(p.getVehicle())||h.t-s.started>=DURATION){
            release(s,true);continue;
        }
        int dt=h.t-s.started;Location at=s.point(dt);
        if(h.t%2==0)s.pose(dt);
        try{
            if(!Boolean.TRUE.equals(h.carry.invoke(s.seat,at,h.flags))){release(s,true);continue;}
        }catch(Exception ex){release(s,true);continue;}
        r.seatPose=at.clone().subtract(0,.39,0);
        if(h.t%36==0)p.spawnParticle(Particle.CHERRY_LEAVES,at.clone().add(0,1,0),2,.4,.25,.4,.02);
    }
 }
 void stop(){for(Swing s:swings)release(s,false);}
}
