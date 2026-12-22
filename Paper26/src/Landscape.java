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
 record TreeSite(int x,int z,int height){}
 final Set<TreeSite> treeSites=new HashSet<>();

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
        for(int x=-18;x<=18;x++)for(int z=-18;z<=18;z++)if(Math.hypot(x,z)>=8&&Math.hypot(x,z)<18)b(x,y,z,SPRUCE_PLANKS);
        // Shared balconies stay open around the trunk.
    }
    for(int s:new int[]{-1,1}){
        // A bracket below each suspended deck, tied to the bark.
        for(int level:new int[]{19,29})for(int j=0;j<8;j++)
            box(s*(9+j),level-5+j/2,-1,s*(9+j),level-1,1,STRIPPED_DARK_OAK_LOG);
        for(int x:new int[]{-6,0,6}){
            int z=s*(x==0?16:15);
            box(x-2,0,z-1,x+2,5,z+1,STRIPPED_SPRUCE_LOG);
            box(x-1,0,z+s,x+1,3,z+s,WARPED_PLANKS);
            b(x,1,z+2*s,GOLD_BLOCK);b(x,5,z+2*s,OCHRE_FROGLIGHT);
        }
    }
    
    for(int z=19;z<=32;z++)box(-12,-1,z,12,-1,z,z%4==0?CALCITE:SMOOTH_SANDSTONE);
    for(int x=12;x<=115;x++)for(int z=20;z<=29;z++){
        double offset=Math.abs(z-24-.82*Math.sin(.17*x));
        if(offset<3.5+Wilds.noise(x,z,4))b(x,-1,z,offset>2.4?DARK_PRISMARINE:x%6==0?CHERRY_PLANKS:SMOOTH_SANDSTONE);
    }
    for(int z=-60;z<=27;z++)box(-21,-1,z,-18,-1,z,z%7==0?STRIPPED_SPRUCE_WOOD:SPRUCE_PLANKS);
    for(int j=0;j<8;j++){lamp(23+j*8,28);lamp(-23,20-j*10);}
    for(int x:new int[]{-10,10}){disc(x,-1,29,3,STONE_BRICKS);disc(x,-1,29,2,WATER);b(x,0,29,SEA_LANTERN);}
 }
 static final String[] names={"Whispering Woods","Honeyveil","Mushroom Glen","Crystal Depths","Frostpeak","Moonfall","Lilywater"};
 static final int[][] sites=Wilds.sites;
 int gx(int i){return i==0?-29:i==1?60:108;}
 // Rotate each local frontage around (0,0). The suites share a floor plan.
 int side;
 void panel(int u,int v,int y,Material m){
    b(Wilds.rx(side,u,v),y,Wilds.rz(side,u,v),m);
 }
 /** The four private suites around the trunk, with the attic room and its stairs. Drawn into new
  *  terrain and rebuilt live at every start so existing worlds get the newest floor plan. */
 void suites(){
    for(side=0;side<4;side++){
        for(int v=8;v<24;v++)for(int u=-3;u<=3;u++)
            for(int y=0;y<4;y++)panel(u,v,54+(v-8)/2+y,DARK_OAK_LOG);
        // Clear span. Roof stays hang from the canopy, above the sight line.
        for(int v=23;v<=40;v++)for(int u=-8;u<=8;u++){
            boolean edge=Math.abs(u)==8,inside=v<=34;
            panel(u,v,64,DARK_OAK_LOG);
            panel(u,v,65,edge||v==40?DARK_OAK_PLANKS:inside?OAK_PLANKS:SPRUCE_PLANKS);
            for(int y=66;y<=72;y++){
                Material m=AIR;
                if(v==23)m=SPRUCE_PLANKS;
                if(v==24||edge&&v<34)m=y==66||y==71?STRIPPED_SPRUCE_LOG:SMOOTH_SANDSTONE;
                if(v==24&&Math.abs(u)<=1&&y<=69)
                    m=y==69||u!=0?DARK_OAK_PLANKS:y==68?OCHRE_FROGLIGHT:STRIPPED_OAK_LOG;
                if(v==40||edge&&v>=34)m=y==66?BROWN_STAINED_GLASS_PANE:BARRIER;   // a thin wood-toned glass rail
                if(y==71&&inside&&(v==34||v==25||edge))m=STRIPPED_DARK_OAK_LOG;
                if(y==72){
                    m=inside?(edge||v<=24?SPRUCE_PLANKS:OAK_PLANKS):BARRIER;   // the upstairs floor
                    if(u==-7&&(v==28||v==29))m=AIR;                               // attic hatch at the top of the side stairs
                }
                if(y==71&&!edge&&Math.abs(u)==5&&(v==27||v==32))m=LIGHT;    // hidden lamps light the room below, the attic stays dim
                panel(u,v,y,m);
            }
            // The attic: tucked under the sloped roof, wood-panelled ceiling with beams, closed gable at
            // the back and open toward the view.
            if(v<=34){
                int roof=73+(8-Math.abs(u))/2;
                for(int y=73;y<=85;y++){
                    Material m=AIR;
                    if(v==23)m=y<=roof?SPRUCE_PLANKS:AIR;
                    else if(v==24)m=y<roof?SMOOTH_SANDSTONE:y==roof?SPRUCE_PLANKS:y==roof+1?(side%2==0?DARK_PRISMARINE:MANGROVE_PLANKS):AIR;
                    else if(y==roof)m=v==27||v==31||v==34?STRIPPED_SPRUCE_LOG:SPRUCE_PLANKS;
                    else if(y==roof+1)m=side%2==0?DARK_PRISMARINE:MANGROVE_PLANKS;
                    // a little dormer over the stairs so you can walk up without bumping your head
                    if(u>=-8&&u<=-5&&v>=24&&v<=31){
                        boolean shell=u==-8||v==24||v==31;
                        if(y>=73&&y<=75)m=shell?(v==24?SMOOTH_SANDSTONE:SPRUCE_PLANKS):AIR;
                        if(y==76)m=SPRUCE_PLANKS;if(y==77)m=side%2==0?DARK_PRISMARINE:MANGROVE_PLANKS;
                    }
                    panel(u,v,y,m);
                }
            }
        }
        // One-block-wide floating stairs along the left side wall up to the attic hatch: the back wall
        // stays free for a bed and decor, and the space under the higher steps is free to decorate.
        int fx=Wilds.rx(side,0,0)-Wilds.rx(side,0,1),fz=Wilds.rz(side,0,0)-Wilds.rz(side,0,1);
        String face=fx>0?"east":fx<0?"west":fz>0?"south":"north";
        for(int k=0;k<7;k++){
            int u=-7,v=33-k;
            if(plan==null)h.w.getBlockAt(Wilds.rx(side,u,v),100+66+k,Wilds.rz(side,u,v)).setBlockData(Bukkit.createBlockData("minecraft:spruce_stairs[facing="+face+",half=bottom,shape=straight,waterlogged=false]"),false);
            else panel(u,v,66+k,SPRUCE_PLANKS);
        }
        if(plan==null){
            // glass rail panes connect to each other
            for(int v=34;v<=40;v++)for(int u=-8;u<=8;u++){
                var b=h.w.getBlockAt(Wilds.rx(side,u,v),166,Wilds.rz(side,u,v));
                if(b.getType()!=BROWN_STAINED_GLASS_PANE)continue;
                var pane=(org.bukkit.block.data.MultipleFacing)b.getBlockData();
                for(var f:pane.getAllowedFaces()){var n=b.getRelative(f).getType();pane.setFace(f,n==BROWN_STAINED_GLASS_PANE||n.isOccluding());}
                b.setBlockData(pane,false);
            }
        }
        for(int u=-7;u<=7;u++)for(int y=72;y<=78;y++)panel(u,35,y,BARRIER);   // nobody walks out of the attic over the balcony
        // lounge benches by the balcony fire pit
        if(plan==null)for(int u:new int[]{-7,7})for(int v=36;v<=38;v++){
            int sx=Wilds.rx(side,u,v),sz=Wilds.rz(side,u,v);
            int ix=Wilds.rx(side,0,v)-sx,iz=Wilds.rz(side,0,v)-sz;
            String f=ix>0?"west":ix<0?"east":iz>0?"north":"south";
            h.w.getBlockAt(sx,166,sz).setBlockData(Bukkit.createBlockData("minecraft:cherry_stairs[facing="+f+",half=bottom,shape=straight,waterlogged=false]"),false);
        }
        for(int u:new int[]{-6,6}){
            for(int y=76;y<=95;y++)panel(u,34,y,IRON_CHAIN);
            for(int v=12;v<=35;v++)panel(u,v,96,DARK_OAK_LOG);
        }
    }
 }
 void crown(){
    for(int y=39;y<99;y++){
        int r=8+Math.abs(69-y)/7;
        for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
            double d=Math.hypot(x,z);
            if(d>=r-2&&d<=r)b(x,y,z,(x-z)%4==0?STRIPPED_SPRUCE_LOG:DARK_OAK_LOG);
        }
    }
    for(int j=0;j<16;j++){
        double a=j*Math.PI/8;
        for(int k=0;k<25;k++){
            int x=(int)Math.round((9+k)*Math.cos(a)),z=(int)Math.round((9+k)*Math.sin(a)),y=78+j%3*4+k/2;
            box(x-1,y-1,z-1,x+1,y+1,z+1,DARK_OAK_LOG);
            if(k==24){
                for(int i=-4;i<=6;i++)disc(x,y+i,z,12-Math.abs(i),j%3==0?FLOWERING_AZALEA_LEAVES:j%3==1?OAK_LEAVES:CHERRY_LEAVES);
                for(int n=-6;n<=6;n+=3){
                    int depth=5+Wilds.hash(j,n)%7;
                    box(x+n,y-depth,z+6,x+n,y,z+6,AZALEA_LEAVES);
                    b(x+n,y-depth-1,z+6,VERDANT_FROGLIGHT);
                }
            }
        }
        if(j%4==2){
            int x=(int)Math.round(31*Math.cos(a)),z=(int)Math.round(31*Math.sin(a));
            box(x-6,96,z-5,x+6,97,z+5,DARK_OAK_LOG);
            for(int k=0;k<=22;k++){
                int u=x*k/22,v=z*k/22;box(u-1,95,v-1,u+1,97,v+1,DARK_OAK_LOG);
            }
            for(int y:new int[]{48,72}){
                disc(x,y-1,z,8,SPRUCE_PLANKS);
                disc(x,y,z,4,MOSS_BLOCK);disc(x,y+1,z,2,FLOWERING_AZALEA_LEAVES);b(x,y+2,z,SHROOMLIGHT);
                for(int s:new int[]{-5,5})for(int f:new int[]{-4,4}){
                    box(x+s,y,z+f,x+s,y==48?70:95,z+f,IRON_CHAIN);b(x+s,y+2,z+f,OCHRE_FROGLIGHT);
                }
            }
        }
    }
    for(int y=95;y<=108;y++)disc(0,y,0,25-Math.abs(y-99)*2,OAK_LEAVES);
    suites();
    for(int x=-2;x<=2;x++)for(int y=0;y<=5;y++)b(x,y,18,Math.abs(x)==2||y==5?AMETHYST_BLOCK:WARPED_PLANKS);
    for(int x:new int[]{-6,6})b(x,1,17,WARPED_PLANKS);
 }
 void midway(){
    // A pair of garden courts on either side of the boarding walk.
    for(int x=46;x<=125;x++)for(int z=-5;z<=30;z++){
        double d=Math.hypot((x-84)*.52,z-11);
        if(d<20+Wilds.noise(x,z,6)*3)b(x,-1,z,d>17?MOSS_BLOCK:Math.abs(x-84)<10?MOSS_BLOCK:SMOOTH_SANDSTONE);
    }
    for(int x=81;x<=87;x++)box(x,-1,-3,x,-1,24,Math.abs(x-84)==3?DARK_PRISMARINE:SMOOTH_QUARTZ);
    for(int s:new int[]{-1,1}){
        int x=84+9*s;
        for(int z:new int[]{4,16}){
            bench(x,z);
            for(int a:new int[]{-3,3}){b(x+a,0,z,FLOWERING_AZALEA_LEAVES);b(x+a,1,z,LANTERN);}
        }
        disc(x,-1,10,4,CHERRY_PLANKS);disc(x,-1,10,3,WATER);
        disc(x,-2,10,3,PRISMARINE);b(x,-1,10,SEA_LANTERN);
        b(x,0,10,CHISELED_COPPER);b(x,1,10,NOTE_BLOCK);
        for(int j=-3;j<=3;j++)b(x+j,0,10+(j%2==0?2:-2),LILY_PAD);
        for(int j=-3;j<=3;j++){
            int height=4+Math.abs(j)/2;
            if(Math.abs(j)==2)b(x+j,5,20,CHERRY_LEAVES);
            b(x+j,height,20,j%3==0?OCHRE_FROGLIGHT:CHERRY_LEAVES);
            if(Math.abs(j)==3)box(x+j,0,20,x+j,height-1,20,STRIPPED_CHERRY_LOG);
        }
    }
    for(int i=1;i<=2;i++){
        int x=gx(i);boolean cookie=i==1;
        Material color=cookie?ORANGE_TERRACOTTA:CYAN_CONCRETE,post=cookie?STRIPPED_SPRUCE_LOG:QUARTZ_PILLAR;
        box(x-9,0,0,x+9,15,19,AIR);
        for(int u=-8;u<=8;u++)for(int v=-8;v<=8;v++){
            double d=Math.hypot(u,v);
            if(d<=8)b(x+u,-1,10+v,d>7?color:cookie?((u+v)%2==0?BIRCH_PLANKS:CHERRY_PLANKS):((u+v)%2==0?SNOW_BLOCK:LIGHT_BLUE_CONCRETE));
        }
        for(int sign:new int[]{-1,1}){
            int a=x+sign*4;
            box(a,0,12,a,5,12,post);b(a,4,12,SEA_LANTERN);b(a,6,12,color);
            box(a,0,13,a,0,15,color);b(a,1,14,cookie?CAKE:AMETHYST_CLUSTER);
            box(a,0,6,a,2,6,post);b(a,3,6,OCHRE_FROGLIGHT);
            for(int k=0;k<3;k++){
                int y=1+k*2;
                box(x+sign*7,0,5+k*3,x+sign*7,y,5+k*3,cookie?BAMBOO_MOSAIC:PACKED_ICE);
                b(x+sign*7,y+1,5+k*3,cookie?SHROOMLIGHT:SEA_LANTERN);
            }
        }
        for(int u=-3;u<=3;u++)b(x+u,6,12,u%2==0?color:WHITE_WOOL);
        if(cookie){
            // Giant chocolate chip cookie on a lit plinth.
            box(x-2,0,5,x+2,1,6,SMOOTH_QUARTZ);box(x-2,1,6,x+2,1,6,OCHRE_FROGLIGHT);
            for(int u=-4;u<=4;u++)for(int v=-4;v<=4;v++)if(u*u+v*v<=18){
                b(x+u,6+v,5,BROWN_TERRACOTTA);
                b(x+u,6+v,6,(u*7+v*13)%5==0?BROWN_CONCRETE:u*u+v*v>12?ORANGE_TERRACOTTA:YELLOW_TERRACOTTA);
            }
        }else{
            box(x,0,5,x,10,5,PACKED_ICE);
            for(int u=-4;u<=4;u++)for(int v=-4;v<=4;v++)if(u==0||v==0||Math.abs(u)==Math.abs(v)||Math.abs(u)+Math.abs(v)==3)
                b(x+u,6+v,6,(u+v)%3==0?SEA_LANTERN:BLUE_ICE);
        }
        for(int u=-2;u<=2;u++)box(x+u,-1,14,x+u,-1,24,Math.abs(u)==2?color:SMOOTH_QUARTZ);
    }
    for(int x:new int[]{48,72,96,120}){
        for(int z:new int[]{-24,38})tree(x,z);
        for(int z:new int[]{6,14}){disc(x,-1,z,3,MOSS_BLOCK);b(x,0,z,FLOWERING_AZALEA);lamp(x+1,z);}
    }
    for(int x=48;x<=120;x++){
        int y=10-(int)(3*Math.abs(Math.sin(Math.PI*(x-48)/24)));
        b(x,y,20,IRON_CHAIN);
        if(x%4==0)b(x,y-1,20,x%8==0?OCHRE_FROGLIGHT:PEARLESCENT_FROGLIGHT);
        if((x-48)%24==0)box(x,0,20,x,y,20,STRIPPED_DARK_OAK_LOG);
    }
    // Striped hot-air balloons drifting high over the fair (decorative, tethered).
    Material[][] stripes={{RED_WOOL,WHITE_WOOL},{LIGHT_BLUE_WOOL,YELLOW_WOOL},{PINK_WOOL,PURPLE_WOOL},{LIME_WOOL,ORANGE_WOOL}};
    for(int i=0;i<4;i++){
        int x=56+i*19,y=26+i%2*6,z=-30+i%2*72;
        box(x-1,y-6,z-1,x+1,y-5,z+1,SPRUCE_PLANKS);b(x,y-5,z,AIR);
        for(int d:new int[]{-1,1})for(int f:new int[]{-1,1})box(x+d,y-4,z+f,x+d,y-1,z+f,IRON_CHAIN);
        for(int j=0;j<=9;j++){
            double r=j<2?1.5+j:j<7?3.6+.3*Math.sin((j-2)*.6):3.6-(j-6)*.8;
            int rr=(int)Math.round(r);
            for(int u=-rr;u<=rr;u++)for(int v=-rr;v<=rr;v++){
                double dd=Math.hypot(u,v);
                if(dd>r+.4||dd<r-1.1&&j>0&&j<9)continue;
                int seg=(int)((Math.atan2(v,u)+Math.PI)/(Math.PI/4));
                b(x+u,y+j,z+v,stripes[i][seg%2]);
            }
        }
        b(x,y+10,z,GOLD_BLOCK);b(x,y-1,z,OCHRE_FROGLIGHT);
    }
 }
 void region(int i){
    int x=sites[i][0],z=sites[i][1];
    Random rnd=new Random(555+i);
    Material ground=new Material[]{PODZOL,HONEYCOMB_BLOCK,MOSS_BLOCK,DEEPSLATE_TILES,SNOW_BLOCK,MYCELIUM,MOSS_BLOCK}[i];
    Material fleck=new Material[]{MOSS_BLOCK,HAY_BLOCK,PODZOL,TUFF,PACKED_ICE,PURPLE_TERRACOTTA,CLAY}[i];
    for(int u=-36;u<=36;u++)for(int v=-36;v<=36;v++){
        double dist=Math.hypot(u,v);if(dist>36)continue;
        double band=dist+Wilds.noise(x+u,z+v,9)*5;
        if(band<28+Wilds.hash(x+u,z+v)%7)b(x+u,-1,z+v,Wilds.noise(x+u,z+v,5)>.23?fleck:ground);
    }
    // Silhouettes on the outer rim frame the quest, with gaps at all four paths.
    for(int j=0;j<24;j++){
        double a=j*Math.PI/12;
        int dx=(int)Math.round(34*Math.cos(a)),dz=(int)Math.round(34*Math.sin(a));
        if(Math.min(Math.abs(dx),Math.abs(dz))<7)continue;
        boolean near=false;
        for(int k=0;k<3;k++)if(Math.hypot(dx-Wilds.nestX[k],dz-Wilds.nestZ[k])<8)near=true;
        if(near)continue;
        int u=x+dx,v=z+dz,height=13+Wilds.hash(u,v)%13;
        if(i==3||i==4){
            for(int y=0;y<height;y++)disc(u,y,v,(height-y)/6,y>height-6?Wilds.crown[i]:i==4?PACKED_ICE:TUFF);
        }else{
            height=10+Wilds.hash(u,v)%9;
            box(u-1,0,v-1,u+1,height,v+1,Wilds.bark[i]);
            if(i==1){b(u,3,v+2,BEE_NEST);b(u,4,v+2,OAK_LEAVES);}
            Material leaf=i==5?PALE_OAK_LEAVES:i==0?AZALEA_LEAVES:Wilds.crown[i];
            Material alt=i==5?PURPLE_STAINED_GLASS:i==0?FLOWERING_AZALEA_LEAVES:i==1?OAK_LEAVES:i==6?PINK_PETALS:null;
            if(i==6)alt=null;
            blob(u,height+1,v,6.2,3.0,6.2,leaf,alt,u*13+v);
            blob(u+2,height+3,v-1,3.6,1.8,3.6,leaf,alt,u*7+v);
            if(i==2)for(int g=0;g<12;g++)b(u+(int)Math.round(Math.cos(g*.52)*4),height-1,v+(int)Math.round(Math.sin(g*.52)*4),SHROOMLIGHT);
            box(u+3,height-5,v,u+3,height-2,v,IRON_CHAIN);
            b(u+3,height-6,v,i==1||i==2?SHROOMLIGHT:i==5?PEARLESCENT_FROGLIGHT:VERDANT_FROGLIGHT);
        }
    }
    for(int k=0;k<18;k++){
        double a=k*Math.PI/9;
        int u=x+(int)(Math.cos(a)*23),v=z+(int)(Math.sin(a)*23),height=6+rnd.nextInt(10);
        if(Math.abs(u-x)<8||Math.abs(v-z)<8||Math.hypot(u-x-12,v-z-13)<9||i==3&&v<z&&Math.abs(u-x)<=14)continue;
        if(i==1||i==2){
            boolean near=false;
            for(int j=0;j<3;j++)if(Math.hypot(u-x-Wilds.nestX[j],v-z-Wilds.nestZ[j])<8)near=true;
            if(near)continue;
        }
        if(i==0)tree(u,v);
        if(i==1){box(u,0,v,u,height,v,OAK_LOG);b(u+1,3,v,BEE_NEST);for(int n=-4;n<=4;n++)disc(u,height+n,v,5-Math.abs(n)/2,n==0?HONEY_BLOCK:HONEYCOMB_BLOCK);}
        if(i==2){box(u,0,v,u,height,v,MUSHROOM_STEM);blob(u,height+1,v,5,2.6,5,(u+v)%2==0?RED_MUSHROOM_BLOCK:BROWN_MUSHROOM_BLOCK,null,u+v);for(int g=0;g<10;g++)b(u+(int)Math.round(Math.cos(g*.63)*3),height,v+(int)Math.round(Math.sin(g*.63)*3),SHROOMLIGHT);}
        if(i==3||i==4)for(int y=0;y<height*2;y++)disc(u,y,v,Math.max(0,(height*2-y)/4),i==4?(y>height?SNOW_BLOCK:PACKED_ICE):(y>height?AMETHYST_BLOCK:DEEPSLATE));
        if(i==5){box(u,0,v,u,height,v,WARPED_STEM);blob(u,height+1,v,4.6,2.2,4.6,PALE_OAK_LEAVES,PURPLE_STAINED_GLASS,u*3+v);b(u+2,height-2,v,IRON_CHAIN);b(u+2,height-3,v,PEARLESCENT_FROGLIGHT);}
        
    }
    disc(x,-1,z,4,POLISHED_ANDESITE);b(x,-1,z,OCHRE_FROGLIGHT);
 }
 void blob(int x,int y,int z,double rx,double ry,double rz,Material m,Material alt,int seed){
    int a=(int)Math.ceil(rx),c=(int)Math.ceil(ry),d=(int)Math.ceil(rz);
    for(int i=-a;i<=a;i++)for(int j=-c;j<=c;j++)for(int k=-d;k<=d;k++){
        double e=(i*i)/(rx*rx)+(j*j)/(ry*ry)+(k*k)/(rz*rz);
        int hh=Wilds.hash(x+i+seed*7,(y+j)*31+z+k);
        if(e>1.05||e>.72&&hh%5==0)continue;
        b(x+i,y+j,z+k,alt!=null&&hh%7<2?alt:m);
    }
 }
 /** Hub tree: a characterful oak with two limbs and a soft layered crown. Cherry or blossom variants by seed. */
 void tree(int x,int z){
    int seed=Wilds.hash(x,z),height=7+seed%5,kind=seed%3;
    if(plan!=null)treeSites.add(new TreeSite(x,z,height));
    Material log=kind==1?CHERRY_LOG:OAK_LOG,leaf=kind==1?CHERRY_LEAVES:OAK_LEAVES,alt=kind==0?FLOWERING_AZALEA_LEAVES:kind==2?AZALEA_LEAVES:null;
    box(x,-1,z,x,height,z,log);
    for(int i=0;i<2;i++){
        double ang=seed%13*.48+i*Math.PI;
        int ex=x+(int)Math.round(Math.cos(ang)*3),ez=z+(int)Math.round(Math.sin(ang)*3),ey=height-1-i;
        b((x+ex)/2,ey-1,(z+ez)/2,log);b(ex,ey,ez,log);
        blob(ex,ey+1,ez,2.4,1.5,2.4,leaf,alt,seed+i);
    }
    blob(x,height+1,z,3.4,2.1,3.4,leaf,alt,seed);
    blob(x-1,height+3,z+1,2.25,1.25,2.15,leaf,alt,seed+19);
    if(seed%4==0){b(x+2,height-2,z,IRON_CHAIN);b(x+2,height-3,z,LANTERN);}
    for(int i=0;i<6;i++){
        double ang=i*1.05+seed;
        int fx=x+(int)Math.round(Math.cos(ang)*2.5),fz=z+(int)Math.round(Math.sin(ang)*2.5);
        if((seed+i)%2==0)b(fx,0,fz,kind==1?PINK_PETALS:i%3==0?FERN:SHORT_GRASS);
    }
 }
 /** In already-created hub chunks, add lights only under a real tree canopy.
  * Chunk-local and idempotent: do not load neighbouring chunks or replace map blocks. */
 void illuminateChunk(org.bukkit.Chunk ch){
    for(TreeSite site:treeSites){
        for(int[] d:new int[][]{{2,0},{0,-2},{-2,1},{1,2}}){
            int x=site.x()+d[0],z=site.z()+d[1];
            if(Math.floorDiv(x,16)!=ch.getX()||Math.floorDiv(z,16)!=ch.getZ())continue;
            int u=Math.floorMod(x,16),v=Math.floorMod(z,16),low=100+site.height()-4,high=100+site.height()+3;
            boolean lit=false;
            for(int y=low;y<=high;y++){
                Material m=ch.getBlock(u,y,v).getType();
                if(m==CAVE_VINES||m==CAVE_VINES_PLANT||m==LANTERN){lit=true;break;}
            }
            if(lit)continue;
            for(int y=Math.max(low+2,105);y<=high;y++){
                var canopy=ch.getBlock(u,y,v);var below=ch.getBlock(u,y-1,v);
                if(!canopy.getType().name().endsWith("_LEAVES")||!below.isEmpty())continue;
                var tip=ch.getBlock(u,y-2,v);
                if(tip.isEmpty()&&y>=106){
                    below.setBlockData(Bukkit.createBlockData("minecraft:cave_vines_plant[berries=true]"),false);
                    tip.setBlockData(Bukkit.createBlockData("minecraft:cave_vines[berries=true]"),false);
                }else below.setBlockData(Bukkit.createBlockData("minecraft:cave_vines[berries=true]"),false);
                break;
            }
        }
    }
 }
 void bench(int x,int z){
    box(x-2,0,z-1,x+2,0,z-1,STRIPPED_SPRUCE_LOG);
    for(int a=-1;a<=1;a++)b(x+a,0,z,CHERRY_SLAB);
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
        if(radius<19||x>=-22&&x<=-17||z>18&&z<33&&x>=-14&&x<100||x>40&&z>-30&&z<=48||Math.abs(x)<6&&z>18||Math.abs(x)<40&&z>35)continue;
        if(rng.nextInt(9)==0)b(x,0,z,flowers[rng.nextInt(flowers.length)]);
        if(radius>42&&(z<27||Math.abs(x)>58)&&rng.nextInt(190)==0)tree(x,z);
    }
    for(int d:new int[]{-1,1}){
        for(int j=0;j<4;j++)tree(d*(37+j*4),-32+j*16);
        for(int j=0;j<4;j++){
            int x=d*(20+j*8),z=31+j%2*4;
            if(z<33)tree(x,z);disc(x,-1,z,4,MOSS_BLOCK);
            for(int a=-3;a<=3;a++)b(x+a,0,z-3,flowers[rng.nextInt(6)]);
        }
    }
 }
 void trim(){
    // Continuous bark bands bonded to the trunk, without free-floating balcony fragments.
    for(int y:new int[]{12,19,29})for(int x=-11;x<=11;x++)for(int z=-11;z<=11;z++){
        double d=Math.hypot(x,z);
        if(d>=8&&d<=10.5)b(x,y,z,(x+z)%6==0?OCHRE_FROGLIGHT:STRIPPED_DARK_OAK_LOG);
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
        for(int j=0;j<=9;j++){int a=s*(13+j);b(a,9-(int)(2*Math.sin(j*Math.PI/9)),20,IRON_CHAIN);
            if(j%3==0)b(a,8-(int)(2*Math.sin(j*Math.PI/9)),20,OCHRE_FROGLIGHT);}
    }
    for(int x:new int[]{-6,6}){
        int z=17;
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
    for(int x=-57;x<=57;x++)for(int z=33;z<=96;z++){
        double d=Math.hypot(x/46.,(z-63)/25.)+.046*Math.sin(x*.3)+.037*Math.cos(z*.43);
        int roll=Wilds.hash(x,z);
        if(d>1.04){
            if(d<1.16+Wilds.noise(x,z,5)*.08&&z>41){
                b(x,-1,z,roll%3==0?MOSS_BLOCK:roll%4==0?GRAVEL:SAND);
                if(roll%8==1)b(x,0,z,roll%3==0?AZALEA:FERN);
            }
            continue;
        }
        int depth=d<.7?6:d<.89?4:2;
        box(x,0,z,x,4,z,AIR);
        b(x,-depth-1,z,d>.88?SAND:GRAVEL);
        if(d<1){
            box(x,-depth,z,x,-1,z,WATER);
            if(d>.83&&Wilds.hash(x,z)%13==0)b(x,0,z,LILY_PAD);
        }else{b(x,-1,z,roll%3==0?CLAY:SAND);if(roll%9==0)b(x,0,z,SUGAR_CANE);}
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
            int last=-39;for(int j=0;j<=6;j++){int nx=-39+(int)Math.round(j*Math.cos(a)),ny=4+(int)Math.round(j*Math.sin(a));b(last,ny,51,OAK_PLANKS);b(nx,ny,51,OAK_PLANKS);last=nx;}
            box(x,y,50,x,y,53,SPRUCE_LOG);
        }
    }
    b(-39,4,52,GOLD_BLOCK);
    for(int i=0;i<4;i++)tree(33+i*6,84);
    for(int x=-35;x<=35;x++)for(int z=47;z<=77;z++){
        if(Math.hypot(x/46.,(z-63)/25.)>.60||Math.abs(x)<11&&z>56&&z<68)continue;
        int n=Wilds.hash(x,z);
        b(x,-7,z,n%5==0?SAND:n%4==0?PRISMARINE:CLAY);
        if(n%17==0)b(x,-6,z,SEAGRASS);
        if(n%39==0){b(x,-6,z,SEA_LANTERN);b(x,-5,z,CYAN_STAINED_GLASS);}
    }
    for(int x:new int[]{-15,15}){
        for(int s:new int[]{-1,1})box(x+s*3,-7,63,x+s*3,-3,63,PRISMARINE_BRICKS);
        box(x-3,-2,63,x+3,-2,63,DARK_PRISMARINE);b(x,-2,63,SEA_LANTERN);
        for(int j=0;j<6;j++)b(x+j-3,-6,65+j%2,j%2==0?BRAIN_CORAL_BLOCK:TUBE_CORAL_BLOCK);
    }
    // A broken fishing smack under the millpond. The mast barely clears the surface.
    for(int j=-9;j<=9;j++){
        int r=3-Math.abs(j)/3;
        if(j==2||j==3)continue;
        box(j,-6,62-r,j,-6,62+r,DARK_OAK_PLANKS);
        for(int s:new int[]{-1,1})box(j,-5,62+s*r,j,-4+(j<2?1:0),62+s*r,SPRUCE_PLANKS);
    }
    box(-3,-6,62,-3,2,62,DARK_OAK_LOG);box(-6,-2,62,-2,-2,62,SPRUCE_LOG);
    box(-6,-4,62,-5,-3,62,WHITE_WOOL);b(-3,3,62,LANTERN);b(-1,-5,62,SEA_LANTERN);
    // Two stone footbridges to the banks, leaving the fishing lanes open.
    for(int s:new int[]{-1,1})for(int j=19;j<=49;j++){
        int rise=Math.min(3,Math.min(j-19,49-j));
        box(j*s,rise-2,49,j*s,rise-1,51,MOSSY_STONE_BRICKS);
        for(int z:new int[]{48,52}){
            b(j*s,rise-1,z,DARK_PRISMARINE);
            if(j%6==0){box(j*s,-6,z,j*s,rise,z,STONE_BRICKS);b(j*s,rise+1,z,LANTERN);}
        }
    }
    // Rounded watershed with overlapping shoulders, feathered into the terrain.
    for(int x=-51;x<=51;x++)for(int z=73;z<=134;z++){
        double d=Math.hypot(x*.78,(z-95)*(z<95?1.48:1.0));
        double shoulder=18-Math.hypot((Math.abs(x)-16)*.83,(z-89)*1.14);
        int height=(int)Math.round(Math.max(shoulder,(29-d)*1.48)+Wilds.noise(x,z,8)*3.6);
        height=(int)Math.round(height*Wilds.smooth((z-72)/10.));
        if(height<1||height<Wilds.height(x,z)-99)continue;
        box(x,-5,z,x,height-2,z,Wilds.hash(x,z)%3==0?ANDESITE:STONE);
        b(x,height-1,z,MOSS_BLOCK);b(x,height,z,MOSS_BLOCK);
        if(Wilds.hash(x,z)%9==0)b(x,height+1,z,x%3==0?ALLIUM:FLOWERING_AZALEA);
    }
    // Three separate spring mouths, staggered drops and moss-fringed plunge pools.
    for(int i=0;i<3;i++){
        int x=new int[]{-12,1,13}[i],z=76+i%2*4,top=new int[]{16,28,19}[i],r=i==1?3:1;
        for(int dx=-r-9;dx<=r+9;dx++){
            int y=top+2-Math.max(0,Math.abs(dx)-r)+Wilds.hash(x+dx,z)%3;
            int edge=Math.max(0,Math.abs(dx)-r);
            y=Math.max(2,(int)Math.round(y*Wilds.smooth((11-edge)/9.)));
            for(int j=0;j<10;j++){
                int peak=(int)Math.round((y+j/2)*Wilds.smooth((11-j)/6.));
                box(x+dx,-4,z+j,x+dx,peak,z+j,j==0||edge>3?MOSSY_COBBLESTONE:ANDESITE);
                b(x+dx,peak+1,z+j,MOSS_BLOCK);
                b(x+dx,peak+2,z+j,(j+dx)%3==0?PINK_TULIP:FLOWERING_AZALEA);
            }
            if(Math.abs(dx)<=r){
                // the water runs in a slot cut into the cliff: rock behind, rock on both sides
                box(x+dx,0,z-1,x+dx,top+3,z-1,AIR);
                box(x+dx,-2,z,x+dx,top,z,WATER);
                box(x+dx,top+1,z,x+dx,top+3,z,AIR);
                for(int yy=-3;yy<=top;yy++)b(x+dx,yy,z+1,yy%4==0?SEA_LANTERN:MOSSY_STONE_BRICKS);
                b(x+dx,-3,z,SEA_LANTERN);
            }else{
                int depth=1+Wilds.hash(x+dx,z)%3;
                if(y<7)continue;
                box(x+dx,-4,z-depth,x+dx,y-3,z-1,MOSSY_STONE_BRICKS);
                b(x+dx,y-2,z-depth,FLOWERING_AZALEA_LEAVES);
                box(x+dx,y-6,z-depth-1,x+dx,y-3,z-depth-1,AZALEA_LEAVES);
                if(dx%2==0)b(x+dx,y-7,z-depth-1,VERDANT_FROGLIGHT);
            }
        }
        // side walls that frame the chute down to the pool
        for(int dx:new int[]{-r-1,r+1})for(int yy=-2;yy<=top;yy++)b(x+dx,yy,z,yy%5==2?VERDANT_FROGLIGHT:MOSSY_COBBLESTONE);
        // a round plunge pool right under the falls, with a stone rim and a lit floor
        for(int dx=-r-3;dx<=r+3;dx++)for(int j=0;j<=6;j++){
            double e=Math.hypot(dx/(r+2.6),(j-2.5)/3.6);if(e>1.15)continue;
            int u=x+dx,v=z-1-j;
            if(e>.92){b(u,-1,v,MOSSY_STONE_BRICKS);b(u,0,v,(dx+j)%3==0?MOSS_CARPET:AIR);continue;}
            b(u,-3,v,(dx+j)%3==0?SEA_LANTERN:PRISMARINE);box(u,-2,v,u,-1,v,WATER);b(u,0,v,(dx*7+j)%9==0?LILY_PAD:AIR);
        }
    }
 }
 void grove(int i,int x,int z){
    Random rnd=new Random(91+i);
    Material base=new Material[]{MOSS_BLOCK,HAY_BLOCK,MYCELIUM,DEEPSLATE_BRICKS,SNOW_BLOCK,BLUE_TERRACOTTA,PRISMARINE}[i];
    Material edge=new Material[]{ROOTED_DIRT,HONEYCOMB_BLOCK,PURPLE_TERRACOTTA,TUFF,PACKED_ICE,PURPLE_STAINED_GLASS,PRISMARINE_BRICKS}[i];
    for(int a=-20;a<=20;a++)for(int c=-20;c<=20;c++){
        double d=Math.hypot(a,c);if(d>20)continue;
        b(x+a,-1,z+c,(int)(d+.5)%6==0||rnd.nextInt(6)==0?edge:base);
        if(d<17)b(x+a,0,z+c,AIR);
    }
    for(int n=0;n<14;n++){
        double a=n*Math.PI/7;
        int u=x+(int)Math.round(17*Math.cos(a)),v=z+(int)Math.round(17*Math.sin(a));
        if(Math.abs(u-x)<3||Math.abs(v-z)<3||Math.hypot(u-x-12,v-z-13)<9)continue;
        if(i==6||i==3&&v<z||i==4&&v<z+10||i==5&&v<z+11||i==0&&u<x&&v>z)continue;
        int r=3+n%4;
        switch(i){
            case 0 -> {
                box(u,0,v,u,r+4,v,DARK_OAK_LOG);
                disc(u,r+3,v,3,FLOWERING_AZALEA_LEAVES);
                box(u+1,3,v,u+1,r+3,v,IRON_CHAIN);b(u+1,2,v,VERDANT_FROGLIGHT);
                box(u-1,0,v-1,u+1,0,v-1,MOSSY_COBBLESTONE);
            }
            case 1 -> {
                for(int j=0;j<=r+2;j++)disc(u,j,v,j==0||j>r?1:2,j%3==0?HONEYCOMB_BLOCK:HONEY_BLOCK);
                b(u,1,v+2,BEEHIVE);b(u,r+3,v,SHROOMLIGHT);
            }
            case 2 -> {
                box(u,0,v,u,r,v,MUSHROOM_STEM);
                disc(u,r,v,4,n%2==0?RED_MUSHROOM_BLOCK:WARPED_WART_BLOCK);
                disc(u,r+1,v,3,SHROOMLIGHT);disc(u,r+2,v,2,RED_MUSHROOM_BLOCK);
                box(u,1,v+2,u,r-1,v+2,TWISTING_VINES);
            }
            case 3 -> {for(int j=0;j<r+5;j++)disc(u,j,v,Math.max(0,(r+5-j)/3),j<4?BASALT:AMETHYST_BLOCK);}
            case 4 -> {for(int j=0;j<r+6;j++)disc(u,j,v,(r+6-j)/4,j<4?BLUE_ICE:j<r+4?PACKED_ICE:SNOW_BLOCK);}
            case 5 -> {
                for(int j=0;j<40;j++){
                    double q=j*Math.PI/20;
                    b(u+(int)Math.round(3*Math.cos(q)),4+(int)Math.round(3*Math.sin(q)),v,j%5==0?SEA_LANTERN:AMETHYST_BLOCK);
                }
                b(u,4,v,END_ROD);
            }
            case 6 -> {
                disc(u,-1,v,4,WATER);disc(u,0,v,3,GREEN_TERRACOTTA);
                for(int j=-1;j<=1;j++){b(u+j,1,v,PINK_WOOL);b(u,1,v+j,PINK_WOOL);}
                b(u,2,v,OCHRE_FROGLIGHT);
            }
        }
    }
    disc(x+12,-1,z+13,7,edge);
    for(int j=-5;j<=3;j++)disc(x+12,j,z+13,5,j<0?WATER:AIR);
    for(int u=-5;u<=5;u++)for(int v=-5;v<=5;v++){
        int d=u*u+v*v;if(d>26)continue;
        int px=x+12+u,pz=z+13+v,n=Wilds.hash(px,pz),bottom=d<10?-6:d<19?-5:-4;
        box(px,-6,pz,px,bottom,pz,n%3==0?PRISMARINE_BRICKS:n%2==0?SAND:CLAY);
        if(n%7==0)b(px,bottom+1,pz,SEAGRASS);
        if(n%11==0)b(px,bottom,pz,SEA_LANTERN);
        if(d>19&&n%3==0)b(px,bottom+1,pz,new Material[]{TUBE_CORAL_BLOCK,BRAIN_CORAL_BLOCK,HORN_CORAL_BLOCK}[n%7%3]);
    }
    if(i==0){
        for(int u:new int[]{-12,-6,6,12}){
            box(x+u,0,z-10,x+u,4,z-9,STRIPPED_DARK_OAK_LOG);
            box(x+u-2,4,z-10,x+u+2,5,z-9,AZALEA_LEAVES);
            b(x+u,3,z-8,LANTERN);
        }
        box(x-14,0,z+6,x-10,0,z+7,OAK_LOG);box(x-13,0,z+8,x-10,2,z+11,AIR);
        b(x-12,-1,z+9,MOSS_BLOCK);
    }
    if(i==1||i==2)for(int j=0;j<3;j++){
        int u=x+Wilds.nestX[j],v=z+Wilds.nestZ[j]-2;
        box(u-3,0,v-2,u+3,6,v+3,AIR);
        for(int y=0;y<3;y++)disc(u,y,v,1,i==1?BAMBOO_BLOCK:MUSHROOM_STEM);
        disc(u,3,v,3,new Material[]{RED_WOOL,YELLOW_WOOL,LIGHT_BLUE_WOOL}[j]);
        disc(u,4,v,1,SHROOMLIGHT);
        b(u,1,v+2,i==1?BEE_NEST:NOTE_BLOCK);
        b(u,0,v+2,edge);
        for(int k:new int[]{-2,2})b(u+k,0,v+2,i==1?DANDELION:RED_MUSHROOM);
    }
    if(i==3){
        // Crystalline sea cave with a wreck, lanterns and a buried captain's chest.
        for(int u=-12;u<=12;u++)for(int v=-21;v<=-5;v++){
            int top=13-Math.abs(u)/2+rnd.nextInt(3);
            boolean wall=Math.abs(u)>9||v<=-20||v>=-6&&Math.abs(u)>3;
            box(x+u,0,z+v,x+u,top,z+v,AIR);
            box(x+u,wall?0:top-3,z+v,x+u,top,z+v,rnd.nextBoolean()?TUFF:DEEPSLATE);
            b(x+u,-1,z+v,u< -4?WATER:rnd.nextBoolean()?SAND:GRAVEL);
            if(!wall&&rnd.nextInt(5)==0)box(x+u,top-5,z+v,x+u,top-4,z+v,rnd.nextBoolean()?AMETHYST_BLOCK:SEA_LANTERN);
        }
        for(int j=0;j<3;j++)box(x-9,0+j,z-15-j,x-5,0+j,z-10+j,j==0?DARK_OAK_PLANKS:SPRUCE_PLANKS);
        box(x-7,1,z-12,x-7,8,z-12,DARK_OAK_LOG);box(x-6,5,z-12,x-4,7,z-12,WHITE_WOOL);
        for(int u:new int[]{-3,3}){box(x+u,0,z-7,x+u,3,z-7,SPRUCE_LOG);b(x+u,4,z-7,LANTERN);}
        b(x+3,0,z-16,BARREL);b(x+4,0,z-16,LANTERN);
    }
    if(i==4){
        for(int u=-16;u<=16;u++)for(int v=-16;v<=10;v++)if(u<5||v<5)b(x+u,-1,z+v,PACKED_ICE);
        for(int j=0;j<4;j++){
            int u=x+Wilds.gateX[j],v=z+Wilds.gateZ[j];
            box(u-2,0,v-1,u+2,5,v+1,AIR);
            for(int d:new int[]{-2,2})box(u+d,0,v,u+d,3,v,BLUE_ICE);
            box(u-2,4,v,u+2,4,v,j%2==0?RED_WOOL:CYAN_WOOL);
            b(u,4,v,SEA_LANTERN);
        }
    }
    if(i==5){
        for(int j=0;j<3;j++){
            int u=x+Wilds.starX[j],v=z+Wilds.starZ[j];
            box(u-2,0,v-2,u+2,12,v+2,AIR);
            disc(u,-1,v,2,AMETHYST_BLOCK);b(u,0,v,LODESTONE);
            for(int d=-2;d<=2;d++){b(u+d,8,v,END_ROD);b(u,8+d,v,END_ROD);}
            b(u,8,v,PEARLESCENT_FROGLIGHT);
        }
    }
    if(i==6){
        // A continuous wetland with walkable overlapping lily chains.
        for(int u=-30;u<=30;u++)for(int v=-30;v<=30;v++){
            double d=Math.hypot(u,v);
            if(d>29+Wilds.noise(x+u,z+v,6)*1.6)continue;
            int n=Wilds.hash(x+u,z+v);
            box(x+u,0,z+v,x+u,4,z+v,AIR);
            box(x+u,-5,z+v,x+u,-1,z+v,WATER);
            b(x+u,-6,z+v,n%19==0?SEA_LANTERN:n%3==0?SAND:PRISMARINE);
            if(n%11==0)b(x+u,-5,z+v,SEAGRASS);
            if(n%13==0&&d>6)b(x+u,0,z+v,LILY_PAD);
        }
        disc(x,-1,z,5,MOSS_BLOCK);
        for(int side=0;side<4;side++)for(int j=1;j<=7;j++){
            int u=x+Wilds.rx(side,j%2,4*j),v=z+Wilds.rz(side,j%2,4*j);
            disc(u,0,v,2,AIR);disc(u,-1,v,2,j%2==0?MOSS_BLOCK:GREEN_TERRACOTTA);
            if(j%2==1){
                int f=u+Wilds.rx(side,3,0),g=v+Wilds.rz(side,3,0);
                disc(f,-1,g,2,GREEN_TERRACOTTA);disc(f,0,g,1,PINK_WOOL);b(f,1,g,OCHRE_FROGLIGHT);
            }
        }
        for(int j=0;j<20;j++){
            int u=x+(int)Math.round(Math.cos(j*Math.PI/10)*15),v=z+(int)Math.round(Math.sin(j*Math.PI/10)*15);
            if(Math.hypot(u-x-12,v-z-13)<5)continue;
            disc(u,-1,v,3,MOSS_BLOCK);disc(u,0,v,2,AIR);
        }
        box(x-2,-1,z-14,x+2,-1,z-11,MANGROVE_PLANKS);
        for(int u:new int[]{-3,3}){box(x+u,-5,z-11,x+u,3,z-11,MANGROVE_LOG);b(x+u,4,z-11,VERDANT_FROGLIGHT);}
        b(x+12,0,z+13,AIR);
    }
    box(x+2,0,z+2,x+4,3,z+4,AIR);disc(x+3,-1,z+3,1,edge);
    b(x,-1,z,OCHRE_FROGLIGHT);
 }
 void fountain(int x,int y,int z){
    for(int u=-2;u<=2;u++)for(int v=-1;v<=1;v++){
        if(Math.abs(u)+Math.abs(v)>2)continue;
        b(x+u,y-1,z+v,SEA_LANTERN);
        b(x+u,y,z+v,v==0&&Math.abs(u)<2?WATER:PRISMARINE_BRICKS);
    }
    b(x,y,z,CHISELED_QUARTZ_BLOCK);b(x,y+1,z,QUARTZ_PILLAR);
    b(x,y+2,z,SEA_LANTERN);b(x,y+3,z,PRISMARINE_BRICK_SLAB);
 }
 void lookout(){
    for(int x=-30;x<=30;x++)for(int z=-30;z<=30;z++){
        double r=Math.hypot(x,z);
        if(r<19||r>29)continue;
        box(x,27,z,x,32,z,AIR);
        b(x,26,z,r<20.5||r>27.5?DARK_OAK_PLANKS:(x+z)%5==0?STRIPPED_SPRUCE_LOG:OAK_PLANKS);
        if(r<20.3||r>27.65)b(x,27,z,SPRUCE_FENCE);
        if(r>27.8)b(x,25,z,STRIPPED_DARK_OAK_LOG);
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
        box(x-1,27,22,x+1,27,22,CHERRY_STAIRS);
        for(int d:new int[]{-2,2}){b(x+d,27,22,SPRUCE_SLAB);b(x+d,27,21,FLOWERING_AZALEA_LEAVES);}
    }
    for(int x:new int[]{-6,6})fountain(x,0,18);
    fountain(0,27,20);
    for(int x=-10;x<=10;x++){
        int y=33-Math.round(2*(float)Math.cos(x*.31));
        b(x,y,23,IRON_CHAIN);if(x%4==0)b(x,y-1,23,OCHRE_FROGLIGHT);
    }
    for(int x:new int[]{-10,10})box(x,27,23,x,35,23,SPRUCE_LOG);
 }
 void hall(){
    // Cross-shaped tree hall. Keep the trunk as the outer shell.
    for(int y=0;y<=8;y++)disc(0,y,0,10,AIR);
    disc(0,-1,0,10,STRIPPED_SPRUCE_WOOD);disc(0,8,0,10,DARK_OAK_PLANKS);
    disc(0,-1,0,6,CHERRY_PLANKS);disc(0,-1,0,4,CALCITE);
    box(-3,0,4,3,5,19,AIR);box(-3,-1,5,3,-1,19,STRIPPED_OAK_WOOD);
    box(-18,0,-2,18,4,2,AIR);box(-29,-1,-2,29,-1,2,OAK_PLANKS);
    for(int j=-2;j<=2;j++){
        b(j,5,18,CHERRY_LOG);b(j,4,18,j%2==0?OCHRE_FROGLIGHT:CHERRY_LEAVES);
        box(j,0,-7,j,4,-7,Math.abs(j)==2||j==4?AMETHYST_BLOCK:WARPED_PLANKS);
    }
    for(int s:new int[]{-1,1}){
        box(4*s,0,-6,4*s,2,-6,STRIPPED_CHERRY_LOG);b(4*s,1,-6,CHISELED_COPPER);
        b(4*s,3,-6,PEARLESCENT_FROGLIGHT);box(4*s,4,-6,4*s,7,-6,IRON_CHAIN);
        box(2*s,0,-7,2*s,5,-7,STRIPPED_DARK_OAK_LOG);
        box(2*s,6,-7,2*s,7,-7,IRON_CHAIN);b(2*s,3,-6,LANTERN);b(2*s,4,-6,SPRUCE_FENCE);
        b(s,1,-7,CHISELED_COPPER);b(s,2,-7,YELLOW_STAINED_GLASS);b(s,3,-7,OCHRE_FROGLIGHT);
        box(s,4,-6,s,4,-6,CHERRY_PLANKS);b(s,5,-6,FLOWERING_AZALEA_LEAVES);
        for(int j=-2;j<=2;j++){
            int x=s*6+j;if(Math.abs(x)==4)continue;
            box(x,0,-5,x,4,-5,j%2==0?BOOKSHELF:STRIPPED_DARK_OAK_LOG);
            b(x,0,-4,j%2==0?POLISHED_DIORITE:CHERRY_PLANKS);
            b(x,4,-4,j%2==0?WHITE_WOOL:s<0?CYAN_WOOL:PINK_WOOL);
            b(x,0,4,j%2==0?BARREL:CHISELED_BOOKSHELF);
            b(x,1,4,j==0?LANTERN:j%2==0?POTTED_FERN:CAKE);
        }
        for(int x:new int[]{3,8})for(int z:new int[]{-3,3}){
            box(s*x,4,z,s*x,7,z,IRON_CHAIN);b(s*x,3,z,OCHRE_FROGLIGHT);
        }
        for(int j=0;j<6;j++){
            int x=s*(4+j);b(x,-1,0,s<0?CYAN_TERRACOTTA:PINK_TERRACOTTA);
            b(x,7,0,FLOWERING_AZALEA_LEAVES);
        }
    }
    box(-1,-1,-6,1,-1,-4,BAMBOO_MOSAIC);box(-1,-1,-4,1,-1,-4,OXIDIZED_COPPER);
    box(-1,0,-8,1,4,-8,OCHRE_FROGLIGHT);box(0,0,-7,0,3,-7,STRIPPED_SPRUCE_LOG);
    b(0,1,-7,CHISELED_COPPER);b(0,4,-6,OCHRE_FROGLIGHT);b(0,5,-6,CHERRY_LEAVES);
    for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)if(Math.abs(x)+Math.abs(z)==3)b(x,7,z,SHROOMLIGHT);
    for(int x=-28;x<=-17;x++){box(x,0,-2,x,4,2,AIR);if(x%4==0)b(x,-1,0,SEA_LANTERN);}
 }
 void stadium(){
    int cx=-64;
    box(cx-34,0,-29,cx+34,27,29,AIR);
    for(int x=-32;x<=32;x++)for(int z=-22;z<=22;z++){
        Material[] col=Arenas.rooms[0].blocks[Arenas.cell(x,z)];
        for(int y=0;y<=6;y++){
            if(y>1&&(Math.abs(z)==22||Math.abs(x)==32))continue;
            if(col[y]!=null&&col[y]!=AIR)b(cx+x,y-1,z,col[y]);
        }
        if(Math.abs(Math.hypot(x,z)-6)<.48)b(cx+x,-1,z,WHITE_CONCRETE);
    }
    for(int s:new int[]{-1,1}){
        for(int x=-30;x<=30;x++){
            for(int j=0;j<6;j++){
                int z=s*(23+j);box(cx+x,-1,z,cx+x,j-1,z,j%2==0?SPRUCE_PLANKS:STRIPPED_OAK_WOOD);
                if(Math.floorMod(x,10)!=0)b(cx+x,j,z,j%2==0?CHERRY_SLAB:DARK_OAK_SLAB);
            }
            if(x%10==0){
                box(cx+x,5,s*29,cx+x,11,s*29,SPRUCE_LOG);box(cx+x-1,11,s*29,cx+x+1,12,s*29,SEA_LANTERN);
                box(cx+x,0,s*29,cx+x,5,s*29,STRIPPED_DARK_OAK_LOG);
            }
            for(int z=25;z<=29;z++)b(cx+x,10,s*z,(x/3)%2==0?WHITE_WOOL:x<0?RED_WOOL:BLUE_WOOL);
        }
        box(cx+33*s,-1,-22,cx+33*s,-1,22,SMOOTH_STONE);
        for(int dx:new int[]{-27,-9,9,27}){
            int x=cx+dx;
            box(x,0,s*29,x,15,s*29,DARK_PRISMARINE);
            for(int j=0;j<=6;j++)b(x,13+j/3,s*(29-j),OXIDIZED_COPPER);
            box(x-2,14,s*22,x+2,16,s*22,SEA_LANTERN);
            box(x-2,17,s*22,x+2,17,s*22,DEEPSLATE_TILES);
            b(x,15,s*23,SEA_LANTERN);
        }
    }
    // Invisible, passable field lights prevent a dark centre under open sky.
    for(int dx=-28;dx<=28;dx+=7)for(int z=-18;z<=18;z+=6)b(cx+dx,3,z,LIGHT);
 }
 void boutique(){
    // Makeover.library is the only owner of the fitted western reading nook.
    // Pearl and plum velvet counter under a scalloped canopy.
    box(5,0,-6,8,5,-3,AIR);
    box(5,0,-6,8,5,-6,PURPLE_TERRACOTTA);
    for(int x=5;x<=8;x++){
        box(x,0,-5,x,0,-3,STRIPPED_CHERRY_LOG);
        b(x,0,-4,CALCITE);b(x,1,-5,PEARLESCENT_FROGLIGHT);
        box(x,5,-6,x,5,-2,x%2==0?WHITE_WOOL:PINK_WOOL);
        b(x,4,-2,x%2==0?PINK_WOOL:WHITE_WOOL);
        box(x,-1,-2,x,-1,2,x==5||x==8?CHERRY_PLANKS:PURPLE_TERRACOTTA);
        b(x,-1,1,x==6||x==7?PEARLESCENT_FROGLIGHT:CHERRY_PLANKS);
        if(x==5||x==8){
            box(x,1,-5,x,4,-5,STRIPPED_CHERRY_LOG);
            b(x,3,-5,OCHRE_FROGLIGHT);b(x,1,-3,POTTED_AZALEA_BUSH);
        }
    }
    // Woven rugs, a framed mountain mosaic and hanging foliage in the entrance hall.
    for(int z=1;z<=5;z++)for(int x=-2;x<=2;x++)
        b(x,-1,z,Math.abs(x)==2?PINK_WOOL:z%2==0?WHITE_WOOL:CHERRY_PLANKS);
    for(int s:new int[]{-1,1})for(int j=0;j<5;j++){
        box(s*(j+3),6-j%3,3,s*(j+3),7,3,FLOWERING_AZALEA_LEAVES);
        if(j==2)b(s*(j+3),3,3,OCHRE_FROGLIGHT);
    }
    // Frame the east exit with a lit arcade and extend Maple's display wall.
    for(int x=9;x<=17;x++){
        for(int z=-2;z<=2;z++)b(x,-1,z,Math.abs(z)==2?DARK_PRISMARINE:x%4==0?CALCITE:BIRCH_PLANKS);
        for(int z:new int[]{-3,3}){
            box(x,0,z,x,4,z,x%4==1?STRIPPED_DARK_OAK_LOG:z<0?CHERRY_PLANKS:BOOKSHELF);
            b(x,4,z,x%2==1?FLOWERING_AZALEA_LEAVES:STRIPPED_CHERRY_LOG);
            if(x%4==3){b(x,2,z,OCHRE_FROGLIGHT);b(x,0,z/2*2,BARREL);b(x,1,z/2*2,POTTED_FERN);}
        }
        box(x,5,-3,x,5,3,SPRUCE_PLANKS);
        if(x%4==1){b(x,4,0,IRON_CHAIN);b(x,3,0,LANTERN);}
    }
    for(int x=-8;x<=-4;x++){
        b(x,-1,3,CHERRY_PLANKS);b(x,0,4,x==-6?CHISELED_STONE_BRICKS:STRIPPED_OAK_LOG);
        b(x,1,4,x==-6?AIR:Math.abs(x+6)==1?POTTED_DANDELION:LANTERN);
        b(x,2,4,AIR);b(x,3,4,FLOWERING_AZALEA_LEAVES);
    }
    for(int x=-1;x<=1;x++)for(int y=0;y<=3;y++)
        b(x,y,-7,x==0&&y==1?CHISELED_COPPER:y==3?DARK_OAK_PLANKS:STRIPPED_SPRUCE_LOG);
    // Full wraparound fitting room. The amber skylight frames a pale stone dais.
    box(-6,126,-6,6,133,6,AIR);
    box(-6,125,-6,6,125,6,CHERRY_PLANKS);
    box(-6,133,-6,6,133,6,STRIPPED_DARK_OAK_LOG);
    disc(0,133,1,4,PEARLESCENT_FROGLIGHT);disc(0,133,1,3,YELLOW_STAINED_GLASS);
    for(int s:new int[]{-1,1}){
        box(6*s,126,-6,6*s,132,6,STRIPPED_CHERRY_LOG);
        box(-6,126,6*s,6,132,6*s,BLUE_TERRACOTTA);
        for(int x=2;x<=5;x++){
            box(s*x,126,5,s*x,132,5,x%2==0?PURPLE_WOOL:PURPLE_TERRACOTTA);
            box(s*x,132-x/2,4,s*x,132,4,CHERRY_LEAVES);
            b(s*x,126,5,CHERRY_PLANKS);
        }
        for(int z:new int[]{-3,0,3}){
            box(4*s,129,z,4*s,132,z,IRON_CHAIN);
            b(4*s,128,z,OCHRE_FROGLIGHT);b(4*s,126,z,FLOWERING_AZALEA);
        }
        box(5*s,126,-5,5*s,126,5,BOOKSHELF);
        box(5*s,127,-5,5*s,127,5,STRIPPED_OAK_LOG);
    }
    for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)if(Math.abs(x)==3||Math.abs(z)==3)
        b(x,125,z,(x+z)%3==0?PEARLESCENT_FROGLIGHT:PINK_WOOL);
    for(int s:new int[]{-1,1}){
        box(3*s,127,4,3*s,129,4,STRIPPED_CHERRY_LOG);
        b(3*s,128,4,PEARLESCENT_FROGLIGHT);
        box(s,127,5,s,129,5,PINK_WOOL);b(s,128,5,WHITE_WOOL);
    }
    disc(0,125,2,3,STRIPPED_DARK_OAK_LOG);disc(0,125,2,2,CALCITE);
    for(int d:new int[]{-2,2}){b(d,125,2,OCHRE_FROGLIGHT);b(0,125,2+d,OCHRE_FROGLIGHT);}
 }
 void grotto(int k,int x,int z){
    Material rock=switch(k){case 0->MOSSY_COBBLESTONE;case 3->TUFF;case 4->PACKED_ICE;default->MOSS_BLOCK;};
    for(int i=-7;i<=7;i++)for(int j=-6;j<=6;j++){
        double d=Math.hypot(i,j*.98);
        if(d>7)continue;
        int top=(int)Math.round(1+6*Wilds.smooth((8-d)/5.)+Wilds.noise(x+i,z+j,3));
        box(x+i,-3,z+j,x+i,top,z+j,rock);
        b(x+i,top,z+j,k==4?SNOW_BLOCK:k==3?DEEPSLATE:FLOWERING_AZALEA_LEAVES);
        int passage=j>0?1:-1;
        if(d<3.6||j>=0&&Math.abs(i-passage)<=1){
            int roof=d<3?4:2;
            box(x+i,0,z+j,x+i,roof,z+j,AIR);
            b(x+i,-1,z+j,Wilds.trail[k]);
        }
    }
    for(int d:new int[]{-1,1}){
        box(x+2*d,3,z,x+2*d,5,z,IRON_CHAIN);b(x+2*d,2,z,k==4?SEA_LANTERN:OCHRE_FROGLIGHT);
        b(x+d,0,z-3,k==3?AMETHYST_CLUSTER:k==4?BLUE_ICE:AZALEA);
    }
    if(k==0){box(x-4,0,z+5,x-1,0,z+5,DARK_OAK_LOG);b(x-3,1,z+5,BROWN_MUSHROOM);}
    if(k==6)b(x-2,0,z-1,CAULDRON);
    else b(x-2,0,z-1,JUKEBOX);
 }
 void prepare(Wilds wild){
    plan=wild;
    garden();heart();trim();harbor();lookout();crown();midway();
    // Steam vents around the safe volcanic pool.
    for(int j=0;j<9;j++){
        double a=j*Math.PI/6;
        int x=-55+(int)Math.round(Math.cos(a)*17),z=205+(int)Math.round(Math.sin(a)*17);
        int y=Wilds.height(x,z)-99;
        box(x,y-3,z,x,y+1+j%4,z,BASALT);b(x,y+2+j%4,z,j%3==0?SHROOMLIGHT:TUFF);
    }
    // Each horizon has a different skyline within sight of the canopy.
    for(int i=0;i<7;i++){
        int xx=sites[i][0],zz=sites[i][1];double len=Math.hypot(xx,zz);
        int x=(int)Math.round(xx*106/len),z=(int)Math.round(zz*106/len);
        if(i==0){x=-119;z=-22;}if(i==5){x=127;z=54;}
        if(i==6){x=54;z=99;}if(i==4){x=161;z=-126;}
        for(int j=-1;j<=1;j++){
            int u=x+(int)Math.round(zz*12*j/len),v=z-(int)Math.round(xx*12*j/len);
            if(Wilds.roadGap(u,v)<6)continue;
            int y=Wilds.height(u,v)-99,top=y+32-Math.abs(j)*10;
            if(i==3||i==4){
                for(int q=y-10;q<top;q++)disc(u,q,v,Math.max(0,(top-q)/(i==4?4:5)),q>top-9?(i==3?AMETHYST_BLOCK:SNOW_BLOCK):i==3?DEEPSLATE:BLUE_ICE);
            }else{
                box(u-1,y-9,v-1,u+1,top,v+1,Wilds.bark[i]);
                for(int q=-4;q<=4;q++)disc(u,top+q,v,10-Math.abs(q),Wilds.crown[i]);
                for(int f:new int[]{-5,5}){box(u+f,top-9,v,u+f,top-4,v,IRON_CHAIN);b(u+f,top-10,v,OCHRE_FROGLIGHT);}
            }
        }
    }
    for(int i=0;i<sites.length;i++){
        region(i);int x=sites[i][0],z=sites[i][1];
        for(int d:new int[]{-1,1}){

            bench(x+14*d,z-25);lamp(x+18*d,z-24);
        }

        for(int j=-34;j<=34;j++){
            box(x-1,0,z+j,x+1,3,z+j,AIR);box(x+j,0,z-1,x+j,3,z+1,AIR);
            if(Math.abs(j)>4&&Math.abs(j)<31)for(int side=-1;side<=1;side++){
                if(side!=0&&Wilds.hash(j,side+i)%3==0)continue;
                b(x+side,-1,z+j,Wilds.trail[i]);b(x+j,-1,z+side,Wilds.trail[i]);
            }
        }
        grove(i,x,z);
        int runeX=x-21,runeZ=z+12;
        box(runeX-2,0,runeZ-2,runeX+2,3,runeZ+2,AIR);
        disc(runeX,-1,runeZ,2,Wilds.trail[i]);
        for(int side:new int[]{-1,1}){
            b(runeX+side,-1,runeZ,SEA_LANTERN);b(runeX,-1,runeZ+side,SEA_LANTERN);
        }
        b(runeX,-1,runeZ,LODESTONE);
        for(int dir=0;dir<4;dir++){
            int xx=x+Wilds.rx(dir,0,-31),zz=z+Wilds.rz(dir,0,-31);
            disc(xx,-1,zz,2,Wilds.floor[i]);box(xx,0,zz,xx,0,zz,Wilds.bark[i]);
            b(xx,1,zz,BELL);
            for(int s:new int[]{-2,2}){
                int px=xx+Wilds.rx(dir,s,0),pz=zz+Wilds.rz(dir,s,0);
                box(px,0,pz,px,3,pz,Wilds.bark[i]);b(px,4,pz,OCHRE_FROGLIGHT);
            }
        }
    }
    grotto(0,-232,-14);grotto(3,37,-246);grotto(4,170,-184);grotto(6,92,201);
    for(int spot:new int[]{0,3,4}){
        int x=spot==0?-232:spot==3?37:170,z=spot==0?-14:spot==3?-246:-184;
        for(int d:new int[]{-1,1}){
            b(x+2*d,0,z+1,CHERRY_STAIRS);
            b(x+2*d,0,z-2,spot==3?AMETHYST_CLUSTER:FLOWERING_AZALEA);
            b(x+2*d,2,z,spot==4?SEA_LANTERN:SHROOMLIGHT);
            b(x+d,-1,z,spot==4?BLUE_ICE:spot==3?POLISHED_BLACKSTONE:STRIPPED_OAK_LOG);
        }
    }
    // A recessed shelf just inside the eastern waterfall curtain.
    int lip=Wilds.spill();
    for(int z=41;z<=45;z++){
        int end=lip-1;while(Wilds.shore(end,z)<0)end--;
        box(lip-6,-23,z,end,-20,z,DARK_PRISMARINE);
        box(lip-6,-19,z,end,-16,z,AIR);
        box(lip-6,-15,z,end,-14,z,PRISMARINE_BRICKS);
        box(lip-6,-19,z,lip-6,-16,z,PRISMARINE_BRICKS);
        if(z==41||z==45)box(lip-6,-19,z,end,-16,z,PRISMARINE);
    }
    b(lip-4,-19,43,JUKEBOX);b(lip-6,-17,43,SEA_LANTERN);
    for(int z:new int[]{42,44}){
        b(lip-5,-19,z,CHERRY_STAIRS);b(lip-6,-17,z,SEA_LANTERN);
        b(lip-4,-16,z,FLOWERING_AZALEA_LEAVES);b(lip-5,-20,z,DARK_OAK_PLANKS);
    }
    int shelf=Wilds.height(-44,205)-99;
    b(-44,shelf,205,JUKEBOX);
    for(int z:new int[]{203,207}){
        box(-45,shelf-3,z,-43,shelf-1,z,POLISHED_BASALT);
        b(-44,shelf,z,CHERRY_STAIRS);b(-43,shelf,z,LANTERN);
    }
    // A spiral of stone shelves leading to a moonlit listening perch.
    for(int j=0;j<7;j++){
        box(244,-1,84-j,246,j-1,84-j,PURPLE_TERRACOTTA);
        box(244,j,84-j,246,j+3,84-j,AIR);
    }
    box(243,-1,74,247,5,77,WARPED_PLANKS);
    box(243,6,74,247,10,77,AIR);b(244,6,75,JUKEBOX);
    for(int x:new int[]{243,247}){box(x,6,74,x,8,74,WARPED_STEM);b(x,9,74,PEARLESCENT_FROGLIGHT);}
    for(int x:new int[]{243,247}){
        b(x,6,76,CHERRY_STAIRS);b(x,6,77,FLOWERING_AZALEA);b(x,8,75,CHERRY_LEAVES);
    }
    // An illuminated promenade from the boutique to the game courts.
    for(int x=16;x<=55;x++){
        int center=(int)Math.round(6*Wilds.smooth((x-21)/19.));
        for(int z=-3;z<=3;z++){
            box(x,0,z+center,x,5,z+center,AIR);
            b(x,-1,z+center,Math.abs(z)==3?DARK_PRISMARINE:z==0&&x%7==0?SEA_LANTERN:(x+z)%5==0?CALCITE:STRIPPED_BIRCH_WOOD);
        }
        if(x%7==3)for(int d:new int[]{-4,4}){
            for(int j=-2;j<=2;j++){
                int z=center+d+(j==0?Integer.signum(d):0);
                b(x+j,0,z,Math.abs(j)==2?FLOWERING_AZALEA:j==0?OCHRE_FROGLIGHT:AZALEA_LEAVES);
                if(j==0||j==Integer.signum(d))b(x+j,1,z,FLOWERING_AZALEA_LEAVES);
            }
            b(x,0,center+d,CHERRY_SLAB);
        }
    }
    for(int x=49;x<=120;x++)for(int j=-3;j<=3;j++){
        b(x,-1,24+j,Math.abs(j)==3?DARK_PRISMARINE:Math.abs(j)==2?CHERRY_PLANKS:x%5==0?CALCITE:SMOOTH_SANDSTONE);
    }
    for(int x=65;x<=100;x+=5){
        b(x,-1,24,SEA_LANTERN);
        for(int d:new int[]{-1,1})b(x,-1,24+d,BLACK_TERRACOTTA);
    }
    for(int x:new int[]{68,76,92,100}){
        b(x,0,29,CHERRY_STAIRS);
        for(int j:new int[]{-1,1}){b(x+j,0,29,FLOWERING_AZALEA_LEAVES);b(x+j,1,29,LANTERN);}
    }
    // A continuous brass-edged promenade linking both courts and the piano.
    for(int x=13;x<=122;x++){
        int mid=x>=49?24:6+(int)Math.round(18*Wilds.smooth((x-15)/34.));
        for(int off=-4;off<=4;off++){
            int z=mid+off;
            if(x<22&&z<9||x>=65&&x<=100&&Math.abs(off)<=1)continue;
            int side=Math.abs(off);
            b(x,-1,z,side==4?DARK_PRISMARINE:side==3?(x%6==0?SEA_LANTERN:CUT_COPPER):
                (x/4+Math.floorDiv(off+2,3))%2==0?SMOOTH_SANDSTONE:BIRCH_PLANKS);
        }
    }
    for(int i=1;i<3;i++){
        int c=gx(i);
        for(int z=15;z<=22;z++)for(int dx=-3;dx<=3;dx++)
            b(c+dx,-1,z,Math.abs(dx)==3?(z%2==0?OCHRE_FROGLIGHT:DARK_PRISMARINE):
                Math.abs(dx)==2?(i==1?ORANGE_TERRACOTTA:LIGHT_BLUE_TERRACOTTA):SMOOTH_SANDSTONE);
        for(int d:new int[]{-1,1}){
            int a=c+d*5;
            box(a,0,19,a,3,19,STRIPPED_SPRUCE_LOG);
            b(a,4,19,OCHRE_FROGLIGHT);
            disc(a,5,19,2,i==1?CHERRY_LEAVES:FLOWERING_AZALEA_LEAVES);
            for(int z=18;z<=20;z++)b(a+d,0,z,AZALEA_LEAVES);
        }
    }
    for(int i=1;i<3;i++){
        int X=gx(i)+4;box(X,0,16,X,1,16,DARK_PRISMARINE);b(X,2,16,TARGET);
    }
    for(int y=105;y<125;y++)disc(0,y,0,Math.max(3,(y-108)/2),y%6==0?CHERRY_LEAVES:DARK_OAK_LOG);
    hall();stadium();
    boutique();
    for(int side:new int[]{-1,1})for(int off:new int[]{-18,-11,11,18}){
        int x=-174+side*26,z=178+off;
        box(x,0,z,x,6,z,OAK_LOG);
        disc(x,6,z,3,OAK_LEAVES);disc(x,7,z,2,HONEYCOMB_BLOCK);
        box(x,4,z+1,x,5,z+1,HONEYCOMB_BLOCK);b(x,3,z+1,BEEHIVE);
        b(x,3,z+2,AIR);b(x+side,5,z,SHROOMLIGHT);
    }
    pyramid();commons();
    plan=null;
 }
 void pyramid(){
    int x=92,z=-122;
    for(int j=0;j<16;j++){
        int radius=15-j;
        box(x-radius,j,z-radius,x+radius,j,z+radius,j==15?GOLD_BLOCK:j%4==3?CUT_SANDSTONE:SMOOTH_SANDSTONE);
        for(int dx:new int[]{-radius,radius})for(int dz:new int[]{-radius,radius})
            b(x+dx,j,z+dz,j%4==3?OCHRE_FROGLIGHT:CHISELED_SANDSTONE);
    }
    box(x-2,0,z+8,x+2,4,z+15,AIR);
    box(x-2,4,z+8,x+2,4,z+10,SHROOMLIGHT);
    for(int v=8;v<=25;v++)for(int u=-2;u<=2;u++)b(x+u,-1,z+v,Math.abs(u)==2?RED_SANDSTONE:CUT_SANDSTONE);
    b(x,0,z+13,LECTERN);
    for(int d:new int[]{-1,1}){
        int a=x+d*5;
        box(a,0,z+16,a,5,z+16,CHISELED_SANDSTONE);b(a,6,z+16,OCHRE_FROGLIGHT);
        disc(a,7,z+16,1,CUT_SANDSTONE);
        disc(x+20*d,-1,z+5,4,CUT_SANDSTONE);disc(x+20*d,-1,z+5,3,WATER);
        box(x+20*d,-2,z+2,x+20*d,-2,z+8,PRISMARINE);
        int palm=x+18*d;
        box(palm,0,z+9,palm,5,z+9,JUNGLE_LOG);
        for(int i=-4;i<=4;i++){
            b(palm+i,7-Math.abs(i)/2,z+9,JUNGLE_LEAVES);
            b(palm,7-Math.abs(i)/2,z+9+i,JUNGLE_LEAVES);
        }
        b(palm,6,z+9,SHROOMLIGHT);
    }
    // Sun seals on the north ridge and both oasis banks.
    for(int[] p:Wilds.seals){
        int a=p[0],c=p[1];disc(a,-1,c,2,RED_SANDSTONE);
        b(a,0,c,CHISELED_SANDSTONE);b(a,1,c,LODESTONE);
        for(int side:new int[]{-1,1})b(a+side,0,c,LANTERN);
    }
    maze();
 }
 /** The Prism Vault under the pyramid. Drawn into new terrain and rebuilt live at every start. */
 void maze(){
    int x=92,z=-122;
    // Carve a perfect maze on a 9 by 9 grid with two-block passages.
    boolean[][] open=new boolean[19][19];
    var stack=new ArrayDeque<int[]>();stack.push(new int[]{1,1});open[1][1]=true;
    Random rng=new Random(351);
    while(!stack.isEmpty()){
        int[] cur=stack.peek();int a=cur[0],c=cur[1];
        int start=rng.nextInt(4);boolean moved=false;
        for(int j=0;j<4;j++){
            int u=Wilds.rx((j+start)%4,1,0),v=Wilds.rz((j+start)%4,1,0);
            int i=a+2*u,k=c+2*v;
            if(i<1||k<1||i>17||k>17||open[i][k])continue;
            open[i][k]=open[a+u][c+v]=true;stack.push(new int[]{i,k});moved=true;break;
        }
        if(!moved)stack.pop();
    }
    // Animal-height maze: glass walls only one block tall (you see over them only when you jump),
    // invisible barriers above them, and the floor rising and falling along the path, so you hop
    // up ledges and drop down steps as you go.
    int[][] dist=new int[19][19];for(int[] row:dist)Arrays.fill(row,-1);
    var queue=new ArrayDeque<int[]>();queue.add(new int[]{1,1});dist[1][1]=0;
    while(!queue.isEmpty()){int[] c=queue.remove();
        for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){int i=c[0]+d[0],k=c[1]+d[1];
            if(i<0||k<0||i>18||k>18||!open[i][k]||dist[i][k]>=0)continue;dist[i][k]=dist[c[0]][c[1]]+1;queue.add(new int[]{i,k});}}
    int[][] level=new int[19][19];
    for(int i=0;i<19;i++)for(int j=0;j<19;j++)if(open[i][j]&&dist[i][j]>=0)level[i][j]=new int[]{0,1,2,1}[(dist[i][j]/5)%4];
    Material[] panes={CYAN_STAINED_GLASS,PURPLE_STAINED_GLASS,MAGENTA_STAINED_GLASS,ORANGE_STAINED_GLASS};
    for(int i=0;i<19;i++)for(int j=0;j<19;j++){
        int a=x-18+i*2,c=z-18+j*2;
        box(a,-13,c,a+1,-9,c+1,AIR);
        int lv=level[i][j];
        if(!open[i][j]){
            for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){int u=i+d[0],v=j+d[1];if(u>=0&&v>=0&&u<19&&v<19&&open[u][v])lv=Math.max(lv,level[u][v]);}
        }
        Material base=i==17&&j==17?GOLD_BLOCK:i==1&&j==1?DIAMOND_BLOCK:lv>0?SMOOTH_SANDSTONE:POLISHED_BLACKSTONE;
        if(lv>0)box(a,-13,c,a+1,-14+lv,c+1,CUT_SANDSTONE);
        box(a,-13+lv,c,a+1,-13+lv,c+1,open[i][j]?base:POLISHED_BLACKSTONE);
        if(!open[i][j]){
            box(a,-12+lv,c,a+1,-12+lv,c+1,panes[(i/5+j/5)%4]);
            if(-11+lv<=-9)box(a,-11+lv,c,a+1,-9,c+1,BARRIER);
        }
        box(a,-8,c,a+1,-8,c+1,(i+j)%3==0?SEA_LANTERN:CHISELED_SANDSTONE);
    }
 }
 /** The Root Sanctuary: a glowing geode under the Great Tree. A spiralling world-root of light
  *  rises from an island ringed by a luminous moat, under a ceiling of stained-glass auroras. */
 void sanctuary(){
    int R=13;
    for(int x=-R-2;x<=R+2;x++)for(int z=-R-2;z<=R+2;z++){
        double d=Math.hypot(x,z);if(d>R+2)continue;
        int n=Wilds.hash(x*7,z*13);
        if(d>R){                                                    // crystal crust
            box(x,-27,z,x,-11,z,n%5==0?BUDDING_AMETHYST:n%5==1?CALCITE:n%7==2?PEARLESCENT_FROGLIGHT:AMETHYST_BLOCK);continue;
        }
        int roof=-11-(int)Math.round(d*d/34.0);
        box(x,-27,z,x,-26,z,SEA_LANTERN);
        box(x,-24,z,x,roof-1,z,AIR);
        // ceiling: rainbow glass bands lit from behind
        Material[] aurora={MAGENTA_STAINED_GLASS,PURPLE_STAINED_GLASS,BLUE_STAINED_GLASS,CYAN_STAINED_GLASS,LIME_STAINED_GLASS,YELLOW_STAINED_GLASS,PINK_STAINED_GLASS};
        b(x,roof,z,aurora[(int)(d*.9+Math.sin(Math.atan2(z,x)*3)*1.4+7)%7]);
        b(x,roof+1,z,n%3==0?OCHRE_FROGLIGHT:n%3==1?PEARLESCENT_FROGLIGHT:VERDANT_FROGLIGHT);
        // floor: moss with a golden-angle spiral of light
        double ang=Math.atan2(z,x),spiral=Math.floorMod((int)Math.round((ang/(2*Math.PI))*8+d*.55),8);
        Material floor=d<4.6?CALCITE:d<7.4?WATER:spiral==0?SEA_LANTERN:n%4==0?MOSS_CARPET:MOSS_BLOCK;
        if(floor==WATER){b(x,-26,z,SEA_LANTERN);b(x,-25,z,WATER);if(n%5==0)b(x,-24,z,LILY_PAD);}
        else if(floor==MOSS_CARPET){b(x,-25,z,MOSS_BLOCK);b(x,-24,z,MOSS_CARPET);}
        else b(x,-25,z,floor);
        // walls: glowing berry curtains near the edge
        if(d>R-1.6&&n%2==0){int len=2+n%5;for(int k=0;k<len;k++)b(x,roof-1-k,z,AIR);}
    }
    // four moss bridges over the moat
    for(int s2=0;s2<4;s2++)for(int t=4;t<=8;t++)for(int w=-1;w<=1;w++){
        int x=s2==0?t:s2==1?-t:w,z=s2==2?t:s2==3?-t:w;
        b(x,-25,z,w==0?CHISELED_STONE_BRICKS:MOSSY_STONE_BRICKS);b(x,-24,z,AIR);
    }
    // the world-root: a twisting trunk with three spirals of light, fanning out over the ceiling
    for(int y=-24;y<=-11;y++){
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)if(x*x+z*z<=5)b(x,y,z,STRIPPED_MANGROVE_WOOD);
        for(int k=0;k<3;k++){
            double a=y*.55+k*2*Math.PI/3;
            int x=(int)Math.round(Math.cos(a)*2.3),z=(int)Math.round(Math.sin(a)*2.3);
            b(x,y,z,new Material[]{PEARLESCENT_FROGLIGHT,VERDANT_FROGLIGHT,OCHRE_FROGLIGHT}[k]);
        }
    }
    for(int k=0;k<8;k++){
        double a=k*Math.PI/4;
        for(int t=2;t<=12;t++){
            int x=(int)Math.round(Math.cos(a+t*.08)*t),z=(int)Math.round(Math.sin(a+t*.08)*t);
            int y=-11-(int)Math.round(t*t/34.0)-1;
            b(x,y,z,t%4==0?SHROOMLIGHT:MANGROVE_ROOTS);
            if(t%3==0)b(x,y-1,z,MANGROVE_ROOTS);
        }
    }
    // crystal trees around the moat
    for(int k=0;k<6;k++){
        double a=k*Math.PI/3+.5;int x=(int)Math.round(Math.cos(a)*10),z=(int)Math.round(Math.sin(a)*10);
        if(Math.abs(x)<=1||Math.abs(z)<=1)continue;
        box(x,-24,z,x,-21,z,AMETHYST_BLOCK);disc(x,-20,z,2,k%2==0?CHERRY_LEAVES:FLOWERING_AZALEA_LEAVES);
        b(x,-20,z,PEARLESCENT_FROGLIGHT);b(x,-19,z,AMETHYST_CLUSTER);
    }
    // the return stone
    b(0,-25,12,CHISELED_STONE_BRICKS);b(0,-24,12,AMETHYST_BLOCK);b(0,-23,12,AIR);
 }
 void commons(){
    // Continuous outside ladder. Each deck has a clear walk-off on either side.
    for(int y:new int[]{9,19}){
        for(int x=-17;x<=17;x++)for(int z=-17;z<=17;z++){
            double rad=Math.hypot(x,z);if(rad>=18||rad<9)continue;
            box(x,y+1,z,x,y+4,z,AIR);
            b(x,y,z,rad>16.6||rad<10?DARK_OAK_PLANKS:y==9?(rad<12||rad>15?SPRUCE_PLANKS:STRIPPED_OAK_WOOD):
                Math.floorMod(x+z,5)==0?SEA_LANTERN:new Material[]{PURPLE_CONCRETE,BLUE_CONCRETE,MAGENTA_CONCRETE,CYAN_CONCRETE}[(x*x+z*z+Math.abs(x))%4]);
            if(rad>16.65)b(x,y+1,z,SPRUCE_FENCE);
            if(rad<10)b(x,y+1,z,DARK_OAK_LOG);
        }
        for(int side=0;side<4;side++){
            for(int i=-1;i<=1;i++)b(Wilds.rx(side,i,-11),y+1,Wilds.rz(side,i,-11),CHERRY_STAIRS);
            for(int i:new int[]{-3,3}){
                int x=Wilds.rx(side,i,-11),z=Wilds.rz(side,i,-11);
                b(x,y+1,z,FLOWERING_AZALEA_LEAVES);b(x,y+2,z,LANTERN);
            }
            for(int dx:new int[]{-6,6}){
                int x=Wilds.rx(side,dx,13),z=Wilds.rz(side,dx,13);
                disc(x,9,z,1,DARK_PRISMARINE);b(x,9,z,SEA_LANTERN);
                int u=Wilds.rx(side,dx,15),v=Wilds.rz(side,dx,15);
                b(u,10,v,MOSS_BLOCK);b(u,11,v,AZALEA_LEAVES);b(u,12,v,OCHRE_FROGLIGHT);
                b(u,13,v,FLOWERING_AZALEA_LEAVES);b(u,14,v,LANTERN);
            }
        }
        for(int s:new int[]{-1,1}){
            box(s*7-1,y+1,10,s*7+1,y+1,10,BOOKSHELF);
            b(s*7,y+2,10,LANTERN);

            b(s*7,y+1,14,FLOWERING_AZALEA_LEAVES);
            b(s*7,y+2,14,LANTERN);
        }
    }
    box(-3,10,10,4,10,10,NOTE_BLOCK);
    for(int x=-3;x<=3;x++)for(int z=11;z<=15;z++)b(x,19,z,(x+z)%2==0?PURPLE_CONCRETE:SEA_LANTERN);
    box(-2,20,10,2,20,10,POLISHED_BLACKSTONE);b(0,20,10,NOTE_BLOCK);
    for(int x:new int[]{-2,2}){
        box(x,20,10,x,22,10,BLACK_CONCRETE);b(x,21,11,NOTE_BLOCK);b(x,23,10,PEARLESCENT_FROGLIGHT);
    }
    for(int x=-18;x<=18;x++)for(int z=-18;z<=18;z++)if(Math.hypot(x,z)<18&&Math.hypot(x,z)>=8)b(x,29,z,AIR);
    box(-6,26,11,-2,26,21,SPRUCE_PLANKS);box(-6,27,11,-2,29,21,AIR);
    for(int x:new int[]{-6,-2})box(x,27,11,x,27,19,SPRUCE_FENCE);
    box(-5,0,12,-3,28,13,AIR);
    box(-4,0,11,-4,27,11,STRIPPED_DARK_OAK_LOG);
    for(int y:new int[]{9,19,26})box(-5,y,12,-3,y,13,OAK_PLANKS);
    box(-4,0,12,-4,27,12,LADDER);
    box(-5,0,14,-3,3,17,AIR);box(-5,-1,12,-3,-1,17,OAK_PLANKS);
    // Mill listening room. Low west entrance, solid ceiling and full back wall.
    box(-43,0,43,-37,4,48,AIR);box(-44,5,42,-36,5,48,DARK_PRISMARINE);
    box(-44,0,48,-36,4,48,SPRUCE_PLANKS);
    box(-44,0,44,-44,0,45,AIR);box(-46,0,44,-45,2,45,AIR);
    box(-46,-1,44,-44,-1,45,SPRUCE_PLANKS);
    b(-42,0,43,JUKEBOX);b(-41,0,43,BOOKSHELF);b(-41,1,43,LANTERN);
    box(-39,0,44,-39,0,46,CHERRY_STAIRS);b(-38,0,43,FLOWERING_AZALEA_LEAVES);
    b(-38,1,43,LANTERN);box(-42,0,47,-40,0,47,CYAN_CARPET);
 }
 void build(){
    boutique();h.makeover.lobby();sanctuary();suites();maze();
    for(org.bukkit.Chunk ch:h.w.getLoadedChunks())illuminateChunk(ch);
    var ladder=(org.bukkit.block.data.Directional)LADDER.createBlockData();
    ladder.setFacing(org.bukkit.block.BlockFace.SOUTH);
    for(int y=100;y<=127;y++)h.w.getBlockAt(-4,y,12).setBlockData(ladder,false);
    for(int y:new int[]{110,120,127})for(int x=-29;x<=29;x++)for(int z=-29;z<=29;z++){
        var block=h.w.getBlockAt(x,y,z);
        if(block.getType()==SPRUCE_FENCE){
            var rail=(org.bukkit.block.data.MultipleFacing)block.getBlockData();
            for(var side:rail.getAllowedFaces())rail.setFace(side,block.getRelative(side).getType().isSolid());
            block.setBlockData(rail,false);
        }
        if(y==127&&z!=22)continue;
        if(block.getType()!=CHERRY_STAIRS)continue;
        var stair=(org.bukkit.block.data.type.Stairs)block.getBlockData();
        stair.setFacing(y==127?org.bukkit.block.BlockFace.NORTH:Math.abs(x)>Math.abs(z)?
            (x>0?org.bukkit.block.BlockFace.WEST:org.bukkit.block.BlockFace.EAST):
            (z>0?org.bukkit.block.BlockFace.NORTH:org.bukkit.block.BlockFace.SOUTH));
        block.setBlockData(stair,false);
    }
    h.sign(-4,3,12,"§e↑ Sky garden");
    h.sign(0,12,10,"§ePlay together • tap a key");h.sign(0,22,10,"§dTap the mixer");

    for(int s=0;s<4;s++)for(int j=0;j<=1;j++){
        int x=s<0?0:Wilds.rx(s,0,24),z=s<0?-7:Wilds.rz(s,0,24);
        var door=(org.bukkit.block.data.type.Door)SPRUCE_DOOR.createBlockData();
        door.setHalf(j==0?org.bukkit.block.data.Bisected.Half.BOTTOM:org.bukkit.block.data.Bisected.Half.TOP);
        door.setFacing(new org.bukkit.block.BlockFace[]{org.bukkit.block.BlockFace.NORTH,org.bukkit.block.BlockFace.EAST,org.bukkit.block.BlockFace.SOUTH,org.bukkit.block.BlockFace.WEST}[Math.max(0,s)]);
        h.w.getBlockAt(x,(s<0?100:166)+j,z).setBlockData(door,false);
    }
    h.sign(65,2,26,"§bWalk the lit piano keys");
    h.sign(40,3,24,"§6✦ ARCADE ✦\n§fFollow the lights");
    for(int i=1;i<3;i++)h.sign(gx(i)+4,3,16,"§dRight-click • fireworks");


    h.sign(0,3,19,"§6§lPETCRAFT • §dWondergrove");h.sign(-15,3,25,"§aPawball • west");h.sign(18,4,25,"§6✦ ARCADE • east ✦");

    h.sign(0,3,38,"§bMillpond • fishing\n§fUse your rod • sit on cherry benches");
 }
}


