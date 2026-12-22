package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import static org.bukkit.Material.*;

/** The fairground comes alive: the Starfall Gate plaza south of the promenade (a star mosaic, a swirling
 *  portal ring, six little garden plinths for the six Starfall gardens, orbiting crystals), a prism tunnel
 *  whose glass keeps changing colour, giant glowing mushrooms that shift hue, string lights and fireflies. */
final class Carnival {
 final Hop h;
 Carnival(Hop h){this.h=h;}
 static final int GX=84,GZ=42;                 // Starfall Gate plaza centre
 static final Material[] GLASS={RED_STAINED_GLASS,ORANGE_STAINED_GLASS,YELLOW_STAINED_GLASS,LIME_STAINED_GLASS,CYAN_STAINED_GLASS,
    LIGHT_BLUE_STAINED_GLASS,BLUE_STAINED_GLASS,PURPLE_STAINED_GLASS,MAGENTA_STAINED_GLASS,PINK_STAINED_GLASS};
 static final Material[] CAPS={RED_CONCRETE,ORANGE_CONCRETE,YELLOW_CONCRETE,LIME_CONCRETE,CYAN_CONCRETE,
    LIGHT_BLUE_CONCRETE,BLUE_CONCRETE,PURPLE_CONCRETE,MAGENTA_CONCRETE,PINK_CONCRETE};
 static final Color[] RAINBOW={Color.fromRGB(0xff5a5a),Color.fromRGB(0xffa23a),Color.fromRGB(0xffe14a),Color.fromRGB(0x7dff5a),
    Color.fromRGB(0x3af0ff),Color.fromRGB(0x5a9cff),Color.fromRGB(0xa05aff),Color.fromRGB(0xff5ad8)};
 final List<BlockState> tunnel=new ArrayList<>(),portal=new ArrayList<>(),caps=new ArrayList<>();
 final List<double[]> tunnelPos=new ArrayList<>(),portalPos=new ArrayList<>(),capPos=new ArrayList<>();
 final List<Location> poles=new ArrayList<>();
 final List<ItemDisplay> crystals=new ArrayList<>();
 final Map<Material,BlockData> data=new EnumMap<>(Material.class);
 BlockData of(Material m){return data.computeIfAbsent(m,Material::createBlockData);}
 void b(int x,int y,int z,Material m){h.block(x,y,z,m);}
 boolean plant(Material m){String n=m.name();return n.contains("LEAVES")||n.endsWith("_LOG")||n.endsWith("_WOOD")||m==SHORT_GRASS||m==TALL_GRASS||n.contains("FLOWER")||n.contains("TULIP")
    ||m==POPPY||m==DANDELION||m==CORNFLOWER||m==OXEYE_DAISY||m==AZURE_BLUET||m==ALLIUM||m==LILY_OF_THE_VALLEY||m==FERN||m==LARGE_FERN||m==PINK_PETALS||m==BUSH||m==FIREFLY_BUSH;}

 void build(){
    // 1. clear trees and plants where the plaza, tunnel and mushrooms go
    for(int x=GX-15;x<=GX+15;x++)for(int z=29;z<=GZ+14;z++){
        if(Math.hypot(x-GX,z-GZ)>14.5&&!(Math.abs(x-GX)<=4&&z<GZ))continue;
        for(int y=0;y<=18;y++)if(!h.w.getBlockAt(x,100+y,z).getType().isAir())b(x,y,z,AIR);
    }
    // 2. the star mosaic
    for(int x=GX-13;x<=GX+13;x++)for(int z=GZ-13;z<=GZ+13;z++){
        double r=Math.hypot(x-GX,z-GZ),th=Math.atan2(z-GZ,x-GX);if(r>12.6)continue;
        double sr=4.6+3.6*Math.pow(Math.abs(Math.cos(3*th)),2);
        Material m=r>11.6?POLISHED_BLACKSTONE_BRICKS:r>10.7?WAXED_CUT_COPPER:r<sr?CALCITE:POLISHED_DEEPSLATE;
        if(r<sr&&Math.abs(r-sr+.6)<.5)m=AMETHYST_BLOCK;
        if((int)Math.round(r)==9&&Math.floorMod((int)Math.round(Math.toDegrees(th)),30)<4)m=PEARLESCENT_FROGLIGHT;
        b(x,-1,z,m);b(x,-2,z,STONE);
    }
    // path from the promenade through the prism tunnel
    for(int z=29;z<GZ-11;z++)for(int x=GX-2;x<=GX+2;x++)b(x,-1,z,Math.abs(x-GX)==2?POLISHED_BLACKSTONE_BRICKS:(z%2==0?CALCITE:POLISHED_DEEPSLATE));
    // 3. prism tunnel: four rainbow arches the glass of which keeps shifting colour
    tunnel.clear();tunnelPos.clear();
    for(int k=0;k<4;k++){int z=30+k*2;
        for(int x=GX-4;x<=GX+4;x++)for(int y=0;y<=5;y++){
            double d=Math.hypot(x-GX,(y+.5)*1.05);
            if(Math.abs(d-4.3)<.55){b(x,y,z,GLASS[k]);tunnel.add(h.w.getBlockAt(x,100+y,z).getState());tunnelPos.add(new double[]{x,y,z,k});}
        }
    }
    // 4. the portal ring at the back of the plaza, facing the promenade
    portal.clear();portalPos.clear();
    int pz=GZ+7;
    for(int x=GX-6;x<=GX+6;x++)for(int y=0;y<=11;y++){
        double d=Math.hypot(x-GX,y-5.5);
        if(d<6.3&&d>5.1)b(x,y,pz,(x+y)%3==0?AMETHYST_BLOCK:CRYING_OBSIDIAN);
        else if(d<=5.1){b(x,y,pz,PURPLE_STAINED_GLASS);portal.add(h.w.getBlockAt(x,100+y,pz).getState());portalPos.add(new double[]{x-GX,y-5.5});}
        else b(x,y,pz,AIR);
    }
    for(int x:new int[]{GX-5,GX+5}){b(x,0,pz,POLISHED_BLACKSTONE_BRICKS);b(x,0,pz-1,POLISHED_BLACKSTONE_STAIRS);}
    b(GX,12,pz,SEA_LANTERN);b(GX,13,pz,AMETHYST_CLUSTER);
    // 5. lamp poles around the plaza, joined by string lights (particles)
    poles.clear();
    for(int k=0;k<8;k++){
        double a=Math.PI/8+k*Math.PI/4;int x=GX+(int)Math.round(Math.cos(a)*12.2),z=GZ+(int)Math.round(Math.sin(a)*12.2);
        if(z>=pz-1&&Math.abs(x-GX)<7)continue;
        for(int y=0;y<=3;y++)b(x,y,z,y==3?OCHRE_FROGLIGHT:DARK_OAK_FENCE);
        b(x,4,z,LANTERN);poles.add(h.at(x,4.6,z));
    }
    // 6. six garden plinths, one for each Starfall garden
    Material[][] garden={{GRASS_BLOCK,DANDELION},{MYCELIUM,RED_MUSHROOM},{SNOW_BLOCK,AIR},{SAND,DEAD_BUSH},{GRASS_BLOCK,PINK_TULIP},{MOSS_BLOCK,FERN}};
    for(int k=0;k<6;k++){
        double a=Math.PI/2+Math.PI+(k-2.5)*.42;int x=GX+(int)Math.round(Math.cos(a)*7.5),z=GZ+(int)Math.round(Math.sin(a)*7.5)+1;
        b(x,0,z,CHISELED_TUFF_BRICKS);b(x,1,z,garden[k][0]);b(x,2,z,garden[k][1]);
    }
    // 7. giant glowing mushrooms around the fair
    caps.clear();capPos.clear();
    int[][] shrooms={{52,38},{116,38},{66,52},{102,52}};
    for(int s=0;s<shrooms.length;s++){
        int mx=shrooms[s][0],mz=shrooms[s][1];
        for(int x=mx-5;x<=mx+5;x++)for(int z=mz-5;z<=mz+5;z++)for(int y=0;y<=12;y++){Material m=h.w.getBlockAt(x,100+y,z).getType();if(plant(m))b(x,y,z,AIR);}
        for(int y=0;y<7;y++)b(mx,y,mz,MUSHROOM_STEM);
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)for(int y=6;y<=9;y++){
            double d=Math.sqrt(x*x+z*z+Math.pow((y-6)*1.4,2));
            if(d<4.6&&d>3.4){
                boolean spot=Math.floorMod(x*7+z*13+y*5,9)==0;
                b(mx+x,y,mz+z,spot?SHROOMLIGHT:CAPS[s*2]);
                if(!spot){caps.add(h.w.getBlockAt(mx+x,100+y,mz+z).getState());capPos.add(new double[]{s,y,Math.atan2(z,x)});}
            }
        }
        b(mx,6,mz,SHROOMLIGHT);
    }
    // 8. crystals orbiting the portal
    for(ItemDisplay c:crystals)c.remove();crystals.clear();
    for(int k=0;k<6;k++){
        ItemDisplay d=h.w.spawn(h.at(GX,6,pz),ItemDisplay.class,e->{e.setPersistent(false);});
        d.setItemStack(new ItemStack(k%2==0?AMETHYST_CLUSTER:END_CRYSTAL));d.setBrightness(new Display.Brightness(15,15));
        var tr=d.getTransformation();tr.getScale().set(k%2==0?1.1f:.8f);d.setTransformation(tr);d.setTeleportDuration(3);
        crystals.add(d);h.props.add(d);
    }
 }
 boolean near(Player p){return p.getWorld()==h.w&&p.getLocation().distanceSquared(h.at(GX,0,20))<90*90;}
 void tick(){
    if(h.users.isEmpty())return;
    List<Player> crowd=new ArrayList<>();
    for(Player p:h.users.keySet())if(near(p)&&h.users.get(p).match==null)crowd.add(p);
    if(crowd.isEmpty())return;
    int t=h.t;
    if(t%3==0){
        // orbiting crystals
        for(int k=0;k<crystals.size();k++){
            double a=t*.03+k*Math.PI/3;Location l=h.at(GX+Math.cos(a)*7.2,5.5+Math.sin(t*.05+k)*1.2,GZ+7+Math.sin(a)*2.2);
            l.setYaw(t*3%360);crystals.get(k).teleport(l);
        }
    }
    if(t%6==0){
        int beat=t/6;
        for(int i=0;i<tunnel.size();i++){double[] q=tunnelPos.get(i);tunnel.get(i).setBlockData(of(GLASS[Math.floorMod((int)q[3]*2+(int)q[0]+beat,GLASS.length)]));}
        for(int i=0;i<portal.size();i++){double[] q=portalPos.get(i);
            double a=Math.atan2(q[1],q[0]),r=Math.hypot(q[0],q[1]);
            portal.get(i).setBlockData(of(GLASS[Math.floorMod((int)Math.floor(a/(Math.PI*2)*10+r*.8-beat*.7),GLASS.length)]));}
        for(int i=0;i<caps.size();i++){double[] q=capPos.get(i);
            caps.get(i).setBlockData(of(CAPS[Math.floorMod((int)(q[0]*2+q[1]+q[2]*1.6+beat*.5),CAPS.length)]));}
        List<BlockState> all=new ArrayList<>(tunnel);all.addAll(portal);all.addAll(caps);
        for(Player p:crowd)p.sendBlockChanges(all);
    }
    if(t%8==0)for(Player p:crowd){
        // string lights between the plaza poles
        for(int k=0;k<poles.size();k++){
            Location a=poles.get(k),b=poles.get((k+1)%poles.size());
            for(int j=1;j<8;j++){double f=j/8.0;
                Location q=a.clone().add(b.clone().subtract(a).toVector().multiply(f));q.add(0,-Math.sin(f*Math.PI)*.9,0);
                p.spawnParticle(Particle.DUST,q,1,0,0,0,0,new Particle.DustOptions(RAINBOW[(j+k+t/8)%RAINBOW.length],1.1f));}
        }
        // portal shimmer and fireflies drifting over the fair
        p.spawnParticle(Particle.REVERSE_PORTAL,h.at(GX,5.5,GZ+7),12,2.2,2.2,.2,.02);
        p.spawnParticle(Particle.END_ROD,h.at(GX+(Math.random()-.5)*60,2+Math.random()*6,10+(Math.random()-.5)*50),1,0,.05,0,.01);
        if(t%40==0)p.spawnParticle(Particle.DUST_COLOR_TRANSITION,h.at(GX,2,GZ),40,7,1.5,7,0,new Particle.DustTransition(RAINBOW[(t/40)%8],RAINBOW[(t/40+3)%8],1.4f));
    }
 }
}
