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
 *  Quest phase (4 minutes): nobody can be hurt, hits only nudge. Your quest giver asks for something lost
 *  somewhere on the island; the compass on the boss bar points at the bush that hides it. Every item you
 *  bring back makes your wand, armor and shove stronger. A Star Crate drops mid-game: grab it to freeze
 *  everyone else for 10 seconds, score +1 and get your next item instantly.
 *  Then the quest givers wave goodbye and fly away, the island crumbles from the edges inward, and everyone
 *  tries to knock everyone else off. Last animal standing wins (ties go to whoever returned more). */
final class Brawl {
 final Arcade.Match m;final Hop h;
 static final int QUEST=20*240,FAREWELL=120,RING=28,FINAL_R=6,CLOUD=16;
 static final String[] WANDS={"Ember Wand","Storm Wand","Gust Wand","Frost Wand","Bubble Wand","Comet Wand"};
 static final String[] WAND_MODELS={"wand_ember","wand_storm","wand_gust","wand_frost","wand_bubble","wand_comet"};
 static final String[] WAND_TIPS={"fiery shove that makes them stumble","shocks and stuns","launches them into the air","freezes them slow","traps them in a bubble","huge knockback blast"};
 static final Color[] WAND_COLORS={Color.fromRGB(255,120,40),Color.fromRGB(255,240,90),Color.fromRGB(230,250,255),Color.fromRGB(120,220,255),Color.fromRGB(255,150,230),Color.fromRGB(190,120,255)};
 static final String[] ARMOR={"none","Leaf","Bark","Crystal","Starsteel"};
 static final double[] GUARD={0,.15,.27,.38,.48};
 static final Color[] ARMOR_COLORS={Color.WHITE,Color.fromRGB(120,220,90),Color.fromRGB(170,110,60),Color.fromRGB(160,200,255),Color.fromRGB(255,215,90)};
 static final String[] GIVERS={"Sunny the Gardener","Professor Morel","Frost the Fisher","Captain Saffron","Blossom the Tea Master","Old Moss"};
 static final String[] SKINS={"sunny","morel","frost","saffron","blossom","moss"};
 static final String[] GOODBYES={"Goodbye, little friends! ✦","Thank you for everything!","Stay safe up there! ❄","Fair winds, explorers!","May the blossoms guide you ✿","Farewell… hold on tight!"};
 static final String[][] WANTS={
    {"Golden Watering Can","Honey Jar","Lucky Seed Pouch","Sun Hat"},
    {"Glow Mushroom","Spore Lantern","Fairy Ring Stone","Truffle"},
    {"Snow Globe","Fishing Lure","Frozen Pearl","Mitten"},
    {"Compass Rose","Ancient Coin","Map Fragment","Spyglass"},
    {"Tea Cup","Silk Fan","Blossom Bell","Teapot"},
    {"Frog Crown","Moon Lily","Wizard Spectacles","Firefly Jar"}};
 static final Material[][] WANT_ICONS={
    {GOLDEN_HOE,HONEY_BOTTLE,BUNDLE,LEATHER_HELMET},
    {GLOW_BERRIES,LANTERN,AMETHYST_SHARD,BROWN_MUSHROOM},
    {SNOWBALL,FISHING_ROD,HEART_OF_THE_SEA,WHITE_WOOL},
    {COMPASS,GOLD_NUGGET,MAP,SPYGLASS},
    {FLOWER_POT,FEATHER,BELL,DECORATED_POT},
    {GOLDEN_HELMET,LILY_PAD,ENDER_EYE,GLASS_BOTTLE}};
 static final String[] JUNK={"Just a beetle 🐞","A soggy sock","Nothing but leaves","A sleepy snail","Acorn shells","A very confused worm","An old button"};
 static final String[] ARROWS={"⬆","⬈","➡","⬊","⬇","⬋","⬅","⬉"};

 static final class Fighter {
    final LivingEntity body;final int home;
    int items,armor,wand=-1,charges,want,bush=-1,shotAt,hitAt,searching=-1,searchEnd,searchAt;
    int stun,lift,slow,bubble,shield,stumble,lastHitBy=-1,lastHitAt;
    boolean out,carrying;
    final Set<Integer> searched=new HashSet<>();
    BossBar bar;ItemDisplay prize;
    Fighter(LivingEntity body,int home){this.body=body;this.home=home;}
 }
 final Map<LivingEntity,Fighter> fighters=new LinkedHashMap<>();
 final List<Fighter> order=new ArrayList<>();
 final Mannequin[] givers=new Mannequin[6];
 final TextDisplay[] asks=new TextDisplay[6];
 final ItemDisplay[] wantIcons=new ItemDisplay[6];
 LivingEntity winner;int finishAt;
 int phase;            // 0 quest, 1 farewell, 2 collapse
 int phaseAt,radius=48,crateAt1,crateAt2;
 ItemDisplay crate;Location crateLoc;
 final Random rng=new Random();
 static final List<int[]> COLUMNS=new ArrayList<>();      // x, z, distance*10, top
 static{
    for(int x=-BrawlArena.R;x<=BrawlArena.R;x++)for(int z=-BrawlArena.R;z<=BrawlArena.R;z++){
        int top=-999;for(int y=BrawlArena.YMAX;y>=BrawlArena.YMIN;y--)if(!BrawlArena.get(x,y,z).equals("minecraft:air")){top=y;break;}
        if(top>-999)COLUMNS.add(new int[]{x,z,(int)Math.round(Math.hypot(x,z)*10),top});
    }
 }
 Brawl(Arcade.Match match,Hop plugin){m=match;h=plugin;}

 Location at(double x,double y,double z){return new Location(h.w,m.cx+x+.5,100+y,z+.5);}
 Location camp(int i,double back){
    int[] c=BrawlArena.CAMPS[i];double a=BrawlArena.tip(i);
    Location l=at(c[0]-Math.cos(a)*back,0,c[1]-Math.sin(a)*back);
    l.setYaw((float)Math.toDegrees(Math.atan2(Math.cos(a),-Math.sin(a)))+180);return l;
 }
 double power(Fighter f){return Math.min(3,1+f.items*.2);}
 boolean fighting(){return phase==2;}

 // -------------------------------------------------------------- setup
 void restore(){
    // Put back any columns a previous match crumbled away, and lay out the spectator cloud.
    BlockData[] pal=BrawlArena.palette();
    for(int[] c:COLUMNS){
        if(!h.w.getBlockAt(m.cx+c[0],100+c[3],c[1]).getType().isAir())continue;
        for(int y=BrawlArena.YMIN;y<=BrawlArena.YMAX;y++){
            int k=Byte.toUnsignedInt(BrawlArena.VOL[((y-BrawlArena.YMIN)*BrawlArena.W+c[1]+BrawlArena.R)*BrawlArena.W+c[0]+BrawlArena.R]);
            h.w.getBlockAt(m.cx+c[0],100+y,c[1]).setBlockData(pal[k],false);
        }
    }
    for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++){
        double r=Math.hypot(x,z);
        if(r<5.2)h.w.getBlockAt(m.cx+x,100+CLOUD-1,z).setType(r<3.5?WHITE_WOOL:WHITE_CONCRETE_POWDER,false);
        if(r>=4.6&&r<5.6)h.w.getBlockAt(m.cx+x,100+CLOUD,z).setType(BARRIER,false);
    }
 }
 void start(){
    restore();
    int n=0;
    for(Player p:m.team){Fighter f=new Fighter(p,n++);fighters.put(p,f);order.add(f);}
    for(LivingEntity a:m.helpers){Fighter f=new Fighter(a,n++%6);fighters.put(a,f);order.add(f);}
    phaseAt=m.begin;crateAt1=m.begin+QUEST*38/100;crateAt2=m.begin+QUEST*72/100;
    for(Fighter f:order){
        giver(f.home);quest(f);
        if(f.body instanceof Player p){
            f.bar=Bukkit.createBossBar("",BarColor.PURPLE,BarStyle.SOLID);f.bar.addPlayer(p);
            p.setPlayerTime(12900,false);items(p);
            p.sendTitle("§d§lStarfall Showdown","§fFollow the compass • bring back what's lost",4,70,10);
            p.sendMessage("§d✦ Starfall » §f"+GIVERS[f.home]+" lost something somewhere on the island. The §ecompass§f at the top points to it. Right-click bushes to search, bring it back to your camp. Every item makes your §dwand§f, §barmor§f and shove stronger. §7Nobody can get hurt yet…§f in 4 minutes the island §ccollapses§f — knock everyone off and be the last one standing!");
        }
    }
 }
 void giver(int i){
    if(givers[i]!=null)return;
    Mannequin g=h.actor(camp(i,0),Mannequin.class,1.0);
    try{
        var prof=io.papermc.paper.datacomponent.item.ResolvableProfile.resolvableProfile().name(SKINS[i])
            .skinPatch(b->b.body(net.kyori.adventure.key.Key.key("petcraft","entity/starfall/"+SKINS[i]))).build();
        g.setProfile(prof);
    }catch(Throwable ignored){}
    g.setImmovable(true);g.setDescription(net.kyori.adventure.text.Component.text("Quest giver"));
    g.setCustomName("§e"+GIVERS[i]);g.setCustomNameVisible(true);
    givers[i]=g;m.parts.add(g);
    TextDisplay t=h.w.spawn(at(BrawlArena.CAMPS[i][0],4.7,BrawlArena.CAMPS[i][1]),TextDisplay.class,e->{e.setPersistent(false);});
    t.setBillboard(Display.Billboard.CENTER);t.setBackgroundColor(Color.fromARGB(220,25,18,45));t.setShadowed(true);
    t.setBrightness(new Display.Brightness(15,15));var tr=t.getTransformation();tr.getScale().set(1.25f);t.setTransformation(tr);
    asks[i]=t;m.parts.add(t);
    ItemDisplay icon=h.w.spawn(at(BrawlArena.CAMPS[i][0],2.45,BrawlArena.CAMPS[i][1]),ItemDisplay.class,e->{e.setPersistent(false);});
    icon.setBillboard(Display.Billboard.VERTICAL);icon.setBrightness(new Display.Brightness(15,15));
    var it=icon.getTransformation();it.getScale().set(.7f);icon.setTransformation(it);
    wantIcons[i]=icon;m.parts.add(icon);
 }
 /** A new request; the item hides in a random bush anywhere on the island. */
 void quest(Fighter f){
    f.want=rng.nextInt(4);f.carrying=false;f.searched.clear();
    Set<Integer> used=new HashSet<>();for(Fighter o:order)if(o!=f)used.add(o.bush);
    int pick;do pick=rng.nextInt(BrawlArena.BUSHES.size());while((used.contains(pick)||pick==f.bush)&&BrawlArena.BUSHES.size()>order.size()+1);
    f.bush=pick;
    asks[f.home].setText("§e§l"+GIVERS[f.home]+"\n§fPlease find my §d"+WANTS[f.home][f.want]+"§f!\n§7Follow your compass ✦ "+f.items+" returned");
    wantIcons[f.home].setItemStack(new ItemStack(WANT_ICONS[f.home][f.want]));
 }
 boolean alive(Player p){Fighter f=fighters.get(p);return f!=null&&!f.out;}
 boolean active(Fighter f){return f!=null&&!f.out&&h.t>=m.begin&&finishAt==0&&phase!=1;}
 String name(LivingEntity e){return e instanceof Player p?p.getName():e.getCustomName();}
 void items(Player p){
    Fighter f=fighters.get(p);if(f==null)return;
    String pw=String.format("%.1f",power(f));
    if(f.wand<0)p.getInventory().setItem(1,h.item(p,STICK,"§7No wand yet",null,"§fReturn an item to earn a magic wand"));
    else p.getInventory().setItem(1,h.item(p,BLAZE_ROD,"§d"+WANDS[f.wand]+" §7• "+f.charges+" • power x"+pw,WAND_MODELS[f.wand],"§fRight-click to cast","§7"+WAND_TIPS[f.wand],"§7Stronger with every item you return"));
    p.getInventory().setItem(2,h.item(p,WOODEN_SWORD,"§6Paw shove",null,"§fLeft-click near an animal to push them"));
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
 void searchTick(Fighter f){
    if(f.searching<0)return;
    int[] b=BrawlArena.BUSHES.get(f.searching);Location l=at(b[1],b[3]-1,b[2]);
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
    }else if(f.body instanceof Player p)h.toast(p,"§7"+JUNK[rng.nextInt(JUNK.length)]+" • check the compass");
 }
 void found(Fighter f){
    f.carrying=true;
    if(f.body instanceof Player p){
        p.sendTitle("§d✦ Found it!","§f"+WANTS[f.home][f.want]+" • bring it to "+GIVERS[f.home],2,40,8);
        p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.8f,1.6f);
    }
    if(f.prize!=null)f.prize.remove();
    f.prize=h.w.spawn(f.body.getLocation().add(0,2.1,0),ItemDisplay.class,e->{e.setPersistent(false);});
    f.prize.setItemStack(new ItemStack(WANT_ICONS[f.home][f.want]));f.prize.setBillboard(Display.Billboard.VERTICAL);f.prize.setTeleportDuration(2);
    var tr=f.prize.getTransformation();tr.getScale().set(.55f);f.prize.setTransformation(tr);m.parts.add(f.prize);
 }
 void deliverTick(Fighter f){
    if(!f.carrying)return;
    if(f.prize!=null)f.prize.teleport(f.body.getLocation().add(0,f.body instanceof Player?2.15:1.6,0));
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
 /** Rewards grow with every item: wands get more charges and power, armor climbs a tier. */
 String reward(Fighter f){
    int roll=f.wand<0?0:rng.nextInt(10);
    f.charges=Math.min(24,f.charges+4+f.items);
    if(roll<4){
        int w=rng.nextInt(WANDS.length);
        if(w==f.wand)return WANDS[w]+" powered up • x"+String.format("%.1f",power(f));
        f.wand=w;return "New "+WANDS[w]+"! "+WAND_TIPS[w];
    }
    if(roll<7&&f.armor<4){f.armor++;return ARMOR[f.armor]+" armor! Shrugs off "+(int)(GUARD[f.armor]*100)+"% of every shove";}
    int pick=rng.nextInt(3);
    if(f.body instanceof Player p){
        if(pick==0){p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,20*25,1,false,false,true));return "Zoomies! Speed for 25s";}
        if(pick==1){p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST,20*25,2,false,false,true));return "Spring paws! Super jump for 25s";}
    }
    f.shield=h.t+240;return "Star shield! Can't be pushed for 12s";
 }

 // -------------------------------------------------------------- shoving and magic (never damage)
 void melee(Player p){
    Fighter f=fighters.get(p);if(!active(f)||h.t<f.hitAt||f.stun>h.t||f.bubble>h.t)return;
    f.hitAt=h.t+12;
    Location o=p.getLocation();Vector dir=o.getDirection().setY(0).normalize();
    Fighter t=order.stream().filter(a->a!=f&&!a.out&&a.body.getLocation().distanceSquared(o)<=9
        &&dir.dot(a.body.getLocation().toVector().subtract(o.toVector()).setY(0).normalize())>.25)
        .min(Comparator.comparingDouble(a->a.body.getLocation().distanceSquared(o))).orElse(null);
    if(t!=null&&clear(o.clone().add(0,.6,0),t.body.getLocation().add(0,.6,0)))shove(t,f,fighting()?.55*power(f):.28,fighting()?.32:.18);
    h.w.playSound(o,Sound.ENTITY_PLAYER_ATTACK_SWEEP,.6f,1.5f);
 }
 boolean clear(Location a,Location b){
    Vector d=b.toVector().subtract(a.toVector());return d.lengthSquared()<.01||h.w.rayTraceBlocks(a,d.clone().normalize(),d.length(),FluidCollisionMode.NEVER,true)==null;
 }
 void shoot(Player p){
    Fighter f=fighters.get(p);if(!active(f))return;
    if(f.wand<0){h.toast(p,"§7No wand yet • return an item to "+GIVERS[f.home]);return;}
    cast(f,p.getEyeLocation(),p.getEyeLocation().getDirection());
 }
 void cast(Fighter f,Location start,Vector direction){
    if(f.wand<0||f.charges<=0||h.t<f.shotAt||f.stun>h.t||f.bubble>h.t){
        if(f.charges<=0&&f.wand>=0&&f.body instanceof Player p)h.toast(p,"§7Out of charges • return an item to recharge");
        return;
    }
    f.charges--;f.shotAt=h.t+(f.wand==5?30:16);if(f.body instanceof Player p)items(p);
    Vector dir=direction.clone().normalize();Fighter hit=null;Location end=start;
    Particle.DustOptions dust=new Particle.DustOptions(WAND_COLORS[f.wand],1.3f);
    for(double d=.7;d<=24;d+=.4){
        Location l=start.clone().add(dir.clone().multiply(d));end=l;
        if(!l.getBlock().isPassable())break;
        h.w.spawnParticle(Particle.DUST,l,1,0,0,0,0,dust);
        if(((int)(d*2.5))%3==0)h.w.spawnParticle(trail(f.wand),l,1,.02,.02,.02,0);
        hit=order.stream().filter(a->a!=f&&!a.out&&a.body.getLocation().add(0,.5,0).distanceSquared(l)<1.2).findFirst().orElse(null);
        if(hit!=null)break;
    }
    h.w.playSound(start,f.wand==1?Sound.ENTITY_LIGHTNING_BOLT_IMPACT:f.wand==0?Sound.ITEM_FIRECHARGE_USE:Sound.ENTITY_ILLUSIONER_CAST_SPELL,.7f,1.5f);
    if(f.wand==5)h.w.spawnParticle(Particle.EXPLOSION,end,1,0,0,0,0);
    if(hit!=null)magic(hit,f);
 }
 static Particle trail(int w){return switch(w){case 0->Particle.FLAME;case 1->Particle.ELECTRIC_SPARK;case 2->Particle.CLOUD;case 3->Particle.SNOWFLAKE;case 4->Particle.BUBBLE_POP;default->Particle.END_ROD;};}
 void magic(Fighter t,Fighter from){
    if(!fighting()){shove(t,from,.3,.2);return;}   // before the collapse every spell is just a harmless nudge
    double pw=power(from);int dur=(int)(20*pw);
    switch(from.wand){
        case 0->{shove(t,from,.75*pw,.35);t.stumble=h.t+dur*2;}
        case 1->{shove(t,from,.45*pw,.25);t.stun=h.t+(int)(18*pw);
            Fighter near=order.stream().filter(a->a!=t&&a!=from&&!a.out&&a.body.getLocation().distanceSquared(t.body.getLocation())<16).findFirst().orElse(null);
            if(near!=null){shove(near,from,.35*pw,.2);near.stun=h.t+12;line(t.body.getLocation().add(0,.6,0),near.body.getLocation().add(0,.6,0),Particle.ELECTRIC_SPARK);}}
        case 2->{shove(t,from,.4*pw,.2);t.lift=h.t+(int)(30*pw);}
        case 3->{shove(t,from,.45*pw,.2);t.slow=h.t+dur*3;}
        case 4->{t.bubble=h.t+(int)(30*pw);}
        default->{shove(t,from,1.25*pw,.6);}
    }
    if(t.body instanceof Player p)effects(p,t);
 }
 void line(Location a,Location b,Particle pt){Vector d=b.toVector().subtract(a.toVector());int n=(int)(d.length()*3);for(int i=0;i<=n;i++)h.w.spawnParticle(pt,a.clone().add(d.clone().multiply(i/(double)Math.max(1,n))),1,0,0,0,0);}
 void effects(Player p,Fighter t){
    if(t.stun>h.t||t.bubble>h.t)p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,Math.max(t.stun,t.bubble)-h.t,6,false,false,false));
    if(t.lift>h.t)p.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION,t.lift-h.t,3,false,false,false));
    if(t.slow>h.t)p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,t.slow-h.t,2,false,false,false));
 }
 void shove(Fighter t,Fighter from,double power,double up){
    if(t.out||h.t<t.shield)return;
    Vector away=t.body.getLocation().toVector().subtract(from.body.getLocation().toVector()).setY(0);
    if(away.lengthSquared()<.01)away=from.body.getLocation().getDirection().setY(0);
    away.normalize();power*=1-GUARD[t.armor];
    t.lastHitBy=order.indexOf(from);t.lastHitAt=h.t;
    h.w.spawnParticle(Particle.CRIT,t.body.getLocation().add(0,.6,0),8,.3,.3,.3,.06);
    h.w.playSound(t.body.getLocation(),Sound.ENTITY_SLIME_JUMP,.6f,1.4f);
    if(t.body instanceof Player p)p.setVelocity(away.multiply(power).setY(up));
    else{
        Location l=t.body.getLocation();double dist=power*2.4;
        for(double s=.5;s<=dist;s+=.5){Location n=l.clone().add(away.clone().multiply(.5));if(!n.getBlock().isPassable())break;l=n;}
        t.body.teleport(l);
    }
 }

 // -------------------------------------------------------------- falling, crate, phases
 void fell(Fighter f){
    if(phase==2){
        f.out=true;
        Fighter by=f.lastHitBy>=0&&h.t-f.lastHitAt<120?order.get(f.lastHitBy):null;
        long left=order.stream().filter(o->!o.out).count();
        for(Player p:m.team)p.sendMessage("§d✦ Starfall » §f"+name(f.body)+" §7fell off"+(by!=null?" (pushed by §f"+name(by.body)+"§7)":"")+" • §f"+left+" left");
        if(f.body instanceof Player p){
            h.travel(p,at(0,CLOUD,0));m.frozen.add(p);if(f.bar!=null)f.bar.setTitle("§7You fell! Watching from the cloud…");
            p.sendTitle("§cYou fell!","§fWatch the finale from the cloud",2,50,8);
        }else f.body.remove();
        return;
    }
    // quest phase: no harm done, back to camp (a carried item hides again somewhere new)
    if(f.carrying){f.carrying=false;if(f.prize!=null){f.prize.remove();f.prize=null;}f.bush=rng.nextInt(BrawlArena.BUSHES.size());}
    if(f.body instanceof Player p){h.travel(p,camp(f.home,4.5));h.toast(p,"§7Whoops! Back to camp");}
    else f.body.teleport(camp(f.home,4.5));
 }
 void dropCrate(){
    int[] b=BrawlArena.BUSHES.get(rng.nextInt(BrawlArena.BUSHES.size()));
    double a=BrawlArena.tip(b[0]);
    int x=(int)Math.round(Math.cos(a)*(14+rng.nextInt(12))),z=(int)Math.round(Math.sin(a)*(14+rng.nextInt(12)));
    crateLoc=at(x,BrawlArena.ground(x,z),z);
    crate=h.w.spawn(crateLoc.clone().add(0,14,0),ItemDisplay.class,e->{e.setPersistent(false);});
    crate.setItemStack(new ItemStack(ENDER_CHEST));crate.setBrightness(new Display.Brightness(15,15));crate.setTeleportDuration(3);
    var tr=crate.getTransformation();tr.getScale().set(1.1f);crate.setTransformation(tr);m.parts.add(crate);
    for(Player p:m.team){
        p.sendTitle("§e⭐ Star Crate!","§fFirst to grab it freezes everyone for 10s",2,50,8);
        p.playSound(p.getLocation(),Sound.BLOCK_BEACON_ACTIVATE,1,1.6f);
    }
 }
 void crateTick(){
    if(crate==null)return;
    Location l=crate.getLocation();
    if(l.getY()>crateLoc.getY()+.6){l.subtract(0,.35,0);l.setYaw(h.t*6%360);crate.teleport(l);}
    else{l.setYaw(h.t*4%360);l.setY(crateLoc.getY()+.6+Math.sin(h.t*.15)*.15);crate.teleport(l);}
    if(h.t%3==0)for(double y=0;y<30;y+=1.5)h.w.spawnParticle(Particle.END_ROD,crateLoc.clone().add(0,y,0),1,.05,0,.05,0);
    if(h.t%5==0)h.w.spawnParticle(Particle.WAX_ON,l,6,.5,.5,.5,0);
    for(Fighter f:order){
        if(f.out||f.body.getLocation().distanceSquared(l)>3.2)continue;
        crate.remove();crate=null;
        f.items++;
        for(Fighter o:order)if(o!=f&&!o.out){o.stun=h.t+200;if(o.body instanceof Player op){effects(op,o);op.sendTitle("§b❄ Frozen!","§f"+name(f.body)+" grabbed the Star Crate",2,50,8);}}
        if(!f.carrying)found(f);
        if(f.body instanceof Player p){p.sendTitle("§e⭐ Star Crate!","§f+1 item • everyone frozen • your next item is in your paws",2,60,10);items(p);}
        h.w.spawnParticle(Particle.FIREWORK,l,80,1,1,1,.2);h.w.playSound(l,Sound.ENTITY_PLAYER_LEVELUP,1,.8f);
        asks[f.home].setText("§e§l"+GIVERS[f.home]+"\n§fYou found my §d"+WANTS[f.home][f.want]+"§f!\n§7Bring it here ✦ "+f.items+" returned");
        return;
    }
 }
 void farewell(){
    phase=1;phaseAt=h.t;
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
        Mannequin g=givers[i];if(g==null||!g.isValid())continue;
        Location l=g.getLocation();
        if(age%8==0)g.swingMainHand();
        if(age%8==4)g.swingOffHand();
        if(age<60){
            // hop on the spot while waving, facing the island centre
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
        phase=2;phaseAt=h.t;radius=48;
        for(Player p:m.team){
            p.sendTitle("§c☄ The island is collapsing!","§fKnock them off • last one standing wins",3,60,10);
            p.playSound(p.getLocation(),Sound.ENTITY_WITHER_SPAWN,.5f,1.4f);
        }
        for(Fighter f:order)if(f.body instanceof Player p)items(p);
    }
 }
 void collapseTick(){
    int age=h.t-phaseAt;
    int target=Math.max(FINAL_R,48-age/RING);
    // warn the next ring, then drop it
    if(age%RING==RING/2)for(int[] c:COLUMNS)if(c[2]>=(target-1)*10&&c[2]<target*10&&rng.nextInt(3)==0){
        Location l=at(c[0],c[3]+1,c[1]);
        h.w.spawnParticle(Particle.BLOCK,l,4,.4,.1,.4,0,h.w.getBlockAt(m.cx+c[0],100+c[3],c[1]).getBlockData());
    }
    if(target<radius){
        radius=target;int falling=0;
        for(int[] c:COLUMNS){
            if(c[2]<radius*10)continue;
            var top=h.w.getBlockAt(m.cx+c[0],100+c[3],c[1]);if(top.getType().isAir()&&c[2]<(radius+2)*10)continue;
            if(top.getType().isAir())continue;
            if(falling<10&&rng.nextInt(4)==0){
                FallingBlock fb=h.w.spawnFallingBlock(top.getLocation().add(.5,0,.5),top.getBlockData());
                fb.setDropItem(false);fb.setHurtEntities(false);fb.setCancelDrop(true);fb.setPersistent(false);
                fb.setVelocity(new Vector((rng.nextDouble()-.5)*.2,.15,(rng.nextDouble()-.5)*.2));falling++;
            }
            for(int y=BrawlArena.YMIN;y<=BrawlArena.YMAX;y++)h.w.getBlockAt(m.cx+c[0],100+y,c[1]).setType(AIR,false);
        }
        if(radius<48)for(Player p:m.team)p.playSound(p.getLocation(),Sound.BLOCK_GRAVEL_BREAK,.8f,.6f);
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
    Fighter foe=order.stream().filter(b->b!=f&&!b.out&&h.t>=b.shield).min(Comparator.comparingDouble(b->b.body.getLocation().distanceSquared(l))).orElse(null);
    double fd=foe==null?999:foe.body.getLocation().distanceSquared(l);
    if(phase==2){
        if(crate!=null){walk(a,crate.getLocation(),speed);return;}
        double r=Math.hypot(l.getX()-m.cx-.5,l.getZ()-.5);
        if(r>radius-3){walk(a,at(0,0,0),speed*1.2);return;}
        if(foe!=null&&fd<6&&h.t>=f.hitAt&&clear(l.clone().add(0,.6,0),foe.body.getLocation().add(0,.6,0))){f.hitAt=h.t+18;shove(foe,f,.5*power(f),.3);return;}
        if(foe!=null&&f.wand>=0&&f.charges>0&&fd<120&&h.t>=f.shotAt&&clear(l.clone().add(0,.65,0),foe.body.getLocation().add(0,.6,0))){
            Location o=l.clone().add(0,.65,0);Vector d=foe.body.getLocation().add(0,.55,0).toVector().subtract(o.toVector());
            d.add(new Vector(rng.nextGaussian()*.12,0,rng.nextGaussian()*.12).multiply(d.length()));cast(f,o,d);
        }
        if(foe!=null)walk(a,foe.body.getLocation(),speed);
        return;
    }
    if(crate!=null&&crate.getLocation().distanceSquared(l)<400){walk(a,crate.getLocation(),speed);return;}
    if(foe!=null&&fd<4&&h.t>=f.hitAt){f.hitAt=h.t+40;shove(foe,f,.25,.15);}
    if(f.searching>=0)return;
    if(f.carrying){walk(a,camp(f.home,0),speed);return;}
    int[] b=BrawlArena.BUSHES.get(f.bush);Location target=at(b[1],0,b[2]);
    if(l.distanceSquared(target)<12){beginSearch(f,f.bush);return;}
    walk(a,target,speed);
 }

 // -------------------------------------------------------------- HUD and tick
 String compass(Player p,Location target){
    Location l=p.getLocation();double dx=target.getX()-l.getX(),dz=target.getZ()-l.getZ();
    double want=Math.toDegrees(Math.atan2(-dx,dz)),diff=((want-l.getYaw())%360+540)%360-180;
    int i=Math.floorMod((int)Math.round(diff/45),8);
    StringBuilder strip=new StringBuilder();
    for(int k=-6;k<=6;k++){
        double ang=k*15;
        strip.append(Math.abs(ang-diff)<7.5?"§e§l◆§r":k==0?"§f|":"§8·");
    }
    return "§e§l"+ARROWS[i]+"  "+strip+"  §e§l"+ARROWS[i]+"§r §f"+(int)Math.round(Math.hypot(dx,dz))+"m";
 }
 void leave(Player p){p.resetPlayerTime();m.frozen.remove(p);Fighter f=fighters.remove(p);if(f!=null){order.remove(f);if(f.bar!=null)f.bar.removeAll();if(f.prize!=null)f.prize.remove();}}
 void end(){
    for(Fighter f:order){if(f.bar!=null)f.bar.removeAll();if(f.body instanceof Player p){p.resetPlayerTime();m.frozen.remove(p);}}
    // rebuild the crumbled island a few hundred columns per tick so the next match finds it whole
    final int cx=m.cx;final Iterator<int[]> it=COLUMNS.iterator();final BlockData[] pal=BrawlArena.palette();
    Bukkit.getScheduler().runTaskTimer(h,task->{
        for(int n=0;n<300&&it.hasNext();n++){
            int[] c=it.next();
            if(!h.w.getBlockAt(cx+c[0],100+c[3],c[1]).getType().isAir())continue;
            for(int y=BrawlArena.YMIN;y<=BrawlArena.YMAX;y++){
                int k=Byte.toUnsignedInt(BrawlArena.VOL[((y-BrawlArena.YMIN)*BrawlArena.W+c[1]+BrawlArena.R)*BrawlArena.W+c[0]+BrawlArena.R]);
                h.w.getBlockAt(cx+c[0],100+y,c[1]).setBlockData(pal[k],false);
            }
        }
        if(!it.hasNext())task.cancel();
    },40L,1L);
 }
 void hud(Fighter f){
    if(!(f.body instanceof Player p))return;
    if(f.out)return;
    String title;double progress;
    if(phase==0){
        int left=Math.max(0,(m.begin+QUEST-h.t+19)/20);
        Location target;String what;
        if(f.carrying){target=camp(f.home,0);what="§a"+GIVERS[f.home];}
        else{int[] b=BrawlArena.BUSHES.get(f.bush);target=at(b[1],0,b[2]);what="§d"+WANTS[f.home][f.want];}
        if(crate!=null&&crate.getLocation().distanceSquared(p.getLocation())<900){target=crate.getLocation();what="§e⭐ Star Crate";}
        double d=target.distance(p.getLocation());
        title=what+"   "+compass(p,target)+"   §7⏱ "+String.format("%d:%02d",left/60,left%60);
        progress=Math.max(0,Math.min(1,1-d/70));
        f.bar.setColor(f.carrying?BarColor.GREEN:BarColor.PURPLE);
    }else if(phase==1){title="§e👋 Saying goodbye… get ready to push!";progress=1;}
    else{
        long left=order.stream().filter(o->!o.out).count();
        title="§c☄ COLLAPSING §f• stay on! "+compass(p,at(0,0,0))+" §7to the centre  §f"+left+" left";
        progress=radius/48.0;f.bar.setColor(BarColor.RED);
    }
    f.bar.setTitle(title);f.bar.setProgress(progress);
    String wand=f.wand<0?"§7no wand":"§d"+WANDS[f.wand]+" §f"+f.charges;
    h.toast(p,"§e✦ "+f.items+" returned   §b🛡 "+ARMOR[f.armor]+"   "+wand+"   §6power x"+String.format("%.1f",power(f))+(f.stun>h.t?"   §b❄ frozen":""));
 }
 void tick(){
    if(finishAt>0){if(h.t>=finishAt)m.finish(true);return;}
    if(phase==0){
        for(int i=0;i<6;i++)if(givers[i]!=null&&h.t%10==0){
            var icon=wantIcons[i];var tr=icon.getTransformation();tr.getLeftRotation().rotationY(h.t*.05f);
            icon.setInterpolationDuration(10);icon.setInterpolationDelay(0);icon.setTransformation(tr);
        }
        if(h.t==crateAt1||h.t==crateAt2)dropCrate();
        if(h.t>=m.begin+QUEST)farewell();
    }else if(phase==1)farewellTick();
    else collapseTick();
    crateTick();
    for(Fighter f:new ArrayList<>(order)){
        if(f.out)continue;
        Location l=f.body.getLocation();
        if(l.getY()<92){fell(f);continue;}
        if(f.stun>h.t&&h.t%4==0)h.w.spawnParticle(Particle.SNOWFLAKE,l.clone().add(0,.8,0),4,.3,.4,.3,.01);
        if(f.stumble>h.t&&h.t%3==0)h.w.spawnParticle(Particle.FLAME,l.clone().add(0,.5,0),2,.2,.3,.2,.01);
        if(f.bubble>h.t&&h.t%4==0)h.w.spawnParticle(Particle.DUST,l.clone().add(0,.6,0),10,.5,.5,.5,0,new Particle.DustOptions(Color.fromRGB(255,170,235),1.6f));
        if(f.slow>h.t&&h.t%5==0)h.w.spawnParticle(Particle.SNOWFLAKE,l.clone().add(0,.8,0),3,.3,.3,.3,.01);
        if(f.armor>0&&h.t%4==0){double a=h.t*.25+order.indexOf(f);
            h.w.spawnParticle(Particle.DUST,l.clone().add(Math.cos(a)*.65,.55,Math.sin(a)*.65),1,0,0,0,0,new Particle.DustOptions(ARMOR_COLORS[f.armor],1f));}
        if(h.t<f.shield&&h.t%4==0)h.w.spawnParticle(Particle.END_ROD,l.clone().add(0,.9,0),2,.4,.5,.4,.01);
        searchTick(f);deliverTick(f);
        if(f.body instanceof Player p){
            if(f.stun>h.t&&h.t%20==0)effects(p,f);
            if(h.t%4==0)hud(f);
        }else bot(f);
    }
    if(phase==0&&h.t%6==0){Location s=at(rng.nextInt(80)-40,18+rng.nextInt(6),rng.nextInt(80)-40);
        h.w.spawnParticle(Particle.FIREWORK,s,3,.1,.1,.1,.02);h.w.spawnParticle(Particle.END_ROD,s,2,.2,.2,.2,.05);}
    List<Fighter> standing=order.stream().filter(f->!f.out).toList();
    boolean over=phase==2&&(standing.size()<=1||h.t>=m.end||(radius<=FINAL_R&&h.t-phaseAt>(48-FINAL_R)*RING+20*25));
    if(over||standing.isEmpty()){
        Fighter top=standing.stream().max(Comparator.comparingInt(f->f.items)).orElse(order.stream().max(Comparator.comparingInt(f->f.items)).orElse(null));
        winner=top==null?null:top.body;
        for(Player p:m.team){
            p.sendTitle(winner==p?"§6Starfall champion!":"§dRound complete","§f"+(winner==null?"Nobody":name(winner))+" is the last one standing",4,70,10);
            p.sendMessage("§d✦ Starfall results:");
            order.stream().sorted(Comparator.comparing((Fighter f)->f.out).thenComparingInt(f->-f.items))
                .forEach(f->p.sendMessage("  "+(f.out?"§7":"§6★ ")+name(f.body)+" §7• "+f.items+" items returned"));
        }
        h.w.spawnParticle(Particle.FIREWORK,at(0,7,0),120,4,3,4,.18);finishAt=h.t+80;
        for(Fighter f:order)if(f.bar!=null)f.bar.setTitle("§6"+(winner==null?"Round over":name(winner)+" wins!"));
    }
 }
}
