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
    // 2. Floor: one calm parquet. Birch field, thin cherry inlay along sixteen petals, dark rim, calcite medallion.
    for(int x=-15;x<=15;x++)for(int z=-15;z<=15;z++){
        double d=Math.hypot(x,z);if(d>trunk(0)-2.2)continue;
        double a=(Math.atan2(z,x)+Math.PI)/(Math.PI/4);
        double edge=Math.abs(a-Math.round(a))*Math.PI/4*d;      // distance to the nearest of eight seams, in blocks
        Material m;
        if(d>12.4)m=DARK_OAK_PLANKS;
        else if(d>11.6)m=STRIPPED_DARK_OAK_WOOD;
        else if(d>5.2)m=edge<.45&&d>6?STRIPPED_CHERRY_WOOD:BIRCH_PLANKS;
        else if(d>4.4)m=CALCITE;
        else m=d>3.4?POLISHED_DIORITE:PRISMARINE_BRICKS;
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
    // 5. Glow-berry vines around the bark wall.
    for(int i=0;i<28;i++){
        double a=i*2*Math.PI/28;
        double rr=trunk(6)-2.6;
        int x=(int)Math.round(Math.cos(a)*rr),z=(int)Math.round(Math.sin(a)*rr);
        if(!h.w.getBlockAt(x,108,z).isEmpty())continue;
        int len=2+Wilds.hash(x,z)%3;
        for(int k=0;k<len;k++)data(x,8-k,z,k==len-1?"minecraft:cave_vines[berries=true]":"minecraft:cave_vines_plant[berries="+((k+i)%2==0)+"]");
    }
    // 6. North: the Rooms lift in copper. The old terrace posts beside it are gone.
    for(int x=-2;x<=2;x++)for(int y=0;y<=4;y++)if(Math.abs(x)==2||y==4)b(x,y,-7,y==4?CHISELED_COPPER:WAXED_CUT_COPPER);
    b(0,2,-7,AIR);b(0,3,-7,WAXED_COPPER_GRATE);b(-1,3,-7,WAXED_COPPER_GRATE);b(1,3,-7,WAXED_COPPER_GRATE);
    for(int x=-1;x<=1;x++)b(x,-1,-6,WAXED_CUT_COPPER);
    for(int s:new int[]{-1,1})for(int y=0;y<=4;y++){b(4*s,y,-6,AIR);b(3*s,y,-6,AIR);}
    // 7. North-east: Maple's Wardrobe. A cherry counter, nothing stacked on the floor.
    for(int x=4;x<=9;x++)for(int z=-7;z<=-2;z++)for(int y=0;y<=7;y++)if(Math.hypot(x,z)<trunk(y)-2.5)b(x,y,z,AIR);
    for(int x=5;x<=8;x++)for(int z=-6;z<=-2;z++)for(int y=0;y<=7;y++)b(x,y,z,AIR);   // the old boutique footprint
    for(int x=5;x<=8;x++)b(x,0,-3,x==5||x==8?CHISELED_QUARTZ_BLOCK:STRIPPED_CHERRY_WOOD);
    // 8. North-west: reading nook. The middle shelf (-6,2,-5) is the secret Sanctuary book.
    for(int x=-9;x<=-4;x++)for(int z=-4;z<=-1;z++)for(int y=0;y<=4;y++)b(x,y,z,AIR);
    for(int x=-8;x<=-5;x++){for(int y=0;y<=3;y++)b(x,y,-5,y==3?CHERRY_SLAB:BOOKSHELF);}
    b(-6,2,-5,CHISELED_BOOKSHELF);
    // 9. South-west: the Daily Bunny on a quartz plinth, no gold floor or arch.
    for(int x=-9;x<=-3;x++)for(int z=1;z<=7;z++)for(int y=0;y<=4;y++)if(Math.hypot(x,z)<trunk(y)-2.5)b(x,y,z,AIR);
    // East passage to the arcade: one wood, warm lamps, planters.
    for(int x=9;x<=17;x++){
        for(int z=-2;z<=2;z++)b(x,-1,z,Math.abs(z)==2?STRIPPED_DARK_OAK_WOOD:BIRCH_PLANKS);
        for(int z:new int[]{-3,3}){
            for(int y=0;y<=4;y++)b(x,y,z,x%4==1?STRIPPED_DARK_OAK_LOG:DARK_OAK_PLANKS);
            if(x%4==3){b(x,2,z,OCHRE_FROGLIGHT);b(x,0,z/3*2,POTTED_FERN);b(x,1,z/3*2,AIR);}
            else if(x%4!=1)b(x,0,z/3*2,AIR);
        }
    }
    for(int s2:new int[]{-1,1})for(int j=0;j<5;j++)for(int y=4;y<=7;y++)b(s2*(j+3),y,3,AIR);
    // 10. South-east café and the entrance: open parquet, props only.
    for(int x=3;x<=10;x++)for(int z=1;z<=8;z++)for(int y=0;y<=3;y++)if(Math.hypot(x,z)<trunk(y)-2.5&&Math.hypot(x,z)>3.4)b(x,y,z,AIR);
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
    // Reading nook: a rug, an armchair pair, a lamp and a story corner
    prop(-6.5,0,-2.5,0,"furn_66","on",4);
    prop(-8,0,-2,35,"furn_15","on",1);prop(-5,0,-2,-35,"furn_18","on",1);
    prop(-6.5,0,-1,0,"furn_116","on",1);prop(-9,0,-4,0,"furn_50","on",1);
    // Maple's Wardrobe: vanity, drawers and a rug
    prop(6.5,0,-4.5,0,"furn_65","on",4);
    prop(8,0,-6,0,"furn_35","on",1);prop(5,0,-6,0,"furn_41","on",1);
    mannequin(6.2,1,-2.6,"cat","0,stand,90,91,,10,41");
    mannequin(7.4,1,-2.6,"fox","0,stand,85,,101,,108");
    // Daily Bunny: medallion rug and two bonsai
    prop(-6,0,4,0,"furn_62","on",4);
    prop(-8,0,6,45,"furn_117","on",1);prop(-4,0,6,-45,"furn_117","on",1);
    // Café corner: rug, table for two, cake on the counter
    prop(6.5,0,4.5,0,"furn_85","on",4);
    prop(6,0,4,0,"furn_4","on",1);prop(5,0,5,135,"furn_12","on",1);prop(7,0,5,-135,"furn_16","on",1);
    prop(8.5,0,2,-90,"furn_10","on",1);prop(8.5,1,2,-90,"furn_115","on",1);
    // Around the fountain: two plush friends and planters
    prop(-3,0,-4,30,"furn_97","on",1);prop(3,0,-4,-30,"furn_99","on",1);
    prop(-10,0,0,90,"furn_57","on",1);prop(10,0,0,-90,"furn_56","on",1);
    // Entrance hall: aquarium and piano by the walls
    prop(-9,0,9,90,"furn_7","on",1);prop(9,0,8,-90,"furn_9","on",1);
 }
 // ------------------------------------------------------------------ sanctuary spirits
 final List<Display> orbs=new ArrayList<>();final List<GlowSquid> squids=new ArrayList<>();
 void sanctuarySpirits(){
    Material[] glass={MAGENTA_STAINED_GLASS,CYAN_STAINED_GLASS,YELLOW_STAINED_GLASS,LIME_STAINED_GLASS,PINK_STAINED_GLASS,LIGHT_BLUE_STAINED_GLASS};
    Color[] glow={Color.FUCHSIA,Color.AQUA,Color.YELLOW,Color.LIME,Color.fromRGB(0xff9ad5),Color.fromRGB(0x9ad5ff)};
    for(int i=0;i<18;i++){
        int k=i;
        ItemDisplay d=h.w.spawn(h.at(0,-20,0),ItemDisplay.class,e->{
            e.setPersistent(false);e.setItemStack(new ItemStack(glass[k%6]));e.setBrightness(new Display.Brightness(15,15));
            e.setGlowing(true);e.setGlowColorOverride(glow[k%6]);e.setTeleportDuration(3);e.setViewRange(.6f);
            var tr=e.getTransformation();tr.getScale().set(.22f+(k%3)*.08f);e.setTransformation(tr);
        });
        orbs.add(d);h.props.add(d);
    }
    for(int i=0;i<3;i++){var q=h.actor(h.at(0,-18,0),GlowSquid.class,.8);squids.add(q);h.props.add(q);}
 }
 /** Orbs orbit the world-root on tilted rings; squids drift through the air like slow comets. */
 void sanctuaryTick(){
    if(orbs.isEmpty()||h.t%2!=0)return;
    boolean near=false;
    for(Player p:h.users.keySet())if(p.getWorld()==h.w&&p.getLocation().getY()<90&&Math.abs(p.getLocation().getX())<20&&Math.abs(p.getLocation().getZ())<20){near=true;
        if(h.t%6==0){
            p.spawnParticle(Particle.END_ROD,h.at(0,-24,0).add(Math.sin(h.t*.07)*3,0,Math.cos(h.t*.07)*3),2,.2,.1,.2,.03);
            p.spawnParticle(Particle.SPORE_BLOSSOM_AIR,h.at(0,-18,0),6,8,3,8,0);
            p.spawnParticle(Particle.GLOW,h.at(0,-24,0),4,9,.5,9,0);
        }
    }
    if(!near)return;
    double t=h.t*.02;
    for(int i=0;i<orbs.size();i++){
        double ring=4+(i%3)*2.3,speed=(i%2==0?1:-1)*(1+(i%3)*.35),a=t*speed+i*2*Math.PI/orbs.size(),tilt=.35*Math.sin(i);
        double y=-19+(i%3)*1.8+Math.sin(a*2+i)*1.2+Math.cos(a)*ring*tilt;
        Location l=h.at(0,y,0).add(Math.cos(a)*ring,0,Math.sin(a)*ring);l.setYaw((float)(h.t*4+i*20));
        orbs.get(i).teleport(l);
    }
    for(int i=0;i<squids.size();i++){
        double a=t*.6+i*2.1,rr=8.5;
        Location l=h.at(0,-17.5+Math.sin(t+i)*1.5,0).add(Math.cos(a)*rr,0,Math.sin(a)*rr);
        l.setYaw((float)Math.toDegrees(-a)+180);squids.get(i).teleport(l);
    }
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
    if(Math.abs(x+6)<8&&Math.abs(z+5)<8&&l.getY()<105)p.spawnParticle(Particle.ENCHANT,h.at(-6,2.5,-4.4),6,.3,.3,.1,.4);   // the secret book shimmers
    if(l.getY()<92){                                                       // the Undercroft: drifting dust and glow
        p.spawnParticle(Particle.WHITE_ASH,l.clone().add(0,1.5,0),4,5,2,5,0);
        if(h.t%12==0)p.spawnParticle(Particle.GLOW,l.clone().add(0,1,0),2,4,1.5,4,0);
        return;
    }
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
