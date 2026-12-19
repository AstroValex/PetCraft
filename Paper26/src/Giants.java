package hop;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Player;
import static org.bukkit.Material.*;

/**
 * The four peaceful, original stone guardians. No entities, game logic, terrain
 * regeneration or structure paste. Install on existing and new islands alike.
 * Every target is preflighted; only air, small surface foliage or a few natural leaves are replaced.
 * All block/chunk access is on the main thread, in small scheduled batches.
 */
final class Giants {
    static final String KEY="scenic-giants-v1.";
    static final int BATCH=192;
    static final String[] NAMES={"Moonhare Gate","Ember Fox","Lotus Frog","Starwing Moth"};
    // Candidate clearings, separated from the hub and biome centres. A collision
    // never triggers excavation. Try the next clearing, or leave the site alone.
    static final int[][][] SITES={
        {{-134,-88},{-136,-88},{-142,-128},{-142,-130},{-182,-104},{-234,64},{-236,64},{-144,-132}},
        {{-148,124},{-148,126},{-146,128},{-146,130},{-74,114},{-76,116},{-78,118},{-182,232},{-184,232}},
        {{100,162,3},{106,166,3},{34,160,2},{102,154,3},{36,158,2},{104,164,2},{108,148,0},{30,142,2}},
        {{26,-128},{26,-126},{-6,-144},{-12,-142},{34,-122},{-36,-142},{56,-160},{180,96},{238,-26}}
    };
    record Point(int x,int y,int z){}
    record Voxel(int x,int y,int z,Material m){}
    record Column(int x,int z){}
    record Site(int id,int x,int z,int facing,int base,List<Voxel> voxels,Set<Column> feet,Set<Column> passage,Set<Long> chunks){}
    static final class Model {
        final Map<Point,Material> cells=new LinkedHashMap<>();
        void put(int x,int y,int z,Material m){if(y>=0)cells.put(new Point(x,y,z),m);}
        void box(int x0,int y0,int z0,int x1,int y1,int z1,Material m){
            for(int x=x0;x<=x1;x++)for(int y=y0;y<=y1;y++)for(int z=z0;z<=z1;z++)put(x,y,z,m);
        }
        void oval(double x,double y,double z,double rx,double ry,double rz,Material m,Material alt){
            for(int u=(int)Math.ceil(x-rx);u<=x+rx;u++)
            for(int v=(int)Math.ceil(y-ry);v<=y+ry;v++)
            for(int w=(int)Math.ceil(z-rz);w<=z+rz;w++){
                double a=(u-x)/rx,b=(v-y)/ry,c=(w-z)/rz;
                if(a*a+b*b+c*c<=1.0)put(u,v,w,alt!=null&&(b<-.48||Wilds.hash(u*31+v,w)%23==0)?alt:m);
            }
        }
        void spot(double x,double y,double z,double rx,double ry,Material m){
            oval(x,y,z,rx,ry,1.2,m,null);
        }
        void eye(int x,int y,int z,Material m){
            spot(x,y,z,1.25,1.65,m);
            put(x,y+1,z+1,SMOOTH_QUARTZ);
        }
        void foot(int x,int z,Material m,Material alt){
            oval(x,2,z,2.3,3,2.5,m,alt);
            oval(x,1,z+2,2.3,1.7,2.3,m,alt);
        }
        void trims(int x,int z,Material m){
            put(x,0,z+3,m);put(x-1,0,z+3,m);put(x+1,0,z+3,m);
        }
    }
    static Model model(int id){
        Model a=new Model();
        if(id==0){
            // Portal-like hare, tall ears with rose quartz lining; the broad
            // opening between its paws is intentionally a real walk-through.
            for(int s:new int[]{-1,1}){
                a.foot(5*s,0,SMOOTH_QUARTZ,CALCITE);
                a.oval(5*s,6,0,2.4,6.1,2.5,SMOOTH_QUARTZ,CALCITE);
                a.trims(5*s,0,PEARLESCENT_FROGLIGHT);
            }
            a.oval(0,14,0,7.5,5.5,4.7,SMOOTH_QUARTZ,CALCITE);
            for(int s:new int[]{-1,1}){
                double cx=4.3*s;
                a.oval(cx,24+(s>0?1:0),0,2.6,9,2.15,SMOOTH_QUARTZ,CALCITE);
                a.oval(cx,25+(s>0?1:0),1.55,1.4,6.5,.8,PINK_TERRACOTTA,PINK_WOOL);
                a.eye(3*s,15,4,BLACK_CONCRETE);
                a.spot(5*s,12,3.7,1.4,.8,PINK_WOOL);
                a.oval(1.5*s,11.9,4.2,1.6,1.2,1.0,WHITE_WOOL,null);
            }
            a.spot(0,13,5,1.0,.65,PINK_TERRACOTTA);
            a.put(0,12,5,GRAY_TERRACOTTA);
            a.put(0,11,5,GRAY_TERRACOTTA);
            a.put(-1,11,5,GRAY_TERRACOTTA);a.put(1,11,5,GRAY_TERRACOTTA);
        }else if(id==1){
            // Amber fox sitting upright, thick cream chest and lush tail.
            for(int s:new int[]{-1,1}){
                a.foot(3*s,2,ORANGE_TERRACOTTA,RED_SANDSTONE);
                a.oval(3*s,5,1,2.5,5.2,3.3,ORANGE_TERRACOTTA,RED_SANDSTONE);
                a.trims(3*s,2,OCHRE_FROGLIGHT);
            }
            a.oval(0,8,-1,5,7.6,4.7,ORANGE_TERRACOTTA,RED_SANDSTONE);
            a.oval(0,8,3,3.1,5.5,1.8,SMOOTH_SANDSTONE,WHITE_TERRACOTTA);
            a.oval(0,16,0,6.1,5.1,4.3,ORANGE_TERRACOTTA,RED_SANDSTONE);
            for(int s:new int[]{-1,1}){
                for(int y=17;y<=25;y++){
                    double r=3.0-(y-17)*.31,cx=s*(3.7+(y-17)*.12);
                    a.oval(cx,y,0,Math.max(.65,r),.75,Math.max(.65,r*.8),ORANGE_TERRACOTTA,RED_SANDSTONE);
                    if(y>=19&&y<=23)a.oval(cx,y,Math.max(.7,r*.7),Math.max(.6,r*.55),.6,.7,BROWN_TERRACOTTA,null);
                }
                a.oval(s*3.0,13.8,3.0,2.5,1.8,1.65,WHITE_TERRACOTTA,SMOOTH_SANDSTONE);
                a.eye(3*s,17,4,BLACK_CONCRETE);
            }
            a.oval(0,14,4.3,2.4,1.7,1.9,SMOOTH_SANDSTONE,null);
            a.spot(0,14,6,1.2,.7,BLACK_CONCRETE);
            // Swept tail wraps around the right flank, not into the path.
            for(int t=0;t<=7;t++){
                double x=4.4+t*.78,y=2.3+t*.87,z=-2.5+t*.48;
                a.oval(x,y,z,2.4-t*.12,2.5-t*.13,2.1-t*.1,t>=6?SMOOTH_SANDSTONE:ORANGE_TERRACOTTA,t>=6?WHITE_TERRACOTTA:RED_SANDSTONE);
            }
        }else if(id==2){
            // Jade frog on two sculpted legs. The belly forms a sheltered
            // passage; its giant golden eyes and smile read from far away.
            for(int s:new int[]{-1,1}){
                a.oval(6*s,2,0,2.8,3.2,3.7,GREEN_TERRACOTTA,MOSS_BLOCK);
                a.oval(5.6*s,7,0,2.1,7.2,2.6,GREEN_TERRACOTTA,MOSS_BLOCK);
                a.oval(7*s,1,2.5,2.8,1.7,2.4,MOSS_BLOCK,GREEN_TERRACOTTA);
                a.trims(7*s,2,VERDANT_FROGLIGHT);
            }
            a.oval(0,15,0,8.1,5.6,4.9,GREEN_TERRACOTTA,MOSS_BLOCK);
            a.oval(0,12,3.4,5,2.3,2.1,LIME_TERRACOTTA,SMOOTH_SANDSTONE);
            for(int s:new int[]{-1,1}){
                a.oval(s*5.0,20,0,3.0,3.3,3.0,MOSS_BLOCK,LIME_TERRACOTTA);
                a.spot(s*5,20,2.9,2.05,2.05,YELLOW_TERRACOTTA);
                a.eye(s*5,20,4,BLACK_CONCRETE);
                a.spot(s*5,14,4.3,1.15,.7,LIME_TERRACOTTA);
            }
            for(int x=-4;x<=4;x++)a.put(x,14+Math.abs(x)/3,4+(Math.abs(x)<3?1:0),BLACK_TERRACOTTA);
        }else{
            // A starlight moth, grown organically from iridescent stone.
            // Two narrow crystal columns support the hovering silhouette.
            for(int s:new int[]{-1,1}){
                a.oval(s*4.5,2,0,2.05,3,2,AMETHYST_BLOCK,PURPUR_BLOCK);
                for(int y=2;y<14;y++){
                    int x=(int)Math.round(s*(4.5-y*.15));
                    a.oval(x,y,0,1.45,.85,1.45,y%5==0?PEARLESCENT_FROGLIGHT:AMETHYST_BLOCK,PURPUR_BLOCK);
                }
                a.trims(s*4,0,PEARLESCENT_FROGLIGHT);
                // Four rounded wings, individually patterned and raised.
                a.oval(s*7.1,18,-1,5.6,4.9,3.0,PURPUR_BLOCK,AMETHYST_BLOCK);
                a.oval(s*8.1,19,-1,4.25,3.6,3.25,PURPLE_STAINED_GLASS,BLUE_STAINED_GLASS);
                a.oval(s*6.2,14,1,3.6,3.1,2.7,PURPUR_BLOCK,AMETHYST_BLOCK);
                a.oval(s*6.7,14,1.15,2.6,2.15,2.9,PINK_STAINED_GLASS,MAGENTA_STAINED_GLASS);
                a.spot(s*9,19,1.4,1.3,1.4,PEARLESCENT_FROGLIGHT);
                a.spot(s*7,14,3.5,.8,.8,SEA_LANTERN);
                for(int y=23;y<=27;y++){
                    int x=s*(1+(y-23)/2);
                    a.put(x,y,1,PURPUR_BLOCK);
                    if(y==27)a.put(x,y,1,PEARLESCENT_FROGLIGHT);
                }
            }
            a.oval(0,17,1,2.3,6,2.5,PURPUR_BLOCK,AMETHYST_BLOCK);
            a.oval(0,22,1,2.7,2.35,2.4,AMETHYST_BLOCK,PURPUR_BLOCK);
            a.eye(-1,22,3,BLACK_CONCRETE);a.eye(1,22,3,BLACK_CONCRETE);
            a.put(0,16,3,PEARLESCENT_FROGLIGHT);
        }
        return a;
    }
    static long key(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
    static int facing(int x,int z){
        // Local +Z is the face. Look toward the centre of the island.
        return Math.abs(x)>Math.abs(z)?(x>0?1:3):(z>0?2:0);
    }
    static boolean safeColumn(int x,int z){
        if(Wilds.hub(x,z)<8||Wilds.shore(x,z)<28||Wilds.vent(x,z)<48||Wilds.dunes(x,z)<44||Wilds.roadGap(x,z)<3.5||Wilds.height(x,z)<=Wilds.SEA)return false;
        for(int[] s:Wilds.sites)if(Wilds.dist(x,z,s[0],s[1])<40)return false;
        int a=Wilds.cell(x),b=Wilds.cell(z);
        for(int i=a-1;i<=a+1;i++)for(int j=b-1;j<=b+1;j++)
            if(Wilds.exists(i,j)&&Wilds.dist(x,z,Wilds.pointX(i,j),Wilds.pointZ(i,j))<19)return false;
        for(var w:Wonders.all())if(Wilds.dist(x,z,w.x(),w.z())<15)return false;
        for(int[] m:Caves.net().mouths)if(Wilds.dist(x,z,m[0],m[1])<12)return false;
        return true;
    }
    static Site plan(int id,int x,int z){return plan(id,x,z,facing(x,z));}
    static Site plan(int id,int x,int z,int dir){
        Model m=model(id);
        int ground=Integer.MIN_VALUE,min=Integer.MAX_VALUE;
        Set<Column> feet=new LinkedHashSet<>(),columns=new HashSet<>();
        for(Point p:m.cells.keySet()){
            int u=x+Wilds.rx(dir,p.x,p.z),v=z+Wilds.rz(dir,p.x,p.z);
            Column c=new Column(u,v);columns.add(c);
            if(p.y==0)feet.add(c);
        }
        if(feet.isEmpty())return null;
        Map<Column,Integer> terrain=new HashMap<>();
        for(Column c:columns){if(!safeColumn(c.x,c.z))return null;terrain.put(c,Wilds.height(c.x,c.z));}
        for(Column c:feet){int y=terrain.get(c);ground=Math.max(ground,y);min=Math.min(min,y);}
        if(ground-min>7||ground>175)return null;
        Set<Column> passage=new LinkedHashSet<>();
        if(id==0||id==2){
            for(int u=-1;u<=1;u++)for(int v=-6;v<=6;v++){
                int px=x+Wilds.rx(dir,u,v),pz=z+Wilds.rz(dir,u,v),py=Wilds.height(px,pz);
                if(!safeColumn(px,pz))return null;
                if(v>-6&&Math.abs(py-Wilds.height(x+Wilds.rx(dir,u,v-1),z+Wilds.rz(dir,u,v-1)))>1)return null;
                passage.add(new Column(px,pz));
            }
        }
        int base=ground+1;
        Map<Point,Material> world=new LinkedHashMap<>();
        Material footing=id==0?CALCITE:id==1?RED_SANDSTONE:id==2?GREEN_TERRACOTTA:PURPUR_BLOCK;
        for(Column c:feet)for(int y=terrain.get(c)+1;y<base;y++)world.put(new Point(c.x,y,c.z),footing);
        for(var e:m.cells.entrySet()){
            Point p=e.getKey();int u=x+Wilds.rx(dir,p.x,p.z),v=z+Wilds.rz(dir,p.x,p.z);
            if(base+p.y>225)return null;
            if(base+p.y<=terrain.get(new Column(u,v)))return null; // no cutting hilltops
            world.put(new Point(u,base+p.y,v),e.getValue());
        }
        List<Voxel> voxels=new ArrayList<>();Set<Long> chunks=new LinkedHashSet<>();
        for(var e:world.entrySet()){
            Point p=e.getKey();voxels.add(new Voxel(p.x,p.y,p.z,e.getValue()));chunks.add(key(p.x>>4,p.z>>4));
        }
        // Bottom-up placement: no unsupported hanging foundations.
        voxels.sort(Comparator.comparingInt(Voxel::y).thenComparingInt(Voxel::x).thenComparingInt(Voxel::z));
        for(Column c:passage)chunks.add(key(c.x>>4,c.z>>4));
        return new Site(id,x,z,dir,base,List.copyOf(voxels),Set.copyOf(feet),Set.copyOf(passage),Set.copyOf(chunks));
    }
    static final Set<Material> FOLIAGE=EnumSet.of(SHORT_GRASS,FERN,DANDELION,OXEYE_DAISY,CORNFLOWER,
        ORANGE_TULIP,PINK_TULIP,AZURE_BLUET,BLUE_ORCHID,ALLIUM,RED_MUSHROOM,BROWN_MUSHROOM,SNOW,MOSS_CARPET,
        PINK_PETALS,WARPED_FUNGUS,AMETHYST_CLUSTER,SMALL_AMETHYST_BUD);
    final Hop h;
    Giants(Hop h){this.h=h;}
    int id,candidate,offset;
    Site site;
    final Set<Long> held=new HashSet<>();
    String path(){return KEY+id+".";}
    void start(){
        if(!h.getConfig().getBoolean("scenic-giants-enabled",true))return;
        Bukkit.getScheduler().runTaskLater(h,this::next,80);
    }
    void later(Runnable task,int ticks){if(h.isEnabled()&&!h.restarting)Bukkit.getScheduler().runTaskLater(h,task,ticks);}
    void release(){
        for(long k:held)h.w.removePluginChunkTicket((int)(k>>32),(int)k,h);
        held.clear();site=null;offset=0;
    }
    void next(){
        if(!h.isEnabled()||h.restarting)return;
        release();
        while(id<NAMES.length&&h.getConfig().getBoolean(KEY+id+".complete")){id++;candidate=0;}
        if(id>=NAMES.length)return;
        boolean pending=h.getConfig().contains(path()+"x");
        if(pending){
            int x=h.getConfig().getInt(path()+"x"),z=h.getConfig().getInt(path()+"z");
            site=plan(id,x,z,h.getConfig().getInt(path()+"facing",facing(x,z)));
            if(site==null){h.getLogger().warning(NAMES[id]+" reserved site is no longer safe; left untouched.");id++;candidate=0;later(this::next,20);return;}
        }else{
            while(candidate<SITES[id].length&&site==null){
                int[] p=SITES[id][candidate++];site=plan(id,p[0],p[1],p.length==3?p[2]:facing(p[0],p[1]));
            }
            if(site==null){h.getLogger().warning("No safe clearing for "+NAMES[id]+"; no world blocks changed.");id++;candidate=0;later(this::next,20);return;}
        }
        load(new ArrayList<>(site.chunks),0);
    }
    void load(List<Long> keys,int index){
        if(!h.isEnabled()||h.restarting){release();return;}
        if(index==keys.size()){preflight();return;}
        long k=keys.get(index);int cx=(int)(k>>32),cz=(int)k;
        // Load sequentially and asynchronously; hold the small set of chunks for
        // this site only. No repeated synchronous generation on the server tick.
        h.w.getChunkAtAsync(cx,cz,true).whenComplete((chunk,error)->{
            if(!h.isEnabled())return;
            Bukkit.getScheduler().runTask(h,()->{
                if(site==null)return;
                if(error!=null||chunk==null){reject("chunk could not load");return;}
                h.w.addPluginChunkTicket(cx,cz,h);held.add(k);load(keys,index+1);
            });
        });
    }
    static boolean naturalLeaves(Block b){return b.getBlockData() instanceof Leaves leaves&&!leaves.isPersistent();}
    boolean clear(Voxel v){
        Block b=h.w.getBlockAt(v.x,v.y,v.z);Material type=b.getType();
        return type==v.m||type.isAir()||v.y==Wilds.height(v.x,v.z)+1&&FOLIAGE.contains(type)||naturalLeaves(b);
    }
    boolean occupied(){
        if(site==null)return false;
        for(Player p:h.w.getPlayers())if(Math.abs(p.getLocation().getX()-site.x)<20&&Math.abs(p.getLocation().getZ()-site.z)<20)return true;
        return false;
    }
    void reject(String why){
        h.getLogger().info(NAMES[id]+" at "+site.x+","+site.z+" skipped: "+why);
        boolean reserved=h.getConfig().contains(path()+"x");
        release();
        if(reserved){id++;candidate=0;}
        later(this::next,20);
    }
    void preflight(){
        if(site==null||h.restarting){release();return;}
        if(occupied()){
            // Wait for visitors to leave. Never place blocks around a player.
            later(this::preflight,40);return;
        }
        for(Column c:site.feet)if(!h.w.getBlockAt(c.x,Wilds.height(c.x,c.z),c.z).getType().isSolid()){
            reject("unsupported ground");return;
        }
        for(Column c:site.passage){
            int y=Wilds.height(c.x,c.z);
            if(!h.w.getBlockAt(c.x,y,c.z).getType().isSolid()){reject("passage not supported");return;}
            for(int i=1;i<=3;i++){
                Material m=h.w.getBlockAt(c.x,y+i,c.z).getType();
                if(!m.isAir()&&!FOLIAGE.contains(m)){reject("passage obstructed");return;}
            }
        }
        int leafTrim=0;
        for(Voxel v:site.voxels){
            if(!clear(v)){reject("existing block in sculpture footprint");return;}
            Block b=h.w.getBlockAt(v.x,v.y,v.z);
            if(b.getType()!=v.m&&!b.getType().isAir()&&naturalLeaves(b)&&++leafTrim>12){reject("too much tree canopy in footprint");return;}
        }
        // Reserve before any writes so a restart mid-install resumes the same
        // site instead of leaving a duplicate nearby.
        h.getConfig().set(path()+"x",site.x);h.getConfig().set(path()+"z",site.z);h.getConfig().set(path()+"facing",site.facing);h.saveConfig();
        offset=0;later(this::apply,1);
    }
    void apply(){
        if(site==null||h.restarting){release();return;}
        if(occupied()){later(this::apply,20);return;}
        int end=Math.min(offset+BATCH,site.voxels.size());
        for(int i=offset;i<end;i++)if(!clear(site.voxels.get(i))){reject("a block changed during installation; remaining blocks left untouched");return;}
        for(;offset<end;offset++){
            Voxel v=site.voxels.get(offset);Block b=h.w.getBlockAt(v.x,v.y,v.z);
            if(b.getType()!=v.m)b.setType(v.m,false);
        }
        if(offset<site.voxels.size()){later(this::apply,1);return;}
        h.getConfig().set(path()+"complete",true);h.saveConfig();
        h.getLogger().info("Scenic giant installed: "+NAMES[id]+" at "+site.x+", "+site.base+", "+site.z+" ("+site.voxels.size()+" blocks)");
        id++;candidate=0;release();later(this::next,20);
    }
}
