package hop;
import java.util.*;
import org.bukkit.Material;
import static org.bukkit.Material.*;

// Immutable room blueprints, shared across match slots and emitted one chunk at a time.
final class Arenas {
 static final int W=109,D=81;
 static int cell(int x,int z){return (x+54)*D+z+40;}
 static final Arenas[] rooms={new Arenas(0),new Arenas(1),new Arenas(2)};
 final Material[][] blocks=new Material[W*D][20];
 void box(int x,int y,int z,int a,int b,int c,Material m){
    for(int i=x;i<=a;i++)for(int j=z;j<=c;j++)Arrays.fill(blocks[cell(i,j)],y+1,b+2,m);
 }
 Arenas(int game){
    if(game==1){house();return;}
    for(int x=-32;x<=32;x++)box(x,-1,-22,x,-1,22,game==0?(Math.floorMod(x,8)<4?GREEN_CONCRETE:LIME_CONCRETE):Math.abs(x)%10<3?PACKED_ICE:SNOW_BLOCK);
    for(int s:new int[]{-1,1}){
        box(-32,0,22*s,32,9,22*s,LIGHT_BLUE_STAINED_GLASS);
        box(32*s,0,-22,32*s,9,22,LIGHT_BLUE_STAINED_GLASS);
        for(int x=-28;x<=28;x+=7){
            box(x,0,22*s,x,9,22*s,game==0?QUARTZ_PILLAR:SPRUCE_LOG);
            box(x,5,22*s,x,6,22*s,SEA_LANTERN);
            box(x-2,8,22*s,x+2,9,22*s,game==2?SNOW_BLOCK:x<0?RED_WOOL:BLUE_WOOL);
        }
        if(game==0){
            box(31*s,0,-5,31*s,4,5,s<0?RED_WOOL:BLUE_WOOL);
            box(30*s,5,-5,30*s,5,5,WHITE_CONCRETE);
            for(int z:new int[]{-5,5})box(30*s,0,z,30*s,4,z,WHITE_CONCRETE);
            box(-30,-1,s*20,30,-1,s*20,WHITE_CONCRETE);
            box(22*s,-1,-9,22*s,-1,9,WHITE_CONCRETE);
            for(int z:new int[]{-9,9})box(Math.min(22*s,30*s),-1,z,Math.max(22*s,30*s),-1,z,WHITE_CONCRETE);
        }else{
            for(int d:new int[]{-1,1}){
                int x=d*26,z=s*16;
                box(x,0,z,x,9,z,SPRUCE_LOG);
                for(int y=4;y<=10;y++){
                    int r=(11-y)/2;
                    box(x-r,y,z-r,x+r,y,z+r,y%2==0?SPRUCE_LEAVES:SNOW_BLOCK);
                }
                box(x,11,z,x,11,z,PEARLESCENT_FROGLIGHT);
                for(int j=0;j<4;j++){
                    int u=d*(19-4*j),v=s*(14-j%2*2);
                    box(u-1,0,v-1,u+1,j,v+1,j%2==0?BLUE_ICE:PRISMARINE_BRICKS);
                    box(u,j,v,u,j,v,SEA_LANTERN);
                }
                box(d*5,0,s*12,d*5,3,s*12,SPRUCE_LOG);
                box(d*5,4,s*12,d*5,4,s*12,LANTERN);
            }
            box(-5,3,s*12-1,5,3,s*12+1,CHERRY_PLANKS);
            for(int j=0;j<6;j++){
                int x=(j*4-10)*s,z=s*(3+j%2*2);
                box(x-1,0,z-1,x+1,j<3?j:5-j,z+1,j%2==0?PACKED_ICE:AMETHYST_BLOCK);
            }
        }
    }
    if(game==0)box(0,-1,-20,0,-1,20,WHITE_CONCRETE);
 }
 void house(){
    box(-54,-1,-40,54,-1,40,OAK_PLANKS);
    box(-53,-1,3,-1,-1,39,SMOOTH_QUARTZ);
    for(int x=-53;x<0;x++)for(int z=3;z<40;z++)if(((x+54)/4+z/4)%2==0)box(x,-1,z,x,-1,z,PINK_TERRACOTTA);
    box(-54,17,-40,54,17,40,LIGHT_BLUE_STAINED_GLASS);
    for(int z=-40;z<=40;z+=8)box(-54,17,z,54,17,z,STRIPPED_BIRCH_WOOD);
    for(int x=-48;x<=48;x+=12){
        box(x,16,-39,x,16,39,DARK_OAK_LOG);
        for(int z=-32;z<=32;z+=16){
            box(x,13,z,x,15,z,CHAIN);
            box(x-1,12,z-1,x+1,12,z+1,OCHRE_FROGLIGHT);
        }
    }
    for(int d:new int[]{-1,1}){
        box(-54,0,d*40,54,16,d*40,STRIPPED_SPRUCE_WOOD);
        box(54*d,0,-39,54*d,16,39,d<0?GREEN_TERRACOTTA:PINK_TERRACOTTA);
        for(int x=-45;x<=45;x+=18){
            box(x-5,4,d*40,x+5,13,d*40,LIGHT_BLUE_STAINED_GLASS);
            box(x,4,d*40,x,13,d*40,QUARTZ_PILLAR);
            box(x-5,8,d*40,x+5,8,d*40,QUARTZ_PILLAR);
            for(int s:new int[]{-6,6})box(x+s,2,d*39,x+s,14,d*39,RED_WOOL);
        }
        box(-53,0,2,53,16,2,STRIPPED_BIRCH_WOOD);
        box(14*d,0,-39,14*d,16,1,STRIPPED_BIRCH_WOOD);
        for(int z:new int[]{-28,-9})box(14*d,0,z-4,14*d,9,z+4,AIR);
    }
    box(0,0,3,0,16,39,BRICKS);
    for(int z:new int[]{12,31})box(0,0,z-4,0,9,z+4,AIR);
    for(int x:new int[]{-36,-8,8,36})box(x-4,0,2,x+4,9,2,AIR);
    // Kitchen, enamel range, fridge, counter and chopping board.
    box(-53,0,6,-48,6,36,MANGROVE_PLANKS);
    box(-53,7,6,-47,7,36,QUARTZ_BLOCK);
    for(int z=7;z<36;z+=5)box(-47,5,z,-47,5,z,IRON_BLOCK);
    box(-53,0,26,-46,14,36,WHITE_CONCRETE);
    box(-46,9,26,-46,9,36,GRAY_CONCRETE);
    box(-45,4,28,-45,8,28,IRON_BLOCK);
    box(-47,1,12,-46,5,19,BLACK_STAINED_GLASS);
    for(int z:new int[]{13,18})box(-52,8,z-1,-49,8,z+1,BLACK_CONCRETE);
    box(-33,0,15,-19,5,21,STRIPPED_OAK_WOOD);
    box(-34,6,14,-18,6,22,SMOOTH_QUARTZ);
    box(-30,7,16,-24,7,20,BAMBOO_SLAB);
    box(-28,8,17,-26,9,19,RED_CONCRETE);box(-27,10,18,-27,10,18,OAK_LEAVES);
    // Library lounge, brass hearth, television and L-shaped sofa.
    rug(-32,-20,13,10,RED_WOOL);
    box(-53,0,-38,-50,12,-7,BOOKSHELF);
    box(-49,0,-28,-46,16,-18,BRICKS);
    box(-45,1,-26,-45,4,-20,BLACK_CONCRETE);
    box(-44,1,-25,-44,1,-21,SHROOMLIGHT);
    box(-46,6,-29,-44,6,-17,DARK_OAK_PLANKS);
    box(-28,0,-26,-23,3,-12,CYAN_WOOL);box(-24,4,-26,-23,7,-12,WARPED_PLANKS);
    box(-37,0,-26,-29,3,-22,CYAN_WOOL);
    box(-41,0,-38,-28,3,-35,SPRUCE_PLANKS);box(-40,4,-37,-29,11,-36,BLACK_CONCRETE);
    box(-39,5,-35,-30,10,-35,BLUE_STAINED_GLASS);
    // Bedroom, quilt, pillows, toy train and book tower.
    rug(34,-19,15,13,PINK_WOOL);
    box(28,0,-37,43,4,-19,CHERRY_PLANKS);box(28,5,-37,43,6,-19,WHITE_WOOL);
    for(int x=28;x<=43;x++)box(x,7,-31,x,7,-19,x%4<2?PURPLE_WOOL:MAGENTA_WOOL);
    for(int x:new int[]{30,38})box(x,7,-36,x+4,8,-33,WHITE_WOOL);
    for(int i=0;i<3;i++){
        int x=24+i*7;
        box(x,1,-12,x+4,3,-9,new Material[]{RED_WOOL,BLUE_WOOL,YELLOW_WOOL}[i]);
        for(int u:new int[]{x,x+4})box(u,0,-12,u,0,-9,BLACK_CONCRETE);
    }
    box(51,0,-38,53,12,-8,BOOKSHELF);
    // Dining room, linen cloth, pie, four chairs and china cabinet.
    rug(26,23,16,12,ORANGE_WOOL);
    for(int x:new int[]{16,36})for(int z:new int[]{18,28}){
        box(x,0,z,x+1,7,z+1,DARK_OAK_LOG);
        int v=z<20?11:35;
        box(x-2,0,v-2,x+2,3,v+2,SPRUCE_PLANKS);
        box(x-2,4,v,x+2,8,v,SPRUCE_LOG);
    }
    box(14,8,16,39,8,31,WHITE_WOOL);box(24,9,16,29,9,31,RED_WOOL);
    box(24,10,21,29,11,26,PUMPKIN);box(25,12,22,28,12,25,WHITE_WOOL);
    box(50,0,9,53,13,36,DARK_OAK_PLANKS);box(49,4,10,49,11,35,CYAN_STAINED_GLASS);
    // Woven basket with rounded sides, checked lining and an open front.
    for(int x=-6;x<=6;x++)for(int z=-38;z<=-28;z++){
        double radius=Math.hypot(x/6.,(z+33)/5.);
        if(radius<=1.05)box(x,-1,z,x,-1,z,(x+z)%2==0?RED_WOOL:WHITE_WOOL);
        if(radius>.81&&radius<=1.05&&(z< -33||Math.abs(x)>3))
            for(int y=0;y<4;y++)box(x,y,z,x,y,z,y==3?STRIPPED_SPRUCE_WOOD:((x+z+y)&1)==0?BAMBOO_MOSAIC:OAK_PLANKS);
    }
    for(int x=-6;x<=6;x++){
        int y=4+(int)Math.round(6*Math.sqrt(1-x*x/36.));
        box(x,Math.max(3,y-1),-33,x,y,-33,STRIPPED_OAK_WOOD);
        if(Math.abs(x)==5)box(x,3,-33,x,y,-33,STRIPPED_OAK_WOOD);
    }
    // Inlaid paw lights illuminate the floor beneath oversized furnishings.
    for(int x=-48;x<=48;x+=9)for(int z=-36;z<=36;z+=9){
        box(x-1,-1,z,x+1,-1,z+1,OCHRE_FROGLIGHT);
        for(int d:new int[]{-2,0,2})box(x+d,-1,z-2,x+d,-1,z-2,PEARLESCENT_FROGLIGHT);
    }
    for(int s:new int[]{-1,1})for(int z:new int[]{-24,0,24}){
        int x=s*54;Material coat=s<0?ORANGE_TERRACOTTA:WHITE_WOOL;
        box(x,3,z-6,x,11,z+6,coat);
        for(int d:new int[]{-1,1}){
            box(x,11,z+4*d-2,x,13,z+4*d+2,coat);
            box(x,14,z+5*d-1,x,15,z+5*d+1,coat);
            box(x,11,z+4*d-1,x,12,z+4*d+1,PINK_WOOL);
            box(x,7,z+3*d,x,8,z+3*d,BLACK_CONCRETE);
            box(x,6,z+5*d,x,6,z+5*d,PEARLESCENT_FROGLIGHT);
        }
        box(x,4,z-2,x,6,z+2,SMOOTH_QUARTZ);box(x,6,z,x,6,z,BROWN_WOOL);
        box(x,2,z-6,x,2,z+6,s<0?CYAN_WOOL:RED_WOOL);box(x,1,z,x,2,z,OCHRE_FROGLIGHT);
    }
 }
 void rug(int x,int z,int a,int b,Material m){
    box(x-a,-1,z-b,x+a,-1,z+b,DARK_OAK_PLANKS);
    box(x-a+1,-1,z-b+1,x+a-1,-1,z+b-1,m);
    box(x-a+2,-1,z-b+2,x+a-2,-1,z+b-2,BIRCH_PLANKS);
 }
 boolean open(int i){return blocks[i][1]==null||blocks[i][1]==AIR;}
 int[] distances(int goal){
    int[] costs=new int[W*D],q=new int[W*D];Arrays.fill(costs,-1);
    int n=1;q[0]=goal;costs[goal]=0;
    for(int i=0;i<n;i++){
        int c=q[i];
        for(int a:new int[]{c+1,c-1,c+D,c-D})if(a>=0&&a<costs.length&&costs[a]<0&&open(a)){
            q[n++]=a;costs[a]=costs[c]+1;
        }
    }
    return costs;
 }
}
