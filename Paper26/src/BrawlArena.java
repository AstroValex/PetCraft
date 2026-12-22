package hop;

import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.ChunkGenerator;

/** Starfall Isle: a six-pointed floating star. Each point is one animal's garden (meadow, mushroom glade,
 *  frost garden, oasis, cherry grove, mossy marsh) with a quest-giver's camp at the tip and bushes to search.
 *  Lanes run to the Starwell plaza in the middle where everyone meets. Pure Java so tests can build it. */
final class BrawlArena {
 static final int BASE=-36000,STRIDE=192,R=48,YMIN=-16,YMAX=12;
 static final int W=2*R+1,H=YMAX-YMIN+1;
 static final String[] THEMES={"Sunflower Meadow","Mushroom Glade","Frost Garden","Sunset Oasis","Cherry Grove","Mossy Marsh"};
 // ground, under, path, bush A, bush B, log, flowers..., roof A, roof B
 static final String[][] PALETTE={
    {"grass_block[snowy=false]","dirt","dirt_path","oak_leaves","azalea_leaves","oak_log[axis=y]","yellow_wool","white_wool","dandelion","poppy","cornflower","oxeye_daisy","short_grass"},
    {"mycelium[snowy=false]","dirt","podzol[snowy=false]","dark_oak_leaves","jungle_leaves","mushroom_stem[down=true,east=true,north=true,south=true,up=true,west=true]","red_wool","white_wool","red_mushroom","brown_mushroom","short_grass","red_mushroom","brown_mushroom"},
    {"snow_block","packed_ice","calcite","spruce_leaves","birch_leaves","spruce_log[axis=y]","light_blue_wool","white_wool","snow[layers=1]","snow[layers=2]","white_tulip","lily_of_the_valley","snow[layers=1]"},
    {"sand","sandstone","smooth_sandstone","acacia_leaves","jungle_leaves","jungle_log[axis=y]","orange_wool","red_wool","dead_bush","short_dry_grass","dead_bush","torchflower","short_dry_grass"},
    {"grass_block[snowy=false]","dirt","cherry_planks","cherry_leaves","flowering_azalea_leaves","cherry_log[axis=y]","pink_wool","magenta_wool","pink_petals[facing=north,flower_amount=4]","pink_tulip","allium","pink_petals[facing=east,flower_amount=3]","pink_tulip"},
    {"moss_block","mud","mud_bricks","azalea_leaves","mangrove_leaves[waterlogged=false]","mangrove_log[axis=y]","green_wool","lime_wool","blue_orchid","fern","moss_carpet","blue_orchid","fern"}};
 static final List<String> PAL=new ArrayList<>(List.of("minecraft:air"));
 static final Map<String,Integer> IDX=new HashMap<>(Map.of("minecraft:air",0));
 static final byte[] VOL=new byte[W*W*H];
 static final int[][] CAMPS=new int[6][];
 static final List<int[]> BUSHES=new ArrayList<>();   // wedge, x, z, top y
 static int id(String s){
    if(!s.contains(":"))s="minecraft:"+s;
    if(s.contains("leaves")&&!s.contains("persistent"))s+=s.endsWith("]")?"":"[persistent=true]";
    if(s.contains("leaves[")&&!s.contains("persistent"))s=s.replace("[","[persistent=true,");
    Integer i=IDX.get(s);if(i!=null)return i;
    PAL.add(s);IDX.put(s,PAL.size()-1);return PAL.size()-1;
 }
 static void set(int x,int y,int z,String s){if(Math.abs(x)>R||Math.abs(z)>R||y<YMIN||y>YMAX)return;VOL[((y-YMIN)*W+z+R)*W+x+R]=(byte)id(s);}
 static String get(int x,int y,int z){if(Math.abs(x)>R||Math.abs(z)>R||y<YMIN||y>YMAX)return "minecraft:air";return PAL.get(Byte.toUnsignedInt(VOL[((y-YMIN)*W+z+R)*W+x+R]));}
 static boolean air(int x,int y,int z){String s=get(x,y,z);return s.equals("minecraft:air")||s.contains("snow[")||s.contains("grass")&&!s.contains("block")||s.contains("petals")||s.contains("carpet");}
 static double tip(int i){return i*Math.PI/3;}
 static double edge(double theta){double c=Math.abs(Math.cos(3*theta));return 24+20*Math.pow(c,1.55);}
 static int wedge(double x,double z){return Math.floorMod((int)Math.round(Math.atan2(z,x)/(Math.PI/3)),6);}
 static double hash(int x,int z,int s){long h=x*73856093L^z*19349663L^s*83492791L;h^=h>>>13;h*=0x5bd1e995L;h^=h>>>15;return (h&0xffff)/65535.0;}
 static double smooth(double x,double z,int s){
    int xi=(int)Math.floor(x),zi=(int)Math.floor(z);double fx=x-xi,fz=z-zi;
    fx=fx*fx*(3-2*fx);fz=fz*fz*(3-2*fz);
    double a=hash(xi,zi,s),b=hash(xi+1,zi,s),c=hash(xi,zi+1,s),d=hash(xi+1,zi+1,s);
    return a+(b-a)*fx+(c-a)*fz+(a-b-c+d)*fx*fz;
 }
 /** Distance from a point to wedge i's lane (centre to tip). */
 static double lane(int i,double x,double z){
    double ux=Math.cos(tip(i)),uz=Math.sin(tip(i));double t=x*ux+z*uz;
    if(t<0)return Math.hypot(x,z);
    double wiggle=Math.sin(t*.22+i)*1.6;
    return Math.abs(-x*uz+z*ux-wiggle);
 }
 static int ground(int x,int z){
    double r=Math.hypot(x,z);
    if(r<11)return 0;
    int i=wedge(x,z);
    double cr=Math.hypot(x-CAMPS[i][0],z-CAMPS[i][1]);
    if(cr<6||lane(i,x,z)<2.2)return 0;
    double n=smooth(x*.09,z*.09,i+7)*1.0+smooth(x*.21,z*.21,i+3)*.5;
    return (int)Math.max(0,Math.min(2,Math.floor((n-.55)*2.6)));
 }
 static{build();}
 static void build(){
    for(int i=0;i<6;i++){double a=tip(i);CAMPS[i]=new int[]{(int)Math.round(Math.cos(a)*36),(int)Math.round(Math.sin(a)*36),(int)Math.round(Math.toDegrees(a))+90};}
    // 1. the island body, ground and lanes
    for(int x=-R;x<=R;x++)for(int z=-R;z<=R;z++){
        double r=Math.hypot(x,z),th=Math.atan2(z,x),e=edge(th);
        if(r>e)continue;
        int i=wedge(x,z);String[] t=PALETTE[i];
        int top=ground(x,z);
        int depth=(int)Math.round(2+(e-r)*.42+smooth(x*.15,z*.15,11)*3);
        for(int y=Math.max(YMIN,-1-depth);y<top;y++){
            String m=y==top-1?t[0]:y>top-4?t[1]:(hash(x,y*7+z,5)<.07?"glowstone":"stone");
            if(y==-1-depth&&hash(x,z,9)<.25)m="amethyst_block";
            set(x,y,z,m);
        }
        if(r<11){
            // the Starwell plaza: a six-point star of calcite in dark stone, a gold ring and a crystal spire
            double sr=4+3.2*Math.pow(Math.abs(Math.cos(3*th)),2);
            String m=r>10.2?"polished_blackstone_bricks":r>9.4?"waxed_cut_copper":r<sr?"calcite":"polished_deepslate";
            if(r<1.6)m="sea_lantern";
            set(x,-1,z,m);
        }else if(lane(i,x,z)<1.6&&r<34){
            set(x,-1,z,t[2]);
        }
        if(r>e-1.2&&r>12&&hash(x,z,21)<.45)for(int y=-2-depth;y<=-1-depth;y++)set(x,y-1,z,"amethyst_block");
    }
    // 2. Starwell spire and lamp posts
    for(int y=0;y<=5;y++)set(0,y,0,y==5?"sea_lantern":"amethyst_block");
    set(0,6,0,"amethyst_cluster[facing=up,waterlogged=false]");
    for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){set(d[0],0,d[1],"budding_amethyst");set(d[0],1,d[1],"amethyst_cluster[facing=up,waterlogged=false]");}
    for(int k=0;k<6;k++){
        double a=tip(k)+Math.PI/6;int x=(int)Math.round(Math.cos(a)*8),z=(int)Math.round(Math.sin(a)*8);
        set(x,0,z,"polished_blackstone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]");
        set(x,1,z,"polished_blackstone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]");
        set(x,2,z,"pearlescent_froglight[axis=y]");
    }
    // 3. each garden: camp, trees, bushes, flowers, a pond
    for(int i=0;i<6;i++){
        String[] t=PALETTE[i];Random rng=new Random(4400+i);
        int cx=CAMPS[i][0],cz=CAMPS[i][1];
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            set(cx+x,-1,cz+z,Math.abs(x)==3||Math.abs(z)==3?"stripped_spruce_wood[axis=y]":"spruce_planks");
            for(int y=0;y<=5;y++)set(cx+x,y,cz+z,"air");
        }
        for(int sx:new int[]{-3,3})for(int sz:new int[]{-3,3}){
            for(int y=0;y<=2;y++)set(cx+sx,y,cz+sz,"spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]");
        }
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)set(cx+x,3,cz+z,(x+z+16)%2==0?t[6]:t[7]);
        set(cx,2,cz,"lantern[hanging=true,waterlogged=false]");
        set(cx-2,0,cz-2,"barrel[facing=up,open=false]");set(cx+2,0,cz-2,"chiseled_bookshelf[facing=north,slot_0_occupied=true,slot_1_occupied=false,slot_2_occupied=true,slot_3_occupied=true,slot_4_occupied=false,slot_5_occupied=true]");
        // trees and decor away from the lane and camp
        List<int[]> taken=new ArrayList<>();
        for(int n=0;n<3;n++){
            int[] p=spot(i,rng,taken,14,32,6);if(p==null)continue;taken.add(p);tree(i,p[0],p[1]);
        }
        // a little pond
        int[] pond=spot(i,rng,taken,16,28,7);
        if(pond!=null){taken.add(pond);
            for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
                if(x*x+z*z>5)continue;int gx=pond[0]+x,gz=pond[1]+z,top=ground(gx,gz);
                for(int y=top;y<=top+1;y++)set(gx,y,gz,"air");
                set(gx,top-1,gz,i==2?"ice":"water[level=0]");
                if(i!=2&&(x+z)%3==0)set(gx,top,gz,i==3?"air":"lily_pad");
            }
        }
        // bushes: the searchable hiding places
        int made=0;
        for(int tries=0;tries<1500&&made<18;tries++){
            int[] p=spot(i,rng,taken,11,40,4);if(p==null)continue;
            taken.add(p);made++;
            int top=ground(p[0],p[1]);double rx=1.4+rng.nextDouble()*1.1,rz=1.4+rng.nextDouble()*1.1;int hh=2+rng.nextInt(2);
            String leaf=rng.nextBoolean()?t[3]:t[4];
            for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)for(int y=0;y<hh;y++){
                double q=x*x/(rx*rx)+z*z/(rz*rz)+(y-.3)*(y-.3)/(hh*hh*.55);
                if(q<1){int gx=p[0]+x,gz=p[1]+z;int gt=ground(gx,gz);if(Math.hypot(gx,gz)<edge(Math.atan2(gz,gx))-1)set(gx,gt+y,gz,leaf);}
            }
            BUSHES.add(new int[]{i,p[0],p[1],top+hh});
        }
        // flowers and grass everywhere else
        for(int x=-R;x<=R;x++)for(int z=-R;z<=R;z++){
            if(wedge(x,z)!=i)continue;double r=Math.hypot(x,z);
            if(r<12||r>edge(Math.atan2(z,x))-1||lane(i,x,z)<2.4)continue;
            int top=ground(x,z);if(!get(x,top,z).equals("minecraft:air")||get(x,top-1,z).equals("minecraft:air"))continue;
            if(get(x,top-1,z).contains("water")||get(x,top-1,z).contains("ice")||get(x,top-1,z).contains("planks"))continue;
            double f=hash(x,z,31+i);
            if(f<.16)set(x,top,z,t[8+(int)(hash(x,z,41)*5)%5]);
        }
    }
 }
 static int[] spot(int i,Random rng,List<int[]> taken,int rmin,int rmax,int gap){
    for(int k=0;k<60;k++){
        double a=tip(i)+(rng.nextDouble()-.5)*Math.PI/3*.92,r=rmin+rng.nextDouble()*(rmax-rmin);
        int x=(int)Math.round(Math.cos(a)*r),z=(int)Math.round(Math.sin(a)*r);
        if(wedge(x,z)!=i||r>edge(Math.atan2(z,x))-3||lane(i,x,z)<3.8)continue;
        if(Math.hypot(x-CAMPS[i][0],z-CAMPS[i][1])<7)continue;
        boolean ok=true;for(int[] p:taken)if(Math.hypot(p[0]-x,p[1]-z)<gap){ok=false;break;}
        if(ok)return new int[]{x,z};
    }
    return null;
 }
 static void tree(int i,int x,int z){
    String[] t=PALETTE[i];int top=ground(x,z);
    if(i==1){ // giant mushroom
        for(int y=0;y<5;y++)set(x,top+y,z,t[5]);
        for(int a=-3;a<=3;a++)for(int b=-3;b<=3;b++){if(a*a+b*b>10)continue;set(x+a,top+5,z+b,"red_mushroom_block[down=false,east=true,north=true,south=true,up=true,west=true]");
            if(a*a+b*b>5)set(x+a,top+4,z+b,"red_mushroom_block[down=true,east=true,north=true,south=true,up=false,west=true]");}
        set(x,top+4,z,"shroomlight");return;
    }
    if(i==3){ // palm
        for(int y=0;y<6;y++)set(x+(y>3?1:0),top+y,z,t[5]);
        int px=x+1,py=top+6;set(px,py,z,t[3]);
        for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1},{2,0},{-2,0},{0,2},{0,-2}})set(px+d[0],py-(Math.abs(d[0]+d[1])==2?1:0),z+d[1],t[3]);
        set(px,py-1,z,"cocoa[age=2,facing=north]");return;
    }
    int hgt=i==2?7:5;
    for(int y=0;y<hgt;y++)set(x,top+y,z,t[5]);
    for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++)for(int y=hgt-3;y<=hgt;y++){
        int rr=i==2?(hgt-y+1):2;
        if(a*a+b*b<=rr*rr+(y==hgt?-3:1)&&!(a==0&&b==0&&y<hgt))set(x+a,top+y,z+b,i==2?t[3]:(a+b+y)%3==0?t[4]:t[3]);
    }
    if(i==4||i==0)set(x,top+hgt,z,t[3]);
 }
 static int center(int slot){return BASE-STRIDE*slot;}
 static int bushAt(int x,int y,int z){
    for(int k=0;k<BUSHES.size();k++){int[] b=BUSHES.get(k);if(Math.abs(b[1]-x)<=3&&Math.abs(b[2]-z)<=3&&y<=b[3]+1)return k;}
    return -1;
 }
 static volatile BlockData[] data;
 static BlockData[] palette(){
    BlockData[] d=data;
    if(d==null)synchronized(BrawlArena.class){if(data==null){BlockData[] o=new BlockData[PAL.size()];for(int i=0;i<o.length;i++)o[i]=Bukkit.createBlockData(PAL.get(i));data=o;}d=data;}
    return d;
 }
 static boolean generate(int x0,int z0,ChunkGenerator.ChunkData out){
    if(x0>BASE+STRIDE/2||x0<center(7)-STRIDE/2)return false;
    int slot=Math.floorDiv(BASE-(x0+8)+STRIDE/2,STRIDE);if(slot<0||slot>7)return true;
    if(z0>R||z0+15< -R)return true;
    int cx=center(slot);BlockData[] pal=palette();
    for(int i=0;i<16;i++)for(int j=0;j<16;j++){
        int x=x0+i-cx,z=z0+j;if(Math.abs(x)>R||Math.abs(z)>R)continue;
        for(int y=YMIN;y<=YMAX;y++){int k=Byte.toUnsignedInt(VOL[((y-YMIN)*W+z+R)*W+x+R]);if(k!=0)out.setBlock(i,100+y,j,pal[k]);}
    }
    return true;
 }
}
