package hop;
import java.util.*;
import org.bukkit.Material;
import org.bukkit.HeightMap;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import static org.bukkit.Material.*;

/** Pure, deterministic terrain. Generation never reads a live chunk or touches another chunk. */
final class Wilds extends ChunkGenerator {
 static final org.bukkit.block.data.BlockData VINE_TIP=org.bukkit.Bukkit.createBlockData("minecraft:cave_vines[berries=true]"),VINE_TIP_DARK=org.bukkit.Bukkit.createBlockData("minecraft:cave_vines[berries=false]"),
    VINE_GLOW=org.bukkit.Bukkit.createBlockData("minecraft:cave_vines_plant[berries=true]"),VINE_PLAIN=org.bukkit.Bukkit.createBlockData("minecraft:cave_vines_plant[berries=false]"),
    MOSS_TIP=org.bukkit.Bukkit.createBlockData("minecraft:pale_hanging_moss[tip=true]"),MOSS_HANG=org.bukkit.Bukkit.createBlockData("minecraft:pale_hanging_moss[tip=false]");
 static int rx(int s,int u,int v){return switch(s){case 1->-v;case 2->-u;case 3->v;default->u;};}
 static int rz(int s,int u,int v){return switch(s){case 1->u;case 2->-v;case 3->-u;default->v;};}
 static final int[] gateX={-10,-10,10,10},gateZ={8,-10,-10,2},starX={-10,10,-10},starZ={-10,-10,10};
 static final int[] nestX={-29,26,11},nestZ={-9,-16,31};
 static final int EDGE=300, SEA=98;
 static final int[][] sites={{-205,-32},{-174,178},{-158,-190},{12,-225},{195,-163},{224,61},{67,221}};
 static final String[] names={"Whispering Woods","Honeyveil","Mushroom Glen","Crystal Depths","Frostpeak","Moonfall","Lilywater"};
 static final Material[] floor={MOSS_BLOCK,YELLOW_TERRACOTTA,MYCELIUM,DEEPSLATE_TILES,SNOW_BLOCK,PURPLE_TERRACOTTA,PRISMARINE};
 static final Material[] trail={ROOTED_DIRT,CUT_SANDSTONE,PODZOL,TUFF_BRICKS,CALCITE,BLUE_TERRACOTTA,PRISMARINE_BRICKS};
 static final Material[] bark={DARK_OAK_LOG,OAK_LOG,MUSHROOM_STEM,DEEPSLATE_BRICKS,SPRUCE_LOG,WARPED_STEM,MANGROVE_LOG};
 static final Material[] crown={FLOWERING_AZALEA_LEAVES,HONEYCOMB_BLOCK,RED_MUSHROOM_BLOCK,AMETHYST_BLOCK,SPRUCE_LEAVES,PURPLE_STAINED_GLASS,CHERRY_LEAVES};
 static final Material[] accents={VERDANT_FROGLIGHT,HONEYCOMB_BLOCK,SHROOMLIGHT,BUDDING_AMETHYST,BLUE_ICE,PEARLESCENT_FROGLIGHT,PINK_PETALS};
 static Material accentPlant(int k){
    return switch(k){case 0->FERN;case 1->DANDELION;case 2->RED_MUSHROOM;case 3->AMETHYST_CLUSTER;case 4->SNOW;case 5->ALLIUM;default->AZALEA;};
 }
 static int hash(int a,int b){
    int h=0x7d41c5d3^(a*0x9E3779B9)^(b*0x85EBCA6B);
    h=(h^(h>>>16))*0x7feb352d;h=(h^(h>>>15))*0x846ca68b;return (h^(h>>>16))&0x7fffffff;
 }
 static double smooth(double t){t=Math.max(0,Math.min(1,t));return t*t*(3-2*t);}
 static double noise(int x,int z,int scale){
    int a=Math.floorDiv(x,scale),b=Math.floorDiv(z,scale);
    double u=smooth((x-a*scale)/(double)scale),v=smooth((z-b*scale)/(double)scale);
    return (((1-u)*hash(a,b)+u*hash(a+1,b))*(1-v)+((1-u)*hash(a,b+1)+u*hash(a+1,b+1))*v)/1073741824.-1;
 }
 static int area(int x,int z){
    double a=x+noise(x,z,36)*8,b=z+noise(z,x,39)*8;
    double best=Double.MAX_VALUE;int k=0;
    for(int i=0;i<sites.length;i++){
        double dx=a-sites[i][0],dz=b-sites[i][1],d=dx*dx+dz*dz;
        if(d<best){best=d;k=i;}
    }return k;
 }
 static double dist(int x,int z,int a,int b){double dx=x-a,dz=z-b;return Math.sqrt(dx*dx+dz*dz);}
 static int hub(int x,int z){return Math.max(Math.max(-103-x,x-138),Math.max(-72-z,z-96));}
 static double vent(int x,int z){return dist(x,z,-55,205);}
 // Positive on land. Rounded corners and overlapping noise carve the coastline.
 static double shore(int x,int z){
    int a=Math.abs(x),b=Math.abs(z),outer=Math.max(a,b);
    if(outer<235)return EDGE-outer;
    return EDGE+2-outer-.64*Math.max(0,Math.min(a,b)-234)+11*noise(x+9,z,35)+4*noise(x,z-27,11);
 }
 static int along(int x,int z){return Math.abs(x)>Math.abs(z)?z:x;}
 static int spill(){
    int x=280;while(shore(x,43)>=0)x++;return x;
 }
 static int radial(int x,int z){return Math.max(Math.abs(x),Math.abs(z));}
 static double channel(int x,int z){
    return Math.abs(along(x,z)-43-2.6*Math.sin(radial(x,z)*.12));
 }
 static boolean falls(int x,int z){
    return radial(x,z)>=259&&channel(x,z)<5+1.4*noise(x,z,6);
 }
 static int keel(int x,int z,double gap,int surfaceY){
    return (int)Math.round(61+smooth((32-gap)/32)*(surfaceY-68)+noise(x,z,8)*3);
 }
 static boolean anchor(int x,int z,int n){
    if(dunes(x,z)<40||shore(x,z)<12||radial(x,z)>240&&channel(x,z)<27||vent(x,z)<47||n%5==0||Math.abs(x)<47&&z>=95&&z<131||hub(x,z)<-3||road(x,z)||road(x-2,z)||road(x+2,z)||road(x,z-2)||road(x,z+2))return false;
    int k=area(x,z);
    return height(x,z)>SEA&&dist(x,z,sites[k][0],sites[k][1])>=44&&
        (!exists(cell(x),cell(z))||dist(x,z,pointX(cell(x),cell(z)),pointZ(cell(x),cell(z)))>=19);
 }
 static boolean arch(int x,int z,int n,int y){
    return n%17==2&&Math.abs(height(x-2,z)-y)<=1&&Math.abs(height(x+2,z)-y)<=1;
 }
 static final int[][] seals={{70,-115},{114,-115},{92,-145}};
 static double dunes(int x,int z){return dist(x,z,92,-122);}
 static int height(int x,int z){
    int margin=hub(x,z);if(margin<=0)return 99;
    double h=103+noise(x,z,67)*10+noise(x,z,27)*4+noise(x,z,12)*1.4;
    h+=smooth((-z-70)/175.)*(1-Math.abs(noise(x,z,79)))*18;
    // A ring of high ridges broken by river passes, open around the central tree.
    double ridge=smooth((Math.hypot(x,z)-123)/149.);
    h+=ridge*(12+42*Math.pow(1-Math.abs(noise(x+82,z,62)),2));
    double stream=Math.abs(noise(x-31,z+21,92)+noise(x,z,31)*.12);
    h=94+(h-94)*smooth((stream-.025)/.24);
    h=99+(h-99)*smooth(margin/42.);
    h=99+(h-99)*smooth((roadGap(x,z)-3)/19);
    int cx=cell(x),cz=cell(z);
    double d=dist(x,z,pointX(cx,cz),pointZ(cx,cz));
    if(d<37&&exists(cx,cz))h=105+(h-105)*smooth((d-16)/21);
    for(int[] s:sites){
        double gap=dist(x,z,s[0],s[1]);
        if(gap<60)h=99+(h-99)*smooth((gap-38)/22);
    }
    double radius=vent(x,z);
    if(radius<68){
        double cone=radius<8?125:99+Math.max(0,39-radius)*.93;
        if(radius>11&&radius<38&&Math.abs(x+55)>3)cone+=noise(x,z,8)*3;
        h=cone+(h-cone)*smooth((radius-41)/27.);
    }
    if(radial(x,z)>235){
        double gap=shore(x,z);
        double edge=101+noise(x,z,19)*4+noise(x+31,z,7)*1.6;
        h+= (edge-h)*smooth((39-gap)/35);
        if(radial(x,z)>242&&channel(x,z)<31){
            double mix=smooth((radial(x,z)-242)/17.)*smooth((31-channel(x,z))/15.);
            h+=(104-h)*mix;
        }
        if(d<20&&exists(cx,cz))h=105+(h-105)*smooth((d-15)/5);
    }
    // Ease the eastern falls into Moonfall outside the chime court.
    double moon=dist(x,z,224,61);
    if(moon<46)h=99+(h-99)*smooth((moon-35)/11);
    double sand=dunes(x,z);
    if(sand<41)h=99+(h-99)*smooth((sand-28)/13)+noise(x,z,10)*smooth((sand-21)/8)*smooth((41-sand)/7)*3;
    return Math.max(80,(int)Math.round(h));
 }
 static int[] near(int x,int z,java.util.function.BiPredicate<Integer,Integer> seen){
    double best=Double.MAX_VALUE;int[] result=null;
    for(int i=-3;i<=3;i++)for(int j=-3;j<=3;j++)if(exists(i,j)){
        double d=dist(x,z,pointX(i,j),pointZ(i,j));if(d<best&&!seen.test(i,j)){best=d;result=new int[]{i,j};}
    }
    return result;
 }
 static int cell(int n){return Math.floorDiv(n+43,86);}
 static int pointX(int a,int b){return a*86+hash(a+11,b)%13-6;}
 static int pointZ(int a,int b){return b*86+hash(a,b-12)%13-6;}
 static boolean exists(int a,int b){
    if(Math.abs(a)>3||Math.abs(b)>3||a==0&&b==0)return false;
    int x=pointX(a,b),z=pointZ(a,b);
    if(hub(x,z)<37||vent(x,z)<81||shore(x,z)<20)return false;
    for(int[] s:sites)if(dist(x,z,s[0],s[1])<73)return false;
    return true;
 }
 static boolean road(int x,int z){return roadGap(x,z)<2.5;}
 static double roadGap(int x,int z){
    double gap=999;
    for(int[] s:sites){
        double length=Math.hypot(s[0],s[1]),t=(x*s[0]+z*s[1])/(length*length);
        if(t<0||t>1)continue;
        double side=(z*s[0]-x*s[1])/length;
        if(Math.abs(side)<20)gap=Math.min(gap,Math.abs(side+14*Math.sin(Math.PI*t)*noise(x,z,55)));
    }
    return gap;
 }
 // A sparse overlay for the Great Tree and seven authored landmarks. Frozen before world creation.
 record Tile(int x,int y,int z,Material m){}
 final Map<Long,List<Tile>> drawings=new HashMap<>();
 static long key(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
 void draw(int x,int y,int z,Material m){
    drawings.computeIfAbsent(key(x>>4,z>>4),k->new ArrayList<>()).add(new Tile(x&15,100+y,z&15,m));
 }
 public int getBaseHeight(WorldInfo info,Random rnd,int x,int z,HeightMap type){double gap=shore(x,z);return gap< -8?0:falls(x,z)?104:gap<0?0:Math.max(SEA,height(x,z))+1;}
 public void generateNoise(WorldInfo info,Random random,int cx,int cz,ChunkData data){
    int x0=cx*16,z0=cz*16;
    if(x0< -7900){
        int index=Math.floorDiv(-x0-14000+96,192);
        if(index<0||index>=24||z0< -55||z0>40)return;
        Arenas room=Arenas.rooms[index%3];
        for(int i=0;i<16;i++)for(int j=0;j<16;j++){
            int x=x0+i+14000+192*index,z=z0+j;
            if(Math.abs(x)>54||Math.abs(z)>40)continue;
            Material[] col=room.blocks[Arenas.cell(x,z)];
            for(int y=0;y<col.length;y++)if(col[y]!=null&&col[y]!=AIR)data.setBlock(i,99+y,j,col[y]);
        }
        return;
    }
    if(x0< -EDGE-96||x0>=EDGE+96||z0< -EDGE-96||z0>=EDGE+96)return;

    for(int i=0;i<16;i++)for(int j=0;j<16;j++){
        int x=x0+i,z=z0+j,y=height(x,z),k=area(x,z),n=hash(x,z);
        double gap=shore(x,z);
        if(gap<0){
            if(gap>=-8&&falls(x,z)){
                int foot=14+(int)Math.round(noise(x,z,10)*3);          // an even, gently rippled bottom edge
                data.setRegion(i,foot,j,i+1,104,j+1,WATER);
                if(n%9==0)data.setBlock(i,foot-1,j,SEA_LANTERN);
            }else if(gap>=-8&&radial(x,z)>=259&&channel(x,z)<8.5&&gap>-5){
                // mossy rock flanks hug the falls so there is never a slit of sky between water and cliff
                int top=100,low=60+(int)Math.round(noise(x,z,7)*4-gap*2);
                data.setRegion(i,low,j,i+1,top+1,j+1,n%3==0?MOSSY_COBBLESTONE:n%3==1?DARK_PRISMARINE:TUFF);
                if(n%13==0)data.setBlock(i,low+n%20,j,SEA_LANTERN);
            }
            continue;
        }
        int base=keel(x,z,gap,y);
        data.setBlock(i,base,j,gap>24?BEDROCK:n%4==0?MOSSY_COBBLESTONE:TUFF);
        if(falls(x,z)){
            data.setRegion(i,base+1,j,i+1,101,j+1,PRISMARINE);
            data.setBlock(i,100,j,n%11==0?SEA_LANTERN:PRISMARINE_BRICKS);
            data.setRegion(i,101,j,i+1,104,j+1,WATER);
            continue;
        }
        boolean sunwell=vent(x,z)<43;
        boolean path=!sunwell&&hub(x,z)>0&&road(x,z);
        data.setRegion(i,base+1,j,i+1,y-3,j+1,gap<24?(n%3==0?ANDESITE:TUFF):STONE);
        data.setRegion(i,y-3,j,i+1,y,j+1,k==3?DEEPSLATE:DIRT);
        int fringe=hub(x,z);
        int tint=area(x+n%19-9,z+(n/23)%19-9);
        // a wide, dithered hand-off from the central meadow into each biome's ground
        double blend=(fringe+16+noise(x,z,12)*9)/34.0;
        boolean meadow=blend<0||blend<1&&(n%1000)/1000.0>smooth(blend);
        Material surface=y<=SEA?SAND:meadow?GRASS_BLOCK:floor[tint];
        if(!meadow&&y>SEA&&noise(x,z,9)+.04*(n%9)>.48)surface=trail[tint];
        if(!sunwell&&!path&&gap>32&&y>=SEA-2&&y<=SEA+1&&fringe>0){
            double bank=noise(x+32,z,7)+.04*(n%7);
            if(y<=SEA)surface=bank>.43?CLAY:bank<-.28?GRAVEL:n%5==0?SANDSTONE:SAND;
            if(y==SEA+1&&bank>.27)surface=n%3==0?trail[tint]:floor[tint];
            if(y==SEA&&bank>.47&&n%5==0)data.setBlock(i,y+1,j,accentPlant(tint));
            if(y<SEA&&n%19==0)data.setBlock(i,y,j,SEA_LANTERN);
        }
        if(gap<26){
            path=false;
            surface=n%4==0?trail[tint]:floor[tint];
            if(n%13==0)data.setBlock(i,y+1,j,tint==4?SNOW:tint==3?AMETHYST_CLUSTER:tint==0?FERN:MOSS_CARPET);
        }
        if(sunwell){
            double rad=vent(x,z);
            if(rad<8)surface=n%4==0?SEA_LANTERN:WATER;
            else {
                double band=rad+noise(x,z,6)*5+n%4;
                if(band<13)surface=n%7==0?SHROOMLIGHT:POLISHED_BASALT;
                else if(band<23)surface=n%5==0?TUFF:BLACKSTONE;
                else if(band<30)surface=n%3==0?MOSS_BLOCK:ANDESITE;
                else if(band<36)surface=n%4==0?TUFF:MOSS_BLOCK;
                if(band<26&&Math.abs(x+55)>4&&Math.abs(Math.sin(Math.atan2(z-205,x+55)*4+rad*.07))<.086)surface=SHROOMLIGHT;
            }
        }
        if(y>SEA&&dunes(x,z)<35+noise(x,z,9)*5){
            data.setRegion(i,y-3,j,i+1,y,j+1,SANDSTONE);
            data.setBlock(i,y,j,n%13==0?SMOOTH_SANDSTONE:SAND);
            if(dunes(x,z)>22&&Math.abs(x-92)>3){
                if(n%48==1)data.setRegion(i,y+1,j,i+1,y+2+n%3,j+1,CACTUS);
                else if(n%17==3)data.setBlock(i,y+1,j,DEAD_BUSH);
            }
            continue;
        }
        data.setBlock(i,y,j,path&&y>SEA&&(roadGap(x,z)<1.6||n%3!=0)?trail[tint]:surface);
        if(y<SEA)data.setRegion(i,y+1,j,i+1,SEA+1,j+1,WATER);
        if(y<SEA&&y>=SEA-3&&n%8==1)data.setBlock(i,y+1,j,SEAGRASS);
        if(path&&y>SEA&&n%73==0)data.setBlock(i,y,j,OCHRE_FROGLIGHT);
        if(y<SEA&&!path&&y>=SEA-3&&n%17==0)data.setBlock(i,SEA+1,j,LILY_PAD);
        if(gap>=26&&!sunwell&&y>SEA&&!path&&hub(x,z)>1&&(n%5==0||(k<2&&n%7==1))&&dist(x,z,sites[k][0],sites[k][1])>35){
            Material plant=switch(k){
                case 2 -> n%2==0?RED_MUSHROOM:BROWN_MUSHROOM;
                case 3 -> n%3==0?AMETHYST_CLUSTER:SMALL_AMETHYST_BUD;
                case 4 -> n%3==0?BLUE_ORCHID:SNOW;
                case 5 -> n%3==0?WARPED_FUNGUS:ALLIUM;
                case 1 -> n%2==0?DANDELION:ORANGE_TULIP;
                case 6 -> n%2==0?PINK_TULIP:AZURE_BLUET;
                default -> n%3==0?FERN:n%2==0?OXEYE_DAISY:CORNFLOWER;
            };
            data.setBlock(i,y+1,j,k<2&&n%7==1?SHORT_GRASS:plant);
        }
    }
    // Reconstruct the same anchors on both sides of chunk seams. Only emit local voxels.
    Paint p=new Paint(data,x0,z0);
    for(int a=Math.floorDiv(x0-6,10);a<=Math.floorDiv(x0+21,10);a++)
    for(int b=Math.floorDiv(z0-6,10);b<=Math.floorDiv(z0+21,10);b++){
        int n=hash(a,b),x=a*10+2+n%6,z=b*10+2+(n/9)%6;
        if(!anchor(x,z,n))continue;
        int y=height(x,z),k=area(x,z);
        if(arch(x,z,n,y)){
            p.box(x-1,y,z,x+1,y,z,trail[k]);p.box(x-1,y+1,z,x+1,y+2,z,AIR);
            for(int d:new int[]{-2,2})p.box(x+d,height(x+d,z),z,x+d,y+3,z,MOSSY_STONE_BRICKS);
            p.box(x-2,y+4,z,x+2,y+4,z,STONE_BRICKS);p.set(x,y+4,z,CHISELED_STONE_BRICKS);
            p.set(x,y+3,z,OCHRE_FROGLIGHT);p.set(x-2,y+5,z,MOSS_BLOCK);continue;
        }
        if(n%19==3&&k!=3&&height(x+3,z)==y){
            p.box(x,y+1,z,x+3,y+1,z,bark[k]);p.set(x,y+2,z,bark[k]);p.set(x+2,y+2,z,MOSS_CARPET);continue;
        }
        int h=9+n%13;
        switch(k){
            case 0 -> ancient(p,x,y,z,n);
            case 1 -> {if(n%3==0)flower(p,x,y,z,n);else honey(p,x,y,z,n);}
            case 2 -> mushroom(p,x,y,z,n);
            case 4 -> {if(n%4==0)iceSpike(p,x,y,z,n);else spruce(p,x,y,z,n);}
            case 5 -> moonTree(p,x,y,z,n);
            case 6 -> blossom(p,x,y,z,n);
            default -> {
                h=4+n%10;
                for(int arm=-1;arm<=1;arm++){
                    int tip=arm==0?h:3+(n/7)%5;
                    for(int j=0;j<tip;j++){
                        int dx=arm*(2+j/3);
                        p.disc(x+dx,y+1+j,z+arm,Math.min(2,(tip-j)/3),j<2?TUFF:j==tip-1?BUDDING_AMETHYST:j%4==2?PURPLE_STAINED_GLASS:AMETHYST_BLOCK);
                    }
                    p.set(x+arm*(2+(tip-1)/3),y+1+tip,z+arm,arm==0?PEARLESCENT_FROGLIGHT:AMETHYST_CLUSTER);
                }
                for(int u=-4;u<=4;u++)for(int v=-4;v<=4;v++){
                    if(u*u+v*v>17)continue;
                    int floorY=height(x+u,z+v);
                    if(floorY<y&&u*u+v*v<=10)p.box(x+u,floorY+1,z+v,x+u,y,z+v,DEEPSLATE);
                }
            }
        }
    }
    for(int a=cell(x0-18);a<=cell(x0+33);a++)for(int b=cell(z0-18);b<=cell(z0+33);b++)
        if(exists(a,b))p.relic(pointX(a,b),pointZ(a,b),hash(a,b)%5);
    Caves.carve(p,x0,z0);
    underside(p,x0,z0);
    Wonders.build(p,x0,z0);
    // Four river crossings with paired lookout arches and hanging lamps.
    for(int side=0;side<4;side++){
        int a=side%2==0?1:0,b=1-a,sign=side<2?1:-1;
        if(Math.abs(x0+8-(a*sign*275+b*43))>36||Math.abs(z0+8-(b*sign*275+a*43))>36)continue;
        for(int u=-11;u<=11;u++)for(int v=-2;v<=2;v++){
            int x=a*sign*(272+v)+b*(43+u),z=b*sign*(272+v)+a*(43+u);
            int region=area(x,z);
            Material frame=region==3?POLISHED_DEEPSLATE:region==4?CALCITE:region==5?WARPED_PLANKS:bark[region];
            p.set(x,104,z,Math.abs(v)==2?frame:trail[region]);
            if(Math.abs(v)<2)p.box(x,105,z,x,108,z,AIR);
            if(Math.abs(v)==2){
                p.set(x,105,z,region==3?DEEPSLATE_BRICK_WALL:region==6?MANGROVE_FENCE:WARPED_FENCE);
                if(Math.abs(u)==9){
                    p.box(x,101,z,x,109,z,frame);p.set(x,110,z,region==3?PEARLESCENT_FROGLIGHT:OCHRE_FROGLIGHT);
                }else if(u%5==0)p.set(x,106,z,LANTERN);
            }
            if(Math.abs(u)==9)p.set(x,109,z,frame);
            if(u==0&&v==2){
                p.set(x,105,z,NOTE_BLOCK);p.set(x,106,z,AIR);
            }
        }
    }
    var detail=drawings.get(key(cx,cz));
    if(detail!=null)for(Tile q:detail)data.setBlock(q.x,q.y,q.z,q.m);
 }

 // ------------------------------------------------------------------ the glowing underside
 static final org.bukkit.block.data.BlockData CHAIN_V=org.bukkit.Bukkit.createBlockData("minecraft:iron_chain[axis=y]"),
    LANTERN_H=org.bukkit.Bukkit.createBlockData("minecraft:lantern[hanging=true]"),SOUL_H=org.bukkit.Bukkit.createBlockData("minecraft:soul_lantern[hanging=true]");
 static final Material[] SPIKE={MOSSY_COBBLESTONE,SANDSTONE,TUFF,AMETHYST_BLOCK,PACKED_ICE,CRYING_OBSIDIAN,PRISMARINE};
 static final Material[] TIP={VERDANT_FROGLIGHT,OCHRE_FROGLIGHT,SHROOMLIGHT,PEARLESCENT_FROGLIGHT,BLUE_ICE,PEARLESCENT_FROGLIGHT,SEA_LANTERN};
 /** Under the island: hanging rock spires tipped with light, glowing root curtains and lanterns on long chains. */
 static void underside(Paint p,int x0,int z0){
    for(int a=Math.floorDiv(x0-8,12);a<=Math.floorDiv(x0+23,12);a++)for(int b=Math.floorDiv(z0-8,12);b<=Math.floorDiv(z0+23,12);b++){
        int n=hash(a*5+3,b*7-11),x=a*12+n%9,z=b*12+(n/9)%9;
        double gap=shore(x,z);if(gap<6||falls(x,z))continue;
        int top=height(x,z),base=keel(x,z,gap,top),k=area(x,z);
        if(hub(x,z)<-20)k=0;
        int kind=n%5;
        if(kind<=1){   // a hanging spire, wide at the root, tipped with a glowing crystal
            int len=6+n%12;double r0=2.2+(n%3)*.6;
            for(int d=0;d<len;d++){
                double r=r0*(1-d/(double)len);int y=base-d;
                for(int u=-3;u<=3;u++)for(int v=-3;v<=3;v++)if(u*u+v*v<=r*r+.3)p.set(x+u,y,z+v,d>len-3?TIP[k]:(d+u+v)%4==0?TIP[k]:SPIKE[k]);
            }
            p.set(x,base-len,z,TIP[k]);
        }else if(kind==2){ // a lantern on a long chain
            int len=3+n%9;
            for(int d=1;d<len;d++)p.put(x,base-d,z,CHAIN_V);
            p.put(x,base-len,z,k==4||k==5?SOUL_H:LANTERN_H);
        }else{          // curtains of glow berries
            for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++){
                int q=hash(x+u,z+v);if(q%3!=0)continue;
                int bx=x+u,bz=z+v,bb=keel(bx,bz,shore(bx,bz),height(bx,bz));
                int len=2+q%7;
                for(int d=1;d<=len;d++)p.put(bx,bb-d,bz,d==len?VINE_TIP:(d%2==0?VINE_GLOW:VINE_PLAIN));
            }
        }
    }
 }
 // ------------------------------------------------------------------ biome trees (radius <= 6 for seams)
 /** Whispering Woods: a thick, ancient tree with limbs, a layered azalea canopy and glow-berry vines. */
 static void ancient(Paint p,int x,int y,int z,int n){
    int h=10+n%7;
    p.box(x,y+1,z,x+1,y+h,z+1,DARK_OAK_LOG);
    for(int[] r:new int[][]{{-1,0},{2,1},{0,-1},{1,2}})p.set(x+r[0],y+1,z+r[1],DARK_OAK_WOOD);
    int[][] limbs={{-1,-1},{2,-1},{-1,2},{2,2}};
    for(int i=0;i<4;i++){
        if((n>>i)%3==0)continue;
        int lx=x+limbs[i][0],lz=z+limbs[i][1],ly=y+h-3+i%2;
        int ex=lx+(limbs[i][0]<0?-2:2),ez=lz+(limbs[i][1]<0?-2:2);
        p.set(lx,ly,lz,DARK_OAK_WOOD);p.set((lx+ex)/2,ly+1,(lz+ez)/2,DARK_OAK_WOOD);
        p.blob(ex,ly+2,ez,2.6,1.7,2.6,AZALEA_LEAVES,FLOWERING_AZALEA_LEAVES,n+i);
        for(int v=0;v<3;v++)p.hang(ex-1+v,ly,ez+(v%2==0?2:-2),2+(n+v)%3,(n+v)%2==0);
    }
    p.blob(x,y+h+1,z,4.2,2.4,4.2,FLOWERING_AZALEA_LEAVES,AZALEA_LEAVES,n);
    p.blob(x+1,y+h+3,z+1,2.6,1.6,2.6,AZALEA_LEAVES,FLOWERING_AZALEA_LEAVES,n+5);
    for(int v=-3;v<=3;v+=2)p.hang(x+v,y+h-1,z+(v==-1||v==1?4:-3),2+(n>>v+3)%4,true);
    for(int u=-2;u<=3;u++)for(int w=-2;w<=3;w++)if(p.at(x+u,y+1,z+w)==AIR&&(u+w+n)%3==0)p.set(x+u,y+1,z+w,MOSS_CARPET);
 }
 /** Honeyveil: oak with a honey canopy, bee nest and honey drips. */
 static void honey(Paint p,int x,int y,int z,int n){
    int h=8+n%6;
    p.box(x,y+1,z,x,y+h,z,OAK_LOG);p.set(x+1,y+h-3,z,OAK_LOG);p.set(x-1,y+h-2,z,OAK_LOG);
    p.blob(x,y+h+1,z,3.8,2.2,3.8,OAK_LEAVES,HONEYCOMB_BLOCK,n);
    p.blob(x+(n%3-1)*2,y+h+3,z+(n/3%3-1)*2,2.4,1.5,2.4,OAK_LEAVES,FLOWERING_AZALEA_LEAVES,n+3);
    p.set(x,y+h-3,z-1,BEE_NEST);
    for(int i=0;i<4;i++){int u=x+(i%2==0?-2:2),w=z+(i<2?-2:2);p.set(u,y+h-1,w,HONEY_BLOCK);if((n+i)%2==0)p.set(u,y+h-2,w,HONEY_BLOCK);}
 }
 /** Honeyveil: a giant sunflower with a glowing heart. */
 static void flower(Paint p,int x,int y,int z,int n){
    int h=7+n%6;
    p.box(x,y+1,z,x,y+h,z,BAMBOO_BLOCK);
    p.blob(x+1,y+h/2,z,1.6,.8,1.6,AZALEA_LEAVES,null,n);p.blob(x-1,y+h/2+2,z,1.4,.7,1.4,AZALEA_LEAVES,null,n+1);
    for(int u=-4;u<=4;u++)for(int w=-4;w<=4;w++){
        double d=Math.hypot(u,w);
        if(d<=1.5)p.set(x+u,y+h+1,z+w,d<.8?OCHRE_FROGLIGHT:BROWN_MUSHROOM_BLOCK);
        else if(d<=3.6)p.set(x+u,y+h+1,z+w,(int)((Math.atan2(w,u)+Math.PI)*8/Math.PI)%2==0?YELLOW_WOOL:HONEYCOMB_BLOCK);
        else if(d<=4.3&&(int)((Math.atan2(w,u)+Math.PI)*8/Math.PI)%2==0)p.set(x+u,y+h,z+w,YELLOW_WOOL);
    }
 }
 /** Mushroom Glen: tall domed mushrooms (red, brown or glowing teal) with lit gills. */
 static void mushroom(Paint p,int x,int y,int z,int n){
    int h=7+n%8,kind=n%3;
    int lean=(n/5)%3-1;
    for(int j=1;j<=h;j++)p.set(x+(j>h/2?lean:0),y+j,z,MUSHROOM_STEM);
    int cx=x+lean,cy=y+h;
    Material cap=kind==0?RED_MUSHROOM_BLOCK:kind==1?BROWN_MUSHROOM_BLOCK:WARPED_WART_BLOCK;
    if(kind==1){
        p.disc(cx,cy+1,z,5,cap);p.disc(cx,cy+2,z,3,cap);
        for(int i=0;i<8;i++){double a=i*Math.PI/4;p.set(cx+(int)Math.round(Math.cos(a)*3),cy,z+(int)Math.round(Math.sin(a)*3),SHROOMLIGHT);}
    }else{
        p.blob(cx,cy+1,z,4.4,3.2,4.4,cap,kind==2?SEA_LANTERN:null,n);
        for(int u=-5;u<=5;u++)for(int w=-5;w<=5;w++)for(int j=-3;j<=0;j++){
            double d=Math.hypot(u,w);
            if(d<3.3&&j>=-3)p.set(cx+u,cy+1+j,z+w,j==0&&d<1?MUSHROOM_STEM:AIR);
        }
        for(int i=0;i<10;i++){double a=i*Math.PI/5;p.set(cx+(int)Math.round(Math.cos(a)*3),cy+1,z+(int)Math.round(Math.sin(a)*3),kind==2?VERDANT_FROGLIGHT:SHROOMLIGHT);}
        if(kind==2)for(int i=0;i<4;i++)p.hang(cx+(i<2?-3:3),cy,z+(i%2==0?-1:1),2+(n+i)%2,true);
    }
 }
 /** Frostpeak: a layered snowy spruce. */
 static void spruce(Paint p,int x,int y,int z,int n){
    int h=12+n%8;
    p.box(x,y+1,z,x,y+h,z,SPRUCE_LOG);
    for(int j=0;j<h-2;j++){
        int t=h-j,r=Math.min(4,1+t/3)-(j%2);
        if(r<=0||j<3)continue;
        p.disc(x,y+j,z,r,SPRUCE_LEAVES);
        if(j%2==1)p.disc(x,y+j+1,z,Math.max(0,r-1),SNOW);
    }
    p.set(x,y+h,z,SPRUCE_LEAVES);p.set(x,y+h+1,z,SNOW);
 }
 /** Frostpeak: a glassy ice spike. */
 static void iceSpike(Paint p,int x,int y,int z,int n){
    int h=9+n%9;
    for(int j=0;j<h;j++){
        int r=Math.max(0,(h-j)/4);
        p.disc(x,y+1+j,z,r,j%5==2?BLUE_ICE:PACKED_ICE);
    }
    // root the spike: fill under its wide base down to the slope so nothing hangs in the air
    int r0=Math.max(0,h/4);
    for(int u=-r0;u<=r0;u++)for(int v=-r0;v<=r0;v++)if(u*u+v*v<=r0*r0+r0)for(int yy=y;yy>height(x+u,z+v);yy--)p.set(x+u,yy,z+v,PACKED_ICE);
    p.set(x,y+h+1,z,BLUE_ICE);
 }
 /** Moonfall: a spiralling warped trunk under a pale, moonlit canopy with hanging moss and lantern moons. */
 static void moonTree(Paint p,int x,int y,int z,int n){
    int h=10+n%7;
    for(int j=1;j<=h;j++){
        double a=j*.55+n;int ox=(int)Math.round(Math.cos(a)*.9),oz=(int)Math.round(Math.sin(a)*.9);
        p.set(x+ox,y+j,z+oz,WARPED_STEM);
    }
    p.blob(x,y+h+1,z,4.5,2.3,4.5,PALE_OAK_LEAVES,PURPLE_STAINED_GLASS,n);
    p.blob(x-1,y+h+3,z+1,2.6,1.4,2.6,PALE_OAK_LEAVES,null,n+2);
    for(int i=0;i<6;i++){
        int u=x+(int)Math.round(Math.cos(i*1.05+n)*3.4),w=z+(int)Math.round(Math.sin(i*1.05+n)*3.4);
        int len=2+(n+i)%4;
        for(int k=0;k<len;k++){if(p.at(u,y+h-k,w)!=AIR)break;p.put(u,y+h-k,w,k==len-1?MOSS_TIP:MOSS_HANG);}
    }
    p.set(x+3,y+h-1,z,IRON_CHAIN);p.set(x+3,y+h-2,z,PEARLESCENT_FROGLIGHT);
    p.set(x-3,y+h,z-1,IRON_CHAIN);p.set(x-3,y+h-1,z-1,PEARLESCENT_FROGLIGHT);
 }
 /** Lilywater: a cherry blossom with a wide umbrella canopy and petals underfoot. */
 static void blossom(Paint p,int x,int y,int z,int n){
    int h=6+n%4,dir=n%4;
    int[] d={1,0,-1,0,0,1,0,-1};
    p.box(x,y+1,z,x,y+h,z,CHERRY_LOG);
    int bx=x+d[dir*2]*2,bz=z+d[dir*2+1]*2;
    p.set(x+d[dir*2],y+h-1,z+d[dir*2+1],CHERRY_WOOD);p.set(bx,y+h,bz,CHERRY_WOOD);
    p.blob(x,y+h+1,z,4.6,1.7,4.6,CHERRY_LEAVES,null,n);
    p.blob(bx,y+h+2,bz,2.8,1.3,2.8,CHERRY_LEAVES,null,n+1);
    for(int i=0;i<10;i++){
        double a=i*Math.PI/5;int u=x+(int)Math.round(Math.cos(a)*4.4),w=z+(int)Math.round(Math.sin(a)*4.4);
        if((n+i)%2==0&&p.at(u,y+h,w)==AIR)p.set(u,y+h,w,CHERRY_LEAVES);
    }
    for(int u=-4;u<=4;u++)for(int w=-4;w<=4;w++)if(p.at(x+u,y+1,z+w)==AIR&&hash(x+u,z+w)%3==0&&u*u+w*w<=16)p.set(x+u,y+1,z+w,PINK_PETALS);
 }
 static class Paint {
    final ChunkData data; final int ox,oz;
    Paint(ChunkData d,int x,int z){data=d;ox=x;oz=z;}
    void set(int x,int y,int z,Material m){if((x-ox>>>4)==0&&(z-oz>>>4)==0)data.setBlock(x-ox,y,z-oz,m);}
    void box(int x,int y,int z,int u,int v,int w,Material m){
        int a=Math.max(0,x-ox),b=Math.max(0,z-oz),c=Math.min(16,u-ox+1),d=Math.min(16,w-oz+1);
        if(a<c&&b<d)data.setRegion(a,y,b,c,v+1,d,m);
    }
    void disc(int x,int y,int z,int r,Material m){
        for(int i=Math.max(-r,ox-x);i<=Math.min(r,ox+15-x);i++)for(int j=Math.max(-r,oz-z);j<=Math.min(r,oz+15-z);j++)
            if(i*i+j*j<=r*r+1)set(x+i,y,z+j,m);
    }
    void put(int x,int y,int z,org.bukkit.block.data.BlockData d){if((x-ox>>>4)==0&&(z-oz>>>4)==0)data.setBlock(x-ox,y,z-oz,d);}
    Material at(int x,int y,int z){return (x-ox>>>4)==0&&(z-oz>>>4)==0?data.getType(x-ox,y,z-oz):AIR;}
    /** Ellipsoid with a ragged, hand-placed looking edge. alt replaces some blocks for texture. */
    void blob(int x,int y,int z,double rx,double ry,double rz,Material m,Material alt,int seed){
        int a=(int)Math.ceil(rx),b=(int)Math.ceil(ry),c=(int)Math.ceil(rz);
        for(int i=-a;i<=a;i++)for(int j=-b;j<=b;j++)for(int k=-c;k<=c;k++){
            double d=(i*i)/(rx*rx)+(j*j)/(ry*ry)+(k*k)/(rz*rz);
            int hh=hash(x+i+seed*7,(y+j)*31+z+k);
            if(d>1.05||d>.72&&hh%5==0)continue;
            set(x+i,y+j,z+k,alt!=null&&hh%7<2?alt:m);
        }
    }
    void hang(int x,int y,int z,int len,boolean glow){
        for(int k=0;k<len;k++){
            if(at(x,y-k,z)!=AIR)return;
            put(x,y-k,z,k==len-1?(glow?VINE_TIP:VINE_TIP_DARK):(glow&&k%2==0?VINE_GLOW:VINE_PLAIN));
        }
    }
    void relic(int x,int z,int type){
        if(x<ox-16||x>ox+31||z<oz-16||z>oz+31)return;
        disc(x,106,z,15,AIR);
        int k=area(x,z);disc(x,105,z,8,trail[k]);
        if(type==1){
            disc(x,105,z,9,DARK_OAK_PLANKS);
            disc(x,105,z,6,STRIPPED_SPRUCE_WOOD);
            box(x-1,105,z-7,x+1,105,z+8,RED_WOOL);
            for(int d:new int[]{-1,1})for(int f:new int[]{-1,1}){
                int u=x+d*5,v=z+f*5;
                box(u-1,113,v-1,u+1,114,v+1,FLOWERING_AZALEA_LEAVES);
                box(u+d,109,v,u+d,112,v,OAK_LEAVES);
                set(u+d,108,v,SHROOMLIGHT);
                box(x+d*3,113,z+f*4,x+d*3,114,z+f*4,IRON_CHAIN);
                set(x+d*3,112,z+f*4,OCHRE_FROGLIGHT);
            }
        }
        for(int dx:new int[]{-5,5})for(int dz:new int[]{-5,5}){
            int h=type==0?6:type==1?7:type==2?5:type==3?9:4;
            box(x+dx,106,z+dz,x+dx,105+h,z+dz,type%2==0?STONE_BRICKS:STRIPPED_SPRUCE_LOG);
            set(x+dx,106+h,z+dz,SEA_LANTERN);
        }
        switch(type){
            case 0 -> {
                for(int d:new int[]{-5,5}){
                    box(x+d,112,z-5,x+d,112,z+5,bark[k]);
                    box(x-5,112,z+d,x+5,112,z+d,bark[k]);
                }
                for(int j=-4;j<=4;j+=2)box(x+j,113,z-5,x+j,113,z+5,crown[k]);
                box(x,111,z,x,112,z,IRON_CHAIN);set(x,110,z,PEARLESCENT_FROGLIGHT);
            }
            case 1 -> {
                for(int ring=0;ring<32;ring++){
                    int u=(int)Math.round(Math.cos(ring*Math.PI/16)*8),v=(int)Math.round(Math.sin(ring*Math.PI/16)*8);
                    if(Math.abs(u)<2||Math.abs(v)<2)continue;
                    box(x+u,106,z+v,x+u,113,z+v,ring%3==0?STRIPPED_SPRUCE_LOG:BOOKSHELF);
                    set(x+u,114,z+v,OCHRE_FROGLIGHT);
                }
                for(int j=0;j<7;j++)disc(x,115+j,z,9-j,j%2==0?DARK_PRISMARINE:WARPED_PLANKS);
                box(x-2,115,z-2,x+2,121,z+2,CYAN_STAINED_GLASS);
                for(int d:new int[]{-4,4})for(int v:new int[]{-3,3}){
                    box(x+d,106,z+v,x+d,107,z+v,BOOKSHELF);set(x+d,108,z+v,LANTERN);
                }
                box(x-2,105,z-3,x+2,105,z-1,STRIPPED_DARK_OAK_LOG);
                box(x-1,105,z-3,x+1,105,z-1,POLISHED_BLACKSTONE_BRICKS);
                set(x,105,z-2,GOLD_BLOCK);set(x,106,z-2,LECTERN);
                for(int d:new int[]{-1,1}){
                    box(x+d*2,105,z-4,x+d*2,105,z+4,CUT_COPPER);
                    box(x+d*4,110,z-4,x+d*4,110,z+4,STRIPPED_SPRUCE_LOG);
                    for(int j=-4;j<=4;j+=2)box(x+d*4,111,z+j,x+d*4,114,z+j,BOOKSHELF);
                    box(x+d*2,112,z-2,x+d*2,114,z-2,IRON_CHAIN);
                    set(x+d*2,111,z-2,OCHRE_FROGLIGHT);
                }
                box(x,112,z-5,x,114,z-5,IRON_CHAIN);set(x,111,z-5,PEARLESCENT_FROGLIGHT);
            }
            case 2 -> {for(int j=0;j<6;j++)disc(x,111+j,z,7-j,RED_MUSHROOM_BLOCK);disc(x,110,z,3,SHROOMLIGHT);}
            case 3 -> {for(int j=0;j<28;j++){double a=j*Math.PI/14;set(x+(int)Math.round(5*Math.cos(a)),111+(int)Math.round(5*Math.sin(a)),z-4,j%4==0?SEA_LANTERN:AMETHYST_BLOCK);}}
            default -> {disc(x,105,z,5,WATER);disc(x,104,z,5,PRISMARINE);box(x-1,105,z-1,x+1,105,z+7,SPRUCE_PLANKS);}
        }
        if(type!=1)for(int i=-2;i<=2;i++){
            int u=x+i*3,v=z-11+Math.abs(i);
            int top=107+Math.floorMod(i+x,4);
            box(u,106,v,u,top,v,CRACKED_STONE_BRICKS);
            set(u,top+1,v,MOSSY_STONE_BRICK_SLAB);
            if(i%2==0)set(u+1,106,v,FLOWERING_AZALEA_LEAVES);
        }
        for(int u=-3;u<=3;u++)for(int v=-2;v<=2;v++)if(u*u+v*v<=10)
            set(x+10+u,105,z+8,(u+v)%3==0?trail[k]:floor[k]);
        // South-facing loveseats with raised arms, a planted back and an open view.
        for(int u=7;u<=13;u++){
            set(x+u,105,z+7,trail[k]);
            set(x+u,106,z+7,u==7||u==10||u==13?SPRUCE_SLAB:CHERRY_STAIRS);
            set(x+u,106,z+6,u%3==0?FLOWERING_AZALEA_LEAVES:bark[k]);
            if(u==7||u==13)set(x+u,107,z+6,LANTERN);
            for(int v=9;v<=15;v++)box(x+u,107,z+v,x+u,110,z+v,AIR);
        }
        set(x+10,106,z+9,k==3||k==4?SOUL_CAMPFIRE:CAMPFIRE);
        set(x+13,106,z+8,bark[k]);set(x+13,107,z+8,LANTERN);
        disc(x,105,z,1,PRISMARINE);set(x,105,z,OCHRE_FROGLIGHT);
    }
 }
}
