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

 // Shared coordinates for the secret book, its interaction and its subtle shimmer.
 static final int BOOK_X=-6, BOOK_Y=2, BOOK_Z=-8;
 void library(){
    // Retire only old book blocks in the reading alcove; keep the Great Tree's bark.
    for(int x=-12;x<=-4;x++)for(int z=-11;z<=-3;z++)for(int y=0;y<=11;y++){
        var p=h.w.getBlockAt(x,100+y,z);
        if(p.getType()==BOOKSHELF||p.getType()==CHISELED_BOOKSHELF)
            b(x,y,z,Math.hypot(x,z)>=trunk(y)-2.45?DARK_OAK_WOOD:AIR);
    }
    // Flush wall-to-wall L-shaped bookcase, built into the wooden wall.
    for(int x=-9;x<=-4;x++)for(int y=0;y<=4;y++){
        b(x,y,-9,DARK_OAK_WOOD);
        b(x,y,-8,y==0||y==4?STRIPPED_DARK_OAK_WOOD:x==-4?DARK_OAK_LOG:BOOKSHELF);
    }
    for(int z=-7;z<=-4;z++)for(int y=0;y<=4;y++){
        b(-10,y,z,DARK_OAK_WOOD);
        b(-9,y,z,y==0||y==4?STRIPPED_DARK_OAK_WOOD:z==-4?DARK_OAK_LOG:BOOKSHELF);
    }
    // The single special book is visible in an otherwise empty, matching shelf.
    data(BOOK_X,BOOK_Y,BOOK_Z,"minecraft:chiseled_bookshelf[facing=south]");
    var shelf=(org.bukkit.block.ChiseledBookshelf)h.w.getBlockAt(BOOK_X,100+BOOK_Y,BOOK_Z).getState();
    var book=new ItemStack(ENCHANTED_BOOK);var meta=book.getItemMeta();
    meta.setDisplayName("§6Rootbound Codex");meta.setLore(List.of("§7A secret sleeps beneath the roots."));book.setItemMeta(meta);
    shelf.getSnapshotInventory().clear();shelf.getSnapshotInventory().setItem(4,book);shelf.update(true,false);
    var block=h.w.getBlockAt(BOOK_X,100+BOOK_Y,BOOK_Z);
    var face=(org.bukkit.block.data.type.ChiseledBookshelf)block.getBlockData();
    face.setSlotOccupied(4,true);block.setBlockData(face,false);
 }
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
        else if(d>5.2)m=BIRCH_PLANKS;
        else m=DARK_OAK_PLANKS;
        b(x,-1,z,m);
    }
    // 3. Centrepiece: a young heartwood sapling in a round planter, ringed by benches facing out.
    for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++){
        double d=Math.hypot(x,z);if(d>4.6)continue;
        for(int y=0;y<=8;y++)b(x,y,z,AIR);
        if(d<=2.2)b(x,0,z,MOSS_BLOCK);
        else if(d<=3.2){b(x,0,z,STRIPPED_DARK_OAK_WOOD);}
    }
    for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)if(Math.hypot(x,z)<=2.2&&(x!=0||z!=0))b(x,1,z,(x+z)%2==0?MOSS_CARPET:FLOWERING_AZALEA);
    for(int y=1;y<=6;y++)b(0,y,0,CHERRY_LOG);
    for(int y=4;y<=8;y++)for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
        double d=Math.hypot(x,z)+Math.abs(y-6.2)*.92;
        int seed=Wilds.hash(x*13+y,z*7);
        if(d<3.7&&(d<3.05||seed%4!=0)&&!(x==0&&z==0&&y<=6))
            b(x,y,z,seed%6==0?FLOWERING_AZALEA_LEAVES:CHERRY_LEAVES);
    }
    for(int[] o:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){
        b(o[0],4,o[1],CHERRY_LOG);b(o[0]*2,5,o[1]*2,CHERRY_LOG);
    }
    for(int[] o:new int[][]{{2,2},{-2,2},{2,-2},{-2,-2},{3,0},{-3,0},{0,3},{0,-3}}){
        int x=o[0],z=o[1];
        for(int y=4;y<=7;y++)if(h.w.getBlockAt(x,100+y,z).getType().name().endsWith("_LEAVES")){
            if(h.w.getBlockAt(x,99+y,z).isEmpty()&&y>=5){
                data(x,y-1,z,"minecraft:cave_vines[berries=true]");
                if(y>=6&&h.w.getBlockAt(x,98+y,z).isEmpty()){
                    data(x,y-1,z,"minecraft:cave_vines_plant[berries=true]");
                    data(x,y-2,z,"minecraft:cave_vines[berries=true]");
                }
            }
            break;
        }
    }
    for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=8;y<=40;y++)if(h.w.getBlockAt(x,100+y,z).getType()==IRON_CHAIN||h.w.getBlockAt(x,100+y,z).getType()==LANTERN)b(x,y,z,AIR);
    // outward-facing benches on the diagonals, gaps on the four walkways
    for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++){
        double d=Math.hypot(x,z);if(d<3.6||d>4.5||Math.abs(x)<=1||Math.abs(z)<=1)continue;
        String face=Math.abs(x)>Math.abs(z)?(x>0?"west":"east"):(z>0?"north":"south");
        data(x,0,z,"minecraft:cherry_stairs[facing="+face+"]");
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
    // 6. North: a fireside lounge where the old lift arch stood.
    for(int x=-4;x<=4;x++)for(int z=-12;z<=-6;z++)for(int y=0;y<=6;y++)if(Math.hypot(x,z)<trunk(y)-2.4)b(x,y,z,AIR);
    for(int x=-1;x<=1;x++)b(x,-1,-6,BIRCH_PLANKS);
    for(int x=-2;x<=2;x++)for(int y=0;y<=4;y++){
        boolean edge=Math.abs(x)==2||y>=3;
        b(x,y,-12,edge?(y==4?POLISHED_DEEPSLATE:BRICKS):AIR);
        b(x,y,-13,BRICKS);
    }
    b(0,0,-12,CAMPFIRE);b(-1,0,-12,BRICKS);b(1,0,-12,BRICKS);
    for(int y=5;y<=9;y++)for(int x=-1;x<=1;x++)b(x,y,-12,BRICKS);
    for(int s2:new int[]{-1,1})data(s2*2,5,-12,"minecraft:lantern[hanging=false]");
    // 7. North-east: Maple's Wardrobe. A cherry counter, nothing stacked on the floor.
    for(int x=4;x<=9;x++)for(int z=-7;z<=-2;z++)for(int y=0;y<=7;y++)if(Math.hypot(x,z)<trunk(y)-2.5)b(x,y,z,AIR);
    for(int x=5;x<=8;x++)for(int z=-6;z<=-2;z++)for(int y=0;y<=7;y++)b(x,y,z,AIR);   // the old boutique footprint
    boutique();
    // 8. North-west: a fitted reading nook, with no freestanding book wall.
    for(int x=-8;x<=-4;x++)for(int z=-7;z<=-1;z++)for(int y=0;y<=4;y++)
        if(Math.hypot(x,z)<trunk(y)-2.45)b(x,y,z,AIR);
    library();
    // 9. South-west: the Daily Bunny on a medallion rug, no gold floor or arch.
    for(int x=-9;x<=-3;x++)for(int z=1;z<=7;z++)for(int y=0;y<=4;y++)if(Math.hypot(x,z)<trunk(y)-2.5)b(x,y,z,AIR);
    // East passage to the arcade: one wood, warm lamps, planters.
    for(int x=9;x<=17;x++){
        for(int z=-2;z<=2;z++)b(x,-1,z,Math.abs(z)==2?STRIPPED_DARK_OAK_WOOD:BIRCH_PLANKS);
        for(int z=-1;z<=1;z++)for(int y=0;y<=2;y++){
            Material m=h.w.getBlockAt(x,100+y,z).getType();
            if(m.name().startsWith("POTTED_")||m==FLOWER_POT||m==AZALEA||m==FLOWERING_AZALEA)b(x,y,z,AIR);
        }
        for(int z:new int[]{-3,3}){
            for(int y=0;y<=4;y++)b(x,y,z,x%4==1?STRIPPED_DARK_OAK_LOG:DARK_OAK_PLANKS);
            if(x%4==3){b(x,2,z,OCHRE_FROGLIGHT);b(x,0,z/3*2,POTTED_FERN);b(x,1,z/3*2,AIR);}
            else if(x%4!=1)b(x,0,z/3*2,AIR);
        }
    }
    for(int s2:new int[]{-1,1})for(int j=0;j<5;j++)for(int y=4;y<=7;y++)b(s2*(j+3),y,3,AIR);
    // 10. South-east café and the entrance: open parquet, props only.
    for(int x=3;x<=10;x++)for(int z=1;z<=8;z++)for(int y=0;y<=3;y++)if(Math.hypot(x,z)<trunk(y)-2.5&&Math.hypot(x,z)>3.4)b(x,y,z,AIR);
    // The fixtures are collectibles, not light-emitting blocks. Give each
    // seating nook soft warm visibility without putting glowing blocks in the walking lanes.
    for(int[] pool:new int[][]{{-7,2,-4},{6,2,-4},{-6,2,4},{6,2,4},{0,2,-8},{-8,2,8},{9,2,8},{0,3,9}}){
        int x=pool[0],y=pool[1],z=pool[2];
        if(h.w.getBlockAt(x,100+y,z).isEmpty())data(x,y,z,"minecraft:light[level=13]");
    }

 }

 /** Maple's Boutique: a cherry checker floor, a lit display wall with a mirror, Maple on her counter,
  *  two mannequins on plinths, a hat pedestal and a clothing rack. Everything stands against the walls
  *  so the middle stays open for the shop wheel. */
 void boutique(){
    for(int x=4;x<=9;x++)for(int z=-7;z<=-2;z++)b(x,-1,z,x==4||x==9||z==-2?STRIPPED_CHERRY_WOOD:(x+z)%2==0?CHERRY_PLANKS:STRIPPED_BIRCH_WOOD);
    // display wall with two glowing niches and a mirror in the middle
    for(int x=4;x<=9;x++)for(int y=0;y<=4;y++){
        boolean niche=(x==5||x==8)&&(y==1||y==2),mirror=(x==6||x==7)&&y>=1&&y<=3;
        b(x,y,-7,niche?AIR:mirror?LIGHT_BLUE_STAINED_GLASS:y==0||y==4?DARK_OAK_PLANKS:STRIPPED_CHERRY_WOOD);
        if(niche)b(x,y,-8,PEARLESCENT_FROGLIGHT);
        if(mirror)b(x,y,-8,QUARTZ_BLOCK);
    }
    for(int x=4;x<=9;x++)data(x,5,-7,"minecraft:cherry_slab[type=bottom,waterlogged=false]");
    // Maple's counter
    for(int x=5;x<=8;x++)b(x,0,-6,x==5||x==8?CHISELED_QUARTZ_BLOCK:STRIPPED_CHERRY_WOOD);
    for(int x=5;x<=8;x++)data(x,1,-6,"minecraft:pink_carpet");
    // plinths in the back corners, hat pedestal left, clothing rack right
    for(int x:new int[]{4,9}){b(x,0,-6,QUARTZ_PILLAR);data(x,1,-6,"minecraft:white_carpet");}
    b(4,0,-4,CHISELED_QUARTZ_BLOCK);data(4,1,-4,"minecraft:light_blue_carpet");
    for(int z:new int[]{-5,-3})for(int y=0;y<=2;y++)data(9,y,z,"minecraft:dark_oak_fence[east=false,north=false,south=false,waterlogged=false,west=false]");
    data(9,2,-4,"minecraft:iron_chain[axis=z]");
    b(4,0,-3,FLOWER_POT);data(4,0,-3,"minecraft:potted_pink_tulip");
    for(int x:new int[]{5,8})data(x,4,-5,"minecraft:light[level=15,waterlogged=false]");
 }
 // ------------------------------------------------------------------ furniture props
 final List<Display> props=new ArrayList<>();
 ItemDisplay prop(double x,double y,double z,float yaw,String model,String state,float scale){
    Location l=h.at(x,y,z);l.setX(x+.5);l.setZ(z+.5);l.setYaw(yaw);
    ItemStack it=new ItemStack(PAPER);var meta=it.getItemMeta();
    meta.setItemModel(new NamespacedKey("petcraft",model));
    var data=meta.getCustomModelDataComponent();data.setStrings(Arrays.asList(state.split(",",-1)));meta.setCustomModelDataComponent(data);it.setItemMeta(meta);
    ItemDisplay d=h.w.spawn(l,ItemDisplay.class,e->{e.setPersistent(false);e.setVisibleByDefault(false);});
    d.setItemStack(it);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
    var tr=d.getTransformation();tr.getTranslation().set(0f,model.startsWith("furn_")?.5f*scale:0f,0f);tr.getScale().set(scale);
    tr.getRightRotation().rotationY((float)Math.PI);d.setTransformation(tr);d.setViewRange(.8f);
    if(Math.hypot(x,z)<13&&y<4&&y>=0)d.setBrightness(new Display.Brightness(11,11));
    props.add(d);h.props.add(d);h.trackPackModel(d,null);return d;
 }
 /** yaw 0 faces +z (south). */
 void decor(){
    // Warm sconces between the doorways all around the hall
    for(int k=0;k<8;k++){
        double a=Math.toRadians(22.5+k*45),rr=trunk(2)-3.0;
        double x=Math.cos(a)*rr,z=Math.sin(a)*rr;
        prop(Math.round(x),1.6,Math.round(z),(float)Math.toDegrees(Math.atan2(x,-z)),"furn_119","on",1);
    }
    // Fireside lounge
    prop(0,0,-9,0,"furn_63","on",4);
    prop(-1.7,0,-8.6,-90,"furn_13","on",1);prop(1.7,0,-8.6,90,"furn_13","on",1);prop(0,0,-9,0,"furn_30","on",1);
    // Reading nook: a rug, an armchair pair, a lamp and a story corner
    prop(-6.5,0,-4.5,0,"furn_66","on",4);
    prop(-7.5,0,-3.9,35,"furn_15","on",1);prop(-5.2,0,-3.9,-35,"furn_18","on",1);
    prop(-6.4,0,-3.4,0,"furn_116","on",1);prop(-4.5,0,-6,0,"furn_50","on",1);
    // Maple's Boutique: rug, two showcase mannequins, a hat pedestal, niches and a clothing rack
    prop(6,0,-3.5,0,"furn_65","on",3);
    showcase.clear();
    showcase.add(mannequin(4.5,1.06,-5.5,"cat","0,stand,90,91,,10,41"));
    showcase.add(mannequin(9.5,1.06,-5.5,"fox","0,stand,85,,101,,108"));
    for(double[] n:new double[][]{{5.5,1.55,-6.55},{8.5,1.55,-6.55},{4.5,1.35,-3.5}}){
        ItemDisplay d=prop(n[0]-.5,n[1]-.25,n[2]-.5,0,"icon_0","on",1.05f);d.setBrightness(new Display.Brightness(15,15));spinning.add(d);showcase.add(d);
    }
    for(int k=0;k<3;k++){
        ItemStack coat=new ItemStack(LEATHER_CHESTPLATE);var cm=(org.bukkit.inventory.meta.LeatherArmorMeta)coat.getItemMeta();
        cm.setColor(new Color[]{Color.fromRGB(240,130,170),Color.fromRGB(120,190,240),Color.fromRGB(250,220,120)}[k]);coat.setItemMeta(cm);
        Location l=h.at(9,1.25,-4.6+k*.6);l.setYaw(90);
        ItemDisplay d=h.w.spawn(l,ItemDisplay.class,e->{e.setPersistent(false);});d.setItemStack(coat);
        var tr=d.getTransformation();tr.getScale().set(.62f);d.setTransformation(tr);props.add(d);h.props.add(d);
    }
    for(int k=0;k<5;k++){
        TextDisplay t=h.w.spawn(h.at(new double[]{4,9,5,8,4}[k],new double[]{2.65,2.65,3.05,3.05,2.1}[k],new double[]{-6,-6,-6.4,-6.4,-4}[k]),TextDisplay.class,e->{e.setPersistent(false);});
        t.setBillboard(Display.Billboard.CENTER);t.setBackgroundColor(Color.fromARGB(220,30,18,32));t.setShadowed(true);
        var tr=t.getTransformation();tr.getScale().set(.42f);t.setTransformation(tr);t.setBrightness(new Display.Brightness(15,15));
        showLabels.add(t);h.props.add(t);
    }
    for(Interaction i:buyBoxes.keySet())i.remove();buyBoxes.clear();
    double[][] boxes={{4.5,1.05,-5.5,.9,1.3},{9.5,1.05,-5.5,.9,1.3},{5.5,1,-6.5,.9,1.1},{8.5,1,-6.5,.9,1.1},{4.5,1.05,-3.5,.9,.9}};
    for(int k=0;k<boxes.length;k++){
        double[] b=boxes[k];int spot=k;
        Interaction box=h.w.spawn(new Location(h.w,b[0],100+b[1],b[2]),Interaction.class,e->{e.setPersistent(false);});
        box.setInteractionWidth((float)b[3]);box.setInteractionHeight((float)b[4]);buyBoxes.put(box,spot);h.props.add(box);
    }
    refreshShowcase();
    // Daily Bunny: medallion rug and two bonsai
    prop(-6,0,4,0,"furn_62","on",4);
    prop(-8,0,4,90,"furn_117","on",.85f);prop(-4,0,4,-90,"furn_117","on",.85f);
    // Café corner: rug, table for two, cake on the counter
    prop(6.5,0,4.5,0,"furn_60","on",4);
    prop(6,0,4,0,"furn_4","on",1);prop(5,0,5,135,"furn_12","on",1);prop(7,0,5,-135,"furn_16","on",1);
    prop(8.5,0,2,-90,"furn_10","on",1);prop(8.5,1,2,-90,"furn_115","on",1);
    // Around the fountain: two plush friends and planters
    // Preserve both cross-aisles rather than scattering decorative plushies in the path.
    // Keep the east/west passages clear; decorative trees belong in the corner alcoves.
    prop(-4,0,10,45,"furn_57","on",1);prop(4,0,10,-45,"furn_57","on",1);
    // Entrance hall: aquarium and piano by the walls
    prop(-8,0,8,-90,"furn_7","on",1);prop(9,0,8,90,"furn_9","on",1);
 }
 /** Soft steam curling up from the tea table's two mugs and the teapot. */
 void steam(Player p,Location base,float yaw){
    double a=Math.toRadians(yaw);
    for(double[] o:new double[][]{{-.2,.12},{.2,-.1},{.13,.22}}){
        double x=o[0]*Math.cos(a)-o[1]*Math.sin(a),z=o[0]*Math.sin(a)+o[1]*Math.cos(a);
        p.spawnParticle(Particle.WHITE_SMOKE,base.clone().add(x,.78,z),1,.01,.02,.01,.004);
    }
 }
 // ------------------------------------------------------------------ the park around the Great Tree
 static final Set<Material> NATURAL=EnumSet.of(AIR,SHORT_GRASS,TALL_GRASS,FERN,LARGE_FERN,DANDELION,POPPY,OXEYE_DAISY,CORNFLOWER,AZURE_BLUET,
    ALLIUM,PINK_TULIP,ORANGE_TULIP,WHITE_TULIP,BLUE_ORCHID,LILY_OF_THE_VALLEY,PINK_PETALS,MOSS_CARPET,GRASS_BLOCK,DIRT,COARSE_DIRT,ROOTED_DIRT,MOSS_BLOCK,
    WILDFLOWERS,LEAF_LITTER,BUSH,FIREFLY_BUSH,SHORT_DRY_GRASS,TALL_DRY_GRASS);
 /** Fill the open meadow between the plaza, the games and the groves with a planted park:
  *  round trees, blossoms, birches, bushes, flower beds and lamp posts. Only where it is truly empty. */
 void park(){
    int planted=0;
    for(int gx=-100;gx<=136;gx+=6)for(int gz=-70;gz<=94;gz+=6){
        int n=Wilds.hash(gx*3+7,gz*5-1);
        int x=gx+n%5-2,z=gz+(n/5)%5-2;
        if(Math.hypot(x,z)<30||Wilds.road(x,z)||Wilds.roadGap(x,z)<4)continue;
        if(FunPark.reserved(x,z))continue;   // keep trees off the fair, Mega Pinball and café grounds
        int y=h.w.getHighestBlockYAt(x,z);
        var ground=h.w.getBlockAt(x,y,z);
        while(y>95&&NATURAL.contains(ground.getType())&&ground.getType()!=GRASS_BLOCK&&ground.getType()!=MOSS_BLOCK&&ground.getType()!=DIRT){y--;ground=h.w.getBlockAt(x,y,z);}
        if(y<99||y>106||ground.getType()!=GRASS_BLOCK)continue;
        int kind=n%11,need=kind<6?3:kind<9?2:1;
        if(!clear(x,y,z,need+2,kind<6?10:5))continue;
        switch(kind){
            case 0,1 -> roundTree(x,y,z,n,OAK_LOG,OAK_LEAVES,AZALEA_LEAVES);
            case 2 -> roundTree(x,y,z,n,BIRCH_LOG,BIRCH_LEAVES,FLOWERING_AZALEA_LEAVES);
            case 3,4 -> roundTree(x,y,z,n,CHERRY_LOG,CHERRY_LEAVES,FLOWERING_AZALEA_LEAVES);
            case 5 -> roundTree(x,y,z,n,DARK_OAK_LOG,DARK_OAK_LEAVES,OAK_LEAVES);
            case 6,7 -> {for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)if(Math.abs(dx)+Math.abs(dz)<2||n%3==0)put(x+dx,y+1,z+dz,n%2==0?FLOWERING_AZALEA_LEAVES:AZALEA_LEAVES);}
            case 8 -> {for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)if(dx*dx+dz*dz<=5&&NATURAL.contains(h.w.getBlockAt(x+dx,y+1,z+dz).getType()))
                        put(x+dx,y+1,z+dz,new Material[]{POPPY,DANDELION,CORNFLOWER,PINK_TULIP,ALLIUM,OXEYE_DAISY}[Wilds.hash(x+dx,z+dz)%6]);}
            default -> {put(x,y+1,z,DARK_OAK_FENCE);put(x,y+2,z,DARK_OAK_FENCE);put(x,y+3,z,LANTERN);}
        }
        planted++;
    }
    h.getLogger().info("Park planted "+planted+" features");
 }
 void put(int x,int y,int z,Material m){h.w.getBlockAt(x,y,z).setType(m,false);}
 boolean clear(int x,int y,int z,int r,int up){
    for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++)for(int dy=-1;dy<=up;dy++){
        Material m=h.w.getBlockAt(x+dx,y+dy,z+dz).getType();
        if(dy<=0){if(!NATURAL.contains(m)&&m!=STONE&&m!=GRAVEL&&m!=SAND)return false;}
        else if(!NATURAL.contains(m)||m==GRASS_BLOCK&&dy>1)return false;
    }
    return true;
 }
 void roundTree(int x,int y,int z,int n,Material log,Material leaves,Material accent){
    int hgt=4+n%3;
    for(int k=1;k<=hgt;k++)put(x,y+k,z,log);
    double r=2.2+(n%3)*.4;int cy=y+hgt;
    for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)for(int dy=-1;dy<=3;dy++){
        double d=Math.sqrt(dx*dx+dz*dz+(dy-.6)*(dy-.6)*1.6);
        int q=Wilds.hash(x+dx*13,z+dz*7+dy);
        if(d<=r&&!(dx==0&&dz==0&&dy<1)&&(d<r-.6||q%4!=0)&&h.w.getBlockAt(x+dx,cy+dy,z+dz).getType()==AIR)
            put(x+dx,cy+dy,z+dz,q%5==0?accent:leaves);
    }
    for(int[] o:new int[][]{{2,0},{-2,0},{0,2},{0,-2}}){
        int xx=x+o[0],zz=z+o[1];
        for(int yy=cy-1;yy<=cy+2;yy++)if(h.w.getBlockAt(xx,yy,zz).getType().name().endsWith("_LEAVES")){
            var below=h.w.getBlockAt(xx,yy-1,zz);
            if(below.isEmpty()&&yy-1>=y+3)below.setBlockData(Bukkit.createBlockData("minecraft:cave_vines[berries=true]"),false);
            break;
        }
    }
    for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)if((dx!=0||dz!=0)&&Wilds.hash(x+dx,z+dz)%3==0&&h.w.getBlockAt(x+dx,y+1,z+dz).getType()==AIR)
        put(x+dx,y+1,z+dz,leaves==CHERRY_LEAVES?PINK_PETALS:SHORT_GRASS);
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
 final List<ItemDisplay> showcase=new ArrayList<>();final List<TextDisplay> showLabels=new ArrayList<>();
 final Map<Interaction,Integer> buyBoxes=new HashMap<>();
 final List<List<Integer>> spotItems=new ArrayList<>(List.of(new ArrayList<>(),new ArrayList<>(),new ArrayList<>(),new ArrayList<>(),new ArrayList<>()));
 final Map<UUID,int[]> pending=new HashMap<>();
 /** Quick buy: right-click a mannequin or display in the boutique to buy what it shows (click twice to confirm). */
 boolean quickBuy(Player p,Entity e){
    Integer spot=e instanceof Interaction i?buyBoxes.get(i):null;if(spot==null)return false;
    Hop.Run r=h.users.get(p);if(r==null)return true;
    if(!h.dressed.contains(p.getUniqueId())){h.toast(p,"Accept the Grove pack for outfits");return true;}
    List<Integer> look=spotItems.get(spot),need=new ArrayList<>();
    for(int n:look)if(!h.closet.own(p,r,n))need.add(n);
    if(look.isEmpty())return true;
    if(need.isEmpty()){
        java.math.BigInteger wear=h.worn(p);
        for(int n:look)if(!wear.testBit(n))wear=Hop.toggle(wear,n);
        h.put(p,"outfit38",wear.toString(16));h.saveConfig();h.pet(p,r);
        h.toast(p,"§aYou own this • wearing it now");p.playSound(p.getLocation(),Sound.ITEM_ARMOR_EQUIP_LEATHER,.7f,1.2f);return true;
    }
    int cost=0;for(int n:need){String why=h.closet.lock(p,r,n);if(why!=null){h.toast(p,why.replaceAll("§.","")+" • "+Hop.styles[n]);p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BASS,.5f,.8f);return true;}cost+=Hop.prices[n];}
    if(h.stat(p,"acorns")<cost){h.toast(p,"§cNeed ◆ "+cost+" • you have ◆ "+h.stat(p,"acorns"));p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_BASS,.5f,.8f);return true;}
    int[] wait=pending.get(p.getUniqueId());
    if(wait==null||wait[0]!=spot||wait[1]<h.t){
        pending.put(p.getUniqueId(),new int[]{spot,h.t+80});
        List<String> names=new ArrayList<>();for(int n:need)names.add(Hop.styles[n]);
        h.toast(p,"§6Click again to buy "+String.join(", ",names)+" for ◆ "+cost);
        p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,.5f,1.4f);return true;
    }
    pending.remove(p.getUniqueId());
    for(int n:need)h.closet.buy(p,n);
    java.math.BigInteger wear=h.worn(p);for(int n:look)if(!wear.testBit(n))wear=Hop.toggle(wear,n);
    h.put(p,"outfit38",wear.toString(16));h.saveConfig();h.pet(p,r);
    p.sendTitle("","§aBought & wearing • ◆ "+cost,3,40,8);
    p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.6f,1.5f);
    p.spawnParticle(Particle.HAPPY_VILLAGER,p.getLocation().add(0,1,0),16,.4,.5,.4,0);
    return true;
 }
 /** Every so often the mannequins and pedestals show a new set of pieces you can buy, with names and prices. */
 void refreshShowcase(){
    if(showcase.size()<5||showLabels.size()<5)return;
    Random rng=new Random(h.t/600*31L+7);
    List<Integer> forSale=new ArrayList<>();
    for(int i=0;i<Hop.styles.length;i++)if(Hop.prices[i]>0&&Hop.category[i]!=5)forSale.add(i);
    String[] kinds={"cat","fox","rabbit","frog","pig","wolf","chicken"};
    for(int m=0;m<2;m++){
        String[] slots={"0","stand","","","","",""};List<String> names=new ArrayList<>();int cost=0;spotItems.get(m).clear();
        for(int c=0;c<5;c++){
            if(c>0&&rng.nextInt(3)==0)continue;
            List<Integer> pool=new ArrayList<>();for(int i:forSale)if(Hop.category[i]==c)pool.add(i);
            if(pool.isEmpty())continue;int pick=pool.get(rng.nextInt(pool.size()));slots[2+c]=String.valueOf(pick);names.add(Hop.styles[pick]);cost+=Hop.prices[pick];spotItems.get(m).add(pick);
        }
        ItemDisplay d=showcase.get(m);ItemStack it=d.getItemStack();var meta=it.getItemMeta();
        meta.setItemModel(new NamespacedKey("petcraft","pal_"+kinds[rng.nextInt(kinds.length)]));
        var cmd=meta.getCustomModelDataComponent();cmd.setStrings(Arrays.asList(slots));meta.setCustomModelDataComponent(cmd);it.setItemMeta(meta);d.setItemStack(it);
        showLabels.get(m).setText("§d§lNew look\n§f"+String.join("\n§f",names)+"\n§6◆ "+cost+"\n§a▶ Right-click to buy");
    }
    for(int k=0;k<3;k++){
        int pick=forSale.get(rng.nextInt(forSale.size()));
        ItemDisplay d=showcase.get(2+k);ItemStack it=d.getItemStack();var meta=it.getItemMeta();
        meta.setItemModel(new NamespacedKey("petcraft","icon_"+pick));it.setItemMeta(meta);d.setItemStack(it);
        spotItems.get(2+k).clear();spotItems.get(2+k).add(pick);
        showLabels.get(2+k).setText("§f"+Hop.styles[pick]+"\n§6◆ "+Hop.prices[pick]+"\n§a▶ Right-click");
    }
 }
 ItemDisplay mannequin(double x,double y,double z,String kind,String outfit){
    Location l=h.at(0,y,0);l.setX(x);l.setZ(z);
    ItemStack it=new ItemStack(PAPER);var meta=it.getItemMeta();
    meta.setItemModel(new NamespacedKey("petcraft","pal_"+kind));
    var data=meta.getCustomModelDataComponent();data.setStrings(Arrays.asList(outfit.split(",",-1)));meta.setCustomModelDataComponent(data);it.setItemMeta(meta);
    ItemDisplay d=h.w.spawn(l,ItemDisplay.class,e->{e.setPersistent(false);e.setVisibleByDefault(false);});
    d.setItemStack(it);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
    var tr=d.getTransformation();tr.getScale().set(.7f);tr.getRightRotation().rotationY((float)Math.PI);d.setTransformation(tr);
    props.add(d);h.props.add(d);spinning.add(d);h.trackPackModel(d,null);return d;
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
    if(h.t%600==0)refreshShowcase();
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
    if(h.t%8==0&&Math.abs(x-6)<12&&Math.abs(z-4)<12&&l.getY()<106)steam(p,h.at(6.5,0,4.5),0);
    if(Math.abs(x+6)<8&&Math.abs(z+5)<8&&l.getY()<105)p.spawnParticle(Particle.ENCHANT,h.at(BOOK_X,BOOK_Y+.5,BOOK_Z+.6),6,.3,.3,.1,.4);   // the secret book shimmers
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


