package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.boss.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import static org.bukkit.Material.*;

/** Moonbean Café, just east of the Great Tree on the way to the fair.
 *  A cosy cabin with a fireplace, rain on the windows and a sleepy café cat. Bean the barista makes drinks
 *  (each one floats beside you, steaming; left-click to sip, clink mugs with friends for cheers). The music box
 *  plays lo-fi only for people inside; right-click it to queue the next song, and the boss bar shows what's playing
 *  and what's next. Sit and chill: every minute seated inside earns cozy Acorns (more with company). A stamp card
 *  rewards regulars. */
final class Cafe {
 final Hop h;
 Cafe(Hop h){this.h=h;}
 static final int X0=21,X1=39,Z0=-27,Z1=-11;           // walls
 static final int JX=37,JZ=-25;                        // music box
 // ------------------------------------------------------------ songs
 /** A lo-fi tune: 8-bar A and B progressions (root semitone + chord type per bar) played A A B A,
  *  a motif melody built from the seed, a groove (0 lo-fi hip hop, 1 bossa nova, 2 slow jazz waltz). */
 record Song(String name,int step,int[] a,int[] b,long seed,Sound lead,Sound comp,int groove){}
 static final int[][] CHORD={{0,4,7,11},{0,3,7,10},{0,4,7,10},{0,3,7,10,14},{0,4,7,11,14},{0,5,7,10}};
 // bars encoded as root*10+type, roots in semitones from F#
 static final Song[] SONGS={
    new Song("Moonbean Morning",6,new int[]{114,103,81,62,114,103,81,22},new int[]{51,22,113,113,31,82,71,22},11,Sound.BLOCK_NOTE_BLOCK_BELL,Sound.BLOCK_NOTE_BLOCK_HARP,0),
    new Song("Rainy Window",6,new int[]{33,83,12,64,33,83,12,25},new int[]{64,52,33,83,64,52,12,12},23,Sound.BLOCK_NOTE_BLOCK_FLUTE,Sound.BLOCK_NOTE_BLOCK_HARP,0),
    new Song("Cinnamon Steam",5,new int[]{64,41,93,22,64,41,93,22},new int[]{114,43,93,22,113,22,64,64},37,Sound.BLOCK_NOTE_BLOCK_CHIME,Sound.BLOCK_NOTE_BLOCK_GUITAR,1),
    new Song("Late Night Latte",6,new int[]{93,22,64,64,93,22,44,42},new int[]{13,63,113,42,93,22,64,25},41,Sound.BLOCK_NOTE_BLOCK_IRON_XYLOPHONE,Sound.BLOCK_NOTE_BLOCK_HARP,0),
    new Song("Sleepy Cat Waltz",7,new int[]{14,61,93,52,14,61,52,52},new int[]{103,33,81,14,103,33,52,14},53,Sound.BLOCK_NOTE_BLOCK_BELL,Sound.BLOCK_NOTE_BLOCK_HARP,2),
    new Song("Lantern Glow",5,new int[]{64,104,33,82,64,104,82,82},new int[]{14,113,104,33,14,113,82,25},67,Sound.BLOCK_NOTE_BLOCK_FLUTE,Sound.BLOCK_NOTE_BLOCK_GUITAR,1),
    new Song("Pancake Sunday",6,new int[]{0,91,51,72,0,91,51,72},new int[]{51,62,0,91,51,72,0,0},71,Sound.BLOCK_NOTE_BLOCK_PLING,Sound.BLOCK_NOTE_BLOCK_HARP,0),
    new Song("Starlit Terrace",6,new int[]{24,111,81,13,24,111,81,72},new int[]{51,103,91,72,24,111,72,24},83,Sound.BLOCK_NOTE_BLOCK_CHIME,Sound.BLOCK_NOTE_BLOCK_GUITAR,1)};
 static final int BARS=32;   // A A B A
 int song=0,songStart;final Deque<Integer> queue=new ArrayDeque<>();
 // ------------------------------------------------------------ drinks
 static final String[] DRINKS={"Moon Latte","Mocha","Matcha Latte","Hot Cocoa","Strawberry Milk","Caramel Frappé","Chamomile Tea"};
 static final String[] DRINK_TIPS={"smooth and creamy","chocolate + espresso","earthy and green","with tiny marshmallows","pink and sweet","iced, whipped, caramel drizzle","calm and floral"};
 static final Material[] DRINK_ICONS={MILK_BUCKET,COCOA_BEANS,LIME_DYE,BROWN_DYE,PINK_DYE,HONEY_BOTTLE,DANDELION};
 record Cup(ItemDisplay mug,int drink,int until){}
 final Map<Player,Cup> cups=new HashMap<>();
 final Map<Player,Integer> brewing=new HashMap<>();final Map<Player,Integer> order=new HashMap<>();
 final Map<Player,BossBar> bars=new HashMap<>();
 final Map<Player,Integer> sitSince=new HashMap<>(),sipAt=new HashMap<>();
 LivingEntity barista;Cat cat;TextDisplay board;final List<LivingEntity> guests=new ArrayList<>();
 final Random rng=new Random();

 void b(int x,int y,int z,Material m){h.block(x,y,z,m);}
 void d(int x,int y,int z,String s){h.w.getBlockAt(x,100+y,z).setBlockData(Bukkit.createBlockData(s),false);}
 static boolean inside(Location l){return l.getX()>X0+.3&&l.getX()<X1+.7&&l.getZ()>Z0+.3&&l.getZ()<Z1+.7&&l.getY()>98&&l.getY()<106;}

 // ------------------------------------------------------------ build
 void build(){
    // clear the plot (trees, flowers) and lay the patio
    for(int x=X0-3;x<=X1+3;x++)for(int z=Z0-3;z<=Z1+8;z++){
        for(int y=0;y<=16;y++)b(x,y,z,AIR);
        b(x,-1,z,z>Z1?((x+z)%2==0?MOSS_BLOCK:GRASS_BLOCK):SPRUCE_PLANKS);
    }
    for(int x=X0;x<=X1;x++)for(int z=Z0;z<=Z1;z++){
        // herringbone-ish floor
        b(x,-1,z,((x/2+z)%2==0)?SPRUCE_PLANKS:DARK_OAK_PLANKS);
        boolean wall=x==X0||x==X1||z==Z0||z==Z1;
        if(!wall)continue;
        boolean post=(x==X0||x==X1)&&(z-Z0)%4==0||(z==Z0||z==Z1)&&(x-X0)%4==0;
        for(int y=0;y<=4;y++){
            Material m=post?STRIPPED_DARK_OAK_LOG:y==0||y==4?SPRUCE_PLANKS:GLASS;
            if(z==Z0&&!post&&y<=4)m=y==0||y==4?SPRUCE_PLANKS:STRIPPED_SPRUCE_WOOD;     // solid back wall for shelves
            b(x,y,z,m);
        }
    }
    // doorway with an awning
    for(int x=29;x<=31;x++)for(int y=0;y<=2;y++)b(x,y,Z1,AIR);
    for(int x=27;x<=33;x++)b(x,3,Z1+1,(x%2==0)?GREEN_WOOL:WHITE_WOOL);
    // ceiling and pitched roof
    for(int x=X0;x<=X1;x++)for(int z=Z0;z<=Z1;z++)b(x,5,z,DARK_OAK_PLANKS);
    for(int k=0;k<=8;k++){
        int n=Z0-1+k,s=Z1+1-k,y=6+k;if(n>s)break;
        for(int x=X0-1;x<=X1+1;x++){
            if(n==s){d(x,y,n,"minecraft:dark_oak_slab[type=bottom,waterlogged=false]");continue;}
            d(x,y,n,"minecraft:dark_oak_stairs[facing=south,half=bottom,shape=straight,waterlogged=false]");
            d(x,y,s,"minecraft:dark_oak_stairs[facing=north,half=bottom,shape=straight,waterlogged=false]");
        }
        for(int z=n+1;z<s;z++){b(X0,y,z,SPRUCE_PLANKS);b(X1,y,z,SPRUCE_PLANKS);}
    }
    // chimney and fireplace on the west wall
    for(int y=0;y<=13;y++){b(X0,y,-20,BRICKS);b(X0,y,-18,BRICKS);b(X0,y,-19,y<3?BRICKS:BRICKS);}
    for(int z=-20;z<=-18;z++){b(X0+1,0,z,z==-19?AIR:BRICKS);b(X0+1,1,z,z==-19?AIR:BRICKS);b(X0+1,2,z,BRICKS);b(X0+1,3,z,BRICK_SLAB);}
    d(X0+1,0,-19,"minecraft:campfire[facing=east,lit=true,signal_fire=false,waterlogged=false]");
    d(X0,14,-19,"minecraft:campfire[facing=east,lit=true,signal_fire=false,waterlogged=false]");
    // counter, shelves and coffee corner along the back
    for(int x=24;x<=33;x++){b(x,0,Z0+2,x==24||x==33?CHISELED_BOOKSHELF:STRIPPED_SPRUCE_WOOD);}
    for(int x=24;x<=33;x++)d(x,1,Z0+2,x%3==0?"minecraft:white_carpet":"minecraft:brown_carpet");
    d(25,1,Z0+2,"minecraft:brewing_stand[has_bottle_0=true,has_bottle_1=true,has_bottle_2=false]");
    d(27,1,Z0+2,"minecraft:cake[bites=1]");
    d(30,1,Z0+2,"minecraft:decorated_pot[cracked=false,facing=south,waterlogged=false]");
    d(32,1,Z0+2,"minecraft:candle[candles=3,lit=true,waterlogged=false]");
    for(int x=22;x<=35;x++){
        d(x,2,Z0+1,x%4==0?"minecraft:barrel[facing=south,open=false]":"minecraft:chiseled_bookshelf[facing=south,slot_0_occupied=true,slot_1_occupied=false,slot_2_occupied=true,slot_3_occupied=true,slot_4_occupied=true,slot_5_occupied=false]");
        if(x%3==0)d(x,3,Z0+1,"minecraft:potted_azalea_bush");
    }
    d(26,0,Z0+1,"minecraft:smoker[facing=south,lit=true]");d(31,0,Z0+1,"minecraft:barrel[facing=up,open=true]");
    // music corner
    b(JX,0,JZ,JUKEBOX);
    for(int x:new int[]{JX-1,JX+1})d(x,0,JZ-1,"minecraft:note_block[instrument=harp,note=0,powered=false]");
    for(int x=JX-2;x<=JX+1;x++)for(int z=JZ;z<=JZ+2;z++)d(x,0,z,b2(x,z));
    b(JX,0,JZ,JUKEBOX);
    // proper café furniture (the same pieces you can put in your room): round tea tables with armchairs
    seats.clear();
    for(int[] t:TABLES){
        furn(t[0],0,t[1],4,0);
        furn(t[0]-1,0,t[1],13,-90);seat(t[0]-1,t[1],13,-90);
        furn(t[0]+1,0,t[1],13,90);seat(t[0]+1,t[1],13,90);
    }
    // a sofa facing the fireplace, plus rug, plants and lights
    furn(X0+3,0,-19,84,90);for(int z=-20;z<=-18;z++)seat(X0+3,z,84,90);
    for(int x=X0+2;x<=X0+4;x++)for(int z=-21;z<=-17;z++)if(h.w.getBlockAt(x,100,z).isEmpty())d(x,0,z,(x+z)%2==0?"minecraft:red_carpet":"minecraft:orange_carpet");
    d(X0+3,0,-19,"minecraft:white_carpet");
    for(int[] pl:new int[][]{{X0+1,Z1-1},{X1-1,Z1-1},{X0+1,Z0+3},{X1-1,-15}})d(pl[0],0,pl[1],"minecraft:potted_flowering_azalea_bush");
    for(int[] l:new int[][]{{26,-19},{33,-19},{26,-14},{33,-14},{29,-22},{X0+3,-19},{JX,-23}})d(l[0],4,l[1],"minecraft:lantern[hanging=true,waterlogged=false]");
    furn(37,0,-13,5,180);furn(X0+2,0,-12,117,0);furn(X1-1,0,-17,58,90);furn(X0+2,0,-24,50,0);   // lamps and plants
    // outside: bistro tables with stools, and garden sofas facing the patio
    for(int[] t:PATIO){furn(t[0],0,t[1],32,0);furn(t[0]-1,0,t[1],16,-90);seat(t[0]-1,t[1],16,-90);furn(t[0]+1,0,t[1],16,90);seat(t[0]+1,t[1],16,90);}
    furn(X0-1,0,Z1+5,84,-90);for(int z=Z1+4;z<=Z1+6;z++)seat(X0-1,z,84,-90);
    furn(X1+1,0,Z1+5,84,90);for(int z=Z1+4;z<=Z1+6;z++)seat(X1+1,z,84,90);
    for(int x=29;x<=31;x++)b(x,-1,Z1+1,STRIPPED_SPRUCE_WOOD);
    // NPCs and signs
    // Bean stands at the open end of the counter, in full view, facing the room
    Location bl=new Location(h.w,34.5,100,-23.5,0,0);
    barista=h.bots.spawn(bl,"§6Bean the Barista Bunny • right-click to order","RABBIT",0,Hop.look("Polka bowtie","Cozy hoodie","Bamboo hat"),1.4f);h.props.add(barista);
    TextDisplay menuBoard=h.w.spawn(new Location(h.w,29.5,103.3,Z0+1.1),TextDisplay.class,e->{e.setPersistent(false);});
    StringBuilder mb=new StringBuilder("§6§l☕ MENU ☕\n");for(int i=0;i<DRINKS.length;i++)mb.append("§f").append(DRINKS[i]).append(" §7• ").append(DRINK_TIPS[i]).append("\n");
    mb.append("§e☆ talk to Bean to order ☆");
    menuBoard.setText(mb.toString());menuBoard.setBackgroundColor(Color.fromARGB(235,28,36,30));menuBoard.setShadowed(true);menuBoard.setLineWidth(260);
    {var t2=menuBoard.getTransformation();t2.getScale().set(.42f);menuBoard.setTransformation(t2);}menuBoard.setBrightness(new Display.Brightness(15,15));h.props.add(menuBoard);
    // regulars sitting around, chatting and sipping
    guests.clear();
    for(double[] g:new double[][]{{25.5,-18.5},{34.5,-13.5},{23.5,Z1+3.5},{37.5,Z1+7.5}}){
        LivingEntity guest=h.bots.spawn(new Location(h.w,g[0],100.4,g[1],g[0]<30?-90:90,0),new String[]{"Pip","Clover","Juniper","Maple Jr."}[guests.size()]);
        h.bots.hold(guest,"sit");h.props.add(guest);guests.add(guest);
        final int drink=guests.size()%DRINKS.length;
        ItemDisplay mug=h.w.spawn(new Location(h.w,g[0]+(g[0]<30?.9:-.9),101.15,g[1]),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(mugItem(drink));});
        var tm=mug.getTransformation();tm.getScale().set(.35f);mug.setTransformation(tm);h.props.add(mug);
    }
    decorate();
    cat=h.actor(new Location(h.w,X0+3.5,100.06,-16.5),Cat.class,.9);cat.setCatType(Cat.Type.RED);cat.setLyingDown(true);
    cat.setCustomName("§eMocha • café cat");cat.setCustomNameVisible(false);h.props.add(cat);
    board=h.w.spawn(new Location(h.w,JX+.5,102.6,JZ+.5),TextDisplay.class,e->{e.setPersistent(false);});
    board.setBillboard(Display.Billboard.CENTER);board.setBackgroundColor(Color.fromARGB(220,30,20,15));board.setShadowed(true);
    var tr=board.getTransformation();tr.getScale().set(.6f);board.setTransformation(tr);board.setBrightness(new Display.Brightness(15,15));h.props.add(board);
    TextDisplay sign=h.w.spawn(new Location(h.w,30.5,104.6,Z1+1.6),TextDisplay.class,e->{e.setPersistent(false);});
    sign.setText("§6§l☕ Moonbean Café\n§fCoffee • cocoa • lo-fi • good company");sign.setBillboard(Display.Billboard.CENTER);
    sign.setBackgroundColor(Color.fromARGB(220,40,25,15));sign.setShadowed(true);sign.setBrightness(new Display.Brightness(15,15));h.props.add(sign);
    for(int x=X0+1;x<X1;x+=4)for(int z=Z0+2;z<Z1;z+=4)if(h.w.getBlockAt(x,103,z).isEmpty())d(x,3,z,"minecraft:light[level=12,waterlogged=false]");
    songStart=h.t;
 }
 /** Flowers, hanging plants, string lights, a pastry case, window boxes and a garden patio. */
 void decorate(){
    // ---- inside: pastry case on the counter, flowers on every table, hanging plants and chains of lanterns
    for(int x=28;x<=31;x++){d(x,1,Z0+2,"minecraft:white_stained_glass_pane[east=true,west=true,north=false,south=false,waterlogged=false]");}
    for(int[] t:TABLES)for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)
        if(h.w.getBlockAt(t[0]+dx,100,t[1]+dz).isEmpty())d(t[0]+dx,0,t[1]+dz,Math.abs(dx)+Math.abs(dz)==2?"minecraft:brown_carpet":"minecraft:white_carpet");
    for(int x=X0+2;x<X1-1;x+=3)for(int z:new int[]{-22,-16,-12}){
        if(!h.w.getBlockAt(x,104,z).isEmpty())continue;
        d(x,4,z,rng.nextInt(3)==0?"minecraft:cave_vines[age=0,berries=true]":"minecraft:cave_vines[age=0,berries=false]");
        if(h.w.getBlockAt(x,103,z).isEmpty()&&rng.nextBoolean())d(x,3,z,"minecraft:cave_vines_plant[berries=true]");
    }
    for(int x=X0+1;x<X1;x+=2)if(h.w.getBlockAt(x,104,Z1-1).isEmpty())d(x,4,Z1-1,x%4==1?"minecraft:lantern[hanging=true,waterlogged=false]":"minecraft:iron_chain[axis=y]");
    for(int z=Z0+4;z<Z1-1;z+=2)if(h.w.getBlockAt(X1-1,104,z).isEmpty())d(X1-1,4,z,z%4==0?"minecraft:soul_lantern[hanging=true,waterlogged=false]":"minecraft:lantern[hanging=true,waterlogged=false]");
    // reading nook by the fire: bookshelves, a cushion bench and a little side table
    for(int z=-16;z<=-13;z++){d(X0+1,0,z,"minecraft:bookshelf");d(X0+1,1,z,z%2==0?"minecraft:potted_fern":"minecraft:candle[candles=2,lit=true,waterlogged=false]");}
    for(int z=-23;z<=-22;z++){furn(X0+1,0,z,15,-90);seat(X0+1,z,15,-90);}
    // ---- outside: window boxes, flower beds, trellis arch, fountain, string-light posts, benches
    for(int x=X0;x<=X1;x++){
        if(x>=29&&x<=31)continue;
        if(h.w.getBlockAt(x,100,Z1+1).isEmpty())d(x,0,Z1+1,"minecraft:spruce_trapdoor[facing=south,half=top,open=false,powered=false,waterlogged=false]");
        if(h.w.getBlockAt(x,101,Z1+1).isEmpty())d(x,1,Z1+1,new String[]{"minecraft:pink_tulip","minecraft:allium","minecraft:azure_bluet","minecraft:oxeye_daisy","minecraft:cornflower"}[Math.floorMod(x,5)]);
    }
    for(int z=Z0;z<=Z1;z++)for(int x:new int[]{X0-1,X1+1})if(h.w.getBlockAt(x,100,z).isEmpty()){b(x,-1,z,MOSS_BLOCK);
        d(x,0,z,Math.floorMod(z,4)==0?"minecraft:rose_bush[half=lower]":new String[]{"minecraft:peony[half=lower]","minecraft:lilac[half=lower]","minecraft:flowering_azalea","minecraft:azalea"}[Math.floorMod(z,4)]);
        String up=h.w.getBlockAt(x,100,z).getType().name().toLowerCase(Locale.ROOT);
        if(up.equals("rose_bush")||up.equals("peony")||up.equals("lilac"))d(x,1,z,"minecraft:"+up+"[half=upper]");}
    for(int y=0;y<=3;y++){d(28,y,Z1+4,"minecraft:stripped_cherry_log[axis=y]");d(32,y,Z1+4,"minecraft:stripped_cherry_log[axis=y]");}
    for(int x=28;x<=32;x++){b(x,4,Z1+4,FLOWERING_AZALEA_LEAVES);if(x>28&&x<32)d(x,3,Z1+4,"minecraft:glow_lichen[down=false,up=true,north=false,south=false,east=false,west=false,waterlogged=false]");}
    // a clear welcome path straight to the door, lined with planters and lanterns (nothing in the way)
    for(int x=29;x<=31;x++)for(int z=Z1+1;z<=Z1+8;z++)b(x,-1,z,(x+z)%2==0?STRIPPED_SPRUCE_WOOD:SPRUCE_PLANKS);
    for(int z=Z1+5;z<=Z1+8;z+=3)for(int x:new int[]{28,32}){d(x,0,z,"minecraft:potted_flowering_azalea_bush");}
    // keep the way in open from the lobby side too: clear bushes right in front of the path
    for(int x=28;x<=32;x++)for(int z=Z1+9;z<=Z1+12;z++)for(int y=0;y<=3;y++){var bl=h.w.getBlockAt(x,100+y,z);String n=bl.getType().name();
        if(n.contains("LEAVES")||n.contains("AZALEA")||n.endsWith("_BUSH")||n.contains("TULIP")||n.contains("FLOWER")||n.equals("SHORT_GRASS")||n.equals("FERN"))bl.setType(AIR,false);}
    for(int x:new int[]{28,32})d(x,0,Z1+7,"minecraft:lantern[hanging=false,waterlogged=false]");
    for(int[] pst:new int[][]{{X0-2,Z1+2},{X1+2,Z1+2},{X0-2,Z1+8},{X1+2,Z1+8}}){
        for(int y=0;y<=3;y++)d(pst[0],y,pst[1],"minecraft:spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]");
        d(pst[0],4,pst[1],"minecraft:lantern[hanging=false,waterlogged=false]");
    }
    // string lights: little glowing bulbs swinging between the posts
    for(double[] run:new double[][]{{X0-2,Z1+2,X1+2,Z1+2},{X0-2,Z1+8,X1+2,Z1+8}}){
        int n=(int)(run[2]-run[0]);
        for(int k=1;k<n;k+=2){double tt=k/(double)n,sag=Math.sin(Math.PI*tt)*.9;
            final Material bulb=new Material[]{YELLOW_STAINED_GLASS,ORANGE_STAINED_GLASS,PINK_STAINED_GLASS,LIGHT_BLUE_STAINED_GLASS}[k/2%4];
            ItemDisplay li=h.w.spawn(new Location(h.w,run[0]+(run[2]-run[0])*tt+.5,104.2-sag,run[1]+.5),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(new ItemStack(bulb));e.setBrightness(new Display.Brightness(15,15));});
            var tr=li.getTransformation();tr.getScale().set(.22f);li.setTransformation(tr);h.props.add(li);}
    }
    for(int x=X0-3;x<=X1+3;x++)for(int z=Z1+7;z<=Z1+9;z++)if(h.w.getBlockAt(x,100,z).isEmpty()&&h.w.getBlockAt(x,99,z).getType()==GRASS_BLOCK&&rng.nextInt(3)==0)
        d(x,0,z,new String[]{"minecraft:pink_tulip","minecraft:white_tulip","minecraft:allium","minecraft:blue_orchid","minecraft:oxeye_daisy","minecraft:lily_of_the_valley","minecraft:short_grass"}[rng.nextInt(7)]);
 }
 static final int[][] TABLES={{26,-19},{33,-19},{26,-14},{33,-14},{36,-20}};
 static final int[][] PATIO={{24,Z1+3},{36,Z1+3},{24,Z1+7},{36,Z1+7}};
 final Map<Entity,Location> seats=new HashMap<>();
 /** A room-furniture model standing on the café floor (yaw = the way it faces). */
 void furn(int x,int y,int z,int piece,float yaw){
    ItemDisplay d=h.w.spawn(new Location(h.w,x+.5,100+y,z+.5,yaw,0),ItemDisplay.class,e->{e.setPersistent(false);});
    ItemStack it=new ItemStack(PAPER);var meta=it.getItemMeta();meta.setItemModel(new NamespacedKey("petcraft","furn_"+piece));
    var data=meta.getCustomModelDataComponent();data.setStrings(List.of("on"));meta.setCustomModelDataComponent(data);it.setItemMeta(meta);
    d.setItemStack(it);d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
    var tr=d.getTransformation();tr.getTranslation().set(0f,.5f,0f);tr.getRightRotation().rotationY((float)Math.PI);d.setTransformation(tr);
    d.setBrightness(new Display.Brightness(13,15));d.setViewRange(1f);h.props.add(d);
 }
 /** A clickable seat on a chair or sofa cushion. */
 void seat(int x,int z,int piece,float yaw){
    Interaction i=h.w.spawn(new Location(h.w,x+.5,100,z+.5),Interaction.class,e->{e.setPersistent(false);e.setInteractionWidth(.9f);e.setInteractionHeight(.9f);e.setResponsive(true);});
    seats.put(i,new Location(h.w,x+.5,100+Nest.cushionHeight(piece)+.41,z+.5,yaw,0));h.props.add(i);
 }
 static String b2(int x,int z){return (x+z)%2==0?"minecraft:purple_carpet":"minecraft:magenta_carpet";}

 // ------------------------------------------------------------ interaction
 boolean click(Player p,Entity e){
    if(e==barista){menu(p);return true;}
    if(seats.containsKey(e)){Hop.Run r=h.users.get(p);if(r==null)return true;if(r.seat!=null){h.stand(r);return true;}h.mountSeat(p,r,seats.get(e).clone());return true;}
    if(e==cat){
        p.playSound(cat.getLocation(),Sound.ENTITY_CAT_PURR,1,1);p.spawnParticle(Particle.HEART,cat.getLocation().add(0,.6,0),4,.3,.2,.3,0);
        h.toast(p,"§eMocha purrs happily");return true;
    }
    return false;
 }
 boolean block(Player p,Block b){
    if(b==null||b.getType()!=JUKEBOX||b.getX()!=JX||b.getZ()!=JZ)return false;
    List<Wheel.Option> o=new ArrayList<>();
    for(int i=0;i<SONGS.length;i++){int n=i;
        boolean playing=i==song,queued=queue.contains(i);
        o.add(new Wheel.Option(SONGS[i].name(),playing?"§a♫ Playing now":queued?"§7Already in the queue":"§fQueue it next",null,
            new Material[]{MUSIC_DISC_CAT,MUSIC_DISC_CHIRP,MUSIC_DISC_MALL,MUSIC_DISC_STRAD,MUSIC_DISC_FAR,MUSIC_DISC_BLOCKS,MUSIC_DISC_WAIT,MUSIC_DISC_MELLOHI}[i],()->{
            if(playing||queued){h.toast(p,"§7That one's already on");return;}
            if(queue.size()>=4){h.toast(p,"§7The queue is full • try again soon");return;}
            queue.add(n);for(Player a:h.users.keySet())if(inside(a.getLocation()))h.toast(a,"§d♫ "+p.getName()+" queued "+SONGS[n].name());
        }));
    }
    h.wheel.open(p,o,"§d§l♫ Music Box",false);return true;
 }
 void menu(Player p){
    List<Wheel.Option> o=new ArrayList<>();
    for(int i=0;i<DRINKS.length;i++){int n=i;
        o.add(new Wheel.Option(DRINKS[i],"§7"+DRINK_TIPS[i],"mug_"+i,DRINK_ICONS[i],()->brew(p,n)));
    }
    int stamps=h.stat(p,"cafeStamps");
    h.wheel.open(p,o,"§6§l☕ What can I get you? §7• stamps "+stamps%8+"/8",false);
 }
 void brew(Player p,int n){
    if(brewing.containsKey(p)){h.toast(p,"§7Your drink is on its way");return;}
    brewing.put(p,h.t+50);order.put(p,n);
    barista.swingMainHand();
    h.toast(p,"§6Bean is making your "+DRINKS[n]+"…");
    p.playSound(barista.getLocation(),Sound.BLOCK_BREWING_STAND_BREW,.8f,1.2f);
 }
 ItemStack mugItem(int n){
    ItemStack it=new ItemStack(DRINK_ICONS[n]);
    if(h!=null){var m=it.getItemMeta();m.setItemModel(new NamespacedKey("petcraft","mug_"+n));it.setItemMeta(m);}
    return it;
 }
 void serve(Player p,int n){
    Cup old=cups.remove(p);if(old!=null)old.mug().remove();
    ItemDisplay mug=h.w.spawn(p.getLocation().add(0,1,0),ItemDisplay.class,e->{e.setPersistent(false);});
    mug.setItemStack(h.dressed.contains(p.getUniqueId())?mugItem(n):new ItemStack(DRINK_ICONS[n]));mug.setTeleportDuration(2);
    var tr=mug.getTransformation();tr.getScale().set(.3f);mug.setTransformation(tr);mug.setTeleportDuration(1);
    cups.put(p,new Cup(mug,n,h.t+20*90));
    barista.swingOffHand();
    p.sendTitle("","§6Here's your "+DRINKS[n]+" ☕ §7(left-click to sip)",3,45,8);
    p.playSound(p.getLocation(),Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT,.6f,1.4f);
    // stamp card: one stamp per two minutes, eight stamps make a free treat
    if(h.t-h.stat(p,"cafeStampT")>2400||h.stat(p,"cafeStampT")>h.t){
        h.put(p,"cafeStampT",h.t);int s=h.stat(p,"cafeStamps")+1;h.put(p,"cafeStamps",s);
        if(s%8==0){h.earn(p,30);p.sendTitle("§6☕ Stamp card full!","§f+30 Acorns • you're a regular",3,60,10);}
        else h.toast(p,"§6Stamp "+(s%8)+"/8 on your card");
        h.saveConfig();
    }
    switch(n){
        case 0,1->p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,20*60,0,false,false,true));
        case 5->p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST,20*60,1,false,false,true));
        default->{}
    }
 }
 /** Left-click with a drink: sip, and clink with anyone nearby who also has one. */
 void sip(Player p){
    Cup c=cups.get(p);if(c==null)return;
    if(h.t-sipAt.getOrDefault(p,-99)<16)return;sipAt.put(p,h.t);
    Location l=c.mug().getLocation();
    p.playSound(l,Sound.ENTITY_GENERIC_DRINK,.5f,1.3f);p.spawnParticle(Particle.CLOUD,l.clone().add(0,.2,0),3,.05,.05,.05,.01);
    for(var e:cups.entrySet()){
        Player a=e.getKey();if(a==p||a.getLocation().distanceSquared(p.getLocation())>9)continue;
        Location mid=l.clone().add(e.getValue().mug().getLocation()).multiply(.5);
        for(Player q:List.of(p,a)){q.playSound(mid,Sound.BLOCK_AMETHYST_BLOCK_HIT,1,1.8f);q.spawnParticle(Particle.HEART,mid.clone().add(0,.4,0),3,.2,.1,.2,0);}
        h.toast(p,"§d🥂 Cheers with "+a.getName()+"!");h.toast(a,"§d🥂 Cheers with "+p.getName()+"!");
        break;
    }
 }

 // ------------------------------------------------------------ tick
 void tick(){
    if(barista==null)return;
    List<Player> in=new ArrayList<>();
    for(Player p:h.users.keySet())if(p.getWorld()==h.w&&inside(p.getLocation()))in.add(p);
    hud(in);
    music(in);
    ambience(in);
    // brewing and drinks
    for(var e:new ArrayList<>(brewing.entrySet())){
        Player p=e.getKey();
        if(!p.isOnline()){brewing.remove(p);continue;}
        if(h.t%5==0)h.w.spawnParticle(Particle.CLOUD,new Location(h.w,25.5,101.6,Z0+2.5),2,.1,.15,.1,.01);
        if(h.t>=e.getValue()){brewing.remove(p);serve(p,order.getOrDefault(p,0));}
    }
    for(var e:new ArrayList<>(cups.entrySet())){
        Player p=e.getKey();Cup c=e.getValue();
        if(!p.isOnline()||h.t>c.until()||p.getWorld()!=h.w||h.users.get(p)==null||h.users.get(p).match!=null){c.mug().remove();cups.remove(p);continue;}
        // held in front of the animal's paws; a sip lifts it to the snout and tips it up
        Location l=p.getLocation();double yaw=Math.toRadians(l.getYaw());
        int s=h.t-sipAt.getOrDefault(p,-99);boolean sipping=s<16;double lift=sipping?Math.sin(Math.PI*s/16):0;
        double fwd=.34-.08*lift,up=.42+.22*lift;
        Location at=l.clone().add(-Math.sin(yaw)*fwd,up,Math.cos(yaw)*fwd);at.setYaw(l.getYaw()+180);at.setPitch((float)(-50*lift));
        c.mug().teleport(at);
        if(h.t%10==0)h.w.spawnParticle(Particle.WHITE_SMOKE,at.clone().add(0,.3,0),1,.02,.05,.02,.005);
    }
    if(h.t%20==0){
        // café ambience for those inside: rain on the windows, the cat, cozy rewards
        for(Player p:in){
            if(rng.nextInt(4)==0)p.playSound(p.getLocation(),Sound.WEATHER_RAIN,.12f,1.1f);
            for(int k=0;k<3;k++){
                double x=X0+rng.nextInt(X1-X0+1),z=rng.nextBoolean()?Z1+.95:Z0-.05;
                p.spawnParticle(Particle.DRIPPING_WATER,new Location(h.w,x+.5,103.9,z),1,0,0,0,0);
            }
            Hop.Run r=h.users.get(p);
            if(r!=null&&r.seat!=null){
                int since=sitSince.computeIfAbsent(p,k->h.t);
                if(h.t-since>=1200){
                    sitSince.put(p,h.t);
                    int day=(int)(System.currentTimeMillis()/86400000L);
                    if(h.stat(p,"cozyDay")!=day){h.put(p,"cozyDay",day);h.put(p,"cozyCount",0);}
                    if(h.stat(p,"cozyCount")<30){
                        long company=in.stream().filter(a->a!=p&&h.users.get(a)!=null&&h.users.get(a).seat!=null).count();
                        int gain=company>0?3:2;h.put(p,"cozyCount",h.stat(p,"cozyCount")+gain);h.earn(p,gain);
                        h.toast(p,"§6☕ Cozy vibes +"+gain+(company>0?" • with friends":""));
                    }
                }
            }else sitSince.remove(p);
        }
        if(rng.nextInt(12)==0&&!in.isEmpty())for(Player p:in)p.playSound(cat.getLocation(),Sound.ENTITY_CAT_PURR,.5f,1);
    }
 }
 void hud(List<Player> in){
    for(var e:new ArrayList<>(bars.entrySet()))if(!in.contains(e.getKey())){e.getValue().removeAll();bars.remove(e.getKey());}
    if(h.t%10!=0)return;
    int next=queue.isEmpty()?(song+1)%SONGS.length:queue.peek();
    int total=SONGS[song].step()*beats(SONGS[song])*BARS,age=h.t-songStart;
    String title="§6☕ Moonbean Café   §d♫ "+SONGS[song].name()+"   §7Next: §f"+SONGS[next].name();
    for(Player p:in){
        BossBar b=bars.computeIfAbsent(p,k->{BossBar n=Bukkit.createBossBar("",BarColor.PINK,BarStyle.SOLID);n.addPlayer(k);return n;});
        b.setTitle(title);b.setProgress(Math.max(0,Math.min(1,age/(double)total)));
    }
    StringBuilder q=new StringBuilder("§d§l♫ Music Box\n§fNow: §e"+SONGS[song].name()+"\n§7Next: §f"+SONGS[next].name());
    int k=0;for(int s:queue){if(k++==0)continue;q.append("\n§7Then: §f").append(SONGS[s].name());}
    q.append("\n§8right-click to queue a song");
    board.setText(q.toString());
 }
 static int beats(Song s){return s.groove()==2?6:8;}
 static int root(int bar){return bar/10;}
 static int[] chord(int bar){return CHORD[bar%10];}
 /** The motif: for each of 16 eighths (two bars) -1 = rest, otherwise an index into the chord tones. */
 static int[] motif(long seed,int len){
    Random r=new Random(seed);int[] m=new int[len*2];
    for(int k=0;k<m.length;k++)m[k]=r.nextInt(10)<(k%2==0?6:3)?r.nextInt(5):-1;
    m[0]=Math.max(0,m[0]);m[m.length-1]=-1;m[m.length-2]=-1;
    return m;
 }
 void music(List<Player> in){
    Song s=SONGS[song];int step=s.step(),per=beats(s),bar=step*per,age=h.t-songStart;
    if(age>=bar*BARS){
        song=queue.isEmpty()?(song+1)%SONGS.length:queue.poll();songStart=h.t;
        for(Player p:in)h.toast(p,"§d♫ Now playing • "+SONGS[song].name());
        return;
    }
    if(in.isEmpty())return;
    int barNo=age/bar,pos=age%bar;
    int e=-1;
    for(int k=0;k<per;k++)if(pos==k*step+(k%2==1&&s.groove()!=2?1:0)){e=k;break;}   // swung eighths
    if(e<0)return;
    int section=barNo/8,inBar=barNo%8;boolean bSection=section==2,lastA=section==3,fill=inBar==7;
    int code=(bSection?s.b():s.a())[inBar],nextCode=(bSection?s.b():s.a())[(inBar+1)%8];
    int root=root(code),nextRoot=root(nextCode);int[] tones=chord(code);
    int[] mot=motif(s.seed()*7+(bSection?3:0),per);
    int slot=(inBar%2)*per+e;
    int idx=mot[slot];
    if(inBar>=4&&inBar<6&&idx>=0)idx=(idx+1)%tones.length;               // answer phrase
    if(inBar>=6&&slot>per)idx=-1;                                          // breathe at the end of the phrase
    for(Player p:in){
        Location l=p.getLocation();
        // --- drums
        switch(s.groove()){
            case 0->{
                if(e==0||e==5||e==3&&inBar%2==1)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_BASEDRUM,SoundCategory.RECORDS,.32f,Nest.pitch(1));
                if(e==2||e==6)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_SNARE,SoundCategory.RECORDS,.15f,Nest.pitch(18));
                p.playSound(l,Sound.BLOCK_NOTE_BLOCK_HAT,SoundCategory.RECORDS,e%2==1?.05f:.08f,Nest.pitch(e%2==1?14:17));
                if(fill&&e>=5)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_SNARE,SoundCategory.RECORDS,.08f+.03f*(e-5),Nest.pitch(14+e));
            }
            case 1->{
                if(e==0||e==3||e==4||e==7)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_BASEDRUM,SoundCategory.RECORDS,.22f,Nest.pitch(3));
                boolean clave=inBar%2==0?(e==0||e==3||e==6):(e==2||e==4);
                if(clave)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_HAT,SoundCategory.RECORDS,.12f,Nest.pitch(22));
                p.playSound(l,Sound.BLOCK_NOTE_BLOCK_SNARE,SoundCategory.RECORDS,.035f,Nest.pitch(24));   // shaker
            }
            default->{
                if(e==0)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_BASEDRUM,SoundCategory.RECORDS,.28f,Nest.pitch(1));
                if(e==2||e==4)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_HAT,SoundCategory.RECORDS,.06f,Nest.pitch(16));
                if(e==3)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_SNARE,SoundCategory.RECORDS,.06f,Nest.pitch(20));
            }
        }
        // --- bass: root, fifth and a walking note into the next chord
        int bassNote=-99;
        if(s.groove()==2){if(e==0)bassNote=root;if(e==3)bassNote=root+7;}
        else if(s.groove()==1){if(e==0)bassNote=root;if(e==3||e==4)bassNote=root+7;if(e==7)bassNote=nextRoot;}
        else{if(e==0)bassNote=root;if(e==4)bassNote=root+(inBar%2==0?7:12);if(e==6)bassNote=nextRoot+(nextRoot>root?-1:1);}
        if(bassNote!=-99)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_BASS,SoundCategory.RECORDS,e==0?.6f:.42f,Nest.pitch(wrap(bassNote)));
        // --- chords: a soft electric-piano voicing (lo-fi), syncopated guitar (bossa) or a waltz oom-pah-pah
        boolean comp=s.groove()==1?(e==1||e==3||e==6):s.groove()==2?(e==2||e==4):(e==0||e==3&&inBar%2==0||e==5);
        if(comp){
            float v=e==0?.24f:.17f;
            for(int k=1;k<Math.min(4,tones.length);k++)p.playSound(l,s.comp(),SoundCategory.RECORDS,v,Nest.pitch(wrap(root+tones[k]+(k==3&&tones.length>4?tones[4]-tones[3]:0)+6)));
        }
        if(s.groove()==0&&e==7&&inBar%2==1)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_HARP,SoundCategory.RECORDS,.12f,Nest.pitch(wrap(root+tones[tones.length-1]+12)));
        // --- melody (and a bell an octave up on the last A for lift)
        if(idx>=0&&!(section==0&&inBar<2&&barNo==0&&e==0&&false)){
            int note=wrap(root+tones[idx%tones.length]+12);
            p.playSound(l,s.lead(),SoundCategory.RECORDS,.3f,Nest.pitch(note));
            if(lastA)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_BELL,SoundCategory.RECORDS,.1f,Nest.pitch(note));
            if(bSection&&e%4==0)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_CHIME,SoundCategory.RECORDS,.07f,Nest.pitch(wrap(note-5)));
        }
        if(e==4&&new Random(barNo*31L+s.seed()).nextInt(3)==0)p.playSound(l,Sound.BLOCK_FIRE_AMBIENT,SoundCategory.RECORDS,.05f,1.7f);   // vinyl crackle
    }
    if(e==0&&barNo%2==0)for(Player p:in)p.spawnParticle(Particle.NOTE,new Location(h.w,JX+.5,101.3,JZ+.5),2,.3,.2,.3,1);
 }
 /** The room's murmur: fire crackle, chatter and giggles, mugs clinking, the espresso machine and milk steamer. */
 void ambience(List<Player> in){
    if(in.isEmpty())return;
    Location fire=new Location(h.w,X0+1.5,100.5,-18.5),bar=new Location(h.w,26.5,101,Z0+2.5);
    int[][] tables={{26,-19},{33,-19},{26,-14},{33,-14},{36,-21}};
    int[] t=tables[rng.nextInt(tables.length)];Location at=new Location(h.w,t[0]+.5,101,t[1]+.5);
    for(Player p:in){
        if(h.t%13==0)p.playSound(fire,Sound.BLOCK_CAMPFIRE_CRACKLE,SoundCategory.AMBIENT,.9f,.8f+rng.nextFloat()*.3f);
        if(h.t%17==0&&rng.nextInt(2)==0)p.playSound(at,Sound.ENTITY_VILLAGER_AMBIENT,SoundCategory.AMBIENT,.1f,1.5f+rng.nextFloat()*.4f);
        if(h.t%41==0&&rng.nextInt(3)==0)p.playSound(at,Sound.ENTITY_VILLAGER_CELEBRATE,SoundCategory.AMBIENT,.1f,1.6f+rng.nextFloat()*.3f);   // a little laugh
        if(h.t%53==0&&rng.nextInt(2)==0)p.playSound(at,Sound.BLOCK_AMETHYST_BLOCK_CHIME,SoundCategory.AMBIENT,.25f,1.8f);                // clink
        if(h.t%67==0&&rng.nextInt(2)==0)p.playSound(at,Sound.ENTITY_GENERIC_DRINK,SoundCategory.AMBIENT,.15f,1.3f);
        if(h.t%97==0)p.playSound(bar,Sound.BLOCK_FIRE_EXTINGUISH,SoundCategory.AMBIENT,.12f,1.9f);                                     // milk steamer
        if(h.t%113==0)p.playSound(bar,Sound.BLOCK_BREWING_STAND_BREW,SoundCategory.AMBIENT,.35f,1.1f);                                 // espresso
        if(h.t%151==0)p.playSound(at,Sound.ITEM_BOOK_PAGE_TURN,SoundCategory.AMBIENT,.3f,1f);
    }
    if(h.t%6==0)h.w.spawnParticle(Particle.SMALL_FLAME,fire.clone().add(0,.3,0),1,.2,.1,.2,.003);
    if(h.t%40==0&&!guests.isEmpty()){
        LivingEntity g=guests.get(rng.nextInt(guests.size()));
        if(g.isValid()){
            String[] lines={"§fthis latte is so good ☕","§fhaha no way!","§fcheers! 🍪","§flove this song ♫","§fone more cocoa?","§fsooo cozy","§fdid you find the music boxes?","§fwanna race later?"};
            String line=lines[rng.nextInt(lines.length)];
            TextDisplay bub=h.w.spawn(g.getLocation().add(0,1.5,0),TextDisplay.class,e2->{e2.setPersistent(false);e2.setBillboard(Display.Billboard.CENTER);e2.setText(line);e2.setBackgroundColor(Color.fromARGB(200,255,250,240));e2.setBrightness(new Display.Brightness(15,15));e2.setSeeThrough(false);});
            bub.setText("§8"+line.substring(2));
            var tr=bub.getTransformation();tr.getScale().set(.5f);bub.setTransformation(tr);
            Bukkit.getScheduler().runTaskLater(h,bub::remove,60);
            g.getWorld().spawnParticle(Particle.HEART,g.getLocation().add(0,1.1,0),1,.1,.1,.1,0);
        }
    }
 }
 static int wrap(int n){while(n>24)n-=12;while(n<0)n+=12;return n;}
}
