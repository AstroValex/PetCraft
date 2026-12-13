package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;
final class Landscape {
 final Hop h;
 Landscape(Hop plugin){h=plugin;}
 Wilds plan;
 void b(int x,int y,int z,Material m){if(plan!=null)plan.draw(x,y,z,m);else h.block(x,y,z,m);}
 void box(int x,int y,int z,int a,int c,int d,Material m){for(int i=x;i<=a;i++)for(int j=y;j<=c;j++)for(int k=z;k<=d;k++)b(i,j,k,m);}
 void disc(int x,int y,int z,int r,Material m){for(int a=-r;a<=r;a++)for(int c=-r;c<=r;c++)if(a*a+c*c<=r*r+1)b(x+a,y,z+c,m);}
 void lamp(int x,int z){
    box(x,0,z,x,2,z,SPRUCE_FENCE);b(x,3,z,OCHRE_FROGLIGHT);b(x,4,z,DARK_OAK_SLAB);
 }
 void cabin(int x,int y,int z,Material roof){
    box(x-4,y-1,z-3,x+4,y-1,z+4,OAK_PLANKS);
    for(int side:new int[]{-1,1}){
        box(x+4*side,y,z-3,x+4*side,y+4,z+3,SPRUCE_PLANKS);
        box(x+4*side,y,z+3,x+4*side,y+5,z+3,STRIPPED_DARK_OAK_LOG);
        box(x+Math.min(2*side,3*side),y,z+3,x+Math.max(2*side,3*side),y,z+3,OAK_PLANKS);
        box(x+2*side,y+1,z+3,x+2*side,y+3,z+3,OCHRE_FROGLIGHT);
        b(x+2*side,y,z+4,FLOWERING_AZALEA_LEAVES);
    }
    box(x-4,y,z-3,x+4,y+4,z-3,BIRCH_PLANKS);
    for(int n=0;n<5;n++)box(x-5+n,y+5+n,z-4,x+5-n,y+5+n,z+4,n%2==0?roof:WARPED_PLANKS);
    b(x,y+4,z+4,GOLD_BLOCK);
 }
 void heart(){
    Random rand=new Random(34);
    disc(0,-1,0,35,MOSS_BLOCK);
    for(int y=0;y<=54;y++){
        int radius=9+(int)(7*Math.exp(-y/7.0))+Math.max(0,y-42)/3;
        for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
            double dist=Math.hypot(x,z);
            if(dist<=radius&&dist>radius-2.2)b(x,y,z,(x+z)%4==0?SPRUCE_LOG:DARK_OAK_LOG);
        }
    }
    for(int i=0;i<14;i++){
        double angle=i*Math.PI/7;
        for(int j=0;j<22;j++){
            int x=(int)Math.round(Math.cos(angle)*(9+j)),z=(int)Math.round(Math.sin(angle)*(9+j));
            int y=31+i%4*4+j/2;
            box(x-1,y-1,z-1,x+1,y+1,z+1,DARK_OAK_LOG);
            if(j==21){
                for(int k=-4;k<=5;k++)disc(x,y+3+k,z,12-Math.abs(k),i%3==1?FLOWERING_AZALEA_LEAVES:OAK_LEAVES);
                for(int v=0;v<9;v++)box(x+v-4,y-rand.nextInt(9),z+6,x+v-4,y+2,z+6,AZALEA_LEAVES);
            }
        }
    }
    for(int j=-4;j<=6;j++)disc(0,55+j,0,24-Math.abs(j)*2,OAK_LEAVES);
    for(int n=0;n<3;n++){
        int y=9+n*10;
        for(int x=-18;x<=18;x++)for(int z=-18;z<=18;z++)if(Math.hypot(x,z)>10&&Math.hypot(x,z)<18)b(x,y,z,SPRUCE_PLANKS);
        for(int x:new int[]{-11,0,11})cabin(x,y+1,x==0?13:8,DARK_PRISMARINE);
    }
    for(int s:new int[]{-1,1}){
        for(int j=0;j<=9;j++)box(14*s-1,j,17-j,14*s+1,j,17-j,CHERRY_PLANKS);
        for(int x:new int[]{-6,0,6}){
            int z=s*(x==0?16:15);
            box(x-2,0,z-1,x+2,5,z+1,STRIPPED_SPRUCE_LOG);
            box(x-1,0,z+s,x+1,3,z+s,WARPED_PLANKS);
            b(x,1,z+2*s,GOLD_BLOCK);b(x,5,z+2*s,OCHRE_FROGLIGHT);
        }
    }
    for(int x:new int[]{-25,25})cabin(x,0,10,DARK_PRISMARINE);
    for(int z=19;z<=32;z++)box(-12,-1,z,12,-1,z,z%4==0?CALCITE:SMOOTH_SANDSTONE);
    for(int x=12;x<=95;x++)box(x,-1,22,x,-1,26,COARSE_DIRT);
    for(int z=-60;z<=27;z++)box(-21,-1,z,-18,-1,z,COARSE_DIRT);
    for(int j=0;j<8;j++){lamp(23+j*8,28);lamp(-23,20-j*10);}
    for(int x:new int[]{-10,10}){disc(x,-1,29,3,STONE_BRICKS);disc(x,-1,29,2,WATER);b(x,0,29,SEA_LANTERN);}
 }
 static final String[] names={"Whispering Woods","Honeyveil","Mushroom Glen","Crystal Depths","Frostpeak","Moonfall","Lilywater"};
 static final int[][] sites=Wilds.sites;
 int gx(int i){return 60+24*i;}
 void carnival(){
    for(int i=0;i<3;i++){
        int x=gx(i);Material m=new Material[]{LIME_CONCRETE,ORANGE_CONCRETE,LIGHT_BLUE_CONCRETE}[i];
        for(int j=-9;j<=9;j++){
            box(x+j,0,5,x+j,9-Math.abs(j)/3,7,j%3==0?SMOOTH_QUARTZ:m);
            box(x+j,10-Math.abs(j)/3,4,x+j,11-Math.abs(j)/3,9,j%2==0?RED_WOOL:WHITE_WOOL);
        }
        box(x-3,0,5,x+3,5,7,AIR);box(x-7,0,1,x+7,6,1,DARK_OAK_PLANKS);
        box(x-2,-1,2,x+2,-1,23,m);
        for(int side:new int[]{-1,1}){lamp(x+side*5,12);lamp(x+side*5,21);}
        for(int a=-4;a<=4;a++)for(int y=-4;y<=4;y++){
            if(i==2){if(a==0||y==0||Math.abs(a)==Math.abs(y))b(x+a,15+y,8,SEA_LANTERN);}
            else if(a*a+y*y<=19)b(x+a,15+y,8,(a*a+y*y<4||Math.abs(a*y)==6)?(i==0?BLACK_CONCRETE:BROWN_TERRACOTTA):i==0?QUARTZ_BLOCK:ORANGE_TERRACOTTA);
        }
    }
    for(int i=0;i<360;i++){
        double a=Math.toRadians(i);int x=84+(int)Math.round(18*Math.cos(a)),y=20+(int)Math.round(18*Math.sin(a));
        b(x,y,-10,BLUE_CONCRETE);
        if(i%30==0){box(x-1,y-2,-9,x+1,y,-8,i%60==0?RED_WOOL:YELLOW_WOOL);
            for(int j=0;j<18;j++)b(84+(int)Math.round(j*Math.cos(a)),20+(int)Math.round(j*Math.sin(a)),-10,SEA_LANTERN);}
    }
    box(83,0,-11,85,20,-10,STRIPPED_DARK_OAK_LOG);
 }
 void region(int i){
    int x=sites[i][0],z=sites[i][1];
    Random rnd=new Random(555+i);
    disc(x,-1,z,30,new Material[]{PODZOL,HONEYCOMB_BLOCK,MOSS_BLOCK,DEEPSLATE_TILES,SNOW_BLOCK,MYCELIUM,MOSS_BLOCK}[i]);
    for(int k=0;k<18;k++){
        double a=k*Math.PI/9;
        int u=x+(int)(Math.cos(a)*23),v=z+(int)(Math.sin(a)*23),height=6+rnd.nextInt(10);
        if(i==0)tree(u,v);
        if(i==1){box(u,0,v,u,height,v,OAK_LOG);for(int n=-4;n<=4;n++)disc(u,height+n,v,5-Math.abs(n)/2,n==0?HONEY_BLOCK:HONEYCOMB_BLOCK);}
        if(i==2){box(u,0,v,u,height,v,MUSHROOM_STEM);for(int j=0;j<4;j++)disc(u,height+j,v,6-j,j==3?SHROOMLIGHT:RED_MUSHROOM_BLOCK);}
        if(i==3||i==4)for(int y=0;y<height*2;y++)disc(u,y,v,Math.max(0,(height*2-y)/4),i==4?(y>height?SNOW_BLOCK:PACKED_ICE):(y>height?AMETHYST_BLOCK:DEEPSLATE));
        if(i==5){box(u,0,v,u,height,v,WARPED_STEM);for(int y=-2;y<=2;y++)disc(u,height+y,v,6-Math.abs(y),PURPLE_STAINED_GLASS);b(u,height-3,v,PEARLESCENT_FROGLIGHT);}
        if(i==6){disc(u,-1,v,6,WATER);disc(u,-2,v,6,PRISMARINE);disc(u,0,v,3,GREEN_WOOL);b(u,1,v,PINK_WOOL);}
    }
    for(int d:new int[]{-7,7}){box(x+d,0,z-6,x+d,9,z-6,MOSSY_STONE_BRICKS);b(x+d,10,z-6,SEA_LANTERN);}
    box(x-7,9,z-6,x+7,9,z-6,CHISELED_STONE_BRICKS);
    disc(x,-1,z,4,POLISHED_ANDESITE);b(x,-1,z,OCHRE_FROGLIGHT);
 }
 void tree(int x,int z){
    int seed=Wilds.hash(x,z),height=9+seed%7;
    box(x-1,0,z-1,x+1,height,z+1,SPRUCE_LOG);
    for(int i=0;i<6;i++){
        int a=x+(int)Math.round(4*Math.cos(i*1.047)),c=z+(int)Math.round(4*Math.sin(i*1.047));
        int y=height+i%3;
        for(int n=-2;n<=2;n++)disc(a,y+n,c,4-Math.abs(n),seed%4==0?CHERRY_LEAVES:i%2==0?FLOWERING_AZALEA_LEAVES:OAK_LEAVES);
        box(a,y-5,c,a,y-2,c,CHAIN);b(a,y-6,c,OCHRE_FROGLIGHT);
    }
 }
 void bench(int x,int z){
    box(x-2,0,z-1,x+2,0,z-1,STRIPPED_SPRUCE_LOG);
    for(int a=-1;a<=1;a++)b(x+a,0,z,CHERRY_STAIRS);
    for(int d:new int[]{-2,2}){b(x+d,0,z,DARK_OAK_SLAB);b(x+d,1,z-1,FLOWERING_AZALEA);}
 }
 void awning(int x,int z,Material cloth){
    for(int d:new int[]{-3,3})for(int n:new int[]{-2,2})box(x+d,0,z+n,x+d,4,z+n,SPRUCE_FENCE);
    for(int j=-4;j<=4;j++)for(int k=-3;k<=3;k++)b(x+j,5-Math.abs(k)/2,z+k,j%2==0?cloth:WHITE_WOOL);
    box(x-3,0,z+1,x+3,0,z+1,STRIPPED_SPRUCE_LOG);
    for(int a=-2;a<=2;a++)b(x+a,1,z+1,new Material[]{MELON,CAKE,PUMPKIN,HAY_BLOCK,FLOWERING_AZALEA}[a+2]);
    for(int d:new int[]{-3,3})b(x+d,3,z+3,OCHRE_FROGLIGHT);
 }
 void garden(){
    Random rng=new Random(105);
    Material[] flowers={PINK_TULIP,ALLIUM,CORNFLOWER,AZURE_BLUET,OXEYE_DAISY,WHITE_TULIP,FERN,FLOWERING_AZALEA};
    for(int x=-76;x<=132;x++)for(int z=-70;z<=90;z++){
        double radius=Math.hypot(x,z);
        if(radius<19||x>=-22&&x<=-17||z>18&&z<33&&x>=-14&&x<100||x>40&&z>-23&&z<=30||Math.abs(x)<6&&z>18||Math.abs(x)<40&&z>35)continue;
        if(rng.nextInt(9)==0)b(x,0,z,flowers[rng.nextInt(flowers.length)]);
        if(radius>42&&rng.nextInt(190)==0)tree(x,z);
    }
    for(int d:new int[]{-1,1}){
        for(int j=0;j<4;j++)tree(d*(37+j*4),-32+j*16);
        for(int j=0;j<4;j++){
            int x=d*(20+j*8),z=31+j%2*4;
            tree(x,z);disc(x,-1,z,4,MOSS_BLOCK);
            for(int a=-3;a<=3;a++)b(x+a,0,z-3,flowers[rng.nextInt(6)]);
        }
    }
 }
 void trim(){
    // Tiered balconies, illuminated bays, flower boxes, trailing foliage.
    for(int level=0;level<3;level++){
        int y=10+level*10;
        for(int x:new int[]{-11,0,11}){
            int z=x==0?13:8;
            for(int j=-4;j<=4;j++){
                b(x+j,y+4,z+4,j%2==0?STRIPPED_DARK_OAK_LOG:OAK_PLANKS);
                if(Math.abs(j)>1)b(x+j,y-2,z+4,SPRUCE_SLAB);
            }
            for(int d:new int[]{-1,1}){
                b(x+2*d,y+1,z+4,CHERRY_SLAB);b(x+2*d,y+2,z+4,POTTED_CORNFLOWER);
                box(x+4*d,y+2,z+4,x+4*d,y+4,z+4,CHAIN);
                b(x+4*d,y+1,z+4,LANTERN);
                int a=x+5*d;
                for(int k=0;k<4+level;k++)b(a,y+5-k,z+3,k%3==0?FLOWERING_AZALEA_LEAVES:OAK_LEAVES);
            }
        }
        for(int i=0;i<360;i+=2){
            int x=(int)Math.round(Math.cos(Math.toRadians(i))*17),z=(int)Math.round(Math.sin(Math.toRadians(i))*17);
            if(z>0&&Math.abs(x)>9&&level==0)continue;
            b(x,y-1,z,DARK_OAK_PLANKS);b(x,y,z,SPRUCE_FENCE);
            if(i%20==0){b(x,y+1,z,OCHRE_FROGLIGHT);b(x,y+2,z,DARK_OAK_SLAB);}
        }
    }
    for(int s:new int[]{-1,1}){
        for(int j=0;j<5;j++){
            int x=s*(9+j*2);
            box(x,0,3,x+1,10-j*2,6,STRIPPED_DARK_OAK_LOG);
            b(x,11-j*2,4,FLOWERING_AZALEA_LEAVES);
        }
        // Tall turquoise standards with a golden acorn motif.
        int x=10*s;
        box(x,0,18,x,9,18,SPRUCE_LOG);
        box(x-1,4,19,x+1,8,19,CYAN_WOOL);box(x-2,9,19,x+2,9,19,DARK_OAK_LOG);
        b(x,3,19,WARPED_PLANKS);b(x,5,19,GOLD_BLOCK);box(x-1,6,19,x+1,6,19,ORANGE_CONCRETE);
        box(x-1,7,19,x+1,7,19,BROWN_TERRACOTTA);b(x,8,19,LIME_WOOL);
        for(int d:new int[]{-2,2})b(x+d,8,19,OCHRE_FROGLIGHT);
        for(int j=0;j<=9;j++){int a=s*(13+j);b(a,9-(int)(2*Math.sin(j*Math.PI/9)),20,CHAIN);
            if(j%3==0)b(a,8-(int)(2*Math.sin(j*Math.PI/9)),20,OCHRE_FROGLIGHT);}
    }
    for(int x:new int[]{-6,0,6}){
        int z=x==0?18:17;
        for(int j=-3;j<=3;j++){
            b(x+j,6-Math.abs(j)/2,z,DARK_PRISMARINE);
            b(x+j,7-Math.abs(j)/2,z-1,WARPED_PLANKS);
        }
        for(int j:new int[]{-2,2}){
            box(x+j,0,z,x+j,4,z,STRIPPED_DARK_OAK_LOG);
            b(x+j,2,z+1,OCHRE_FROGLIGHT);b(x+j,0,z+1,FLOWERING_AZALEA);
        }
    }
    for(int n=0;n<2;n++){
        int x=35+15*n;
        awning(x,15,n%2==0?CYAN_WOOL:PINK_WOOL);
        if(n>=2)continue;
        bench(x,28);
    }
    awning(-33,19,RED_WOOL);awning(-33,31,YELLOW_WOOL);
    for(int d:new int[]{-1,1})bench(9*d,34);
 }
 void harbor(){
    // Sloping gravel shallows, a boardwalk, two piers and a mill with a timber wheel.
    for(int x=-51;x<=52;x++)for(int z=33;z<=93;z++){
        double d=Math.hypot(x/46.,(z-63)/25.)+.046*Math.sin(x*.3)+.037*Math.cos(z*.43);
        if(d>1.07)continue;
        int depth=d<.7?6:d<.89?4:2;
        box(x,0,z,x,4,z,AIR);
        b(x,-depth-1,z,d>.88?SAND:GRAVEL);
        if(d<1){
            box(x,-depth,z,x,-1,z,WATER);
            if(d>.83&&Wilds.hash(x,z)%13==0)b(x,0,z,LILY_PAD);
        }else{b(x,-1,z,SAND);if(x%4==0)b(x,0,z,SUGAR_CANE);}
    }
    for(int x=-25;x<=25;x++)for(int z=36;z<=41;z++)b(x,-1,z,x%4==0?STRIPPED_SPRUCE_LOG:OAK_PLANKS);
    for(int x:new int[]{-18,0,18}){
        box(x-2,-1,41,x+2,1,54,AIR);box(x-2,-1,41,x+2,-1,54,SPRUCE_PLANKS);
        for(int j:new int[]{41,47,54})for(int d:new int[]{-2,2}){
            box(x+d,-6,j,x+d,0,j,DARK_OAK_LOG);b(x+d,1,j,LANTERN);
        }
        box(x-7,-1,41,x-2,-1,46,SPRUCE_PLANKS);bench(x-5,43);
    }
    for(int i=-2;i<=2;i++)lamp(i*11+4,37);
    cabin(-40,0,45,PRISMARINE_BRICKS);
    box(-44,-6,41,-36,-1,49,STONE_BRICKS);
    for(int n=0;n<360;n++){
        double a=Math.toRadians(n);
        int x=-39+(int)Math.round(6*Math.cos(a)),y=4+(int)Math.round(6*Math.sin(a));
        box(x,y,51,x,y,52,DARK_OAK_PLANKS);
        if(n%30==0){
            for(int j=0;j<=6;j++)b(-39+(int)Math.round(j*Math.cos(a)),4+(int)Math.round(j*Math.sin(a)),51,OAK_PLANKS);
            box(x,y,50,x,y,53,SPRUCE_LOG);
        }
    }
    b(-39,4,52,GOLD_BLOCK);
    for(int i=0;i<4;i++)tree(33+i*6,84);
    // A lit cascade carved into the far cliff.
    for(int x=-27;x<=27;x++)for(int z=76;z<=94;z++){
        int height=(int)(23-0.52*Math.abs(x)-.84*(94-z)+3*Math.sin(x*.31));
        if(height<1)continue;
        box(x,-5,z,x,height,z,Wilds.hash(x,z)%3==0?ANDESITE:STONE);
        b(x,height+1,z,MOSS_BLOCK);
        if(z==91&&x%8==0)box(x,height+2,z,x,height+5,z,SPRUCE_LEAVES);
    }
    for(int x=-27;x<=27;x++){
        int top=(int)(23-.52*Math.abs(x)+3*Math.sin(x*.31));
        for(int j=0;j<top;j++){
            int z=95+j;
            box(x,-1,z,x,top-j,z,Wilds.hash(x,j)%2==0?STONE:ANDESITE);
            b(x,top-j+1,z,MOSS_BLOCK);
            if(j%5==1&&x%7==0)b(x,top-j+2,z,FLOWERING_AZALEA);
        }
    }
    // Three separate spring mouths, staggered drops and moss-fringed plunge pools.
    for(int i=0;i<3;i++){
        int x=new int[]{-12,1,13}[i],z=76+i%2*4,top=new int[]{12,21,15}[i],r=i==1?3:1;
        for(int dx=-r-4;dx<=r+4;dx++){
            int y=top+2-Math.max(0,Math.abs(dx)-r)+Wilds.hash(x+dx,z)%3;
            for(int j=0;j<5;j++){
                int peak=y+j/2;
                box(x+dx,-4,z+j,x+dx,peak,z+j,j==0?MOSSY_COBBLESTONE:ANDESITE);
                b(x+dx,peak+1,z+j,MOSS_BLOCK);
                b(x+dx,peak+2,z+j,(j+dx)%3==0?PINK_TULIP:FLOWERING_AZALEA);
            }
            if(Math.abs(dx)<=r){
                box(x+dx,0,z-1,x+dx,top,z-1,AIR);
                box(x+dx,-2,z-1,x+dx,top,z-1,WATER);
                b(x+dx,top,z,SEA_LANTERN);
                b(x+dx,-2,z-3,SEA_LANTERN);
            }else{
                int depth=1+Wilds.hash(x+dx,z)%3;
                box(x+dx,-4,z-depth,x+dx,y-3,z-1,MOSSY_STONE_BRICKS);
                b(x+dx,y-2,z-depth,FLOWERING_AZALEA_LEAVES);
                box(x+dx,y-6,z-depth-1,x+dx,y-3,z-depth-1,AZALEA_LEAVES);
                if(dx%2==0)b(x+dx,y-7,z-depth-1,VERDANT_FROGLIGHT);
            }
        }
        for(int dx=-r-1;dx<=r+1;dx++)for(int j=2;j<=5;j++)
            box(x+dx,-1,z-j,x+dx,0,z-j,WATER);
    }
 }
 void grove(int i,int x,int z){
    Material bloom=new Material[]{AZURE_BLUET,DANDELION,RED_MUSHROOM,ALLIUM,BLUE_ORCHID,CORNFLOWER,PINK_TULIP}[i];
    Material jewel=new Material[]{EMERALD_BLOCK,HONEY_BLOCK,SHROOMLIGHT,AMETHYST_BLOCK,BLUE_ICE,PEARLESCENT_FROGLIGHT,PRISMARINE}[i];
    for(int a=-32;a<=32;a++)for(int c=-32;c<=32;c++){
        int d=a*a+c*c,n=Wilds.hash(x+a,z+c);
        if(d>975||d<35||Math.abs(a)<3||Math.abs(c)<3||Math.abs(a)<19&&c<0||n%4!=0)continue;
        b(x+a,0,z+c,n%7==0?FLOWERING_AZALEA:bloom);
    }
    // Region fishing pool with a lit bed, a reading nook and three rune gardens.
    disc(x+12,-1,z+13,7,MOSS_BLOCK);
    for(int j=-5;j<=2;j++)disc(x+12,j,z+13,5,j<0?WATER:AIR);
    disc(x+12,-6,z+13,5,PRISMARINE);disc(x+12,-6,z+13,2,SEA_LANTERN);
    for(int j=0;j<3;j++){
        int a=x+new int[]{-15,15,-9}[j],c=z+new int[]{13,4,-17}[j];
        disc(a,-1,c,3,MOSSY_STONE_BRICKS);
        for(int d:new int[]{-2,2}){
            box(a+d,0,c-1,a+d,3,c-1,jewel);b(a+d,4,c-1,SEA_LANTERN);
            b(a+d,0,c+1,bloom);
        }
        box(a-1,0,c-1,a+1,3,c+1,AIR);b(a,-1,c,GOLD_BLOCK);
    }
    box(x+2,0,z+2,x+4,3,z+4,AIR);disc(x+3,-1,z+3,1,jewel);
 }
 // Shared, open-air ring around the trunk. Low glass rails keep the view clear at pet height.
 void lookout(){
    for(int x=-30;x<=30;x++)for(int z=-30;z<=30;z++){
        double r=Math.hypot(x,z);
        if(r<19||r>29)continue;
        box(x,27,z,x,32,z,AIR);
        b(x,26,z,r<20.5||r>27.5?DARK_OAK_PLANKS:(x+z)%5==0?STRIPPED_SPRUCE_LOG:OAK_PLANKS);
        if(r<20.3||r>27.8)b(x,27,z,GLASS);
        if(r>27.8)b(x,25,z,SPRUCE_SLAB);
        if(r>20&&r<21&&Math.floorMod(x-z,6)==0)b(x,27,z,FLOWERING_AZALEA);
    }
    for(int j=0;j<16;j++){
        double theta=j*Math.PI/8;
        int x=(int)Math.round(28*Math.cos(theta)),z=(int)Math.round(28*Math.sin(theta));
        for(int k=0;k<12;k++){
            int a=(int)Math.round((27-k)*Math.cos(theta)),c=(int)Math.round((27-k)*Math.sin(theta));
            box(a-1,24-k/2,c-1,a+1,25-k/2,c+1,DARK_OAK_LOG);
        }
        box(x,26,z,x,27,z,STRIPPED_SPRUCE_LOG);b(x,28,z,LANTERN);
        int u=(int)Math.round(20*Math.cos(theta)),v=(int)Math.round(20*Math.sin(theta));
        box(u,27,v,u,31,v,SPRUCE_LOG);b(u,32,v,FLOWERING_AZALEA_LEAVES);
        b(u,30,v,OCHRE_FROGLIGHT);
    }
    for(int x:new int[]{-8,8}){
        box(x-2,27,21,x+2,27,21,STRIPPED_SPRUCE_LOG);
        box(x-1,27,22,x+1,27,22,CHERRY_STAIRS);
        for(int d:new int[]{-2,2}){b(x+d,27,22,CHERRY_SLAB);b(x+d,28,21,POTTED_CORNFLOWER);}
    }
    for(int x:new int[]{-6,6}){
        b(x,1,18,AMETHYST_BLOCK);b(x,2,18,SEA_LANTERN);
    }
    box(-1,27,20,1,29,20,WARPED_PLANKS);b(0,28,21,AMETHYST_BLOCK);
    b(0,29,20,OCHRE_FROGLIGHT);
    for(int x=-10;x<=10;x++){
        int y=33-Math.round(2*(float)Math.cos(x*.31));
        b(x,y,23,CHAIN);if(x%4==0)b(x,y-1,23,OCHRE_FROGLIGHT);
    }
    for(int x:new int[]{-10,10})box(x,27,23,x,35,23,SPRUCE_LOG);
 }
 void prepare(Wilds wild){
    plan=wild;
    garden();heart();carnival();trim();harbor();lookout();
    for(int i=0;i<sites.length;i++){
        region(i);int x=sites[i][0],z=sites[i][1];
        for(int d:new int[]{-1,1}){
            cabin(x+13*d,0,z-9,i%2==0?DARK_PRISMARINE:MANGROVE_PLANKS);
            bench(x+6*d,z+7);lamp(x+5*d,z+3);
        }
        grove(i,x,z);
        for(int j=-34;j<=34;j++){
            box(x-1,0,z+j,x+1,3,z+j,AIR);box(x+j,0,z-1,x+j,3,z+1,AIR);
            if(Math.abs(j)>4){box(x-1,-1,z+j,x+1,-1,z+j,COARSE_DIRT);box(x+j,-1,z-1,x+j,-1,z+1,COARSE_DIRT);}
        }
    }
    plan=null;
 }
 void build(){
    h.sign(0,30,21,"§d◆ Plaza ↓");
    for(int d:new int[]{-6,6})h.sign(d,3,19,"§d↑ Canopy Terrace");
    h.sign(0,4,19,"§6◆ HOME ◆");h.sign(-15,3,25,"§a← Wilds");h.sign(18,3,25,"§6Arcade →");
    h.sign(-25,3,15,"§6Acorn Market");h.sign(25,3,15,"§bWardrobe");
    h.sign(0,3,38,"§bMillpond • fishing\n§fUse your rod • sit on cherry benches");
 }
 int center(Player p){return 8000+h.stat(p,"door")*96;}
 void room(Player p){
    if(h.stat(p,"groveRoom")==1)return;
    int x=center(p);
    box(x-20,-2,-20,x+20,-1,20,SPRUCE_PLANKS);
    for(int d:new int[]{-20,20}){
        box(x+d,0,-20,x+d,14,20,STRIPPED_OAK_WOOD);box(x-20,0,d,x+20,14,d,BIRCH_PLANKS);
        for(int j=-20;j<=20;j+=5){box(x+d,0,j,x+d,13,j,DARK_OAK_LOG);box(x+j,0,d,x+j,13,d,DARK_OAK_LOG);}
    }
    box(x-20,14,-20,x+20,14,20,SPRUCE_PLANKS);
    for(int j=-18;j<=18;j+=6)for(int k=-18;k<=18;k+=6)b(x+j,13,k,OCHRE_FROGLIGHT);
    boolean valley=h.stat(p,"valleyRoom")==1;
    org.bukkit.World old=valley?h.valley:h.previousMap;
    if((valley||h.stat(p,"room")==1)&&old!=null){
        for(int dx=-12;dx<=12;dx++)for(int z=-12;z<=12;z++)for(int y=100;y<110;y++){
            var src=old.getBlockAt(x+dx-(valley?0:6000),y,z);
            if(!src.isEmpty())h.w.getBlockAt(x+dx,y,z).setBlockData(src.getBlockData(),false);
        }
    }
    box(x-2,0,20,x+2,4,20,WARPED_PLANKS);b(x,1,19,GOLD_BLOCK);
    h.put(p,"groveRoom",1);h.saveConfig();
 }
}
