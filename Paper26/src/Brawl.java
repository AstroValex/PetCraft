package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.boss.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;

/** Starfall Showdown on Starfall Isle.
 *  Quest (3½ minutes): nobody can be hurt, hits only nudge. Your quest giver asks for something lost
 *  somewhere on the island; the compass arrow on the boss bar points at the bush that hides it (warmer as
 *  you get close). Right-click bushes to search, then carry the (big, silly) item home. Every return gives
 *  you a one-shot Star Spell and armor every second return. Star Crates float down slowly onto the Starwell
 *  in the middle: the first one to touch it freezes everyone else for 10 seconds.
 *  Then the quest givers wave goodbye and fly off, and the Star Rumble begins: 90 seconds of knocking each
 *  other off the island. Falling just sends you back to camp; the pusher earns a star. Spell orbs keep
 *  appearing. Final score = items returned + knockouts.
 *  Fair fights: anyone who was just pushed, or is frozen or bubbled, cannot be pushed again for a moment,
 *  so there is no trapping someone and knocking them off at the same time. */
final class Brawl {
 final Arcade.Match m;final Hop h;
 static final int QUEST=20*210,FAREWELL=120,RUMBLE=20*90,CLOUD=16,WARN=300,GUARD_TICKS=30;
 // one-shot Star Spells
 static final String[] SPELLS={"Ember Burst","Storm Zap","Gust Launch","Frost Ring","Bubble Trap","Comet Blast","Star Shield","Zoomies"};
 static final String[] SPELL_TIPS={"a fiery blast that sends them flying","zaps them still for a moment","throws them high into the air","slows everyone around you",
    "traps them in a floating bubble","the biggest knockback in the game","nobody can push you for 8s","super speed for 10s"};
 static final String[] SPELL_MODELS={"wand_ember","wand_storm","wand_gust","wand_frost","wand_bubble","wand_comet",null,null};
 static final Material[] SPELL_ITEMS={BLAZE_ROD,BLAZE_ROD,BLAZE_ROD,BLAZE_ROD,BLAZE_ROD,BLAZE_ROD,NETHER_STAR,SUGAR};
 static final Color[] SPELL_COLORS={Color.fromRGB(255,120,40),Color.fromRGB(255,240,90),Color.fromRGB(230,250,255),Color.fromRGB(120,220,255),Color.fromRGB(255,150,230),Color.fromRGB(190,120,255),Color.fromRGB(255,230,120),Color.fromRGB(120,255,160)};
 static final String[] ARMOR={"none","Leaf","Bark","Crystal","Starsteel"};
 static final double[] GUARD={0,.12,.22,.31,.4};
 static final Color[] ARMOR_COLORS={Color.WHITE,Color.fromRGB(120,220,90),Color.fromRGB(170,110,60),Color.fromRGB(160,200,255),Color.fromRGB(255,215,90)};
 static final String[] GIVERS={"Sunny the Garden Bunny","Professor Morel","Frost the Polar Bear","Captain Saffron","Blossom the Tea Fox","Old Moss the Frog"};
 static final String[] SKINS={"sunny","morel","frost","saffron","blossom","moss"};
 static final String[] GOODBYES={"Goodbye, little friends! ✦","Thank you for everything!","Stay safe up there! ❄","Fair winds, explorers!","May the blossoms guide you ✿","Farewell… now rumble!"};
 static final String[][] WANTS={
    {"Golden Watering Can","Honey Jar","Lucky Seed Pouch","Sun Hat","Giant Carrot","Sunflower","Garden Gnome","Grinning Pumpkin"},
    {"Glow Mushroom","Spore Lantern","Fairy Ring Stone","Truffle","Bouncy Cap","Spore Spellbook","Tiny Cauldron","Fizzy Potion"},
    {"Snow Globe","Fishing Rod","Frozen Pearl","Mitten","Golden Fish","Ice Skate","Pufferfish Pal","Ice Cube"},
    {"Compass Rose","Ancient Coin","Map Fragment","Spyglass","Treasure Chest","Ship in a Bottle","Golden Trident","Pocket Clock"},
    {"Tea Cup","Silk Fan","Blossom Bell","Teapot","Strawberry Cake","Cherry Branch","Golden Kettle","Sakura Petals"},
    {"Frog Crown","Moon Lily","Wizard Spectacles","Firefly Jar","Walking Stick","Snail Shell","Swamp Slipper","Crystal Ball"}};
 static final Material[][] WANT_ICONS={
    {GOLDEN_HOE,HONEY_BOTTLE,BUNDLE,LEATHER_HELMET,GOLDEN_CARROT,SUNFLOWER,ARMOR_STAND,CARVED_PUMPKIN},
    {GLOW_BERRIES,LANTERN,AMETHYST_SHARD,BROWN_MUSHROOM,RED_MUSHROOM,ENCHANTED_BOOK,BREWING_STAND,POTION},
    {SNOWBALL,FISHING_ROD,HEART_OF_THE_SEA,WHITE_WOOL,TROPICAL_FISH,IRON_BOOTS,PUFFERFISH,BLUE_ICE},
    {COMPASS,GOLD_NUGGET,MAP,SPYGLASS,CHEST,GLASS_BOTTLE,TRIDENT,CLOCK},
    {FLOWER_POT,FEATHER,BELL,DECORATED_POT,CAKE,CHERRY_SAPLING,CAULDRON,PINK_PETALS},
    {GOLDEN_HELMET,LILY_PAD,ENDER_EYE,GLOWSTONE_DUST,STICK,NAUTILUS_SHELL,LEATHER_BOOTS,ENDER_PEARL}};
 static final String[] JUNK={"Just a beetle 🐞","A soggy sock","Nothing but leaves","A sleepy snail","Acorn shells","A very confused worm","An old button"};
 static final String[] ARROWS={"⬆","⬈","➡","⬊","⬇","⬋","⬅","⬉"};
 static final Material[] DREAMS={CAKE,CLOCK,NAUTILUS_SHELL,GOLDEN_APPLE,COOKIE,ENDER_EYE};

 static final class Fighter {
    final LivingEntity body;final int home;
    int items,kos,armor,want=-1,bush=-1,boltAt,hitAt,searching=-1,searchEnd,searchAt,padAt;
    int stun,lift,slow,bubble,shield,guard,stumble,lastHitBy=-1,lastHitAt;
    boolean carrying;
    final Set<Integer> searched=new HashSet<>(),asked=new HashSet<>();
    final ArrayDeque<Integer> spells=new ArrayDeque<>();
    BossBar bar;ItemDisplay prize;
    Fighter(LivingEntity body,int home){this.body=body;this.home=home;}
    int score(){return items+kos;}
 }
 final Map<LivingEntity,Fighter> fighters=new LinkedHashMap<>();
 final List<Fighter> order=new ArrayList<>();
 final LivingEntity[] givers=new LivingEntity[6];
 final TextDisplay[] asks=new TextDisplay[6];
 final ItemDisplay[] wantIcons=new ItemDisplay[6];
 final List<ItemDisplay> dreams=new ArrayList<>(),orbs=new ArrayList<>();
 ItemDisplay spire;
 LivingEntity winner;int finishAt;
 int phase;            // 0 quest, 1 farewell, 2 rumble
 int phaseAt;
 final int[] crates=new int[2];
 ItemDisplay crate;Location crateLoc;int crateLand;
 final Random rng=new Random();
 static final boolean[] synced=new boolean[8];
 Brawl(Arcade.Match match,Hop plugin){m=match;h=plugin;}

 Location at(double x,double y,double z){return new Location(h.w,m.cx+x+.5,100+y,z+.5);}
 Location camp(int i,double back){
    int[] c=BrawlArena.CAMPS[i];double a=BrawlArena.tip(i);
    Location l=at(c[0]-Math.cos(a)*back,0,c[1]-Math.sin(a)*back);
    l.setYaw((float)Math.toDegrees(Math.atan2(Math.cos(a),-Math.sin(a)))+180);return l;
 }
 boolean fighting(){return phase==2;}
 boolean safe(Fighter t){return h.t<t.guard||h.t<t.shield||t.stun>h.t||t.bubble>h.t;}

 // -------------------------------------------------------------- setup
 /** Bring the island in line with the current map once per server run (new islets, pads and arches
  *  appear in worlds generated by older versions). */
 void restore(){
    int slot=Math.floorDiv(BrawlArena.BASE-m.cx+BrawlArena.STRIDE/2,BrawlArena.STRIDE);
    if(slot<0||slot>=8||synced[slot])return;
    synced[slot]=true;BlockData[] pal=BrawlArena.palette();int R=BrawlArena.R;
    for(int x=-R;x<=R;x++)for(int z=-R;z<=R;z++)for(int y=BrawlArena.YMIN;y<=BrawlArena.YMAX+4;y++){
        int k=y>BrawlArena.YMAX?0:Byte.toUnsignedInt(BrawlArena.VOL[((y-BrawlArena.YMIN)*BrawlArena.W+z+R)*BrawlArena.W+x+R]);
        var b=h.w.getBlockAt(m.cx+x,100+y,z);
        if(!b.getBlockData().equals(pal[k]))b.setBlockData(pal[k],false);
    }
 }
 void start(){
    restore();
    int n=0;
    for(Player p:m.team){Fighter f=new Fighter(p,n++);fighters.put(p,f);order.add(f);}
    for(LivingEntity a:m.helpers){Fighter f=new Fighter(a,n++%6);fighters.put(a,f);order.add(f);}
    phaseAt=m.begin;crates[0]=m.begin+QUEST*45/100;crates[1]=m.begin+QUEST*82/100;
    for(Fighter f:order){
        giver(f.home);quest(f);
        if(f.body instanceof Player p){
            f.bar=Bukkit.createBossBar("",BarColor.PURPLE,BarStyle.SOLID);f.bar.addPlayer(p);
            p.setPlayerTime(12900,false);items(p);
            p.sendTitle("§d§lStarfall Showdown","§f"+GIVERS[f.home]+" lost something!",4,60,10);
            p.sendMessage("§d✦ Starfall » §fHow to play:");
            p.sendMessage("§e 1. §fFollow the §earrow§f at the top of your screen.");
            p.sendMessage("§e 2. §fRight-click §abushes§f to search them. Some bushes sit on floating islets: jump on a §dstar pad§f!");
            p.sendMessage("§e 3. §fCarry what you find back to §e"+GIVERS[f.home]+"§f at your camp for a §dStar Spell§f.");
            p.sendMessage("§7 Nobody gets hurt now. When time's up, the §cStar Rumble§7 starts: push others off for stars!");
        }
    }
    // dreamy decor: a crystal floating over the Starwell and giant objects drifting around the isle
    spire=h.w.spawn(at(0,8,0),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(new ItemStack(AMETHYST_CLUSTER));e.setBrightness(new Display.Brightness(15,15));});
    var st=spire.getTransformation();st.getScale().set(4f);spire.setTransformation(st);m.parts.add(spire);
    for(int k=0;k<DREAMS.length;k++){
        double a=k*Math.PI/3+Math.PI/6;final Material mat=DREAMS[k];
        ItemDisplay d=h.w.spawn(at(Math.cos(a)*62,12+k%3*4,Math.sin(a)*62),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(new ItemStack(mat));e.setBrightness(new Display.Brightness(15,15));e.setViewRange(4f);});
        var tr=d.getTransformation();tr.getScale().set(14f);d.setTransformation(tr);dreams.add(d);m.parts.add(d);
    }
 }
 void giver(int i){
    if(givers[i]!=null)return;
    // every quest giver is an animal friend
    LivingEntity g=switch(i){
        case 0->{Rabbit a=h.npc(camp(i,0),Rabbit.class,1.6,"§e"+GIVERS[i]);a.setRabbitType(Rabbit.Type.GOLD);yield a;}
        case 1->h.npc(camp(i,0),MushroomCow.class,.8,"§e"+GIVERS[i]);
        case 2->h.npc(camp(i,0),PolarBear.class,.65,"§e"+GIVERS[i]);
        case 3->{Parrot a=h.npc(camp(i,0),Parrot.class,1.6,"§e"+GIVERS[i]);a.setVariant(Parrot.Variant.RED);yield a;}
        case 4->{Fox a=h.npc(camp(i,0),Fox.class,1.2,"§e"+GIVERS[i]);a.setFoxType(Fox.Type.RED);yield a;}
        default->h.npc(camp(i,0),Frog.class,1.6,"§e"+GIVERS[i]);
    };
    givers[i]=g;m.parts.add(g);
    TextDisplay t=h.w.spawn(at(BrawlArena.CAMPS[i][0],4.7,BrawlArena.CAMPS[i][1]),TextDisplay.class,e->{e.setPersistent(false);});
    t.setBillboard(Display.Billboard.CENTER);t.setBackgroundColor(Color.fromARGB(220,25,18,45));t.setShadowed(true);
    t.setBrightness(new Display.Brightness(15,15));var tr=t.getTransformation();tr.getScale().set(1.25f);t.setTransformation(tr);
    asks[i]=t;m.parts.add(t);
    ItemDisplay icon=h.w.spawn(at(BrawlArena.CAMPS[i][0],2.45,BrawlArena.CAMPS[i][1]),ItemDisplay.class,e->{e.setPersistent(false);});
    icon.setBillboard(Display.Billboard.VERTICAL);icon.setBrightness(new Display.Brightness(15,15));
    var it=icon.getTransformation();it.getScale().set(.9f);icon.setTransformation(it);
    wantIcons[i]=icon;m.parts.add(icon);
 }
 /** A new request (never one this player already found); it hides in a random bush. Bots skip islet bushes. */
 void quest(Fighter f){
    f.carrying=false;f.searched.clear();
    List<Integer> fresh=new ArrayList<>();for(int k=0;k<WANTS[f.home].length;k++)if(!f.asked.contains(k))fresh.add(k);
    if(fresh.isEmpty()){f.asked.clear();for(int k=0;k<WANTS[f.home].length;k++)if(k!=f.want)fresh.add(k);}
    f.want=fresh.get(rng.nextInt(fresh.size()));f.asked.add(f.want);
    hide(f);
    asks[f.home].setText("§e§l"+GIVERS[f.home]+"\n§fPlease find my §d"+WANTS[f.home][f.want]+"§f!\n§7Follow the arrow • right-click bushes\n§6✦ "+f.items+" returned");
    wantIcons[f.home].setItemStack(new ItemStack(WANT_ICONS[f.home][f.want]));
 }
 void hide(Fighter f){
    Set<Integer> used=new HashSet<>();for(Fighter o:order)if(o!=f)used.add(o.bush);
    int n=BrawlArena.BUSHES.size(),pick;
    for(int tries=0;;tries++){
        pick=rng.nextInt(n);
        if(tries>200)break;
        if(used.contains(pick)||pick==f.bush)continue;
        if(!(f.body instanceof Player)&&BrawlArena.sky(pick))continue;
        break;
    }
    f.bush=pick;
 }
 boolean alive(Player p){return fighters.containsKey(p);}
 boolean active(Fighter f){return f!=null&&h.t>=m.begin&&finishAt==0&&phase!=1;}
 String name(LivingEntity e){return e instanceof Player p?p.getName():e.getCustomName();}
 void items(Player p){
    Fighter f=fighters.get(p);if(f==null)return;
    p.getInventory().setItem(1,h.item(p,BLAZE_ROD,"§bStar Wand §7• right-click","wand_comet","§fA little star bolt that nudges","§7Recharges in a second"));
    Integer s=f.spells.peekFirst();
    if(s==null)p.getInventory().setItem(2,h.item(p,GRAY_DYE,"§7No Star Spell",null,"§fReturn an item to your quest giver","§for grab a spell orb to get one"));
    else{
        ItemStack it=h.item(p,SPELL_ITEMS[s],"§d✦ "+SPELLS[s]+(f.spells.size()>1?" §7(+"+(f.spells.size()-1)+" more)":"")+" §7• right-click",SPELL_MODELS[s],"§f"+SPELL_TIPS[s],"§7One use");
        it.setAmount(f.spells.size());p.getInventory().setItem(2,it);
    }
    p.getInventory().setItem(3,h.item(p,WOODEN_SWORD,"§6Paw shove",null,"§fLeft-click near an animal to push them"));
 }

 // -------------------------------------------------------------- searching and delivering
 boolean loot(Player p,org.bukkit.block.Block b){
    if(b==null)return false;
    Fighter f=fighters.get(p);if(!active(f)||phase!=0)return false;
    int k=BrawlArena.bushAt(b.getX()-m.cx,b.getY()-100,b.getZ());
    if(k<0||!b.getType().name().contains("LEAVES"))return false;
    if(p.getLocation().distanceSquared(b.getLocation())>20)return true;
    beginSearch(f,k);return true;
 }
 void beginSearch(Fighter f,int k){
    if(f.searching>=0||h.t<f.searchAt||f.carrying)return;
    f.searching=k;f.searchEnd=h.t+(f.body instanceof Player?16:30);
    if(f.body instanceof Player p)h.toast(p,"§aRummaging…");
 }
 Location bushLoc(int k){int[] b=BrawlArena.BUSHES.get(k);return at(b[1],b[3]-1,b[2]);}
 void searchTick(Fighter f){
    if(f.searching<0)return;
    Location l=bushLoc(f.searching);
    if(f.body.getLocation().distanceSquared(l)>30||phase!=0){f.searching=-1;return;}
    if(h.t%3==0){
        BlockData bd=l.getBlock().getType().isAir()?OAK_LEAVES.createBlockData():l.getBlock().getBlockData();
        h.w.spawnParticle(Particle.BLOCK,l,8,.8,.5,.8,0,bd);
        h.w.playSound(l,Sound.BLOCK_AZALEA_LEAVES_HIT,.6f,.8f+rng.nextFloat()*.4f);
    }
    if(h.t<f.searchEnd)return;
    int k=f.searching;f.searching=-1;f.searchAt=h.t+6;f.searched.add(k);
    if(k==f.bush&&!f.carrying){
        found(f);
        h.w.spawnParticle(Particle.TOTEM_OF_UNDYING,l,30,.6,.6,.6,.25);
    }else if(f.body instanceof Player p)h.toast(p,"§7"+JUNK[rng.nextInt(JUNK.length)]+" • follow the arrow");
 }
 void found(Fighter f){
    f.carrying=true;
    if(f.body instanceof Player p){
        p.sendTitle("§d✦ Found the "+WANTS[f.home][f.want]+"!","§fCarry it back to "+GIVERS[f.home]+" • follow the arrow",2,50,8);
        p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.8f,1.6f);
    }
    if(f.prize!=null)f.prize.remove();
    boolean big=f.body instanceof Player;
    f.prize=h.w.spawn(f.body.getLocation().add(0,big?2.9:2.2,0),ItemDisplay.class,e->{e.setPersistent(false);});
    f.prize.setItemStack(new ItemStack(WANT_ICONS[f.home][f.want]));f.prize.setBillboard(Display.Billboard.VERTICAL);f.prize.setTeleportDuration(2);
    f.prize.setBrightness(new Display.Brightness(15,15));
    var tr=f.prize.getTransformation();tr.getScale().set(big?1.6f:1.2f);f.prize.setTransformation(tr);m.parts.add(f.prize);
    asks[f.home].setText("§e§l"+GIVERS[f.home]+"\n§aYou found my §d"+WANTS[f.home][f.want]+"§a!\n§fBring it here ✦ "+f.items+" returned");
 }
 void deliverTick(Fighter f){
    if(!f.carrying)return;
    if(f.prize!=null){
        // the prize wobbles over your head like you're hauling something far too big
        Location l=f.body.getLocation().add(0,(f.body instanceof Player?2.9:2.2)+Math.sin(h.t*.35)*.12,0);
        l.setYaw((float)(Math.sin(h.t*.2)*14));f.prize.teleport(l);
    }
    Location g=camp(f.home,0);
    if(phase!=0||f.body.getLocation().distanceSquared(g)>9)return;
    complete(f,true);
 }
 void complete(Fighter f,boolean atCamp){
    f.carrying=false;if(f.prize!=null){f.prize.remove();f.prize=null;}
    f.items++;
    String reward=reward(f);
    Location g=camp(f.home,0);
    h.w.spawnParticle(Particle.FIREWORK,g.clone().add(0,2,0),50,.6,.6,.6,.15);
    if(atCamp&&givers[f.home]!=null){givers[f.home].swingMainHand();h.w.playSound(g,Sound.ENTITY_VILLAGER_CELEBRATE,1,1.2f);}
    for(Player p:m.team)if(p!=f.body)h.toast(p,"§d"+name(f.body)+" §freturned an item • "+f.items+" total");
    if(f.body instanceof Player p){
        p.sendTitle("§6✦ Item returned! §f("+f.items+")","§f"+reward,3,50,10);
        p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.7f,1.3f);
        items(p);
    }
    quest(f);
 }
 /** Each return hands you a one-shot spell (stronger ones if you're behind) and armor every second return. */
 String reward(Fighter f){
    double avg=order.stream().mapToInt(o->o.items).average().orElse(0);
    int s=f.items<avg?new int[]{0,4,5,5}[rng.nextInt(4)]:rng.nextInt(SPELLS.length);
    String msg;
    if(f.spells.size()<3){f.spells.addLast(s);msg="Star Spell: "+SPELLS[s]+"! "+SPELL_TIPS[s];}
    else msg="Your spell pouch is full (3)";
    if(f.items%2==0&&f.armor<4){f.armor++;msg+=" • "+ARMOR[f.armor]+" armor";}
    return msg;
 }

 // -------------------------------------------------------------- shoving and magic (never damage)
 void melee(Player p){
    Fighter f=fighters.get(p);if(!active(f)||h.t<f.hitAt||f.stun>h.t||f.bubble>h.t)return;
    f.hitAt=h.t+12;
    Location o=p.getLocation();Vector dir=o.getDirection().setY(0).normalize();
    Fighter t=order.stream().filter(a->a!=f&&a.body.getLocation().distanceSquared(o)<=9
        &&dir.dot(a.body.getLocation().toVector().subtract(o.toVector()).setY(0).normalize())>.25)
        .min(Comparator.comparingDouble(a->a.body.getLocation().distanceSquared(o))).orElse(null);
    if(t!=null&&clear(o.clone().add(0,.6,0),t.body.getLocation().add(0,.6,0)))shove(t,f,fighting()?.85:.28,fighting()?.38:.18);
    h.w.playSound(o,Sound.ENTITY_PLAYER_ATTACK_SWEEP,.6f,1.5f);
 }
 boolean clear(Location a,Location b){
    Vector d=b.toVector().subtract(a.toVector());return d.lengthSquared()<.01||h.w.rayTraceBlocks(a,d.clone().normalize(),d.length(),FluidCollisionMode.NEVER,true)==null;
 }
 /** Star Wand: a basic bolt everyone has, with a short recharge. */
 void shoot(Player p){
    Fighter f=fighters.get(p);if(!active(f))return;
    bolt(f,p.getEyeLocation(),p.getEyeLocation().getDirection());
 }
 void bolt(Fighter f,Location start,Vector direction){
    if(h.t<f.boltAt||f.stun>h.t||f.bubble>h.t)return;
    f.boltAt=h.t+24;
    Fighter hit=beam(f,start,direction,Color.fromRGB(150,220,255),Particle.END_ROD,22);
    h.w.playSound(start,Sound.ENTITY_ILLUSIONER_CAST_SPELL,.5f,1.8f);
    if(hit!=null)shove(hit,f,fighting()?.75:.3,fighting()?.3:.2);
 }
 Fighter beam(Fighter f,Location start,Vector direction,Color color,Particle trail,double range){
    Vector dir=direction.clone().normalize();Particle.DustOptions dust=new Particle.DustOptions(color,1.3f);
    for(double d=.7;d<=range;d+=.4){
        Location l=start.clone().add(dir.clone().multiply(d));
        if(!l.getBlock().isPassable())return null;
        h.w.spawnParticle(Particle.DUST,l,1,0,0,0,0,dust);
        if(((int)(d*2.5))%3==0)h.w.spawnParticle(trail,l,1,.02,.02,.02,0);
        Fighter hit=order.stream().filter(a->a!=f&&a.body.getLocation().add(0,.5,0).distanceSquared(l)<1.3).findFirst().orElse(null);
        if(hit!=null)return hit;
    }
    return null;
 }
 /** Star Spell: one use each. */
 void spell(Player p){
    Fighter f=fighters.get(p);if(!active(f))return;
    if(f.spells.isEmpty()){h.toast(p,"§7No Star Spell • return an item"+(fighting()?" or grab a spell orb":""));return;}
    if(f.stun>h.t||f.bubble>h.t)return;
    cast(f,p.getEyeLocation(),p.getEyeLocation().getDirection());
    items(p);
 }
 void cast(Fighter f,Location start,Vector direction){
    Integer s=f.spells.pollFirst();if(s==null)return;
    double pw=fighting()?1:.45;
    Location o=f.body.getLocation();
    h.w.playSound(start,s==1?Sound.ENTITY_LIGHTNING_BOLT_IMPACT:s==0?Sound.ITEM_FIRECHARGE_USE:Sound.ENTITY_EVOKER_CAST_SPELL,.8f,1.4f);
    switch(s){
        case 3->{ // frost ring around you
            for(int k=0;k<40;k++){double a=k*Math.PI/20;h.w.spawnParticle(Particle.SNOWFLAKE,o.clone().add(Math.cos(a)*5,.4,Math.sin(a)*5),2,.1,.1,.1,0);}
            for(Fighter t:order)if(t!=f&&t.body.getLocation().distanceSquared(o)<36&&!safe(t)){t.slow=h.t+(fighting()?100:40);if(t.body instanceof Player tp)effects(tp,t);}
        }
        case 6->{f.shield=h.t+160;h.w.spawnParticle(Particle.END_ROD,o.clone().add(0,1,0),40,.6,.8,.6,.05);}
        case 7->{if(f.body instanceof Player p)p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,200,2,false,false,true));else f.slow=0;
            h.w.spawnParticle(Particle.CLOUD,o,20,.4,.2,.4,.05);}
        default->{
            Fighter t=beam(f,start,direction,SPELL_COLORS[s],trail(s),28);
            if(s==5)h.w.spawnParticle(Particle.EXPLOSION,t==null?start.clone().add(direction.clone().normalize().multiply(6)):t.body.getLocation(),1,0,0,0,0);
            if(t!=null)hex(t,f,s,pw);
        }
    }
 }
 static Particle trail(int w){return switch(w){case 0->Particle.FLAME;case 1->Particle.ELECTRIC_SPARK;case 2->Particle.CLOUD;case 3->Particle.SNOWFLAKE;case 4->Particle.BUBBLE_POP;default->Particle.END_ROD;};}
 void hex(Fighter t,Fighter from,int s,double pw){
    if(safe(t)){spark(t);return;}
    switch(s){
        case 0->{shove(t,from,1.5*pw,.5);t.stumble=h.t+40;}
        case 1->control(t,from,0,(int)(30*pw));
        case 2->{t.lift=h.t+(int)(35*pw);t.guard=t.lift+GUARD_TICKS;t.lastHitBy=order.indexOf(from);t.lastHitAt=h.t;}
        case 4->control(t,from,1,(int)(50*pw));
        default->shove(t,from,2.3*pw,.75);
    }
    if(t.body instanceof Player p)effects(p,t);
 }
 /** Stun or bubble: while it lasts and for a moment after, nobody can push the target. */
 void control(Fighter t,Fighter from,int kind,int ticks){
    if(kind==0)t.stun=h.t+ticks;else t.bubble=h.t+ticks;
    t.guard=h.t+ticks+40;t.lastHitBy=order.indexOf(from);t.lastHitAt=h.t;
 }
 void spark(Fighter t){h.w.spawnParticle(Particle.END_ROD,t.body.getLocation().add(0,.8,0),6,.3,.4,.3,.03);h.w.playSound(t.body.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.6f,1.6f);}
 void effects(Player p,Fighter t){
    if(t.stun>h.t||t.bubble>h.t)p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,Math.max(t.stun,t.bubble)-h.t,6,false,false,false));
    if(t.lift>h.t)p.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION,t.lift-h.t,3,false,false,false));
    if(t.slow>h.t)p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,t.slow-h.t,2,false,false,false));
 }
 void shove(Fighter t,Fighter from,double power,double up){
    if(safe(t)){spark(t);return;}
    Vector away=t.body.getLocation().toVector().subtract(from.body.getLocation().toVector()).setY(0);
    if(away.lengthSquared()<.01)away=from.body.getLocation().getDirection().setY(0);
    away.normalize();power*=1-GUARD[t.armor];
    t.lastHitBy=order.indexOf(from);t.lastHitAt=h.t;t.guard=h.t+GUARD_TICKS;
    h.w.spawnParticle(Particle.CRIT,t.body.getLocation().add(0,.6,0),8,.3,.3,.3,.06);
    h.w.playSound(t.body.getLocation(),Sound.ENTITY_SLIME_JUMP,.6f,1.4f);
    if(t.body instanceof Player p)p.setVelocity(away.multiply(power).setY(up));
    else{
        Location l=t.body.getLocation();double dist=power*2.4;
        for(double s=.5;s<=dist;s+=.5){Location n=l.clone().add(away.clone().multiply(.5));if(!n.getBlock().isPassable())break;l=n;}
        t.body.teleport(l);
    }
 }

 // -------------------------------------------------------------- falling, pads, crate, orbs, phases
 void fell(Fighter f){
    if(phase==2){
        Fighter by=f.lastHitBy>=0&&f.lastHitBy<order.size()&&h.t-f.lastHitAt<140?order.get(f.lastHitBy):null;
        if(by!=null&&by!=f){
            by.kos++;
            if(by.body instanceof Player bp){bp.sendTitle("","§6★ Knocked off "+name(f.body)+"! §f("+by.kos+")",0,30,6);bp.playSound(bp.getLocation(),Sound.ENTITY_EXPERIENCE_ORB_PICKUP,1,1.2f);}
        }
        for(Player p:m.team)if(p!=f.body)h.toast(p,"§d"+name(f.body)+" §ffell off"+(by!=null?" §7(pushed by §f"+name(by.body)+"§7)":""));
    }
    f.stun=0;f.bubble=0;f.lift=0;f.slow=0;
    if(f.carrying){f.carrying=false;if(f.prize!=null){f.prize.remove();f.prize=null;}hide(f);}
    f.shield=h.t+60;
    if(f.body instanceof Player p){h.travel(p,camp(f.home,4.5));h.toast(p,phase==2?"§cYou fell! §fBack at camp • 3s shield":"§7Whoops! Back to camp");p.setVelocity(new Vector());}
    else f.body.teleport(camp(f.home,4.5));
 }
 void pads(Fighter f){
    if(!(f.body instanceof Player p)||h.t<f.padAt)return;
    Location l=p.getLocation();
    var under=l.clone().subtract(0,.2,0).getBlock().getType();
    if(under!=MAGENTA_GLAZED_TERRACOTTA&&under!=PEARLESCENT_FROGLIGHT)return;
    for(int[] pd:BrawlArena.PADS){
        double dx=m.cx+pd[0]+.5-l.getX(),dz=pd[1]+.5-l.getZ();
        if(dx*dx+dz*dz>4.5)continue;
        double tx=m.cx+pd[3]+.5-l.getX(),tz=pd[4]+.5-l.getZ(),dist=Math.hypot(tx,tz);
        p.setVelocity(new Vector(tx/11.5,1.32,tz/11.5));
        f.padAt=h.t+20;
        h.w.playSound(l,Sound.ENTITY_BREEZE_JUMP,1,1.2f);
        h.w.spawnParticle(Particle.FIREWORK,l,20,.4,.1,.4,.1);
        return;
    }
 }
 void dropCrate(){
    crateLand=h.t+WARN;
    int gy=BrawlArena.ground(0,0);crateLoc=at(0,gy,0);
    crate=h.w.spawn(crateLoc.clone().add(0,36,0),ItemDisplay.class,e->{e.setPersistent(false);});
    crate.setItemStack(new ItemStack(ENDER_CHEST));crate.setBrightness(new Display.Brightness(15,15));crate.setTeleportDuration(3);
    var tr=crate.getTransformation();tr.getScale().set(1.6f);crate.setTransformation(tr);m.parts.add(crate);
    for(Player p:m.team){
        p.sendTitle("§e⭐ Star Crate incoming!","§fIt lands on the Starwell in the middle in 15s",4,60,10);
        p.playSound(p.getLocation(),Sound.BLOCK_BEACON_ACTIVATE,1,1.6f);
    }
 }
 void crateTick(){
    if(crate==null)return;
    int left=crateLand-h.t;
    Location l=crate.getLocation();
    if(left>0){
        l.setY(crateLoc.getY()+1+36.0*left/WARN);l.setYaw(h.t*5%360);crate.teleport(l);
        // a shrinking landing ring and a beam so everyone can see where to go
        if(h.t%2==0){double r=1.5+left/40.0;for(int k=0;k<24;k++){double a=k*Math.PI/12+h.t*.05;h.w.spawnParticle(Particle.DUST,crateLoc.clone().add(Math.cos(a)*r,.2,Math.sin(a)*r),1,0,0,0,0,new Particle.DustOptions(Color.fromRGB(255,220,80),1.5f));}}
        if(h.t%3==0)for(double y=0;y<36;y+=1.5)h.w.spawnParticle(Particle.END_ROD,crateLoc.clone().add(0,y,0),1,.05,0,.05,0);
        if(left%20==0&&left<=200)for(Player p:m.team){h.toast(p,"§e⭐ Star Crate lands in §l"+left/20+"§e • go to the middle!");p.playSound(p.getLocation(),Sound.BLOCK_NOTE_BLOCK_PLING,.6f,.8f+(10-left/20)*.08f);}
        return;
    }
    if(left==0){h.w.spawnParticle(Particle.FIREWORK,crateLoc.clone().add(0,1,0),60,1,.5,1,.2);h.w.playSound(crateLoc,Sound.BLOCK_ANVIL_LAND,.8f,1.4f);}
    l.setYaw(h.t*4%360);l.setY(crateLoc.getY()+.9+Math.sin(h.t*.15)*.15);crate.teleport(l);
    if(h.t%5==0)h.w.spawnParticle(Particle.WAX_ON,l,6,.5,.5,.5,0);
    for(Fighter f:order){
        if(f.body.getLocation().distanceSquared(l)>3.4)continue;
        crate.remove();crate=null;
        for(Fighter o:order)if(o!=f){
            o.stun=h.t+200;o.guard=o.stun+40;o.searching=-1;
            if(o.body instanceof Player op){effects(op,o);op.sendTitle("§b❄ Frozen for 10s!","§f"+name(f.body)+" grabbed the Star Crate",2,50,8);}
        }
        if(f.body instanceof Player p)p.sendTitle("§e⭐ Star Crate!","§fEveryone else is frozen for 10 seconds • go go go!",2,60,10);
        h.w.spawnParticle(Particle.FIREWORK,l,80,1,1,1,.2);h.w.playSound(l,Sound.ENTITY_PLAYER_LEVELUP,1,.8f);
        return;
    }
 }
 void orbTick(){
    if(h.t%100==0&&orbs.size()<4){
        int[] b=BrawlArena.BUSHES.get(rng.nextInt(BrawlArena.BUSHES.size()));
        int x,z,y;
        if(b[5]==1){x=b[1]+3;z=b[2];y=b[4];}
        else{double a=rng.nextDouble()*Math.PI*2;x=(int)Math.round(b[1]+Math.cos(a)*3.5);z=(int)Math.round(b[2]+Math.sin(a)*3.5);y=BrawlArena.ground(x,z);}
        ItemDisplay o=h.w.spawn(at(x,y+.8,z),ItemDisplay.class,e->{e.setPersistent(false);e.setItemStack(new ItemStack(NETHER_STAR));e.setBrightness(new Display.Brightness(15,15));e.setBillboard(Display.Billboard.VERTICAL);});
        var tr=o.getTransformation();tr.getScale().set(.9f);o.setTransformation(tr);orbs.add(o);m.parts.add(o);
    }
    for(Iterator<ItemDisplay> it=orbs.iterator();it.hasNext();){
        ItemDisplay o=it.next();Location l=o.getLocation();
        if(h.t%4==0)h.w.spawnParticle(Particle.DUST,l,3,.3,.3,.3,0,new Particle.DustOptions(Color.fromRGB(255,120,255),1.2f));
        for(Fighter f:order){
            if(f.body.getLocation().add(0,.5,0).distanceSquared(l)>2.6||f.spells.size()>=3)continue;
            int s=rng.nextInt(SPELLS.length);f.spells.addLast(s);o.remove();it.remove();
            h.w.playSound(l,Sound.ENTITY_ITEM_PICKUP,1,1.4f);
            if(f.body instanceof Player p){p.sendTitle("","§d✦ "+SPELLS[s]+"§f • "+SPELL_TIPS[s],0,35,6);items(p);}
            break;
        }
    }
 }
 void farewell(){
    phase=1;phaseAt=h.t;
    if(crate!=null){crate.remove();crate=null;}
    for(Fighter f:order){
        if(f.carrying){f.carrying=false;if(f.prize!=null){f.prize.remove();f.prize=null;}}f.searching=-1;
        if(f.body instanceof Player p){
            p.sendTitle("§e⏰ Time's up!","§fThe quest givers are saying goodbye…",4,60,10);
            p.playSound(p.getLocation(),Sound.BLOCK_BELL_USE,1,.8f);
        }
    }
    for(int i=0;i<6;i++)if(givers[i]!=null){asks[i].setText("§e§l"+GIVERS[i]+"\n§f"+GOODBYES[i]);wantIcons[i].setItemStack(new ItemStack(AIR));}
 }
 void farewellTick(){
    int age=h.t-phaseAt;
    for(int i=0;i<6;i++){
        LivingEntity g=givers[i];if(g==null||!g.isValid())continue;
        Location l=g.getLocation();
        if(age%8==0)g.swingMainHand();
        if(age%8==4)g.swingOffHand();
        if(age<60){
            Location c=at(0,0,0);Vector look=c.toVector().subtract(l.toVector());
            l.setDirection(look);l.setY(100+Math.abs(Math.sin(age*.3))*.35);g.teleport(l);
            if(age%10==0)h.w.spawnParticle(Particle.HEART,l.clone().add(0,2.2,0),1,.2,.1,.2,0);
        }else{
            l.add(0,.12,0);l.setYaw(l.getYaw()+12);g.teleport(l);asks[i].teleport(l.clone().add(0,2.7,0));
            h.w.spawnParticle(Particle.END_ROD,l.clone().add(0,.5,0),3,.2,.4,.2,.02);
            if(age==FAREWELL-1){h.w.spawnParticle(Particle.CLOUD,l.clone().add(0,1,0),30,.4,.6,.4,.05);g.remove();asks[i].remove();}
        }
    }
    if(age==70)for(Player p:m.team)p.playSound(p.getLocation(),Sound.ENTITY_ALLAY_ITEM_THROWN,1,1.2f);
    if(age>=FAREWELL){
        phase=2;phaseAt=h.t;
        for(Fighter f:order){
            if(f.spells.size()<3)f.spells.addLast(rng.nextInt(6));
            if(f.body instanceof Player p){
                p.sendTitle("§c§l☄ STAR RUMBLE!","§fKnock others off for ★ • falling just sends you home",3,60,10);
                p.playSound(p.getLocation(),Sound.EVENT_RAID_HORN,.7f,1.2f);items(p);
            }
        }
    }
 }

 // -------------------------------------------------------------- bots
 void walk(LivingEntity a,Location dest,double speed){
    Location loc=a.getLocation();Vector dir=dest.toVector().subtract(loc.toVector()).setY(0);
    if(dir.lengthSquared()<.05)return;dir.normalize().multiply(speed);
    for(double th:new double[]{0,.6,-.6,1.2,-1.2,1.9,-1.9}){
        Vector step=dir.clone().rotateAroundY(th);Location n=loc.clone().add(step);
        if(!n.getBlock().isPassable()){n.add(0,1,0);if(!n.getBlock().isPassable()||!n.clone().add(0,1,0).getBlock().isPassable())continue;}
        else if(n.clone().subtract(0,.3,0).getBlock().isPassable()){
            Location down=n.clone().subtract(0,1,0);
            if(down.clone().subtract(0,.3,0).getBlock().isPassable())continue;
            n=down;
        }
        n.setY(Math.floor(n.getY()+.01));n.setDirection(step);a.teleport(n);return;
    }
 }
 void bot(Fighter f){
    LivingEntity a=f.body;Location l=a.getLocation();
    if(f.lift>h.t){l.add(0,.11,0);a.teleport(l);return;}
    if(l.clone().subtract(0,.2,0).getBlock().isPassable()){
        Location down=l.clone().subtract(0,.4,0);if(down.getBlock().isPassable())a.teleport(down);else{l.setY(Math.floor(l.getY()));a.teleport(l);}return;
    }
    if(f.stun>h.t||f.bubble>h.t||phase==1)return;
    double speed=f.slow>h.t?.1:.22;
    if(f.stumble>h.t&&rng.nextInt(3)==0){walk(a,l.clone().add(rng.nextGaussian()*3,0,rng.nextGaussian()*3),speed);return;}
    Fighter foe=order.stream().filter(b->b!=f&&!safe(b)).min(Comparator.comparingDouble(b->b.body.getLocation().distanceSquared(l))).orElse(null);
    double fd=foe==null?999:foe.body.getLocation().distanceSquared(l);
    if(crate!=null&&crateLand-h.t<220){walk(a,crateLoc,speed);return;}
    if(phase==2){
        ItemDisplay orb=orbs.stream().filter(o->o.getLocation().distanceSquared(l)<100).findFirst().orElse(null);
        if(orb!=null&&f.spells.size()<3){walk(a,orb.getLocation(),speed);return;}
        if(Math.hypot(l.getX()-m.cx-.5,l.getZ()-.5)>30){walk(a,at(0,0,0),speed*1.2);return;}
        if(foe!=null&&fd<6&&h.t>=f.hitAt&&clear(l.clone().add(0,.6,0),foe.body.getLocation().add(0,.6,0))){f.hitAt=h.t+20;shove(foe,f,.7,.32);return;}
        if(foe!=null&&fd<160&&clear(l.clone().add(0,.65,0),foe.body.getLocation().add(0,.6,0))){
            Location o=l.clone().add(0,.65,0);Vector d=foe.body.getLocation().add(0,.55,0).toVector().subtract(o.toVector());
            d.add(new Vector(rng.nextGaussian()*.12,0,rng.nextGaussian()*.12).multiply(d.length()));
            if(!f.spells.isEmpty()&&rng.nextInt(30)==0)cast(f,o,d);else bolt(f,o,d);
        }
        if(foe!=null)walk(a,foe.body.getLocation(),speed);
        return;
    }
    if(foe!=null&&fd<4&&h.t>=f.hitAt){f.hitAt=h.t+40;shove(foe,f,.25,.15);}
    if(f.searching>=0)return;
    if(f.carrying){walk(a,camp(f.home,0),speed);return;}
    int[] b=BrawlArena.BUSHES.get(f.bush);Location target=at(b[1],0,b[2]);
    if(l.distanceSquared(target)<12){beginSearch(f,f.bush);return;}
    walk(a,target,speed);
 }

 // -------------------------------------------------------------- HUD and tick
 /** A compass strip with an arrow and a warmth hint (cold / warm / hot), never a distance. */
 String compass(Player p,Location target){
    Location l=p.getLocation();double dx=target.getX()-l.getX(),dz=target.getZ()-l.getZ();
    double want=Math.toDegrees(Math.atan2(-dx,dz)),diff=((want-l.getYaw())%360+540)%360-180;
    int i=Math.floorMod((int)Math.round(diff/45),8);
    double d=Math.hypot(dx,dz);
    String c=d<7?"§c§l":d<18?"§6§l":d<35?"§e§l":"§b§l";
    StringBuilder strip=new StringBuilder();
    for(int k=-6;k<=6;k++){
        double ang=k*15;
        strip.append(Math.abs(ang-diff)<7.5?c+"◆§r":k==0?"§f|":"§8·");
    }
    String warm=d<7?"§c§lHOT!":d<18?"§6warm":d<35?"§ecool":"§bcold";
    return c+ARROWS[i]+"  "+strip+"  "+c+ARROWS[i]+"§r "+warm;
 }
 void leave(Player p){p.resetPlayerTime();Fighter f=fighters.remove(p);if(f!=null){order.remove(f);if(f.bar!=null)f.bar.removeAll();if(f.prize!=null)f.prize.remove();}}
 void end(){
    for(Fighter f:order){if(f.bar!=null)f.bar.removeAll();if(f.body instanceof Player p)p.resetPlayerTime();}
 }
 void hud(Fighter f){
    if(!(f.body instanceof Player p))return;
    String title;double progress;
    if(phase==0){
        int left=Math.max(0,(m.begin+QUEST-h.t+19)/20);
        Location target;String what;
        if(f.carrying){target=camp(f.home,0);what="§aBring it to "+GIVERS[f.home];}
        else{target=bushLoc(f.bush);what="§dFind the "+WANTS[f.home][f.want];}
        if(crate!=null&&crateLand-h.t<220){target=crateLoc;what="§e⭐ Star Crate";}
        title=what+"   "+compass(p,target)+"   §7⏱ "+String.format("%d:%02d",left/60,left%60);
        progress=Math.max(0,Math.min(1,left/(QUEST/20.0)));
        f.bar.setColor(f.carrying?BarColor.GREEN:BarColor.PURPLE);
    }else if(phase==1){title="§e👋 Saying goodbye… get ready to rumble!";progress=1;}
    else{
        int left=Math.max(0,(phaseAt+RUMBLE-h.t+19)/20);
        Fighter lead=order.stream().max(Comparator.comparingInt(Fighter::score)).orElse(f);
        title="§c☄ STAR RUMBLE §f• ★ "+f.score()+"  §7leader §f"+name(lead.body)+" "+lead.score()+"   §7⏱ "+String.format("%d:%02d",left/60,left%60);
        progress=Math.max(0,Math.min(1,left/(RUMBLE/20.0)));f.bar.setColor(BarColor.RED);
    }
    f.bar.setTitle(title);f.bar.setProgress(progress);
    String status=f.stun>h.t?"   §b❄ frozen":f.bubble>h.t?"   §d◯ bubbled":h.t<f.shield?"   §e✦ shielded":"";
    String spell=f.spells.isEmpty()?"§7no spell":"§d✦ "+SPELLS[f.spells.peekFirst()]+(f.spells.size()>1?" +"+(f.spells.size()-1):"");
    String help=phase==0?(f.carrying?"§aCarry it home":"§fRight-click bushes to search"):"§fSlot 3: spell • left-click: shove";
    h.toast(p,help+"   §e✦ "+f.items+"   §b🛡 "+ARMOR[f.armor]+"   "+spell+status);
 }
 void tick(){
    if(finishAt>0){if(h.t>=finishAt)m.finish(true);return;}
    int age=h.t-m.begin;
    if(phase==0){
        for(int i=0;i<6;i++)if(givers[i]!=null&&h.t%10==0){
            var icon=wantIcons[i];var tr=icon.getTransformation();tr.getLeftRotation().rotationY(h.t*.05f);
            icon.setInterpolationDuration(10);icon.setInterpolationDelay(0);icon.setTransformation(tr);
        }
        if(age==70)for(Player p:m.team)p.sendTitle("§a① Follow the arrow","§fat the top of your screen",3,45,8);
        if(age==130)for(Player p:m.team)p.sendTitle("§a② Right-click bushes","§fto search for the lost item",3,45,8);
        if(age==190)for(Player p:m.team)p.sendTitle("§a③ Carry it home","§ffor a Star Spell!",3,45,8);
        for(int c:crates)if(h.t==c-WARN)dropCrate();
        if(h.t>=m.begin+QUEST)farewell();
    }else if(phase==1)farewellTick();
    else orbTick();
    crateTick();
    if(h.t%10==0){
        if(spire!=null){var tr=spire.getTransformation();tr.getLeftRotation().rotationY(h.t*.03f);spire.setInterpolationDuration(10);spire.setInterpolationDelay(0);spire.setTransformation(tr);}
        for(int k=0;k<dreams.size();k++){var d=dreams.get(k);var tr=d.getTransformation();tr.getLeftRotation().rotationYXZ(h.t*.01f+k,(float)Math.sin(h.t*.008+k)*.4f,0);
            tr.getTranslation().set(0,(float)Math.sin(h.t*.02+k)*1.5f,0);d.setInterpolationDuration(10);d.setInterpolationDelay(0);d.setTransformation(tr);}
    }
    if(h.t%8==0)h.w.spawnParticle(Particle.END_ROD,at(0,8,0),2,1.2,1.2,1.2,.02);
    for(Fighter f:new ArrayList<>(order)){
        Location l=f.body.getLocation();
        if(l.getY()<92){fell(f);continue;}
        if(f.stun>h.t&&h.t%4==0)h.w.spawnParticle(Particle.SNOWFLAKE,l.clone().add(0,.8,0),4,.3,.4,.3,.01);
        if(f.stumble>h.t&&h.t%3==0)h.w.spawnParticle(Particle.FLAME,l.clone().add(0,.5,0),2,.2,.3,.2,.01);
        if(f.bubble>h.t&&h.t%4==0)h.w.spawnParticle(Particle.DUST,l.clone().add(0,.6,0),10,.5,.5,.5,0,new Particle.DustOptions(Color.fromRGB(255,170,235),1.6f));
        if(f.slow>h.t&&h.t%5==0)h.w.spawnParticle(Particle.SNOWFLAKE,l.clone().add(0,.8,0),3,.3,.3,.3,.01);
        if(f.armor>0&&h.t%4==0){double a=h.t*.25+order.indexOf(f);
            h.w.spawnParticle(Particle.DUST,l.clone().add(Math.cos(a)*.65,.55,Math.sin(a)*.65),1,0,0,0,0,new Particle.DustOptions(ARMOR_COLORS[f.armor],1f));}
        if(h.t<f.shield&&h.t%4==0)h.w.spawnParticle(Particle.END_ROD,l.clone().add(0,.9,0),2,.4,.5,.4,.01);
        searchTick(f);deliverTick(f);pads(f);
        if(f.body instanceof Player p){
            if(f.stun>h.t&&h.t%20==0)effects(p,f);
            if(h.t%4==0)hud(f);
        }else bot(f);
    }
    if(phase==0&&h.t%6==0){Location s=at(rng.nextInt(80)-40,18+rng.nextInt(6),rng.nextInt(80)-40);
        h.w.spawnParticle(Particle.FIREWORK,s,3,.1,.1,.1,.02);h.w.spawnParticle(Particle.END_ROD,s,2,.2,.2,.2,.05);}
    boolean over=phase==2&&(h.t>=phaseAt+RUMBLE||h.t>=m.end)||order.isEmpty();
    if(over){
        Fighter top=order.stream().max(Comparator.comparingInt(Fighter::score).thenComparingInt(f->f.kos)).orElse(null);
        winner=top==null?null:top.body;
        for(Player p:m.team){
            p.sendTitle(winner==p?"§6Starfall champion!":"§dRound complete","§f"+(winner==null?"Nobody":name(winner))+" wins with ★ "+(top==null?0:top.score()),4,70,10);
            p.sendMessage("§d✦ Starfall results §7(items + knockouts):");
            order.stream().sorted(Comparator.comparingInt((Fighter f)->-f.score()))
                .forEach(f->p.sendMessage("  "+(f==top?"§6★ ":"§f")+name(f.body)+" §7• ★ "+f.score()+" §8("+f.items+" items, "+f.kos+" knockouts)"));
        }
        h.w.spawnParticle(Particle.FIREWORK,at(0,7,0),120,4,3,4,.18);finishAt=h.t+80;
        for(Fighter f:order)if(f.bar!=null)f.bar.setTitle("§6"+(winner==null?"Round over":name(winner)+" wins!"));
    }
 }
}
