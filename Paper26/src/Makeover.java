package hop;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import static org.bukkit.Material.*;

/** Heartwood Hall (the lobby inside the Great Tree), the fairground carousel,
 *  furniture props and biome ambience. Rebuilt live on every start. */
final class Makeover {
 final Hop h;
 Makeover(Hop h){this.h=h;}
 void b(int x,int y,int z,Material m){h.block(x,y,z,m);}
 void data(int x,int y,int z,String d){h.w.getBlockAt(x,100+y,z).setBlockData(Bukkit.createBlockData(d),false);}
 static int trunk(int y){return 9+(int)(7*Math.exp(-y/7.0))+Math.max(0,y-42)/3;}

 // ------------------------------------------------------------------ lobby
 void lobby(){
    // 1. Clear the ground hall and the open well above it (keep the ladder column).
    for(int y=0;y<=8;y++){
        double inner=trunk(y)-2.45;
        for(int x=-15;x<=15;x++)for(int z=-15;z<=15;z++){
            if(x==-4&&z==12)continue;
            if(Math.hypot(x,z)<=inner)b(x,y,z,AIR);
        }
    }
    for(int y=9;y<=17;y++)for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++)
        if(Math.hypot(x,z)<=7.3&&!(x==-4&&z==12))b(x,y,z,AIR);
    // 2. Floor: dark rim, inlaid ring, sixteen petal parquet, calcite ring.
    for(int x=-15;x<=15;x++)for(int z=-15;z<=15;z++){
        double d=Math.hypot(x,z);if(d>trunk(0)-2.2)continue;
        double a=Math.atan2(z,x);int seg=(int)Math.floor((a+Math.PI)/(Math.PI/8));
        Material m;
        if(d>12.4)m=DARK_OAK_PLANKS;
        else if(d>11.5)m=STRIPPED_DARK_OAK_WOOD;
        else if(d>5.4)m=seg%2==0?CHERRY_PLANKS:BIRCH_PLANKS;
        else if(d>4.5)m=CALCITE;
        else m=d>3.4?MOSSY_STONE_BRICKS:PRISMARINE_BRICKS;
        b(x,-1,z,m);
    }
    // 3. Heart fountain: calcite rim, still water, a glowing heart crystal.
    for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
        double d=Math.hypot(x,z);
        if(d<=3.3&&d>2.3)b(x,0,z,POLISHED_DIORITE);
        else if(d<=2.3)b(x,0,z,WATER);
    }
    for(int y=0;y<=2;y++)b(0,y,0,y==0?PRISMARINE_BRICKS:QUARTZ_PILLAR);
    b(0,3,0,PEARLESCENT_FROGLIGHT);data(0,4,0,"minecraft:amethyst_cluster[facing=up]");
    for(int[] o:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
        data(o[0],3,o[1],"minecraft:amethyst_cluster[facing="+(o[0]>0?"east":o[0]<0?"west":o[1]>0?"south":"north")+"]");
        b(o[0]*2,0,o[1]*2,LILY_PAD);
    }
    // 4. Chandelier: eight hanging lanterns on chains from the well rim.
    for(int i=0;i<8;i++){
        double a=i*Math.PI/4;int x=(int)Math.round(Math.cos(a)*5),z=(int)Math.round(Math.sin(a)*5);
        int low=i%2==0?5:6;
        for(int y=low+1;y<=12;y++)b(x,y,z,IRON_CHAIN);
        data(x,low,z,"minecraft:lantern[hanging=true]");
    }
    // 5. Glow-berry vines and lanterns around the bark wall.
    for(int i=0;i<28;i++){
        double a=i*2*Math.PI/28;
        double rr=trunk(6)-2.6;
        int x=(int)Math.round(Math.cos(a)*rr),z=(int)Math.round(Math.sin(a)*rr);
        if(!h.w.getBlockAt(x,108,z).isEmpty())continue;
        int len=2+Wilds.hash(x,z)%3;
        for(int k=0;k<len;k++)data(x,8-k,z,k==len-1?"minecraft:cave_vines[berries=true]":"minecraft:cave_vines_plant[berries="+((k+i)%2==0)+"]");
    }
    // 6. North: the Rooms lift, flanked by the two Terrace lift lanterns (x=±4, z=-6).
    for(int x=-2;x<=2;x++)for(int y=0;y<=4;y++)if(Math.abs(x)==2||y==4)b(x,y,-7,y==4?CHISELED_COPPER:WAXED_CUT_COPPER);
    b(0,2,-7,AIR);b(0,3,-7,WAXED_COPPER_GRATE);b(-1,3,-7,WAXED_COPPER_GRATE);b(1,3,-7,WAXED_COPPER_GRATE);
    for(int x=-1;x<=1;x++)b(x,-1,-6,WAXED_CUT_COPPER);
    for(int s:new int[]{-1,1}){
        b(4*s,0,-6,POLISHED_DEEPSLATE);b(4*s,1,-6,POLISHED_DEEPSLATE_WALL);b(4*s,2,-6,SEA_LANTERN);
        data(4*s,3,-6,"minecraft:amethyst_cluster[facing=up]");
    }
    // 7. North-east: Maple's Wardrobe (shop area x 5..8, z -6..-3).
    for(int x=4;x<=9;x++)for(int z=-7;z<=-2;z++)b(x,-1,z,(x+z)%2==0?PINK_TERRACOTTA:WHITE_TERRACOTTA);
    for(int x=5;x<=8;x++){
        b(x,0,-3,x==6?STRIPPED_CHERRY_WOOD:CHERRY_PLANKS);
        b(x,0,-6,BARREL);
        b(x,1,-6,new Material[]{PINK_WOOL,LIGHT_BLUE_WOOL,YELLOW_WOOL,LIME_WOOL}[x-5]);
        b(x,2,-6,new Material[]{WHITE_WOOL,MAGENTA_WOOL,ORANGE_WOOL,CYAN_WOOL}[x-5]);
        b(x,3,-6,CHERRY_SLAB);
        b(x,4,-6,x%2==0?PINK_WOOL:WHITE_WOOL);b(x,4,-5,x%2==0?WHITE_WOOL:PINK_WOOL);
        data(x,4,-4,"minecraft:"+(x%2==0?"pink":"white")+"_carpet");
    }
    b(5,1,-3,POTTED_PINK_TULIP);b(8,1,-3,DECORATED_POT);
    // 8. North-west: reading nook. The middle shelf (-6,2,-5) is the secret Sanctuary book.
    for(int x=-8;x<=-5;x++){for(int y=0;y<=3;y++)b(x,y,-5,y==3?CHERRY_SLAB:BOOKSHELF);}
    b(-6,2,-5,CHISELED_BOOKSHELF);
    for(int x=-9;x<=-4;x++)for(int z=-4;z<=-1;z++)b(x,-1,z,(x+z)%2==0?GREEN_TERRACOTTA:LIME_TERRACOTTA);
    // 9. South-west: Daily Bunny pedestal at (-6,0,4) under a blossom arch.
    for(int x=-8;x<=-4;x++)for(int z=2;z<=6;z++)if(Math.hypot(x+6,z-4)<=2.3)b(x,-1,z,GOLD_BLOCK);
    for(int[] o:new int[][]{{-8,4},{-4,4},{-6,2},{-6,6}})b(o[0],0,o[1],POTTED_FLOWERING_AZALEA_BUSH);
    for(int s:new int[]{-1,1}){
        for(int y=0;y<=3;y++)b(-6+3*s,y,3,STRIPPED_CHERRY_LOG);
        b(-6+3*s,4,3,FLOWERING_AZALEA_LEAVES);
    }
    for(int x=-8;x<=-4;x++)b(x,4,3,x==-6?PEARLESCENT_FROGLIGHT:FLOWERING_AZALEA_LEAVES);
    // 10. South-east: café corner floor.
    for(int x=4;x<=9;x++)for(int z=2;z<=7;z++)if(Math.hypot(x,z)<11.2)b(x,-1,z,(x/2+z/2)%2==0?SMOOTH_QUARTZ:OAK_PLANKS);
    // 11. Entrance carpet from the south door to the fountain.
    for(int z=4;z<=14;z++)for(int x=-1;x<=1;x++)if(Math.hypot(x,z)<=trunk(0)-2.3)b(x,-1,z,x==0?RED_TERRACOTTA:z%2==0?WHITE_TERRACOTTA:PINK_TERRACOTTA);
 }

 // ------------------------------------------------------------------ furniture props
 final List<Display> props=new ArrayList<>();
 ItemDisplay prop(double x,double y,double z,float yaw,String model,String state,float scale){
    Location l=h.at(x,y,z);l.setX(x+.5);l.setZ(z+.5);l.setYaw(yaw);
    ItemStack it=new ItemStack(PAPER);var meta=it.getItemMeta();
    meta.setItemModel(new NamespacedKey("petcraft",model));
    var data=meta.getCustomModelDataComponent();data.setStrings(Arrays.asList(state.split(",",-1)));meta.setCustomModelDataComponent(data);it.setItemMeta(meta);
    ItemDisplay d=h.w.spawn(l,ItemDisplay.class,e->{e.setPersistent(false);});
    d.setItemStack(it);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
    var tr=d.getTransformation();tr.getTranslation().set(0f,model.startsWith("furn_")?.5f*scale:0f,0f);tr.getScale().set(scale);
    tr.getRightRotation().rotationY((float)Math.PI);d.setTransformation(tr);d.setViewRange(.8f);
    props.add(d);h.props.add(d);return d;
 }
 /** yaw 0 faces +z (south). */
 void decor(){
    // Reading nook
    prop(-7,0,-3,0,"furn_15","on",1);prop(-9,0,-2,40,"furn_50","on",1);prop(-5,0,-2,-20,"furn_18","on",1);
    prop(-7,0,-1,0,"furn_116","on",1);
    // Café corner
    prop(6,0,4,0,"furn_4","on",1);prop(5,0,5,135,"furn_12","on",1);prop(7,0,5,-135,"furn_16","on",1);
    prop(8,0,2,-90,"furn_10","on",1);prop(8,1,2,-90,"furn_115","on",1);prop(4,0,7,0,"furn_55","on",1);
    // Around the fountain: plush friends and plants
    prop(-3,0,-4,30,"furn_97","on",1);prop(3,0,-4,-30,"furn_99","on",1);
    prop(-9,0,6,90,"furn_57","on",1);prop(9,0,-1,-90,"furn_56","on",1);
    // Wardrobe mannequins: animals wearing outfits on the counter
    mannequin(6.5,1,-4.6,"cat","0,stand,90,91,,10,41");
    mannequin(7.6,1,-4.6,"fox","0,stand,85,,101,,108");
    // Entrance hall: aquarium and piano by the walls
    prop(-9,0,9,90,"furn_7","on",1);prop(9,0,8,-90,"furn_9","on",1);
 }
 void mannequin(double x,double y,double z,String kind,String outfit){
    Location l=h.at(0,y,0);l.setX(x);l.setZ(z);
    ItemStack it=new ItemStack(PAPER);var meta=it.getItemMeta();
    meta.setItemModel(new NamespacedKey("petcraft","pal_"+kind));
    var data=meta.getCustomModelDataComponent();data.setStrings(Arrays.asList(outfit.split(",",-1)));meta.setCustomModelDataComponent(data);it.setItemMeta(meta);
    ItemDisplay d=h.w.spawn(l,ItemDisplay.class,e->e.setPersistent(false));
    d.setItemStack(it);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
    var tr=d.getTransformation();tr.getScale().set(.7f);tr.getRightRotation().rotationY((float)Math.PI);d.setTransformation(tr);
    props.add(d);h.props.add(d);spinning.add(d);
 }
 final List<ItemDisplay> spinning=new ArrayList<>();

 // ------------------------------------------------------------------ carousel at the fair
 final List<ItemDisplay> riders=new ArrayList<>();
 static final double CX=84.5,CZ=10.5;
 void carousel(){
    // Platform, centre pole and canopy are blocks; the plush riders are props that circle.
    for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++){
        double d=Math.hypot(x,z);
        int stripe=(int)((Math.atan2(z,x)+Math.PI)/(Math.PI/6))%2;
        if(d<=5.3)b(84+x,0,10+z,d>4.5?CHERRY_SLAB:(x+z)%2==0?BIRCH_PLANKS:CHERRY_PLANKS);
        if(d<=5.3&&d>4.4)b(84+x,6,10+z,stripe==0?PINK_WOOL:WHITE_WOOL);
        if(d<=4.4)b(84+x,7,10+z,stripe==0?PINK_WOOL:WHITE_WOOL);
        if(d<=2.4)b(84+x,8,10+z,PINK_WOOL);
    }
    for(int y=1;y<=7;y++)b(84,y,10,y%3==0?GOLD_BLOCK:STRIPPED_CHERRY_LOG);
    b(84,9,10,PEARLESCENT_FROGLIGHT);b(84,10,10,GOLD_BLOCK);
    for(int i=0;i<12;i++){double a=i*Math.PI/6;b(84+(int)Math.round(Math.cos(a)*5),5,10+(int)Math.round(Math.sin(a)*5),i%2==0?OCHRE_FROGLIGHT:PEARLESCENT_FROGLIGHT);}
    String[] plush={"furn_97","furn_98","furn_99","furn_100","furn_101","furn_102","furn_103","furn_106"};
    for(int i=0;i<plush.length;i++){
        ItemDisplay d=prop(CX-.5,1,CZ-.5,0,plush[i],"on",1.9f);
        riders.add(d);
    }
 }
 void spin(){
    if(h.t%2!=0)return;
    for(int i=0;i<riders.size();i++){
        ItemDisplay d=riders.get(i);if(!d.isValid())continue;
        double a=h.t*.012+i*2*Math.PI/riders.size();
        double bob=.25*Math.sin(h.t*.08+i*1.7);
        Location l=new Location(h.w,CX+Math.cos(a)*3.3,101+.15+bob,CZ+Math.sin(a)*3.3,(float)Math.toDegrees(a)+180,0);
        d.setTeleportDuration(2);d.teleport(l);
    }
    for(ItemDisplay d:spinning){
        if(!d.isValid())continue;
        var tr=d.getTransformation();tr.getLeftRotation().rotationY((float)(h.t*.03));d.setInterpolationDelay(0);d.setInterpolationDuration(2);d.setTransformation(tr);
    }
 }

 // ------------------------------------------------------------------ biome ambience
 /** Gentle per-area particles around each explorer so every biome feels alive. */
 void ambience(Player p,Hop.Run r){
    if(r.flat||r.mirror||r.match!=null||h.t%4!=0)return;
    Location l=p.getLocation();
    int x=l.getBlockX(),z=l.getBlockZ();
    if(Wilds.shore(x,z)<0)return;
    boolean night=h.w.getTime()>12800&&h.w.getTime()<23200;
    int area=Wilds.hub(x,z)<0?-1:Wilds.area(x,z);
    var rnd=java.util.concurrent.ThreadLocalRandom.current();
    for(int i=0;i<3;i++){
        Location q=l.clone().add(rnd.nextDouble(-9,9),rnd.nextDouble(.3,5),rnd.nextDouble(-9,9));
        switch(area){
            case -1 -> {if(night)p.spawnParticle(Particle.FIREFLY,q,1,0,0,0,0);else if(i==0)p.spawnParticle(Particle.CHERRY_LEAVES,q.add(0,4,0),1,.5,.2,.5,0);}
            case 0 -> p.spawnParticle(night?Particle.FIREFLY:Particle.SPORE_BLOSSOM_AIR,q,1,0,0,0,0);
            case 1 -> p.spawnParticle(Particle.DUST,q,1,.1,.1,.1,0,new Particle.DustOptions(Color.fromRGB(0xffd36b),.9f));
            case 2 -> p.spawnParticle(i==0?Particle.SPORE_BLOSSOM_AIR:Particle.CRIMSON_SPORE,q,1,0,0,0,0);
            case 3 -> p.spawnParticle(i==0?Particle.END_ROD:Particle.DUST,q,1,0,.02,0,.004,i==0?null:new Particle.DustOptions(Color.fromRGB(0xc89bff),1.1f));
            case 4 -> p.spawnParticle(Particle.SNOWFLAKE,q.add(0,3,0),1,0,0,0,.01);
            case 5 -> p.spawnParticle(i==0?Particle.END_ROD:Particle.WITCH,q,1,0,0,0,.002);
            default -> p.spawnParticle(night?Particle.GLOW:Particle.CHERRY_LEAVES,q,1,0,0,0,0);
        }
    }
 }
}
