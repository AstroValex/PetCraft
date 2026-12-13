package hop;
import java.util.*;
import org.bukkit.Material;
import org.bukkit.HeightMap;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import static org.bukkit.Material.*;

/** Pure, deterministic terrain. Generation never reads a live chunk or touches another chunk. */
final class Wilds extends ChunkGenerator {
 static final int EDGE=2560, SEA=98;
 static final int[][] sites={{-624,-340},{-1664,1152},{-1840,-1480},{-260,-1232},{624,-2112},{1860,-1152},{1200,1472}};
 static final String[] names={"Whispering Woods","Honeyveil","Mushroom Glen","Crystal Depths","Frostpeak","Moonfall","Lilywater"};
 static final Material[] floor={MOSS_BLOCK,GRASS_BLOCK,PODZOL,TUFF,SNOW_BLOCK,MOSS_BLOCK,GRASS_BLOCK};
 static final Material[] bark={DARK_OAK_LOG,OAK_LOG,MUSHROOM_STEM,DEEPSLATE_BRICKS,SPRUCE_LOG,WARPED_STEM,MANGROVE_LOG};
 static final Material[] crown={FLOWERING_AZALEA_LEAVES,OAK_LEAVES,RED_MUSHROOM_BLOCK,AMETHYST_BLOCK,SPRUCE_LEAVES,WARPED_WART_BLOCK,CHERRY_LEAVES};
 static final Material[] accents={VERDANT_FROGLIGHT,HONEYCOMB_BLOCK,SHROOMLIGHT,BUDDING_AMETHYST,BLUE_ICE,PEARLESCENT_FROGLIGHT,PINK_PETALS};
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
    double a=x+noise(x,z,217)*110,b=z+noise(z,x,211)*110;
    double best=Double.MAX_VALUE;int k=0;
    for(int i=0;i<sites.length;i++){
        double dx=a-sites[i][0],dz=b-sites[i][1],d=dx*dx+dz*dz;
        if(d<best){best=d;k=i;}
    }return k;
 }
 static double dist(int x,int z,int a,int b){double dx=x-a,dz=z-b;return Math.sqrt(dx*dx+dz*dz);}
 static int hub(int x,int z){return Math.max(Math.max(-80-x,x-138),Math.max(-72-z,z-96));}
 static int height(int x,int z){
    int margin=hub(x,z);if(margin<=0)return 99;
    double h=112+noise(x,z,240)*28+noise(x,z,94)*11+noise(x,z,38)*4+noise(x,z,14)*1.8;
    double ridge=1-Math.abs(noise(x+90,z,164));
    h+=smooth((-z-600)/1000.)*ridge*ridge*55;
    double stream=Math.abs(noise(x-291,z+114,380)+noise(x,z,90)*.09);
    h=93+(h-93)*smooth((stream-.016)/.17);
    // Maintain walkable grades on the winding road network, even through mountain country.
    double gap=roadGap(x,z);
    if(gap<88){
        double grade=101+6*noise(x,z,178)+smooth((-z-650)/1200.)*23;
        h=grade+(h-grade)*smooth((gap-5)/83.);
    }
    h=99+(h-99)*smooth(margin/95.);
    int cx=cell(x),cz=cell(z);
    double d=dist(x,z,pointX(cx,cz),pointZ(cx,cz));
    if(d<62&&exists(cx,cz))h=105+(h-105)*smooth((d-17)/45);
    for(int i=0;i<7;i++){
        int dx=x-sites[i][0],dz=z-sites[i][1];
        if(Math.abs(dx)<170&&Math.abs(dz)<170)h=99+(h-99)*smooth((Math.sqrt(dx*dx+dz*dz)-39)/130);
    }
    return Math.max(80,(int)Math.round(h));
 }
 static int[] near(int x,int z,java.util.function.BiPredicate<Integer,Integer> seen){
    double best=Double.MAX_VALUE;int[] result=null;
    for(int i=-7;i<=7;i++)for(int j=-7;j<=7;j++)if(exists(i,j)){
        double d=dist(x,z,pointX(i,j),pointZ(i,j));if(d<best&&!seen.test(i,j)){best=d;result=new int[]{i,j};}
    }
    return result;
 }
 static int cell(int n){return Math.floorDiv(n+160,320);}
 static int pointX(int a,int b){return a*320+hash(a+11,b)%93-46;}
 static int pointZ(int a,int b){return b*320+hash(a,b-12)%93-46;}
 static boolean exists(int a,int b){
    if(Math.abs(a)>7||Math.abs(b)>7||a==0&&b==0)return false;
    int x=pointX(a,b),z=pointZ(a,b);
    for(int[] s:sites)if(dist(x,z,s[0],s[1])<210)return false;
    return true;
 }
 static boolean oldCrossing(int x,int z,Material block){
    if(block!=SPRUCE_PLANKS&&block!=OCHRE_FROGLIGHT)return false;
    return hub(x,z)>0&&road(x,z)&&height(x,z)<=SEA&&
        block==(hash(x,z)%73==0?OCHRE_FROGLIGHT:SPRUCE_PLANKS);
 }
 static boolean road(int x,int z){return roadGap(x,z)<2.5;}
 static double roadGap(int x,int z){
    double u=x+32*noise(z,0,143),v=z+28*noise(x,1,127);
    return Math.min(Math.abs(Math.IEEEremainder(u,320)),Math.abs(Math.IEEEremainder(v,320)));
 }
 // A sparse overlay for the Great Tree and seven authored landmarks. Frozen before world creation.
 record Tile(int x,int y,int z,Material m){}
 final Map<Long,List<Tile>> drawings=new HashMap<>();
 static long key(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
 void draw(int x,int y,int z,Material m){
    drawings.computeIfAbsent(key(x>>4,z>>4),k->new ArrayList<>()).add(new Tile(x&15,100+y,z&15,m));
 }
 public int getBaseHeight(WorldInfo info,Random rnd,int x,int z,HeightMap type){return Math.max(SEA,height(x,z))+1;}
 public void generateNoise(WorldInfo info,Random random,int cx,int cz,ChunkData data){
    int x0=cx*16,z0=cz*16;
    if(x0< -EDGE-96||x0>=EDGE+96||z0< -EDGE-96||z0>=EDGE+96)return;
    data.setRegion(0,62,0,16,63,16,BEDROCK);
    data.setRegion(0,63,0,16,75,16,STONE);
    for(int i=0;i<16;i++)for(int j=0;j<16;j++){
        int x=x0+i,z=z0+j,y=height(x,z),k=area(x,z),n=hash(x,z);
        boolean path=hub(x,z)>0&&road(x,z);
        data.setRegion(i,75,j,i+1,y-3,j+1,STONE);
        data.setRegion(i,y-3,j,i+1,y,j+1,k==3?DEEPSLATE:DIRT);
        Material surface=hub(x,z)<=0?GRASS_BLOCK:y<=SEA?SAND:y>145?SNOW_BLOCK:floor[k];
        data.setBlock(i,y,j,path&&y>SEA?((n&3)==0?ROOTED_DIRT:COARSE_DIRT):surface);
        if(y<SEA)data.setRegion(i,y+1,j,i+1,SEA+1,j+1,WATER);
        if(path&&y>SEA&&n%73==0)data.setBlock(i,y,j,OCHRE_FROGLIGHT);
        if(y<SEA&&!path&&y>=SEA-3&&n%17==0)data.setBlock(i,SEA+1,j,LILY_PAD);
        if(y>SEA&&!path&&hub(x,z)>1&&n%11==0){
            Material plant=switch(k){
                case 2 -> n%2==0?RED_MUSHROOM:BROWN_MUSHROOM;
                case 3 -> AMETHYST_CLUSTER;
                case 4 -> SNOW;
                case 5 -> n%3==0?WARPED_FUNGUS:ALLIUM;
                default -> n%3==0?FERN:n%2==0?OXEYE_DAISY:CORNFLOWER;
            };
            data.setBlock(i,y+1,j,plant);
        }
    }
    // Reconstruct the same anchors on both sides of chunk seams. Only emit local voxels.
    Paint p=new Paint(data,x0,z0);
    for(int a=Math.floorDiv(x0-6,10);a<=Math.floorDiv(x0+21,10);a++)
    for(int b=Math.floorDiv(z0-6,10);b<=Math.floorDiv(z0+21,10);b++){
        int n=hash(a,b),x=a*10+2+n%6,z=b*10+2+(n/9)%6;
        if(n%5==0||Math.abs(x)<31&&z>=95&&z<124||hub(x,z)<6||road(x,z)||road(x-2,z)||road(x+2,z)||road(x,z-2)||road(x,z+2))continue;
        int y=height(x,z);if(y<=SEA)continue;
        int k=area(x,z);if(dist(x,z,sites[k][0],sites[k][1])<44)continue;
        if(exists(cell(x),cell(z))&&dist(x,z,pointX(cell(x),cell(z)),pointZ(cell(x),cell(z)))<19)continue;
        int h=7+n%10;
        p.box(x,y+1,z,x,y+h,z,bark[k]);
        if(k==3){
            for(int j=0;j<h;j++)p.disc(x,y+1+j,z,(h-j)/5,j>h-4?AMETHYST_BLOCK:DEEPSLATE);
        }else if(k==4){
            for(int j=0;j<9;j++)p.disc(x,y+h-6+j,z,4-j/2,SPRUCE_LEAVES);
            p.set(x,y+h+3,z,SNOW_BLOCK);
        }else{
            for(int j=-2;j<=2;j++)p.disc(x,y+h+j,z,5-Math.abs(j),crown[k]);
            if(k==1)p.box(x+1,y+h-5,z,x+2,y+h-3,z+1,HONEYCOMB_BLOCK);
            if(k==5||n%3==0){p.set(x+2,y+h-3,z,CHAIN);p.set(x+2,y+h-4,z,k==5?PEARLESCENT_FROGLIGHT:SHROOMLIGHT);}
        }
    }
    for(int a=cell(x0-18);a<=cell(x0+33);a++)for(int b=cell(z0-18);b<=cell(z0+33);b++)
        if(exists(a,b))p.relic(pointX(a,b),pointZ(a,b),hash(a,b)%5);
    var detail=drawings.get(key(cx,cz));
    if(detail!=null)for(Tile q:detail)data.setBlock(q.x,q.y,q.z,q.m);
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
    void relic(int x,int z,int type){
        if(x<ox-16||x>ox+31||z<oz-16||z>oz+31)return;
        disc(x,105,z,8,MOSSY_STONE_BRICKS);
        for(int dx:new int[]{-5,5})for(int dz:new int[]{-5,5}){
            int h=type==0?13:type==1?7:type==2?5:type==3?9:4;
            box(x+dx,106,z+dz,x+dx,105+h,z+dz,type%2==0?STONE_BRICKS:STRIPPED_SPRUCE_LOG);
            set(x+dx,106+h,z+dz,SEA_LANTERN);
        }
        switch(type){
            case 0 -> {for(int i=0;i<4;i++)disc(x,119+i,z,8-i,DARK_PRISMARINE);box(x,106,z-5,x,118,z-5,AMETHYST_BLOCK);}
            case 1 -> {for(int y=0;y<6;y++)box(x-7+y,113+y,z-7,x+7-y,113+y,z+7,y%2==0?MANGROVE_PLANKS:CHERRY_PLANKS);
                for(int d:new int[]{-3,3})box(x+d,106,z-4,x+d,108,z-1,BOOKSHELF);}
            case 2 -> {for(int j=0;j<6;j++)disc(x,111+j,z,7-j,RED_MUSHROOM_BLOCK);disc(x,110,z,3,SHROOMLIGHT);}
            case 3 -> {for(int j=0;j<28;j++){double a=j*Math.PI/14;set(x+(int)Math.round(5*Math.cos(a)),111+(int)Math.round(5*Math.sin(a)),z-4,j%4==0?SEA_LANTERN:AMETHYST_BLOCK);}}
            default -> {disc(x,105,z,5,WATER);disc(x,104,z,5,PRISMARINE);box(x-1,105,z-1,x+1,105,z+7,SPRUCE_PLANKS);}
        }
        // A small rest stop with a bench, cooking fire and stacked luggage.
        box(x+8,105,z+6,x+13,105,z+11,COARSE_DIRT);
        box(x+9,106,z+7,x+11,106,z+7,CHERRY_STAIRS);
        set(x+10,106,z+10,CAMPFIRE);set(x+13,106,z+7,HAY_BLOCK);
        set(x+13,107,z+7,LANTERN);
        disc(x,105,z,1,GOLD_BLOCK);set(x,105,z,OCHRE_FROGLIGHT);
    }
 }
}
