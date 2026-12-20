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
 private static List<Wonder> list;
 static synchronized List<Wonder> all(){if(list==null)list=plan();return list;}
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
            case ISLET->islet(p,w);
            case BOUNCE->bounce(p,w);
            case SPECIAL->special(p,w);
            default->rainbow(p,w);
        }
    }
 }
 static final Material[] TOP={MOSS_BLOCK,HONEYCOMB_BLOCK,MYCELIUM,AMETHYST_BLOCK,SNOW_BLOCK,PURPLE_CONCRETE_POWDER,MOSS_BLOCK};
 static final Material[] GLOW={VERDANT_FROGLIGHT,OCHRE_FROGLIGHT,SHROOMLIGHT,PEARLESCENT_FROGLIGHT,SEA_LANTERN,PEARLESCENT_FROGLIGHT,SEA_LANTERN};
 static final BlockData CHEST_S=Bukkit.createBlockData("minecraft:chest[facing=south]"),LANTERN_H=Bukkit.createBlockData("minecraft:lantern[hanging=true]");
 /** The new deck is close to the surrounding terrain, not 15 blocks above it. */
 static int isletTop(Wonder v){return Wilds.height(v.x+6,v.z)+3;}
 static Location target(World w,Wonder v){return new Location(w,v.x+6.5,chestY(v),v.z+.5);}
 static int chestY(Wonder v){return isletTop(v)+1;}

 // ------------------------------------------------------------------ low floating gardens
 // Share this exact column blueprint between world generation and existing-world migration.
 static Map<Integer,Material> isletColumn(Wonder w,int x,int z,boolean legacy){
    Map<Integer,Material> m=new LinkedHashMap<>();
    int cx=w.x+6,cz=w.z,top=legacy?w.y+14:isletTop(w),u=x-cx,v=z-cz;
    if(legacy&&x>=w.x-8&&x<=w.x+5&&(z==w.z||z==w.z+1))
        m.put(w.y+x-w.x+9,z==w.z?MOSS_BLOCK:ROOTED_DIRT);
    for(int d=0;d<(legacy?7:3);d++){
        double r=legacy?4.2-d*.65:4.2-d*1.15;
        if(u*u+v*v>r*r+.4)continue;
        if(!legacy&&top-d<=Wilds.height(x,z))continue;
        int q=Wilds.hash(x,z+d);
        m.put(top-d,d==0?TOP[w.biome]:d==1?DIRT:q%5==0?GLOW[w.biome]:q%2==0?MOSSY_COBBLESTONE:TUFF);
    }
    if(u*u+v*v<=18&&(!legacy&&top>Wilds.height(x,z))){
        m.put(top+1,AIR);m.put(top+2,AIR);
    }
    if(u==0&&v==0){
        if(legacy||top-3>Wilds.height(x,z))m.put(legacy?top-7:top-3,GLOW[w.biome]);
        m.put(top+1,CHEST);
    }
    if((legacy||top>Wilds.height(x,z))&&Math.abs(u)==2&&Math.abs(v)==2)m.put(top+1,w.biome==4?SNOW:w.biome==2?RED_MUSHROOM:FLOWERING_AZALEA);
    if((legacy||top>Wilds.height(x,z))&&Math.abs(u)==3&&v==0)m.put(top+1,LANTERN);
    return m;
 }
 static void islet(Wilds.Paint p,Wonder w){
    for(int x=w.x+1;x<=w.x+11;x++)for(int z=w.z-5;z<=w.z+5;z++)
        for(var e:isletColumn(w,x,z,false).entrySet()){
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
        default -> { // a giant lotus
            for(int k=0;k<8;k++){double a=k*Math.PI/4;
                for(int t=2;t<=5;t++){int u=x+(int)Math.round(Math.cos(a)*t),v=z+(int)Math.round(Math.sin(a)*t);int gy=Wilds.height(u,v);p.set(u,gy+1+(t>3?1:0),v,t==5?PINK_CONCRETE:PINK_TERRACOTTA);if(t>3)p.set(u,gy+1,v,PINK_TERRACOTTA);}}
            for(int u=-1;u<=1;u++)for(int v=-1;v<=1;v++){int gy=Wilds.height(x+u,z+v);p.set(x+u,gy,z+v,YELLOW_CONCRETE);}
        }
    }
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
    var tags=ch.getPersistentDataContainer();var key=new NamespacedKey(h,"low_islets_v2");
    if(tags.has(key,org.bukkit.persistence.PersistentDataType.BYTE))return;
    int x0=ch.getX()*16,z0=ch.getZ()*16;
    for(Wonder w:all())if(w.kind==ISLET&&Math.abs(w.x-x0-8)<=22&&Math.abs(w.z-z0-8)<=14){
        for(int u=0;u<16;u++)for(int v=0;v<16;v++){
            int x=x0+u,z=z0+v;if(x<w.x-8||x>w.x+11||Math.abs(z-w.z)>5)continue;
            var old=isletColumn(w,x,z,true);var next=isletColumn(w,x,z,false);
            for(var e:old.entrySet()){
                int y=e.getKey();if(next.containsKey(y)||y<=Wilds.height(x,z))continue;
                Block b=ch.getBlock(u,y,v);if(b.getType()==e.getValue())b.setType(AIR,false);
            }
            // Remove hanging vines left by the previous high island only in its old underside.
            if(Math.abs(x-w.x-6)<=4&&Math.abs(z-w.z)<=4)for(int y=w.y+5;y<=w.y+12;y++){
                if(next.containsKey(y)||y<=Wilds.height(x,z))continue;
                Block b=ch.getBlock(u,y,v);if(b.getType()==CAVE_VINES||b.getType()==CAVE_VINES_PLANT)b.setType(AIR,false);
            }
            for(var e:next.entrySet()){
                int y=e.getKey();Material want=e.getValue();if(y<=Wilds.height(x,z))continue;
                Block b=ch.getBlock(u,y,v);if(b.getType()==want)continue;
                // Generated island contains no player plots. Clear foliage and old generated geometry,
                // but preserve a non-natural structure if another island decoration overlaps.
                Material existing=b.getType();
                if(!existing.isAir()&&!b.isPassable()&&!existing.name().endsWith("_LEAVES")&&!existing.name().endsWith("_LOG")
                    &&!existing.name().endsWith("_WOOD")&&old.get(y)!=existing)continue;
                if(want==CHEST)b.setBlockData(CHEST_S,false);else b.setType(want,false);
            }
        }
    }
    tags.set(key,org.bukkit.persistence.PersistentDataType.BYTE,(byte)1);
 }
 void polishChunk(Chunk ch){
    if(Math.abs(ch.getX())>20||Math.abs(ch.getZ())>20)return;
    polishIslets(ch);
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
 boolean click(Player p,Block b){
    if(b.getType()!=CHEST)return false;
    for(Wonder w:all())if(w.kind==ISLET&&b.getX()==w.x+6&&b.getZ()==w.z&&b.getY()==chestY(w)){
        String key="islet."+w.id;int today=h.adventure.day();
        if(h.stat(p,key)==today){p.sendTitle("§bSky islet","§fAlready opened today • it refills at midnight UTC",4,50,10);return true;}
        boolean first=h.stat(p,key)==0;h.put(p,key,today);if(first)h.put(p,"isletsFound",h.stat(p,"isletsFound")+1);
        int prize=first?20:8;h.earn(p,prize);h.saveConfig();
        long total=all().stream().filter(o->o.kind==ISLET).count();
        p.playSound(b.getLocation(),Sound.BLOCK_CHEST_OPEN,1,1.1f);
        p.sendTitle("§bSky islet",(first?"§eNew islet! ":"§f")+"+"+prize+" Acorns • "+h.stat(p,"isletsFound")+"/"+total+" islets",5,60,10);
        h.life.react(p,"§b☁ Up here!");
        return true;
    }
    return false;
 }
}


