package hop;

import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.ChunkGenerator;

/** Starfall Isle: a six-pointed floating star. Each point is one animal's garden (meadow, mushroom glade,
 *  frost garden, oasis, cherry grove, mossy marsh) with a quest-giver's camp at the tip and bushes to search.
 *  Lanes run to the Starwell plaza in the middle where everyone meets. Every garden also has a star pad
 *  that flings you onto a floating islet with a secret bush, and a rainbow glass arch. Pure Java so tests can build it. */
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
 static final String[] GLASS={"red_stained_glass","orange_stained_glass","yellow_stained_glass","lime_stained_glass","light_blue_stained_glass","purple_stained_glass","magenta_stained_glass"};
 static final List<String> PAL=new ArrayList<>(List.of("minecraft:air"));
 static final Map<String,Integer> IDX=new HashMap<>(Map.of("minecraft:air",0));
 static final byte[] VOL=new byte[W*W*H];
 static final int[][] CAMPS=new int[6][];
 static final List<int[]> BUSHES=new ArrayList<>();   // wedge, x, z, top y, base y, sky (1 = on a floating islet)
 static final List<int[]> PADS=new ArrayList<>();     // x, z, y (pad surface), islet x, islet z, islet top
 static final List<int[]> ISLETS=new ArrayList<>();   // wedge, x, z, top y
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
    // the middle stays open: the Star Crate lands here, and a giant crystal floats above (runtime display)
    for(int[] d:new int[][]{{1,1},{-1,1},{1,-1},{-1,-1}}){set(d[0]*4,0,d[1]*4,"budding_amethyst");set(d[0]*4,1,d[1]*4,"amethyst_cluster[facing=up,waterlogged=false]");}
    for(int k=0;k<6;k++){
        double a=tip(k)+Math.PI/6;int x=(int)Math.round(Math.cos(a)*8),z=(int)Math.round(Math.sin(a)*8);
        set(x,0,z,"polished_blackstone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]");
        set(x,1,z,"polished_blackstone_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]");
        set(x,2,z,"pearlescent_froglight[axis=y]");
    }
    // 2b. lantern posts lining every lane, so the paths glow at night
    for(int i=0;i<6;i++){
        double ux=Math.cos(tip(i)),uz=Math.sin(tip(i)),nx=-uz,nz=ux;
        for(int tt=14;tt<=30;tt+=8)for(int sd=-1;sd<=1;sd+=2){
            int x=(int)Math.round(ux*tt+nx*sd*2.6),z=(int)Math.round(uz*tt+nz*sd*2.6),g=ground(x,z);
            if(!get(x,g,z).equals("minecraft:air"))continue;
            set(x,g,z,"spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]");
            set(x,g+1,z,"spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]");
            set(x,g+2,z,"lantern[hanging=false,waterlogged=false]");
        }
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
        List<int[]> taken=new ArrayList<>();
        dream(i,taken);
        // trees and decor away from the lane and camp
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
            int[] p=spot(i,rng,taken,10,42,tries<900?4:3);if(p==null)continue;
            taken.add(p);made++;
            int top=ground(p[0],p[1]);double rx=1.4+rng.nextDouble()*1.1,rz=1.4+rng.nextDouble()*1.1;int hh=2+rng.nextInt(2);
            String leaf=rng.nextBoolean()?t[3]:t[4];
            for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)for(int y=0;y<hh;y++){
                double q=x*x/(rx*rx)+z*z/(rz*rz)+(y-.3)*(y-.3)/(hh*hh*.55);
                if(q<1){int gx=p[0]+x,gz=p[1]+z;int gt=ground(gx,gz);if(Math.hypot(gx,gz)<edge(Math.atan2(gz,gx))-1)set(gx,gt+y,gz,leaf);}
            }
            BUSHES.add(new int[]{i,p[0],p[1],top+hh,top,0});
        }
        // flowers and grass everywhere else
        for(int x=-R;x<=R;x++)for(int z=-R;z<=R;z++){
            if(wedge(x,z)!=i)continue;double r=Math.hypot(x,z);
            if(r<12||r>edge(Math.atan2(z,x))-1||lane(i,x,z)<2.4)continue;
            int top=ground(x,z);if(!get(x,top,z).equals("minecraft:air")||get(x,top-1,z).equals("minecraft:air"))continue;
            if(get(x,top-1,z).contains("water")||get(x,top-1,z).contains("ice")||get(x,top-1,z).contains("planks"))continue;
            double f=hash(x,z,31+i);
            if(f<.26)set(x,top,z,t[8+(int)(hash(x,z,41)*5)%5]);
        }
    }
 }
 /** Dream features in every garden: a star pad that flings you up to a floating islet with a secret bush,
  *  and a glass rainbow arch over the lane. */
 static void dream(int i,List<int[]> taken){
    String[] t=PALETTE[i];
    double ux=Math.cos(tip(i)),uz=Math.sin(tip(i)),nx=-uz,nz=ux;int side=i%2==0?1:-1;
    int ix=(int)Math.round(ux*25+nx*side*9),iz=(int)Math.round(uz*25+nz*side*9),itop=8;
    for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
        double d=Math.hypot(x,z);if(d>4.3)continue;
        int depth=(int)Math.round((4.3-d)*1.1);
        for(int y=itop-depth;y<=itop;y++)set(ix+x,y,iz+z,y==itop?t[0]:y==itop-1?t[1]:hash(ix+x,y,iz+z)<.2?"glowstone":"amethyst_block");
        for(int y=itop+1;y<=YMAX;y++)set(ix+x,y,iz+z,"air");
    }
    // the secret bush on top
    for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)for(int y=0;y<2;y++)if(x*x+z*z+y*y*2<=5)set(ix+x,itop+1+y,iz+z,t[3]);
    set(ix+3,itop+1,iz,"lantern[hanging=false,waterlogged=false]");
    BUSHES.add(new int[]{i,ix,iz,itop+2,itop+1,1});ISLETS.add(new int[]{i,ix,iz,itop});
    taken.add(new int[]{ix,iz});
    // the star pad on the ground underneath, a little closer to the centre
    int px=(int)Math.round(ux*15+nx*side*6),pz=(int)Math.round(uz*15+nz*side*6),py=ground(px,pz);
    for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
        for(int y=Math.min(py,ground(px+x,pz+z))-1;y<py-1;y++)set(px+x,y,pz+z,t[1]);
        set(px+x,py-1,pz+z,x==0&&z==0?"pearlescent_froglight[axis=y]":"magenta_glazed_terracotta[facing="+new String[]{"north","east","south","west"}[(x+1+(z+1)*3)%4]+"]");
        for(int y=py;y<=py+3;y++)set(px+x,y,pz+z,"air");
    }
    PADS.add(new int[]{px,pz,py,ix,iz,itop});taken.add(new int[]{px,pz});
    // a rainbow glass arch over the lane
    int ax=(int)Math.round(ux*21),az=(int)Math.round(uz*21);
    for(int k=0;k<=24;k++){
        double a=Math.PI*k/24;double off=Math.cos(a)*4.5;int hy=(int)Math.round(Math.sin(a)*5.5);
        int x=(int)Math.round(ax+nx*off),z=(int)Math.round(az+nz*off);
        int g=ground(x,z);
        set(x,g+hy,z,GLASS[Math.min(6,k*7/25)]);
        if(k==0||k==24)for(int y=g;y<g+hy;y++)set(x,y,z,"amethyst_block");
    }
 }
 static boolean sky(int bush){return BUSHES.get(bush)[5]==1;}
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
    for(int k=0;k<BUSHES.size();k++){int[] b=BUSHES.get(k);if(Math.abs(b[1]-x)<=3&&Math.abs(b[2]-z)<=3&&y<=b[3]+1&&y>=b[4]-1)return k;}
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
