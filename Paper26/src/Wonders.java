package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;

/** Wonders scattered through every biome: low floating sky islets reached with animal powers, flower
 *  gardens, giant mushrooms, hovering crystals, moon rings, lotus pads, hollow logs,
 *  beehive towers, ice arches and rainbow arches. Generated once from a fixed seed. */
final class Wonders {
 static final int ISLET=0,BOUNCE=1,SPECIAL=2,RAINBOW=3;
 record Wonder(int id,int x,int y,int z,int kind,int biome,int seed){}
 private static List<Wonder> list,legacy;
 /** Current wonders: identical ids to the original plan, minus islets that would crowd a grove landmark. */
 static synchronized List<Wonder> all(){if(list==null)list=planned().stream().filter(w->w.kind!=ISLET).toList();return list;}
 /** The original plan, kept for removing geometry from already-generated chunks. */
 static synchronized List<Wonder> planned(){if(legacy==null)legacy=plan();return legacy;}
 static boolean clearSky(int x,int z){
    int a0=Wilds.cell(x),b0=Wilds.cell(z);
    for(int a=a0-1;a<=a0+1;a++)for(int b=b0-1;b<=b0+1;b++)
        if(Wilds.exists(a,b)&&Wilds.dist(x,z,Wilds.pointX(a,b),Wilds.pointZ(a,b))<26)return false;
    return true;
 }
 static List<Wonder> plan(){
    List<Wonder> out=new ArrayList<>();Random rnd=new Random(0xB0B0CAFEL);
    for(int a=-9;a<=9;a++)for(int b=-9;b<=9;b++){
        int x=a*32+rnd.nextInt(17)-8,z=b*32+rnd.nextInt(17)-8,seed=rnd.nextInt(1<<30);double roll=rnd.nextDouble();
        if(roll>.62)continue;
        if(Wilds.shore(x,z)<30||Wilds.hub(x,z)<6||Wilds.dunes(x,z)<52||Wilds.vent(x,z)<48||Wilds.roadGap(x,z)<9)continue;
        boolean near=false;for(int[] s:Wilds.sites)if(Wilds.dist(x,z,s[0],s[1])<38)near=true;
        if(near)continue;
        int y=Wilds.height(x,z);if(y<=Wilds.SEA+1)continue;
        int kind=roll<.18?ISLET:roll<.34?BOUNCE:SPECIAL;
        out.add(new Wonder(out.size(),x,y,z,kind,Wilds.area(x,z),seed));
    }
    return out;
 }
 static void build(Wilds.Paint p,int x0,int z0){
    for(Wonder w:all()){
        if(Math.abs(w.x-x0-8)>30||Math.abs(w.z-z0-8)>30)continue;
        switch(w.kind){
            case ISLET->{}           // sky islets were removed; their chests moved into the trees
            case BOUNCE->{}          // bounce gardens were removed
            case SPECIAL->special(p,w);
            default->rainbow(p,w);
        }
    }
 }
 static final Material[] TOP={MOSS_BLOCK,HONEYCOMB_BLOCK,MYCELIUM,AMETHYST_BLOCK,SNOW_BLOCK,PURPLE_CONCRETE_POWDER,MOSS_BLOCK};
 static final Material[] GLOW={VERDANT_FROGLIGHT,OCHRE_FROGLIGHT,SHROOMLIGHT,PEARLESCENT_FROGLIGHT,SEA_LANTERN,PEARLESCENT_FROGLIGHT,SEA_LANTERN};
 static final BlockData CHEST_S=Bukkit.createBlockData("minecraft:chest[facing=south]"),LANTERN_H=Bukkit.createBlockData("minecraft:lantern[hanging=true]");
 /** Sky islets float high again: eleven blocks above the tallest ground under the deck,
  *  reached by a zig-zag of floating stepping pads that each need a jump boost or double jump. */
 static final Map<Integer,Integer> TOPS=new java.util.concurrent.ConcurrentHashMap<>();
 static int isletTop(Wonder v){
    return TOPS.computeIfAbsent(v.id,k->{
        int m=0;
        for(int u=-6;u<=6;u++)for(int w=-6;w<=6;w++)m=Math.max(m,Wilds.height(v.x+6+u,v.z+w));
        return m+11;
    });
 }
 /** The earlier low deck, only used to remove it from existing chunks. */
 static int lowTop(Wonder v){return Wilds.height(v.x+6,v.z)+3;}
 static Location target(World w,Wonder v){return new Location(w,v.x+6.5,chestY(v),v.z+.5);}
 static int chestY(Wonder v){return isletTop(v)+1;}
 /** Floating stepping pads spiral up around the islet from just above the ground to just under the deck,
  *  two blocks higher each time (a double jump or jump boost), lifted over any hill they pass. {x,y,z} */
 static final Map<Integer,List<int[]>> PADS=new java.util.concurrent.ConcurrentHashMap<>();
 static List<int[]> pads(Wonder w){
    return PADS.computeIfAbsent(w.id,k->{
        List<int[]> out=new ArrayList<>();int cx=w.x+6,cz=w.z,top=isletTop(w);
        double a0=Math.PI+(w.seed%7)*.2,dir=w.seed%2==0?1:-1;
        int y=Integer.MIN_VALUE;
        for(int n=0;n<40;n++){
            double a=a0+dir*n*.42;
            int x=cx+(int)Math.round(Math.cos(a)*7.5),z=cz+(int)Math.round(Math.sin(a)*7.5);
            int g=0;for(int[] d:new int[][]{{0,0},{1,0},{-1,0},{0,1},{0,-1}})g=Math.max(g,Wilds.height(x+d[0],z+d[1]));
            y=y==Integer.MIN_VALUE?g+2:Math.max(y+2,g+2);
            if(y>top-2)y=top-2;
            out.add(new int[]{x,y,z});
            if(y>=top-2)break;
        }
        return out;
    });
 }

 /** Column blueprint shared by world generation and migration. mode 0 = original high island with
  *  a moss staircase, 1 = the short-lived low deck, 2 = the current high island with stepping pads. */
 static Map<Integer,Material> isletColumn(Wonder w,int x,int z,int mode){
    Map<Integer,Material> m=new LinkedHashMap<>();
    boolean legacy=mode==0,low=mode==1;
    int cx=w.x+6,cz=w.z,top=legacy?w.y+14:low?lowTop(w):isletTop(w),u=x-cx,v=z-cz;
    if(legacy&&x>=w.x-8&&x<=w.x+5&&(z==w.z||z==w.z+1))
        m.put(w.y+x-w.x+9,z==w.z?MOSS_BLOCK:ROOTED_DIRT);
    int depth=low?3:legacy?7:6;
    for(int d=0;d<depth;d++){
        double r=low?4.2-d*1.15:4.2-d*.65;
        if(u*u+v*v>r*r+.4)continue;
        if(low&&top-d<=Wilds.height(x,z))continue;
        int q=Wilds.hash(x,z+d);
        m.put(top-d,d==0?TOP[w.biome]:d==1?DIRT:q%5==0?GLOW[w.biome]:q%2==0?MOSSY_COBBLESTONE:TUFF);
    }
    boolean above=legacy||top>Wilds.height(x,z);
    if(u*u+v*v<=18&&!legacy&&above){m.put(top+1,AIR);m.put(top+2,AIR);}
    if(u==0&&v==0){
        if(legacy)m.put(top-7,GLOW[w.biome]);
        else if(low){if(top-3>Wilds.height(x,z))m.put(top-3,GLOW[w.biome]);}
        else m.put(top-6,GLOW[w.biome]);
        m.put(top+1,CHEST);
    }
    if(above&&Math.abs(u)==2&&Math.abs(v)==2)m.put(top+1,w.biome==4?SNOW:w.biome==2?RED_MUSHROOM:FLOWERING_AZALEA);
    if(above&&Math.abs(u)==3&&v==0)m.put(top+1,LANTERN);
    if(mode==2){
        // Soft glowing roots dangle under the rim so the island reads from the ground.
        if(u*u+v*v<=12&&u*u+v*v>=6&&Wilds.hash(x*3,z*5)%3==0){
            int bottom=top;for(int d=0;d<6;d++){double r=4.2-d*.65;if(u*u+v*v<=r*r+.4)bottom=top-d;}
            int len=2+Wilds.hash(x,z*7)%3;for(int k=1;k<=len;k++)m.put(bottom-k,k==len?CAVE_VINES:CAVE_VINES_PLANT);
        }
        for(int[] pd:pads(w)){
            int du=x-pd[0],dv=z-pd[2],py=pd[1];if(Math.abs(du)+Math.abs(dv)>1)continue;
            if(py<=Wilds.height(x,z))continue;
            m.putIfAbsent(py,TOP[w.biome]);
            if(du==0&&dv==0&&py-1>Wilds.height(x,z))m.putIfAbsent(py-1,GLOW[w.biome]);
        }
    }
    return m;
 }
 static void islet(Wilds.Paint p,Wonder w){
    for(int x=w.x-3;x<=w.x+15;x++)for(int z=w.z-9;z<=w.z+9;z++)
        for(var e:isletColumn(w,x,z,2).entrySet()){
            if(e.getValue()==CHEST)p.put(x,e.getKey(),z,CHEST_S);
            else p.set(x,e.getKey(),z,e.getValue());
        }
 }
 // ------------------------------------------------------------------ bounce garden
 static void bounce(Wilds.Paint p,Wonder w){
    for(int u=-5;u<=5;u++)for(int v=-5;v<=5;v++){
        double d=Math.hypot(u,v);if(d>5.3)continue;
        int x=w.x+u,z=w.z+v,y=Wilds.height(x,z);if(Math.abs(y-w.y)>2)continue;
        for(int k=1;k<=4;k++)p.set(x,y+k,z,AIR);
        p.set(x,y,z,d<3.6?MOSS_BLOCK:TOP[w.biome]);
        if(d<4.4&&Wilds.hash(x,z)%3==0)p.set(x,y+1,z,new Material[]{PINK_TULIP,ALLIUM,DANDELION,CORNFLOWER}[Wilds.hash(z,x)%4]);
    }
    for(int k=0;k<4;k++){double a=k*Math.PI/2+.7;int x=w.x+(int)Math.round(Math.cos(a)*5.6),z=w.z+(int)Math.round(Math.sin(a)*5.6),y=Wilds.height(x,z);
        p.set(x,y+1,z,OAK_FENCE);p.set(x,y+2,z,OAK_FENCE);p.set(x,y+3,z,LANTERN);}
 }
 // ------------------------------------------------------------------ biome specials
 /** Fill from just under y down to the ground, so a build on a slope never floats. */
 static void ground(Wilds.Paint p,int x,int z,int y,Material m){for(int yy=y-1;yy>Wilds.height(x,z);yy--)p.set(x,yy,z,m);}
 static void special(Wilds.Paint p,Wonder w){
    int x=w.x,y=w.y,z=w.z;
    switch(w.biome){
        case 0 -> {  // a hollow fallen giant: walk through a glowing log tunnel
            for(int t=-6;t<=6;t++)for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++){
                double d=Math.hypot(u,v);if(d>2.4)continue;
                int bx=x+t,by=y+2+v,bz=z+u;
                p.set(bx,by,bz,d>1.4?(Wilds.hash(bx,by+bz)%7==0?MOSS_BLOCK:OAK_WOOD):Math.abs(t)%4==1&&v==-1&&u==0?SHROOMLIGHT:AIR);
            }
            for(int t=-6;t<=6;t++)for(int u=-1;u<=1;u++)ground(p,x+t,z+u,y+1,ROOTED_DIRT);
            for(int t=-6;t<=6;t+=3){p.set(x+t,y+1,z+1,BROWN_MUSHROOM);p.set(x+t,y+5,z,MOSS_CARPET);}
        }
        case 1 -> {  // a beehive tower dripping honey
            for(int k=1;k<=9;k++)for(int u=-1;u<=1;u++)for(int v=-1;v<=1;v++)p.set(x+u,y+k,z+v,k%3==0?HONEYCOMB_BLOCK:(u==0&&v==0?BEE_NEST:k%3==1?HONEY_BLOCK:BEEHIVE));
            p.set(x,y+10,z,OCHRE_FROGLIGHT);
            for(int u=-1;u<=1;u++)for(int v=-1;v<=1;v++)ground(p,x+u,z+v,y+1,HONEYCOMB_BLOCK);
            for(int u=-3;u<=3;u++)for(int v=-3;v<=3;v++)if(u*u+v*v<=9&&u*u+v*v>2){int gy=Wilds.height(x+u,z+v);p.set(x+u,gy,z+v,HONEYCOMB_BLOCK);}
        }
        case 2 -> {  // a giant mushroom with a solid cap
            int hgt=8+w.seed%4;
            for(int k=1;k<=hgt;k++)p.set(x,y+k,z,MUSHROOM_STEM);ground(p,x,z,y+1,MUSHROOM_STEM);
            for(int u=-4;u<=4;u++)for(int v=-4;v<=4;v++){double d=Math.hypot(u,v);if(d>4.3)continue;
                p.set(x+u,y+hgt+1,z+v,RED_MUSHROOM_BLOCK);if(d>3.4)p.set(x+u,y+hgt,z+v,RED_MUSHROOM_BLOCK);}
            p.set(x,y+hgt,z+1,SHROOMLIGHT);p.set(x+1,y+hgt,z,SHROOMLIGHT);
        }
        case 3 -> {  // a crystal hovering over a ring of buds
            for(int k=-5;k<=5;k++){int r=3-Math.abs(k)*3/5;for(int u=-r;u<=r;u++)for(int v=-r;v<=r;v++)if(Math.abs(u)+Math.abs(v)<=r)p.set(x+u,y+9+k,z+v,u==0&&v==0&&Math.abs(k)<2?PEARLESCENT_FROGLIGHT:(k+u)%3==0?PURPLE_STAINED_GLASS:AMETHYST_BLOCK);}
            for(int k=0;k<12;k++){double a=k*Math.PI/6;int u=x+(int)Math.round(Math.cos(a)*4),v=z+(int)Math.round(Math.sin(a)*4);p.set(u,Wilds.height(u,v)+1,v,k%2==0?AMETHYST_CLUSTER:LARGE_AMETHYST_BUD);}
        }
        case 4 -> {  // a glittering ice arch
            for(int k=0;k<=24;k++){double a=Math.PI*k/24;int u=x+(int)Math.round(Math.cos(a)*7),hy=y+(int)Math.round(Math.sin(a)*7);
                p.set(u,hy,z,k%6==0?SEA_LANTERN:PACKED_ICE);p.set(u,hy,z+1,BLUE_ICE);
                if(k==0||k==24){ground(p,u,z,hy,PACKED_ICE);ground(p,u,z+1,hy,BLUE_ICE);}}
        }
        case 5 -> {  // a floating moon ring
            for(int k=0;k<40;k++){double a=k*Math.PI/20;int u=x+(int)Math.round(Math.cos(a)*5),hy=y+12+(int)Math.round(Math.sin(a)*5);
                p.set(u,hy,z,k%5==0?PEARLESCENT_FROGLIGHT:PURPLE_STAINED_GLASS);}
        }
        default -> { for(int[] c:fairyCells(w))p.set(c[0],c[1],c[2],FAIRY[c[3]]); }
    }
 }
 /** A fairy ring: glowing mushrooms and flowers circling a little lantern post. {x,y,z,materialIndex} */
 static final Material[] FAIRY={RED_MUSHROOM,BROWN_MUSHROOM,BLUE_ORCHID,ALLIUM,LILY_OF_THE_VALLEY,MOSSY_COBBLESTONE_WALL,LANTERN};
 static List<int[]> fairyCells(Wonder w){
    List<int[]> out=new ArrayList<>();
    for(int k=0;k<14;k++){double a=k*Math.PI/7;int u=w.x+(int)Math.round(Math.cos(a)*4),v=w.z+(int)Math.round(Math.sin(a)*4);
        out.add(new int[]{u,Wilds.height(u,v)+1,v,k%2==0?(k%4==0?0:1):2+k%3});}
    int gy=Wilds.height(w.x,w.z);out.add(new int[]{w.x,gy+1,w.z,5});out.add(new int[]{w.x,gy+2,w.z,6});
    return out;
 }
 // ------------------------------------------------------------------ rainbow arch
 static final Material[] BANDS={RED_CONCRETE,ORANGE_CONCRETE,YELLOW_CONCRETE,LIME_CONCRETE,LIGHT_BLUE_CONCRETE,BLUE_CONCRETE,PURPLE_CONCRETE};
 static void rainbow(Wilds.Paint p,Wonder w){
    boolean alongX=w.seed%2==0;int R=13;
    for(int band=0;band<7;band++){
        double r=R-band;
        for(int k=0;k<=90;k++){double a=Math.PI*k/90;
            int s=(int)Math.round(Math.cos(a)*r),hy=w.y+(int)Math.round(Math.sin(a)*r)-1;
            int x=alongX?w.x+s:w.x,z=alongX?w.z:w.z+s;
            if(hy<=Wilds.height(x,z))continue;
            p.set(x,hy,z,BANDS[band]);
        }
    }
    for(int s=-1;s<=1;s+=2){int x=alongX?w.x+s*(R-3):w.x,z=alongX?w.z:w.z+s*(R-3);int y=Wilds.height(x,z);p.set(x,y+1,z,s<0?CLOUD():CLOUD());}
 }
 static Material CLOUD(){return WHITE_WOOL;}

 // ------------------------------------------------------------------ runtime
 final Hop h;
 Wonders(Hop h){this.h=h;}
 /** Migrate legacy bounce areas only inside the island. Existing quest structures
  * are left alone; old pad blocks are replaced by matching ground rather than air holes. */
 /** Remove precisely the old generated staircase and island, preserve chest claim IDs,
  * and install the low deck on already-generated chunks. New chunks use the same blueprint. */
 void polishIslets(Chunk ch){
    var tags=ch.getPersistentDataContainer();var key=new NamespacedKey(h,"no_islets_v4");
    if(tags.has(key,org.bukkit.persistence.PersistentDataType.BYTE))return;
    int x0=ch.getX()*16,z0=ch.getZ()*16;
    Set<Wonder> keep=new HashSet<>(all());
    for(Wonder w:planned())if(w.kind==ISLET&&w.x-8<=x0+15&&w.x+15>=x0&&w.z-9<=z0+15&&w.z+9>=z0){
        boolean kept=keep.contains(w);
        for(int u=0;u<16;u++)for(int v=0;v<16;v++){
            int x=x0+u,z=z0+v;if(x<w.x-8||x>w.x+15||Math.abs(z-w.z)>9)continue;
            var legacy=isletColumn(w,x,z,0);var low=isletColumn(w,x,z,1);
            var next=kept?isletColumn(w,x,z,2):Map.<Integer,Material>of();
            for(var old:List.of(legacy,low))for(var e:old.entrySet()){
                int y=e.getKey();if(next.containsKey(y)||y<=Wilds.height(x,z)||e.getValue()==AIR)continue;
                Block b=ch.getBlock(u,y,v);if(b.getType()==e.getValue()){if(b.getType()==CHEST)b.getState();b.setType(AIR,false);}
            }
            // Vines that hung under the original island.
            if(Math.abs(x-w.x-6)<=4&&Math.abs(z-w.z)<=4)for(int y=w.y+5;y<=w.y+12;y++){
                if(next.containsKey(y)||y<=Wilds.height(x,z))continue;
                Block b=ch.getBlock(u,y,v);if(b.getType()==CAVE_VINES||b.getType()==CAVE_VINES_PLANT)b.setType(AIR,false);
            }
            for(var e:next.entrySet()){
                int y=e.getKey();Material want=e.getValue();if(y<=Wilds.height(x,z))continue;
                Block b=ch.getBlock(u,y,v);if(b.getType()==want)continue;
                Material existing=b.getType();
                if(!existing.isAir()&&!b.isPassable()&&!existing.name().endsWith("_LEAVES")&&!existing.name().endsWith("_LOG")
                    &&!existing.name().endsWith("_WOOD")&&legacy.get(y)!=existing&&low.get(y)!=existing)continue;
                if(want==CHEST)b.setBlockData(CHEST_S,false);else b.setType(want,false);
            }
        }
    }
    tags.set(key,org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
 }
 /** The pink lotus stars are gone: clear their petals and yellow heart, then plant the fairy ring. */
 void polishLotus(Chunk ch){
    var tags=ch.getPersistentDataContainer();var key=new NamespacedKey(h,"no_lotus_v1");
    if(tags.has(key,org.bukkit.persistence.PersistentDataType.BYTE))return;
    int x0=ch.getX()*16,z0=ch.getZ()*16;
    for(Wonder w:all())if(w.kind==SPECIAL&&w.biome>=6&&Math.abs(w.x-x0-8)<=14&&Math.abs(w.z-z0-8)<=14){
        int ref=Wilds.height(w.x+7,w.z);Material soil=ch.getWorld().getBlockAt(w.x+7,ref,w.z).getType();
        if(soil.isAir()||soil==PINK_TERRACOTTA||soil==YELLOW_CONCRETE)soil=GRASS_BLOCK;
        for(int u=0;u<16;u++)for(int v=0;v<16;v++){
            int x=x0+u,z=z0+v;if(Math.abs(x-w.x)>6||Math.abs(z-w.z)>6)continue;
            int gy=Wilds.height(x,z);
            for(int y=gy-1;y<=gy+3;y++){
                Block b=ch.getBlock(u,y,v);Material m=b.getType();
                if(m==PINK_TERRACOTTA||m==PINK_CONCRETE||m==SLIME_BLOCK)b.setType(y<=gy?soil:AIR,false);
                else if(m==YELLOW_CONCRETE&&Math.abs(x-w.x)<=1&&Math.abs(z-w.z)<=1)b.setType(soil,false);
            }
        }
        for(int[] c:fairyCells(w)){
            if(c[0]>>4!=ch.getX()||c[2]>>4!=ch.getZ())continue;
            Block b=ch.getBlock(c[0]&15,c[1],c[2]&15);if(b.isEmpty()||b.isPassable())b.setType(FAIRY[c[3]],false);
        }
    }
    tags.set(key,org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
 }
 /** Bounce gardens (the purple-and-moss patches with four lanterns) are gone: restore the ground there. */
 void polishBounce(Chunk ch){
    var tags=ch.getPersistentDataContainer();var key=new NamespacedKey(h,"no_bounce_v1");
    if(tags.has(key,org.bukkit.persistence.PersistentDataType.BYTE))return;
    int x0=ch.getX()*16,z0=ch.getZ()*16;
    List<Wonder> near=all().stream().filter(w->w.kind==BOUNCE&&Math.abs(w.x-x0-8)<=16&&Math.abs(w.z-z0-8)<=16).toList();
    if(!near.isEmpty())h.restoreColumns(ch,(x,z)->near.stream().anyMatch(w->Math.hypot(w.x-x,w.z-z)<7.2),60,140);
    tags.set(key,org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
 }
 /** Tidy old trees: moss carpets left floating beside trunks on slopes are removed,
  *  and the three-block gap under each mushroom cap is filled back in with stem. */
 void polishTrees(Chunk ch){
    var tags=ch.getPersistentDataContainer();var key=new NamespacedKey(h,"tidy_trees_v1");
    if(tags.has(key,org.bukkit.persistence.PersistentDataType.BYTE))return;
    for(int u=0;u<16;u++)for(int v=0;v<16;v++)for(int y=140;y>=90;y--){
        Block b=ch.getBlock(u,y,v);Material m=b.getType();
        if(m==MOSS_CARPET){Material below=ch.getBlock(u,y-1,v).getType();if(below.isAir()||!below.isSolid())b.setType(AIR,false);}
        else if(m==MUSHROOM_STEM&&ch.getBlock(u,y-1,v).getType().isAir()){
            for(int k=2;k<=5;k++){Material d=ch.getBlock(u,y-k,v).getType();
                if(d==MUSHROOM_STEM){for(int j=1;j<k;j++)ch.getBlock(u,y-j,v).setType(MUSHROOM_STEM,false);break;}
                if(!d.isAir())break;}
        }
    }
    tags.set(key,org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
 }
 void polishChunk(Chunk ch){
    if(Math.abs(ch.getX())>20||Math.abs(ch.getZ())>20)return;
    polishIslets(ch);polishLotus(ch);polishBounce(ch);polishTreeChests(ch);h.caves.polishChests(ch);polishTrees(ch);
    var key=new NamespacedKey(h,"natural_wonders_v1");
    var tags=ch.getPersistentDataContainer();
    if(tags.has(key,org.bukkit.persistence.PersistentDataType.BYTE))return;
    int x0=ch.getX()*16,z0=ch.getZ()*16;
    List<Wonder> close=all().stream().filter(w->Math.abs(w.x-x0-8)<=17&&Math.abs(w.z-z0-8)<=15).toList();
    for(int u=0;u<16;u++)for(int v=0;v<16;v++){
        int x=x0+u,z=z0+v;if(Wilds.shore(x,z)<0)continue;
        int ground=Wilds.height(x,z);
        for(int y=Math.max(50,ground-55);y<=Math.min(160,ground+28);y++){
            Block b=ch.getBlock(u,y,v);
            if(b.getType()==SLIME_BLOCK){
                Material replacement=y<ground-2?STONE:y>ground+4?RED_MUSHROOM_BLOCK:TOP[Wilds.area(x,z)];
                if(y==ground&&b.getRelative(0,-1,0).getType()==EMERALD_BLOCK)b.getRelative(0,-1,0).setType(DIRT,false);
                b.setType(replacement,false);
            }
        }
        for(Wonder w:close){
            if(Math.abs(w.x-x)>8||Math.abs(w.z-z)>6)continue;
            if(w.kind==BOUNCE&&Math.hypot(w.x-x,w.z-z)<3.6){
                Block b=ch.getBlock(u,ground,v);if(b.getType()==HONEY_BLOCK)b.setType(MOSS_BLOCK,false);
            }
            int px=w.kind==SPECIAL&&w.biome==2?w.x+5:w.x,pz=w.z;
            if((w.kind==ISLET||w.kind==SPECIAL&&(w.biome==2||w.biome==5))&&Math.abs(x-px)<=1&&Math.abs(z-pz)<=1){
                int py=Wilds.height(px,pz);Block b=ch.getBlock(u,py,v);
                if(b.getType()==SEA_LANTERN||b.getType()==POLISHED_DIORITE)b.setType(TOP[w.biome],false);
            }

        }
    }
    tags.set(key,org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
 }
 // ------------------------------------------------------------------ tree chests
 /** Treasure chests hidden on little branch shelves high on tree trunks around the island, a jump boost
  *  or double jump up. {id, x, y (chest), z, side dx, side dz} */
 private static List<int[]> trees;
 static synchronized List<int[]> treeChests(){
    if(trees!=null)return trees;
    List<int[]> out=new ArrayList<>();
    for(int a=-31;a<=31;a++)for(int b=-31;b<=31;b++){
        int n=Wilds.hash(a,b),x=a*10+2+n%6,z=b*10+2+(n/9)%6;
        if(!Wilds.anchor(x,z,n))continue;
        int y=Wilds.height(x,z),k=Wilds.area(x,z);
        if(Wilds.arch(x,z,n,y)||n%19==3&&k!=3&&Wilds.height(x+3,z)==y)continue;
        if(k==2||k==3||k==4&&n%4==0||k==1&&n%3==0)continue;
        if(Wilds.hash(n,a*7+b)%9!=0)continue;
        if(x>=-6&&x<=34&&z>=-76&&z<=-26||x>=40&&x<=110&&z>=-70&&z<=-14)continue; // fair lawns are cleared
        boolean near=false;for(int[] o:out)if(Math.hypot(o[1]-x,o[3]-z)<40)near=true;
        if(near)continue;
        int side=Wilds.hash(x,z*3)%4,dx=Wilds.rx(side,1,0),dz=Wilds.rz(side,1,0);
        out.add(new int[]{out.size(),x+dx,y+6,z+dz,dx,dz});
    }
    trees=out;return out;
 }
 void polishTreeChests(Chunk ch){
    var tags=ch.getPersistentDataContainer();var key=new NamespacedKey(h,"tree_chests_v1");
    if(tags.has(key,org.bukkit.persistence.PersistentDataType.BYTE))return;
    for(int[] t:treeChests()){
        if(t[1]>>4!=ch.getX()||t[3]>>4!=ch.getZ())continue;
        Block trunk=ch.getWorld().getBlockAt(t[1]-t[4],t[2],t[3]-t[5]);
        String m=trunk.getType().name();
        if(!(m.endsWith("_LOG")||m.endsWith("_WOOD")||m.endsWith("_STEM")||m.contains("HYPHAE")))continue;
        Block shelf=ch.getWorld().getBlockAt(t[1],t[2]-1,t[3]),chest=shelf.getRelative(0,1,0);
        shelf.setType(STRIPPED_SPRUCE_WOOD,false);
        var data=(org.bukkit.block.data.type.Chest)Bukkit.createBlockData(CHEST);
        data.setFacing(t[4]>0?org.bukkit.block.BlockFace.EAST:t[4]<0?org.bukkit.block.BlockFace.WEST:t[5]>0?org.bukkit.block.BlockFace.SOUTH:org.bukkit.block.BlockFace.NORTH);
        chest.setBlockData(data,false);
        Block lamp=shelf.getRelative(0,-1,0);if(lamp.isEmpty()){lamp.setBlockData(Bukkit.createBlockData("minecraft:lantern[hanging=true,waterlogged=false]"),false);}
        Block above=chest.getRelative(0,1,0);if(above.getType().name().endsWith("_LEAVES"))above.setType(AIR,false);
    }
    tags.set(key,org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
 }
 boolean click(Player p,Block b){
    if(b.getType()!=CHEST)return false;
    for(int[] t:treeChests())if(b.getX()==t[1]&&b.getY()==t[2]&&b.getZ()==t[3]){
        String key="treeChest."+t[0];int today=h.adventure.day();
        if(h.stat(p,key)==today){p.sendTitle("§aTreetop chest","§fAlready opened today • it refills at midnight UTC",4,50,10);return true;}
        boolean first=h.stat(p,key)==0;h.put(p,key,today);if(first)h.put(p,"vaultsFound",h.stat(p,"vaultsFound")+1);
        int prize=first?25:10;h.earn(p,prize);h.saveConfig();
        p.playSound(b.getLocation(),Sound.BLOCK_CHEST_OPEN,1,1.1f);p.playSound(b.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.6f,1.6f);
        p.spawnParticle(Particle.WAX_OFF,b.getLocation().add(.5,1,.5),40,.4,.4,.4,.4);
        p.sendTitle("§aTreetop chest",(first?"§eNew find! ":"§f")+"+"+prize+" Acorns • "+h.stat(p,"vaultsFound")+"/"+h.caves.chestTotal()+" chests",5,60,10);
        h.life.react(p,"§a★ Up in the tree!");
        return true;
    }
    return false;
 }
}


