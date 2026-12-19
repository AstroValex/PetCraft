package hop;
import java.util.*;
import org.bukkit.Material;
import static org.bukkit.Material.*;

// Immutable room blueprints, shared across match slots and emitted one chunk at a time.
final class Arenas {
 static final int W=109,D=81;
 static int cell(int x,int z){return (x+54)*D+z+40;}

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
 static final int[][][] hiding={
    {{-44,-12},{-33,-28},{-18,-16}},{{44,-12},{33,-28},{18,-16}},
    {{-44,14},{-33,30},{-18,18}},{{44,14},{33,30},{18,18}}};
 static final Arenas[] rooms={new Arenas(0),new Arenas(1),new Arenas(2)};
 final int[] tops=new int[W*D];
 void house(){
    // Glass conservatory with low wainscoting, fanlights and four connected suites.
    box(-54,-1,-40,54,-1,40,BIRCH_PLANKS);
    box(-54,9,-40,54,9,40,WHITE_STAINED_GLASS);
    for(int s:new int[]{-1,1}){
        for(int y=0;y<=8;y++){
            Material wall=y==0||y==8?STRIPPED_OAK_WOOD:y<3?CHERRY_PLANKS:LIGHT_BLUE_STAINED_GLASS;
            box(-54,y,40*s,54,y,40*s,wall);box(54*s,y,-40,54*s,y,40,wall);
        }
        for(int x=-50;x<=50;x+=10)box(x,0,40*s,x,8,40*s,STRIPPED_BIRCH_WOOD);
        for(int z=-36;z<=36;z+=9)box(54*s,0,z,54*s,8,z,STRIPPED_BIRCH_WOOD);
    }
    for(int x=-50;x<=50;x+=10){
        box(x,9,-40,x,9,40,STRIPPED_BIRCH_WOOD);
        for(int z=-35;z<=35;z+=10){
            box(x-1,8,z,x+1,8,z,OCHRE_FROGLIGHT);
            box(x,8,z-1,x,8,z+1,OCHRE_FROGLIGHT);
        }
    }
    // Chamfer the four bays, with dormers and patterned window seats.
    for(int dx:new int[]{-1,1})for(int dz:new int[]{-1,1}){
        for(int j=0;j<=10;j++){
            int a=dx*(54-j),c=dz*(30+j);
            box(a,0,c,a,8,c,j%5==0?STRIPPED_SPRUCE_WOOD:LIGHT_BLUE_STAINED_GLASS);
            box(a,0,c,a,1,c,CHERRY_PLANKS);box(a,7,c,a,8,c,j%5==0?SHROOMLIGHT:OAK_PLANKS);
            for(int d=1;d<=10-j;d++)box(a,9,c+dz*d,a,9+(10-j-d)/2,c+dz*d,DARK_OAK_PLANKS);
        }
    }
    for(int k=0;k<4;k++){
        int sx=k%2==0?-1:1,sz=k<2?-1:1;
        Material cloth=new Material[]{CYAN_WOOL,PINK_WOOL,YELLOW_WOOL,LIME_WOOL}[k];
        Material wood=new Material[]{OAK_PLANKS,CHERRY_PLANKS,BAMBOO_MOSAIC,BIRCH_PLANKS}[k];
        rug(31*sx,21*sz,20,15,cloth);
        // Double entrance in each direction, with lintels and a curved reveal.
        for(int axis=0;axis<2;axis++)for(int t=axis==0?4:8;t<=(axis==0?39:53);t++){
            int u=(axis==0?8:t)*sx,v=(axis==0?t:4)*sz;
            int gap=Math.min(Math.abs(t-14),Math.abs(t-(axis==0?31:40)));
            int start=gap<4?6:gap==4?5:0;
            box(u,start,v,u,8,v,gap==5?STRIPPED_OAK_WOOD:SMOOTH_SANDSTONE);
            if(start==0&&gap!=5){
                box(u,0,v,u,1,v,wood);box(u,3,v,u,5,v,WHITE_STAINED_GLASS);
            }
            box(u,start,v,u,start,v,gap==0?OCHRE_FROGLIGHT:cloth);
            box(u,7,v,u,7,v,wood);
        }
        for(int j=0;j<3;j++){
            int x=hiding[k][j][0],z=hiding[k][j][1],level=2+(j+k)%3;
            // Every perch has a walkable jump route, including for pets without vertical skills.
            box(x-3,0,z-3,x+3,level-1,z+3,wood);
            box(x-3,level-1,z-3,x+3,level-1,z+3,cloth);
            for(int step=1;step<level;step++){
                int a=x-sx*(3+level-step);
                box(a,0,z-1,a,step-1,z+1,step%2==0?wood:SMOOTH_QUARTZ);
            }
            // Each suite has a different silhouette at every perch.
            if(j==1){
                int front=z+sz*3;
                if(k==0){ // upright piano
                    box(x-3,0,front,x+3,level+2,front,DARK_OAK_PLANKS);
                    for(int d=-3;d<=3;d++)box(x+d,level,front+1,x+d,level,front+1,d%3==0?BLACK_CONCRETE:QUARTZ_BLOCK);
                    box(x,level+1,front,x,level+1,front,NOTE_BLOCK);
                }else if(k==1){ // dressing mirror
                    box(x-3,level,front,x+3,level+3,front,CHERRY_LOG);
                    box(x-2,level,front,x+2,level+2,front,LIGHT_BLUE_STAINED_GLASS);
                    for(int d:new int[]{-3,3})box(x+d,level+1,front,x+d,level+2,front,PEARLESCENT_FROGLIGHT);
                }else if(k==2){ // range with vent hood
                    box(x-3,0,front,x+3,level,front,BRICKS);
                    box(x-2,1,front,x+2,1,front,SMOKER);
                    box(x-2,level+2,front,x+2,level+2,front,CUT_COPPER);
                    box(x-1,level+3,front,x+1,8,front,CUT_COPPER);
                }else{ // toy castle
                    for(int d:new int[]{-2,2}){
                        box(x+d-1,level,front-1,x+d+1,level+2,front,BRICKS);
                        box(x+d,level+3,front,x+d,level+3,front,RED_WOOL);
                    }
                    box(x-1,level+2,front,x+1,level+2,front,BLUE_WOOL);
                }
            }else if(j==2){
                int a=x+3*sx;
                if(k==0){ // tiled hearth
                    box(a,0,z-3,a,7,z+3,STONE_BRICKS);
                    box(a,level,z-1,a,level+1,z+1,SHROOMLIGHT);
                    box(a-sx,level+2,z-3,a-sx,level+2,z+3,SPRUCE_PLANKS);
                }else if(k==1){ // wardrobe with brass pulls
                    box(a,0,z-3,a,7,z+3,STRIPPED_DARK_OAK_WOOD);
                    for(int d:new int[]{-1,1}){
                        box(a-sx,level,z+d,a-sx,6,z+d,CHERRY_PLANKS);
                        box(a-sx,level+1,z+d,a-sx,level+1,z+d,GOLD_BLOCK);
                    }
                }else if(k==2){ // pantry
                    box(a,0,z-3,a,6,z+3,BARREL);
                    for(int d=-3;d<=3;d++)box(a-sx,level,z+d,a-sx,level,z+d,d%2==0?MELON:PUMPKIN);
                }else{ // striped toy locomotive
                    box(a,level,z-2,a,level+1,z+2,RED_WOOL);
                    box(a,level+2,z-2,a,level+3,z-2,BLACK_CONCRETE);
                    for(int d:new int[]{-2,2})box(x-2,0,z+d,x+2,0,z+d,BLACK_WOOL);
                }
            }else if(k==0){
                // Rolled sofa arms and contrasting piped cushions.
                box(x-3,level,z-3,x+3,level+1,z-3,cloth);
                for(int d:new int[]{-1,1}){
                    box(x-3,level,z+3*d,x+3,level,z+3*d,cloth);
                    box(x+2,level,z+d,x+3,level,z+d,d<0?WHITE_WOOL:ORANGE_WOOL);
                }
            }else if(k==1){
                box(x-3,level,z-3,x+3,level+1,z-3,CHERRY_PLANKS);
                box(x-2,level,z-2,x+2,level,z-2,WHITE_WOOL);
                for(int d:new int[]{-3,3})box(x+d,level,z-3,x+d,level+2,z-3,PEARLESCENT_FROGLIGHT);
            }else if(k==2){
                box(x-3,level-1,z-3,x+3,level-1,z+3,SMOOTH_QUARTZ);
                box(x-2,0,z+3,x+2,level-2,z+3,OAK_PLANKS);
                for(int d:new int[]{-2,2}){
                    box(x+d,level,z+2,x+d,level,z+2,j==0?CAKE:j==1?MELON:PUMPKIN);
                    box(x+d,0,z+3,x+d,0,z+3,OCHRE_FROGLIGHT);
                }
            }else{
                // Toy chests with striped trim and brass catches.
                box(x-3,level,z+3,x+3,level+1,z+3,cloth);
                box(x-3,level-1,z-3,x+3,level-1,z-3,WHITE_WOOL);
                box(x,level-1,z-3,x,level-1,z-3,OCHRE_FROGLIGHT);
                for(int d:new int[]{-2,2})box(x+d,level,z+2,x+d,level+1,z+2,d<0?RED_WOOL:BLUE_WOOL);
            }
        }
        for(int a=13;a<=49;a+=12){
            int x=sx*a,z=sz*38;
            box(x-2,0,z,x+2,2,z,k==2?BAMBOO_PLANKS:BOOKSHELF);
            box(x-2,3,z,x+2,3,z,wood);box(x,4,z,x,4,z,OCHRE_FROGLIGHT);
            box(x-1,4,z,x-1,4,z,FLOWERING_AZALEA_LEAVES);
        }
    }
    // Woven basket with rounded sides, checked lining and an open front.
    for(int x=-6;x<=6;x++)for(int z=-38;z<=-28;z++){
        double radius=Math.hypot(x/6.,(z+33)/5.);
        if(radius<=1.05)box(x,-1,z,x,-1,z,(x+z)%2==0?RED_WOOL:WHITE_WOOL);
        if(radius>.81&&radius<=1.05&&(z< -33||Math.abs(x)>3))
            for(int y=0;y<4;y++)box(x,y,z,x,y,z,y==3?STRIPPED_SPRUCE_WOOD:((x+z+y)&1)==0?BAMBOO_MOSAIC:OAK_PLANKS);
    }
    for(int x=-6;x<=6;x++){
        int y=4+(int)Math.round(3*Math.sqrt(1-x*x/36.));
        box(x,Math.max(3,y-1),-33,x,y,-33,STRIPPED_OAK_WOOD);
        if(Math.abs(x)==5)box(x,3,-33,x,y,-33,STRIPPED_OAK_WOOD);
    }
    // Guide the way home with a dotted runner. Keep the basket clear.
    for(int z=-26;z<39;z++){
        box(-3,-1,z,3,-1,z,CHERRY_PLANKS);
        for(int x:new int[]{-3,3})box(x,-1,z,x,-1,z,z%6==0?OCHRE_FROGLIGHT:WHITE_WOOL);
    }
    // Original dream-kitchen palette: a warped checkerboard and pastel stained glass.
    for(int x=-53;x<=53;x++)for(int z=-39;z<=39;z++){
        Material[] col=blocks[cell(x,z)];
        if(col[0]==BIRCH_PLANKS&&Math.abs(x)>5)col[0]=dreamFloor(x,z);
        if(col[10]==WHITE_STAINED_GLASS)col[10]=dreamSky(x,z);
    }
    for(int c=0;c<tops.length;c++){
        int y=0;while(y<8&&blocks[c][y+1]!=null)y++;
        tops[c]=y;
    }
 }
 static Material dreamFloor(int x,int z){
    int u=x+(int)Math.round(3*Math.sin(z*.18)),v=z+(int)Math.round(3*Math.sin(x*.16));
    boolean dark=(Math.floorDiv(u,4)+Math.floorDiv(v,4))%2!=0;
    return x*z>0?(dark?PINK_TERRACOTTA:WHITE_TERRACOTTA):(dark?LIGHT_BLUE_TERRACOTTA:LIGHT_GRAY_TERRACOTTA);
 }
 static Material dreamSky(int x,int z){
    int i=Math.floorMod(Math.floorDiv(x+3,8)+Math.floorDiv(z+2,8),5);
    return switch(i){case 0->PINK_STAINED_GLASS;case 1->PURPLE_STAINED_GLASS;case 2->CYAN_STAINED_GLASS;default->WHITE_STAINED_GLASS;};
 }
 void rug(int x,int z,int a,int b,Material m){
    box(x-a,-1,z-b,x+a,-1,z+b,DARK_OAK_PLANKS);
    box(x-a+1,-1,z-b+1,x+a-1,-1,z+b-1,m);
    box(x-a+2,-1,z-b+2,x+a-2,-1,z+b-2,BIRCH_PLANKS);
 }
 boolean open(int i){return i>=0&&i<tops.length&&tops[i]<7;}
 int perch(int[] spot){return tops[cell(spot[0],spot[1])];}
 int[] distances(int goal){return distances(goal,true);}
 int[] distances(int goal,boolean climbing){
    int[] costs=new int[W*D],q=new int[W*D];Arrays.fill(costs,-1);
    int n=1;q[0]=goal;costs[goal]=0;
    for(int i=0;i<n;i++){
        int c=q[i];
        for(int a:new int[]{c+1,c-1,c+D,c-D})if(a>=0&&a<costs.length&&costs[a]<0&&open(a)&&(climbing||Math.abs(tops[a]-tops[c])<=1)){
            q[n++]=a;costs[a]=costs[c]+1;
        }
    }
    return costs;
 }
}

