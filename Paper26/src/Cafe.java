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
 record Song(String name,int step,int[] roots,int[][] chords,long seed,Sound lead){}
 static final int[] MAJ7={0,4,7,11},MIN7={0,3,7,10},DOM7={0,4,7,10};
 static final Song[] SONGS={
    new Song("Moonbean Morning",5,new int[]{11,10,8,6},new int[][]{MAJ7,MIN7,MIN7,MAJ7},11,Sound.BLOCK_NOTE_BLOCK_BELL),
    new Song("Rainy Window",6,new int[]{3,8,1,6},new int[][]{MIN7,MIN7,DOM7,MAJ7},23,Sound.BLOCK_NOTE_BLOCK_FLUTE),
    new Song("Cinnamon Steam",5,new int[]{8,1,6,6},new int[][]{MIN7,DOM7,MAJ7,MAJ7},37,Sound.BLOCK_NOTE_BLOCK_CHIME),
    new Song("Late Night Latte",6,new int[]{9,8,6,4},new int[][]{MAJ7,MIN7,MIN7,MAJ7},41,Sound.BLOCK_NOTE_BLOCK_IRON_XYLOPHONE),
    new Song("Sleepy Cat Waltz",6,new int[]{1,5,10,6},new int[][]{MAJ7,MIN7,MIN7,MAJ7},53,Sound.BLOCK_NOTE_BLOCK_BELL),
    new Song("Lantern Glow",5,new int[]{6,4,3,11},new int[][]{MAJ7,DOM7,MIN7,MAJ7},67,Sound.BLOCK_NOTE_BLOCK_FLUTE)};
 static final int LOOPS=5;
 int song=0,songStart;final Deque<Integer> queue=new ArrayDeque<>();
 // ------------------------------------------------------------ drinks
 static final String[] DRINKS={"Moon Latte","Mocha","Matcha Latte","Hot Cocoa","Strawberry Milk","Caramel Frappé","Chamomile Tea"};
 static final String[] DRINK_TIPS={"smooth and creamy","chocolate + espresso","earthy and green","with tiny marshmallows","pink and sweet","iced, whipped, caramel drizzle","calm and floral"};
 static final Material[] DRINK_ICONS={MILK_BUCKET,COCOA_BEANS,LIME_DYE,BROWN_DYE,PINK_DYE,HONEY_BOTTLE,DANDELION};
 record Cup(ItemDisplay mug,int drink,int until){}
 final Map<Player,Cup> cups=new HashMap<>();
 final Map<Player,Integer> brewing=new HashMap<>();final Map<Player,Integer> order=new HashMap<>();
 final Map<Player,BossBar> bars=new HashMap<>();
 final Map<Player,Integer> sitSince=new HashMap<>();
 LivingEntity barista;Cat cat;TextDisplay board;
 final Random rng=new Random();

 void b(int x,int y,int z,Material m){h.block(x,y,z,m);}
 void d(int x,int y,int z,String s){h.w.getBlockAt(x,100+y,z).setBlockData(Bukkit.createBlockData(s),false);}
 static boolean inside(Location l){return l.getX()>X0+.3&&l.getX()<X1+.7&&l.getZ()>Z0+.3&&l.getZ()<Z1+.7&&l.getY()>98&&l.getY()<106;}

 // ------------------------------------------------------------ build
 void build(){
    // clear the plot (trees, flowers) and lay the patio
    for(int x=X0-3;x<=X1+3;x++)for(int z=Z0-3;z<=Z1+6;z++){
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
    // tables with cherry chairs (right-click a chair to sit)
    int[][] tables={{26,-19},{33,-19},{26,-14},{33,-14},{36,-21}};
    for(int[] t:tables){
        d(t[0],0,t[1],"minecraft:spruce_fence[east=false,north=false,south=false,waterlogged=false,west=false]");
        d(t[0],1,t[1],"minecraft:spruce_pressure_plate[powered=false]");
        d(t[0]-1,0,t[1],"minecraft:cherry_stairs[facing=west,half=bottom,shape=straight,waterlogged=false]");
        d(t[0]+1,0,t[1],"minecraft:cherry_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
    }
    // armchairs by the fire, rug, plants and lights
    d(X0+3,0,-20,"minecraft:cherry_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
    d(X0+3,0,-18,"minecraft:cherry_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
    for(int x=X0+2;x<=X0+4;x++)for(int z=-21;z<=-17;z++)if(h.w.getBlockAt(x,100,z).isEmpty())d(x,0,z,(x+z)%2==0?"minecraft:red_carpet":"minecraft:orange_carpet");
    d(X0+3,0,-19,"minecraft:white_carpet");
    for(int[] pl:new int[][]{{X0+1,Z1-1},{X1-1,Z1-1},{X0+1,Z0+3},{X1-1,-15}})d(pl[0],0,pl[1],"minecraft:potted_flowering_azalea_bush");
    for(int[] l:new int[][]{{26,-19},{33,-19},{26,-14},{33,-14},{29,-22},{X0+3,-19},{JX,-23}})d(l[0],4,l[1],"minecraft:lantern[hanging=true,waterlogged=false]");
    // outside: sign, patio tables, string lights posts
    for(int[] t:new int[][]{{24,Z1+3},{36,Z1+3}}){
        d(t[0],0,t[1],"minecraft:oak_fence[east=false,north=false,south=false,waterlogged=false,west=false]");
        d(t[0],1,t[1],"minecraft:oak_fence[east=false,north=false,south=false,waterlogged=false,west=false]");
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)b(t[0]+dx,2,t[1]+dz,(dx+dz)%2==0?RED_WOOL:WHITE_WOOL);
        d(t[0]-1,0,t[1],"minecraft:cherry_stairs[facing=west,half=bottom,shape=straight,waterlogged=false]");
        d(t[0]+1,0,t[1],"minecraft:cherry_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
    }
    for(int x=29;x<=31;x++)b(x,-1,Z1+1,STRIPPED_SPRUCE_WOOD);
    // NPCs and signs
    Location bl=new Location(h.w,28.5,100,Z0+1.5,0,0);
    barista=h.bots.spawn(bl,"§6Bean the Barista Bunny • right-click","RABBIT",0,Hop.look("Polka bowtie","Cozy hoodie","Bamboo hat"),1.4f);h.props.add(barista);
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
 static String b2(int x,int z){return (x+z)%2==0?"minecraft:purple_carpet":"minecraft:magenta_carpet";}

 // ------------------------------------------------------------ interaction
 boolean click(Player p,Entity e){
    if(e==barista){menu(p);return true;}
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
            new Material[]{MUSIC_DISC_CAT,MUSIC_DISC_CHIRP,MUSIC_DISC_MALL,MUSIC_DISC_STRAD,MUSIC_DISC_FAR,MUSIC_DISC_BLOCKS}[i],()->{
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
    var tr=mug.getTransformation();tr.getScale().set(.42f);mug.setTransformation(tr);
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
        Location l=p.getLocation();double yaw=Math.toRadians(l.getYaw());
        Location at=l.clone().add(-Math.cos(yaw)*.55-Math.sin(yaw)*.25,.85,-Math.sin(yaw)*.55+Math.cos(yaw)*.25);at.setYaw(l.getYaw());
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
    int total=SONGS[song].step()*8*8*LOOPS,age=h.t-songStart;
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
 void music(List<Player> in){
    Song s=SONGS[song];int step=s.step(),bar=step*8,age=h.t-songStart;
    if(age>=bar*8*LOOPS){
        song=queue.isEmpty()?(song+1)%SONGS.length:queue.poll();songStart=h.t;
        for(Player p:in)h.toast(p,"§d♫ Now playing • "+SONGS[song].name());
        return;
    }
    if(in.isEmpty())return;
    int barNo=age/bar,pos=age%bar;
    int eighth=-1;
    for(int e=0;e<8;e++)if(pos==e*step+(e%2==1?1:0)){eighth=e;break;}
    if(eighth<0)return;
    int chord=(barNo/2)%4,root=s.roots()[chord];int[] tones=s.chords()[chord];
    Random mel=new Random(s.seed()*1000+barNo%8*31+eighth);
    for(Player p:in){
        Location l=p.getLocation();
        if(eighth==0||eighth==5)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_BASEDRUM,SoundCategory.RECORDS,.3f,Nest.pitch(2));
        if(eighth==2||eighth==6)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_SNARE,SoundCategory.RECORDS,.13f,Nest.pitch(20));
        if(eighth%2==1)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_HAT,SoundCategory.RECORDS,.07f,Nest.pitch(16));
        if(eighth==0)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_BASS,SoundCategory.RECORDS,.55f,Nest.pitch(root));
        if(eighth==5)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_BASS,SoundCategory.RECORDS,.4f,Nest.pitch((root+7)%12));
        // soft electric-piano chord, broken into a little arpeggio
        if(eighth==0||eighth==3||eighth==6){
            int a=tones[eighth/3%4],b2=tones[(eighth/3+2)%4];
            p.playSound(l,Sound.BLOCK_NOTE_BLOCK_HARP,SoundCategory.RECORDS,.28f,Nest.pitch(wrap(root+a+12)));
            p.playSound(l,Sound.BLOCK_NOTE_BLOCK_HARP,SoundCategory.RECORDS,.22f,Nest.pitch(wrap(root+b2+12)));
        }
        if(eighth==1&&barNo%2==1)p.playSound(l,Sound.BLOCK_NOTE_BLOCK_PLING,SoundCategory.RECORDS,.12f,Nest.pitch(wrap(root+tones[1]+12)));
        // sparse dreamy melody from chord tones
        if(mel.nextInt(10)<(eighth%2==0?5:2)&&barNo%8!=7){
            int t=tones[mel.nextInt(4)];
            p.playSound(l,s.lead(),SoundCategory.RECORDS,.32f,Nest.pitch(wrap(root+t+12+(mel.nextInt(3)==0?0:0))));
        }
        if(eighth==4&&mel.nextInt(3)==0)p.playSound(l,Sound.BLOCK_FIRE_AMBIENT,SoundCategory.RECORDS,.06f,1.6f);   // vinyl crackle
    }
    if(eighth==0&&barNo%2==0)for(Player p:in)p.spawnParticle(Particle.NOTE,new Location(h.w,JX+.5,101.3,JZ+.5),2,.3,.2,.3,1);
 }
 static int wrap(int n){while(n>24)n-=12;while(n<0)n+=12;return n;}
}
