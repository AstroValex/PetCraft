package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import static org.bukkit.Material.*;

/** The Undercroft: lost vaults carved into the island's rock, joined by torch-lit passages and
 *  tight crawlways, each vault themed by the biome above and guarding a treasure chest.
 *  Everything here is deterministic per column so chunk seams always line up. */
final class Caves {
 static final int FLOOR=71,CELL=56,REACH=5;
 static BlockData data(String s){return Bukkit.createBlockData(s);}
 static final BlockData LANTERN_HANG=data("minecraft:lantern[hanging=true]"),SOUL_HANG=data("minecraft:soul_lantern[hanging=true]"),
    DRIP=data("minecraft:pointed_dripstone[vertical_direction=down,thickness=tip]"),DRIP_BASE=data("minecraft:pointed_dripstone[vertical_direction=down,thickness=frustum]"),
    CHEST_S=data("minecraft:chest[facing=south]"),CANDLE_LIT=data("minecraft:candle[candles=3,lit=true]");
 static final BlockData[] LADDER={data("minecraft:ladder[facing=north]"),data("minecraft:ladder[facing=south]"),data("minecraft:ladder[facing=west]"),data("minecraft:ladder[facing=east]")};
 static final String[] THEMES={"Overgrown Vault","Amber Hive Hall","Glowcap Grotto","Geode Chamber","Frozen Crypt","Moonstone Sanctum","Sunken Shrine"};
 static final Material[] WALL={MOSSY_COBBLESTONE,SANDSTONE,TUFF,SMOOTH_BASALT,PACKED_ICE,PURPUR_BLOCK,PRISMARINE};
 static final Material[] SHELL={MOSS_BLOCK,HONEYCOMB_BLOCK,MYCELIUM,CALCITE,BLUE_ICE,CRYING_OBSIDIAN,DARK_PRISMARINE};
 static final Material[] GROUND={MOSS_BLOCK,SMOOTH_SANDSTONE,MYCELIUM,CALCITE,SNOW_BLOCK,END_STONE_BRICKS,PRISMARINE_BRICKS};
 static final Material[] GLOW={VERDANT_FROGLIGHT,SHROOMLIGHT,SHROOMLIGHT,AMETHYST_BLOCK,SEA_LANTERN,PEARLESCENT_FROGLIGHT,SEA_LANTERN};

 record Vault(int a,int b,int x,int z,int rx,int rz,int high,int seed,boolean door){}
 static Vault vault(int a,int b){
    if(Math.abs(a)>REACH||Math.abs(b)>REACH)return null;
    int s=Wilds.hash(a*31+7,b*17-3),x=a*CELL+s%15-7,z=b*CELL+(s/15)%15-7;
    if(Wilds.shore(x,z)<48||Wilds.hub(x,z)<16||Wilds.dunes(x,z)<64||Wilds.vent(x,z)<52)return null;
    for(int[] site:Wilds.sites)if(Wilds.dist(x,z,site[0],site[1])<20)return null;
    boolean door=s%5<3&&!Wilds.road(x,z-4)&&Wilds.height(x,z-4)>Wilds.SEA+1;
    return new Vault(a,b,x,z,6+s%4,6+(s/4)%4,6+(s/16)%6,s,door);
 }
 static int theme(Vault v){return Wilds.area(v.x,v.z);}
 static List<Vault> all(){
    List<Vault> out=new ArrayList<>();
    for(int a=-REACH;a<=REACH;a++)for(int b=-REACH;b<=REACH;b++){var v=vault(a,b);if(v!=null)out.add(v);}
    return out;
 }
 /** Highest block a carve may reach in this column: a solid lid of rock always stays above. */
 static int lid(int x,int z){return Wilds.height(x,z)-5;}
 static boolean rock(int x,int z,int y){return y>Wilds.keel(x,z,Wilds.shore(x,z),Wilds.height(x,z))+3&&y<=lid(x,z);}

 static void carve(Wilds.Paint p,int x0,int z0){
    for(int a=Math.floorDiv(x0-20,CELL);a<=Math.floorDiv(x0+36,CELL);a++)
    for(int b=Math.floorDiv(z0-20,CELL);b<=Math.floorDiv(z0+36,CELL);b++){
        Vault v=vault(a,b);if(v!=null&&Math.abs(v.x-x0-8)<=v.rx+10&&Math.abs(v.z-z0-8)<=v.rz+10)room(p,v);
    }
    for(int a=Math.floorDiv(x0-60,CELL);a<=Math.floorDiv(x0+76,CELL);a++)
    for(int b=Math.floorDiv(z0-60,CELL);b<=Math.floorDiv(z0+76,CELL);b++){
        Vault v=vault(a,b);if(v==null)continue;
        Vault e=vault(a+1,b),s=vault(a,b+1);
        if(e!=null)tunnel(p,v,e,x0,z0);
        if(s!=null)tunnel(p,v,s,x0,z0);
    }
 }
 static boolean inside(Wilds.Paint p,int x,int z){return x>=p.ox&&x<p.ox+16&&z>=p.oz&&z<p.oz+16;}

 // ------------------------------------------------------------------ passages
 static void tunnel(Wilds.Paint p,Vault from,Vault to,int x0,int z0){
    int s=Wilds.hash(from.a*13+to.a,from.b*29+to.b);
    double dx=to.x-from.x,dz=to.z-from.z,len=Math.hypot(dx,dz);
    double px=-dz/len,pz=dx/len,amp=(3+s%7)*(s%2==0?1:-1);
    // bounding box test so far-away chunks skip the walk entirely
    if(Math.max(from.x,to.x)+12<x0||Math.min(from.x,to.x)-12>x0+15||Math.max(from.z,to.z)+12<z0||Math.min(from.z,to.z)-12>z0+15)return;
    boolean crawl=s%3==2;
    int steps=(int)(len*3),lastX=Integer.MIN_VALUE,lastZ=0,count=0;
    for(int i=0;i<=steps;i++){
        double t=i/(double)steps,w=amp*Math.sin(Math.PI*t)+1.2*Math.sin(t*19+s);
        int x=(int)Math.floor(from.x+dx*t+px*w),z=(int)Math.floor(from.z+dz*t+pz*w);
        if(x==lastX&&z==lastZ)continue;
        if(within(from,x,z)||within(to,x,z)){lastX=x;lastZ=z;continue;}
        if(crawl){
            crawlCell(p,x,z,s,count);
            if(lastX!=Integer.MIN_VALUE&&x!=lastX&&z!=lastZ)crawlCell(p,x,lastZ,s,count);
        }else passage(p,x,z,s,count,Math.abs(dx)>Math.abs(dz));
        lastX=x;lastZ=z;count++;
    }
 }
 static boolean within(Vault v,int x,int z){
    double u=(x-v.x)/(double)v.rx,w=(z-v.z)/(double)v.rz;return u*u+w*w<.9;
 }
 static void passage(Wilds.Paint p,int x,int z,int s,int count,boolean alongX){
    for(int u=-1;u<=1;u++)for(int v=-1;v<=1;v++){
        int cx=x+u,cz=z+v;if(!inside(p,cx,cz))continue;
        int top=FLOOR+3+((u==0&&v==0)?1:0);
        for(int y=FLOOR+1;y<=top;y++)if(rock(cx,cz,y))p.set(cx,y,cz,AIR);
        int n=Wilds.hash(cx,cz);
        if(rock(cx,cz,FLOOR+1))p.set(cx,FLOOR,cz,n%4==0?GRAVEL:n%4==1?COARSE_DIRT:n%7==2?MOSSY_COBBLESTONE:ROOTED_DIRT);
        if(u==0&&v==0&&count%10==4&&rock(cx,cz,top+1)){
            p.set(cx,top+1,cz,STRIPPED_SPRUCE_LOG);p.put(cx,top,cz,count%20==4?LANTERN_HANG:SOUL_HANG);
        }
        if(u==0&&v==0&&count%10==9&&rock(cx,cz,top+1))p.set(cx,top+1,cz,n%2==0?OCHRE_FROGLIGHT:GLOW_LICHEN_BLOCK);
    }
    // timber frames every few metres, set into the rock just outside the passage: the mine-shaft look
    if(count%7==0)for(int k=-2;k<=2;k++){
        int cx=alongX?x:x+k,cz=alongX?z+k:z;if(!inside(p,cx,cz))continue;
        if(Math.abs(k)==2){if(rock(cx,cz,FLOOR+3))for(int y=FLOOR+1;y<=FLOOR+3;y++)p.set(cx,y,cz,STRIPPED_OAK_LOG);}
        else if(rock(cx,cz,FLOOR+5))p.set(cx,k==0?FLOOR+5:FLOOR+4,cz,STRIPPED_OAK_LOG);
    }
 }
 static final Material GLOW_LICHEN_BLOCK=VERDANT_FROGLIGHT;
 static void crawlCell(Wilds.Paint p,int x,int z,int s,int count){
    if(!inside(p,x,z)||!rock(x,z,FLOOR+2))return;
    p.set(x,FLOOR+1,z,count%6==3?LIGHT:AIR);
    p.set(x,FLOOR,z,count%2==0?MUD_BRICKS:PACKED_MUD);
    p.set(x,FLOOR+2,z,count%6==3?OCHRE_FROGLIGHT:count%2==0?STONE_BRICKS:CRACKED_STONE_BRICKS);
    if(Wilds.hash(x+s,z)%23==0)p.set(x,FLOOR+1,z,STONE_PRESSURE_PLATE);   // a (harmless) dart trap
 }

 // ------------------------------------------------------------------ vaults
 static void room(Wilds.Paint p,Vault v){
    int k=theme(v),rx=v.rx,rz=v.rz;
    for(int u=-rx-1;u<=rx+1;u++)for(int w=-rz-1;w<=rz+1;w++){
        int x=v.x+u,z=v.z+w;if(!inside(p,x,z))continue;
        int n=Wilds.hash(x*3+v.seed,z);
        double d=(u*u)/(double)(rx*rx)+(w*w)/(double)(rz*rz)-(n%5)*.03;
        if(d>1.28)continue;
        int cap=lid(x,z);
        if(d>1){                                       // shell: themed walls hug the room
            for(int y=FLOOR;y<=Math.min(cap,FLOOR+v.high+1);y++)if(rock(x,z,y))p.set(x,y,z,n%3==0?SHELL[k]:WALL[k]);
            continue;
        }
        int top=Math.min(cap,FLOOR+Math.max(3,(int)Math.round(v.high*Math.sqrt(1-d))));
        for(int y=FLOOR+1;y<=top;y++)p.set(x,y,z,AIR);
        if(top<cap){
            p.set(x,top+1,z,n%11==0?GLOW[k]:n%3==0?SHELL[k]:WALL[k]);
            if(n%13==5&&top-FLOOR>4){p.put(x,top,z,n%2==0?DRIP_BASE:DRIP);if(n%2==0)p.put(x,top-1,z,DRIP);}
            if(k==0&&n%9==1)p.hang(x,top,z,2+n%4,true);
        }
        p.set(x,FLOOR,z,d<.18?CHISELED_STONE_BRICKS:n%4==0?MOSSY_STONE_BRICKS:n%4==1?CRACKED_STONE_BRICKS:GROUND[k]);
        if(d>.45&&d<.9&&n%9==0)p.set(x,FLOOR+1,z,floorDecor(k,n));
    }
    // broken pillars of the old builders
    for(int i=0;i<6;i++){
        double a=i*Math.PI/3+v.seed%7*.2;
        int x=v.x+(int)Math.round(Math.cos(a)*rx*.62),z=v.z+(int)Math.round(Math.sin(a)*rz*.62);
        if(!inside(p,x,z))continue;
        int hgt=2+Wilds.hash(x,z)%Math.max(1,v.high-1);
        for(int y=FLOOR+1;y<=Math.min(lid(x,z),FLOOR+hgt);y++)p.set(x,y,z,y==FLOOR+1?CHISELED_STONE_BRICKS:(y+i)%3==0?CRACKED_STONE_BRICKS:MOSSY_STONE_BRICKS);
        if(hgt<v.high-1)p.set(x,FLOOR+hgt+1,z,i%2==0?LANTERN:SKELETON_SKULL);
    }
    // the altar and its chest
    for(int u=-1;u<=1;u++)for(int w=-1;w<=1;w++)p.set(v.x+u,FLOOR+1,v.z+w,u==0&&w==0?GOLD_BLOCK:POLISHED_BLACKSTONE_BRICKS);
    p.put(v.x,FLOOR+2,v.z,CHEST_S);
    p.put(v.x-1,FLOOR+2,v.z+1,CANDLE_LIT);p.put(v.x+1,FLOOR+2,v.z+1,CANDLE_LIT);
    for(int u=-1;u<=1;u+=2)for(int w=-1;w<=1;w+=2){int x=v.x+u*3,z=v.z+w*3;if(inside(p,x,z)&&p.at(x,FLOOR+3,z)==AIR)p.set(x,FLOOR+3,z,LIGHT);}
    p.set(v.x-1,FLOOR+2,v.z-1,k==4?SOUL_LANTERN:LANTERN);p.set(v.x+1,FLOOR+2,v.z-1,k==4?SOUL_LANTERN:LANTERN);
    themed(p,v,k);
    if(v.door)stair(p,v);
 }
 static Material floorDecor(int k,int n){
    return switch(k){
        case 0 -> n%2==0?MOSS_CARPET:AZALEA;
        case 1 -> n%2==0?BEE_NEST:HONEY_BLOCK;
        case 2 -> n%2==0?RED_MUSHROOM:BROWN_MUSHROOM;
        case 3 -> n%2==0?AMETHYST_CLUSTER:LARGE_AMETHYST_BUD;
        case 4 -> n%2==0?SNOW:POWDER_SNOW_CAULDRON;
        case 5 -> n%2==0?END_ROD:CRYING_OBSIDIAN;
        default -> n%2==0?SEA_PICKLE:TUBE_CORAL_BLOCK;
    };
 }
 static void themed(Wilds.Paint p,Vault v,int k){
    switch(k){
        case 2 -> {   // two giant glowing mushrooms
            for(int d=-1;d<=1;d+=2){
                int x=v.x+d*(v.rx-3),z=v.z+d;
                for(int y=FLOOR+1;y<=FLOOR+4;y++)p.set(x,y,z,MUSHROOM_STEM);
                p.disc(x,FLOOR+5,z,2,d<0?RED_MUSHROOM_BLOCK:BROWN_MUSHROOM_BLOCK);p.set(x,FLOOR+4,z+1,SHROOMLIGHT);
            }
        }
        case 3 -> {   // geode crystals sprouting from the floor
            for(int i=0;i<5;i++){int x=v.x+(i-2)*2,z=v.z+v.rz-3;p.set(x,FLOOR+1,z,BUDDING_AMETHYST);p.set(x,FLOOR+2,z,AMETHYST_CLUSTER);}
        }
        case 4,6 -> { // a still pool, lit from below
            for(int u=-2;u<=2;u++)for(int w=-1;w<=1;w++){int x=v.x+u,z=v.z+v.rz-3+w;
                if(!inside(p,x,z))continue;
                p.set(x,FLOOR-1,z,SEA_LANTERN);p.set(x,FLOOR,z,WATER);if(k==6&&(u+w)%2==0)p.set(x,FLOOR+1,z,LILY_PAD);}
        }
        case 5 -> {   // floating moonstone ring
            for(int i=0;i<16;i++){double a=i*Math.PI/8;int x=v.x+(int)Math.round(Math.cos(a)*3),z=v.z+(int)Math.round(Math.sin(a)*3);
                if(lid(x,z)>FLOOR+6)p.set(x,FLOOR+6,z,i%4==0?PEARLESCENT_FROGLIGHT:PURPLE_STAINED_GLASS);}
        }
        case 1 -> {   // dripping honey columns
            for(int d=-1;d<=1;d+=2)for(int y=FLOOR+1;y<=FLOOR+3;y++)p.set(v.x+d*(v.rx-2),y,v.z,y==FLOOR+3?HONEYCOMB_BLOCK:HONEY_BLOCK);
        }
        default -> {  // woods: an azalea tree grown through the ceiling
            for(int y=FLOOR+1;y<=FLOOR+3;y++)p.set(v.x,y,v.z+v.rz-3,OAK_LOG);
            p.blob(v.x,FLOOR+4,v.z+v.rz-3,2,1,2,FLOWERING_AZALEA_LEAVES,AZALEA_LEAVES,v.seed);
        }
    }
 }
 /** A ruined well: a ladder obelisk climbing from the vault floor to a mossy ring on the surface. */
 static void stair(Wilds.Paint p,Vault v){
    int x=v.x,z=v.z-4,top=Wilds.height(x,z);
    for(int u=-1;u<=1;u++)for(int w=-1;w<=1;w++){
        int cx=x+u,cz=z+w;if(!inside(p,cx,cz))continue;
        for(int y=FLOOR+1;y<=Wilds.height(cx,cz)+5;y++)p.set(cx,y,cz,AIR);
    }
    for(int y=FLOOR+1;y<=top;y++)p.set(x,y,z,(y%5==0)?CHISELED_STONE_BRICKS:MOSSY_STONE_BRICKS);
    p.set(x,top+1,z,LANTERN);
    int[][] side={{0,-1},{0,1},{-1,0},{1,0}};
    for(int i=0;i<4;i++)for(int y=FLOOR+1;y<=top;y++)p.put(x+side[i][0],y,z+side[i][1],LADDER[i]);
    for(int u=-2;u<=2;u++)for(int w=-2;w<=2;w++){
        if(Math.abs(u)<2&&Math.abs(w)<2)continue;
        int cx=x+u,cz=z+w,y=Wilds.height(cx,cz);
        p.set(cx,y,cz,(u+w)%2==0?MOSSY_STONE_BRICKS:CRACKED_STONE_BRICKS);
        if((Math.abs(u)==2&&Math.abs(w)==2))for(int j=1;j<=1+Wilds.hash(cx,cz)%3;j++)p.set(cx,y+j,cz,MOSSY_STONE_BRICKS);
        else if(u!=0&&w!=0&&Wilds.hash(cx,cz)%3==0)p.set(cx,y+1,cz,MOSSY_STONE_BRICK_WALL);
        else p.set(cx,y+1,cz,AIR);
    }
 }

 // ------------------------------------------------------------------ runtime
 final Hop h;
 Caves(Hop h){this.h=h;}
 boolean click(Player p,Block b){
    if(b.getType()!=CHEST||b.getY()!=FLOOR+2)return false;
    for(Vault v:all())if(v.x==b.getX()&&v.z==b.getZ()){
        int i=v.a+REACH+(v.b+REACH)*(2*REACH+1);String key="vault."+i;
        int today=h.adventure.day();
        if(h.stat(p,key)==today){p.sendTitle("§7"+THEMES[theme(v)],"§fAlready looted today • fresh treasure at midnight UTC",4,40,8);return true;}
        boolean first=h.stat(p,key)==0;
        h.put(p,key,today);h.put(p,"vaultsFound",h.stat(p,"vaultsFound")+(first?1:0));
        int prize=first?30:12;h.earn(p,prize);h.saveConfig();
        p.playSound(b.getLocation(),Sound.BLOCK_CHEST_OPEN,1,.9f);p.playSound(b.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.6f,1.6f);
        p.spawnParticle(Particle.WAX_OFF,b.getLocation().add(.5,1,.5),40,.4,.4,.4,.4);
        p.sendTitle("§6"+THEMES[theme(v)],(first?"§eNew vault! ":"§f")+"+"+prize+" Acorns • "+h.stat(p,"vaultsFound")+"/"+all().size()+" vaults found",5,60,10);
        h.life.react(p,"§6★ Treasure!");
        return true;
    }
    return false;
 }
 void trap(Player p,Block b){
    if(b==null||b.getType()!=STONE_PRESSURE_PLATE||b.getY()!=FLOOR+1)return;
    Hop.Run r=h.users.get(p);if(r==null||h.t-r.trap<40)return;r.trap=h.t;
    p.playSound(b.getLocation(),Sound.ENTITY_ARROW_SHOOT,1,.6f);
    p.playSound(b.getLocation(),Sound.BLOCK_STONE_BUTTON_CLICK_ON,1,.5f);
    p.spawnParticle(Particle.CRIT,p.getLocation().add(0,.4,0),16,.4,.1,.4,.3);
    h.toast(p,"Click! A dart whizzes past • close one!");
 }
}
