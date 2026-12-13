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
 void b(int x,int y,int z,Material m){h.block(x,y,z,m);}
 void box(int x,int y,int z,int a,int c,int d,Material m){h.box(x,y,z,a,c,d,m);}
 void disc(int x,int y,int z,int r,Material m){h.disc(x,y,z,r,m);}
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
 static final int[][] sites={{-65,-47},{-118,6},{-111,-122},{-28,-125},{12,-187},{99,-138},{93,-53}};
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
        if(i==0)h.tree(u,v);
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
 void build(){
    if(!h.getConfig().getBoolean("landscape1")){
        Random rand=new Random(132);
        for(int z=-221;z<=50;z++)for(int x=-155;x<=145;x++){
            if(x%16==0&&z%16==0)h.w.getChunkAt(x>>4,z>>4);
            b(x,-1,z,rand.nextInt(13)==0?MOSS_BLOCK:GRASS_BLOCK);
            if(rand.nextInt(220)==0&&Math.hypot(x,z)>43&&(x<35||z<-23)&&x>-145&&x<135&&z>-212&&z<42)h.tree(x,z);
        }
        for(int i=0;i<sites.length;i++)region(i);
        int px=-19,pz=-34;
        for(int i:new int[]{0,1,2,3,4,5,6,0}){
            int x=sites[i][0],z=sites[i][1],steps=Math.max(Math.abs(x-px),Math.abs(z-pz));
            for(int n=0;n<=steps;n++){
                int a=px+(x-px)*n/steps,c=pz+(z-pz)*n/steps;
                if(c>-32&&Math.abs(a)<25)continue;
                box(a-1,0,c-1,a+1,3,c+1,AIR);box(a-1,-1,c-1,a+1,-1,c+1,COARSE_DIRT);
                if(n%15==0)lamp(a+2,c);
            }
            px=x;pz=z;
        }
        for(int[] site:sites){disc(site[0],-1,site[1],3,SMOOTH_STONE);box(site[0]-1,0,site[1]-1,site[0]+1,3,site[1]+1,AIR);b(site[0],-1,site[1],OCHRE_FROGLIGHT);}
        heart();carnival();h.getConfig().set("landscape1",true);h.saveConfig();
    }
    h.sign(0,4,19,"§6◆ HOME ◆");h.sign(-15,3,25,"§a← Wilds");h.sign(18,3,25,"§6Arcade →");
    h.sign(-25,3,15,"§6Acorn Market");h.sign(25,3,15,"§bWardrobe");
    for(int[] site:sites)h.sign(site[0],3,site[1],"§e"+names[Arrays.asList(sites).indexOf(site)]);
 }
 int center(Player p){return 2000+h.stat(p,"door")*96;}
 void room(Player p){
    if(h.stat(p,"room")==1)return;
    int x=center(p);
    box(x-14,-2,-14,x+14,-1,14,SPRUCE_PLANKS);
    for(int d:new int[]{-14,14}){
        box(x+d,0,-14,x+d,11,14,STRIPPED_OAK_WOOD);box(x-14,0,d,x+14,11,d,BIRCH_PLANKS);
        for(int j=-12;j<=12;j+=4){box(x+d,0,j,x+d,10,j,DARK_OAK_LOG);box(x+j,0,d,x+j,10,d,DARK_OAK_LOG);}
    }
    box(x-14,11,-14,x+14,11,14,SPRUCE_PLANKS);
    for(int j=-10;j<=10;j+=5)for(int k=-10;k<=10;k+=5)b(x+j,10,k,OCHRE_FROGLIGHT);
    box(x-2,0,14,x+2,4,14,WARPED_PLANKS);b(x,1,13,GOLD_BLOCK);
    h.put(p,"room",1);h.saveConfig();
 }
}
