package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.*;
import static org.bukkit.Material.*;

/** The Undercroft: a natural cave network inside the island.
 *  Hidden mouths open on hilltops, in forests and on lonely slopes all over the island. Each one
 *  winds down into caverns of random size, joined by branching passages and tight squeezes.
 *  Caverns hide treasure, crystal grottos, still pools, old ruins, glowing mushroom gardens and
 *  little camps where a critter lives by its fire. Everything is precomputed once from a fixed seed,
 *  so every chunk seam lines up. */
final class Caves {
 static BlockData data(String s){return Bukkit.createBlockData(s);}
 static final BlockData LANTERN_HANG=data("minecraft:lantern[hanging=true]"),DRIP=data("minecraft:pointed_dripstone[vertical_direction=down,thickness=tip]"),
    MITE=data("minecraft:pointed_dripstone[vertical_direction=up,thickness=tip]"),LICHEN_FLOOR=data("minecraft:glow_lichen[down=true]"),
    LICHEN_ROOF=data("minecraft:glow_lichen[up=true]"),CHEST_S=data("minecraft:chest[facing=south]"),CANDLE_LIT=data("minecraft:candle[candles=3,lit=true]"),
    VINE_TIP=data("minecraft:cave_vines[berries=true]"),VINE=data("minecraft:cave_vines_plant[berries=false]"),VINE_LIT=data("minecraft:cave_vines_plant[berries=true]"),
    LIGHT9=data("minecraft:light[level=9]"),CAMPFIRE_LIT=data("minecraft:campfire[lit=true,signal_fire=false]");
 static final String[] FEATURES={"Treasure hollow","Critter camp","Crystal grotto","Still pool","Lost ruins","Glowcap garden"};
 static final Material[] GROUND={MOSS_BLOCK,SMOOTH_SANDSTONE,MYCELIUM,CALCITE,PACKED_ICE,END_STONE,MUD};
 static final Material[] ROCK={TUFF,SANDSTONE,TUFF,SMOOTH_BASALT,PACKED_ICE,DEEPSLATE,PACKED_MUD};

 record Room(int id,int x,int floor,int z,int rx,int rz,int high,int seed,int feature){}
 static final class Worm {
    final List<double[]> pts=new ArrayList<>();boolean mouth;int minX=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE,minZ=Integer.MAX_VALUE,maxZ=Integer.MIN_VALUE;
    void add(double x,double y,double z,double r){pts.add(new double[]{x,y,z,r});
        minX=Math.min(minX,(int)Math.floor(x-r-1));maxX=Math.max(maxX,(int)Math.ceil(x+r+1));minZ=Math.min(minZ,(int)Math.floor(z-r-1));maxZ=Math.max(maxZ,(int)Math.ceil(z+r+1));}
 }
 static final class Net {final List<Room> rooms=new ArrayList<>();final List<Worm> worms=new ArrayList<>();final List<int[]> mouths=new ArrayList<>(),stashes=new ArrayList<>(),links=new ArrayList<>();}
 private static Net net;
 static synchronized Net net(){if(net==null)net=build();return net;}

 static boolean ok(int x,int z,double edge){
    if(Wilds.shore(x,z)<edge||Wilds.hub(x,z)<8||Wilds.dunes(x,z)<62||Wilds.vent(x,z)<52)return false;
    for(int[] s:Wilds.sites)if(Wilds.dist(x,z,s[0],s[1])<22)return false;
    return true;
 }
 static Net build(){
    Net n=new Net();Random rnd=new Random(0x5EEDCAFEL);
    // caverns, scattered unevenly, every one a different size
    for(int a=-5;a<=5;a++)for(int b=-5;b<=5;b++){
        int x=a*54+rnd.nextInt(25)-12,z=b*54+rnd.nextInt(25)-12;
        boolean keep=rnd.nextDouble()<.66;int size=rnd.nextInt(10);
        int rx=size<3?4+rnd.nextInt(3):size<8?6+rnd.nextInt(5):11+rnd.nextInt(5);
        int rz=Math.max(4,rx+rnd.nextInt(5)-2),high=size<3?3+rnd.nextInt(2):size<8?5+rnd.nextInt(3):8+rnd.nextInt(4);
        int floor=68+rnd.nextInt(12),seed=rnd.nextInt(1<<30),feature=rnd.nextInt(6);
        if(!keep||!ok(x,z,44+rx))continue;
        if(Wilds.height(x,z)-6<floor+high)floor=Math.max(64,Wilds.height(x,z)-7-high);
        n.rooms.add(new Room(n.rooms.size(),x,floor,z,rx,rz,high,seed,feature));
    }
    // passages: each cavern joins its two nearest neighbours, plus a few long wandering galleries
    Set<Long> done=new HashSet<>();
    for(Room r:n.rooms){
        List<Room> near=new ArrayList<>(n.rooms);near.remove(r);
        near.sort(Comparator.comparingDouble(o->Math.hypot(o.x-r.x,o.z-r.z)));
        for(int k=0;k<Math.min(2+(r.seed%4==0?1:0),near.size());k++){
            Room o=near.get(k);if(Math.hypot(o.x-r.x,o.z-r.z)>120)continue;
            long key=Math.min(r.id,o.id)*1000L+Math.max(r.id,o.id);if(!done.add(key))continue;
            n.worms.add(worm(rnd,r.x,r.floor+2,r.z,o.x,o.floor+2,o.z,false));
        }
    }
    // hidden mouths: favour hilltops and quiet slopes, keep them far apart, never near the plaza or roads
    List<int[]> picks=new ArrayList<>();
    for(int i=0;i<700&&picks.size()<30;i++){
        int x=rnd.nextInt(540)-270,z=rnd.nextInt(540)-270;
        if(!ok(x,z,34)||Wilds.road(x,z)||Wilds.roadGap(x,z)<6)continue;
        int y=Wilds.height(x,z);if(y<=Wilds.SEA+2)continue;
        boolean wet=false;double ring=0;
        for(int k=0;k<12;k++){double a=k*Math.PI/6;int u=x+(int)(Math.cos(a)*9),v=z+(int)(Math.sin(a)*9);int hy=Wilds.height(u,v);ring+=hy;if(hy<=Wilds.SEA+1)wet=true;}
        if(wet)continue;
        double hill=y-ring/12;
        if(hill<1.5&&rnd.nextDouble()<.6)continue;                 // mostly hills, sometimes anywhere
        boolean spaced=true;for(int[] q:picks)if(Math.hypot(q[0]-x,q[1]-z)<48)spaced=false;
        if(!spaced)continue;
        picks.add(new int[]{x,z,y});
    }
    for(int[] m:picks){
        Room best=null;double bd=1e9;
        for(Room r:n.rooms){double d=Math.hypot(r.x-m[0],r.z-m[1]);if(d<bd){bd=d;best=r;}}
        if(best==null||bd>110)continue;
        Worm w=new Worm();w.mouth=true;
        // a short steep throat first, then wind down towards the cavern
        double yaw=rnd.nextDouble()*Math.PI*2,x=m[0]+.5,y=m[2]+1.5,z=m[1]+.5;
        for(int s=0;s<10;s++){w.add(x,y,z,s<3?1.9:1.6);x+=Math.cos(yaw)*.8;z+=Math.sin(yaw)*.8;y-=.75;yaw+=rnd.nextGaussian()*.15;}
        Worm rest=worm(rnd,x,y,z,best.x,best.floor+2,best.z,true);
        for(double[] p:rest.pts)w.add(p[0],p[1],p[2],p[3]);
        n.worms.add(w);n.mouths.add(m);
    }
    // secret stashes: little side pockets off the passages, each with a chest
    for(Worm w:new ArrayList<>(n.worms)){
        if(w.mouth)continue;
        for(int i=30;i+30<w.pts.size();i+=45){
            if(rnd.nextDouble()>.55)continue;
            double[] q=w.pts.get(i),nx=w.pts.get(i+1);
            double hx=nx[0]-q[0],hz=nx[2]-q[2],len=Math.max(.01,Math.hypot(hx,hz)),side=rnd.nextBoolean()?1:-1;
            double px=-hz/len*side,pz=hx/len*side;
            int fy=(int)Math.floor(q[1]-q[3]*.85)+1;
            int sx=(int)Math.floor(q[0]+px*4.5),sz=(int)Math.floor(q[2]+pz*4.5);
            Worm link=new Worm();
            for(int k=0;k<=6;k++)link.add(q[0]+px*k*.75,fy+.9,q[2]+pz*k*.75,.85);
            n.worms.add(link);n.stashes.add(new int[]{sx,fy,sz,n.stashes.size()});
        }
    }
    return n;
 }
 /** A passage that wanders towards its target: it drifts, dips, widens and pinches into squeezes. */
 static Worm worm(Random rnd,double x,double y,double z,double tx,double ty,double tz,boolean mouth){
    Worm w=new Worm();w.mouth=mouth;
    double yaw=Math.atan2(tz-z,tx-x),drift=0;int squeeze=0;
    int limit=(int)(Math.hypot(tx-x,tz-z)*3)+40;
    for(int s=0;s<limit;s++){
        double want=Math.atan2(tz-z,tx-x),dist=Math.hypot(tx-x,tz-z);
        if(dist<2)break;
        drift+=rnd.nextGaussian()*.12;drift*=.92;
        double diff=Math.atan2(Math.sin(want-yaw),Math.cos(want-yaw));
        yaw+=diff*(dist<20?.35:.12)+drift*.25;
        x+=Math.cos(yaw)*.8;z+=Math.sin(yaw)*.8;
        double dy=(ty-y)/Math.max(4,dist/.8);
        y+=Math.max(-.45,Math.min(.45,dy+Math.sin(s*.11)*.12));
        if(squeeze==0&&!mouth&&rnd.nextDouble()<.012)squeeze=6+rnd.nextInt(8);
        double r=squeeze>0?.78:1.45+.55*Math.sin(s*.07+x*.01)+(rnd.nextDouble()<.03?1.2:0);
        if(squeeze>0)squeeze--;
        w.add(x,y,z,r);
    }
    return w;
 }
 static boolean shell(int x,int z,int y,boolean open){
    int top=open?Wilds.height(x,z)+3:Wilds.height(x,z)-4;
    return y>Wilds.keel(x,z,Wilds.shore(x,z),Wilds.height(x,z))+3&&y<=top;
 }
 static boolean inside(Wilds.Paint p,int x,int z){return x>=p.ox&&x<p.ox+16&&z>=p.oz&&z<p.oz+16;}

 static void carve(Wilds.Paint p,int x0,int z0){
    Net n=net();
    for(Worm w:n.worms){
        if(w.maxX<x0||w.minX>x0+15||w.maxZ<z0||w.minZ>z0+15)continue;
        for(double[] q:w.pts){
            double r=q[3];if(q[0]+r<x0||q[0]-r>x0+16||q[2]+r<z0||q[2]-r>z0+16)continue;
            int ri=(int)Math.ceil(r);
            for(int dx=-ri;dx<=ri;dx++)for(int dz=-ri;dz<=ri;dz++){
                int x=(int)Math.floor(q[0])+dx,z=(int)Math.floor(q[2])+dz;if(!inside(p,x,z))continue;
                for(int dy=-ri;dy<=ri;dy++){
                    int y=(int)Math.floor(q[1])+dy;
                    double ex=x+.5-q[0],ey=(y+.5-q[1])/.85,ez=z+.5-q[2];
                    if(ex*ex+ey*ey+ez*ez>r*r||!shell(x,z,y,w.mouth))continue;
                    Material m=p.at(x,y,z);if(m==WATER||m==BEDROCK)continue;
                    p.set(x,y,z,AIR);
                }
            }
        }
    }
    for(Room r:n.rooms)if(r.x+r.rx+3>=x0&&r.x-r.rx-3<=x0+15&&r.z+r.rz+3>=z0&&r.z-r.rz-3<=z0+15)room(p,r);
    dress(p,x0,z0);
    for(Room r:n.rooms)if(r.x+r.rx+3>=x0&&r.x-r.rx-3<=x0+15&&r.z+r.rz+3>=z0&&r.z-r.rz-3<=z0+15)feature(p,r);
    for(int[] st:n.stashes){
        if(Math.abs(st[0]-x0-8)>12||Math.abs(st[2]-z0-8)>12)continue;
        for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++){
            if(u*u+v*v>5)continue;int x=st[0]+u,z=st[2]+v;if(!inside(p,x,z)||!shell(x,z,st[1]+2,false))continue;
            for(int y=st[1];y<=st[1]+2;y++)p.set(x,y,z,AIR);
            p.set(x,st[1]-1,z,(u+v)%2==0?MOSSY_COBBLESTONE:COARSE_DIRT);
        }
        if(inside(p,st[0],st[2])){p.put(st[0],st[1],st[2],CHEST_S);}
        if(inside(p,st[0]+1,st[2]+1))p.put(st[0]+1,st[1],st[2]+1,CANDLE_LIT);
        if(inside(p,st[0]-1,st[2]))p.set(st[0]-1,st[1],st[2],GOLD_BLOCK);
        if(inside(p,st[0],st[2])&&p.at(st[0],st[1]+3,st[2])!=AIR)p.put(st[0],st[1]+2,st[2],LANTERN_HANG);
    }
 }
 static void room(Wilds.Paint p,Room r){
    for(int dx=-r.rx-2;dx<=r.rx+2;dx++)for(int dz=-r.rz-2;dz<=r.rz+2;dz++){
        int x=r.x+dx,z=r.z+dz;if(!inside(p,x,z))continue;
        double wob=Wilds.noise(x*3+r.seed%97,z*3,5)*.22;
        double d=(dx*dx)/(double)(r.rx*r.rx)+(dz*dz)/(double)(r.rz*r.rz)+wob;
        if(d>1)continue;
        int top=r.floor+Math.max(2,(int)Math.round(r.high*Math.sqrt(1-d)));
        int bottom=r.floor+1+(d>.65&&Wilds.hash(x,z)%3==0?1:0);
        for(int y=bottom;y<=top;y++)if(shell(x,z,y,false))p.set(x,y,z,AIR);
    }
 }
 /** Natural dressing on every cave floor and ceiling in this chunk. */
 static void dress(Wilds.Paint p,int x0,int z0){
    for(int i=0;i<16;i++)for(int j=0;j<16;j++){
        int x=x0+i,z=z0+j,lid=Wilds.height(x,z)-2,k=Wilds.area(x,z);
        for(int y=62;y<Math.min(lid,98);y++){
            if(p.at(x,y,z)!=AIR)continue;
            int n=Wilds.hash(x*31+y,z*17-y);
            Material below=p.at(x,y-1,z),above=p.at(x,y+1,z);
            if(below!=AIR&&below!=WATER&&below.isSolid()){
                if(n%5==0)p.set(x,y-1,z,GROUND[k]);
                if(n%11==0)p.put(x,y,z,LICHEN_FLOOR);
                else if(n%29==1)p.put(x,y,z,MITE);
                else if(n%17==2)p.set(x,y,z,switch(k){case 0->MOSS_CARPET;case 2->n%2==0?RED_MUSHROOM:BROWN_MUSHROOM;case 3->AMETHYST_CLUSTER;case 4->SNOW;case 5->SMALL_AMETHYST_BUD;case 6->MOSS_CARPET;default->n%2==0?BROWN_MUSHROOM:MOSS_CARPET;});
                else if(n%61==3)p.put(x,y,z,LIGHT9);
                else if(n%97==5)p.put(x,y,z,CANDLE_LIT);
                else if(n%131==7)p.set(x,y,z,BONE_BLOCK);
                else if(n%151==9)p.set(x,y,z,SKELETON_SKULL);
                else if(n%173==11)p.set(x,y,z,SHROOMLIGHT);
            }else if(above!=AIR&&above.isSolid()){
                if(n%8==0)p.set(x,y+1,z,ROCK[k]);
                if(n%9==0)p.put(x,y,z,LICHEN_ROOF);
                else if(n%71==6)p.set(x,y,z,COBWEB);
                else if(n%13==1&&p.at(x,y-1,z)==AIR)p.put(x,y,z,DRIP);
                else if((k==0||k==6||k==2)&&n%10==2){
                    int len=1+n%4;for(int t=0;t<len&&p.at(x,y-t,z)==AIR&&p.at(x,y-t-1,z)==AIR;t++)p.put(x,y-t,z,t==len-1?VINE_TIP:t%2==0?VINE_LIT:VINE);
                }
            }
        }
    }
 }
 static int chestY(Room r){return r.floor+1;}
 /** Make sure there is solid floor under a spot, so nothing in a cavern ever floats. */
 static void prop(Wilds.Paint p,int x,int f,int z){
    if(!inside(p,x,z))return;
    for(int y=f;y>f-6;y--){Material m=p.at(x,y,z);if(m!=AIR&&m!=WATER&&m!=CAVE_AIR&&m!=LIGHT)break;p.set(x,y,z,TUFF);}
 }
 static void feature(Wilds.Paint p,Room r){
    int k=Wilds.area(r.x,r.z),x=r.x,z=r.z,f=r.floor;
    for(int u=-5;u<=5;u++)for(int v=-5;v<=5;v++)prop(p,x+u,f,z+v);
    switch(r.feature){
        case 0,4 -> {   // treasure hollow / lost ruins: a chest on an old plinth
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)p.set(x+dx,f,z+dz,dx==0&&dz==0?CHISELED_STONE_BRICKS:MOSSY_STONE_BRICKS);
            p.put(x,f+1,z,CHEST_S);
            p.put(x-1,f+1,z+1,CANDLE_LIT);p.put(x+1,f+1,z+1,CANDLE_LIT);
            if(r.feature==4)for(int i=0;i<5;i++){
                double a=i*1.25+r.seed%7;int u=x+(int)Math.round(Math.cos(a)*(r.rx-2)),v=z+(int)Math.round(Math.sin(a)*(r.rz-2));
                int hgt=1+Wilds.hash(u,v)%Math.max(1,r.high-2);
                for(int y=f+1;y<=f+hgt;y++)if(p.at(u,y,v)==AIR)p.set(u,y,v,(y+i)%3==0?CRACKED_STONE_BRICKS:MOSSY_STONE_BRICKS);
                if(p.at(u,f+hgt+1,v)==AIR)p.set(u,f+hgt+1,v,i%2==0?LANTERN:SKELETON_SKULL);
            }else{p.set(x+2,f+1,z-1,RAW_GOLD_BLOCK);p.set(x-2,f+1,z,GOLD_BLOCK);p.set(x+1,f+1,z-2,LANTERN);}
        }
        case 1 -> {     // critter camp: an A-frame tent, a fire, a bedroll and a lantern
            int tx=x-2,tz=z-2;
            for(int dz=0;dz<3;dz++){
                p.set(tx-1,f+1,tz+dz,WHITE_WOOL);p.set(tx+1,f+1,tz+dz,WHITE_WOOL);p.set(tx,f+2,tz+dz,RED_WOOL);
                p.set(tx,f+1,tz+dz,dz==0?AIR:RED_CARPET);
            }
            p.set(tx-1,f+2,tz,SPRUCE_FENCE);p.set(tx+1,f+2,tz,SPRUCE_FENCE);
            p.put(x+1,f+1,z+1,CAMPFIRE_LIT);
            for(int[] o:new int[][]{{0,1},{2,1},{1,0},{1,2}})if(p.at(x+o[0],f+1,z+o[1])==AIR)p.set(x+o[0],f+1,z+o[1],o[0]==1?SPRUCE_SLAB:STRIPPED_SPRUCE_LOG);
            p.set(x+3,f+1,z-2,BARREL);p.set(x+3,f+2,z-2,LANTERN);p.set(x+2,f+1,z-3,COMPOSTER);
        }
        case 2 -> {     // crystal grotto
            for(int i=0;i<14;i++){
                int u=x+Wilds.hash(r.seed,i)%(2*r.rx-1)-r.rx+1,v=z+Wilds.hash(i,r.seed)%(2*r.rz-1)-r.rz+1;
                if(p.at(u,f+1,v)!=AIR)continue;
                p.set(u,f,v,i%3==0?BUDDING_AMETHYST:AMETHYST_BLOCK);p.set(u,f+1,v,i%2==0?AMETHYST_CLUSTER:LARGE_AMETHYST_BUD);
            }
            if(p.at(x,f+1,z)==AIR){p.set(x,f+1,z,AMETHYST_BLOCK);p.set(x,f+2,z,AMETHYST_BLOCK);p.set(x,f+3,z,AMETHYST_CLUSTER);}
        }
        case 3 -> {     // still pool, glowing from below
            for(int dx=-3;dx<=3;dx++)for(int dz=-2;dz<=2;dz++){
                if(dx*dx/9.0+dz*dz/4.0>1)continue;
                int u=x+dx,v=z+dz;if(!inside(p,u,v)||p.at(u,f+1,v)!=AIR&&p.at(u,f+1,v)!=MOSS_CARPET)continue;
                p.set(u,f-1,v,SEA_LANTERN);p.set(u,f,v,WATER);p.set(u,f+1,v,(dx+dz)%3==0?LILY_PAD:AIR);
            }
        }
        default -> {    // glowcap garden
            for(int s=-1;s<=1;s+=2){
                int u=x+s*Math.max(2,r.rx/2),v=z;int hgt=Math.min(r.high-2,4);if(hgt<2)break;
                for(int y=f+1;y<=f+hgt;y++)p.set(u,y,v,MUSHROOM_STEM);
                for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)if(dx*dx+dz*dz<=5&&p.at(u+dx,f+hgt+1,v+dz)==AIR)p.set(u+dx,f+hgt+1,v+dz,s<0?RED_MUSHROOM_BLOCK:BROWN_MUSHROOM_BLOCK);
                p.set(u,f+hgt,v+1,SHROOMLIGHT);
            }
            for(int i=0;i<10;i++){int u=x+Wilds.hash(i,r.seed)%7-3,v=z+Wilds.hash(r.seed,i)%7-3;if(p.at(u,f+1,v)==AIR)p.set(u,f+1,v,i%3==0?SHROOMLIGHT:i%2==0?RED_MUSHROOM:BROWN_MUSHROOM);}
        }
    }
    // a little warm light in every cavern so it reads as a place, not a hole
    if(p.at(x,f+r.high-1,z)==AIR&&p.at(x,f+r.high,z)!=AIR)p.put(x,f+r.high-1,z,LANTERN_HANG);
 }

 // ------------------------------------------------------------------ runtime
 final Hop h;
 Caves(Hop h){this.h=h;}
 static final String[] CRITTERS={"Ember the cave fox","Tuft the burrow bunny","Bubbles the axolotl","Pebble the armadillo","Ribbit the lantern frog","Nibbles the cave rabbit"};
 static final String[][] TALES={
    {"I followed a glowing moth down here years ago. Never left!","Every lantern you see? I lit it. Take this for finding me."},
    {"Shh… the walls hum at night. It’s the island breathing.","I keep my carrots by the fire. Here, one for the road!"},
    {"The pools down here glow because the stars fell in once.","You found my camp! Nobody ever finds my camp."},
    {"I roll through the squeezes. You should try it — sneak!","Old builders left treasure in the hollows. I only want the shiny pebbles."},
    {"Ribbit. The tunnels sing if you listen to the dripstones.","A gift for a fellow explorer. Ribbit!"},
    {"Some caves have two ways out. Some have three. I counted.","Stay warm. Take a little something for the climb."}};
 final Map<Integer,LivingEntity> keepers=new HashMap<>();
 List<Room> camps(){List<Room> out=new ArrayList<>();for(Room r:net().rooms)if(r.feature==1)out.add(r);return out;}
 void wake(Player p){
    Location l=p.getLocation();if(l.getWorld()!=h.w||l.getY()>100)return;
    for(Room r:camps()){
        if(Math.abs(r.x-l.getX())>40||Math.abs(r.z-l.getZ())>40)continue;
        LivingEntity e=keepers.get(r.id);if(e!=null&&e.isValid())continue;
        Location at=null;
        for(int y=r.floor+3;y>=r.floor-3;y--){Block b=h.w.getBlockAt(r.x-1,y,r.z+1);
            if(b.isPassable()&&b.getRelative(0,1,0).isPassable()&&!b.getRelative(0,-1,0).isPassable()){at=b.getLocation().add(.5,0,.5);break;}}
        if(at==null)continue;
        int kind=r.seed%CRITTERS.length;
        LivingEntity a=switch(kind){
            case 0->h.actor(at,Fox.class,.9);case 1,5->h.actor(at,Rabbit.class,1.2);case 2->h.actor(at,Axolotl.class,1.1);
            case 3->h.actor(at,Armadillo.class,1.0);default->h.actor(at,Frog.class,1.0);};
        a.setCustomName("§e"+CRITTERS[kind]);a.setCustomNameVisible(true);a.setRotation(r.seed%360,0);
        if(a instanceof Fox f)f.setSitting(true);
        keepers.put(r.id,a);h.props.add(a);
    }
 }
 boolean talk(Player p,Entity e){
    for(var en:keepers.entrySet())if(en.getValue()==e){
        Room r=net().rooms.get(en.getKey());int kind=r.seed%CRITTERS.length;
        String key="camp."+r.id;int today=h.adventure.day();
        p.playSound(e.getLocation(),Sound.BLOCK_CAMPFIRE_CRACKLE,1,1);
        if(h.stat(p,key)==today){p.sendTitle("§e"+CRITTERS[kind],"§f"+TALES[kind][0],5,70,12);return true;}
        boolean first=h.stat(p,key)==0;
        h.put(p,key,today);if(first)h.put(p,"campsFound",h.stat(p,"campsFound")+1);
        int prize=first?25:10;h.earn(p,prize);h.saveConfig();
        p.sendTitle("§e"+CRITTERS[kind],"§f"+TALES[kind][1]+" §6+"+prize,5,90,14);
        p.spawnParticle(Particle.HEART,e.getLocation().add(0,1,0),4,.3,.2,.3,0);
        h.life.react(p,"§e♥ A new friend!");
        return true;
    }
    return false;
 }
 /** Every cave except a critter camp now hides a chest: treasure hollows and ruins on their plinth,
  *  crystal grottos beside the crystal, still pools at the bottom of the water, glowcap gardens up on a cap. */
 static boolean hasChest(Room r){return r.feature!=1;}
 static int[] chestSpot(Room r){
    int f=r.floor;
    return switch(r.feature){
        case 0,4->new int[]{r.x,f+1,r.z};
        case 2->new int[]{r.x,f+1,r.z+2};
        case 3->new int[]{r.x,f,r.z};
        default->{int hgt=Math.min(r.high-2,4);yield hgt>=2?new int[]{r.x-Math.max(2,r.rx/2),f+hgt+2,r.z}:new int[]{r.x+1,f+1,r.z+1};}
    };
 }
 static int[] fallbackSpot(Room r){return new int[]{r.x+1,r.floor+1,r.z+1};}
 int chestTotal(){return (int)net().rooms.stream().filter(Caves::hasChest).count()+Wonders.treeChests().size();}
 void polishChests(org.bukkit.Chunk ch){
    var tags=ch.getPersistentDataContainer();var key=new NamespacedKey(h,"cave_chests_v1");
    if(tags.has(key,org.bukkit.persistence.PersistentDataType.BYTE))return;
    for(Room r:net().rooms){
        if(r.feature!=2&&r.feature!=3&&r.feature!=5)continue;
        int[] c=chestSpot(r);
        if(c[0]>>4!=ch.getX()||c[2]>>4!=ch.getZ())continue;
        Block b=ch.getWorld().getBlockAt(c[0],c[1],c[2]);
        if(r.feature==3&&b.getType()==WATER){
            var d=(org.bukkit.block.data.type.Chest)Bukkit.createBlockData(CHEST);d.setWaterlogged(true);b.setBlockData(d,false);continue;
        }
        if(!b.isPassable()){c=fallbackSpot(r);b=ch.getWorld().getBlockAt(c[0],c[1],c[2]);if(!b.isPassable())continue;}
        if(b.getRelative(0,-1,0).isPassable())b.getRelative(0,-1,0).setType(MOSSY_STONE_BRICKS,false);
        b.setBlockData(CHEST_S,false);
        Block candle=b.getRelative(1,0,0);if(candle.isEmpty())candle.setBlockData(CANDLE_LIT,false);
    }
    tags.set(key,org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
 }
 boolean click(Player p,Block b){
    if(b.getType()!=CHEST)return false;
    if(stash(p,b))return true;
    for(Room r:net().rooms)if(hasChest(r)&&(at(b,chestSpot(r))||at(b,fallbackSpot(r)))){
        String key="vault."+r.id;int today=h.adventure.day();
        if(h.stat(p,key)==today){p.sendTitle("§7"+FEATURES[r.feature],"§fAlready looted today • fresh treasure at midnight UTC",4,50,10);return true;}
        boolean first=h.stat(p,key)==0;
        h.put(p,key,today);if(first)h.put(p,"vaultsFound",h.stat(p,"vaultsFound")+1);
        int prize=first?30:12;h.earn(p,prize);h.saveConfig();
        long total=chestTotal();
        p.playSound(b.getLocation(),Sound.BLOCK_CHEST_OPEN,1,.9f);p.playSound(b.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.6f,1.6f);
        p.spawnParticle(Particle.WAX_OFF,b.getLocation().add(.5,1,.5),40,.4,.4,.4,.4);
        p.sendTitle("§6"+FEATURES[r.feature],(first?"§eNew find! ":"§f")+"+"+prize+" Acorns • "+h.stat(p,"vaultsFound")+"/"+total+" chests",5,60,10);
        h.life.react(p,"§6★ Treasure!");
        return true;
    }
    return false;
 }
 static boolean at(Block b,int[] c){return b.getX()==c[0]&&b.getY()==c[1]&&b.getZ()==c[2];}
 boolean stash(Player p,Block b){
    if(b.getType()!=CHEST)return false;
    for(int[] st:net().stashes)if(st[0]==b.getX()&&st[1]==b.getY()&&st[2]==b.getZ()){
        String key="stash."+st[3];int today=h.adventure.day();
        if(h.stat(p,key)==today){p.sendTitle("§7Secret stash","§fEmpty for now • check back tomorrow",4,40,8);return true;}
        boolean first=h.stat(p,key)==0;h.put(p,key,today);if(first)h.put(p,"stashFound",h.stat(p,"stashFound")+1);
        int prize=first?15:6;h.earn(p,prize);h.saveConfig();
        p.playSound(b.getLocation(),Sound.BLOCK_CHEST_OPEN,1,1.2f);
        p.sendTitle("§eSecret stash!","§6+"+prize+" Acorns §f• "+h.stat(p,"stashFound")+"/"+net().stashes.size()+" stashes found",5,60,10);
        h.life.react(p,"§e✦ Sneaky!");
        return true;
    }
    return false;
 }
 void trap(Player p,Block b){}
 /** Underground, animals can hop up one-block ledges on their own so caves never feel stuck. */
 void footing(Player p){
    var step=p.getAttribute(org.bukkit.attribute.Attribute.STEP_HEIGHT);if(step==null)return;
    double want=p.getLocation().getY()<97&&p.getWorld()==h.w?1.8:.6;
    if(step.getBaseValue()!=want)step.setBaseValue(want);
 }
}

