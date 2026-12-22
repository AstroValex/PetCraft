package hop;

import java.util.*;
import org.bukkit.*;
import org.bukkit.boss.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import static org.bukkit.Material.*;

/** Starfall Showdown, the quest brawl on Starfall Isle.
 *  Every animal owns one point of the star. A quest giver at your camp asks for something lost in your garden;
 *  search the bushes (right-click), bring it back, and earn a reward: a magic wand (ember burns, storm shocks,
 *  gust launches into the air, frost slows, bubble traps, comet blasts), animal armor, or a power-up.
 *  Deliveries are worth 2 stars, knockouts 1. First to 12 stars, or the most when time runs out, wins. */
final class Brawl {
 final Arcade.Match m;final Hop h;
 static final int WIN=12;
 static final String[] WANDS={"Ember Wand","Storm Wand","Gust Wand","Frost Wand","Bubble Wand","Comet Wand"};
 static final String[] WAND_MODELS={"wand_ember","wand_storm","wand_gust","wand_frost","wand_bubble","wand_comet"};
 static final String[] WAND_TIPS={"burns for 3s","shocks and stuns","launches them into the air","freezes them slow","traps them in a bubble","huge blast and knockback"};
 static final Color[] WAND_COLORS={Color.fromRGB(255,120,40),Color.fromRGB(255,240,90),Color.fromRGB(230,250,255),Color.fromRGB(120,220,255),Color.fromRGB(255,150,230),Color.fromRGB(190,120,255)};
 static final String[] ARMOR={"none","Leaf","Bark","Crystal","Starsteel"};
 static final double[] GUARD={0,.15,.25,.35,.45};
 static final Color[] ARMOR_COLORS={Color.WHITE,Color.fromRGB(120,220,90),Color.fromRGB(170,110,60),Color.fromRGB(160,200,255),Color.fromRGB(255,215,90)};
 static final String[] GIVERS={"Sunny the Gardener","Professor Morel","Frost the Fisher","Captain Saffron","Blossom the Tea Master","Old Moss"};
 static final String[] SKINS={"sunny","morel","frost","saffron","blossom","moss"};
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

 static final class Fighter {
    final LivingEntity body;final int home;
    int hp=100,armor,wand=-1,charges,stars,kos,want,bush=-1,lastBush=-1,hitAt,shotAt,searchAt,searching=-1,searchEnd;
    int burn,stun,lift,slow,bubble,guard,respawn,lastHitBy=-1,lastHitAt,speedUntil;
    boolean out,carrying;double floatY;
    final Set<Integer> searched=new HashSet<>();
    BossBar bar;ItemDisplay prize;
    // bot brain
    int goalBush=-1,idle;Location goal;
    Fighter(LivingEntity body,int home){this.body=body;this.home=home;}
 }
 final Map<LivingEntity,Fighter> fighters=new LinkedHashMap<>();
 final List<Fighter> order=new ArrayList<>();
 final Mannequin[] givers=new Mannequin[6];
 final TextDisplay[] asks=new TextDisplay[6];
 final ItemDisplay[] wantIcons=new ItemDisplay[6];
 LivingEntity winner;int finishAt;
 final Random rng=new Random();
 Brawl(Arcade.Match match,Hop plugin){m=match;h=plugin;}

 Location at(double x,double y,double z){return new Location(h.w,m.cx+x+.5,100+y,z+.5);}
 Location camp(int i,double back){
    int[] c=BrawlArena.CAMPS[i];double a=BrawlArena.tip(i);
    Location l=at(c[0]-Math.cos(a)*back,0,c[1]-Math.sin(a)*back);
    l.setYaw((float)Math.toDegrees(Math.atan2(Math.cos(a),-Math.sin(a)))+180);return l;
 }
 Location spawn(int n){return camp(n%6,4.5);}

 void start(){
    int n=0;
    for(Player p:m.team){Fighter f=new Fighter(p,n++);fighters.put(p,f);order.add(f);}
    for(LivingEntity a:m.helpers){Fighter f=new Fighter(a,n++%6);fighters.put(a,f);order.add(f);}
    for(Fighter f:order){
        giver(f.home);quest(f);
        if(f.body instanceof Player p){
            f.bar=Bukkit.createBossBar("",BarColor.PURPLE,BarStyle.SOLID);f.bar.addPlayer(p);
            p.setPlayerTime(12900,false);
            items(p);
            p.sendTitle("§d§lStarfall Showdown","§f"+GIVERS[f.home]+" needs your help!",4,70,10);
            p.sendMessage("§d✦ Starfall » §fYou own the §e"+BrawlArena.THEMES[f.home]+"§f. Find what §e"+GIVERS[f.home]+"§f lost in your bushes (right-click a bush to search), bring it back for a §dwand§f, §barmor §for a §apower-up§f. Deliveries ★★, knockouts ★. First to "+WIN+" wins!");
        }
    }
 }
 void giver(int i){
    if(givers[i]!=null)return;
    Location l=camp(i,0);
    Mannequin g=h.actor(l,Mannequin.class,1.0);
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
 List<Integer> bushes(int wedge){
    List<Integer> out=new ArrayList<>();
    for(int k=0;k<BrawlArena.BUSHES.size();k++)if(BrawlArena.BUSHES.get(k)[0]==wedge)out.add(k);
    return out;
 }
 void quest(Fighter f){
    f.want=rng.nextInt(4);f.carrying=false;f.searched.clear();
    List<Integer> mine=bushes(f.home);mine.remove((Integer)f.lastBush);
    f.bush=mine.get(rng.nextInt(mine.size()));f.lastBush=f.bush;f.goalBush=-1;
    asks[f.home].setText("§e§l"+GIVERS[f.home]+"\n§fPlease find my §d"+WANTS[f.home][f.want]+"§f!\n§7It’s somewhere in the "+BrawlArena.THEMES[f.home]);
    wantIcons[f.home].setItemStack(new ItemStack(WANT_ICONS[f.home][f.want]));
 }
 boolean alive(Player p){Fighter f=fighters.get(p);return f!=null&&!f.out;}
 boolean active(Fighter f){return f!=null&&!f.out&&h.t>=m.begin&&finishAt==0;}
 String name(LivingEntity e){return e instanceof Player p?p.getName():e.getCustomName();}
 void items(Player p){
    Fighter f=fighters.get(p);if(f==null)return;
    if(f.wand<0)p.getInventory().setItem(1,h.item(p,STICK,"§7No wand yet",null,"§fBring your quest giver what they lost","§fto earn a magic wand"));
    else p.getInventory().setItem(1,h.item(p,BLAZE_ROD,"§d"+WANDS[f.wand]+" §7• "+f.charges+" charges",WAND_MODELS[f.wand],"§fRight-click to cast","§7"+WAND_TIPS[f.wand]));
    p.getInventory().setItem(2,h.item(p,WOODEN_SWORD,"§6Paw strike",null,"§fLeft-click near an opponent"));
 }

 // -------------------------------------------------------------- searching
 /** Right-click on a block: if it is part of a bush, rummage through it. */
 boolean loot(Player p,org.bukkit.block.Block b){
    if(b==null)return false;
    Fighter f=fighters.get(p);if(!active(f))return false;
    int k=BrawlArena.bushAt(b.getX()-m.cx,b.getY()-100,b.getZ());
    if(k<0||!b.getType().name().contains("LEAVES"))return false;
    if(p.getLocation().distanceSquared(b.getLocation())>20)return true;
    beginSearch(f,k);return true;
 }
 void beginSearch(Fighter f,int k){
    if(f.searching>=0||h.t<f.searchAt)return;
    f.searching=k;f.searchEnd=h.t+(f.body instanceof Player?18:28);
    if(f.body instanceof Player p)h.toast(p,"§aRummaging…");
 }
 void searchTick(Fighter f){
    if(f.searching<0)return;
    int[] b=BrawlArena.BUSHES.get(f.searching);Location l=at(b[1],b[3]-1,b[2]);
    if(f.body.getLocation().distanceSquared(l)>30){f.searching=-1;return;}
    if(h.t%3==0){
        h.w.spawnParticle(Particle.BLOCK,l,8,.8,.5,.8,0,l.getBlock().getType().isAir()?OAK_LEAVES.createBlockData():l.getBlock().getBlockData());
        h.w.playSound(l,Sound.BLOCK_AZALEA_LEAVES_HIT,.6f,.8f+rng.nextFloat()*.4f);
    }
    if(h.t<f.searchEnd)return;
    int k=f.searching;f.searching=-1;f.searchAt=h.t+6;f.searched.add(k);
    if(k==f.bush&&!f.carrying){
        f.carrying=true;
        if(f.body instanceof Player p){
            p.sendTitle("§d✦ Found it!","§f"+WANTS[f.home][f.want]+" • bring it to "+GIVERS[f.home],2,40,8);
            p.playSound(p.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,.8f,1.6f);
        }
        h.w.spawnParticle(Particle.TOTEM_OF_UNDYING,l,30,.6,.6,.6,.25);
        carry(f);
    }else if(f.body instanceof Player p){
        String junk=JUNK[rng.nextInt(JUNK.length)];
        if(rng.nextInt(6)==0){f.hp=Math.min(100,f.hp+15);junk="A berry snack! +15 ♥";}
        h.toast(p,"§7"+junk+(f.carrying?"":" • keep looking"));
    }
 }
 void carry(Fighter f){
    if(f.prize!=null)f.prize.remove();
    f.prize=h.w.spawn(f.body.getLocation().add(0,2.1,0),ItemDisplay.class,e->{e.setPersistent(false);});
    f.prize.setItemStack(new ItemStack(WANT_ICONS[f.home][f.want]));f.prize.setBillboard(Display.Billboard.VERTICAL);f.prize.setTeleportDuration(2);
    var tr=f.prize.getTransformation();tr.getScale().set(.55f);f.prize.setTransformation(tr);m.parts.add(f.prize);
 }
 void deliverTick(Fighter f){
    if(!f.carrying)return;
    if(f.prize!=null)f.prize.teleport(f.body.getLocation().add(0,f.body instanceof Player?2.15:1.6,0));
    Location g=camp(f.home,0);
    if(f.body.getLocation().distanceSquared(g)>9)return;
    f.carrying=false;if(f.prize!=null){f.prize.remove();f.prize=null;}
    f.stars+=2;
    String reward=reward(f);
    h.w.spawnParticle(Particle.FIREWORK,g.clone().add(0,2,0),50,.6,.6,.6,.15);
    h.w.playSound(g,Sound.ENTITY_VILLAGER_CELEBRATE,1,1.2f);
    for(Player p:m.team)if(p!=f.body)h.toast(p,"§d"+name(f.body)+" §fcompleted a quest ★★");
    if(f.body instanceof Player p){
        p.sendTitle("§6★★ Quest complete!","§f"+reward,3,50,10);
        p.playSound(p.getLocation(),Sound.UI_TOAST_CHALLENGE_COMPLETE,.7f,1.3f);
        items(p);
    }
    quest(f);
 }
 String reward(Fighter f){
    int roll=f.wand<0?0:rng.nextInt(10);
    if(roll<4){
        int w=rng.nextInt(WANDS.length);
        if(w==f.wand){f.charges=Math.min(20,f.charges+8);return WANDS[w]+" recharged • "+f.charges+" charges";}
        f.wand=w;f.charges=8;return "New "+WANDS[w]+"! "+WAND_TIPS[w];
    }
    if(roll<7&&f.armor<4){f.armor++;return ARMOR[f.armor]+" armor! Blocks "+(int)(GUARD[f.armor]*100)+"% damage";}
    int pick=rng.nextInt(3);
    if(f.body instanceof Player p){
        if(pick==0){p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,20*25,1,false,false,true));f.hp=100;return "Zoomies! Speed for 25s and full health";}
        if(pick==1){p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST,20*25,2,false,false,true));f.hp=100;return "Spring paws! Super jump for 25s";}
    }
    f.hp=100;f.guard=h.t+200;return "Star shield! Untouchable for 10s";
 }

 // -------------------------------------------------------------- fighting
 void melee(Player p){
    Fighter f=fighters.get(p);if(!active(f)||h.t<f.hitAt||f.stun>h.t||f.bubble>h.t)return;
    f.hitAt=h.t+12;
    Location o=p.getLocation();Vector dir=o.getDirection().setY(0).normalize();
    Fighter t=order.stream().filter(a->a!=f&&!a.out&&a.body.getLocation().distanceSquared(o)<=9
        &&dir.dot(a.body.getLocation().toVector().subtract(o.toVector()).setY(0).normalize())>.25)
        .min(Comparator.comparingDouble(a->a.body.getLocation().distanceSquared(o))).orElse(null);
    if(t!=null&&clear(o.clone().add(0,.6,0),t.body.getLocation().add(0,.6,0))){damage(t,9,f);push(t,f,.45,.25);}
    h.w.playSound(o,Sound.ENTITY_PLAYER_ATTACK_SWEEP,.6f,1.5f);
 }
 boolean clear(Location a,Location b){
    Vector d=b.toVector().subtract(a.toVector());return d.lengthSquared()<.01||h.w.rayTraceBlocks(a,d.clone().normalize(),d.length(),FluidCollisionMode.NEVER,true)==null;
 }
 void shoot(Player p){
    Fighter f=fighters.get(p);if(!active(f))return;
    if(f.wand<0){h.toast(p,"§7No wand yet • finish a quest for "+GIVERS[f.home]);return;}
    cast(f,p.getEyeLocation(),p.getEyeLocation().getDirection());
 }
 void cast(Fighter f,Location start,Vector direction){
    if(f.wand<0||f.charges<=0||h.t<f.shotAt||f.stun>h.t||f.bubble>h.t){
        if(f.charges<=0&&f.wand>=0&&f.body instanceof Player p)h.toast(p,"§7Out of charges • finish a quest to recharge");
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
    switch(from.wand){
        case 0->{damage(t,10,from);t.burn=h.t+60;}
        case 1->{damage(t,15,from);t.stun=h.t+24;
            Fighter near=order.stream().filter(a->a!=t&&a!=from&&!a.out&&a.body.getLocation().distanceSquared(t.body.getLocation())<16).findFirst().orElse(null);
            if(near!=null){damage(near,8,from);near.stun=h.t+14;line(t.body.getLocation().add(0,.6,0),near.body.getLocation().add(0,.6,0),Particle.ELECTRIC_SPARK);}}
        case 2->{damage(t,6,from);t.lift=h.t+40;}
        case 3->{damage(t,11,from);t.slow=h.t+70;}
        case 4->{damage(t,5,from);t.bubble=h.t+44;}
        default->{damage(t,24,from);push(t,from,1.2,.55);}
    }
    if(t.body instanceof Player p)effects(p,t);
 }
 void line(Location a,Location b,Particle pt){Vector d=b.toVector().subtract(a.toVector());int n=(int)(d.length()*3);for(int i=0;i<=n;i++)h.w.spawnParticle(pt,a.clone().add(d.clone().multiply(i/(double)Math.max(1,n))),1,0,0,0,0);}
 void effects(Player p,Fighter t){
    if(t.stun>h.t||t.bubble>h.t)p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,Math.max(t.stun,t.bubble)-h.t,6,false,false,false));
    if(t.lift>h.t)p.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION,t.lift-h.t,3,false,false,false));
    if(t.slow>h.t)p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS,t.slow-h.t,2,false,false,false));
 }
 void push(Fighter t,Fighter from,double power,double up){
    Vector away=t.body.getLocation().toVector().subtract(from.body.getLocation().toVector()).setY(0);
    if(away.lengthSquared()<.01)return;away.normalize();
    if(t.body instanceof Player p)p.setVelocity(away.multiply(power).setY(up));
    else{Location l=t.body.getLocation().add(away.multiply(power*2.2));if(l.getBlock().isPassable())t.body.teleport(l);}
 }
 void damage(Fighter f,int amount,Fighter by){
    if(f.out||h.t<f.guard)return;
    int actual=(int)Math.max(1,Math.round(amount*(1-GUARD[f.armor])));
    f.hp=Math.max(0,f.hp-actual);
    if(by!=null){f.lastHitBy=order.indexOf(by);f.lastHitAt=h.t;}
    Location l=f.body.getLocation();h.w.spawnParticle(Particle.CRIT,l.clone().add(0,.6,0),10,.3,.3,.3,.08);
    h.w.playSound(l,Sound.ENTITY_PLAYER_HURT_SWEET_BERRY_BUSH,.6f,1.6f);
    if(f.hp==0)knockout(f,by);
 }
 void knockout(Fighter f,Fighter by){
    if(f.out)return;
    f.out=true;f.respawn=h.t+100;f.burn=f.stun=f.lift=f.slow=f.bubble=0;
    if(by==null&&f.lastHitBy>=0&&h.t-f.lastHitAt<120)by=order.get(f.lastHitBy);
    if(by!=null&&by!=f){by.stars++;by.kos++;if(by.body instanceof Player bp){bp.playSound(bp.getLocation(),Sound.ENTITY_ARROW_HIT_PLAYER,1,1.2f);h.toast(bp,"§6★ Knockout! §f"+name(f.body));}}
    Location l=f.body.getLocation();h.w.spawnParticle(Particle.FIREWORK,l.add(0,.7,0),26,.5,.5,.5,.12);
    for(Player p:m.team)p.sendMessage("§d✦ Starfall » §f"+name(f.body)+" §7was knocked out"+(by!=null&&by!=f?" by §f"+name(by.body):""));
    if(f.carrying){f.carrying=false;if(f.prize!=null){f.prize.remove();f.prize=null;}
        List<Integer> mine=bushes(f.home);f.bush=mine.get(rng.nextInt(mine.size()));f.searched.clear();}
    if(f.body instanceof Player p){
        h.travel(p,camp(f.home,4.5));m.frozen.add(p);
        p.sendTitle("§dKnocked out","§fBack in 5 seconds"+(f.carrying?"":""),2,40,6);
    }else f.body.teleport(camp(f.home,4.5));
 }
 void respawnTick(Fighter f){
    if(!f.out||h.t<f.respawn)return;
    f.out=false;f.hp=100;f.guard=h.t+60;
    if(f.body instanceof Player p){m.frozen.remove(p);p.sendTitle("","§aBack in the game!",2,20,5);h.travel(p,camp(f.home,4.5));}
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
            if(down.clone().subtract(0,.3,0).getBlock().isPassable())continue;   // never walk off the island
            n=down;
        }
        n.setY(Math.floor(n.getY()+.01));n.setDirection(step);a.teleport(n);return;
    }
 }
 void bot(Fighter f){
    LivingEntity a=f.body;Location l=a.getLocation();
    if(f.stun>h.t||f.bubble>h.t)return;
    if(f.lift>h.t){l.add(0,.11,0);a.teleport(l);return;}
    if(f.floatY>0||l.clone().subtract(0,.2,0).getBlock().isPassable()){
        Location down=l.clone().subtract(0,.35,0);if(down.getBlock().isPassable())a.teleport(down);else{l.setY(Math.floor(l.getY()));a.teleport(l);}return;
    }
    double speed=f.slow>h.t?.12:.27;
    // fight anything close by
    Fighter foe=order.stream().filter(b->b!=f&&!b.out&&h.t>=b.guard).min(Comparator.comparingDouble(b->b.body.getLocation().distanceSquared(l))).orElse(null);
    double fd=foe==null?999:foe.body.getLocation().distanceSquared(l);
    if(foe!=null&&fd<6&&h.t>=f.hitAt&&clear(l.clone().add(0,.6,0),foe.body.getLocation().add(0,.6,0))){f.hitAt=h.t+16;damage(foe,8,f);push(foe,f,.4,.22);return;}
    if(foe!=null&&f.wand>=0&&f.charges>0&&fd<120&&h.t>=f.shotAt&&clear(l.clone().add(0,.65,0),foe.body.getLocation().add(0,.6,0))){
        Location o=l.clone().add(0,.65,0);Vector d=foe.body.getLocation().add(0,.55,0).toVector().subtract(o.toVector());
        d.add(new Vector(rng.nextGaussian()*.12,0,rng.nextGaussian()*.12).multiply(d.length()));cast(f,o,d);
    }
    if(f.searching>=0)return;
    if(f.carrying){walk(a,camp(f.home,0),speed);return;}
    boolean hunt=f.wand>=0&&f.charges>0&&foe!=null&&fd<220&&f.hp>45&&(h.t/200+order.indexOf(f))%3==0;
    if(hunt){walk(a,foe.body.getLocation(),speed);return;}
    if(f.goalBush<0||f.searched.contains(f.goalBush)){
        List<Integer> left=bushes(f.home);left.removeAll(f.searched);
        if(left.isEmpty()){f.searched.clear();left=bushes(f.home);}
        // bots get a little luckier the longer they look
        if(f.searched.size()>=4&&rng.nextInt(3)==0)f.goalBush=f.bush;
        else f.goalBush=left.get(rng.nextInt(left.size()));
    }
    int[] b=BrawlArena.BUSHES.get(f.goalBush);Location target=at(b[1],0,b[2]);
    if(l.distanceSquared(target)<12){beginSearch(f,f.goalBush);return;}
    walk(a,target,speed);
 }

 // -------------------------------------------------------------- tick
 void end(){for(Fighter f:order){if(f.bar!=null)f.bar.removeAll();if(f.body instanceof Player p)p.resetPlayerTime();}}
 void leave(Player p){p.resetPlayerTime();Fighter f=fighters.remove(p);if(f!=null){order.remove(f);if(f.bar!=null)f.bar.removeAll();if(f.prize!=null)f.prize.remove();}}
 Fighter leader(){return order.stream().max(Comparator.comparingInt((Fighter f)->f.stars).thenComparingInt(f->f.kos)).orElse(null);}
 void hud(Fighter f){
    if(!(f.body instanceof Player p))return;
    int seconds=Math.max(0,(m.end-h.t+19)/20);Fighter top=leader();
    String goal=f.carrying?"§aReturn to "+GIVERS[f.home]:"§fFind: §d"+WANTS[f.home][f.want];
    f.bar.setTitle("§e★ "+f.stars+"/"+WIN+"   "+goal+"   §7Leader: §f"+(top==null?"-":name(top.body))+" §e★"+(top==null?0:top.stars)+"   §f⏱ "+String.format("%d:%02d",seconds/60,seconds%60));
    f.bar.setProgress(Math.min(1,f.stars/(double)WIN));
    String wand=f.wand<0?"§7no wand":"§d"+WANDS[f.wand]+" §f"+f.charges;
    h.toast(p,"§c❤ "+f.hp+"   §b🛡 "+ARMOR[f.armor]+"   "+wand+(f.burn>h.t?"   §6🔥":"")+(f.slow>h.t?"   §b❄":""));
 }
 void tick(){
    if(finishAt>0){if(h.t>=finishAt){for(Fighter f:order)if(f.bar!=null)f.bar.removeAll();m.finish(true);}return;}
    for(int i=0;i<6;i++)if(givers[i]!=null&&h.t%10==0){
        var icon=wantIcons[i];var tr=icon.getTransformation();tr.getLeftRotation().rotationY(h.t*.05f);
        icon.setInterpolationDuration(10);icon.setInterpolationDelay(0);icon.setTransformation(tr);
    }
    for(Fighter f:new ArrayList<>(order)){
        respawnTick(f);if(f.out)continue;
        Location l=f.body.getLocation();
        if(l.getY()<90){knockout(f,null);continue;}
        if(f.burn>h.t&&h.t%20==0)damage(f,4,null);
        if(f.burn>h.t&&h.t%3==0)h.w.spawnParticle(Particle.FLAME,l.clone().add(0,.5,0),2,.2,.3,.2,.01);
        if(f.bubble>h.t&&h.t%4==0)h.w.spawnParticle(Particle.DUST,l.clone().add(0,.6,0),10,.5,.5,.5,0,new Particle.DustOptions(Color.fromRGB(255,170,235),1.6f));
        if(f.slow>h.t&&h.t%5==0)h.w.spawnParticle(Particle.SNOWFLAKE,l.clone().add(0,.8,0),3,.3,.3,.3,.01);
        if(f.armor>0&&h.t%4==0){double a=h.t*.25+order.indexOf(f);
            h.w.spawnParticle(Particle.DUST,l.clone().add(Math.cos(a)*.65,.55,Math.sin(a)*.65),1,0,0,0,0,new Particle.DustOptions(ARMOR_COLORS[f.armor],1f));}
        if(h.t<f.guard&&h.t%4==0)h.w.spawnParticle(Particle.END_ROD,l.clone().add(0,.9,0),2,.4,.5,.4,.01);
        searchTick(f);deliverTick(f);
        if(f.body instanceof Player p){
            if(h.t%10==0)hud(f);
            // a faint sparkle on the right bush, only for its owner and only up close
            if(!f.carrying&&h.t%40==0){int[] b=BrawlArena.BUSHES.get(f.bush);Location bl=at(b[1],b[3]-.5,b[2]);
                if(bl.distanceSquared(l)<100)p.spawnParticle(Particle.WAX_ON,bl,3,.6,.4,.6,0);}
        }else bot(f);
    }
    if(h.t%200==0)for(Player p:m.team)p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.5f,.8f+rng.nextFloat()*.6f);
    // falling stars over the isle
    if(h.t%6==0){Location s=at(rng.nextInt(80)-40,18+rng.nextInt(6),rng.nextInt(80)-40);
        h.w.spawnParticle(Particle.FIREWORK,s,3,.1,.1,.1,.02);h.w.spawnParticle(Particle.END_ROD,s,2,.2,.2,.2,.05);}
    Fighter top=leader();
    if(top!=null&&(top.stars>=WIN||h.t>=m.end)){
        winner=top.body;
        for(Player p:m.team){
            p.sendTitle(winner==p?"§6Starfall champion!":"§dRound complete","§f"+name(winner)+" wins with ★"+top.stars,4,70,10);
            p.sendMessage("§d✦ Starfall results:");
            order.stream().sorted(Comparator.comparingInt((Fighter f)->-f.stars)).forEach(f->p.sendMessage("  §e★"+f.stars+" §f"+name(f.body)+" §7("+f.kos+" knockouts)"));
        }
        h.w.spawnParticle(Particle.FIREWORK,at(0,7,0),120,4,3,4,.18);finishAt=h.t+80;
    }
 }
}
